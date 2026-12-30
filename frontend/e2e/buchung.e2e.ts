import { expect, test } from '@playwright/test';

test('führt von der Spielzeit zur Platzwahl', async ({ page }) => {
  await page.goto('/');

  const spielzeit = page.getByRole('button', { name: /Uhr$/ }).first();
  const beschriftung = await spielzeit.innerText();
  await spielzeit.click();

  await expect(page.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeVisible();
  await expect(page.getByText(beschriftung)).toBeVisible();
});
