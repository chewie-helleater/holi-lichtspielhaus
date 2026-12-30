import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { ladeSaalplan, type Platzbelegung } from '../generated';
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

function zeige() {
  const onZurueck = vi.fn();
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <PlatzAuswahl vorstellung={vorstellung} onZurueck={onZurueck} />
    </QueryClientProvider>,
  );
  return onZurueck;
}

beforeEach(() => {
  vi.mocked(ladeSaalplan).mockReset();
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
  const onZurueck = zeige();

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
