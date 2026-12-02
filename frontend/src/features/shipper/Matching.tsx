import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { session } from '../auth/Account';
import { Back, CarrierError, PageTitle, QueryState, read, timeLabel } from '../carrier/shared';
import type { Schema } from '../carrier/shared';
import { useShipment } from './Requests';

const strategies: Record<Schema['StrategyType'], { name: string; description: string }> = {
  BALANCED: { name: 'Balanced', description: 'ชั่งน้ำหนักระยะอ้อม ราคา และสัดส่วนพื้นที่ว่างที่สินค้าจะใช้' },
  DISTANCE: { name: 'Distance', description: 'ให้ความสำคัญกับเที่ยวรถที่อ้อมน้อย' },
  COST: { name: 'Cost', description: 'ให้ความสำคัญกับค่าใช้จ่ายประมาณการที่ต่ำ' },
};

type Match = Omit<Schema['MatchResult'], 'quoteToken'>;
type Approximate = Schema['GeneralizedLocation'];

function Area({ location }: { location: Approximate }) {
  const { south, north, west, east } = location.gridCell;
  return <span>ละติจูด {south}–{north} · ลองจิจูด {west}–{east}</span>;
}

const factorDisplay = new Intl.NumberFormat('th-TH', { maximumFractionDigits: 3 });
const weightDisplay = new Intl.NumberFormat('th-TH', { style: 'percent', maximumFractionDigits: 1 });

function MatchCard({ match, position, requestId }: { match: Match; position: number; requestId: string }) {
  const score = match.scoreBreakdown;
  return <article className="carrier-card carrier-flow shipper-match">
    <div className="shipper-match-head">
      <div><small>อันดับ {position} · เที่ยว #{match.tripId}</small>
        <h2>{match.vehicleType === 'TRUCK' ? 'รถบรรทุก' : 'รถกระบะ'}</h2></div>
      <div className="shipper-score"><strong>{match.score}</strong><span> / 100</span></div>
    </div>
    <dl className="shipper-match-stats">
      <div><dt>ราคาประมาณ</dt><dd>{match.estimatedCostThb} บาท</dd></div>
      <div><dt>ระยะอ้อม</dt><dd>{match.detourKm} km</dd></div>
      <div><dt>ความจุที่เหลือ</dt><dd>{match.availableCapacity.weightKg} kg · {match.availableCapacity.volumeM3} m³</dd></div>
    </dl>
    <p>เริ่มรับ {timeLabel(match.estimatedPickupAt)} · ส่งเสร็จ {timeLabel(match.estimatedDeliveryAt)}</p>
    <details><summary>พื้นที่ต้นทางและปลายทางโดยประมาณ</summary>
      <p>ต้นทาง <Area location={match.routeSummary.origin} /></p>
      <p>ปลายทาง <Area location={match.routeSummary.destination} /></p>
    </details>
    <details><summary>เหตุผลของคะแนน</summary>
      <dl className="shipper-match-stats">
        <div><dt>ระยะอ้อม · น้ำหนัก {weightDisplay.format(Number(score.weights.distance))}</dt><dd>{factorDisplay.format(Number(score.distanceScore))}</dd></div>
        <div><dt>ราคาเทียบงบ · น้ำหนัก {weightDisplay.format(Number(score.weights.cost))}</dt><dd>{factorDisplay.format(Number(score.costScore))}</dd></div>
        <div><dt>สัดส่วนพื้นที่ใช้ · น้ำหนัก {weightDisplay.format(Number(score.weights.capacity))}</dt><dd>{factorDisplay.format(Number(score.capacityScore))}</dd></div>
      </dl>
      <p>ตัวหารระยะอ้อม {score.distanceDenominatorKm} km · คะแนนบอกความเหมาะสมของเที่ยวรถ</p>
    </details>
    <Link className="carrier-secondary"
      to={`/shipper/requests/${requestId}/matches/${match.tripId}?strategy=${match.strategy}`}
      state={{ approximate: match.routeSummary }}>เปรียบเทียบเส้นทางและราคา</Link>
  </article>;
}

