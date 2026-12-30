import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { App } from './App';
import { ladeFilme, ladeSaalplan, reserviere } from './generated';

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
  vi.mocked(reserviere).mockResolvedValue({
    data: {
      reservierungId: 'reservierung-1',
      token: 'geheim',
      gueltigBis: '2027-01-15T18:05:00Z',
      restSekunden: 300,
      plaetze: [{ reihe: 1, platz: 1 }],
    },
  } as Awaited<ReturnType<typeof reserviere>>);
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
