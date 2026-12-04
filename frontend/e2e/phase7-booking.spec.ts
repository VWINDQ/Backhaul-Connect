import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { test, expect, controlledBasemap } from './fixtures';
import type { APIRequestContext, Page } from '@playwright/test';
import type { components } from '../src/api/generated/phase5';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires isolated synthetic FIXTURE backend');
type Schema = components['schemas'];
async function csrf(api: APIRequestContext) {
  const response = await api.get('/api/v1/auth/csrf'); expect(response.status()).toBe(200);
  const value = await response.json() as Schema['Csrf']; return { [value.headerName]: value.token };
}
async function login(page: Page, email: string, password: string, role: string) {
  await page.goto('/login'); await page.getByLabel('อีเมล').fill(email); await page.getByLabel('รหัสผ่าน').fill(password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click(); await expect(page).toHaveURL(new RegExp('/' + role + '$'));
}

test('UI-created shipment completes lifecycle and accepted cancellation restores capacity exactly once', async ({ page, browser, baseURL }, info) => {
  const values = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8').split(/\r?\n/)
    .filter((line) => /^BACKHAUL_DEMO_\w+=/.test(line)).map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
  const email = values.get('BACKHAUL_DEMO_CARRIER_EMAIL'); const password = values.get('BACKHAUL_DEMO_CARRIER_PASSWORD');
  if (values.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' || !email?.endsWith('@example.invalid') || !password || !baseURL)
    throw new Error('Isolated synthetic credentials required');
  const carrierContext = await browser.newContext({ baseURL }); await controlledBasemap(carrierContext);
  const carrier = await carrierContext.newPage();
  try {
    await login(carrier, email, password, 'carrier');
    const shipperEmail = `phase7-workflow-${randomUUID()}@example.invalid`; const shipperPassword = randomUUID();
    expect((await page.request.post('/api/v1/auth/register', { headers: await csrf(page.request), data: {
      name: 'SYNTHETIC Phase7 workflow', email: shipperEmail, password: shipperPassword, phone: '+66812345678', role: 'SHIPPER',
    } })).status()).toBe(201);
    await login(page, shipperEmail, shipperPassword, 'shipper');
    const departure = new Date(Date.now() + 6 * 86400000); departure.setUTCHours(1, 0, 0, 0);
    const at = (hours: number) => new Date(departure.getTime() + hours * 3600000).toISOString();
    const thai = (hours: number) => at(hours + 7).slice(0, 16);
    const makeVehicle = await carrier.request.post('/api/v1/vehicles', { headers: await csrf(carrier.request), data: {
      licensePlate: 'P7WORK-' + randomUUID().slice(0, 8), vehicleType: 'TRUCK',
      maximumCapacity: { weightKg: '1000', volumeM3: '5' }, supportedCargo: ['GENERAL'],
    } }); expect(makeVehicle.status()).toBe(201);
    const vehicle = await makeVehicle.json() as Schema['VehicleView'];
    const created = await carrier.request.post('/api/v1/trips', { headers: await csrf(carrier.request), data: {
      vehicleId: vehicle.id, departureAt: at(0), latestArrivalAt: at(14),
      origin: { label: 'SYNTHETIC P7 origin', latitude: '18.7', longitude: '99' },
      destination: { label: 'SYNTHETIC P7 destination', latitude: '13.7', longitude: '100.5' },
      advertisedCapacity: { weightKg: '600', volumeM3: '2.4' }, maxDetourKm: '50', basePriceThb: '1700', detourRateThbPerKm: '20',
    } }); expect(created.status()).toBe(201);
    const trip = await created.json() as Schema['TripView'];
    const name = 'SYNTHETIC P7 ' + randomUUID().slice(0, 8);
    await page.getByRole('link', { name: 'สร้างคำร้อง', exact: true }).click();
    await page.getByLabel('ชื่อสินค้า').fill(name); await page.getByLabel('น้ำหนัก (kg)').fill('300'); await page.getByLabel('ปริมาตร (m³)').fill('1.2');
    for (const [label, latitude, longitude] of [['จุดรับ', '18.5', '99.1'], ['จุดส่ง', '13.8', '100.6']]) {
      const group = page.getByRole('group', { name: label });
      await group.getByLabel('ชื่อสถานที่').fill('SYNTHETIC ' + label); await group.getByLabel('ละติจูด').fill(latitude);
      await group.getByLabel('ลองจิจูด').fill(longitude);
    }
    await page.getByLabel('รับเร็วที่สุด (เวลาไทย)').fill(thai(0)); await page.getByLabel('รับช้าที่สุด (เวลาไทย)').fill(thai(3));
    await page.getByLabel('ส่งภายใน (เวลาไทย)').fill(thai(13)); await page.getByLabel('งบสูงสุด (บาท)').fill('2500');
    await page.getByLabel('ระยะอ้อมสูงสุด (km)').fill('50');
    await page.getByRole('button', { name: 'บันทึกคำร้อง' }).click(); await expect(page).toHaveURL(/\/shipper\/requests$/);
    await page.getByRole('link', { name: new RegExp(name) }).click();
    const requestId = new URL(page.url()).pathname.split('/').pop()!;
    await page.getByRole('link', { name: 'หาเที่ยวรถ' }).click();
    await page.locator('article').filter({ hasText: new RegExp(`เที่ยว #${trip.id}(?![0-9])`) })
      .getByRole('link', { name: 'เปรียบเทียบเส้นทางและราคา' }).click();
    await expect(page.getByText('เส้นทางเดินรถจริงถูกปิดบัง', { exact: false })).toBeVisible();
    const submit = async () => {
      page.once('dialog', (dialog) => dialog.accept()); await page.getByRole('button', { name: 'ส่งคำขอจอง' }).click();
      await expect(page).toHaveURL(/\/shipper\/bookings\/\d+$/); return new URL(page.url()).pathname.split('/').pop()!;
    };
    const tripState = async () => (await (await carrier.request.get(`/api/v1/trips/${trip.id}`)).json()) as Schema['TripView'];
    const accept = async (id: string) => {
      await carrier.goto(`/carrier/incoming/${id}`); carrier.once('dialog', (dialog) => dialog.accept());
      await carrier.getByRole('button', { name: 'รับคำขอจอง' }).click();
      await expect(carrier.getByText('ตอบรับแล้ว', { exact: true })).toBeVisible();
    };
    const firstId = await submit();
    expect((await tripState()).remainingCapacity).toEqual({ weightKg: '600.000', volumeM3: '2.400' });
    await accept(firstId); await page.reload();
    expect((await tripState()).remainingCapacity).toEqual({ weightKg: '300.000', volumeM3: '1.200' });
    await expect(page.locator('a[href^="tel:"]')).toHaveCount(1);
    // Dismissed confirmation must not issue a command or change capacity.
    let commands = 0;
    page.on('request', (request) => { if (request.method() === 'POST' && request.url().endsWith('/cancel')) commands++; });
    await page.getByRole('button', { name: 'ยกเลิกการจอง' }).focus();
    page.once('dialog', (dialog) => dialog.dismiss()); await page.keyboard.press('Enter');
    await expect(page.getByRole('button', { name: 'ยกเลิกการจอง' })).toBeFocused();
    expect(commands).toBe(0); expect((await tripState()).status).toBe('RESERVED');
    page.once('dialog', (dialog) => dialog.accept()); await page.getByRole('button', { name: 'ยกเลิกการจอง' }).click();
    await expect(page.getByText('ยกเลิกแล้ว', { exact: true })).toBeVisible(); expect(commands).toBe(1);
    const restored = await tripState(); expect(restored.status).toBe('OPEN');
    expect(restored.remainingCapacity).toEqual({ weightKg: '600.000', volumeM3: '2.400' });
    await expect(page.locator('a[href^="tel:"]')).toHaveCount(0);
    const terminal = await (await page.request.get(`/api/v1/bookings/${firstId}`)).json() as Schema['BookingView'];
    expect((await page.request.post(`/api/v1/bookings/${firstId}/cancel`, { headers: await csrf(page.request),
      data: { rowVersion: terminal.rowVersion } })).status()).toBe(409);
    expect((await tripState()).remainingCapacity).toEqual(restored.remainingCapacity);
    const history = await (await page.request.get(`/api/v1/bookings/${firstId}/history`)).json() as Schema['StatusEventPage'];
    expect(history.items.map((event) => event.nextStatus)).toEqual(['PENDING', 'ACCEPTED', 'CANCELLED']);
    await page.screenshot({ path: info.outputPath('accepted-cancelled.png'), fullPage: true });
    await page.goto(`/shipper/requests/${requestId}/matches/${trip.id}`);
    const secondId = await submit(); await accept(secondId);
    await carrier.getByRole('link', { name: 'ติดตามการขนส่ง' }).click();
    for (const action of ['ยืนยันรับสินค้า', 'เริ่มนำส่ง', 'ยืนยันส่งมอบ']) {
      carrier.once('dialog', (dialog) => dialog.accept()); await carrier.getByRole('button', { name: action, exact: true }).click();
    }
    await expect(carrier.locator('.booking-timeline strong').last()).toHaveText('ส่งสำเร็จ');
    await page.goto(`/shipper/bookings/${secondId}/tracking`);
    await expect(page.locator('.booking-timeline strong')).toHaveText(['รอตอบกลับ', 'ตอบรับแล้ว', 'รับสินค้าแล้ว', 'กำลังขนส่ง', 'ส่งสำเร็จ']);
    await page.goto('/shipper'); await expect(page.getByRole('region', { name: 'สรุปงานขนส่ง' })).toBeVisible();
    await page.getByRole('link', { name: 'ดูผลลัพธ์การขนส่ง' }).click();
    await expect(page.getByText('งานส่งสำเร็จ', { exact: true })).toBeVisible();
    await page.screenshot({ path: info.outputPath('workflow-impact.png'), fullPage: true });
  } finally { await carrierContext.close(); }
});