export function Matching() {
  const id = useParams().id ?? '';
  const [strategy, setStrategy] = useState<Schema['StrategyType']>('BALANCED');
  const request = useShipment(id);
  const matches = useQuery({
    queryKey: ['shipper', 'matches', id, strategy],
    enabled: request.data?.status === 'OPEN',
    staleTime: 60_000,
    queryFn: async ({ signal }) => {
      const result = read(await session.api.GET('/api/v1/requests/{id}/matches', {
        params: { path: { id }, query: { strategy } }, signal,
      }));
      return { ...result, items: result.items.map((item) => {
        const { quoteToken, ...publicItem } = item;
        void quoteToken;
        return publicItem;
      }) };
    },
  });
  const error = matches.error;
  return <>
    <PageTitle title="ผลจับคู่เที่ยวรถ"><Back to={`/shipper/requests/${id}`} /></PageTitle>
    <QueryState pending={request.isPending} error={request.error} retry={() => void request.refetch()} />
    {request.data && request.data.status !== 'OPEN' && <p>คำร้องนี้ไม่ได้เปิดรับเที่ยวรถแล้ว</p>}
    {request.data?.status === 'OPEN' && <>
      <section className="carrier-card carrier-flow shipper-search">
        <h2>{request.data.cargo.name}</h2>
        <p>{request.data.pickup.label} → {request.data.dropoff.label} · งบ {request.data.budgetThb} บาท</p>
        <fieldset className="shipper-strategies"><legend>หลักที่ใช้จัดอันดับ</legend>
          {Object.entries(strategies).map(([key, option]) =>
            <label key={key}><input type="radio" name="strategy" checked={strategy === key}
              onChange={() => setStrategy(key as Schema['StrategyType'])} />{option.name}</label>)}
        </fieldset>
        <p>{strategies[strategy].description}</p>
      </section>
      {matches.isFetching && !matches.isPending && <p role="status">กำลังอัปเดตผล…</p>}
      {error instanceof CarrierError && error.details?.code === 'ROUTING_UNAVAILABLE'
        ? <><div role="alert" className="form-error">ระบบคำนวณเส้นทางไม่พร้อม</div><button type="button" className="carrier-secondary" onClick={() => void matches.refetch()}>ลองค้นหาอีกครั้ง</button></>
        : error instanceof CarrierError && error.details?.code === 'RATE_LIMITED'
          ? <div role="alert" className="form-error">ค้นหาบ่อยเกินไป กรุณารอสักครู่แล้วลองอีกครั้ง</div>
          : <QueryState pending={matches.isPending} error={error} retry={() => void matches.refetch()} />}
      {matches.data && !matches.isFetching && !matches.isError && <>
        <div className="shipper-result-summary">
          <p>ตรวจ {matches.data.evaluatedCount} เที่ยว · ผ่านเงื่อนไข {matches.data.eligibleCount} เที่ยว · เส้นทางไม่พร้อม {matches.data.routingUnavailableCount} เที่ยว</p>
          <p>{matches.data.sourceKinds.join(' / ')}{matches.data.sourceKinds.includes('FIXTURE') ? ' · ข้อมูลเส้นทางทดสอบ' : ''}</p>
        </div>
        {matches.data.partial && <div role="status" className="shipper-warning">
          ผลยังไม่ครบ เพราะคำนวณเส้นทางบางเที่ยวไม่ได้
          {matches.data.warnings.map((warning) => <div key={warning}>{warning}</div>)}
        </div>}
        {!matches.data.items.length && !matches.data.partial && <p>ยังไม่พบเที่ยวรถที่ผ่านเงื่อนไขของคำร้อง</p>}
        <div className="carrier-items">
          {matches.data.items.map((match, index) => <MatchCard key={match.tripId} match={match} position={index + 1} requestId={id} />)}
        </div>
      </>}
    </>}
  </>;
}
