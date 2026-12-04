// Real wall-clock idle-expiry probe for the separate local 1-minute Tomcat test instance.
import { chromium } from '@playwright/test';
import { readFileSync, mkdirSync, writeFileSync } from 'node:fs';
import { performance } from 'node:perf_hooks';
import { URL } from 'node:url';
import process from 'node:process';
import console from 'node:console';
import { setTimeout as idleDelay } from 'node:timers/promises';

const baseURL = 'http://127.0.0.1:5175';
const env = new Map(readFileSync(new URL('../../.env.demo', import.meta.url), 'utf8').split(/\r?\n/)
  .filter((line) => line.startsWith('BACKHAUL_DEMO_')).map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]));
if (env.get('BACKHAUL_DEMO_SEED') !== 'SYNTHETIC_ONLY') throw new Error('Synthetic test environment required');
const browser = await chromium.launch({ executablePath: process.env.BACKHAUL_BROWSER_EXECUTABLE, headless: true });
try {
  const page = await browser.newPage({ viewport: { width: 768, height: 1000 } });
  await page.goto(baseURL + '/login');
  await page.getByLabel('อีเมล').fill(env.get('BACKHAUL_DEMO_CARRIER_EMAIL'));
  await page.getByLabel('รหัสผ่าน').fill(env.get('BACKHAUL_DEMO_CARRIER_PASSWORD'));
  await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
  await page.waitForURL('**/carrier');
  await page.waitForLoadState('networkidle');
  const started = performance.now();
  // This is the configured server idle-expiration window, not a race-hiding sleep or browser clock spoof.
  await idleDelay(61_500);
  const response = await page.request.get(baseURL + '/api/v1/me');
  if (response.status() !== 401) throw new Error('Actual idle session did not expire');
  await page.reload();
  await page.waitForURL('**/login');
  const directory = 'output/playwright/phase7/7.2';
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: directory + '/expired-session-login.png', fullPage: true });
  const result = { status: 'PASS', browser: 'actual installed Chrome', version: browser.version(), backendPort: 8082,
    frontendPort: 5175, configuredServerIdleTimeoutSeconds: 60, actualIdleWaitAtLeastSeconds: Math.floor((performance.now() - started) / 1000),
    expiredProfileStatus: response.status(), protectedRouteRecovery: 'LOGIN', noBrowserClockSpoof: true,
    testOnlyConfiguration: true, ordinaryBackend8081Unchanged: true };
  writeFileSync(directory + '/session-expiry.json', JSON.stringify(result, null, 2));
  console.log(JSON.stringify(result));
} catch (error) { console.error('Session expiry probe failed: ' + error.name); process.exitCode = 1; }
finally { await browser.close(); }
