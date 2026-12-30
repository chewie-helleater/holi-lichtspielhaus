package holi.lichtspielhaus.reservierung.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import org.jmolecules.ddd.types.ValueObject;

public record Gast(String name, LocalDate geburtsdatum, String email, Optional<String> telefonnummer)
        implements ValueObject {

    public Gast {
        Objects.requireNonNull(geburtsdatum, "geburtsdatum");
        Objects.requireNonNull(telefonnummer, "telefonnummer");
        // Steuerzeichen wie NUL kann PostgreSQL nicht speichern
        if (name.isBlank() || name.chars().anyMatch(Character::isISOControl)) {
            throw new AngabenUngueltig("Der Name fehlt oder ist ungültig");
        }
        if (email.isBlank()) {
            throw new AngabenUngueltig("Die E-Mail-Adresse fehlt");
        }
    }

    /** Ohne persönliche Daten, damit sie nicht in Logs geraten. */
    @Override
    public String toString() {
        return "Gast[vertraulich]";
    }
}
