import { readFileSync, mkdirSync, writeFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';
import { expect, test } from './fixtures';
import type { Page } from '@playwright/test';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires the isolated synthetic backend');
const values = () => new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8')
  .split(/\r?\n/).filter((line) => line.startsWith('BACKHAUL_DEMO_'))
  .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));

async function carrierLogin(page: Page) {
  const env = values();
  if (env.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY') throw new Error('Synthetic environment required');
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(env.get('BACKHAUL_DEMO_CARRIER_EMAIL')!);
  await page.getByLabel('รหัสผ่าน').fill(env.get('BACKHAUL_DEMO_CARRIER_PASSWORD')!);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(/\/carrier$/);
}

test('P7 security: cross-tab token becomes stale, fails closed once, and reload recovers current identity', async ({ page, context, playwright, baseURL }, info) => {
  const email = `phase7-tabs-${randomUUID()}@example.invalid`;
  const password = randomUUID();
  const registration = await playwright.request.newContext({ baseURL });
  try {
    const init = await (await registration.get('/api/v1/auth/csrf')).json();
    expect((await registration.post('/api/v1/auth/register', {
      headers: { [init.headerName]: init.token },
      data: { name: 'SYNTHETIC CROSS TAB QA', email, password, phone: '+66812345678', role: 'SHIPPER' },
    })).status()).toBe(201);
  } finally { await registration.dispose(); }
  await carrierLogin(page);
  const other = await context.newPage();
  const token = await (await other.request.get('/api/v1/auth/csrf')).json();
  expect((await other.request.post('/api/v1/auth/logout', { headers: { [token.headerName]: token.token }, data: {} })).status()).toBe(204);
  await other.goto('/login');
  await other.getByLabel('อีเมล').fill(email);
  await other.getByLabel('รหัสผ่าน').fill(password);
  await other.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(other).toHaveURL(/\/shipper$/);
  let writes = 0;
  page.on('request', (request) => {
    if (request.method() === 'PATCH' && new URL(request.url()).pathname === '/api/v1/me') writes += 1;
  });
  const status = await page.evaluate(async () => {
    const moduleUrl = '/src/features/auth/Account.tsx';
    const { session } = await import(moduleUrl) as typeof import('../src/features/auth/Account');
    return (await session.api.PATCH('/api/v1/me', { body: { rowVersion: '0', name: 'SHOULD NOT WRITE' } })).response.status;
  });
  expect(status).toBe(403);
  expect(writes).toBe(1);
  expect((await (await other.request.get('/api/v1/me')).json()).name).toBe('SYNTHETIC CROSS TAB QA');
  await page.reload();
  await expect(page).toHaveURL(/\/shipper$/);
  await expect(page.getByRole('heading', { name: 'ภาพรวมผู้ส่งสินค้า' })).toBeVisible();
  await page.screenshot({ path: info.outputPath('cross-tab-recovered.png'), fullPage: true });
  mkdirSync('output/playwright/phase7/7.2', { recursive: true });
  writeFileSync('output/playwright/phase7/7.2/cross-tab.json', JSON.stringify({ status: 'PASS', staleWriteStatus: status,
    mutationAttempts: writes, identityUnchangedByDeniedWrite: true, manualReloadRecovery: true,
    limitation: 'No automatic cross-tab broadcast; stale in-memory tab needs explicit reload/session recovery; no blind mutation retry' }, null, 2));
});

test('P7 security: delayed real old-session response is discarded after logout', async ({ page }) => {
  await carrierLogin(page);
  await page.getByRole('link', { name: 'โปรไฟล์' }).click();
  await page.getByRole('button', { name: 'ออกจากระบบ' }).waitFor();
  let release!: () => void;
  let captured!: () => void;
  const held = new Promise<void>((resolve) => { release = resolve; });
  const received = new Promise<void>((resolve) => { captured = resolve; });
  await page.route('**/api/v1/me', async (route) => {
    const response = await route.fetch(); // Actual authorized backend response; only transport delivery is delayed.
    expect(response.status()).toBe(200);
    captured();
    await held;
    await route.fulfill({ response });
  }, { times: 1 });
  try {
    await page.evaluate(async () => {
      const accountUrl = '/src/features/auth/Account.tsx';
      const clientUrl = '/src/api/client/session.ts';
      const { session } = await import(accountUrl) as typeof import('../src/features/auth/Account');
      const { SessionChanged } = await import(clientUrl) as typeof import('../src/api/client/session');
      const state = globalThis as typeof globalThis & { phase7OldResponse?: string };
      state.phase7OldResponse = 'pending';
      void session.api.GET('/api/v1/me').then(() => { state.phase7OldResponse = 'WRONGLY_ACCEPTED'; },
        (error: unknown) => { state.phase7OldResponse = error instanceof SessionChanged ? 'discarded' : 'unexpected'; });
    });
    await new Promise<void>((resolve, reject) => {
      const deadline = setTimeout(() => reject(new Error('Expected real response was not captured')), 10_000);
      void received.then(() => { clearTimeout(deadline); resolve(); });
    });
    await page.getByRole('button', { name: 'ออกจากระบบ' }).click();
    await expect(page).toHaveURL(/\/login$/);
    release();
    await expect.poll(() => page.evaluate(() =>
      (globalThis as typeof globalThis & { phase7OldResponse?: string }).phase7OldResponse)).toBe('discarded');
    expect((await page.request.get('/api/v1/me')).status()).toBe(401);
  } finally { release(); }
});

test('P7 security: stored synthetic HTML-looking names render as text in privileged user management', async ({ page, playwright, baseURL }) => {
  const env = values();
  const displayName = `SYNTHETIC ${randomUUID().slice(0, 8)} <img src=x onerror="globalThis.phase7Xss=1">`;
  const registration = await playwright.request.newContext({ baseURL });
  try {
    const csrf = await (await registration.get('/api/v1/auth/csrf')).json();
    expect((await registration.post('/api/v1/auth/register', {
      headers: { [csrf.headerName]: csrf.token },
      data: { name: displayName, email: `phase7-xss-${randomUUID()}@example.invalid`,
        password: randomUUID(), phone: '+66812345678', role: 'SHIPPER' },
    })).status()).toBe(201);
  } finally { await registration.dispose(); }
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(env.get('BACKHAUL_DEMO_ADMIN_EMAIL')!);
  await page.getByLabel('รหัสผ่าน').fill(env.get('BACKHAUL_DEMO_ADMIN_PASSWORD')!);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(/\/admin$/);
  await page.getByRole('link', { name: 'บัญชีผู้ใช้' }).click();
  const row = page.getByRole('listitem').filter({ hasText: displayName });
  await expect(row).toBeVisible();
  await expect(row.locator('img')).toHaveCount(0);
  expect(await page.evaluate(() => (globalThis as typeof globalThis & { phase7Xss?: number }).phase7Xss)).toBeUndefined();
});
