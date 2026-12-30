import { useState } from 'react';
import { FilmAuswahl, type GewaehlteVorstellung } from './schritte/FilmAuswahl';
import { formatiereSpielzeit } from './spielzeit';

export function App() {
  const [vorstellung, setVorstellung] = useState<GewaehlteVorstellung>();

  return (
    <main>
      <h1>Holi Lichtspielhaus</h1>
      {vorstellung ? (
        <>
          <h2>Sitzplatz wählen</h2>
          <p>
            {vorstellung.filmTitel}, {formatiereSpielzeit(vorstellung.beginn)}
          </p>
        </>
      ) : (
        <FilmAuswahl onAuswahl={setVorstellung} />
      )}
    </main>
  );
}
