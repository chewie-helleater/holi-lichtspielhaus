import { useQuery } from '@tanstack/react-query';
import { ladeFilme } from '../generated';
import { formatiereSpielzeit } from '../spielzeit';

export type GewaehlteVorstellung = { id: string; filmTitel: string; beginn: string };

export function FilmAuswahl({ onAuswahl }: { onAuswahl: (vorstellung: GewaehlteVorstellung) => void }) {
  return (
    <>
      <h2>Film und Spielzeit wählen</h2>
      <Filmliste onAuswahl={onAuswahl} />
    </>
  );
}

function Filmliste({ onAuswahl }: { onAuswahl: (vorstellung: GewaehlteVorstellung) => void }) {
  const { data: filme, isError, refetch } = useQuery({
    queryKey: ['filme'],
    queryFn: async () => (await ladeFilme({ throwOnError: true })).data,
  });

  // Zuerst prüfen: Schlägt nur das Nachladen im Hintergrund fehl, bleibt das Programm sichtbar
  if (filme) {
    if (filme.length === 0) {
      return <p>Zurzeit sind keine Vorstellungen geplant.</p>;
    }
    return filme.map((film) => (
      <section key={film.id} className="film" aria-labelledby={`film-${film.id}`}>
        <h3 id={`film-${film.id}`}>{film.titel}</h3>
        <ul className="spielzeiten">
          {film.vorstellungen.map(({ id, beginn }) => (
            <li key={id}>
              <button type="button" onClick={() => onAuswahl({ id, filmTitel: film.titel, beginn })}>
                {formatiereSpielzeit(beginn)}
              </button>
            </li>
          ))}
        </ul>
      </section>
    ));
  }
  if (isError) {
    return (
      <div role="alert">
        <p>Das Programm konnte nicht geladen werden.</p>
        <button type="button" onClick={() => refetch()}>
          Erneut versuchen
        </button>
      </div>
    );
  }
  return <p role="status">Das Programm wird geladen …</p>;
}
