package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

public class VorstellungBegonnen extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public VorstellungBegonnen() {
        super("Die Vorstellung hat schon begonnen");
    }
}
