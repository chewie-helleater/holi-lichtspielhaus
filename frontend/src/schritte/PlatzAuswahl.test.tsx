import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { ladeSaalplan, type NeueReservierung, type Platzbelegung, reserviere } from '../generated';
import { PlatzAuswahl } from './PlatzAuswahl';

vi.mock('../generated');

const vorstellung = { id: 'vorstellung-1', filmTitel: 'Kaffee auf dem Mond', beginn: '2027-01-15T19:15:00Z' };

const plaetze: Platzbelegung[] = [
  { reihe: 1, platz: 1, status: 'FREI' },
  { reihe: 1, platz: 2, status: 'RESERVIERT' },
  { reihe: 2, platz: 1, status: 'GEBUCHT' },
  { reihe: 2, platz: 2, status: 'FREI' },
];

function antwort(data: Platzbelegung[]) {
  return { data: { plaetze: data } } as Awaited<ReturnType<typeof ladeSaalplan>>;
}

function zusage(data: NeueReservierung) {
  return { data } as Awaited<ReturnType<typeof reserviere>>;
}

function zeige(meldung?: string) {
  const onZurueck = vi.fn();
  const onReserviert = vi.fn();
  const onBegonnen = vi.fn();
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <PlatzAuswahl
        vorstellung={vorstellung}
        meldung={meldung}
        onZurueck={onZurueck}
        onReserviert={onReserviert}
        onBegonnen={onBegonnen}
      />
    </QueryClientProvider>,
  );
  return { onZurueck, onReserviert, onBegonnen };
}

beforeEach(() => {
  vi.mocked(ladeSaalplan).mockReset();
  vi.mocked(reserviere).mockReset();
});

afterEach(() => {
  vi.useRealTimers();
});

test('zeigt je Reihe die Plätze mit ihrem Zustand', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  zeige();

  const reihe1 = within(await screen.findByRole('group', { name: 'Reihe 1' }));
  expect(reihe1.getAllByRole('button')).toHaveLength(2);
  expect(reihe1.getByRole('button', { name: 'Reihe 1, Platz 1, frei' })).toBeEnabled();
  expect(reihe1.getByRole('button', { name: 'Reihe 1, Platz 2, reserviert' })).toBeDisabled();
  const reihe2 = within(screen.getByRole('group', { name: 'Reihe 2' }));
  expect(reihe2.getByRole('button', { name: 'Reihe 2, Platz 1, gebucht' })).toBeDisabled();
  expect(reihe2.getByRole('button', { name: 'Reihe 2, Platz 2, frei' })).toBeEnabled();
  expect(ladeSaalplan).toHaveBeenCalledWith({ path: { vorstellungId: 'vorstellung-1' }, throwOnError: true });
});

test('macht die Zustände auch ohne Farbe unterscheidbar', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  zeige();

  const frei = await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' });
  expect(frei).toHaveTextContent('1');
  expect(screen.getByRole('button', { name: 'Reihe 1, Platz 2, reserviert' })).toHaveTextContent('◐');
  expect(screen.getByRole('button', { name: 'Reihe 2, Platz 1, gebucht' })).toHaveTextContent('✕');

  fireEvent.click(frei);

  expect(frei).toHaveTextContent('✓');
  expect(
    within(screen.getByRole('list', { name: 'Legende' }))
      .getAllByRole('listitem')
      .map((eintrag) => eintrag.textContent),
  ).toEqual(['1 frei', '✓ ausgewählt', '◐ reserviert', '✕ gebucht']);
});

test('wählt immer nur einen Platz aus, ein zweiter Klick hebt die Auswahl auf', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  zeige();
  const erster = await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' });
  const zweiter = screen.getByRole('button', { name: 'Reihe 2, Platz 2, frei' });
  expect(erster).toHaveAttribute('aria-pressed', 'false');

  fireEvent.click(erster);
  expect(erster).toHaveAttribute('aria-pressed', 'true');

  fireEvent.click(zweiter);
  expect(erster).toHaveAttribute('aria-pressed', 'false');
  expect(zweiter).toHaveAttribute('aria-pressed', 'true');

  fireEvent.click(zweiter);
  expect(zweiter).toHaveAttribute('aria-pressed', 'false');
});

