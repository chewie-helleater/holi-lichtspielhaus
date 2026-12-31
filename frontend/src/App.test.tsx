import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { App } from './App';
import { buche, gibReservierungFrei, ladeFilme, ladeReservierung, ladeSaalplan, reserviere } from './generated';

vi.mock('./generated');

const ABGELAUFEN = 'Deine Reservierung ist abgelaufen. Bitte wähle erneut einen Platz.';
const ZUGRIFF = { reservierungId: 'reservierung-1', token: 'geheim' };

beforeEach(() => {
  vi.resetAllMocks();
  sessionStorage.clear();
  vi.mocked(ladeFilme).mockResolvedValue({
    data: [
      {
        id: 'film-1',
        titel: 'Kaffee auf dem Mond',
        vorstellungen: [{ id: 'vorstellung-1', beginn: '2027-01-15T19:15:00Z' }],
      },
    ],
  } as Awaited<ReturnType<typeof ladeFilme>>);
  vi.mocked(ladeSaalplan).mockResolvedValue({
    data: { plaetze: [{ reihe: 1, platz: 1, status: 'FREI' }] },
  } as Awaited<ReturnType<typeof ladeSaalplan>>);
  vi.mocked(reserviere).mockResolvedValue({
    data: {
      reservierungId: 'reservierung-1',
      token: 'geheim',
      gueltigBis: '2027-01-15T18:05:00Z',
      restSekunden: 300,
      plaetze: [{ reihe: 1, platz: 1 }],
    },
  } as Awaited<ReturnType<typeof reserviere>>);
  zeige();
});

function zeige() {
  return render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <App />
    </QueryClientProvider>,
  );
}

function ladeNeu() {
  cleanup();
  zeige();
}

function stand(status: 'RESERVIERT' | 'GEBUCHT', restSekunden?: number) {
  return {
    data: {
      status,
      restSekunden,
      vorstellung: { id: 'vorstellung-1', filmTitel: 'Kaffee auf dem Mond', beginn: '2027-01-15T19:15:00Z' },
      plaetze: [{ reihe: 1, platz: 1 }],
    },
  } as Awaited<ReturnType<typeof ladeReservierung>>;
}

