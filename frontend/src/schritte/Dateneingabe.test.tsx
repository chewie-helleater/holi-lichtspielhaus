import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { buche, gibReservierungFrei, ladeReservierung } from '../generated';
import { Dateneingabe } from './Dateneingabe';

vi.mock('../generated');

const JETZT = new Date('2027-01-15T18:00:00Z').getTime();
const FEHLGESCHLAGEN = 'Das hat nicht geklappt. Bitte versuche es erneut.';
const GEBUCHT = {} as Awaited<ReturnType<typeof buche>>;

const onAbgelaufen = vi.fn();
const onGebucht = vi.fn();
const onFreigegeben = vi.fn();

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers({ now: JETZT, toFake: ['Date'] });
});

afterEach(() => {
  vi.useRealTimers();
});

function zeige() {
  render(
    <QueryClientProvider client={new QueryClient()}>
      <Dateneingabe
        vorstellung={{ id: 'vorstellung-1', filmTitel: 'Kaffee auf dem Mond', beginn: '2027-01-15T19:15:00Z' }}
        reservierung={{
          reservierungId: 'reservierung-1',
          token: 'geheim',
          plaetze: [
            { reihe: 3, platz: 7 },
            { reihe: 3, platz: 8 },
          ],
          endzeitpunkt: JETZT + 299_000,
        }}
        onAbgelaufen={onAbgelaufen}
        onGebucht={onGebucht}
        onRestzeit={vi.fn()}
        onFreigegeben={onFreigegeben}
      />
    </QueryClientProvider>,
  );
}

function trageEin(feld: string, wert: string) {
  fireEvent.change(screen.getByLabelText(feld), { target: { value: wert } });
}

function fuelleAus() {
  trageEin('Name', ' Erika Beispiel ');
  trageEin('Geburtsdatum', '1990-05-17');
  trageEin('E-Mail-Adresse', 'erika@example.org');
  fireEvent.click(screen.getByLabelText('Ich akzeptiere die AGB'));
  fireEvent.click(screen.getByLabelText('Ich akzeptiere die Datenschutzbestimmungen'));
}

function sendeAb() {
  fireEvent.click(screen.getByRole('button', { name: 'Verbindlich buchen' }));
}

function lasseAblaufen() {
  vi.setSystemTime(JETZT + 299_000);
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
}

test('zeigt Vorstellung, Plätze und Restzeit und meldet den Ablauf', () => {
  vi.useFakeTimers({ now: JETZT });
  zeige();

  expect(screen.getByRole('heading', { name: 'Deine Daten' })).toBeInTheDocument();
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.getByText('Reihe 3, Platz 7; Reihe 3, Platz 8')).toBeInTheDocument();
  expect(screen.getByRole('timer')).toHaveTextContent('Noch 4:59 Minuten reserviert');

  act(() => vi.advanceTimersByTime(294_000));
  expect(screen.getByRole('timer')).toHaveTextContent('Noch 0:05 Minuten reserviert');

  act(() => vi.advanceTimersByTime(5000));
  expect(onAbgelaufen).toHaveBeenCalledOnce();
});

test('bucht ohne Telefonnummer und Newsletter', async () => {
  vi.mocked(buche).mockResolvedValue(GEBUCHT);
  zeige();
  fuelleAus();
  sendeAb();

  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
  expect(buche).toHaveBeenCalledExactlyOnceWith({
    path: { reservierungId: 'reservierung-1' },
    headers: { 'Reservierung-Token': 'geheim' },
    body: {
      name: 'Erika Beispiel',
      geburtsdatum: '1990-05-17',
      email: 'erika@example.org',
      agbAkzeptiert: true,
      datenschutzAkzeptiert: true,
      newsletter: false,
    },
    throwOnError: true,
  });
});

test('bucht mit Telefonnummer und Newsletter', async () => {
  vi.mocked(buche).mockResolvedValue(GEBUCHT);
  zeige();
  fuelleAus();
  trageEin('Telefonnummer (optional)', '+49 421 12345');
  fireEvent.click(screen.getByLabelText('Ich möchte den Newsletter erhalten (optional)'));
  sendeAb();

  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
  expect(vi.mocked(buche).mock.lastCall?.[0].body).toMatchObject({
    telefonnummer: '+49 421 12345',
    newsletter: true,
  });
});

