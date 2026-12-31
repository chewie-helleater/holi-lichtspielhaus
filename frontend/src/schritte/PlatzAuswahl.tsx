import { useMutation, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { ladeSaalplan, type Platzbelegung, type PlatzStatus, reserviere, type Sitzplatz } from '../generated';
import { Ladefehler } from '../Ladefehler';
import { Meldung } from '../Meldung';
import { fehlertyp } from '../reservierung/fehlertyp';
import { formatiereSpielzeit } from '../spielzeit';
import type { GewaehlteVorstellung } from './FilmAuswahl';

const NACHLADEN_MS = 5000;
const PLATZ_VERGEBEN = 'Dieser Platz ist leider schon vergeben.';

const bezeichnungen: Record<PlatzStatus, string> = {
  FREI: 'frei',
  RESERVIERT: 'reserviert',
  GEBUCHT: 'gebucht',
};

/** `endzeitpunkt` ist ein Zeitpunkt der Browser-Uhr in Millisekunden, siehe `reservierePlatz`. */
export type AktiveReservierung = {
  reservierungId: string;
  token: string;
  plaetze: Sitzplatz[];
  endzeitpunkt: number;
};

type Eigenschaften = {
  vorstellung: GewaehlteVorstellung;
  meldung?: string;
  onZurueck: () => void;
  onReserviert: (reservierung: AktiveReservierung) => void;
  onBegonnen: () => void;
};

export function PlatzAuswahl({ vorstellung, meldung, onZurueck, onReserviert, onBegonnen }: Eigenschaften) {
  const [auswahl, setAuswahl] = useState<Sitzplatz>();
  const [hinweis, setHinweis] = useState(meldung);
  const saalplan = useQuery({
    queryKey: ['saalplan', vorstellung.id],
    queryFn: async () =>
      (await ladeSaalplan({ path: { vorstellungId: vorstellung.id }, throwOnError: true })).data,
    refetchInterval: NACHLADEN_MS,
  });
  const reservierung = useMutation({
    // Ohne Netz sofort scheitern, statt die Reservierung später unbemerkt nachzuholen
    networkMode: 'always',
    mutationFn: (platz: Sitzplatz) => reservierePlatz(vorstellung.id, platz),
    onSuccess: (ergebnis) => onReserviert(ergebnis),
    onError: (fehler) => {
      switch (fehlertyp(fehler)) {
        case 'platz-vergeben':
          hebeAuswahlAuf();
          return saalplan.refetch();
        case 'vorstellung-begonnen':
          return onBegonnen();
        default:
          setHinweis('Das hat nicht geklappt. Bitte versuche es erneut.');
      }
    },
  });

  function hebeAuswahlAuf() {
    setAuswahl(undefined);
    setHinweis(PLATZ_VERGEBEN);
  }

  function waehle(platz: Sitzplatz | undefined) {
    setAuswahl(platz);
    setHinweis(undefined);
  }

  // Beim Senden nicht prüfen: Der Saalplan kann dann schon die eigene Reservierung zeigen
  if (auswahl && !reservierung.isPending && istVergeben(auswahl, saalplan.data?.plaetze)) {
    hebeAuswahlAuf();
  }

  return (
    <>
      <h2 tabIndex={-1}>Sitzplatz wählen</h2>
      <p>
        {vorstellung.filmTitel}, {formatiereSpielzeit(vorstellung.beginn)}
      </p>
      <button type="button" onClick={onZurueck} disabled={reservierung.isPending}>
        Andere Spielzeit
      </button>
      {saalplan.data ? (
        <>
          <Legende />
          <Saalplan plaetze={saalplan.data.plaetze} auswahl={auswahl} onAuswahl={waehle} />
        </>
      ) : saalplan.isError ? (
        <Ladefehler text="Der Saalplan konnte nicht geladen werden." onErneut={() => saalplan.refetch()} />
      ) : (
        <p role="status">Der Saalplan wird geladen …</p>
      )}
      {hinweis && <Meldung text={hinweis} />}
      <button
        type="button"
        className="hauptaktion"
        disabled={!auswahl || reservierung.isPending}
        onClick={() => auswahl && reservierung.mutate(auswahl)}
      >
        Platz reservieren
      </button>
    </>
  );
}

/** Misst ab dem Absenden, damit die Anzeige nie länger läuft als die Reservierung auf dem Server. */
async function reservierePlatz(vorstellungId: string, platz: Sitzplatz): Promise<AktiveReservierung> {
  const abgesendet = Date.now();
  const { data } = await reserviere({
    path: { vorstellungId },
    body: { plaetze: [platz] },
    throwOnError: true,
  });
  const { reservierungId, token, plaetze, restSekunden } = data;
  return { reservierungId, token, plaetze, endzeitpunkt: abgesendet + restSekunden * 1000 };
}

function istGleich(einer: Sitzplatz, anderer: Sitzplatz | undefined): boolean {
  return einer.reihe === anderer?.reihe && einer.platz === anderer.platz;
}

function istVergeben(platz: Sitzplatz, plaetze: Platzbelegung[] = []): boolean {
  return plaetze.some((belegung) => istGleich(belegung, platz) && belegung.status !== 'FREI');
}

type SaalplanEigenschaften = {
  plaetze: Platzbelegung[];
  auswahl: Sitzplatz | undefined;
  onAuswahl: (platz: Sitzplatz | undefined) => void;
};

function Saalplan({ plaetze, auswahl, onAuswahl }: SaalplanEigenschaften) {
  const reihen = [...new Set(plaetze.map(({ reihe }) => reihe))];
  return (
    <div className="saalplan">
      <div className="saal">
        <p className="leinwand">Leinwand</p>
        {reihen.map((reihe) => (
          <div key={reihe} className="reihe" role="group" aria-label={`Reihe ${reihe}`}>
            <span className="reihennummer" aria-hidden="true">
              {reihe}
            </span>
            {plaetze
              .filter((belegung) => belegung.reihe === reihe)
              .map((belegung) => {
                const ausgewaehlt = istGleich(belegung, auswahl);
                return (
                  <Platz
                    key={belegung.platz}
                    belegung={belegung}
                    ausgewaehlt={ausgewaehlt}
                    onKlick={() => onAuswahl(ausgewaehlt ? undefined : { reihe, platz: belegung.platz })}
                  />
                );
              })}
          </div>
        ))}
      </div>
    </div>
  );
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
