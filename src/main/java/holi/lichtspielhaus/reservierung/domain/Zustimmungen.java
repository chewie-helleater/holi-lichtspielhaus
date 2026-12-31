package holi.lichtspielhaus.reservierung.domain;

import org.jmolecules.ddd.types.ValueObject;

public record Zustimmungen(boolean agb, boolean datenschutz, boolean newsletter) implements ValueObject {

    public Zustimmungen {
        if (!agb || !datenschutz) {
            throw new AngabenUngueltig("AGB und Datenschutz müssen akzeptiert sein");
        }
    }
}
