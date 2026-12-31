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
  return renderHook(() => useRestzeit(JETZT + sekunden * 1000));
}

test('zählt die Sekunden bis zum Ende', () => {
  const { result } = starte(300);
  expect(result.current).toBe(300);

  act(() => vi.advanceTimersByTime(1000));

  expect(result.current).toBe(299);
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

test('wird nie negativ und beendet den Takt', () => {
  const { result } = starte(2);

  act(() => vi.advanceTimersByTime(1000));
  expect(result.current).toBe(1);

  vi.setSystemTime(JETZT + 10_000);
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });

  expect(result.current).toBe(0);
  expect(vi.getTimerCount()).toBe(0);
});

test('beendet den Takt beim Verlassen der Seite', () => {
  const { unmount } = starte(2);

  unmount();

  expect(vi.getTimerCount()).toBe(0);
});
