package holi.lichtspielhaus.reservierung.domain;

import java.util.Objects;
import java.util.UUID;
import org.jmolecules.ddd.types.ValueObject;

/** Verweis auf eine Vorstellung im Modul {@code programm}. */
public record VorstellungId(UUID wert) implements ValueObject {

    public VorstellungId {
        Objects.requireNonNull(wert, "wert");
    }
}
