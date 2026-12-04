import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { CalendarClock, ClipboardList, PackageCheck, Truck } from 'lucide-react';
import { session } from '../auth/Account';
import { PageTitle, QueryState, read, timeLabel, tripStatus } from './shared';

export function Dashboard() {
  const [range] = useState(() => {
    const now = Date.now();
    return { from: new Date(now - 30 * 86_400_000).toISOString(), to: new Date(now - 1000).toISOString() };
  });
  const totals = useQuery({
    queryKey: ['carrier', 'totals'],
    queryFn: async ({ signal }) => {
      const [open, reserved, transit, pending, delivered] = await Promise.all([
        session.api.GET('/api/v1/trips', { params: { query: { status: 'OPEN', size: 1 } }, signal }),
        session.api.GET('/api/v1/trips', { params: { query: { status: 'RESERVED', size: 1 } }, signal }),
        session.api.GET('/api/v1/trips', { params: { query: { status: 'IN_PROGRESS', size: 1 } }, signal }),
        session.api.GET('/api/v1/bookings', { params: { query: { status: 'PENDING', size: 1 } }, signal }),
        session.api.GET('/api/v1/bookings', { params: { query: { status: 'DELIVERED', size: 1 } }, signal }),
      ]);
      return { open: read(open).total, reserved: read(reserved).total, transit: read(transit).total,
        pending: read(pending).total, delivered: read(delivered).total };
    },
  });
  const recent = useQuery({
    queryKey: ['carrier', 'recent'],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/trips', { params: { query: { size: 5 } }, signal })),
  });
  const impact = useQuery({
    queryKey: ['carrier', 'impact-preview', range],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/impact/me', { params: { query: range }, signal })),
  });
  return <>
    <PageTitle title="ภาพรวมผู้ขนส่ง"><Link className="carrier-action" to="trips/new">ประกาศเที่ยวรถ</Link></PageTitle>
    <QueryState pending={totals.isPending} error={totals.error} retry={() => void totals.refetch()} />
    {totals.data && <section className="carrier-metrics" aria-label="สรุปการขนส่ง">
      {[
        { label: 'เที่ยวรถเปิดรับงาน', value: totals.data.open, Icon: Truck },
        { label: 'คำขอรอตอบกลับ', value: totals.data.pending, Icon: ClipboardList },
        { label: 'เที่ยวรถที่จองแล้ว', value: totals.data.reserved, Icon: CalendarClock },
        { label: 'เที่ยวรถกำลังขนส่ง', value: totals.data.transit, Icon: Truck },
        { label: 'ขนส่งสำเร็จ', value: totals.data.delivered, Icon: PackageCheck },
      ].map(({ label, value, Icon }) => <article className="carrier-card carrier-metric" key={label}>
        <Icon size={19} aria-hidden="true" /><strong>{value}</strong><span>{label}</span>
      </article>)}
    </section>}
    <div className="carrier-dashboard-columns">
      <section className="carrier-card carrier-flow">
        <h2>เที่ยวรถล่าสุด</h2>
        <QueryState pending={recent.isPending} error={recent.error} retry={() => void recent.refetch()} />
        {recent.data?.items.length === 0 && <p>ยังไม่มีเที่ยวรถ</p>}
        {recent.data?.items.map((trip) => <Link className="carrier-brief" key={trip.id} to={`trips/${trip.id}`}>
          <strong>{trip.origin.label} → {trip.destination.label}</strong>
          <span>{timeLabel(trip.departureAt)} · {tripStatus[trip.status]}</span>
        </Link>)}
        <Link className="carrier-secondary" to="trips">เที่ยวรถทั้งหมด</Link>
      </section>
      <section className="carrier-card carrier-flow">
        <h2>ผลกระทบ 30 วันล่าสุด</h2>
        <QueryState pending={impact.isPending} error={impact.error} retry={() => void impact.refetch()} />
        <Link className="carrier-secondary" to="/carrier/impact">ดูผลลัพธ์การขนส่ง</Link>
        {impact.data && <>
          <p>{impact.data.completedShipments} งานส่งสำเร็จ · {impact.data.benefitedShippers} ผู้ส่ง</p>
          <p>ต้นทุนที่ประหยัดโดยประมาณ {impact.data.estimatedCostSavingsThb ?? 'ข้อมูลไม่เพียงพอ'}{impact.data.estimatedCostSavingsThb !== null ? ' บาท' : ''}</p>
          <p>แหล่งข้อมูล {impact.data.sourceKinds.join(' / ') || 'ไม่มีข้อมูล'}</p>
        </>}
        <Link className="carrier-secondary" to="vehicles/new">เพิ่มรถ</Link>
      </section>
    </div>
  </>;
}
