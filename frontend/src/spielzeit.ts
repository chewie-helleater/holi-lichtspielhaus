const spielzeitFormat = new Intl.DateTimeFormat('de-DE', {
  weekday: 'short',
  day: '2-digit',
  month: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Berlin',
});

/** Spielzeit in der Ortszeit des Kinos, unabhängig von der Zeitzone des Browsers. */
export function formatiereSpielzeit(beginn: string): string {
  return `${spielzeitFormat.format(new Date(beginn))} Uhr`;
}
