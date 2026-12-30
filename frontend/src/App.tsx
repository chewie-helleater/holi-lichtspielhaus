import { useState } from 'react';
import type { Sitzplatz } from './generated';
import { Meldung } from './Meldung';
import { Bestaetigung } from './schritte/Bestaetigung';
import { Dateneingabe } from './schritte/Dateneingabe';
import { FilmAuswahl, type GewaehlteVorstellung } from './schritte/FilmAuswahl';
import { type AktiveReservierung, PlatzAuswahl } from './schritte/PlatzAuswahl';

type Schritt =
  | { name: 'film'; meldung?: string }
  | { name: 'platz'; vorstellung: GewaehlteVorstellung; meldung?: string }
  | { name: 'daten'; vorstellung: GewaehlteVorstellung; reservierung: AktiveReservierung }
  | { name: 'bestaetigung'; vorstellung: GewaehlteVorstellung; plaetze: Sitzplatz[] };

export function App() {
  const [schritt, setSchritt] = useState<Schritt>({ name: 'film' });

  return (
    <main>
      <h1>Holi Lichtspielhaus</h1>
      <AktuellerSchritt schritt={schritt} onWechsel={setSchritt} />
    </main>
  );
}

function AktuellerSchritt({ schritt, onWechsel }: { schritt: Schritt; onWechsel: (schritt: Schritt) => void }) {
  switch (schritt.name) {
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
    case 'daten':
      return (
        <Dateneingabe
          vorstellung={schritt.vorstellung}
          reservierung={schritt.reservierung}
          onAbgelaufen={() =>
            onWechsel({
              name: 'platz',
              vorstellung: schritt.vorstellung,
              meldung: 'Deine Reservierung ist abgelaufen. Bitte wähle erneut einen Platz.',
            })
          }
          onGebucht={() =>
            onWechsel({
              name: 'bestaetigung',
              vorstellung: schritt.vorstellung,
              plaetze: schritt.reservierung.plaetze,
            })
          }
        />
      );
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
