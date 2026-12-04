import { useState, type ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Activity, LayoutList, UserRound, UsersRound } from 'lucide-react';
import { Link, NavLink, Outlet } from 'react-router';
import { RoleGuard, session } from '../auth/Account';
import { CarrierError, ErrorNote, PageTitle, Pagination, QueryState, read, timeLabel, tripStatus, type Schema } from '../carrier/shared';
import { requestStatus } from '../shipper/Requests';
import './admin.css';

const nav = [
  ['/admin', 'ภาพรวมระบบ', LayoutList],
  ['/admin/users', 'บัญชีผู้ใช้', UsersRound],
  ['/admin/impact', 'ผลลัพธ์ระบบ', Activity],
  ['/profile', 'โปรไฟล์', UserRound],
] as const;

export function AdminLayout() {
  return <RoleGuard role="ADMINISTRATOR">
    <div className="carrier-shell">
      <nav className="carrier-nav" aria-label="พื้นที่ผู้ดูแลระบบ">
        {nav.map(([path, name, Icon]) => <NavLink key={path} to={path} end>
          <Icon size={20} aria-hidden="true" /><span>{name}</span>
        </NavLink>)}
      </nav>
      <main id="main" tabIndex={-1} className="carrier-main"><Outlet /></main>
    </div>
  </RoleGuard>;
}

type Params<S> = { status?: S; page: number; size: number };
type AdminPage<T> = { items: T[]; page: number; size: number; total: number };

function AdminList<S extends string, T extends { id: string }>({ name, statuses, fetchPage, row }: {
  name: string; statuses: Record<S, string>;
  fetchPage: (params: Params<S>, signal: AbortSignal) => Promise<AdminPage<T>>;
  row: (item: T) => ReactNode;
}) {
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<S | ''>('');
  const query = useQuery({
    queryKey: ['admin', name, page, status],
    queryFn: ({ signal }) => fetchPage({ page, size: 10, status: status || undefined }, signal),
  });
  const data = query.data;

  return <div className="carrier-flow">
    <label className="carrier-filter">สถานะ
      <select value={status} onChange={(event) => {
        setStatus(event.target.value as S | '');
        setPage(0);
      }}>
        <option value="">ทุกสถานะ</option>
        {Object.keys(statuses).map((key) => <option key={key} value={key}>{statuses[key as S]}</option>)}
      </select>
    </label>
    <QueryState pending={query.isPending} error={query.error} retry={() => void query.refetch()} />
    {data && <>
      {data.items.length === 0 ? <p role="status">ไม่พบรายการในหน้านี้</p> : <ul className="admin-items">
        {data.items.map((item) => <li key={item.id} className="carrier-card admin-item">{row(item)}</li>)}
      </ul>}
      <Pagination page={data.page} size={data.size} total={data.total} change={setPage} />
    </>}
  </div>;
}

const bookingStatus: Record<Schema['BookingStatus'], string> = {
  PENDING: 'รอยืนยัน', ACCEPTED: 'ยืนยันแล้ว', REJECTED: 'ปฏิเสธ', PICKED_UP: 'รับสินค้าแล้ว',
  IN_TRANSIT: 'กำลังขนส่ง', DELIVERED: 'ส่งสำเร็จ', CANCELLED: 'ยกเลิก',
};

function Area({ location }: { location: Schema['GeneralizedLocation'] }) {
  const { south, north, west, east } = location.gridCell;
  return <span>{south} ถึง {north}°N / {west} ถึง {east}°E</span>;
}

