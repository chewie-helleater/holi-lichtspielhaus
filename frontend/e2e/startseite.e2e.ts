import { expect, test } from '@playwright/test';

test('zeigt die Startseite ohne waagerechtes Scrollen', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Holi Lichtspielhaus' })).toBeVisible();
  // Erst messen, wenn das Programm geladen ist
  await expect(page.getByRole('button', { name: /Uhr$/ }).first()).toBeVisible();
  const ueberstand = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(ueberstand).toBe(0);
});