test('meldet leere Pflichtfelder am Feld und springt zum ersten', () => {
  zeige();
  sendeAb();

  const meldungen = {
    Name: 'Bitte gib deinen Namen ein.',
    Geburtsdatum: 'Bitte gib dein Geburtsdatum ein.',
    'E-Mail-Adresse': 'Bitte gib eine gültige E-Mail-Adresse ein.',
    'Ich akzeptiere die AGB': 'Bitte akzeptiere die AGB.',
    'Ich akzeptiere die Datenschutzbestimmungen': 'Bitte akzeptiere die Datenschutzbestimmungen.',
  };
  for (const [feld, meldung] of Object.entries(meldungen)) {
    expect(screen.getByLabelText(feld)).toHaveAccessibleDescription(meldung);
    expect(screen.getByLabelText(feld)).toBeInvalid();
  }
  expect(screen.getByLabelText('Telefonnummer (optional)')).toBeValid();
  expect(screen.getByLabelText('Name')).toHaveFocus();
  expect(buche).not.toHaveBeenCalled();
});

test.each([
  ['Name', '   ', 'Bitte gib deinen Namen ein.'],
  ['E-Mail-Adresse', 'erika', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['E-Mail-Adresse', 'max@example,de', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['E-Mail-Adresse', 'max@example..de', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['E-Mail-Adresse', 'max.@example.de', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['E-Mail-Adresse', 'max@example.de.', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['E-Mail-Adresse', 'max@-example.de', 'Bitte gib eine gültige E-Mail-Adresse ein.'],
  ['Geburtsdatum', '0190-05-17', 'Bitte prüfe das Jahr deines Geburtsdatums.'],
  ['Telefonnummer (optional)', 'ruf an', 'Bitte gib eine gültige Telefonnummer ein oder lass das Feld leer.'],
])('lehnt ungültige Eingabe in %s ab', (feld, wert, meldung) => {
  zeige();
  fuelleAus();
  trageEin(feld, wert);
  sendeAb();

  expect(screen.getByLabelText(feld)).toHaveAccessibleDescription(meldung);
  expect(screen.getByLabelText(feld)).toHaveFocus();
  expect(buche).not.toHaveBeenCalled();
});

test('vergleicht das Geburtsdatum mit dem heutigen Tag in der Ortszeit des Kinos', async () => {
  vi.mocked(buche).mockResolvedValue(GEBUCHT);
  // In Berlin ist schon der 16. Januar, in UTC noch der 15.
  vi.setSystemTime('2027-01-15T23:30:00Z');
  zeige();
  fuelleAus();
  trageEin('Geburtsdatum', '2027-01-16');
  sendeAb();
  expect(screen.getByLabelText('Geburtsdatum')).toHaveAccessibleDescription(
    'Das Geburtsdatum muss in der Vergangenheit liegen.',
  );

  trageEin('Geburtsdatum', '2027-01-15');
  sendeAb();
  await waitFor(() => expect(buche).toHaveBeenCalledOnce());
  expect(screen.getByLabelText('Geburtsdatum')).toBeValid();
});

test.each(['max.o\'neil+kino@sub.example-kino.de', 'jürgen@köln.example'])('erlaubt die E-Mail-Adresse %s', async (email) => {
  vi.mocked(buche).mockResolvedValue(GEBUCHT);
  zeige();
  fuelleAus();
  trageEin('E-Mail-Adresse', email);
  sendeAb();

  await waitFor(() => expect(buche).toHaveBeenCalledOnce());
});

test('behandelt eine schon gebuchte Reservierung wie eine erfolgreiche Buchung', async () => {
  vi.mocked(buche).mockRejectedValue({ type: 'urn:holi:problem:bereits-gebucht' });
  zeige();
  fuelleAus();
  sendeAb();

  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
});

test.each(['reservierung-abgelaufen', 'reservierung-nicht-gefunden'])('meldet %s als Ablauf', async (name) => {
  vi.mocked(buche).mockRejectedValue({ type: `urn:holi:problem:${name}` });
  zeige();
  fuelleAus();
  sendeAb();

  await waitFor(() => expect(onAbgelaufen).toHaveBeenCalledOnce());
});

test('behält bei anderen Fehlern die Eingaben und erlaubt einen neuen Versuch', async () => {
  vi.mocked(buche).mockRejectedValueOnce(new TypeError('Kein Netz')).mockResolvedValueOnce(GEBUCHT);
  zeige();
  fuelleAus();
  sendeAb();

  expect(await screen.findByRole('alert')).toHaveTextContent(FEHLGESCHLAGEN);
  expect(screen.getByLabelText('E-Mail-Adresse')).toHaveValue('erika@example.org');

  sendeAb();
  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
});

test('sperrt den Button beim Senden und wartet am Ende der Zeit auf die Antwort', async () => {
  let antworte: (antwort: typeof GEBUCHT) => void = () => {};
  vi.mocked(buche).mockReturnValue(
    new Promise((resolve) => {
      antworte = resolve;
    }) as unknown as ReturnType<typeof buche>,
  );
  zeige();
  fuelleAus();
  sendeAb();
  await waitFor(() => expect(screen.getByRole('button', { name: 'Verbindlich buchen' })).toBeDisabled());

  lasseAblaufen();
  expect(onAbgelaufen).not.toHaveBeenCalled();
  expect(ladeReservierung).not.toHaveBeenCalled();

  antworte(GEBUCHT);
  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
});

const ZEIT_UM = 'Die Zeit ist um, und der Stand deiner Buchung ist noch unklar. Bitte versuche es erneut.';
const ABGELAUFEN = { type: 'urn:holi:problem:reservierung-abgelaufen', status: 410 };
const UNGUELTIG = { title: 'Bad Request', status: 400 };

test.each([
  ['einem Netzfehler', new TypeError('Kein Netz')],
  ['abgelehnten Angaben', UNGUELTIG],
])('fragt beim Ablauf nach %s den Server', async (_, fehler) => {
  vi.mocked(buche).mockRejectedValue(fehler);
  vi.mocked(ladeReservierung).mockRejectedValue(ABGELAUFEN);
  zeige();
  fuelleAus();
  sendeAb();
  await screen.findByRole('alert');
  expect(ladeReservierung).not.toHaveBeenCalled();

  // Nur der Takt, ohne Rückkehr in den Vordergrund
  vi.setSystemTime(JETZT + 299_000);

  await waitFor(() => expect(onAbgelaufen).toHaveBeenCalledOnce(), { timeout: 2000 });
});

test('zeigt beim Ablauf nach einem Netzfehler die Bestätigung, wenn die Buchung angekommen ist', async () => {
  vi.mocked(buche).mockRejectedValue(new TypeError('Kein Netz'));
  vi.mocked(ladeReservierung).mockResolvedValue({
    data: { status: 'GEBUCHT', plaetze: [] },
  } as unknown as Awaited<ReturnType<typeof ladeReservierung>>);
  zeige();
  fuelleAus();
  sendeAb();
  await screen.findByRole('alert');
  vi.setSystemTime(JETZT + 299_000);

  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce(), { timeout: 2000 });
  expect(onAbgelaufen).not.toHaveBeenCalled();
});

test('sagt ohne Antwort beim Ablauf, dass der Stand unklar ist', async () => {
  vi.mocked(buche).mockRejectedValue(new TypeError('Kein Netz'));
  vi.mocked(ladeReservierung).mockRejectedValue(new TypeError('Kein Netz'));
  zeige();
  fuelleAus();
  sendeAb();
  await screen.findByRole('alert');
  vi.setSystemTime(JETZT + 299_000);

  expect(await screen.findByText(ZEIT_UM, undefined, { timeout: 2000 })).toHaveAttribute('role', 'alert');
  expect(onAbgelaufen).not.toHaveBeenCalled();
  expect(screen.getByRole('button', { name: 'Verbindlich buchen' })).toBeEnabled();
});

test.each([
  ['Verbindlich buchen', buche],
  ['Anderen Platz wählen', gibReservierungFrei],
])('holt die Abfrage nach, wenn „%s“ erst nach dem Ablauf scheitert', async (name, aufruf) => {
  let scheitere: (fehler: Error) => void = () => {};
  vi.mocked(aufruf).mockReturnValue(
    new Promise((_, reject) => {
      scheitere = reject;
    }) as never,
  );
  vi.mocked(ladeReservierung).mockRejectedValue(ABGELAUFEN);
  zeige();
  fuelleAus();
  fireEvent.click(screen.getByRole('button', { name }));
  await waitFor(() => expect(screen.getByRole('button', { name })).toBeDisabled());
  lasseAblaufen();
  expect(onAbgelaufen).not.toHaveBeenCalled();

  scheitere(new TypeError('Kein Netz'));

  await waitFor(() => expect(onAbgelaufen).toHaveBeenCalledOnce());
});

test('verweist bei abgelehnten Angaben auf die Eingaben', async () => {
  vi.mocked(buche).mockRejectedValue(UNGUELTIG);
  zeige();
  fuelleAus();
  sendeAb();

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Deine Angaben wurden nicht angenommen. Bitte prüfe vor allem E-Mail-Adresse und Telefonnummer.',
  );
});

test('verwirft den Stand, wenn inzwischen freigegeben wird', async () => {
  let antworte: (fehler: unknown) => void = () => {};
  vi.mocked(ladeReservierung).mockReturnValue(
    new Promise((_, reject) => {
      antworte = reject;
    }) as never,
  );
  vi.mocked(gibReservierungFrei).mockReturnValue(new Promise(() => {}) as never);
  zeige();
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
  waehleAnderenPlatz();
  await waitFor(() => expect(screen.getByRole('button', { name: 'Anderen Platz wählen' })).toBeDisabled());

  await act(async () => antworte({ type: 'urn:holi:problem:reservierung-nicht-gefunden' }));

  expect(onAbgelaufen).not.toHaveBeenCalled();
});

test('warnt eine Minute vor dem Ablauf', () => {
  vi.useFakeTimers({ now: JETZT });
  zeige();
  act(() => vi.advanceTimersByTime(238_000));
  expect(screen.getByRole('status')).toBeEmptyDOMElement();

  act(() => vi.advanceTimersByTime(1000));
  expect(screen.getByRole('status')).toHaveTextContent('Deine Reservierung läuft in höchstens einer Minute ab.');
});

function waehleAnderenPlatz() {
  fireEvent.click(screen.getByRole('button', { name: 'Anderen Platz wählen' }));
}

test('gibt die Reservierung frei', async () => {
  vi.mocked(gibReservierungFrei).mockResolvedValue({} as Awaited<ReturnType<typeof gibReservierungFrei>>);
  zeige();
  waehleAnderenPlatz();

  await waitFor(() => expect(onFreigegeben).toHaveBeenCalledOnce());
  expect(gibReservierungFrei).toHaveBeenCalledExactlyOnceWith({
    path: { reservierungId: 'reservierung-1' },
    headers: { 'Reservierung-Token': 'geheim' },
    throwOnError: true,
  });
});

test('behandelt eine schon gelöschte Reservierung als freigegeben', async () => {
  vi.mocked(gibReservierungFrei).mockRejectedValue({ type: 'urn:holi:problem:reservierung-nicht-gefunden' });
  zeige();
  waehleAnderenPlatz();

  await waitFor(() => expect(onFreigegeben).toHaveBeenCalledOnce());
});

test('zeigt statt der Freigabe die Buchung, wenn schon gebucht ist', async () => {
  vi.mocked(gibReservierungFrei).mockRejectedValue({ type: 'urn:holi:problem:bereits-gebucht' });
  zeige();
  waehleAnderenPlatz();

  await waitFor(() => expect(onGebucht).toHaveBeenCalledOnce());
  expect(onFreigegeben).not.toHaveBeenCalled();
});

test('behält die Reservierung, wenn das Freigeben scheitert, und räumt die Meldung beim Buchen weg', async () => {
  vi.mocked(gibReservierungFrei).mockRejectedValue(new TypeError('Kein Netz'));
  vi.mocked(buche).mockResolvedValue(GEBUCHT);
  zeige();
  waehleAnderenPlatz();

  expect(await screen.findByRole('alert')).toHaveTextContent(FEHLGESCHLAGEN);
  expect(onFreigegeben).not.toHaveBeenCalled();
  expect(screen.getByRole('timer')).toBeInTheDocument();

  sendeAb();
  await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument());
});

test('sperrt beim Freigeben beide Buttons und fragt nicht nach dem Stand', async () => {
  vi.mocked(gibReservierungFrei).mockReturnValue(
    new Promise(() => {}) as unknown as ReturnType<typeof gibReservierungFrei>,
  );
  zeige();
  waehleAnderenPlatz();

  await waitFor(() => expect(screen.getByRole('button', { name: 'Anderen Platz wählen' })).toBeDisabled());
  expect(screen.getByRole('button', { name: 'Verbindlich buchen' })).toBeDisabled();
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
  expect(ladeReservierung).not.toHaveBeenCalled();
});

test('sperrt das Freigeben, solange gebucht wird', async () => {
  vi.mocked(buche).mockReturnValue(new Promise(() => {}) as unknown as ReturnType<typeof buche>);
  zeige();
  fuelleAus();
  sendeAb();

  await waitFor(() => expect(screen.getByRole('button', { name: 'Anderen Platz wählen' })).toBeDisabled());
});
