import type { BuchungAnfrage } from '../generated';

export type Feld = Exclude<keyof BuchungAnfrage, 'newsletter'>;
export type Feldfehler = Partial<Record<Feld, string>>;

const EMAIL = /^[^\s@]+@[^\s@]+$/;
const TELEFONNUMMER = /^[+0-9 ()/-]{5,30}$/;

/** Liefert JJJJ-MM-TT wie ein Datumsfeld, dadurch lassen sich beide als Text vergleichen. */
const datumImKino = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Europe/Berlin' });

/** Liest die Eingaben. Eine leere Telefonnummer fehlt in der Anfrage. */
export function liesAnfrage(formular: HTMLFormElement): BuchungAnfrage {
  const daten = new FormData(formular);
  const text = (feld: Feld) => String(daten.get(feld)).trim();
  const telefonnummer = text('telefonnummer');
  return {
    name: text('name'),
    geburtsdatum: text('geburtsdatum'),
    email: text('email'),
    ...(telefonnummer && { telefonnummer }),
    agbAkzeptiert: daten.has('agbAkzeptiert'),
    datenschutzAkzeptiert: daten.has('datenschutzAkzeptiert'),
    newsletter: daten.has('newsletter'),
  };
}

/** Meldungen je Feld, in der Reihenfolge der Felder im Formular. Leer, wenn alles stimmt. */
export function pruefe(anfrage: BuchungAnfrage): Feldfehler {
  const fehler: Feldfehler = {};
  if (!anfrage.name) {
    fehler.name = 'Bitte gib deinen Namen ein.';
  }
  if (!anfrage.geburtsdatum) {
    fehler.geburtsdatum = 'Bitte gib dein Geburtsdatum ein.';
  } else if (anfrage.geburtsdatum >= datumImKino.format(new Date())) {
    fehler.geburtsdatum = 'Das Geburtsdatum muss in der Vergangenheit liegen.';
  }
  if (!EMAIL.test(anfrage.email)) {
    fehler.email = 'Bitte gib eine gültige E-Mail-Adresse ein.';
  }
  if (anfrage.telefonnummer && !TELEFONNUMMER.test(anfrage.telefonnummer)) {
    fehler.telefonnummer = 'Bitte gib eine gültige Telefonnummer ein oder lass das Feld leer.';
  }
  if (!anfrage.agbAkzeptiert) {
    fehler.agbAkzeptiert = 'Bitte akzeptiere die AGB.';
  }
  if (!anfrage.datenschutzAkzeptiert) {
    fehler.datenschutzAkzeptiert = 'Bitte akzeptiere die Datenschutzbestimmungen.';
  }
  return fehler;
}
