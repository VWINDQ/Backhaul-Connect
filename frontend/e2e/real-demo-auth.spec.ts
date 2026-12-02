import { checkResponsive } from './responsive';
import { readFileSync } from 'node:fs';
import { expect, test } from '@playwright/test';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires the isolated synthetic demo backend');

test('real session rotates CSRF and accepts concurrent authorized writes', async ({ page }) => {
  const settings = new Map(
    readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8')
      .split(/\r?\n/)
      .filter((line) => line.startsWith('BACKHAUL_DEMO_'))
      .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]),
  );
  const email = settings.get('BACKHAUL_DEMO_CARRIER_EMAIL');
  const password = settings.get('BACKHAUL_DEMO_CARRIER_PASSWORD');
  if (settings.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' ||
      !email?.endsWith('@example.invalid') || !password) {
    throw new Error('The isolated synthetic credentials are required');
  }

  let csrfRequests = 0;
  page.on('request', (request) => {
    if (new URL(request.url()).pathname === '/api/v1/auth/csrf') csrfRequests += 1;
  });
  const health = await page.request.get('/api/v1/health');
  expect(health.status()).toBe(200);

  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(email);
  await page.getByLabel('รหัสผ่าน').fill(password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(/\/carrier$/);
  await expect(page.getByRole('heading', { name: 'ภาพรวมผู้ขนส่ง' })).toBeVisible();
  expect(csrfRequests).toBe(2);

  const missing = await page.request.patch('/api/v1/me', { data: { name: 'Demo', rowVersion: '0' } });
  const invalid = await page.request.patch('/api/v1/me', {
    headers: { 'X-CSRF-TOKEN': 'invalid-demo-token' },
    data: { name: 'Demo', rowVersion: '0' },
  });
  expect(missing.status()).toBe(403);
  expect(invalid.status()).toBe(403);

  const codes = await page.evaluate(async () => {
    const moduleUrl = '/src/features/auth/Account.tsx';
    const { session } = await import(moduleUrl) as typeof import('../src/features/auth/Account');
    const requests = [1, 2].map((number) => session.api.POST('/api/v1/vehicles', {
      body: {
        licensePlate: `DEMO-${crypto.randomUUID().slice(0, 8)}-${number}`,
        vehicleType: 'TRUCK',
        maximumCapacity: { weightKg: '1000.000', volumeM3: '5.000' },
        supportedCargo: ['GENERAL'],
      },
    }));
    return (await Promise.all(requests)).map((result) => result.response.status);
  });
  expect(codes).toEqual([201, 201]);
  expect(csrfRequests).toBe(2);

  await page.getByRole('link', { name: 'โปรไฟล์' }).click();
  await checkResponsive(page, 'PG-03');
  const currentName = await page.getByLabel('ชื่อ', { exact: true }).inputValue();
  const updatedName = currentName.endsWith(' QA') ? currentName.slice(0, -3) : currentName + ' QA';
  await page.getByLabel('ชื่อ', { exact: true }).fill(updatedName);
  await page.getByRole('button', { name: 'บันทึก' }).click();
  await expect(page.getByRole('status')).toHaveText('บันทึกโปรไฟล์แล้ว');
  await page.getByRole('button', { name: 'ออกจากระบบ' }).click();
  await expect(page).toHaveURL(/\/login$/);
  expect((await page.request.get('/api/v1/me')).status()).toBe(401);
  await page.goto('/profile');
  await expect(page).toHaveURL(/\/login$/);
});

test('registers a synthetic Shipper and rejects an incorrect password', async ({ page }) => {
  expect((await page.request.get('/api/v1/health')).status()).toBe(200);
  const { randomUUID } = await import('node:crypto');
  const email = `phase6-${randomUUID()}@example.invalid`;
  const password = randomUUID();
  await page.goto('/register?role=shipper');
  await page.getByLabel('ชื่อ', { exact: true }).fill('Synthetic QA');
  await page.getByLabel('เบอร์โทรศัพท์').fill('+66812345678');
  await page.getByLabel('อีเมล').fill(email);
  await page.getByLabel('รหัสผ่าน').fill(password);
  await page.getByRole('button', { name: 'สมัครสมาชิก' }).click();
  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('status')).toContainText('สมัครสมาชิกแล้ว');

  await page.getByLabel('อีเมล').fill(email);
  await page.getByLabel('รหัสผ่าน').fill(randomUUID());
  const denial = page.waitForResponse((response) =>
    response.url().endsWith('/api/v1/auth/login'));
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  expect((await denial).status()).toBe(401);
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);

  await page.getByLabel('รหัสผ่าน').fill(password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(/\/shipper$/);
});
