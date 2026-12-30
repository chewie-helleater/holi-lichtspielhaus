import { expect, test } from '@playwright/test';

test('zeigt die Startseite ohne waagerechtes Scrollen', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Holi Lichtspielhaus' })).toBeVisible();
  const ueberstand = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(ueberstand).toBe(0);
});
