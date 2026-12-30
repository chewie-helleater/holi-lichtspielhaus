import { type Dispatch, type SetStateAction, useEffect, useRef, useState } from 'react';
import type { Sitzplatz } from './generated';
import { Meldung } from './Meldung';
import type { Stand } from './reservierung/ladeStand';
import { gemerkterZugriff, merkeZugriff, vergissZugriff, type Zugriff } from './reservierung/speicher';
import { Bestaetigung } from './schritte/Bestaetigung';
import { Dateneingabe } from './schritte/Dateneingabe';
import { FilmAuswahl, type GewaehlteVorstellung } from './schritte/FilmAuswahl';
import { Fortsetzen } from './schritte/Fortsetzen';
import { type AktiveReservierung, PlatzAuswahl } from './schritte/PlatzAuswahl';

const ABGELAUFEN = 'Deine Reservierung ist abgelaufen. Bitte wähle erneut einen Platz.';

type Schritt =
  | { name: 'fortsetzen'; zugriff: Zugriff }
  | { name: 'film'; meldung?: string }
  | { name: 'platz'; vorstellung: GewaehlteVorstellung; meldung?: string }
  | { name: 'daten'; vorstellung: GewaehlteVorstellung; reservierung: AktiveReservierung }
  | { name: 'bestaetigung'; vorstellung: GewaehlteVorstellung; plaetze: Sitzplatz[] };

export function App() {
  const [schritt, setSchritt] = useState<Schritt>(ersterSchritt);

  // Bestätigung und Fortsetzen behalten den Zugriff, damit auch sie ein Neuladen überstehen
  useEffect(() => {
    if (schritt.name === 'daten') {
      merkeZugriff(schritt.reservierung);
    } else if (schritt.name === 'film' || schritt.name === 'platz') {
      vergissZugriff();
    }
  }, [schritt]);

  // Der angeklickte Knopf verschwindet beim Schrittwechsel; so bleiben Tastatur und Screenreader im Ablauf
  const inhalt = useRef<HTMLElement>(null);
  const letzterSchritt = useRef(schritt.name);
  useEffect(() => {
    if (letzterSchritt.current !== schritt.name) {
      letzterSchritt.current = schritt.name;
      // Ohne Scrollen, damit eine Meldung im Blick bleibt
      inhalt.current?.querySelector('h2')?.focus({ preventScroll: true });
    }
  }, [schritt.name]);

  return (
    <main ref={inhalt}>
      <h1>Holi Lichtspielhaus</h1>
      <AktuellerSchritt schritt={schritt} onWechsel={setSchritt} />
    </main>
  );
}

function ersterSchritt(): Schritt {
  const zugriff = gemerkterZugriff();
  return zugriff ? { name: 'fortsetzen', zugriff } : { name: 'film' };
}

function nachDemFortsetzen(zugriff: Zugriff, stand: Stand): Schritt {
  switch (stand.name) {
    case 'reserviert': {
      const { vorstellung, plaetze, endzeitpunkt } = stand;
      return { name: 'daten', vorstellung, reservierung: { ...zugriff, plaetze, endzeitpunkt } };
    }
    case 'gebucht':
      return { name: 'bestaetigung', vorstellung: stand.vorstellung, plaetze: stand.plaetze };
    case 'abgelaufen':
      return { name: 'film', meldung: ABGELAUFEN };
  }
}

type SchrittEigenschaften = { schritt: Schritt; onWechsel: Dispatch<SetStateAction<Schritt>> };

function AktuellerSchritt({ schritt, onWechsel }: SchrittEigenschaften) {
  /** Verwirft verspätete Antworten: Der Gast kann inzwischen bei einem anderen Schritt sein. */
  function wechsleVonDaten(reservierungId: string, neu: Schritt) {
    onWechsel((aktuell) =>
      aktuell.name === 'daten' && aktuell.reservierung.reservierungId === reservierungId ? neu : aktuell,
    );
  }

  switch (schritt.name) {
    case 'fortsetzen':
      return (
        <Fortsetzen
          zugriff={schritt.zugriff}
          onStand={(stand) => onWechsel(nachDemFortsetzen(schritt.zugriff, stand))}
          onNeueBuchung={() => onWechsel({ name: 'film' })}
        />
      );
    case 'film':
      return (
        <>
          {schritt.meldung && <Meldung text={schritt.meldung} />}
          <FilmAuswahl onAuswahl={(vorstellung) => onWechsel({ name: 'platz', vorstellung })} />
        </>
      );
    case 'platz':
      return (
        <PlatzAuswahl
          vorstellung={schritt.vorstellung}
          meldung={schritt.meldung}
          onZurueck={() => onWechsel({ name: 'film' })}
          onReserviert={(reservierung) =>
            onWechsel({ name: 'daten', vorstellung: schritt.vorstellung, reservierung })
          }
          onBegonnen={() => onWechsel({ name: 'film', meldung: 'Diese Vorstellung hat schon begonnen.' })}
        />
      );
    case 'daten': {
      const { vorstellung, reservierung } = schritt;
      const { reservierungId, plaetze } = reservierung;
      return (
        <Dateneingabe
          vorstellung={vorstellung}
          reservierung={reservierung}
          onAbgelaufen={() =>
            wechsleVonDaten(reservierungId, { name: 'platz', vorstellung, meldung: ABGELAUFEN })
          }
          onGebucht={() => wechsleVonDaten(reservierungId, { name: 'bestaetigung', vorstellung, plaetze })}
          onFreigegeben={() => wechsleVonDaten(reservierungId, { name: 'platz', vorstellung })}
          onRestzeit={(endzeitpunkt) =>
            wechsleVonDaten(reservierungId, {
              name: 'daten',
              vorstellung,
              reservierung: { ...reservierung, endzeitpunkt },
            })
          }
        />
      );
    }
    case 'bestaetigung':
      return (
        <Bestaetigung
          vorstellung={schritt.vorstellung}
          plaetze={schritt.plaetze}
          onNeueBuchung={() => onWechsel({ name: 'film' })}
        />
      );
  }
}
