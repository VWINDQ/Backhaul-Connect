import { expect, type Page } from '@playwright/test';

export async function checkResponsive(page: Page, id: string) {
  const original = page.viewportSize();
  try {
    await expect(page.getByRole('main').getByRole('heading', { level: 1 })).toBeVisible();
    await page.evaluate(() => document.fonts.ready);
    for (const width of [375, 768, 1440]) {
      await page.setViewportSize({ width, height: 850 });
      await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth),
        { message: id + ' must fit at ' + width + 'px' }).toBeLessThanOrEqual(width);
    }
  } finally {
    if (original) await page.setViewportSize(original);
  }
}