test('zeigt Film und Spielzeit und führt zurück zur Filmauswahl', () => {
  vi.mocked(ladeSaalplan).mockReturnValue(new Promise<never>(() => {}));
  const { onZurueck } = zeige();

  expect(screen.getByRole('heading', { name: 'Sitzplatz wählen' })).toBeInTheDocument();
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.getByRole('status')).toHaveTextContent('Der Saalplan wird geladen …');

  fireEvent.click(screen.getByRole('button', { name: 'Andere Spielzeit' }));
  expect(onZurueck).toHaveBeenCalledOnce();
});

test('lädt den Saalplan alle fünf Sekunden neu', async () => {
  vi.useFakeTimers();
  vi.mocked(ladeSaalplan)
    .mockResolvedValueOnce(antwort(plaetze))
    .mockResolvedValue(antwort([{ reihe: 1, platz: 1, status: 'GEBUCHT' }]));
  zeige();

  await act(() => vi.advanceTimersByTimeAsync(4900));
  expect(screen.getByRole('button', { name: 'Reihe 1, Platz 1, frei' })).toBeInTheDocument();

  await act(() => vi.advanceTimersByTimeAsync(200));
  expect(screen.getByRole('button', { name: 'Reihe 1, Platz 1, gebucht' })).toBeInTheDocument();
});

