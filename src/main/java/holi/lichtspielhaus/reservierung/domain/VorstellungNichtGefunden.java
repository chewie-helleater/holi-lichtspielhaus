package holi.lichtspielhaus.reservierung.domain;

import java.io.Serial;

public class VorstellungNichtGefunden extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public VorstellungNichtGefunden(VorstellungId id) {
        super("Vorstellung %s gibt es nicht".formatted(id.wert()));
    }
}
