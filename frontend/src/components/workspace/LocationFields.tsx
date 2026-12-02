import { lazy, Suspense, useState } from 'react';
import { coordinate, Field } from '../../features/carrier/shared';
import type { Schema } from '../../features/carrier/shared';

const PointMap = lazy(() => import('../../features/carrier/PointMap'));

export function LocationFields({ prefix, label, value }: { prefix: string; label: string; value?: Schema['LocationInput'] }) {
  const [lat, setLat] = useState(value?.latitude ?? '');
  const [lon, setLon] = useState(value?.longitude ?? '');
  const [show, setShow] = useState(false);
  const pointValid = lat !== '' && lon !== '' && Number.isFinite(+lat) && Number.isFinite(+lon) &&
    Math.abs(+lat) <= 90 && Math.abs(+lon) <= 180;
  const point: [number, number] = pointValid ? [+lat, +lon] : [13.75, 100.5];
  return <fieldset className="carrier-location">
    <legend>{label}</legend>
    <Field label="ชื่อสถานที่" name={prefix + 'Label'} value={value?.label} maxLength={255} />
    <div className="carrier-form-columns">
      <label>ละติจูด<input name={prefix + 'Lat'} pattern={coordinate} inputMode="decimal" value={lat} onChange={(e) => setLat(e.target.value)} required /></label>
      <label>ลองจิจูด<input name={prefix + 'Lon'} pattern={coordinate} inputMode="decimal" value={lon} onChange={(e) => setLon(e.target.value)} required /></label>
    </div>
    <button className="carrier-secondary" type="button" aria-expanded={show} onClick={() => setShow(!show)}>
      {show ? 'ซ่อนแผนที่' : 'เลือกพิกัดบนแผนที่'}
    </button>
    {show && <>
      <p>แตะที่ตำแหน่งเพื่อกรอกพิกัด หรือกรอกในช่องด้านบน</p>
      <Suspense fallback={<p role="status">กำลังเปิดแผนที่…</p>}>
        <PointMap point={point} showMarker={pointValid}
          onPick={(latitude, longitude) => { setLat(latitude.toFixed(6)); setLon(longitude.toFixed(6)); }} />
      </Suspense>
    </>}
  </fieldset>;
}

export const bangkokInput = (instant?: string) =>
  instant ? new Date(new Date(instant).getTime() + 7 * 3600_000).toISOString().slice(0, 16) : '';
export const utc = (local: string, existing?: string) =>
  existing && bangkokInput(existing) === local ? existing : new Date(local + ':00+07:00').toISOString();
