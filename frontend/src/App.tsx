import { useState } from 'react';
import { FilmAuswahl, type GewaehlteVorstellung } from './schritte/FilmAuswahl';
import { PlatzAuswahl } from './schritte/PlatzAuswahl';

export function App() {
  const [vorstellung, setVorstellung] = useState<GewaehlteVorstellung>();

  return (
    <main>
      <h1>Holi Lichtspielhaus</h1>
      {vorstellung ? (
        <PlatzAuswahl vorstellung={vorstellung} onZurueck={() => setVorstellung(undefined)} />
      ) : (
        <FilmAuswahl onAuswahl={setVorstellung} />
      )}
    </main>
  );
}
