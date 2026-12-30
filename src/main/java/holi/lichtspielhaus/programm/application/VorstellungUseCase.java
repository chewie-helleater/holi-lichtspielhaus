package holi.lichtspielhaus.programm.application;

import java.util.UUID;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public interface VorstellungUseCase {

    /** Bricht mit {@code VorstellungNichtGefunden} ab, wenn es die Vorstellung nicht gibt. */
    VorstellungErgebnis ladeVorstellung(UUID id);
}
