package holi.lichtspielhaus.reservierung.domain;

import java.util.List;
import java.util.stream.IntStream;
import org.jmolecules.ddd.types.ValueObject;

/** Alle Plätze des Saals mit ihrem Status für eine Vorstellung. */
public record Saalplan(List<Platzbelegung> belegungen) implements ValueObject {

    public Saalplan {
        belegungen = List.copyOf(belegungen);
    }

    /** Saal, in dem alle Plätze frei sind, nach Reihe und Platz sortiert. */
    public static Saalplan leer() {
        return new Saalplan(IntStream.rangeClosed(1, Sitzplatz.REIHEN).boxed()
                .flatMap(reihe -> IntStream.rangeClosed(1, Sitzplatz.PLAETZE_JE_REIHE)
                        .mapToObj(platz -> new Platzbelegung(new Sitzplatz(reihe, platz), PlatzStatus.FREI)))
                .toList());
    }
}
