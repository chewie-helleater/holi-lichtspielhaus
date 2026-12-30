import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { App } from './App';
import { ladeFilme, ladeSaalplan } from './generated';

vi.mock('./generated');

beforeEach(() => {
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
  render(
    <QueryClientProvider client={new QueryClient()}>
      <App />
    </QueryClientProvider>,
  );
});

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
