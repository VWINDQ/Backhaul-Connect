import { defineConfig } from '@playwright/test';

const realDemo = process.env.BACKHAUL_REAL_DEMO === '1';
const webkit = process.env.BACKHAUL_BROWSER_ENGINE === 'webkit';
const port = realDemo ? 5174 : 5173;
// Bundled WebKit26/macOS27 stalls IPv4-literal navigation; localhost works with the same local server.
const baseURL = `http://${webkit ? 'localhost' : '127.0.0.1'}:${port}`;

export default defineConfig({
  testDir: './e2e',
  retries: 0,
  use: {
    baseURL,
    browserName: webkit ? 'webkit' : 'chromium',
    launchOptions: { executablePath: process.env.BACKHAUL_BROWSER_EXECUTABLE },
  },
  webServer: {
    command: `node node_modules/vite/bin/vite.js --port ${port} --strictPort`,
    url: baseURL,
    reuseExistingServer: !realDemo && !process.env.CI,
    ...(realDemo && { env: { BACKHAUL_API_ORIGIN: 'http://127.0.0.1:8081' } }),
  },
});
