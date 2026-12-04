import { lazy, Suspense, useEffect, useState } from 'react';
import { RoutingAttribution } from '../../components/workspace/RoutingAttribution';
import { useQuery } from '@tanstack/react-query';
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router';
import { session } from '../auth/Account';
import { Back, CarrierError, ErrorNote, PageTitle, QueryState, read, timeLabel, useCarrierMutation } from '../carrier/shared';
import type { Schema } from '../carrier/shared';
import { useShipment } from '../shipper/Requests';

const RouteMap = lazy(() => import('./RouteMap'));
const strategies = new Set<Schema['StrategyType']>(['DISTANCE', 'COST', 'BALANCED']);
export const quoteExpired = (at: string, now: number) => !Number.isFinite(Date.parse(at)) || now >= Date.parse(at);

export function RouteComparison() {
  const { id = '', tripId = '' } = useParams();
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const location = useLocation();
  const approximate = (location.state as { approximate?: Schema['MatchRouteSummary'] } | null)?.approximate;
  const candidate = params.get('strategy') as Schema['StrategyType'];
  const strategy = strategies.has(candidate) ? candidate : 'BALANCED';
  const [now, setNow] = useState(Date.now);
  const [quoteRequired, setQuoteRequired] = useState(false);
  const [mapVisible, setMapVisible] = useState(false);
  const request = useShipment(id);
  const route = useQuery({
    queryKey: ['route-review', id, tripId, strategy],
    enabled: request.data?.status === 'OPEN' && !!tripId,
    gcTime: 0, staleTime: Infinity, retry: false, refetchOnReconnect: false,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/requests/{id}/matches/{tripId}/route', {
      params: { path: { id, tripId }, query: { strategy } }, signal,
    })),
  });
  const expires = route.data?.quoteExpiresAt;
  useEffect(() => {
    if (!expires) return;
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [expires]);

  const submit = useCarrierMutation(async (fresh: Pick<Schema['RouteView'], 'quoteExpiresAt' | 'quoteToken'>) => {
    if (quoteExpired(fresh.quoteExpiresAt, Date.now())) throw new CarrierError();
    const booking = read(await session.api.POST('/api/v1/bookings', {
      body: { requestId: id, tripId, quoteToken: fresh.quoteToken },
    }));
    await navigate(`/shipper/bookings/${booking.id}`, { replace: true });
  }, undefined, 'shipper');

  const view = route.data;
  const remaining = expires ? Math.max(0, Math.ceil((Date.parse(expires) - now) / 1000)) : 0;
  const stale = quoteRequired || (!!expires && quoteExpired(expires, now));
  const refresh = async () => {
    submit.reset();
    setQuoteRequired(true);
    const result = await route.refetch();
    setNow(Date.now());
    setQuoteRequired(!result.isSuccess);
  };

  return <>
    <PageTitle title="เปรียบเทียบเส้นทางและราคา"><Back to={`/shipper/requests/${id}/matches`} /></PageTitle>
    <QueryState pending={request.isPending} error={request.error} retry={() => void request.refetch()} />
    {request.data && request.data.status !== 'OPEN' && <p>คำร้องนี้ไม่ได้เปิดให้จองแล้ว</p>}
    {request.data?.status === 'OPEN' && <>
      <QueryState pending={route.isPending} error={route.error} retry={() => void refresh()} />
      {view && <div className="carrier-dashboard-columns">
        <section className="carrier-card carrier-flow">
          <h2>{request.data.pickup.label} → {request.data.dropoff.label}</h2>
          <p>เส้นทางเดินรถจริงถูกปิดบังก่อนผู้ขนส่งยืนยัน แผนที่แสดงเฉพาะจุดรับและจุดส่งของคำร้องนี้</p>
          {approximate && <details><summary>พื้นที่ต้นทางและปลายทางของรถโดยประมาณ</summary>
            {[approximate.origin, approximate.destination].map(({ gridCell }, i) => <p key={i}>
              {i === 0 ? 'ต้นทาง' : 'ปลายทาง'} · ละติจูด {gridCell.south}–{gridCell.north} · ลองจิจูด {gridCell.west}–{gridCell.east}
            </p>)}
          </details>}
          <button type="button" className="carrier-secondary" aria-expanded={mapVisible} onClick={() => setMapVisible(!mapVisible)}>
            {mapVisible ? 'ซ่อนแผนที่' : 'แสดงแผนที่จุดรับส่ง'}
          </button>
          {mapVisible && <Suspense fallback={<p role="status">กำลังเปิดแผนที่…</p>}>
            <RouteMap points={[request.data.pickup, request.data.dropoff]} />
          </Suspense>}
          <dl className="shipper-match-stats">
            <div><dt>เที่ยวเดิม</dt><dd>{view.originalDistanceKm} km</dd></div>
            <div><dt>เมื่อเพิ่มจุดรับส่ง</dt><dd>{view.newDistanceKm} km</dd></div>
            <div><dt>ระยะอ้อม</dt><dd>{view.detourKm} km</dd></div>
          </dl>
          <p>เริ่มรับ {timeLabel(view.estimatedPickupAt)} · ส่งเสร็จ {timeLabel(view.estimatedDeliveryAt)}</p>
          <p>รถถึงปลายทาง {timeLabel(view.estimatedTripArrivalAt)}</p>
        </section>
        <section className="carrier-card carrier-flow">
          <h2>ราคาประมาณ {view.estimatedCostThb} บาท</h2>
          <p>แหล่งข้อมูล {view.source.kind}{view.source.kind === 'FIXTURE' ? ' · ข้อมูลเส้นทางทดสอบ' : ''}</p>
          <RoutingAttribution live={view.source.kind === 'LIVE'} />
          <p>ราคานี้ใช้ได้ถึง {timeLabel(view.quoteExpiresAt)} · {stale ? 'ต้องขอราคาใหม่' : `เหลือ ${remaining} วินาที`}</p>
          <p>ส่งคำขอแล้วต้องรอผู้ขนส่งยืนยัน</p>
          <ErrorNote error={submit.error} />
          <div className="carrier-actions">
            <button className="carrier-action" disabled={stale || route.isFetching || route.isError || submit.isPending}
              onClick={() => {
                if (quoteExpired(view.quoteExpiresAt, Date.now())) { setNow(Date.now()); return; }
                if (window.confirm(`ยืนยันส่งคำขอจองที่ราคาประมาณ ${view.estimatedCostThb} บาทหรือไม่?`)) {
                  submit.mutate(view, { onError: () => setQuoteRequired(true) });
                }
              }}>{submit.isPending ? 'กำลังส่ง…' : 'ส่งคำขอจอง'}</button>
            <button className="carrier-secondary" disabled={route.isFetching || submit.isPending} onClick={() => void refresh()}>ขอราคาใหม่</button>
          </div>
          <Link to={`/shipper/requests/${id}/matches`}>กลับไปเลือกเที่ยวรถ</Link>
        </section>
      </div>}
    </>}
  </>;
}
