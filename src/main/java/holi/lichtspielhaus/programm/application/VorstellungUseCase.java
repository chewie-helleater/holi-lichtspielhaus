package holi.lichtspielhaus.programm.application;

import java.util.Optional;
import java.util.UUID;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public interface VorstellungUseCase {

    /** Leer, wenn es die Vorstellung nicht gibt. */
    Optional<VorstellungErgebnis> findeVorstellung(UUID id);
}
