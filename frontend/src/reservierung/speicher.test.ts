import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { gemerkterZugriff, merkeZugriff, vergissZugriff } from './speicher';

beforeEach(() => sessionStorage.clear());
afterEach(() => vi.unstubAllGlobals());

test('merkt sich nur ID und Token und vergisst sie wieder', () => {
  const reservierung = { reservierungId: 'reservierung-1', token: 'geheim', endzeitpunkt: 1 };
  expect(gemerkterZugriff()).toBeUndefined();

  merkeZugriff(reservierung);
  expect(gemerkterZugriff()).toEqual({ reservierungId: 'reservierung-1', token: 'geheim' });

  vergissZugriff();
  expect(gemerkterZugriff()).toBeUndefined();
  expect(sessionStorage).toHaveLength(0);
});

test.each(['{kaputt', 'null', '{}', '{"reservierungId":"reservierung-1"}', '{"reservierungId":1,"token":"geheim"}'])(
  'behandelt unlesbaren Inhalt %s als leer',
  (inhalt) => {
    sessionStorage.setItem('reservierung', inhalt);
    expect(gemerkterZugriff()).toBeUndefined();
  },
);

test('funktioniert ohne Fortsetzen weiter, wenn der Browser den Speicher sperrt', () => {
  const gesperrt = () => {
    throw new DOMException('gesperrt', 'SecurityError');
  };
  vi.stubGlobal('sessionStorage', { getItem: gesperrt, setItem: gesperrt, removeItem: gesperrt });

  merkeZugriff({ reservierungId: 'reservierung-1', token: 'geheim' });
  vergissZugriff();
  expect(gemerkterZugriff()).toBeUndefined();
});
