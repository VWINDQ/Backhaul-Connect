import { checkResponsive } from './responsive';
import { expect, test } from './fixtures';

for (const width of [375, 768, 1280, 1440]) {
  test(`public frontend at ${width}px`, async ({ page, browserName }, testInfo) => {
    const tab = browserName === 'webkit' && process.platform === 'darwin' ? 'Alt+Tab' : 'Tab';
    await page.setViewportSize({ width, height: 900 });
    await page.goto('/');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await checkResponsive(page, 'PG-01');
    await page.evaluate(() => document.fonts.ready);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    await page.screenshot({ path: testInfo.outputPath(`landing-${width}.png`), fullPage: true });
    if (width === 375) {
      await page.keyboard.press(tab);
      await expect(page.getByRole('link', { name: 'ข้ามไปยังเนื้อหา' })).toBeFocused();
      await page.keyboard.press('Enter');
      await expect(page.getByRole('main')).toBeFocused();
      await page.keyboard.press(tab);
      await expect(page.locator('.hero-actions').getByRole('link', { name: 'เข้าสู่ระบบ' })).toBeFocused();
      await page.keyboard.press('Enter');
      await expect(page.getByRole('main')).toBeFocused();
    }
    const hero = page.locator('.hero-actions');
    if (width !== 375) {
      await expect(hero.getByRole('link', { name: 'สมัครสมาชิก' })).toHaveAttribute('href', '/register');
      await hero.getByRole('link', { name: 'เข้าสู่ระบบ' }).click();
    }
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'เข้าสู่ระบบ' })).toBeVisible();
    await page.getByRole('button', { name: 'เข้าสู่ระบบ' }).click();
    await expect(page.getByText('กรอกอีเมลให้ถูกต้อง')).toBeVisible();
    await expect(page.getByLabel('อีเมล')).toHaveAccessibleDescription('กรอกอีเมลให้ถูกต้อง');
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    await page.screenshot({ path: testInfo.outputPath(`login-${width}.png`), fullPage: true });
    await page.getByRole('link', { name: 'สมัครสมาชิก', exact: true }).first().click();
    await expect(page.getByLabel('บทบาท').getByRole('option')).toHaveCount(2);
    await checkResponsive(page, 'PG-02 register');
  });
}
