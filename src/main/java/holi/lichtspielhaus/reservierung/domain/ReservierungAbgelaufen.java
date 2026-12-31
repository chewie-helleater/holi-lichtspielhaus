package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

public class ReservierungAbgelaufen extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ReservierungAbgelaufen() {
        super("Die Reservierung ist abgelaufen");
    }
}
