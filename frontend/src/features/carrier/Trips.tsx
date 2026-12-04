import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { bangkokInput, LocationFields, utc } from '../../components/workspace/LocationFields';
import { session } from '../auth/Account';
import { Back, decimal, ErrorNote, Field, formData, money, PageTitle, Pagination, QueryState, read, timeLabel, tripStatus, useCarrierMutation } from './shared';
import type { Schema } from './shared';

export function Trips() {
  const [page, change] = useState(0);
  const [status, setStatus] = useState<Schema['TripStatus'] | ''>('');
  const list = useQuery({
    queryKey: ['carrier', 'trips', page, status],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/trips', {
      params: { query: { page, status: status || undefined } }, signal,
    })),
  });
  return <>
    <PageTitle title="เที่ยวรถของฉัน"><Link className="carrier-action" to="new">ประกาศเที่ยวรถ</Link></PageTitle>
    <label className="carrier-filter">สถานะเที่ยวรถ <select value={status} onChange={(event) => {
      change(0); setStatus(event.target.value as typeof status);
    }}><option value="">ทั้งหมด</option>{Object.entries(tripStatus).map(([key, title]) =>
      <option key={key} value={key}>{title}</option>)}</select></label>
    <QueryState pending={list.isPending} error={list.error} retry={() => void list.refetch()} />
    {list.data && <>
      <div className="carrier-items">
        {!list.data.items.length && <p>ยังไม่มีเที่ยวรถในสถานะนี้</p>}
        {list.data.items.map((trip) => <Link className="carrier-row" to={trip.id} key={trip.id}>
          <strong>{trip.origin.label} → {trip.destination.label}</strong><span>{timeLabel(trip.departureAt)}</span>
          <span>{trip.remainingCapacity.weightKg} kg · {trip.remainingCapacity.volumeM3} m³</span>
          <span className="carrier-badge">{tripStatus[trip.status]}</span>
        </Link>)}
      </div>
      <Pagination {...list.data} change={change} />
    </>}
  </>;
}

export function TripPage({ mode }: { mode: 'new' | 'detail' | 'edit' }) {
  const id = useParams().id ?? '';
  const query = useQuery({
    queryKey: ['carrier', 'trip', id], enabled: mode !== 'new' && !!id,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/trips/{id}', { params: { path: { id } }, signal })),
  });
  const cancel = useCarrierMutation(async (trip: Schema['TripView']) =>
    read(await session.api.POST('/api/v1/trips/{id}/cancel', {
      params: { path: { id: trip.id } }, body: { rowVersion: trip.rowVersion },
    })),
  );
  if (mode === 'new') return <TripForm />;
  const trip = query.data;
  if (!trip) return <><Back to="/carrier/trips" /><QueryState pending={query.isPending} error={query.error} retry={() => void query.refetch()} /></>;
  if (mode === 'edit' && trip.status === 'OPEN') return <TripForm key={trip.rowVersion} trip={trip} />;
  return <>
    <PageTitle title={`${trip.origin.label} → ${trip.destination.label}`}><Back to="/carrier/trips" /></PageTitle>
    <section className="carrier-card carrier-flow">
      <p><span className="carrier-badge">{tripStatus[trip.status]}</span></p>
      <p>ออกเดินทาง {timeLabel(trip.departureAt)} · ถึงไม่เกิน {timeLabel(trip.latestArrivalAt)}</p>
      <p>ความจุที่ประกาศ {trip.advertisedCapacity.weightKg} kg / {trip.advertisedCapacity.volumeM3} m³</p>
      <p>ความจุที่เหลือ {trip.remainingCapacity.weightKg} kg / {trip.remainingCapacity.volumeM3} m³</p>
      <p>อ้อมได้สูงสุด {trip.maxDetourKm} km · ราคาเริ่มต้น {trip.basePriceThb} บาท · {trip.detourRateThbPerKm} บาท/km</p>
      {trip.status === 'OPEN' && <p>หมดเวลาเปิดรับเมื่อถึงเวลาออกเดินทาง</p>}
      <ErrorNote error={cancel.error} />
      {trip.status === 'OPEN' && <div className="carrier-actions">
        <Link className="carrier-action" to={`/carrier/trips/${trip.id}/edit`}>แก้ไขเที่ยวรถ</Link>
        <button className="carrier-secondary" disabled={cancel.isPending} onClick={() => {
          if (window.confirm('ยืนยันยกเลิกเที่ยวรถนี้หรือไม่?')) cancel.mutate(trip);
        }}>ยกเลิกเที่ยวรถ</button>
      </div>}
    </section>
  </>;
}

