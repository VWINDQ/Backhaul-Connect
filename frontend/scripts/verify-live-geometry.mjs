// One bounded real-provider journey. Never part of the repeatable/default test suite.
import { chromium, expect, request } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { readFileSync, mkdirSync, writeFileSync } from 'node:fs';
import { URL } from 'node:url';
import process from 'node:process';
import console from 'node:console';
import { Buffer } from 'node:buffer';

const baseURL = 'http://127.0.0.1:5176';
const values = new Map(readFileSync(new URL('../../.env.demo.phase7-live', import.meta.url), 'utf8').split(/\r?\n/)
  .filter((line) => line.startsWith('BACKHAUL_DEMO_')).map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
if (values.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY') throw new Error('Explicit isolated synthetic environment required');
const directory = 'output/playwright/phase7/7.3';
mkdirSync(directory, { recursive: true });
const result = { status: 'IN_PROGRESS', scope: 'one LIVE geometry smoke; no performance/capacity/truck suitability claim',
  basemap: 'controlled blank tiles; routing and booking responses are real', providerCallBudget: 6 };
const browser = await chromium.launch({ executablePath: process.env.BACKHAUL_BROWSER_EXECUTABLE, headless: true });
const carrier = await request.newContext({ baseURL });
const shipper = await request.newContext({ baseURL });
async function headers(api) {
  const csrf = await api.get('/api/v1/auth/csrf');
  expect(csrf.status()).toBe(200);
  const data = await csrf.json(); return { [data.headerName]: data.token };
}
async function call(api, method, path, data, status = 200) {
  const response = await api.fetch('/api/v1' + path, { method, data,
    headers: method === 'GET' ? {} : await headers(api) });
  // Diagnostics deliberately exclude request/response secrets and personal data.
  if (response.status() !== status) {
    const failure = await response.json().catch(() => ({}));
    result.failure = { path, expected: status, actual: response.status(), code: failure.code, traceId: failure.traceId };
    throw new Error('Unexpected status');
  }
  return response.json();
}
try {
  const credentials = [];
  for (const [api, role] of [[carrier, 'CARRIER'], [shipper, 'SHIPPER']]) {
    const user = { name: 'SYNTHETIC PUBLIC BERLIN ' + role, email: `phase7-live-${randomUUID()}@example.invalid`,
      password: randomUUID(), phone: '+66812345678', role };
    await call(api, 'POST', '/auth/register', user, 201);
    await call(api, 'POST', '/auth/login', { email: user.email, password: user.password });
    await headers(api); credentials.push(user);
  }
  const point = (label, latitude, longitude) => ({ label: 'SYNTHETIC PUBLIC ' + label, latitude, longitude });
  const departure = new Date(Date.now() + 7 * 86400000); departure.setUTCHours(1, 0, 0, 0);
  const at = (hours) => new Date(departure.getTime() + hours * 3600000).toISOString();
  const vehicle = await call(carrier, 'POST', '/vehicles', { licensePlate: 'P7LIVE-' + randomUUID().slice(0, 8),
    vehicleType: 'TRUCK', maximumCapacity: { weightKg: '1000', volumeM3: '5' }, supportedCargo: ['GENERAL'] }, 201);
  const trip = await call(carrier, 'POST', '/trips', { vehicleId: vehicle.id, departureAt: at(0), latestArrivalAt: at(14),
    origin: point('ORIGIN', '52.517037', '13.388860'), destination: point('DESTINATION', '52.500310', '13.419776'),
    advertisedCapacity: { weightKg: '600', volumeM3: '2.4' }, maxDetourKm: '50', basePriceThb: '1700', detourRateThbPerKm: '20' }, 201);
  const shipment = await call(shipper, 'POST', '/requests', {
    cargo: { name: 'SYNTHETIC PUBLIC BERLIN SMOKE', category: 'GENERAL', capacity: { weightKg: '300', volumeM3: '1.2' },
      requiresTemperatureControl: false, isHazardous: false },
    pickup: point('PICKUP', '52.529407', '13.397634'), dropoff: point('DROPOFF', '52.523219', '13.428555'),
    earliestPickupAt: at(0), latestPickupAt: at(3), deliveryDeadlineAt: at(13), budgetThb: '2500', maxDetourKm: '50' }, 201);
  const context = await browser.newContext({ baseURL, viewport: { width: 1440, height: 1080 } });
  await context.route('https://tile.openstreetmap.org/**', (route) => route.fulfill({ contentType: 'image/png',
    body: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=', 'base64') }));
  const page = await context.newPage();
  await page.goto('/login');
  await page.getByLabel('อีเมล').fill(credentials[1].email);
  await page.getByLabel('รหัสผ่าน').fill(credentials[1].password);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await page.waitForURL('**/shipper');
  const comparisonResponse = page.waitForResponse((response) => response.url().includes(`/matches/${trip.id}/route`));
  await page.goto(`/shipper/requests/${shipment.id}/matches/${trip.id}`);
  const comparison = await comparisonResponse;
  if (comparison.status() !== 200) { result.failure = { stage: 'comparison', actual: comparison.status() }; throw new Error('LIVE comparison unavailable'); }
  const route = await comparison.json();
  expect(route.source.kind).toBe('LIVE');
  expect(route.originalGeometry).toBeNull(); expect(route.newGeometry).toBeNull();
  result.beforeAcceptance = { source: route.source.kind, originalRedacted: true, newRedacted: true };
  await expect(page.getByRole('link', { name: 'OSRM', exact: true })).toBeVisible();
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'ส่งคำขอจอง' }).click();
  await expect(page).toHaveURL(/\/shipper\/bookings\/\d+$/);
  const bookingId = new URL(page.url()).pathname.split('/').pop();
  const pending = await call(carrier, 'GET', `/bookings/${bookingId}`);
  const accepted = await call(carrier, 'POST', `/bookings/${bookingId}/accept`, { rowVersion: pending.rowVersion });
  expect(accepted.status).toBe('ACCEPTED');
  const view = await call(shipper, 'GET', `/bookings/${bookingId}`);
  expect(view.visibility.geometryRedacted).toBe(false);
  expect(view.estimatedRouteSummary.sourceKind).toBe('LIVE');
  result.afterAcceptance = { source: view.estimatedRouteSummary.sourceKind, geometryRedacted: false,
    originalPoints: view.estimatedRouteSummary.originalGeometry.coordinates.length,
    newPoints: view.estimatedRouteSummary.newGeometry.coordinates.length };
  expect(result.afterAcceptance.originalPoints).toBeGreaterThan(2); expect(result.afterAcceptance.newPoints).toBeGreaterThan(2);
  await page.reload();
  await page.getByRole('button', { name: 'แสดงแผนที่การจอง' }).click();
  await expect(page.locator('.leaflet-container')).toBeVisible();
  await expect(page.locator('.leaflet-overlay-pane path[stroke="#171714"][stroke-dasharray]')).toHaveCount(1);
  await expect(page.locator('.leaflet-overlay-pane path[stroke="#a16d00"]')).toHaveCount(1);
  await expect(page.getByRole('link', { name: 'OSRM', exact: true })).toBeVisible();
  await page.screenshot({ path: directory + '/live-authorized-geometry.png', fullPage: true });
  result.status = 'PASS'; result.browser = 'actual installed Chrome'; result.browserVersion = browser.version();
} catch (error) { result.status = 'FAILED'; result.exceptionType = error.name; process.exitCode = 1; }
finally {
  writeFileSync(directory + '/live-geometry.json', JSON.stringify(result, null, 2) + '\n');
  console.log(JSON.stringify(result));
  await Promise.all([browser.close(), carrier.dispose(), shipper.dispose()]);
}
