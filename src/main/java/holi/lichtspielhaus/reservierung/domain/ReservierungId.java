package holi.lichtspielhaus.reservierung.domain;

import java.util.Objects;
import java.util.UUID;
import org.jmolecules.ddd.types.Identifier;

/** Benennt die Reservierung, berechtigt aber zu nichts. Dafür gibt es das {@link ZugriffsToken}. */
public record ReservierungId(UUID wert) implements Identifier {

    public ReservierungId {
        Objects.requireNonNull(wert, "wert");
    }
}
