import { useRestzeit } from '../reservierung/useRestzeit';
import { formatiereSpielzeit } from '../spielzeit';
import type { GewaehlteVorstellung } from './FilmAuswahl';
import type { AktiveReservierung } from './PlatzAuswahl';

type Eigenschaften = {
  vorstellung: GewaehlteVorstellung;
  reservierung: AktiveReservierung;
  onAbgelaufen: () => void;
};

export function Dateneingabe({ vorstellung, reservierung, onAbgelaufen }: Eigenschaften) {
  const restzeit = useRestzeit(reservierung.endzeitpunkt, onAbgelaufen);
  const minuten = Math.floor(restzeit / 60);
  const sekunden = String(restzeit % 60).padStart(2, '0');

  return (
    <>
      <h2>Deine Daten</h2>
      <p>
        {vorstellung.filmTitel}, {formatiereSpielzeit(vorstellung.beginn)}
      </p>
      <p>{reservierung.plaetze.map(({ reihe, platz }) => `Reihe ${reihe}, Platz ${platz}`).join('; ')}</p>
      <p role="timer" className="restzeit">
        Noch {minuten}:{sekunden} Minuten reserviert
      </p>
    </>
  );
}
