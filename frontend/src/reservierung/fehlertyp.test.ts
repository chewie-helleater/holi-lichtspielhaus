import { expect, test } from 'vitest';
import { fehlertyp, istEingabefehler } from './fehlertyp';

test('liefert den Namen eines fachlichen Fehlers', () => {
  expect(fehlertyp({ type: 'urn:holi:problem:platz-vergeben', status: 409 })).toBe('platz-vergeben');
});

test.each([
  ['Netzfehler', new TypeError('Failed to fetch')],
  ['Fehler ohne type', { title: 'Bad Request', status: 400 }],
  ['fremder type', { type: 'about:blank' }],
  ['type ist kein Text', { type: 42 }],
  ['Text', 'Bad Gateway'],
  ['null', null],
])('kennt keinen Namen: %s', (_, fehler) => {
  expect(fehlertyp(fehler)).toBeUndefined();
});

test.each([
  [{ title: 'Bad Request', status: 400 }, true],
  [{ type: 'urn:holi:problem:angaben-ungueltig', status: 400 }, true],
  [{ title: 'Internal Server Error', status: 500 }, false],
  [new TypeError('Failed to fetch'), false],
  ['Bad Gateway', false],
  [null, false],
])('erkennt abgelehnte Eingaben: %j → %s', (fehler, erwartet) => {
  expect(istEingabefehler(fehler)).toBe(erwartet);
});
