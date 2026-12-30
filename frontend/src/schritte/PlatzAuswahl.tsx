import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ladeSaalplan, type Platzbelegung, type PlatzStatus } from '../generated';
import { Ladefehler } from '../Ladefehler';
import { formatiereSpielzeit } from '../spielzeit';
import type { GewaehlteVorstellung } from './FilmAuswahl';

const NACHLADEN_MS = 5000;

const bezeichnungen: Record<PlatzStatus, string> = {
  FREI: 'frei',
  RESERVIERT: 'reserviert',
  GEBUCHT: 'gebucht',
};

type Eigenschaften = { vorstellung: GewaehlteVorstellung; onZurueck: () => void };

export function PlatzAuswahl({ vorstellung, onZurueck }: Eigenschaften) {
  return (
    <>
      <h2>Sitzplatz wählen</h2>
      <p>
        {vorstellung.filmTitel}, {formatiereSpielzeit(vorstellung.beginn)}
      </p>
      <button type="button" onClick={onZurueck}>
        Andere Spielzeit
      </button>
      <Saalplan vorstellungId={vorstellung.id} />
    </>
  );
}

function Saalplan({ vorstellungId }: { vorstellungId: string }) {
  const [auswahl, setAuswahl] = useState<string>();
  const { data: saalplan, isError, refetch } = useQuery({
    queryKey: ['saalplan', vorstellungId],
    queryFn: async () => (await ladeSaalplan({ path: { vorstellungId }, throwOnError: true })).data,
    refetchInterval: NACHLADEN_MS,
  });

  // Zuerst prüfen: Schlägt nur das Nachladen fehl, bleibt der Saalplan sichtbar
  if (saalplan) {
    const reihen = [...new Set(saalplan.plaetze.map(({ reihe }) => reihe))];
    return (
      <>
        <Legende />
        <div className="saalplan">
          <div className="saal">
            <p className="leinwand">Leinwand</p>
            {reihen.map((reihe) => (
              <div key={reihe} className="reihe" role="group" aria-label={`Reihe ${reihe}`}>
                <span className="reihennummer" aria-hidden="true">
                  {reihe}
                </span>
                {saalplan.plaetze
                  .filter((belegung) => belegung.reihe === reihe)
                  .map((belegung) => {
                    const schluessel = `${belegung.reihe}-${belegung.platz}`;
                    const ausgewaehlt = schluessel === auswahl;
                    return (
                      <Platz
                        key={schluessel}
                        belegung={belegung}
                        ausgewaehlt={ausgewaehlt}
                        onKlick={() => setAuswahl(ausgewaehlt ? undefined : schluessel)}
                      />
                    );
                  })}
              </div>
            ))}
          </div>
        </div>
      </>
    );
  }
  if (isError) {
    return <Ladefehler text="Der Saalplan konnte nicht geladen werden." onErneut={() => refetch()} />;
  }
  return <p role="status">Der Saalplan wird geladen …</p>;
}

type PlatzEigenschaften = { belegung: Platzbelegung; ausgewaehlt: boolean; onKlick: () => void };

function Platz({ belegung: { reihe, platz, status }, ausgewaehlt, onKlick }: PlatzEigenschaften) {
  const symbole: Record<PlatzStatus, string> = {
    FREI: ausgewaehlt ? '✓' : String(platz),
    RESERVIERT: '◐',
    GEBUCHT: '✕',
  };
  return (
    <button
      type="button"
      className={`platz ${bezeichnungen[status]}`}
      aria-label={`Reihe ${reihe}, Platz ${platz}, ${bezeichnungen[status]}`}
      aria-pressed={ausgewaehlt}
      disabled={status !== 'FREI'}
      onClick={onKlick}
    >
      {symbole[status]}
    </button>
  );
}

function Legende() {
  return (
    <ul className="legende" aria-label="Legende">
      <li>
        <span className="platz frei">1</span> frei
      </li>
      <li>
        <span className="platz ausgewaehlt">✓</span> ausgewählt
      </li>
      <li>
        <span className="platz reserviert">◐</span> reserviert
      </li>
      <li>
        <span className="platz gebucht">✕</span> gebucht
      </li>
    </ul>
  );
}
