package holi.lichtspielhaus.reservierung.domain;

import java.time.Instant;
import java.util.List;
import org.jmolecules.ddd.types.Repository;

public interface ReservierungRepository extends Repository<Reservierung, ReservierungId> {

    /** Alle gespeicherten Reservierungen der Vorstellung, auch abgelaufene. */
    List<Reservierung> findeZuVorstellung(VorstellungId id);

    /** Legt die Reservierung mit allen Plätzen an oder bricht mit {@link PlatzBereitsVergeben} ab. */
    void legeAn(Reservierung reservierung);

    /** Gibt die Plätze abgelaufener Reservierungen der Vorstellung für neue frei. */
    void entferneAbgelaufene(VorstellungId id, Instant jetzt);
}
