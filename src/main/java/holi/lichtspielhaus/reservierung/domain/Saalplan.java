package holi.lichtspielhaus.reservierung.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.jmolecules.ddd.types.ValueObject;

/** Alle Plätze des Saals mit ihrem Status für eine Vorstellung. */
public record Saalplan(List<Platzbelegung> belegungen) implements ValueObject {

    public Saalplan {
        belegungen = List.copyOf(belegungen);
    }

    /** Berechnet den Stand zum Zeitpunkt {@code jetzt}, nach Reihe und Platz sortiert. */
    public static Saalplan aus(List<Reservierung> reservierungen, Instant jetzt) {
        Map<Sitzplatz, PlatzStatus> vergeben = reservierungen.stream()
                .filter(reservierung -> reservierung.istGueltig(jetzt))
                .flatMap(reservierung -> reservierung.getPlaetze().stream())
                .collect(Collectors.toMap(Function.identity(), platz -> PlatzStatus.RESERVIERT));
        return new Saalplan(IntStream.rangeClosed(1, Sitzplatz.REIHEN).boxed()
                .flatMap(reihe -> IntStream.rangeClosed(1, Sitzplatz.PLAETZE_JE_REIHE)
                        .mapToObj(platz -> new Sitzplatz(reihe, platz)))
                .map(sitzplatz -> new Platzbelegung(
                        sitzplatz, vergeben.getOrDefault(sitzplatz, PlatzStatus.FREI)))
                .toList());
    }

    /** Bricht mit {@link PlatzBereitsVergeben} ab, wenn auch nur einer der Plätze nicht frei ist. */
    public void pruefeFrei(Set<Sitzplatz> plaetze) {
        boolean alleFrei = belegungen.stream()
                .filter(belegung -> plaetze.contains(belegung.sitzplatz()))
                .allMatch(belegung -> belegung.status() == PlatzStatus.FREI);
        if (!alleFrei) {
            throw new PlatzBereitsVergeben();
        }
    }
}
