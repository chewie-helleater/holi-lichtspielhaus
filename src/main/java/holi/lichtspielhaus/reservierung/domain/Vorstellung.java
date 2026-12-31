package holi.lichtspielhaus.reservierung.domain;

import java.time.Instant;
import java.util.Objects;
import org.jmolecules.ddd.types.ValueObject;

/** Was das Reservieren über eine Vorstellung wissen muss. Verwaltet wird sie im Modul {@code programm}. */
public record Vorstellung(VorstellungId id, String filmTitel, Instant beginn) implements ValueObject {

    public Vorstellung {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(filmTitel, "filmTitel");
        Objects.requireNonNull(beginn, "beginn");
    }
}
