import { checkResponsive } from './responsive';
import { readFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import type { components } from '../src/api/generated/phase5';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires the isolated synthetic demo backend');

test('Shipper creates and edits a request and sees rankings in server order', async ({ page, playwright, baseURL }, info) => {
  const settings = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf-8')
    .split(/\r?\n/).filter((line) => /^BACKHAUL_DEMO_\w+=/.test(line))
    .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
  const email = settings.get('BACKHAUL_DEMO_SHIPPER_EMAIL');
  const password = settings.get('BACKHAUL_DEMO_SHIPPER_PASSWORD');
  if (settings.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' ||
      !email?.endsWith('@example.invalid') || !password) throw new Error('Synthetic demo required');

  const seedApi = await playwright.request.newContext({ baseURL });
  let seed: components['schemas']['RequestView'] | undefined;
  try {
    const init = await seedApi.get('/api/v1/auth/csrf');
    expect(init.status()).toBe(200);
    const anonymous = await init.json() as components['schemas']['Csrf'];
    expect((await seedApi.post('/api/v1/auth/login', {
      headers: { [anonymous.headerName]: anonymous.token }, data: { email, password },
    })).status()).toBe(200);
    const response = await seedApi.get('/api/v1/requests?status=OPEN&size=100');
    expect(response.status()).toBe(200);
    const requests = await response.json() as components['schemas']['RequestPage'];
    seed = requests.items.find((item) => item.cargo.name === 'SYNTHETIC DEMO OPEN MATCHING');
  } finally {
    await seedApi.dispose();
  }
  if (!seed) throw new Error('The demo is missing its open matching fixture');

  const testEmail = `matching-qa-${randomUUID()}@example.invalid`;
  const testPassword = randomUUID();
  const anonymous = await (await page.request.get('/api/v1/auth/csrf')).json() as components['schemas']['Csrf'];
  expect((await page.request.post('/api/v1/auth/register', {
    headers: { [anonymous.headerName]: anonymous.token },
    data: { name: 'Synthetic matching QA', phone: '+66812345678',
      role: 'SHIPPER', email: testEmail, password: testPassword },
  })).status()).toBe(201);
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(testEmail);
  await page.getByLabel('รหัสผ่าน').fill(testPassword);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page.getByRole('heading', { name: 'ภาพรวมผู้ส่งสินค้า' })).toBeVisible();
  await expect(page.getByRole('region', { name: 'สรุปงานขนส่ง' })).toBeVisible();
  await checkResponsive(page, 'PG-09');
  await page.screenshot({ path: info.outputPath('shipper-dashboard.png'), fullPage: true });
  const bangkok = (value: string) =>
    new Date(new Date(value).getTime() + 7 * 3600_000).toISOString().slice(0, 16);

  const name = 'SYNTHETIC QA ' + randomUUID().slice(0, 8) + ' สินค้าเกษตรสำหรับขนส่งกลับจากศูนย์กระจายสินค้าประจำจังหวัด'.repeat(2).slice(0, 90);
  await page.getByRole('link', { name: 'สร้างคำร้อง', exact: true }).click();
  await page.getByLabel('ชื่อสินค้า').fill(name);
  await page.getByLabel('น้ำหนัก (kg)').fill('300');
  await page.getByLabel('ปริมาตร (m³)').fill('1.2');
  for (const [groupName, point] of [['จุดรับ', seed.pickup], ['จุดส่ง', seed.dropoff]] as const) {
    const group = page.getByRole('group', { name: groupName });
    await group.getByLabel('ชื่อสถานที่').fill(point.label);
    await group.getByLabel('ละติจูด').fill(point.latitude);
    await group.getByLabel('ลองจิจูด').fill(point.longitude);
  }
  await page.getByLabel('รับเร็วที่สุด (เวลาไทย)').fill(bangkok(seed.earliestPickupAt));
  await page.getByLabel('รับช้าที่สุด (เวลาไทย)').fill(bangkok(seed.latestPickupAt));
  await page.getByLabel('ส่งภายใน (เวลาไทย)').fill(bangkok(seed.deliveryDeadlineAt));
  await page.getByLabel('งบสูงสุด (บาท)').fill('2500');
  await page.getByLabel('ระยะอ้อมสูงสุด (km)').fill('50');
  await page.getByLabel('เป็นสินค้าอันตราย').check();
  await page.getByRole('button', { name: 'บันทึกคำร้อง' }).click();
  await expect(page.getByRole('alert')).toContainText('ระบบยังไม่รองรับ');
  await page.getByLabel('เป็นสินค้าอันตราย').uncheck();
  await checkResponsive(page, 'PG-10');
  await page.screenshot({ path: info.outputPath('shipper-request-form.png'), fullPage: true });
  await page.getByRole('button', { name: 'บันทึกคำร้อง' }).click();
  await expect(page).toHaveURL(/\/shipper\/requests$/);
  await checkResponsive(page, 'PG-09 list');
  await page.getByRole('link', { name: new RegExp(name) }).click();
  await expect(page.getByRole('heading', { name })).toBeVisible();
  await page.getByRole('link', { name: 'แก้ไขคำร้อง' }).click();
  await page.getByLabel('งบสูงสุด (บาท)').fill('2499');
  await page.getByRole('button', { name: 'บันทึกคำร้อง' }).click();
  await expect(page.getByText(/งบ 2499\.00 บาท/)).toBeVisible();

  await page.setViewportSize({ width: 375, height: 850 });
  let matchingSample: components['schemas']['MatchingSearch'] | undefined;
  for (const strategy of ['Balanced', 'Distance', 'Cost'] as const) {
    const observed = page.waitForResponse((result) => {
      const url = new URL(result.url());
      return url.pathname.endsWith('/matches') && url.searchParams.get('strategy') === strategy.toUpperCase();
    });
    if (strategy === 'Balanced') await page.getByRole('link', { name: 'หาเที่ยวรถ' }).click();
    else await page.getByRole('radio', { name: strategy }).check();
    const result = await observed;
    expect(result.status()).toBe(200);
    matchingSample = await result.json() as components['schemas']['MatchingSearch'];
    const { items, sourceKinds } = matchingSample;
    expect(sourceKinds).toContain('FIXTURE');
    expect(items.length).toBeGreaterThan(0);
    await expect(page.locator('.shipper-match-head small')).toHaveText(
      items.map(({ tripId }, index) => `อันดับ ${index + 1} · เที่ยว #${tripId}`));
  }
  await page.getByText('เหตุผลของคะแนน').first().click();
  await expect(page.getByText(/ตัวหารระยะอ้อม/).first()).toBeVisible();
  await checkResponsive(page, 'PG-11');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(375);
  await page.screenshot({ path: info.outputPath('shipper-matching-mobile.png'), fullPage: true });

  await page.getByRole('link', { name: 'กลับไปรายการ' }).click();
  await page.getByRole('link', { name: 'แก้ไขคำร้อง' }).click();
  await page.getByLabel('น้ำหนัก (kg)').fill('999999');
  await page.getByRole('button', { name: 'บันทึกคำร้อง' }).click();
  await expect(page.getByText(/999999\.000 kg/)).toBeVisible();
  await page.getByRole('link', { name: 'หาเที่ยวรถ' }).click();
  await expect(page.getByText('ยังไม่พบเที่ยวรถที่ผ่านเงื่อนไขของคำร้อง')).toBeVisible();
  // Keep actual transport unavailable/partial UI checks separate from the real API assertions above.
  if (!matchingSample) throw new Error('Missing matching response schema');
  const partial = {
    ...matchingSample, items: [], eligibleCount: 1, routingUnavailableCount: 1,
    partial: true, warnings: ['FIXTURE_UI_TEST'],
  };
  const matches = /\/api\/v1\/requests\/\d+\/matches(?:\?|$)/;
  let release!: () => void;
  const loading = new Promise<void>((resolve) => { release = resolve; });
  await page.route(matches, async (route) => {
    await loading;
    await route.fulfill({ status: 503, json: { code: 'ROUTING_UNAVAILABLE', message: 'Unavailable', fieldErrors: [] } });
  }, { times: 1 });
  await page.reload();
  try {
    await expect(page.getByRole('status')).toContainText('กำลังโหลดข้อมูล');
  } finally {
    release();
  }
  await expect(page.getByRole('alert')).toContainText('ระบบคำนวณเส้นทางไม่พร้อม');
  await page.route(matches, (route) => route.fulfill({ json: partial }), { times: 1 });
  await page.getByRole('button', { name: 'ลองค้นหาอีกครั้ง' }).click();
  await expect(page.getByRole('status')).toContainText('ผลยังไม่ครบ');
  await expect(page.getByText('ยังไม่พบเที่ยวรถที่ผ่านเงื่อนไขของคำร้อง')).toHaveCount(0);
  await page.getByRole('link', { name: 'กลับไปรายการ' }).click();
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ยกเลิกคำร้อง' }).click();
  await expect(page.getByText('ยกเลิก', { exact: true })).toBeVisible();
});
