package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

public class PlatzBereitsVergeben extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String MELDUNG = "Mindestens ein gewünschter Platz ist schon vergeben";

    public PlatzBereitsVergeben() {
        super(MELDUNG);
    }

    public PlatzBereitsVergeben(Throwable ursache) {
        super(MELDUNG, ursache);
    }
}
