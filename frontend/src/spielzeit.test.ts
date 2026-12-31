import { afterEach, expect, test, vi } from 'vitest';
import { formatiereSpielzeit } from './spielzeit';

afterEach(() => {
  vi.unstubAllEnvs();
});

test('zeigt die Ortszeit des Kinos, auch wenn der Browser in einer anderen Zeitzone läuft', () => {
  vi.stubEnv('TZ', 'America/New_York');
  expect(new Date('2027-01-15T19:15:00Z').getHours()).toBe(14);

  expect(formatiereSpielzeit('2027-01-15T19:15:00Z')).toBe('Fr., 15.01., 20:15 Uhr');
});

test('berücksichtigt die Sommerzeit', () => {
  expect(formatiereSpielzeit('2027-03-28T18:15:00Z')).toBe('So., 28.03., 20:15 Uhr');
});
