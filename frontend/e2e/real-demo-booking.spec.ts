import { checkResponsive } from './responsive';
import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { expect, test } from '@playwright/test';
import type { APIRequestContext, Page } from '@playwright/test';
import type { components } from '../src/api/generated/phase5';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires isolated synthetic demo backend');

async function authenticatedHeaders(api: APIRequestContext) {
  const response = await api.get('/api/v1/auth/csrf');
  expect(response.status()).toBe(200);
  const { headerName, token } = await response.json() as components['schemas']['Csrf'];
  return { [headerName]: token };
}

async function login(page: Page, email: string, password: string, role: string) {
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(email);
  await page.getByLabel('รหัสผ่าน').fill(password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page).toHaveURL(new RegExp('/' + role + '$'));
}

test('two actors submit a fresh fixture quote and complete shipment tracking', async ({ page, browser, baseURL }, info) => {
  const values = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8')
    .split(/\r?\n/).filter((line) => /^BACKHAUL_DEMO_\w+=/.test(line))
    .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
  const carrierEmail = values.get('BACKHAUL_DEMO_CARRIER_EMAIL');
  const carrierPassword = values.get('BACKHAUL_DEMO_CARRIER_PASSWORD');
  const shipperEmail = `booking-qa-${randomUUID()}@example.invalid`;
  const shipperPassword = randomUUID();
  if (values.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' || !baseURL ||
      !carrierEmail?.endsWith('@example.invalid') || !carrierPassword) throw new Error('Synthetic demo credentials required');

  const carrierContext = await browser.newContext({ baseURL });
  const carrier = await carrierContext.newPage();
  try {
    await login(carrier, carrierEmail, carrierPassword, 'carrier');
    const registration = await page.request.post('/api/v1/auth/register', {
      headers: await authenticatedHeaders(page.request),
      data: { name: 'Synthetic booking QA', email: shipperEmail, password: shipperPassword,
        phone: '+66812345678', role: 'SHIPPER' },
    });
    expect(registration.status()).toBe(201);
    await login(page, shipperEmail, shipperPassword, 'shipper');
    const carrierHeaders = await authenticatedHeaders(carrier.request);
    const shipperHeaders = await authenticatedHeaders(page.request);
    const departure = new Date(Date.now() + 5 * 86_400_000);
    departure.setUTCHours(1, 0, 0, 0);
    const at = (hours: number) => new Date(departure.getTime() + hours * 3600_000).toISOString();
    const key = randomUUID().slice(0, 8);
    const makeVehicle = await carrier.request.post('/api/v1/vehicles', { headers: carrierHeaders, data: {
      licensePlate: 'QA-TRACK-' + key, vehicleType: 'TRUCK',
      maximumCapacity: { weightKg: '1000', volumeM3: '5' }, supportedCargo: ['GENERAL'],
    } });
    expect(makeVehicle.status()).toBe(201);
    const { id: vehicleId } = await makeVehicle.json() as components['schemas']['VehicleView'];
    const makeTrip = await carrier.request.post('/api/v1/trips', { headers: carrierHeaders, data: {
      vehicleId, departureAt: at(0), latestArrivalAt: at(14),
      origin: { label: 'Synthetic Carrier origin ' + key, latitude: '18.7', longitude: '99' },
      destination: { label: 'Synthetic Carrier destination ' + key, latitude: '13.7', longitude: '100.5' },
      advertisedCapacity: { weightKg: '600', volumeM3: '2.4' },
      maxDetourKm: '50', basePriceThb: '1700', detourRateThbPerKm: '20',
    } });
    expect(makeTrip.status()).toBe(201);
    const { id: tripId, rowVersion: tripVersion } = await makeTrip.json() as components['schemas']['TripView'];
    const makeRequest = await page.request.post('/api/v1/requests', { headers: shipperHeaders, data: {
      cargo: { name: 'SYNTHETIC TRACK ' + key, category: 'GENERAL', capacity: { weightKg: '300', volumeM3: '1.2' },
        requiresTemperatureControl: false, isHazardous: false },
      pickup: { label: 'Synthetic pickup', latitude: '18.5', longitude: '99.1' },
      dropoff: { label: 'Synthetic dropoff', latitude: '13.8', longitude: '100.6' },
      earliestPickupAt: at(0), latestPickupAt: at(3), deliveryDeadlineAt: at(13),
      budgetThb: '2500', maxDetourKm: '50',
    } });
    expect(makeRequest.status()).toBe(201);
    const { id: requestId } = await makeRequest.json() as components['schemas']['RequestView'];
    await page.goto(`/shipper/requests/${requestId}/matches`);
    const candidate = page.locator('article').filter({ hasText: new RegExp(`เที่ยว #${tripId}(?![0-9])`) });
    await candidate.getByRole('link', { name: 'เปรียบเทียบเส้นทางและราคา' }).click();
    await expect(page.getByRole('heading', { name: 'เปรียบเทียบเส้นทางและราคา' })).toBeVisible();
    await expect(page.getByText('เส้นทางเดินรถจริงถูกปิดบัง', { exact: false })).toBeVisible();
    await expect(page.getByText('Synthetic Carrier origin ' + key)).toHaveCount(0);
    await page.getByRole('button', { name: 'แสดงแผนที่จุดรับส่ง' }).click();
    await expect(page.locator('.leaflet-container')).toBeVisible();
    await expect(page.getByRole('link', { name: 'OpenStreetMap' })).toBeVisible();
    await expect(page.locator('.leaflet-overlay-pane path')).toHaveCount(2);
    await checkResponsive(page, 'PG-12');
    await page.screenshot({ path: info.outputPath('route-comparison.png'), fullPage: true, animations: 'disabled' });

    const submission = page.getByRole('button', { name: 'ส่งคำขอจอง' });
    await expect(submission).toBeEnabled();
    await page.clock.install();
    await page.clock.fastForward(11 * 60_000);
    await expect(submission).toBeDisabled();
    await page.clock.setSystemTime(Date.now());
    await page.getByRole('button', { name: 'ขอราคาใหม่' }).click();
    await expect(submission).toBeEnabled();
    const changed = await carrier.request.patch(`/api/v1/trips/${tripId}`, {
      headers: carrierHeaders, data: { rowVersion: tripVersion, basePriceThb: '1750' },
    });
    expect(changed.status()).toBe(200);
    const rejectedQuote = page.waitForResponse((response) =>
      response.url().endsWith('/api/v1/bookings') && response.request().method() === 'POST');
    page.once('dialog', (dialog) => dialog.accept());
    await submission.click();
    expect((await rejectedQuote).status()).toBe(409);
    await expect(submission).toBeDisabled();
    await expect(page.getByRole('alert')).toBeVisible();
    await page.getByRole('button', { name: 'ขอราคาใหม่' }).click();
    await expect(page.getByRole('heading', { name: 'ราคาประมาณ 1850.00 บาท' })).toBeVisible();
    await expect(submission).toBeEnabled();
    page.once('dialog', (dialog) => dialog.accept());
    await submission.click();
    await expect(page).toHaveURL(/\/shipper\/bookings\/\d+$/);
    const cancelledId = new URL(page.url()).pathname.split('/').pop()!;
    const cancellation = page.waitForResponse((response) =>
      new URL(response.url()).pathname === `/api/v1/bookings/${cancelledId}/cancel` &&
      response.request().method() === 'POST');
    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'ยกเลิกการจอง' }).click();
    expect((await cancellation).status()).toBe(200);
    await expect(page.getByText('ยกเลิกแล้ว', { exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'ยกเลิกการจอง' })).toHaveCount(0);
    const reopened = await page.request.get(`/api/v1/requests/${requestId}`);
    expect((await reopened.json() as components['schemas']['RequestView']).status).toBe('OPEN');

    await page.goto(`/shipper/requests/${requestId}/matches/${tripId}`);
    await expect(submission).toBeEnabled();
    page.once('dialog', (dialog) => dialog.accept());
    await submission.click();
    await expect(page).toHaveURL(/\/shipper\/bookings\/\d+$/);
    const bookingId = new URL(page.url()).pathname.split('/').pop()!;
    expect(bookingId).not.toBe(cancelledId);
    await expect(page.getByText('รอตอบกลับ', { exact: true })).toBeVisible();
    await expect(page.locator('a[href^="tel:"]')).toHaveCount(0);

    await checkResponsive(page, 'PG-13 detail');
    await carrier.goto(`/carrier/incoming/${bookingId}`);
    await expect(carrier.getByText(/พื้นที่โดยประมาณ/)).toBeVisible();
    await expect(carrier.getByRole('button', { name: 'ยกเลิกการจอง' })).toHaveCount(0);
    carrier.once('dialog', (dialog) => dialog.accept());
    await carrier.getByRole('button', { name: 'รับคำขอจอง' }).click();
    await expect(carrier.getByText('ตอบรับแล้ว', { exact: true })).toBeVisible();
    await page.reload();
    await expect(page.locator('a[href^="tel:"]')).toHaveCount(1);
    await carrier.getByRole('link', { name: 'ติดตามการขนส่ง' }).click();
    for (const action of ['ยืนยันรับสินค้า', 'เริ่มนำส่ง', 'ยืนยันส่งมอบ']) {
      carrier.once('dialog', (dialog) => dialog.accept());
      await carrier.getByRole('button', { name: action, exact: true }).click();
    }
    await expect(carrier.locator('.booking-timeline strong')).toHaveText([
      'รอตอบกลับ', 'ตอบรับแล้ว', 'รับสินค้าแล้ว', 'กำลังขนส่ง', 'ส่งสำเร็จ',
    ]);

    await page.getByRole('link', { name: 'ติดตามการขนส่ง' }).click();
    await expect(page.locator('.booking-timeline strong')).toHaveText([
      'รอตอบกลับ', 'ตอบรับแล้ว', 'รับสินค้าแล้ว', 'กำลังขนส่ง', 'ส่งสำเร็จ',
    ]);
    await expect(page.getByRole('button', { name: 'ยืนยันส่งมอบ' })).toHaveCount(0);
    await expect(page.locator('a[href^="tel:"]')).toHaveCount(0);
    await page.getByRole('navigation', { name: 'พื้นที่ผู้ส่งสินค้า' })
      .getByRole('link', { name: 'การจอง' }).click();
    const finishedBooking = page.getByRole('link', { name: new RegExp(`การจอง #${bookingId} ·`) });
    await expect(finishedBooking).toBeVisible();
    await page.getByLabel('สถานะการจอง').selectOption('DELIVERED');
    await expect(finishedBooking).toBeVisible();
    await checkResponsive(page, 'PG-13 list');
    await finishedBooking.click();
    await page.getByRole('link', { name: 'ติดตามการขนส่ง' }).click();
    await expect(page.locator('.booking-timeline strong').last()).toHaveText('ส่งสำเร็จ');
    await page.setViewportSize({ width: 375, height: 850 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(375);
    await checkResponsive(page, 'PG-14');
    await page.screenshot({ path: info.outputPath('tracking-mobile.png'), fullPage: true, animations: 'disabled' });
  } finally {
    await carrierContext.close();
  }
});
