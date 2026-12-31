package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

public class BereitsGebucht extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public BereitsGebucht() {
        super("Die Reservierung ist schon gebucht");
    }
}
