/** Zugang zur eigenen Reservierung. Wer beides kennt, kann sie buchen. */
export type Zugriff = { reservierungId: string; token: string };

const SCHLUESSEL = 'reservierung';

/** Überdauert ein Neuladen, aber nicht das Schließen des Tabs. */
export function merkeZugriff({ reservierungId, token }: Zugriff): void {
  versuche(() => sessionStorage.setItem(SCHLUESSEL, JSON.stringify({ reservierungId, token })));
}

export function gemerkterZugriff(): Zugriff | undefined {
  const inhalt: unknown = versuche(() => JSON.parse(sessionStorage.getItem(SCHLUESSEL) ?? 'null'));
  return istZugriff(inhalt) ? inhalt : undefined;
}

export function vergissZugriff(): void {
  versuche(() => sessionStorage.removeItem(SCHLUESSEL));
}

function istZugriff(inhalt: unknown): inhalt is Zugriff {
  const { reservierungId, token } = (inhalt ?? {}) as Partial<Zugriff>;
  return typeof reservierungId === 'string' && typeof token === 'string';
}

/** Sperrt der Browser den Speicher, geht nur das Fortsetzen nach dem Neuladen verloren. */
function versuche<T>(zugriff: () => T): T | undefined {
  try {
    return zugriff();
  } catch {
    return undefined;
  }
}