test('bietet nach einem Ladefehler einen neuen Versuch an', async () => {
  vi.mocked(ladeSaalplan).mockRejectedValueOnce(new Error('Netzfehler')).mockResolvedValue(antwort(plaetze));
  zeige();

  expect(await screen.findByRole('alert')).toHaveTextContent('Der Saalplan konnte nicht geladen werden.');
  fireEvent.click(screen.getByRole('button', { name: 'Erneut versuchen' }));

  expect(await screen.findByRole('group', { name: 'Reihe 1' })).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

async function waehlePlatzUndReserviere() {
  fireEvent.click(await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' }));
  fireEvent.click(screen.getByRole('button', { name: 'Platz reservieren' }));
}

test('reserviert den ausgewählten Platz und misst die Zeit ab dem Absenden', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  const uhr = vi.spyOn(Date, 'now');
  vi.mocked(reserviere).mockImplementation((async () => {
    uhr.mockReturnValue(1_009_000);
    return zusage({
      reservierungId: 'reservierung-1',
      token: 'geheim',
      gueltigBis: '2027-01-15T18:05:00Z',
      restSekunden: 300,
      plaetze: [{ reihe: 1, platz: 1 }],
    });
  }) as unknown as typeof reserviere);
  const { onReserviert } = zeige();
  const platz = await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' });
  const reservieren = screen.getByRole('button', { name: 'Platz reservieren' });
  expect(reservieren).toBeDisabled();

  fireEvent.click(platz);
  expect(reservieren).toBeEnabled();
  uhr.mockReturnValue(1_000_000);
  fireEvent.click(reservieren);

  await waitFor(() =>
    expect(onReserviert).toHaveBeenCalledExactlyOnceWith({
      reservierungId: 'reservierung-1',
      token: 'geheim',
      plaetze: [{ reihe: 1, platz: 1 }],
      endzeitpunkt: 1_300_000,
    }),
  );
  uhr.mockRestore();
  expect(reserviere).toHaveBeenCalledExactlyOnceWith({
    path: { vorstellungId: 'vorstellung-1' },
    body: { plaetze: [{ reihe: 1, platz: 1 }] },
    throwOnError: true,
  });
});

test('sperrt die Knöpfe beim Senden und hält den eigenen Platz nicht für vergeben', async () => {
  vi.useFakeTimers();
  vi.mocked(ladeSaalplan)
    .mockResolvedValueOnce(antwort(plaetze))
    .mockResolvedValue(antwort([{ reihe: 1, platz: 1, status: 'RESERVIERT' }]));
  vi.mocked(reserviere).mockReturnValue(new Promise<never>(() => {}));
  zeige();
  await act(() => vi.advanceTimersByTimeAsync(100));

  fireEvent.click(screen.getByRole('button', { name: 'Reihe 1, Platz 1, frei' }));
  fireEvent.click(screen.getByRole('button', { name: 'Platz reservieren' }));
  await act(() => vi.advanceTimersByTimeAsync(5000));

  expect(screen.getByRole('button', { name: 'Reihe 1, Platz 1, reserviert' })).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Platz reservieren' })).toBeDisabled();
  expect(screen.getByRole('button', { name: 'Andere Spielzeit' })).toBeDisabled();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('lädt den Saalplan neu, wenn der Platz schon vergeben ist', async () => {
  vi.mocked(ladeSaalplan)
    .mockResolvedValueOnce(antwort(plaetze))
    .mockResolvedValue(antwort([{ reihe: 1, platz: 1, status: 'GEBUCHT' }]));
  vi.mocked(reserviere).mockRejectedValue({ type: 'urn:holi:problem:platz-vergeben' });
  zeige();

  await waehlePlatzUndReserviere();

  expect(await screen.findByRole('alert')).toHaveTextContent('Dieser Platz ist leider schon vergeben.');
  expect(await screen.findByRole('button', { name: 'Reihe 1, Platz 1, gebucht' })).toBeDisabled();
  expect(screen.getByRole('button', { name: 'Platz reservieren' })).toBeDisabled();
});

test('meldet eine begonnene Vorstellung', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  vi.mocked(reserviere).mockRejectedValue({ type: 'urn:holi:problem:vorstellung-begonnen' });
  const { onBegonnen } = zeige();

  await waehlePlatzUndReserviere();

  await waitFor(() => expect(onBegonnen).toHaveBeenCalledOnce());
});

test('behält die Auswahl nach einem unerwarteten Fehler', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  vi.mocked(reserviere).mockRejectedValue(new TypeError('Failed to fetch'));
  zeige();

  await waehlePlatzUndReserviere();

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Das hat nicht geklappt. Bitte versuche es erneut.',
  );
  expect(screen.getByRole('button', { name: 'Platz reservieren' })).toBeEnabled();
});

test('hebt die Auswahl auf, wenn der Platz beim Nachladen vergeben ist', async () => {
  vi.useFakeTimers();
  vi.mocked(ladeSaalplan)
    .mockResolvedValueOnce(antwort(plaetze))
    .mockResolvedValue(antwort([{ reihe: 1, platz: 1, status: 'RESERVIERT' }]));
  zeige();
  await act(() => vi.advanceTimersByTimeAsync(100));
  fireEvent.click(screen.getByRole('button', { name: 'Reihe 1, Platz 1, frei' }));

  await act(() => vi.advanceTimersByTimeAsync(5000));

  expect(screen.getByRole('alert')).toHaveTextContent('Dieser Platz ist leider schon vergeben.');
  expect(screen.getByRole('button', { name: 'Platz reservieren' })).toBeDisabled();
});

test('zeigt eine mitgegebene Meldung bis zur nächsten Auswahl', async () => {
  vi.mocked(ladeSaalplan).mockResolvedValue(antwort(plaetze));
  zeige('Deine Reservierung ist abgelaufen.');
  expect(screen.getByRole('alert')).toHaveTextContent('Deine Reservierung ist abgelaufen.');

  fireEvent.click(await screen.findByRole('button', { name: 'Reihe 1, Platz 1, frei' }));

  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});