function TripForm({ trip }: { trip?: Schema['TripView'] }) {
  const navigate = useNavigate();
  const [page, change] = useState(0);
  const vehicles = useQuery({
    queryKey: ['carrier', 'vehicle-selector', page], enabled: !trip,
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/vehicles', {
      params: { query: { page, size: 100 } }, signal,
    })),
  });
  const save = useCarrierMutation(async (input: Schema['TripInput']) => {
    if (trip) {
      const { vehicleId: _, ...body } = input;
      void _;
      return read(await session.api.PATCH('/api/v1/trips/{id}', {
        params: { path: { id: trip.id } }, body: { ...body, rowVersion: trip.rowVersion },
      }));
    }
    return read(await session.api.POST('/api/v1/trips', { body: input }));
  }, () => void navigate(trip ? `/carrier/trips/${trip.id}` : '/carrier/trips'));
  const [invalid, setInvalid] = useState('');
  const departure = bangkokInput(trip?.departureAt);
  const arrival = bangkokInput(trip?.latestArrivalAt);
  const active = vehicles.data?.items.filter((vehicle) => vehicle.active) ?? [];
  return <>
    <PageTitle title={trip ? 'แก้ไขเที่ยวรถ' : 'ประกาศเที่ยวรถ'}><Back to="/carrier/trips" /></PageTitle>
    {!trip && <QueryState pending={vehicles.isPending} error={vehicles.error} retry={() => void vehicles.refetch()} />}
    <form className="carrier-card carrier-form" onSubmit={(event) => {
      const get = formData(event);
      const location = (prefix: string) => ({
        label: get(prefix + 'Label'), latitude: get(prefix + 'Lat'), longitude: get(prefix + 'Lon'),
      });
      const origin = location('origin');
      const destination = location('destination');
      if ([origin, destination].some(({ latitude, longitude }) => Math.abs(+latitude) > 90 || Math.abs(+longitude) > 180)) {
        setInvalid('ละติจูดต้องอยู่ระหว่าง −90 ถึง 90 และลองจิจูดระหว่าง −180 ถึง 180'); return;
      }
      if (get('departure') >= get('arrival')) { setInvalid('เวลาถึงต้องหลังเวลาออกเดินทาง'); return; }
      setInvalid('');
      save.mutate({
        vehicleId: trip?.vehicleId ?? get('vehicle'),
        origin, destination,
        departureAt: utc(get('departure'), trip?.departureAt),
        latestArrivalAt: utc(get('arrival'), trip?.latestArrivalAt),
        advertisedCapacity: { weightKg: get('weight'), volumeM3: get('volume') },
        maxDetourKm: get('detour'), basePriceThb: get('price'), detourRateThbPerKm: get('rate'),
        originalLoad: { weightKg: get('loadWeight') || null, volumeM3: get('loadVolume') || null },
      });
    }}>
      {trip ? <p>รถที่ใช้ในเที่ยวนี้ #{trip.vehicleId}</p> : <>
        <label>รถที่ใช้<select name="vehicle" required key={page} defaultValue=""><option value="" disabled>เลือกรถที่เปิดใช้งาน</option>
          {active.map((vehicle) => <option key={vehicle.id} value={vehicle.id}>{vehicle.licensePlate}</option>)}
        </select></label>
        {vehicles.data && vehicles.data.total > vehicles.data.size && <Pagination {...vehicles.data} change={change} />}
        {vehicles.data && !active.length && <p>หน้านี้ไม่มีรถที่เปิดใช้งาน <Link to="/carrier/vehicles/new">เพิ่มรถ</Link></p>}
      </>}
      <div className="carrier-form-columns">
        <LocationFields prefix="origin" label="ต้นทาง" value={trip?.origin} />
        <LocationFields prefix="destination" label="ปลายทาง" value={trip?.destination} />
        <Field label="ออกเดินทาง (เวลาไทย)" name="departure" type="datetime-local" value={departure} />
        <Field label="ถึงไม่เกิน (เวลาไทย)" name="arrival" type="datetime-local" value={arrival} />
        <Field label="น้ำหนักว่าง (kg)" name="weight" value={trip?.advertisedCapacity.weightKg} pattern={decimal} />
        <Field label="ปริมาตรว่าง (m³)" name="volume" value={trip?.advertisedCapacity.volumeM3} pattern={decimal} />
        <Field label="ระยะอ้อมสูงสุด (km)" name="detour" value={trip?.maxDetourKm} pattern={decimal} />
        <Field label="ราคาเริ่มต้น (บาท)" name="price" value={trip?.basePriceThb} pattern={money} />
        <Field label="อัตราต่อระยะอ้อม (บาท/km)" name="rate" value={trip?.detourRateThbPerKm} pattern={money} />
        <Field label="น้ำหนักที่มีอยู่ (kg) · ไม่บังคับ" name="loadWeight" required={false} value={trip?.originalLoad?.weightKg ?? undefined} pattern={decimal} />
        <Field label="ปริมาตรที่มีอยู่ (m³) · ไม่บังคับ" name="loadVolume" required={false} value={trip?.originalLoad?.volumeM3 ?? undefined} pattern={decimal} />
      </div>
      {invalid && <p role="alert">{invalid}</p>}
      <ErrorNote error={save.error} />
      <button className="carrier-action" disabled={save.isPending || (!trip && !active.length)}>
        {save.isPending ? 'กำลังบันทึก…' : 'บันทึกเที่ยวรถ'}
      </button>
    </form>
  </>;
}
