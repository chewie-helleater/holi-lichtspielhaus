package holi.lichtspielhaus.programm.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jmolecules.ddd.annotation.Service;

/** Plant täglich dieselben Uhrzeiten und lässt die Filme dabei wechseln. */
@Service
public class Spielplan {

    /** Ortszeit des Kinos. */
    public static final ZoneId ORTSZEIT = ZoneId.of("Europe/Berlin");

    private static final int TAGE = 14;
    private static final List<LocalTime> UHRZEITEN =
            List.of(LocalTime.of(15, 0), LocalTime.of(17, 30), LocalTime.of(20, 15));

    /** Liefert nur die Vorstellungen, die noch fehlen. */
    public List<Vorstellung> ergaenze(List<Film> filme, List<Vorstellung> vorhandene, LocalDate ab) {
        if (filme.isEmpty()) {
            return List.of();
        }
        Set<Instant> belegteTermine = vorhandene.stream().map(Vorstellung::getBeginn).collect(Collectors.toSet());
        return ab.datesUntil(ab.plusDays(TAGE))
                .flatMap(tag -> planeTag(filme, tag))
                .filter(vorstellung -> !belegteTermine.contains(vorstellung.getBeginn()))
                .toList();
    }

    private Stream<Vorstellung> planeTag(List<Film> filme, LocalDate tag) {
        return IntStream.range(0, UHRZEITEN.size())
                .mapToObj(nummer -> Vorstellung.planen(
                        waehleFilm(filme, tag, nummer).getId(),
                        tag.atTime(UHRZEITEN.get(nummer)).atZone(ORTSZEIT).toInstant()));
    }

    private Film waehleFilm(List<Film> filme, LocalDate tag, int nummerDerUhrzeit) {
        return filme.get(Math.floorMod(tag.toEpochDay() + nummerDerUhrzeit, filme.size()));
    }
}
