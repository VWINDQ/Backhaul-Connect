import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { session } from '../auth/Account';
import { Back, decimal, ErrorNote, Field, formData, PageTitle, Pagination, QueryState, read, useCarrierMutation } from './shared';
import type { Schema } from './shared';

const types: Record<Schema['VehicleType'], string> = { TRUCK: 'รถบรรทุก', PICKUP_TRUCK: 'รถกระบะ' };
const cargo: Record<Schema['CargoCategory'], string> = { GENERAL: 'สินค้าทั่วไป', AGRICULTURAL: 'สินค้าเกษตร' };

export function Vehicles() {
  const [page, change] = useState(0);
  const list = useQuery({
    queryKey: ['carrier', 'vehicles', page],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/vehicles', { params: { query: { page } }, signal })),
  });
  return <>
    <PageTitle title="ยานพาหนะ"><Link className="carrier-action" to="new">เพิ่มรถ</Link></PageTitle>
    <QueryState pending={list.isPending} error={list.error} retry={() => void list.refetch()} />
    {list.data && <>
      <div className="carrier-items">
        {!list.data.items.length && <p>ยังไม่มีรถในรายการนี้</p>}
        {list.data.items.map((vehicle) => <Link className="carrier-row" key={vehicle.id} to={vehicle.id}>
          <strong>{vehicle.licensePlate}</strong><span>{types[vehicle.vehicleType]}</span>
          <span>{vehicle.maximumCapacity.weightKg} kg · {vehicle.maximumCapacity.volumeM3} m³</span>
          <span className="carrier-badge">{vehicle.active ? 'เปิดใช้งาน' : 'ปิดใช้งาน'}</span>
        </Link>)}
      </div>
      <Pagination {...list.data} change={change} />
    </>}
  </>;
}

export function VehiclePage({ mode }: { mode: 'new' | 'detail' | 'edit' }) {
  const id = useParams().id ?? '';
  const vehicle = useQuery({
    queryKey: ['carrier', 'vehicle', id], enabled: mode !== 'new' && !!id,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/vehicles/{id}', { params: { path: { id } }, signal })),
  });
  const navigate = useNavigate();
  const deactivate = useCarrierMutation(async (data: Schema['VehicleView']) =>
    read(await session.api.POST('/api/v1/vehicles/{id}/deactivate', {
      params: { path: { id: data.id } }, body: { rowVersion: data.rowVersion },
    })),
  );
  if (mode === 'new') return <VehicleForm />;
  const item = vehicle.data;
  if (!item) return <><Back to="/carrier/vehicles" /><QueryState pending={vehicle.isPending} error={vehicle.error} retry={() => void vehicle.refetch()} /></>;
  if (mode === 'edit') return <VehicleForm key={item.rowVersion} item={item} />;
  return <>
    <PageTitle title={item.licensePlate}><Back to="/carrier/vehicles" /></PageTitle>
    <section className="carrier-card">
      <p>{types[item.vehicleType]} · {item.active ? 'เปิดใช้งาน' : 'ปิดใช้งาน'}</p>
      <p>รองรับ {item.maximumCapacity.weightKg} kg / {item.maximumCapacity.volumeM3} m³</p>
      <p>{item.supportedCargo.map((category) => cargo[category]).join(' · ')}</p>
      <ErrorNote error={deactivate.error} />
      {item.active && <div className="carrier-actions">
        <button className="carrier-action" onClick={() => void navigate('edit')}>แก้ไขรถ</button>
        <button className="carrier-secondary" disabled={deactivate.isPending} onClick={() => {
          if (window.confirm('ยืนยันปิดใช้งานรถคันนี้หรือไม่?')) deactivate.mutate(item);
        }}>ปิดใช้งาน</button>
      </div>}
    </section>
  </>;
}

function VehicleForm({ item }: { item?: Schema['VehicleView'] }) {
  const navigate = useNavigate();
  const save = useCarrierMutation(async (body: Schema['VehicleInput']) => {
    if (item) {
      return read(await session.api.PATCH('/api/v1/vehicles/{id}', {
        params: { path: { id: item.id } }, body: { ...body, rowVersion: item.rowVersion },
      }));
    }
    return read(await session.api.POST('/api/v1/vehicles', { body }));
  }, () => void navigate(item ? `/carrier/vehicles/${item.id}` : '/carrier/vehicles'));
  const [choiceError, setChoiceError] = useState(false);
  return <>
    <PageTitle title={item ? 'แก้ไขรถ' : 'เพิ่มรถ'}><Back to="/carrier/vehicles" /></PageTitle>
    <form className="carrier-card carrier-form" onSubmit={(event) => {
      const checked = new FormData(event.currentTarget).getAll('cargo') as Schema['CargoCategory'][];
      const get = formData(event);
      setChoiceError(!checked.length);
      if (checked.length) save.mutate({
        licensePlate: get('plate'),
        vehicleType: get('type') as Schema['VehicleType'],
        maximumCapacity: { weightKg: get('weight'), volumeM3: get('volume') },
        supportedCargo: checked,
      });
    }}>
      <Field label="ทะเบียนรถ" name="plate" value={item?.licensePlate} maxLength={32} />
      <label>ประเภทรถ<select name="type" defaultValue={item?.vehicleType}>{Object.entries(types).map(([key, text]) => <option key={key} value={key}>{text}</option>)}</select></label>
      <Field label="น้ำหนักบรรทุกสูงสุด (kg)" name="weight" pattern={decimal} value={item?.maximumCapacity.weightKg} />
      <Field label="ปริมาตรบรรทุกสูงสุด (m³)" name="volume" pattern={decimal} value={item?.maximumCapacity.volumeM3} />
      <fieldset><legend>ประเภทสินค้าที่รองรับ</legend>
        {Object.entries(cargo).map(([key, text]) => <label className="carrier-check" key={key}>
          <input type="checkbox" name="cargo" value={key} defaultChecked={item?.supportedCargo.some((type) => type === key)} /> {text}
        </label>)}
      </fieldset>
      {choiceError && <p role="alert">เลือกประเภทสินค้าอย่างน้อย 1 รายการ</p>}
      <ErrorNote error={save.error} />
      <button className="carrier-action" disabled={save.isPending}>{save.isPending ? 'กำลังบันทึก…' : 'บันทึกรถ'}</button>
    </form>
  </>;
}
