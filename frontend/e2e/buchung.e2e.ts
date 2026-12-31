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

test('bucht einen Platz, den andere Gäste erst als reserviert und dann als gebucht sehen', async ({ page, browser }) => {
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

  await page.reload();
  await expect(page.getByRole('timer')).toHaveText(/^Noch [45]:\d\d Minuten reserviert$/);
  await expect(page.getByText(name!.replace(', frei', ''))).toBeVisible();

  await page.getByLabel('Name').fill('Erika Beispiel');
  await page.getByLabel('Geburtsdatum').fill('1990-05-17');
  await page.getByLabel('E-Mail-Adresse').fill('erika@example.org');
  await page.getByLabel('Ich akzeptiere die AGB').check();
  await page.getByLabel('Ich akzeptiere die Datenschutzbestimmungen').check();
  await page.getByRole('button', { name: 'Verbindlich buchen' }).click();

  await expect(page.getByRole('heading', { name: 'Deine Buchung ist bestätigt' })).toBeVisible();
  await expect(page.getByText(spielzeit)).toBeVisible();
  await expect(page.getByText(name!.replace(', frei', ''))).toBeVisible();
  // Der Saalplan des anderen Gastes lädt von selbst nach
  await expect(
    andereSeite.getByRole('button', { name: name!.replace('frei', 'gebucht'), exact: true }),
  ).toBeDisabled({ timeout: 10_000 });
  await andererGast.close();
});

test('gibt den Platz frei, wenn ein Gast einen anderen wählt', async ({ page }) => {
  await page.goto('/');
  await waehleSpielzeit(page);
  const freie = page.getByRole('button', { name: /, frei$/ });
  const name = await freie.nth(zufaellig(await freie.count())).getAttribute('aria-label');
  const platz = page.getByRole('button', { name: name!, exact: true });
  await platz.click();
  await page.getByRole('button', { name: 'Platz reservieren' }).click();

  await page.getByRole('button', { name: 'Anderen Platz wählen' }).click();

  await expect(page.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeVisible();
  await expect(platz).toBeEnabled();
  // Neu reservieren gelingt nur, wenn der Server den Platz wirklich freigegeben hat
  await platz.click();
  await page.getByRole('button', { name: 'Platz reservieren' }).click();
  await expect(page.getByRole('heading', { name: 'Deine Daten' })).toBeVisible();
});
