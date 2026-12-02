import { expect, test } from '@playwright/test';

for (const width of [375, 768, 1280, 1440]) {
  test(`public frontend at ${width}px`, async ({ page }, testInfo) => {
    await page.setViewportSize({ width, height: 900 });
    await page.goto('/');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await page.evaluate(() => document.fonts.ready);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    await page.screenshot({ path: testInfo.outputPath(`landing-${width}.png`), fullPage: true });
    const hero = page.locator('.hero-actions');
    await expect(hero.getByRole('link', { name: 'สมัครสมาชิก' })).toHaveAttribute('href', '/register');
    await hero.getByRole('link', { name: 'เข้าสู่ระบบ' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'เข้าสู่ระบบ' })).toBeVisible();
    await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
    await expect(page.getByText('กรอกอีเมลให้ถูกต้อง')).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    await page.screenshot({ path: testInfo.outputPath(`login-${width}.png`), fullPage: true });
    await page.getByRole('link', { name: 'สมัครสมาชิก', exact: true }).first().click();
    await expect(page.getByLabel('บทบาท').getByRole('option')).toHaveCount(2);
  });
}
