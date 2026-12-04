import { lazy, Suspense, useState } from 'react';
import { RoutingAttribution } from '../../components/workspace/RoutingAttribution';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { session } from '../auth/Account';
import { Back, ErrorNote, PageTitle, Pagination, QueryState, read, timeLabel, useCarrierMutation } from '../carrier/shared';
import type { Schema } from '../carrier/shared';

type Role = 'carrier' | 'shipper';
type Geometry = { type: 'LineString'; coordinates: number[][] };
type BookingForDisplay = Omit<Schema['BookingView'], 'estimatedRouteSummary'> & {
  estimatedRouteSummary: Omit<Schema['RouteSummary'], 'originalGeometry' | 'newGeometry'> & {
    originalGeometry: Geometry | null;
    newGeometry: Geometry | null;
  };
};
type Action = Schema['BookingView']['allowedActions'][number];

const RouteMap = lazy(() => import('./RouteMap'));
const statusText: Record<Schema['BookingStatus'], string> = {
  PENDING: 'รอตอบกลับ', ACCEPTED: 'ตอบรับแล้ว', REJECTED: 'ปฏิเสธแล้ว',
  PICKED_UP: 'รับสินค้าแล้ว', IN_TRANSIT: 'กำลังขนส่ง', DELIVERED: 'ส่งสำเร็จ', CANCELLED: 'ยกเลิกแล้ว',
};
const labels: Record<Action, string> = {
  ACCEPT: 'รับคำขอจอง', REJECT: 'ปฏิเสธคำขอจอง', CANCEL: 'ยกเลิกการจอง',
  PICKUP: 'ยืนยันรับสินค้า', START_DELIVERY: 'เริ่มนำส่ง', DELIVER: 'ยืนยันส่งมอบ',
};
const reasons: Record<NonNullable<Schema['StatusEventView']['reasonCode']>, string> = {
  CARRIER_REJECTED: 'ผู้ขนส่งปฏิเสธ', SHIPPER_CANCELLED: 'ผู้ส่งสินค้ายกเลิก', CARRIER_CANCELLED: 'ผู้ขนส่งยกเลิก',
  PLAN_CHANGED: 'แผนขนส่งเปลี่ยน', STALE_QUOTE: 'ข้อมูลสำหรับราคาเปลี่ยน', TRIP_RESERVED: 'เที่ยวรถถูกจองแล้ว', EXPIRED: 'หมดเวลา',
};
const pathFor = (role: Role) => `/${role}/bookings`;

export function locationLabel(place: Schema['BookingLocation']) {
  if (place.precision !== 'APPROXIMATE') return place.label;
  const { south, north, west, east } = place.gridCell;
  return `พื้นที่โดยประมาณ (ละติจูด ${south}–${north}, ลองจิจูด ${west}–${east})`;
}

export function BookingList({ role }: { role: Role }) {
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<Schema['BookingStatus'] | ''>('');
  const bookings = useQuery({
    queryKey: [role, 'bookings', page, status],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/bookings', {
      params: { query: { page, status: status || undefined } }, signal,
    })),
  });
  return <>
    <PageTitle title="การจองของฉัน" />
    <label className="carrier-filter">สถานะการจอง<select value={status} onChange={(event) => {
      setPage(0); setStatus(event.target.value as typeof status);
    }}><option value="">ทั้งหมด</option>{Object.entries(statusText).map(([key, label]) =>
      <option key={key} value={key}>{label}</option>)}</select></label>
    <QueryState pending={bookings.isPending} error={bookings.error} retry={() => void bookings.refetch()} />
    {bookings.data && <>
      <div className="carrier-items">
        {!bookings.data.items.length && <p>ไม่มีการจองในสถานะนี้</p>}
        {bookings.data.items.map((item) => <Link className="carrier-row" key={item.id} to={item.id}>
          <strong>การจอง #{item.id} · {item.cargo.name}</strong>
          <span>{timeLabel(item.createdAt)}</span><span>{item.quotedAmountThb} บาท</span>
          <span className="carrier-badge">{statusText[item.status]}</span>
        </Link>)}
      </div>
      <Pagination {...bookings.data} change={setPage} />
    </>}
  </>;
}

