package holi.lichtspielhaus.programm.domain;

import java.util.Objects;
import java.util.UUID;
import org.jmolecules.ddd.types.Identifier;

public record FilmId(UUID wert) implements Identifier {

    public FilmId {
        Objects.requireNonNull(wert, "wert");
    }
}