async function kehreZurueck() {
  await act(async () => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
}

afterEach(() => {
  vi.useRealTimers();
});

async function reservierePlatz() {
  fireEvent.click(await screen.findByRole('button', { name: 'Fr., 15.01., 20:15 Uhr' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' }));
  fireEvent.click(screen.getByRole('button', { name: 'Platz reservieren' }));
}

test('zeigt den Namen des Kinos als Überschrift', () => {
  expect(screen.getByRole('heading', { level: 1, name: 'Holi Lichtspielhaus' })).toBeInTheDocument();
});

test('führt nach der Wahl der Spielzeit zur Platzwahl', async () => {
  expect(screen.queryByRole('heading', { name: 'Sitzplatz wählen' })).not.toBeInTheDocument();

  fireEvent.click(await screen.findByRole('button', { name: 'Fr., 15.01., 20:15 Uhr' }));

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.queryByRole('heading', { name: 'Film und Spielzeit wählen' })).not.toBeInTheDocument();
});

test('führt von der Platzwahl zurück zur Filmauswahl', async () => {
  fireEvent.click(await screen.findByRole('button', { name: 'Fr., 15.01., 20:15 Uhr' }));

  fireEvent.click(screen.getByRole('button', { name: 'Andere Spielzeit' }));

  expect(screen.getByRole('heading', { name: 'Film und Spielzeit wählen' })).toBeInTheDocument();
});

test('führt nach dem Reservieren zur Dateneingabe und nach dem Ablauf zurück zur Platzwahl', async () => {
  await reservierePlatz();
  expect(await screen.findByRole('heading', { name: 'Deine Daten' })).toBeInTheDocument();

  vi.useFakeTimers({ now: Date.now() + 300_000, toFake: ['Date'] });
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
  expect(screen.getByRole('alert')).toHaveTextContent(
    'Deine Reservierung ist abgelaufen. Bitte wähle erneut einen Platz.',
  );
});

test('führt bei einer begonnenen Vorstellung zurück zur Filmauswahl', async () => {
  vi.mocked(reserviere).mockRejectedValue({ type: 'urn:holi:problem:vorstellung-begonnen' });
  await reservierePlatz();

  expect(await screen.findByRole('heading', { name: 'Film und Spielzeit wählen' })).toBeInTheDocument();
  expect(screen.getByRole('alert')).toHaveTextContent('Diese Vorstellung hat schon begonnen.');
});

test('bestätigt die Buchung und beginnt auf Wunsch von vorn', async () => {
  vi.mocked(buche).mockResolvedValue({} as Awaited<ReturnType<typeof buche>>);
  await reservierePlatz();
  fireEvent.change(await screen.findByLabelText('Name'), { target: { value: 'Erika Beispiel' } });
  fireEvent.change(screen.getByLabelText('Geburtsdatum'), { target: { value: '1990-05-17' } });
  fireEvent.change(screen.getByLabelText('E-Mail-Adresse'), { target: { value: 'erika@example.org' } });
  fireEvent.click(screen.getByLabelText('Ich akzeptiere die AGB'));
  fireEvent.click(screen.getByLabelText('Ich akzeptiere die Datenschutzbestimmungen'));
  fireEvent.click(screen.getByRole('button', { name: 'Verbindlich buchen' }));

  expect(await screen.findByRole('heading', { name: 'Deine Buchung ist bestätigt' })).toBeInTheDocument();
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.getByText('Reihe 1, Platz 1')).toBeInTheDocument();
  expect(screen.queryByRole('timer')).not.toBeInTheDocument();

  fireEvent.click(screen.getByRole('button', { name: 'Neue Buchung' }));
  expect(screen.getByRole('heading', { name: 'Film und Spielzeit wählen' })).toBeInTheDocument();
});

test('setzt die Reservierung nach dem Neuladen mit der Restzeit des Servers fort', async () => {
  await reservierePlatz();
  await screen.findByRole('heading', { name: 'Deine Daten' });
  expect(JSON.parse(sessionStorage.getItem('reservierung')!)).toEqual(ZUGRIFF);

  vi.mocked(ladeReservierung).mockResolvedValue(stand('RESERVIERT', 120));
  ladeNeu();

  expect(screen.getByText('Deine Reservierung wird geladen …')).toBeInTheDocument();
  expect(await screen.findByRole('timer')).toHaveTextContent('Noch 2:00 Minuten reserviert');
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.getByText('Reihe 1, Platz 1')).toBeInTheDocument();
  expect(ladeReservierung).toHaveBeenCalledWith({
    path: { reservierungId: 'reservierung-1' },
    headers: { 'Reservierung-Token': 'geheim' },
    throwOnError: true,
  });
});

test('zeigt nach dem Neuladen einer Buchung die Bestätigung, bis eine neue beginnt', async () => {
  sessionStorage.setItem('reservierung', JSON.stringify(ZUGRIFF));
  vi.mocked(ladeReservierung).mockResolvedValue(stand('GEBUCHT'));
  ladeNeu();

  expect(await screen.findByRole('heading', { name: 'Deine Buchung ist bestätigt' })).toBeInTheDocument();
  expect(sessionStorage.getItem('reservierung')).not.toBeNull();

  fireEvent.click(screen.getByRole('button', { name: 'Neue Buchung' }));
  expect(sessionStorage.getItem('reservierung')).toBeNull();
});

test.each(['reservierung-abgelaufen', 'reservierung-nicht-gefunden'])(
  'beginnt nach dem Neuladen bei %s mit der Filmauswahl',
  async (name) => {
    sessionStorage.setItem('reservierung', JSON.stringify(ZUGRIFF));
    vi.mocked(ladeReservierung).mockRejectedValue({ type: `urn:holi:problem:${name}` });
    ladeNeu();

    expect(await screen.findByRole('heading', { name: 'Film und Spielzeit wählen' })).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent(ABGELAUFEN);
    await waitFor(() => expect(sessionStorage.getItem('reservierung')).toBeNull());
  },
);

test('behält die Reservierung bei einem Netzfehler nach dem Neuladen und versucht es erneut', async () => {
  sessionStorage.setItem('reservierung', JSON.stringify(ZUGRIFF));
  vi.mocked(ladeReservierung).mockRejectedValueOnce(new TypeError('Kein Netz'));
  ladeNeu();

  expect(await screen.findByText('Deine Reservierung konnte nicht geladen werden.')).toBeInTheDocument();
  expect(sessionStorage.getItem('reservierung')).not.toBeNull();

  vi.mocked(ladeReservierung).mockResolvedValue(stand('RESERVIERT', 60));
  fireEvent.click(screen.getByRole('button', { name: 'Erneut versuchen' }));
  expect(await screen.findByRole('timer')).toHaveTextContent('Noch 1:00 Minuten reserviert');
});

test('übernimmt bei der Rückkehr in den Vordergrund die Restzeit und behält die Eingaben', async () => {
  await reservierePlatz();
  fireEvent.change(await screen.findByLabelText('Name'), { target: { value: 'Erika Beispiel' } });

  vi.mocked(ladeReservierung).mockResolvedValue(stand('RESERVIERT', 120));
  await kehreZurueck();

  expect(screen.getByRole('timer')).toHaveTextContent('Noch 2:00 Minuten reserviert');
  expect(screen.getByLabelText('Name')).toHaveValue('Erika Beispiel');
});

test('fragt nicht nach, wenn die Seite in den Hintergrund geht', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');

  vi.spyOn(document, 'visibilityState', 'get').mockReturnValueOnce('hidden');
  await kehreZurueck();

  expect(ladeReservierung).not.toHaveBeenCalled();
});

