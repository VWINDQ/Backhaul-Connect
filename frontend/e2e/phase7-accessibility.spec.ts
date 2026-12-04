import { readFileSync } from 'node:fs';
import { test, expect } from './fixtures';

test.skip(process.env.BACKHAUL_REAL_DEMO !== '1', 'Requires isolated backend');

test('keyboard focus, accessible form errors, 200-percent CSS zoom reflow and map resizing', async ({ page, browserName }, info) => {
  // macOS WebKit/Safari defaults use Option-Tab for links; do not modify user system preferences.
  const tab = browserName === 'webkit' && process.platform === 'darwin' ? 'Alt+Tab' : 'Tab';
  await page.goto('/');
  await page.keyboard.press(tab);
  const skip = page.getByRole('link', { name: 'ข้ามไปยังเนื้อหา' });
  await expect(skip).toBeFocused();
  const focus = await skip.evaluate((element) => ({ width: getComputedStyle(element).outlineWidth,
    style: getComputedStyle(element).outlineStyle }));
  expect(focus.style).not.toBe('none'); expect(parseFloat(focus.width)).toBeGreaterThanOrEqual(2);
  await page.keyboard.press('Enter'); await expect(page.getByRole('main')).toBeFocused();
  await page.keyboard.press(tab); await page.keyboard.press('Enter'); await expect(page).toHaveURL(/\/login$/);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await expect(page.getByLabel('อีเมล')).toHaveAccessibleDescription('กรอกอีเมลให้ถูกต้อง');
  await page.setViewportSize({ width: 1440, height: 1080 });
  // Controlled CSS zoom tests layout reflow, not an unverified native-browser zoom or user study.
  await page.evaluate(() => { document.documentElement.style.zoom = '2'; });
  await expect(page.getByRole('button', { name: 'เข้าสู่ระบบ' })).toBeInViewport();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(1440);
  await page.screenshot({ path: info.outputPath('login-css-zoom-200.png'), fullPage: true });
  await page.evaluate(() => { document.documentElement.style.zoom = ''; });
  const values = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8').split(/\r?\n/)
    .filter((line) => /^BACKHAUL_DEMO_\w+=/.test(line)).map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
  if (values.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY') throw new Error('Synthetic test environment required');
  await page.getByLabel('อีเมล').fill(values.get('BACKHAUL_DEMO_CARRIER_EMAIL')!);
  await page.getByLabel('รหัสผ่าน').fill(values.get('BACKHAUL_DEMO_CARRIER_PASSWORD')!);
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click(); await expect(page).toHaveURL(/\/carrier$/);
  await page.goto('/carrier/trips/new');
  const origin = page.getByRole('group', { name: 'ต้นทาง' });
  const toggle = origin.getByRole('button', { name: 'เลือกพิกัดบนแผนที่' });
  await toggle.focus(); await page.keyboard.press('Enter');
  await expect(origin.locator('.leaflet-container')).toBeVisible();
  await expect(origin.getByRole('link', { name: 'OpenStreetMap' })).toHaveAttribute('href', 'https://www.openstreetmap.org/copyright');
  for (const width of [375, 768, 1440]) {
    await page.setViewportSize({ width, height: 1080 });
    await expect.poll(async () => (await origin.locator('.leaflet-container').boundingBox())?.width ?? Infinity).toBeLessThan(width);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    await page.screenshot({ path: info.outputPath(`map-resize-${width}.png`), fullPage: true });
  }
  await origin.getByRole('button', { name: 'ซ่อนแผนที่' }).focus(); await page.keyboard.press('Enter');
  await expect(origin.getByRole('button', { name: 'เลือกพิกัดบนแผนที่' })).toBeFocused();
});
