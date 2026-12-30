import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { type Film, ladeFilme } from '../generated';
import { FilmAuswahl } from './FilmAuswahl';

vi.mock('../generated');

const filme: Film[] = [
  {
    id: 'film-1',
    titel: 'Der letzte Vorhang',
    vorstellungen: [
      { id: 'vorstellung-1', beginn: '2027-01-15T14:00:00Z' },
      { id: 'vorstellung-2', beginn: '2027-01-15T19:15:00Z' },
    ],
  },
  {
    id: 'film-2',
    titel: 'Kaffee auf dem Mond',
    vorstellungen: [{ id: 'vorstellung-3', beginn: '2027-01-15T16:30:00Z' }],
  },
];

function antwort(data: Film[]) {
  return { data } as Awaited<ReturnType<typeof ladeFilme>>;
}

function zeige() {
  const onAuswahl = vi.fn();
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <FilmAuswahl onAuswahl={onAuswahl} />
    </QueryClientProvider>,
  );
  return onAuswahl;
}

beforeEach(() => {
  vi.mocked(ladeFilme).mockReset();
});

test('zeigt je Film eine Überschrift und je Spielzeit einen Button', async () => {
  vi.mocked(ladeFilme).mockResolvedValue(antwort(filme));
  zeige();

  const vorhang = within(await screen.findByRole('region', { name: 'Der letzte Vorhang' }));
  expect(vorhang.getByRole('heading', { name: 'Der letzte Vorhang' })).toBeInTheDocument();
  expect(vorhang.getAllByRole('button').map((button) => button.textContent)).toEqual([
    'Fr., 15.01., 15:00 Uhr',
    'Fr., 15.01., 20:15 Uhr',
  ]);
  const mond = within(screen.getByRole('region', { name: 'Kaffee auf dem Mond' }));
  expect(mond.getByRole('button', { name: 'Fr., 15.01., 17:30 Uhr' })).toBeInTheDocument();
});

test('meldet die gewählte Vorstellung', async () => {
  vi.mocked(ladeFilme).mockResolvedValue(antwort(filme));
  const onAuswahl = zeige();

  fireEvent.click(await screen.findByRole('button', { name: 'Fr., 15.01., 20:15 Uhr' }));

  expect(onAuswahl).toHaveBeenCalledExactlyOnceWith({
    id: 'vorstellung-2',
    filmTitel: 'Der letzte Vorhang',
    beginn: '2027-01-15T19:15:00Z',
  });
});

test('zeigt während des Ladens einen Hinweis', () => {
  vi.mocked(ladeFilme).mockReturnValue(new Promise<never>(() => {}));
  zeige();

  expect(screen.getByRole('status')).toHaveTextContent('Das Programm wird geladen …');
});

test('bietet nach einem Ladefehler einen neuen Versuch an', async () => {
  vi.mocked(ladeFilme).mockRejectedValueOnce(new Error('Netzfehler')).mockResolvedValue(antwort(filme));
  zeige();

  expect(await screen.findByRole('alert')).toHaveTextContent('Das Programm konnte nicht geladen werden.');
  fireEvent.click(screen.getByRole('button', { name: 'Erneut versuchen' }));

  expect(await screen.findByRole('heading', { name: 'Der letzte Vorhang' })).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('sagt, wenn keine Vorstellungen geplant sind', async () => {
  vi.mocked(ladeFilme).mockResolvedValue(antwort([]));
  zeige();

  expect(await screen.findByText('Zurzeit sind keine Vorstellungen geplant.')).toBeInTheDocument();
});
