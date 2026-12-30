import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { useRestzeit } from './useRestzeit';

const JETZT = new Date('2027-01-15T18:00:00Z').getTime();

beforeEach(() => {
  vi.useFakeTimers({ now: JETZT });
});

afterEach(() => {
  vi.useRealTimers();
});

function starte(sekunden: number) {
  const onAbgelaufen = vi.fn();
  const { result, unmount } = renderHook(() => useRestzeit(JETZT + sekunden * 1000, onAbgelaufen));
  return { result, unmount, onAbgelaufen };
}

test('zählt die Sekunden bis zum Ende', () => {
  const { result, onAbgelaufen } = starte(300);
  expect(result.current).toBe(300);

  act(() => vi.advanceTimersByTime(1000));

  expect(result.current).toBe(299);
  expect(onAbgelaufen).not.toHaveBeenCalled();
});

test('springt bei der Rückkehr in den Vordergrund auf die echte Restzeit', () => {
  const { result } = starte(300);

  // Die Uhr läuft weiter, der Takt nicht: so verhält sich ein Browser im Hintergrund
  vi.setSystemTime(JETZT + 120_000);
  expect(result.current).toBe(300);
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });

  expect(result.current).toBe(180);
});

test('meldet den Ablauf genau einmal und wird nie negativ', () => {
  const { result, onAbgelaufen } = starte(2);

  act(() => vi.advanceTimersByTime(1999));
  expect(onAbgelaufen).not.toHaveBeenCalled();

  vi.setSystemTime(JETZT + 10_000);
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
    document.dispatchEvent(new Event('visibilitychange'));
    vi.advanceTimersByTime(5000);
  });

  expect(result.current).toBe(0);
  expect(onAbgelaufen).toHaveBeenCalledOnce();
});

test('meldet nach dem Verlassen der Seite nichts mehr', () => {
  const { unmount, onAbgelaufen } = starte(2);

  unmount();
  vi.advanceTimersByTime(5000);
  document.dispatchEvent(new Event('visibilitychange'));

  expect(onAbgelaufen).not.toHaveBeenCalled();
});
