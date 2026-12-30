package holi.lichtspielhaus.reservierung.domain;

import org.jmolecules.ddd.types.ValueObject;

/** SHA-256 eines Tokens als 64 Hex-Zeichen. */
public record TokenHash(String wert) implements ValueObject {

    public TokenHash {
        if (!wert.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Der Hash hat ein falsches Format");
        }
    }
}