async function command(action: Action, item: Pick<Schema['BookingView'], 'id' | 'rowVersion'>) {
  const params = { path: { id: item.id } };
  const body = { rowVersion: item.rowVersion };
  switch (action) {
    case 'ACCEPT': return read(await session.api.POST('/api/v1/bookings/{id}/accept', { params, body }));
    case 'REJECT': return read(await session.api.POST('/api/v1/bookings/{id}/reject', { params, body }));
    case 'CANCEL': return read(await session.api.POST('/api/v1/bookings/{id}/cancel', { params, body }));
    case 'PICKUP': return read(await session.api.POST('/api/v1/bookings/{id}/pickup', { params, body }));
    case 'START_DELIVERY': return read(await session.api.POST('/api/v1/bookings/{id}/start-delivery', { params, body }));
    case 'DELIVER': return read(await session.api.POST('/api/v1/bookings/{id}/deliver', { params, body }));
  }
}

function TrackingHistory({ role, id, refreshBooking }: { role: Role; id: string; refreshBooking: () => void }) {
  const [page, setPage] = useState(0);
  const history = useQuery({
    queryKey: [role, 'booking-history', id, page],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/bookings/{id}/history', {
      params: { path: { id }, query: { page } }, signal,
    })),
  });
  return <section className="carrier-card carrier-flow">
    <div className="shipper-match-head">
      <h2>ประวัติสถานะขนส่ง</h2>
      <button type="button" className="carrier-secondary" disabled={history.isFetching}
        onClick={() => { refreshBooking(); void history.refetch(); }}>รีเฟรชสถานะ</button>
    </div>
    <p>ผู้ขนส่งอัปเดตสถานะเอง</p>
    <QueryState pending={history.isPending} error={history.error} retry={() => void history.refetch()} />
    {history.data && <>
      {!history.data.items.length && <p>ยังไม่มีประวัติสถานะ</p>}
      <ol className="booking-timeline">{history.data.items.map((event) => <li key={event.id}>
        <strong>{statusText[event.nextStatus]}</strong>
        <span>{timeLabel(event.occurredAt)} · {event.actorKind === 'SYSTEM' ? 'ระบบ' : 'ผู้ใช้งาน'}</span>
        {event.reasonCode && <p>{reasons[event.reasonCode]}</p>}
      </li>)}</ol>
      {history.data.total > history.data.size && <Pagination {...history.data} change={setPage} />}
    </>}
  </section>;
}

function BookingRoute({ item }: { item: BookingForDisplay }) {
  const [show, setShow] = useState(false);
  const summary = item.estimatedRouteSummary;
  const original = item.visibility.geometryRedacted ? null : summary.originalGeometry;
  const updated = item.visibility.geometryRedacted ? null : summary.newGeometry;
  const points = [item.shipment.pickup, item.shipment.dropoff, summary.origin, summary.destination]
    .flatMap((place) => place.precision === 'EXACT' ? [place] : []);
  return <section className="carrier-card carrier-flow">
    <h2>เส้นทางและราคา</h2>
    <p>เที่ยวเดิม {summary.originalDistanceKm} km · เที่ยวหลังเพิ่มจุดรับส่ง {summary.newDistanceKm} km · อ้อม {summary.detourKm} km</p>
    <p>ค่าเริ่มต้น {item.priceInformation.basePriceThb} บาท · {item.priceInformation.detourRateThbPerKm} บาท/km</p>
    <p>แหล่งข้อมูล {summary.sourceKind}{summary.sourceKind === 'FIXTURE' ? ' · ข้อมูลเส้นทางทดสอบ' : ''}</p>
    <RoutingAttribution live={summary.sourceKind === 'LIVE'} />
    {!original && !updated && <p>{item.visibility.geometryRedacted ? 'เส้นทางเดินรถถูกปิดบังตามสิทธิ์ของการจอง' : 'แหล่งข้อมูลนี้ไม่มีเส้นทางเดินรถให้แสดง'}</p>}
    {(points.length > 0 || original || updated) && <button className="carrier-secondary" type="button"
      aria-expanded={show} onClick={() => setShow(!show)}>{show ? 'ซ่อนแผนที่' : 'แสดงแผนที่การจอง'}</button>}
    {show && <Suspense fallback={<p role="status">กำลังเปิดแผนที่…</p>}>
      <RouteMap key={item.rowVersion} points={points} original={original} updated={updated} />
    </Suspense>}
  </section>;
}

