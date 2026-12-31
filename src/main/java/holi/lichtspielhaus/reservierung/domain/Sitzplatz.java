package holi.lichtspielhaus.reservierung.domain;

import java.util.Comparator;
import org.jmolecules.ddd.types.ValueObject;

public record Sitzplatz(int reihe, int platz) implements ValueObject, Comparable<Sitzplatz> {

    static final int REIHEN = 10;
    static final int PLAETZE_JE_REIHE = 20;

    private static final Comparator<Sitzplatz> REIHENFOLGE =
            Comparator.comparingInt(Sitzplatz::reihe).thenComparingInt(Sitzplatz::platz);

    public Sitzplatz {
        if (reihe < 1 || reihe > REIHEN || platz < 1 || platz > PLAETZE_JE_REIHE) {
            throw new IllegalArgumentException("Reihe %d, Platz %d gibt es nicht".formatted(reihe, platz));
        }
    }

    @Override
    public int compareTo(Sitzplatz anderer) {
        return REIHENFOLGE.compare(this, anderer);
    }
}
