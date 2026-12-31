package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

/** Gilt auch bei falschem Token, damit niemand erfährt, ob es die Reservierung gibt. */
public class ReservierungNichtGefunden extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ReservierungNichtGefunden() {
        super("Diese Reservierung gibt es nicht");
    }
}
