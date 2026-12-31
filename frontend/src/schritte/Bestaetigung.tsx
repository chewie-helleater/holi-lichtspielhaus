import type { Sitzplatz } from '../generated';
import { Buchungsuebersicht } from './Buchungsuebersicht';
import type { GewaehlteVorstellung } from './FilmAuswahl';

type Eigenschaften = {
  vorstellung: GewaehlteVorstellung;
  plaetze: Sitzplatz[];
  onNeueBuchung: () => void;
};

export function Bestaetigung({ vorstellung, plaetze, onNeueBuchung }: Eigenschaften) {
  return (
    <>
      <h2 tabIndex={-1}>Deine Buchung ist bestätigt</h2>
      <Buchungsuebersicht vorstellung={vorstellung} plaetze={plaetze} />
      <button type="button" onClick={onNeueBuchung}>
        Neue Buchung
      </button>
    </>
  );
}
