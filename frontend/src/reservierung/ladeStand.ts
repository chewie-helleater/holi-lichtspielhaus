import { ladeReservierung, type Sitzplatz } from '../generated';
import type { GewaehlteVorstellung } from '../schritte/FilmAuswahl';
import { fehlertyp } from './fehlertyp';
import type { Zugriff } from './speicher';

/** `endzeitpunkt` ist ein Zeitpunkt der Browser-Uhr in Millisekunden. */
export type Stand =
  | { name: 'reserviert'; vorstellung: GewaehlteVorstellung; plaetze: Sitzplatz[]; endzeitpunkt: number }
  | { name: 'gebucht'; vorstellung: GewaehlteVorstellung; plaetze: Sitzplatz[] }
  | { name: 'abgelaufen' };

/** Fragt den Server nach dem Stand der Reservierung. Wirft, wenn er keine brauchbare Antwort gibt. */
export async function ladeStand({ reservierungId, token }: Zugriff): Promise<Stand> {
  // Vor dem Absenden, damit die Anzeige nie länger läuft als die Reservierung auf dem Server
  const abgesendet = Date.now();
  try {
    const { data } = await ladeReservierung({
      path: { reservierungId },
      headers: { 'Reservierung-Token': token },
      throwOnError: true,
    });
    const { vorstellung, plaetze, restSekunden } = data;
    return restSekunden === undefined
      ? { name: 'gebucht', vorstellung, plaetze }
      : { name: 'reserviert', vorstellung, plaetze, endzeitpunkt: abgesendet + restSekunden * 1000 };
  } catch (fehler) {
    // Eine abgelaufene Reservierung kann schon gelöscht sein, dann ist sie unbekannt
    if (['reservierung-abgelaufen', 'reservierung-nicht-gefunden'].includes(fehlertyp(fehler) ?? '')) {
      return { name: 'abgelaufen' };
    }
    throw fehler;
  }
}
