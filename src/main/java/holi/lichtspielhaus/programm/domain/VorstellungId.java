package holi.lichtspielhaus.programm.domain;

import java.util.Objects;
import java.util.UUID;
import org.jmolecules.ddd.types.Identifier;

public record VorstellungId(UUID wert) implements Identifier {

    public VorstellungId {
        Objects.requireNonNull(wert, "wert");
    }
}
