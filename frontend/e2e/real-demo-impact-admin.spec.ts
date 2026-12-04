import { checkResponsive } from './responsive';
import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { expect, test } from './fixtures';
import type { Page } from '@playwright/test';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires the isolated synthetic demo backend');

function credentials(role: 'ADMIN' | 'CARRIER') {
  const settings = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8')
    .split(/\r?\n/).filter((line) => line.startsWith('BACKHAUL_DEMO_'))
    .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
  const email = settings.get(`BACKHAUL_DEMO_${role}_EMAIL`);
  const password = settings.get(`BACKHAUL_DEMO_${role}_PASSWORD`);
  if (settings.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' || !email?.endsWith('@example.invalid') || !password) {
    throw new Error('The isolated synthetic credentials are required');
  }
  return { email, password };
}

async function login(page: Page, account: { email: string; password: string }, home: string) {
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(account.email);
  await page.getByLabel('รหัสผ่าน').fill(account.password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(new RegExp(`/${home}$`));
}

test('scoped Impact displays null and zero distinctly and rejects invalid dates', async ({ page }) => {
  await login(page, credentials('CARRIER'), 'carrier');
  const response = page.waitForResponse((result) => new URL(result.url()).pathname === '/api/v1/impact/me');
  await page.getByRole('link', { name: 'ดูผลลัพธ์การขนส่ง' }).click();
  const personal = await response;
  expect(personal.status()).toBe(200);
  expect((await personal.json()).metricCoverage.scope).toBe('CARRIER');
  await expect(page.getByRole('heading', { name: 'ผลลัพธ์การขนส่งของฉัน' })).toBeVisible();
  await expect(page.getByText('อัตราการจับคู่สำเร็จ', { exact: true }).locator('..')).toContainText('N/A');

  await checkResponsive(page, 'PG-15 personal');
  const from = page.getByLabel('ตั้งแต่ (เวลาไทย)');
  const to = page.getByLabel('ถึงก่อน (เวลาไทย)');
  await from.fill('2020-01-01T08:00');
  await to.fill('2020-01-01T07:00');
  await page.getByRole('button', { name: 'ดูผลตามช่วงเวลา' }).click();
  await expect(page.getByRole('alert')).toContainText('เลือกเวลาเริ่มต้นก่อนเวลาสิ้นสุด');
  await to.fill('2020-01-01T09:00');
  const empty = page.waitForResponse((result) => new URL(result.url()).searchParams.get('to') === '2020-01-01T02:00:00.000Z');
  await page.getByRole('button', { name: 'ดูผลตามช่วงเวลา' }).click();
  expect((await empty).status()).toBe(200);
  await expect(page.getByText('ไม่มีงานส่งสำเร็จในช่วงเวลาที่เลือก')).toBeVisible();
  await expect(page.getByText('งานส่งสำเร็จ', { exact: true }).locator('..')).toContainText('0');

  expect((await page.request.get('/api/v1/admin/bookings')).status()).toBe(403);
  await page.goto('/admin/users');
  await expect(page).toHaveURL(/\/carrier$/);
});

test('Admin monitors safe records and suspends and reactivates an idle synthetic member', async ({ page, browser }, info) => {
  const name = `Synthetic Impact QA ${randomUUID().slice(0, 8)}`;
  const member = { email: `${randomUUID()}@example.invalid`, password: randomUUID() };
  const context = await browser.newContext();
  try {
    const memberPage = await context.newPage();
    await memberPage.goto(new URL('/register?role=shipper', info.project.use.baseURL).href);
    await memberPage.getByLabel('ชื่อ', { exact: true }).fill(name);
    await memberPage.getByLabel('เบอร์โทรศัพท์').fill('+66812345678');
    await memberPage.getByLabel('อีเมล').fill(member.email);
    await memberPage.getByLabel('รหัสผ่าน').fill(member.password);
    await memberPage.getByRole('button', { name: 'สมัครสมาชิก' }).click();
    await expect(memberPage).toHaveURL(/\/login$/);

    const admin = credentials('ADMIN');
    await login(page, admin, 'admin');
    await expect(page.getByRole('heading', { name: 'ภาพรวมการดำเนินงาน' })).toBeVisible();
    await expect(page.getByRole('listitem').first()).toContainText('เที่ยวรถ');
    await page.getByRole('button', { name: 'คำร้อง', exact: true }).click();
    await expect(page.getByRole('listitem').first()).toContainText('คำร้อง');
    const bookings = page.waitForResponse((result) => new URL(result.url()).pathname === '/api/v1/admin/bookings');
    await page.getByRole('button', { name: 'การจอง', exact: true }).click();
    const result = await (await bookings).json();
    expect(result.items.length).toBeGreaterThan(0);
    for (const item of result.items) {
      expect(item.contacts).toBeNull();
      expect(item.visibility).toEqual({ locationPrecision: 'APPROXIMATE', geometryRedacted: true, contactsVisible: false });
      expect(item.estimatedRouteSummary.newGeometry).toBeNull();
    }
    const deliveredPage = page.waitForResponse((response) => {
      const url = new URL(response.url());
      return url.pathname === '/api/v1/admin/bookings' && url.searchParams.get('status') === 'DELIVERED';
    });
    await page.getByLabel('สถานะ').selectOption('DELIVERED');
    const delivered = (await (await deliveredPage).json()).items as { deliveredAt: string }[];
    const oldestDelivery = Math.min(...delivered.map((booking) => new Date(booking.deliveredAt).getTime()));
    await expect(page.getByRole('listitem').first()).toContainText('ส่งสำเร็จ');
    await checkResponsive(page, 'PG-16');
    await page.screenshot({ path: info.outputPath('operations.png'), fullPage: true });

    const impact = page.waitForResponse((response) => new URL(response.url()).pathname === '/api/v1/admin/impact');
    await page.getByRole('link', { name: 'ผลลัพธ์ระบบ' }).click();
    const snapshot = await (await impact).json();
    expect(snapshot.metricCoverage.scope).toBe('SYSTEM');
    console.info('PHASE7_IMPACT_WINDOW=' + JSON.stringify({
      defaultFrom: snapshot.from, defaultTo: snapshot.to, asOf: snapshot.asOf,
      completedShipments: snapshot.completedShipments, sourceKinds: snapshot.sourceKinds,
      oldestSyntheticDeliveredAt: new Date(oldestDelivery).toISOString(),
    }));
    // Default historical cutoff intentionally excludes the newest 1–2 minutes.
    // Select a real server-asOf-bounded interval instead of depending on CI duration.
    const cutoff = Math.floor(new Date(snapshot.asOf).getTime() / 1000) * 1000;
    expect(cutoff).toBeGreaterThan(oldestDelivery);
    const bangkok = (millis: number) => new Date(millis + 7 * 3600_000).toISOString().slice(0, 19).replace(/:00$/, '');
    await page.getByLabel('ตั้งแต่ (เวลาไทย)').fill(bangkok(oldestDelivery - 86400_000));
    await page.getByLabel('ถึงก่อน (เวลาไทย)').fill(bangkok(cutoff));
    expect(await page.getByLabel('ถึงก่อน (เวลาไทย)').evaluate((input) => (input as HTMLInputElement).validity.valid)).toBe(true);
    const selectedPeriod = page.waitForResponse((response) => {
      const url = new URL(response.url());
      return url.pathname === '/api/v1/admin/impact' && url.searchParams.get('to') === new Date(cutoff).toISOString();
    });
    await page.getByRole('button', { name: 'ดูผลตามช่วงเวลา' }).click();
    const selectedResponse = await selectedPeriod;
    expect(selectedResponse.status()).toBe(200);
    const selected = await selectedResponse.json();
    expect(selected.completedShipments).toBeGreaterThan(0);
    expect(selected.sourceKinds).toContain('FIXTURE');
    await expect(page.getByRole('heading', { name: 'FIXTURE · ข้อมูลเส้นทางตัวอย่าง' })).toBeVisible();
    await page.setViewportSize({ width: 375, height: 812 });
    expect(await page.locator('body').evaluate((body) => body.scrollWidth)).toBeLessThanOrEqual(375);
    await checkResponsive(page, 'PG-15 system');
    await page.screenshot({ path: info.outputPath('impact-mobile.png'), fullPage: true });

    await page.getByRole('link', { name: 'บัญชีผู้ใช้' }).click();
    const memberRow = page.getByRole('listitem').filter({ hasText: name });
    await checkResponsive(page, 'PG-17');
    await expect(memberRow).toContainText('ใช้งานได้');
    page.once('dialog', (dialog) => dialog.dismiss());
    await memberRow.getByRole('button', { name: /^ระงับบัญชี/ }).click();
    await expect(memberRow).toContainText('ใช้งานได้');
    page.once('dialog', (dialog) => dialog.accept());
    await memberRow.getByRole('button', { name: /^ระงับบัญชี/ }).click();
    await expect(memberRow).toContainText('ระงับแล้ว');
    await page.getByLabel('สถานะ').selectOption('SUSPENDED');
    await expect(memberRow).toContainText('ระงับแล้ว');
    page.once('dialog', (dialog) => dialog.accept());
    await memberRow.getByRole('button', { name: /^เปิดใช้งานอีกครั้ง/ }).click();
    await expect(page.getByRole('status').filter({ hasText: name })).toContainText('ใช้งานได้');
    await login(memberPage, member, 'shipper');
    await expect(memberPage.getByRole('link', { name: 'ดูผลลัพธ์การขนส่ง' })).toBeVisible();
    const shipperImpact = memberPage.waitForResponse((response) =>
      new URL(response.url()).pathname === '/api/v1/impact/me');
    await memberPage.getByRole('link', { name: 'ดูผลลัพธ์การขนส่ง' }).click();
    expect((await (await shipperImpact).json()).metricCoverage.scope).toBe('SHIPPER');

    await page.getByLabel('สถานะ').selectOption('ACTIVE');
    await expect(page.getByRole('navigation', { name: 'หน้ารายการ' })).toBeVisible();
    const adminRow = page.getByRole('listitem').filter({ hasText: admin.email });
    while (!(await adminRow.count()) && await page.getByRole('button', { name: 'ถัดไป' }).isEnabled()) {
      const nextPage = page.waitForResponse((response) => new URL(response.url()).pathname === '/api/v1/admin/users');
      await page.getByRole('button', { name: 'ถัดไป' }).click();
      await nextPage;
      await expect(page.getByRole('navigation', { name: 'หน้ารายการ' })).toBeVisible();
    }
    await expect(adminRow).toContainText('ใช้งานได้');
    const blocked = page.waitForResponse((response) => response.url().endsWith('/suspend'));
    page.once('dialog', (dialog) => dialog.accept());
    await adminRow.getByRole('button', { name: /^ระงับบัญชี/ }).click();
    expect((await blocked).status()).toBe(409);
    await expect(page.getByRole('alert')).toContainText('ระงับ');
    await expect(adminRow).toContainText('ใช้งานได้');
  } finally {
    await context.close();
  }
});
