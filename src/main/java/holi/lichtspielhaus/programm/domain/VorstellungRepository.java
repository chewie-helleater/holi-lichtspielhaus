package holi.lichtspielhaus.programm.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jmolecules.ddd.types.Repository;

public interface VorstellungRepository extends Repository<Vorstellung, VorstellungId> {

    /** Vorstellungen, die zum genannten Zeitpunkt oder später beginnen. */
    List<Vorstellung> findeAb(Instant ab);

    Optional<Vorstellung> finde(VorstellungId id);

    void speichere(List<Vorstellung> vorstellungen);
}
