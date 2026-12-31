package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

/** Der Grund nennt nur die betroffene Angabe, nie den eingegebenen Wert. */
public class AngabenUngueltig extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public AngabenUngueltig(String grund) {
        super(grund);
    }
}