export function Operations() {
  const [section, setSection] = useState('trips');
  return <div className="carrier-flow">
    <PageTitle title="ภาพรวมการดำเนินงาน">
      <Link to="/admin/impact" className="carrier-secondary">ดูผลลัพธ์ทั้งระบบ</Link>
    </PageTitle>
    <p>ติดตามสถานะเที่ยวรถ คำร้อง และการจอง ข้อมูลพื้นที่แสดงเป็นกรอบพิกัดโดยประมาณ</p>
    <div className="carrier-actions admin-sections" aria-label="ประเภทรายการ" role="group">
      {([['trips', 'เที่ยวรถ'], ['requests', 'คำร้อง'], ['bookings', 'การจอง']] as const).map(([key, name]) =>
        <button type="button" key={key} className="carrier-secondary" aria-pressed={section === key}
          onClick={() => setSection(key)}>{name}</button>)}
    </div>
    {section === 'trips' && <AdminList key="trips" name="trips" statuses={tripStatus}
      fetchPage={async (query, signal) => read(await session.api.GET('/api/v1/admin/trips', { params: { query }, signal }))}
      row={(item) => <>
        <div><strong>เที่ยวรถ #{item.id}</strong><span>รถ #{item.vehicleId} · ออก {timeLabel(item.departureAt)}</span></div>
        <div><span>ต้นทาง <Area location={item.origin} /></span><span>ปลายทาง <Area location={item.destination} /></span></div>
        <span className="carrier-badge">{tripStatus[item.status]}</span>
      </>} />}
    {section === 'requests' && <AdminList key="requests" name="requests" statuses={requestStatus}
      fetchPage={async (query, signal) => read(await session.api.GET('/api/v1/admin/requests', { params: { query }, signal }))}
      row={(item) => <>
        <div><strong>คำร้อง #{item.id}</strong><span>ส่งภายใน {timeLabel(item.deliveryDeadlineAt)}</span></div>
        <div><span>จุดรับ <Area location={item.pickup} /></span><span>จุดส่ง <Area location={item.dropoff} /></span></div>
        <span className="carrier-badge">{requestStatus[item.status]}</span>
      </>} />}
    {section === 'bookings' && <AdminList key="bookings" name="bookings" statuses={bookingStatus}
      fetchPage={async (query, signal) => read(await session.api.GET('/api/v1/admin/bookings', { params: { query }, signal }))}
      row={(item) => <>
        <div><strong>การจอง #{item.id}</strong><span>เที่ยวรถ #{item.tripId} · คำร้อง #{item.requestId}</span></div>
        <div><span>จุดรับ <Area location={item.shipment.pickup} /></span><span>จุดส่ง <Area location={item.shipment.dropoff} /></span></div>
        <span className="carrier-badge">{bookingStatus[item.status]}</span>
      </>} />}
  </div>;
}

const accountStatus = { ACTIVE: 'ใช้งานได้', SUSPENDED: 'ระงับแล้ว' };
const accountRole = { CARRIER: 'ผู้ขนส่ง', SHIPPER: 'ผู้ส่งสินค้า', ADMINISTRATOR: 'ผู้ดูแลระบบ' };

export function Users() {
  const [notice, setNotice] = useState('');
  const cache = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (user: Schema['AdminUserView']) => {
      const url = user.status === 'ACTIVE'
        ? '/api/v1/admin/users/{id}/suspend' : '/api/v1/admin/users/{id}/reactivate';
      return read(await session.api.POST(url, {
        params: { path: { id: user.id } }, body: { rowVersion: user.rowVersion },
      }));
    },
    onSettled: () => cache.invalidateQueries({ queryKey: ['admin', 'users'] }),
    onSuccess: (updated) => setNotice(`${updated.name} · ${accountStatus[updated.status]}`),
  });

  const error = mutation.error instanceof CarrierError ? mutation.error : undefined;
  const message = error?.details?.code === 'ACCOUNT_HAS_OPEN_WORK'
    ? 'Resolve open trips and pending/active bookings before suspension' : error?.message ?? '';
  const explanation: Record<string, string> = {
    'Cannot suspend the last active administrator': 'บัญชีนี้เป็นบัญชีผู้ดูแลระบบที่ยังใช้งานได้บัญชีสุดท้าย จึงระงับไม่ได้',
    'Administrators cannot suspend their own accounts': 'ผู้ดูแลระบบระงับบัญชีของตนเองไม่ได้',
    'Resolve open trips and pending/active bookings before suspension': 'ต้องจัดการเที่ยวรถที่เปิดรับงานและการจองที่ยังค้างอยู่ก่อนระงับบัญชี',
  };

  return <div className="carrier-flow">
    <PageTitle title="จัดการบัญชีผู้ใช้" />
    {notice && <p role="status">{notice}</p>}
    {mutation.error && (explanation[message] ? <p role="alert" className="form-error">{explanation[message]}</p>
      : <ErrorNote error={mutation.error} />)}
    <AdminList name="users" statuses={accountStatus}
      fetchPage={async (query, signal) => read(await session.api.GET('/api/v1/admin/users', { params: { query }, signal }))}
      row={(user) => {
        const suspend = user.status === 'ACTIVE';
        const label = suspend ? 'ระงับบัญชี' : 'เปิดใช้งานอีกครั้ง';
        return <>
          <div><strong>{user.name}</strong><span>{accountRole[user.role]} · #{user.id}</span></div>
          <div><span>{user.email}</span><span>{user.phone}</span></div>
          <span className="carrier-badge">{accountStatus[user.status]}</span>
          <button type="button" className="carrier-secondary" disabled={mutation.isPending}
            aria-label={`${label} ${user.name}`} onClick={() => {
              if (!window.confirm(`${label} ${user.name}?${suspend ? ' ผู้ใช้นี้จะเข้าใช้งานระบบไม่ได้' : ''}`)) return;
              setNotice('');
              mutation.mutate(user);
            }}>{label}</button>
        </>;
      }} />
  </div>;
}
