import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { bangkokInput, LocationFields, utc } from '../../components/workspace/LocationFields';
import { session } from '../auth/Account';
import { Back, decimal, ErrorNote, Field, formData, money, PageTitle, Pagination, QueryState, read, timeLabel, useCarrierMutation } from '../carrier/shared';
import type { Schema } from '../carrier/shared';

export const requestStatus: Record<Schema['RequestStatus'], string> = {
  OPEN: 'เปิดรับรถ', PENDING_BOOKING: 'รอตอบกลับการจอง', BOOKED: 'จองแล้ว',
  IN_TRANSIT: 'กำลังขนส่ง', COMPLETED: 'เสร็จสิ้น', CANCELLED: 'ยกเลิก', EXPIRED: 'หมดเวลา',
};

export function useShipment(id: string) {
  return useQuery({
    queryKey: ['shipper', 'request', id], enabled: !!id,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/requests/{id}', { params: { path: { id } }, signal })),
  });
}

export function Requests() {
  const [page, change] = useState(0);
  const [status, setStatus] = useState<Schema['RequestStatus'] | ''>('');
  const list = useQuery({
    queryKey: ['shipper', 'requests', page, status],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/requests', {
      params: { query: { page, status: status || undefined } }, signal,
    })),
  });
  return <>
    <PageTitle title="คำร้องของฉัน"><Link to="new" className="carrier-action">สร้างคำร้อง</Link></PageTitle>
    <label className="carrier-filter">สถานะคำร้อง<select value={status} onChange={(event) => {
      change(0); setStatus(event.target.value as typeof status);
    }}><option value="">ทั้งหมด</option>{Object.entries(requestStatus).map(([key, label]) =>
      <option key={key} value={key}>{label}</option>)}</select></label>
    <QueryState pending={list.isPending} error={list.error} retry={() => void list.refetch()} />
    {list.data && <>
      <div className="carrier-items">
        {list.data.items.length === 0 && <p>ไม่มีคำร้องในสถานะนี้</p>}
        {list.data.items.map((item) => <Link className="carrier-row" key={item.id} to={item.id}>
          <strong>{item.cargo.name}</strong>
          <span>{item.pickup.label} → {item.dropoff.label}</span>
          <span>{timeLabel(item.latestPickupAt)}</span>
          <span className="carrier-badge">{requestStatus[item.status]}</span>
        </Link>)}
      </div>
      <Pagination {...list.data} change={change} />
    </>}
  </>;
}

export function RequestPage({ mode }: { mode: 'new' | 'detail' | 'edit' }) {
  const id = useParams().id ?? '';
  const request = useShipment(id);
  const cancel = useCarrierMutation(async (item: Schema['RequestView']) =>
    read(await session.api.POST('/api/v1/requests/{id}/cancel', {
      params: { path: { id: item.id } }, body: { rowVersion: item.rowVersion },
    })), undefined, 'shipper');
  if (mode === 'new') return <RequestForm />;
  const item = request.data;
  if (!item) return <><Back to="/shipper/requests" /><QueryState pending={request.isPending} error={request.error} retry={() => void request.refetch()} /></>;
  if (mode === 'edit' && item.status === 'OPEN') return <RequestForm key={item.rowVersion} item={item} />;
  return <>
    <PageTitle title={item.cargo.name}><Back to="/shipper/requests" /></PageTitle>
    <section className="carrier-card carrier-flow">
      <p><span className="carrier-badge">{requestStatus[item.status]}</span></p>
      <h2>{item.pickup.label} → {item.dropoff.label}</h2>
      <p>{item.cargo.capacity.weightKg} kg · {item.cargo.capacity.volumeM3} m³ · งบ {item.budgetThb} บาท</p>
      <p>รับ {timeLabel(item.earliestPickupAt)} ถึง {timeLabel(item.latestPickupAt)}</p>
      <p>ส่งภายใน {timeLabel(item.deliveryDeadlineAt)} · ยอมอ้อม {item.maxDetourKm} km</p>
      <ErrorNote error={cancel.error} />
      {item.status === 'OPEN' && <div className="carrier-actions">
        <Link className="carrier-action" to={`/shipper/requests/${id}/matches`}>หาเที่ยวรถ</Link>
        <Link className="carrier-secondary" to={`/shipper/requests/${id}/edit`}>แก้ไขคำร้อง</Link>
        <button className="carrier-secondary" disabled={cancel.isPending} onClick={() => {
          if (window.confirm('ยืนยันยกเลิกคำร้องนี้หรือไม่?')) cancel.mutate(item);
        }}>ยกเลิกคำร้อง</button>
      </div>}
    </section>
  </>;
}

