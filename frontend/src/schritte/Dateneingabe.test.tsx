import { act, render, screen } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import { Dateneingabe } from './Dateneingabe';

const JETZT = new Date('2027-01-15T18:00:00Z').getTime();

afterEach(() => {
  vi.useRealTimers();
});

test('zeigt Vorstellung, Plätze und Restzeit und meldet den Ablauf', () => {
  vi.useFakeTimers({ now: JETZT });
  const onAbgelaufen = vi.fn();
  render(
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
    />,
  );

  expect(screen.getByRole('heading', { name: 'Deine Daten' })).toBeInTheDocument();
  expect(screen.getByText('Kaffee auf dem Mond, Fr., 15.01., 20:15 Uhr')).toBeInTheDocument();
  expect(screen.getByText('Reihe 3, Platz 7; Reihe 3, Platz 8')).toBeInTheDocument();
  expect(screen.getByRole('timer')).toHaveTextContent('Noch 4:59 Minuten reserviert');

  act(() => vi.advanceTimersByTime(294_000));
  expect(screen.getByRole('timer')).toHaveTextContent('Noch 0:05 Minuten reserviert');

  act(() => vi.advanceTimersByTime(5000));
  expect(onAbgelaufen).toHaveBeenCalledOnce();
});
