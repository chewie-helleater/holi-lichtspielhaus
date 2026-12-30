const PRAEFIX = 'urn:holi:problem:';

/** Name eines fachlichen Fehlers der API, `undefined` bei allen anderen Fehlern. */
export function fehlertyp(fehler: unknown): string | undefined {
  const type = typeof fehler === 'object' && fehler !== null && 'type' in fehler ? fehler.type : undefined;
  return typeof type === 'string' && type.startsWith(PRAEFIX) ? type.slice(PRAEFIX.length) : undefined;
}