function RequestForm({ item }: { item?: Schema['RequestView'] }) {
  const navigate = useNavigate();
  const [invalid, setInvalid] = useState('');
  const save = useCarrierMutation(async (body: Schema['RequestInput']) =>
    read(item ? await session.api.PATCH('/api/v1/requests/{id}', {
      params: { path: { id: item.id } }, body: { ...body, rowVersion: item.rowVersion },
    }) : await session.api.POST('/api/v1/requests', { body })),
  () => void navigate(item ? `/shipper/requests/${item.id}` : '/shipper/requests'), 'shipper');

  return <>
    <PageTitle title={item ? 'แก้ไขคำร้อง' : 'สร้างคำร้องขนส่ง'}><Back to="/shipper/requests" /></PageTitle>
    <form className="carrier-card carrier-form" onSubmit={(event) => {
      const flags = new FormData(event.currentTarget);
      const get = formData(event);
      const point = (key: string) => ({
        label: get(key + 'Label'), latitude: get(key + 'Lat'), longitude: get(key + 'Lon'),
      });
      const pickup = point('pickup');
      const dropoff = point('dropoff');
      if ([pickup, dropoff].some(({ latitude, longitude }) => Math.abs(+latitude) > 90 || Math.abs(+longitude) > 180)) {
        setInvalid('ละติจูดต้องอยู่ระหว่าง −90 ถึง 90 และลองจิจูดระหว่าง −180 ถึง 180'); return;
      }
      const earliest = utc(get('earliest'), item?.earliestPickupAt);
      const latest = utc(get('latest'), item?.latestPickupAt);
      const deadline = utc(get('deadline'), item?.deliveryDeadlineAt);
      if (get('earliest') > get('latest') || get('latest') >= get('deadline')) {
        setInvalid('เวลารับเร็วที่สุดต้องไม่เกินเวลารับช้าที่สุด และกำหนดส่งต้องมาหลังเวลารับ'); return;
      }
      if (flags.has('cold') || flags.has('hazard')) {
        setInvalid('ระบบยังไม่รองรับสินค้าที่ต้องควบคุมอุณหภูมิหรือสินค้าอันตราย'); return;
      }
      setInvalid('');
      save.mutate({
        cargo: {
          name: get('name'), category: get('category') as Schema['CargoCategory'],
          capacity: { weightKg: get('weight'), volumeM3: get('volume') },
          requiresTemperatureControl: false, isHazardous: false,
        },
        pickup, dropoff, earliestPickupAt: earliest, latestPickupAt: latest, deliveryDeadlineAt: deadline,
        budgetThb: get('budget'), maxDetourKm: get('detour'),
      });
    }}>
      <div className="carrier-form-columns">
        <Field label="ชื่อสินค้า" name="name" maxLength={120} value={item?.cargo.name} />
        <label>ประเภทสินค้า<select name="category" defaultValue={item?.cargo.category}>
          <option value="GENERAL">สินค้าทั่วไป</option><option value="AGRICULTURAL">สินค้าเกษตร</option>
        </select></label>
        <Field label="น้ำหนัก (kg)" name="weight" pattern={decimal} value={item?.cargo.capacity.weightKg} />
        <Field label="ปริมาตร (m³)" name="volume" pattern={decimal} value={item?.cargo.capacity.volumeM3} />
      </div>
      <fieldset><legend>ลักษณะสินค้า</legend>
        <label className="carrier-check"><input type="checkbox" name="cold" defaultChecked={item?.cargo.requiresTemperatureControl} /> ต้องควบคุมอุณหภูมิ</label>
        <label className="carrier-check"><input type="checkbox" name="hazard" defaultChecked={item?.cargo.isHazardous} /> เป็นสินค้าอันตราย</label>
        <p>ระบบรองรับสินค้าทั่วไปและสินค้าเกษตรที่ปลอดภัยและไม่ต้องควบคุมอุณหภูมิ</p>
      </fieldset>
      <div className="carrier-form-columns">
        <LocationFields prefix="pickup" label="จุดรับ" value={item?.pickup} />
        <LocationFields prefix="dropoff" label="จุดส่ง" value={item?.dropoff} />
        <Field label="รับเร็วที่สุด (เวลาไทย)" name="earliest" type="datetime-local" value={bangkokInput(item?.earliestPickupAt)} />
        <Field label="รับช้าที่สุด (เวลาไทย)" name="latest" type="datetime-local" value={bangkokInput(item?.latestPickupAt)} />
        <Field label="ส่งภายใน (เวลาไทย)" name="deadline" type="datetime-local" value={bangkokInput(item?.deliveryDeadlineAt)} />
        <Field label="งบสูงสุด (บาท)" name="budget" pattern={money} value={item?.budgetThb} />
        <Field label="ระยะอ้อมสูงสุด (km)" name="detour" pattern={decimal} value={item?.maxDetourKm} />
      </div>
      {invalid && <p role="alert">{invalid}</p>}
      <ErrorNote error={save.error} />
      <button className="carrier-action" disabled={save.isPending}>{save.isPending ? 'กำลังบันทึก…' : 'บันทึกคำร้อง'}</button>
    </form>
  </>;
}
