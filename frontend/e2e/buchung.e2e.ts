import { expect, type Page, test } from '@playwright/test';

/** Zufällig, damit sich parallele Tests nicht in die Quere kommen. */
function zufaellig(anzahl: number): number {
  return Math.floor(Math.random() * anzahl);
}

async function waehleSpielzeit(page: Page): Promise<string> {
  const spielzeiten = page.getByRole('button', { name: /Uhr$/ });
  await expect(spielzeiten.first()).toBeVisible();
  const spielzeit = spielzeiten.nth(zufaellig(await spielzeiten.count()));
  const beschriftung = await spielzeit.innerText();
  await spielzeit.click();
  await expect(page.getByRole('button', { name: /^Reihe \d+, Platz \d+, / })).toHaveCount(200);
  return beschriftung;
}

test('reserviert einen Platz, den andere Gäste danach als reserviert sehen', async ({ page, browser }) => {
  await page.goto('/');
  const spielzeit = await waehleSpielzeit(page);
  await expect(page.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeVisible();
  await expect(page.getByText(spielzeit)).toBeVisible();

  // Auf dem Smartphone muss der Saalplan für viele Plätze scrollen, die Seite aber nicht
  const freie = page.getByRole('button', { name: /, frei$/ });
  const name = await freie.nth(zufaellig(await freie.count())).getAttribute('aria-label');
  const platz = page.getByRole('button', { name: name!, exact: true });
  await platz.click();
  await expect(platz).toHaveAttribute('aria-pressed', 'true');
  const ueberstand = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(ueberstand).toBe(0);

  await page.getByRole('button', { name: 'Platz reservieren' }).click();

  await expect(page.getByRole('heading', { name: 'Deine Daten' })).toBeVisible();
  await expect(page.getByText(name!.replace(', frei', ''))).toBeVisible();
  await expect(page.getByRole('timer')).toHaveText(/^Noch [45]:\d\d Minuten reserviert$/);

  const andererGast = await browser.newContext();
  const andereSeite = await andererGast.newPage();
  await andereSeite.goto('/');
  await andereSeite.getByRole('button', { name: spielzeit, exact: true }).click();
  await expect(
    andereSeite.getByRole('button', { name: name!.replace('frei', 'reserviert'), exact: true }),
  ).toBeDisabled();
  await andererGast.close();
});
