import type { ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router';
import { z } from 'zod';
import { createSessionClient } from '../../api/client/session';
import type { components } from '../../api/generated/phase5';
import type { QueryClient } from '@tanstack/react-query';

type User = components['schemas']['UserView'];
type ErrorBody = components['schemas']['ErrorBody'];
const viewerKey = ['viewer'] as const;
let cache: QueryClient | undefined;

export const session = createSessionClient(undefined, () => {
  cache?.removeQueries({ predicate: (query) => query.queryKey[0] !== viewerKey[0] });
  cache?.setQueryData(viewerKey, null);
});

const roleHome: Record<User['role'], string> = {
  CARRIER: '/carrier', SHIPPER: '/shipper', ADMINISTRATOR: '/admin',
};

class AccountError extends Error {
  constructor(public readonly body?: ErrorBody) {
    super(body?.message ?? 'ไม่สามารถเชื่อมต่อได้ กรุณาลองใหม่');
  }
}

function useViewer() {
  const client = useQueryClient();
  cache = client;
  return useQuery({
    queryKey: viewerKey,
    queryFn: async () => {
      const result = await session.api.GET('/api/v1/me');
      if (result.response.status === 401) return null;
      if (!result.data) throw new AccountError(result.error);
      return result.data;
    },
  });
}

function Feedback({ error }: { error: unknown }) {
  if (!error) return null;
  return <div className="form-error" role="alert">
    {error instanceof Error ? error.message : 'เกิดข้อผิดพลาด'}
    {error instanceof AccountError && error.body?.traceId && <small>Trace ID {error.body.traceId}</small>}
  </div>;
}

const loginSchema = z.object({
  email: z.email('กรอกอีเมลให้ถูกต้อง').max(254),
  password: z.string().min(1, 'กรอกรหัสผ่าน'),
});
const registerSchema = loginSchema.extend({
  name: z.string().trim().min(1, 'กรอกชื่อ').max(120),
  phone: z.string().trim().min(1, 'กรอกเบอร์โทรศัพท์').max(32),
  password: z.string().min(8, 'ใช้รหัสผ่านอย่างน้อย 8 ตัวอักษร')
    .refine((value) => new TextEncoder().encode(value).length <= 72, 'รหัสผ่านยาวเกินไป'),
  role: z.enum(['CARRIER', 'SHIPPER']),
});
type Credentials = z.infer<typeof registerSchema>;

export function Authentication({ flow }: { flow: 'login' | 'register' }) {
  const create = flow === 'register';
  const [search] = useSearchParams();
  const location = useLocation();
  const registered = (location.state as { registered?: boolean } | null)?.registered;
  const initialRole = search.get('role') === 'carrier' ? 'CARRIER' : 'SHIPPER';
  const viewer = useViewer();
  const client = useQueryClient();
  const navigate = useNavigate();
  const { register, handleSubmit, setError, formState: { errors } } =
    useForm<Credentials>({ defaultValues: { role: initialRole } });
  const mutation = useMutation({
    mutationFn: async (values: Credentials) => {
      const parsed = (create ? registerSchema : loginSchema).safeParse(values);
      if (!parsed.success) {
        for (const issue of parsed.error.issues) {
          const field = String(issue.path[0]) as keyof Credentials;
          setError(field, { message: issue.message }, { shouldFocus: issue === parsed.error.issues[0] });
        }
        return;
      }
      if (create) {
        const result = await session.api.POST('/api/v1/auth/register', { body: registerSchema.parse(values) });
        if (!result.response.ok) throw new AccountError(result.error);
        await navigate('/login', { state: { registered: true } });
      } else {
        const result = await session.login(loginSchema.parse(values));
        if (!result.data) throw new AccountError(result.error);
        client.setQueryData(viewerKey, result.data);
        await navigate(roleHome[result.data.role], { replace: true });
      }
    },
    onError(error) {
      if (error instanceof AccountError) {
        const known = new Set(['email', 'password', 'name', 'phone', 'role']);
        for (const field of error.body?.fieldErrors ?? []) {
          if (known.has(field.field)) setError(field.field as keyof Credentials, { message: field.message });
        }
      }
    },
  });
  if (viewer.data) return <Navigate to={roleHome[viewer.data.role]} replace />;

  return <main id="main" tabIndex={-1} className="container account-page">
    <section className="account-card">
      <h1>{create ? 'สร้างบัญชี' : 'เข้าสู่ระบบ'}</h1>
      {!create && registered && <p role="status">สมัครสมาชิกแล้ว เข้าสู่ระบบเพื่อเริ่มใช้งาน</p>}
      <Feedback error={mutation.error} />
      <form noValidate onSubmit={handleSubmit((values) => mutation.mutate(values))}>
        {create && <>
          <label>บทบาท<select {...register('role')}><option value="SHIPPER">ผู้ส่งสินค้า</option><option value="CARRIER">ผู้ขนส่ง</option></select></label>
          <label>ชื่อ<input autoComplete="name" {...register('name')} aria-invalid={!!errors.name} aria-describedby={errors.name ? "name-error" : undefined} /></label>{errors.name && <small id="name-error">{errors.name.message}</small>}
          <label>เบอร์โทรศัพท์<input type="tel" autoComplete="tel" {...register('phone')} aria-invalid={!!errors.phone} aria-describedby={errors.phone ? "phone-error" : undefined} /></label>{errors.phone && <small id="phone-error">{errors.phone.message}</small>}
        </>}
        <label>อีเมล<input type="email" autoComplete="email" {...register('email')} aria-invalid={!!errors.email} aria-describedby={errors.email ? "email-error" : undefined} /></label>{errors.email && <small id="email-error">{errors.email.message}</small>}
        <label>รหัสผ่าน<input type="password" autoComplete={create ? 'new-password' : 'current-password'} {...register('password')} aria-invalid={!!errors.password} aria-describedby={errors.password ? "password-error" : undefined} /></label>{errors.password && <small id="password-error">{errors.password.message}</small>}
        <button className="primary" disabled={mutation.isPending} type="submit">{mutation.isPending ? 'กำลังดำเนินการ…' : create ? 'สมัครสมาชิก' : 'เข้าสู่ระบบ'}</button>
      </form>
      <Link to={create ? '/login' : '/register'}>{create ? 'มีบัญชีแล้ว เข้าสู่ระบบ' : 'สมัครสมาชิก'}</Link>
    </section>
  </main>;
}

function EditProfile({ user, onLogout }: { user: User; onLogout: () => void }) {
  const client = useQueryClient();
  const { register, handleSubmit } = useForm({ defaultValues: { name: user.name, phone: user.phone } });
  const save = useMutation({
    mutationFn: async (values: { name: string; phone: string }) => {
      const result = await session.api.PATCH('/api/v1/me', { body: { ...values, rowVersion: user.rowVersion } });
      if (!result.data) {
        if (result.response.status === 409) void client.invalidateQueries({ queryKey: viewerKey });
        throw new AccountError(result.error);
      }
      client.setQueryData(viewerKey, result.data);
    },
  });
  return <section className="account-card">
    <h1>โปรไฟล์</h1>
    <p>{user.email}</p>
    <Feedback error={save.error} />
    {save.isSuccess && <p role="status">บันทึกโปรไฟล์แล้ว</p>}
    <form onSubmit={handleSubmit((values) => save.mutate(values))}>
      <label>ชื่อ<input required maxLength={120} {...register('name')} /></label>
      <label>เบอร์โทรศัพท์<input type="tel" required maxLength={32} {...register('phone')} /></label>
      <button className="primary" disabled={save.isPending} type="submit">บันทึก</button>
    </form>
    <button type="button" onClick={onLogout} disabled={save.isPending}>ออกจากระบบ</button>
  </section>;
}

export function AccountArea({ role }: { role?: User['role'] }) {
  const viewer = useViewer();
  const logout = useMutation({
    mutationFn: async () => {
      const result = await session.logout();
      if (!result.response.ok && result.response.status !== 401) throw new AccountError(result.error);
    },
  });
  if (viewer.isPending) return <main id="main" tabIndex={-1} className="container" aria-busy="true">กำลังตรวจสอบบัญชี…</main>;
  if (viewer.isError) return <main id="main" tabIndex={-1} className="container"><Feedback error={viewer.error} /><button type="button" onClick={() => void viewer.refetch()}>ลองใหม่</button></main>;
  if (!viewer.data) return <Navigate to="/login" replace />;
  if (role && role !== viewer.data.role) return <Navigate to={roleHome[viewer.data.role]} replace />;
  return <main id="main" tabIndex={-1} className="container account-page">
    <Feedback error={logout.error} />
    <Link className="carrier-secondary" to={roleHome[viewer.data.role]}>กลับหน้าภาพรวม</Link>
    <EditProfile user={viewer.data} onLogout={() => logout.mutate()} />
  </main>;
}


export function RoleGuard({ role, children }: { role: User['role']; children: ReactNode }) {
  const viewer = useViewer();
  if (viewer.isPending) return <main id="main" tabIndex={-1} className="container"><span role="status">กำลังตรวจสอบบัญชี…</span></main>;
  if (viewer.isError) return <main id="main" tabIndex={-1} className="container"><Feedback error={viewer.error} /><button type="button" onClick={() => void viewer.refetch()}>ลองใหม่</button></main>;
  if (!viewer.data) return <Navigate to="/login" replace />;
  if (viewer.data.role !== role) return <Navigate to={roleHome[viewer.data.role]} replace />;
  return children;
}