export function BookingDetails({ role, incoming = false, tracking = false }: {
  role: Role; incoming?: boolean; tracking?: boolean;
}) {
  const id = useParams().id ?? '';
  const booking = useQuery({
    queryKey: [role, 'booking', id, tracking ? 'tracking' : 'detail'], enabled: !!id,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/bookings/{id}', {
      params: { path: { id } }, signal,
    })),
  });
  const item = booking.data;
  const action = useCarrierMutation(async (next: Action) => {
    if (!item) throw new Error('No booking is loaded');
    return command(next, item);
  }, undefined, role);
  const path = pathFor(role);
  const heading = tracking ? `ติดตามการขนส่ง #${id}` : incoming ? `คำขอจอง #${id}` : `การจอง #${id}`;
  const permitted = item?.allowedActions.filter((next) => {
    if (tracking) return role === 'carrier' && ['PICKUP', 'START_DELIVERY', 'DELIVER'].includes(next);
    return role === 'carrier' ? ['ACCEPT', 'REJECT', 'CANCEL'].includes(next) : next === 'CANCEL';
  }) ?? [];
  return <>
    <PageTitle title={heading}><Back to={tracking ? `${path}/${id}` : incoming ? '/carrier/incoming' : path} /></PageTitle>
    <QueryState pending={booking.isPending} error={booking.error} retry={() => void booking.refetch()} />
    {item && <div className="booking-layout">
      <section className="carrier-card carrier-flow">
        <p><span className="carrier-badge">{statusText[item.status]}</span></p>
        <h2>{item.cargo.name}</h2>
        <p>{item.cargoCapacity.weightKg} kg · {item.cargoCapacity.volumeM3} m³</p>
        <p>จุดรับ {locationLabel(item.shipment.pickup)} → จุดส่ง {locationLabel(item.shipment.dropoff)}</p>
        <p>ช่วงรับสินค้า {timeLabel(item.shipment.earliestPickupAt)} ถึง {timeLabel(item.shipment.latestPickupAt)}</p>
        <p>ส่งให้เสร็จภายใน {timeLabel(item.shipment.deliveryDeadlineAt)}</p>
        <p>ราคาที่ระบุในคำขอ <strong>{item.quotedAmountThb} บาท</strong></p>
        {item.visibility.contactsVisible && item.contacts && (() => {
          const contact = role === 'shipper' ? item.contacts.carrier : item.contacts.shipper;
          return <p>ติดต่อ {contact.name} · <a href={`tel:${contact.phone}`}>{contact.phone}</a></p>;
        })()}
        <ErrorNote error={action.error} />
        {action.isSuccess && <p role="status">อัปเดตคำขอจองแล้ว</p>}
        <div className="carrier-actions">
          {permitted.map((next) => <button key={next} type="button"
            className={next === 'ACCEPT' || next === 'PICKUP' || next === 'DELIVER' ? 'carrier-action' : 'carrier-secondary'}
            disabled={action.isPending} onClick={() => {
              if (window.confirm(`ยืนยัน${labels[next]}หรือไม่?`)) action.mutate(next);
            }}>{labels[next]}</button>)}
          {!tracking && <Link className="carrier-secondary" to={`${path}/${id}/tracking`}>ติดตามการขนส่ง</Link>}
        </div>
      </section>
      {tracking ? <TrackingHistory key={id} role={role} id={id} refreshBooking={() => void booking.refetch()} /> : <BookingRoute key={id} item={item} />}
    </div>}
  </>;
}
