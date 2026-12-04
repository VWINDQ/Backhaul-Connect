import { test as base, expect } from '@playwright/test';
import type { BrowserContext } from '@playwright/test';

export async function controlledBasemap(context: BrowserContext) {
  // Automated viewport/map tests must not bulk-download public OSM tiles.
  // Blank test basemap only: application APIs and route geometry are never intercepted.
  await context.route('https://tile.openstreetmap.org/**', (route) => route.fulfill({
    contentType: 'image/png',
    body: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jXioAAAAASUVORK5CYII=', 'base64'),
  }));
}

export const test = base.extend<{ controlledMap: void }>({
  controlledMap: [async ({ context }, use) => {
    await controlledBasemap(context);
    await use();
  }, { auto: true }],
});
export { expect };
