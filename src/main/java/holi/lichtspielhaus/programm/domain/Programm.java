package holi.lichtspielhaus.programm.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Filme mit ihren Vorstellungen. Kein {@code ValueObject}, weil es Aggregates enthält; das verbietet jMolecules dort.
 */
public record Programm(List<Eintrag> eintraege) {

    public Programm {
        eintraege = List.copyOf(eintraege);
    }

    /** Behält die Reihenfolge der Filme und lässt Filme ohne Vorstellung weg. */
    public static Programm aus(List<Film> filme, List<Vorstellung> vorstellungen) {
        Map<FilmId, List<Vorstellung>> jeFilm = vorstellungen.stream()
                .sorted(Comparator.comparing(Vorstellung::getBeginn))
                .collect(Collectors.groupingBy(Vorstellung::getFilmId));
        return new Programm(filme.stream()
                .filter(film -> jeFilm.containsKey(film.getId()))
                .map(film -> new Eintrag(film, jeFilm.get(film.getId())))
                .toList());
    }

    /** Ein Film mit seinen Vorstellungen, nach Beginn sortiert. */
    public record Eintrag(Film film, List<Vorstellung> vorstellungen) {

        public Eintrag {
            vorstellungen = List.copyOf(vorstellungen);
        }
    }
}
