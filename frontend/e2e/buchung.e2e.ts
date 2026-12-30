import { expect, test } from '@playwright/test';

test('führt von der Spielzeit zur Auswahl eines Platzes', async ({ page }) => {
  await page.goto('/');

  const spielzeit = page.getByRole('button', { name: /Uhr$/ }).first();
  const beschriftung = await spielzeit.innerText();
  await spielzeit.click();

  await expect(page.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeVisible();
  await expect(page.getByText(beschriftung)).toBeVisible();
  await expect(page.getByRole('button', { name: /^Reihe \d+, Platz \d+, / })).toHaveCount(200);

  // Ganz rechts: Auf dem Smartphone muss der Saalplan dafür scrollen, die Seite aber nicht
  const platz = page.getByRole('button', { name: 'Reihe 10, Platz 20, frei' });
  await platz.click();
  await expect(platz).toHaveAttribute('aria-pressed', 'true');
  const ueberstand = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(ueberstand).toBe(0);
});
