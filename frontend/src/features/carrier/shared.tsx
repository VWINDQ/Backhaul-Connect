import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { FormEvent, ReactNode } from 'react';
import { Link } from 'react-router';
import type { components } from '../../api/generated/phase5';

type ErrorBody = components['schemas']['ErrorBody'];
type Result<T> = { data?: T; error?: ErrorBody; response: Response };
export type Schema = components['schemas'];

export class CarrierError extends Error {
  constructor(public readonly details?: ErrorBody) {
    super(details?.message || 'เชื่อมต่อระบบไม่สำเร็จ กรุณาลองใหม่');
  }
}

export function read<T>(result: Result<T>): T {
  if (result.data !== undefined) return result.data;
  throw new CarrierError(result.error);
}

export function useCarrierMutation<T>(work: (value: T) => Promise<unknown>, done?: () => void, scope = 'carrier') {
  const cache = useQueryClient();
  return useMutation({
    mutationFn: work,
    onSettled: () => cache.invalidateQueries({ queryKey: [scope] }),
    onSuccess: () => done?.(),
  });
}

export function ErrorNote({ error }: { error: unknown }) {
  if (!error) return null;
  return <div role="alert" className="form-error">
    {error instanceof CarrierError ? error.message : 'ติดต่อระบบไม่สำเร็จ กรุณาลองใหม่'}
    {error instanceof CarrierError && <>
      {error.details?.fieldErrors.map(({ field, message }, i) => <small key={i}>{field}: {message}</small>)}
      {error.details?.traceId && <small>Trace ID {error.details.traceId}</small>}
    </>}
  </div>;
}

export function QueryState({ pending, error, retry }: {
  pending: boolean; error: unknown; retry?: () => void;
}) {
  if (pending) return <p role="status">กำลังโหลดข้อมูล…</p>;
  return error ? <><ErrorNote error={error} />{retry && <button className="carrier-secondary" onClick={retry}>ลองใหม่</button>}</> : null;
}

export function PageTitle({ title, children }: { title: string; children?: ReactNode }) {
  return <div className="carrier-page-title"><h1>{title}</h1>{children}</div>;
}

export function Pagination({ page, size, total, change }: {
  page: number; size: number; total: number; change: (page: number) => void;
}) {
  return <nav className="carrier-pager" aria-label="หน้ารายการ">
    <button className="carrier-secondary" disabled={!page} onClick={() => change(page - 1)}>ก่อนหน้า</button>
    <span>หน้า {page + 1} / {Math.max(1, Math.ceil(total / size))} · {total} รายการ</span>
    <button className="carrier-secondary" disabled={(page + 1) * size >= total} onClick={() => change(page + 1)}>ถัดไป</button>
  </nav>;
}

export function Field({ label, name, value, type = 'text', required = true, maxLength, pattern }: {
  label: string; name: string; value?: string; type?: string; required?: boolean; maxLength?: number; pattern?: string;
}) {
  return <label>{label}<input name={name} defaultValue={value} type={type} required={required} maxLength={maxLength} pattern={pattern} inputMode={pattern ? 'decimal' : undefined} /></label>;
}

export function formData(event: FormEvent<HTMLFormElement>) {
  event.preventDefault();
  const data = new FormData(event.currentTarget);
  return (name: string) => String(data.get(name) ?? '').trim();
}

export const decimal = '[0-9]+([.][0-9]{1,3})?';
export const money = '[0-9]+([.][0-9]{1,2})?';
export const coordinate = '-?[0-9]+([.][0-9]{1,6})?';
const thaiTime = new Intl.DateTimeFormat('th-TH-u-ca-gregory', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Bangkok',
});
export const timeLabel = (value: string) => thaiTime.format(new Date(value));
export const tripStatus: Record<Schema['TripStatus'], string> = {
  OPEN: 'เปิดรับงาน', RESERVED: 'จองแล้ว', IN_PROGRESS: 'กำลังขนส่ง',
  COMPLETED: 'เสร็จสิ้น', CANCELLED: 'ยกเลิก', EXPIRED: 'หมดเวลา',
};

export function Back({ to }: { to: string }) {
  return <Link to={to} className="carrier-secondary">กลับไปรายการ</Link>;
}
