import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { ClipboardList, PackageCheck, Truck } from 'lucide-react';
import { session } from '../auth/Account';
import { PageTitle, QueryState, read, timeLabel } from '../carrier/shared';

export function ShipperDashboard() {
  const [range] = useState(() => {
    const now = Date.now();
    return { from: new Date(now - 30 * 86_400_000).toISOString(), to: new Date(now - 1000).toISOString() };
  });
  const stats = useQuery({
    queryKey: ['shipper', 'dashboard'],
    queryFn: async ({ signal }) => {
      const [open, pending, accepted, pickedUp, transit, delivered] = await Promise.all([
        session.api.GET('/api/v1/requests', { params: { query: { status: 'OPEN', size: 5 } }, signal }),
        ...(['PENDING', 'ACCEPTED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED'] as const).map((status) =>
          session.api.GET('/api/v1/bookings', { params: { query: { status, size: 3 } }, signal })),
      ]);
      const bookings = [pending, accepted, pickedUp, transit].map(read);
      return {
        open: read(open),
        active: bookings.reduce((sum, page) => sum + page.total, 0),
        delivered: read(delivered).total,
        recent: bookings.flatMap((page) => page.items)
          .sort((left, right) => right.createdAt.localeCompare(left.createdAt)).slice(0, 3),
      };
    },
  });
  const impact = useQuery({
    queryKey: ['shipper', 'impact-preview', range],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/impact/me', { params: { query: range }, signal })),
  });
  return <>
    <PageTitle title="ภาพรวมผู้ส่งสินค้า"><Link className="carrier-action" to="requests/new">สร้างคำร้อง</Link></PageTitle>
    <QueryState pending={stats.isPending} error={stats.error} retry={() => void stats.refetch()} />
    {stats.data && <>
      <section className="carrier-metrics" aria-label="สรุปงานขนส่ง">
        {[
          { label: 'คำร้องเปิดรับรถ', value: stats.data.open.total, Icon: ClipboardList },
          { label: 'การจองที่กำลังดำเนินการ', value: stats.data.active, Icon: Truck },
          { label: 'ขนส่งสำเร็จ', value: stats.data.delivered, Icon: PackageCheck },
        ].map(({ label, value, Icon }) => <article key={label} className="carrier-card carrier-metric">
          <Icon size={19} aria-hidden="true" /><strong>{value}</strong><span>{label}</span>
        </article>)}
      </section>
      <div className="carrier-dashboard-columns">
        <section className="carrier-card carrier-flow">
          <h2>คำร้องที่พร้อมหาเที่ยวรถ</h2>
          {!stats.data.open.items.length && <p>ยังไม่มีคำร้องเปิดรับรถ</p>}
          {stats.data.open.items.map((item) => <div key={item.id} className="shipper-request-summary">
            <div><Link to={`requests/${item.id}`}><strong>{item.cargo.name}</strong></Link>
              <p>{item.pickup.label} → {item.dropoff.label}</p></div>
            <Link className="carrier-secondary" to={`requests/${item.id}/matches`}>หาเที่ยวรถ</Link>
          </div>)}
          <Link className="carrier-secondary" to="requests">คำร้องทั้งหมด</Link>
        </section>
        <section className="carrier-card carrier-flow">
          <h2>การจองล่าสุด</h2>
          {!stats.data.recent.length && <p>ยังไม่มีการจองที่ดำเนินการอยู่</p>}
          {stats.data.recent.map((item) => <div key={item.id} className="shipper-request-summary">
            <div><strong>{item.cargo.name}</strong><p>{timeLabel(item.createdAt)}</p></div>
            <Link to={`bookings/${item.id}/tracking`} className="carrier-badge" aria-label={`ติดตาม ${item.cargo.name}`}>{{
              PENDING: 'รอตอบกลับ', ACCEPTED: 'ยืนยันแล้ว', PICKED_UP: 'รับสินค้าแล้ว',
              IN_TRANSIT: 'กำลังขนส่ง', DELIVERED: 'ส่งสำเร็จ', CANCELLED: 'ยกเลิก', REJECTED: 'ปฏิเสธ',
            }[item.status]}</Link>
          </div>)}
        </section>
      </div>
    </>}
    <section className="carrier-card carrier-flow shipper-impact">
      <h2>ผลกระทบ 30 วันล่าสุด</h2>
      <QueryState pending={impact.isPending} error={impact.error} retry={() => void impact.refetch()} />
      <Link className="carrier-secondary" to="/shipper/impact">ดูผลลัพธ์การขนส่ง</Link>
      {impact.data && <>
        <p>{impact.data.completedShipments} งานส่งสำเร็จ</p>
        <p>ต้นทุนที่ประหยัดโดยประมาณ {impact.data.estimatedCostSavingsThb === null ? 'ข้อมูลไม่เพียงพอ' : `${impact.data.estimatedCostSavingsThb} บาท`}</p>
        <p>แหล่งข้อมูล {impact.data.sourceKinds.join(' / ') || 'ไม่มีข้อมูล'}</p>
      </>}
    </section>
  </>;
}