test('führt bei der Rückkehr zu einer gebuchten Reservierung zur Bestätigung', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');

  vi.mocked(ladeReservierung).mockResolvedValue(stand('GEBUCHT'));
  await kehreZurueck();

  expect(screen.getByRole('heading', { name: 'Deine Buchung ist bestätigt' })).toBeInTheDocument();
});

test('führt bei der Rückkehr zu einer verfallenen Reservierung zur Platzwahl der Vorstellung', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');

  vi.mocked(ladeReservierung).mockRejectedValue({ type: 'urn:holi:problem:reservierung-abgelaufen' });
  await kehreZurueck();

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
  expect(screen.getByRole('alert')).toHaveTextContent(ABGELAUFEN);
  expect(sessionStorage.getItem('reservierung')).toBeNull();
});

test('lässt den Countdown bei der Rückkehr ohne Netz weiterlaufen', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');

  vi.mocked(ladeReservierung).mockRejectedValue(new TypeError('Kein Netz'));
  await kehreZurueck();

  expect(screen.getByRole('timer')).toHaveTextContent(/^Noch [45]:\d\d Minuten reserviert$/);
  expect(sessionStorage.getItem('reservierung')).not.toBeNull();
});

test('ignoriert eine verspätete Antwort, wenn die Reservierung inzwischen abgelaufen ist', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');
  let antworte: (antwort: ReturnType<typeof stand>) => void = () => {};
  vi.mocked(ladeReservierung).mockReturnValue(
    new Promise((resolve) => {
      antworte = resolve;
    }) as unknown as ReturnType<typeof ladeReservierung>,
  );
  await kehreZurueck();
  vi.useFakeTimers({ now: Date.now() + 300_000, toFake: ['Date'] });
  await kehreZurueck();
  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();

  await act(async () => antworte(stand('RESERVIERT', 1)));

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
});

test('führt nach dem Freigeben ohne Meldung zur Platzwahl mit frischem Saalplan', async () => {
  vi.mocked(gibReservierungFrei).mockResolvedValue({} as Awaited<ReturnType<typeof gibReservierungFrei>>);
  await reservierePlatz();
  const abfragen = vi.mocked(ladeSaalplan).mock.calls.length;
  fireEvent.click(await screen.findByRole('button', { name: 'Anderen Platz wählen' }));

  expect(await screen.findByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  expect(ladeSaalplan).toHaveBeenCalledTimes(abfragen + 1);
  expect(sessionStorage.getItem('reservierung')).toBeNull();
});

test('setzt den Fokus bei jedem Schrittwechsel auf die Überschrift, aber nicht beim Öffnen der Seite', async () => {
  const spielzeit = await screen.findByRole('button', { name: 'Fr., 15.01., 20:15 Uhr' });
  expect(document.body).toHaveFocus();

  fireEvent.click(spielzeit);
  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toHaveFocus();

  fireEvent.click(await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' }));
  fireEvent.click(screen.getByRole('button', { name: 'Platz reservieren' }));
  const daten = await screen.findByRole('heading', { name: 'Deine Daten' });
  await waitFor(() => expect(daten).toHaveFocus());
  screen.getByLabelText('Name').focus();

  vi.mocked(ladeReservierung).mockResolvedValue(stand('RESERVIERT', 120));
  await kehreZurueck();
  expect(screen.getByLabelText('Name')).toHaveFocus();
});

test('scrollt beim Schrittwechsel nicht von einer Meldung weg', async () => {
  await reservierePlatz();
  await screen.findByRole('timer');
  const fokus = vi.spyOn(HTMLElement.prototype, 'focus');

  vi.mocked(ladeReservierung).mockRejectedValue({ type: 'urn:holi:problem:reservierung-abgelaufen' });
  await kehreZurueck();

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toHaveFocus();
  expect(fokus).toHaveBeenLastCalledWith({ preventScroll: true });
});

test('erlaubt eine neue Buchung, wenn sich die Reservierung nicht laden lässt', async () => {
  sessionStorage.setItem('reservierung', JSON.stringify(ZUGRIFF));
  vi.mocked(ladeReservierung).mockRejectedValue(new TypeError('Kein Netz'));
  ladeNeu();

  fireEvent.click(await screen.findByRole('button', { name: 'Neue Buchung' }));

  expect(screen.getByRole('heading', { name: 'Film und Spielzeit wählen' })).toBeInTheDocument();
  expect(sessionStorage.getItem('reservierung')).toBeNull();
});
