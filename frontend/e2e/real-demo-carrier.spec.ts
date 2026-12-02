import { checkResponsive } from './responsive';
import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { expect, test } from '@playwright/test';
import type { components } from '../src/api/generated/phase5';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires isolated demo');

const settings = () => new Map(
  readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8')
    .split(/\r?\n/).filter((line) => /^BACKHAUL_DEMO_\w+=/.test(line))
    .map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]),
);

test('Carrier creates and edits a vehicle and trip, then rejects and accepts fixture bookings', async ({ page, playwright, baseURL }, info) => {
  const config = settings();
  const carrier = config.get('BACKHAUL_DEMO_CARRIER_EMAIL');
  const shipper = config.get('BACKHAUL_DEMO_SHIPPER_EMAIL');
  const carrierPassword = config.get('BACKHAUL_DEMO_CARRIER_PASSWORD');
  const shipperPassword = config.get('BACKHAUL_DEMO_SHIPPER_PASSWORD');
  if (config.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY' || !baseURL ||
      !carrier?.endsWith('@example.invalid') || !shipper?.endsWith('@example.invalid') ||
      !carrierPassword || !shipperPassword) throw new Error('Synthetic demo required');

  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(carrier);
  await page.getByLabel('รหัสผ่าน').fill(carrierPassword);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page.getByRole('heading', { name: 'ภาพรวมผู้ขนส่ง' })).toBeVisible();
  await expect(page.getByRole('region', { name: 'สรุปการขนส่ง' })).toBeVisible();
  await checkResponsive(page, 'PG-04');
  await page.screenshot({ path: info.outputPath('carrier-dashboard.png'), fullPage: true });
  await page.setViewportSize({ width: 375, height: 850 });
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(375);
  await page.screenshot({ path: info.outputPath('carrier-dashboard-mobile.png'), fullPage: true });

  const key = randomUUID().slice(0, 8);
  const plate = `QA-${key}`.toUpperCase();
  await page.getByRole('link', { name: 'เพิ่มรถ' }).click();
  await page.getByLabel('ทะเบียนรถ').fill(plate);
  await page.getByLabel('น้ำหนักบรรทุกสูงสุด (kg)').fill('1000');
  await page.getByLabel('ปริมาตรบรรทุกสูงสุด (m³)').fill('5');
  await page.getByLabel('สินค้าทั่วไป').check();
  await page.getByRole('button', { name: 'บันทึกรถ' }).click();
  await expect(page).toHaveURL(/\/carrier\/vehicles$/);
  await checkResponsive(page, 'PG-05 list');
  await page.getByRole('link', { name: new RegExp(plate) }).click();
  await expect(page.getByRole('heading', { name: plate })).toBeVisible();
  await checkResponsive(page, 'PG-05 detail');
  await page.getByRole('button', { name: 'แก้ไขรถ' }).click();
  await page.getByLabel('ปริมาตรบรรทุกสูงสุด (m³)').fill('6');
  await page.getByRole('button', { name: 'บันทึกรถ' }).click();
  await expect(page.getByText('รองรับ 1000.000 kg / 6.000 m³')).toBeVisible();
  await page.screenshot({ path: info.outputPath('carrier-vehicle-mobile.png'), fullPage: true });

  const departure = new Date(Date.now() + 5 * 86_400_000);
  departure.setUTCHours(1, 0, 0, 0);
  const hoursAfter = (hours: number) => new Date(departure.getTime() + hours * 3600_000).toISOString();
  const bangkokInput = (hours: number) => hoursAfter(hours + 7).slice(0, 16);
  const label = 'SYNTHETIC QA ' + key;
  await page.getByRole('link', { name: 'เที่ยวรถ', exact: true }).click();
  await page.getByRole('link', { name: 'ประกาศเที่ยวรถ' }).click();
  await page.getByLabel('รถที่ใช้').selectOption({ label: plate });
  const origin = page.getByRole('group', { name: 'ต้นทาง' });
  const destination = page.getByRole('group', { name: 'ปลายทาง' });
  await origin.getByLabel('ชื่อสถานที่').fill(label);
  await origin.getByLabel('ละติจูด').fill('18.7');
  await origin.getByLabel('ลองจิจูด').fill('99');
  await destination.getByLabel('ชื่อสถานที่').fill('SYNTHETIC QA destination');
  await destination.getByLabel('ละติจูด').fill('13.7');
  await destination.getByLabel('ลองจิจูด').fill('100.5');
  await page.route('https://tile.openstreetmap.org/**', (route) => route.abort());
  const showMap = origin.getByRole('button', { name: 'เลือกพิกัดบนแผนที่' });
  await showMap.focus();
  await page.keyboard.press('Enter');
  await checkResponsive(page, 'PG-06');
  const map = origin.locator('.leaflet-container');
  await expect(map).toBeVisible();
  await expect(origin.getByRole('status')).toContainText('กรอกละติจูดและลองจิจูด');
  await expect(origin.getByRole('link', { name: 'OpenStreetMap' })).toHaveAttribute('href', 'https://www.openstreetmap.org/copyright');
  await map.click({ position: { x: 90, y: 70 } });
  await expect(origin.getByLabel('ละติจูด')).not.toHaveValue('18.7');
  await origin.getByLabel('ละติจูด').fill('18.7');
  await origin.getByLabel('ลองจิจูด').fill('99');
  await origin.getByRole('button', { name: 'ซ่อนแผนที่' }).click();
  await page.getByLabel('ออกเดินทาง (เวลาไทย)').fill(bangkokInput(0));
  await page.getByLabel('ถึงไม่เกิน (เวลาไทย)').fill(bangkokInput(14));
  await page.getByLabel('น้ำหนักว่าง (kg)').fill('600');
  await page.getByLabel('ปริมาตรว่าง (m³)').fill('2.4');
  await page.getByLabel('ระยะอ้อมสูงสุด (km)').fill('50');
  await page.getByLabel('ราคาเริ่มต้น (บาท)').fill('1700');
  await page.getByLabel('อัตราต่อระยะอ้อม (บาท/km)').fill('20');
  await page.screenshot({ path: info.outputPath('carrier-trip-form.png'), fullPage: true });
  await page.getByRole('button', { name: 'บันทึกเที่ยวรถ' }).click();
  await expect(page).toHaveURL(/\/carrier\/trips$/);
  await checkResponsive(page, 'PG-07 list');
  await page.getByRole('link', { name: new RegExp('SYNTHETIC QA ' + key) }).click();
  await expect(page.getByRole('heading', { name: new RegExp(label) })).toBeVisible();
  await checkResponsive(page, 'PG-07 detail');
  const tripId = new URL(page.url()).pathname.split('/').pop()!;
  await page.getByRole('link', { name: 'แก้ไขเที่ยวรถ' }).click();
  await page.getByLabel('ราคาเริ่มต้น (บาท)').fill('1750');
  await page.getByRole('button', { name: 'บันทึกเที่ยวรถ' }).click();
  await expect(page.getByText(/ราคาเริ่มต้น 1750\.00/)).toBeVisible();

  const api = await playwright.request.newContext({ baseURL });
  const bookingIds: string[] = [];
  try {
    const init = async () => (await (await api.get('/api/v1/auth/csrf')).json()) as components['schemas']['Csrf'];
    const anon = await init();
    expect((await api.post('/api/v1/auth/login', {
      headers: { [anon.headerName]: anon.token }, data: { email: shipper, password: shipperPassword },
    })).status()).toBe(200);
    const csrf = await init();
    const headers = { [csrf.headerName]: csrf.token };
    for (const cargoName of [label + ' reject', label + ' accept']) {
      const request = await api.post('/api/v1/requests', { headers, data: {
        cargo: { name: cargoName, category: 'GENERAL', capacity: { weightKg: '300', volumeM3: '1.2' }, requiresTemperatureControl: false, isHazardous: false },
        pickup: { label: 'SYNTHETIC QA pickup', latitude: '18.5', longitude: '99.1' },
        dropoff: { label: 'SYNTHETIC QA dropoff', latitude: '13.8', longitude: '100.6' },
        earliestPickupAt: hoursAfter(0), latestPickupAt: hoursAfter(3), deliveryDeadlineAt: hoursAfter(13),
        budgetThb: '2500', maxDetourKm: '50',
      } });
      expect(request.status()).toBe(201);
      const requestId = ((await request.json()) as components['schemas']['RequestView']).id;
      const route = await api.get(`/api/v1/requests/${requestId}/matches/${tripId}/route`);
      expect(route.status()).toBe(200);
      const estimate = (await route.json()) as components['schemas']['RouteView'];
      expect(estimate.source.kind).toBe('FIXTURE');
      const result = await api.post('/api/v1/bookings', { headers, data: { requestId, tripId, quoteToken: estimate.quoteToken } });
      expect(result.status()).toBe(201);
      bookingIds.push(((await result.json()) as components['schemas']['BookingView']).id);
    }
  } finally {
    await api.dispose();
  }

  await page.getByRole('link', { name: 'คำขอจอง', exact: true }).click();
  await checkResponsive(page, 'PG-08 list');
  await page.getByRole('link', { name: new RegExp('คำขอ #' + bookingIds[0] + ' ·') }).click();
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ปฏิเสธคำขอจอง' }).click();
  await expect(page.getByText('ปฏิเสธแล้ว', { exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'กลับไปรายการ' }).click();
  await page.getByRole('link', { name: new RegExp('คำขอ #' + bookingIds[1] + ' ·') }).click();
  await expect(page.getByRole('button', { name: 'รับคำขอจอง' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'ยกเลิกคำขอจอง' })).toHaveCount(0);
  await expect(page.getByText(/พื้นที่โดยประมาณ/)).toBeVisible();
  await checkResponsive(page, 'PG-08 detail');
  const menu = await page.getByRole('navigation', { name: 'พื้นที่ผู้ขนส่ง' }).boundingBox();
  expect(menu?.height).toBeLessThanOrEqual(72);
  await page.screenshot({ path: info.outputPath('carrier-incoming-mobile.png'), fullPage: true });
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'รับคำขอจอง' }).click();
  await expect(page.getByText('ตอบรับแล้ว', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'รับคำขอจอง' })).toHaveCount(0);

  const disposable = await page.evaluate(async ({ departureAt, latestArrivalAt, label }) => {
    const moduleUrl = '/src/features/auth/Account.tsx';
    const { session } = await import(moduleUrl) as typeof import('../src/features/auth/Account');
    const car = await session.api.POST('/api/v1/vehicles', { body: {
      licensePlate: `QA-${crypto.randomUUID().slice(0, 8)}`,
      vehicleType: 'TRUCK',
      maximumCapacity: { weightKg: '1000', volumeM3: '5' }, supportedCargo: ['GENERAL'],
    } });
    if (!car.data) throw new Error('Synthetic vehicle setup failed');
    const trip = await session.api.POST('/api/v1/trips', { body: {
      vehicleId: car.data.id, departureAt, latestArrivalAt,
      origin: { label, latitude: '18.7', longitude: '99' },
      destination: { label: 'SYNTHETIC QA destination', latitude: '13.7', longitude: '100.5' },
      advertisedCapacity: { weightKg: '600', volumeM3: '2.4' },
      maxDetourKm: '50', basePriceThb: '1700', detourRateThbPerKm: '20',
    } });
    if (!trip.data) throw new Error('Synthetic trip setup failed');
    return { tripId: trip.data.id, vehicleId: car.data.id };
  }, { departureAt: hoursAfter(0), latestArrivalAt: hoursAfter(14), label: label + ' cancel' });

  await page.goto(`/carrier/vehicles/${disposable.vehicleId}`);
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ปิดใช้งาน' }).click();
  await expect(page.getByRole('alert')).toBeVisible();
  await page.goto(`/carrier/trips/${disposable.tripId}`);
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ยกเลิกเที่ยวรถ' }).click();
  await expect(page.getByText('ยกเลิก', { exact: true })).toBeVisible();
  await page.goto(`/carrier/vehicles/${disposable.vehicleId}`);
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ปิดใช้งาน' }).click();
  await expect(page.getByText('รถบรรทุก · ปิดใช้งาน')).toBeVisible();
});
