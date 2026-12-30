package holi.lichtspielhaus.reservierung.domain;

import java.util.Objects;
import org.jmolecules.ddd.types.ValueObject;

public record Platzbelegung(Sitzplatz sitzplatz, PlatzStatus status) implements ValueObject {

    public Platzbelegung {
        Objects.requireNonNull(sitzplatz, "sitzplatz");
        Objects.requireNonNull(status, "status");
    }
}
