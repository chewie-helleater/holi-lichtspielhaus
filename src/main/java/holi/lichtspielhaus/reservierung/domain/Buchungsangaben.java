package holi.lichtspielhaus.reservierung.domain;

import java.util.Objects;
import org.jmolecules.ddd.types.ValueObject;

public record Buchungsangaben(Gast gast, Zustimmungen zustimmungen) implements ValueObject {

    public Buchungsangaben {
        Objects.requireNonNull(gast, "gast");
        Objects.requireNonNull(zustimmungen, "zustimmungen");
    }
}
