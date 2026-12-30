import type { Sitzplatz } from '../generated';
import { formatiereSpielzeit } from '../spielzeit';
import type { GewaehlteVorstellung } from './FilmAuswahl';

/** Film, Spielzeit und Plätze. */
export function Buchungsuebersicht({ vorstellung, plaetze }: { vorstellung: GewaehlteVorstellung; plaetze: Sitzplatz[] }) {
  return (
    <>
      <p>
        {vorstellung.filmTitel}, {formatiereSpielzeit(vorstellung.beginn)}
      </p>
      <p>{plaetze.map(({ reihe, platz }) => `Reihe ${reihe}, Platz ${platz}`).join('; ')}</p>
    </>
  );
}
