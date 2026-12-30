package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.util.Set;

public interface ReservierungUseCase {

    /**
     * Reserviert alle gewünschten Plätze oder keinen.
     *
     * <p>Bricht mit {@code VorstellungNichtGefunden}, {@code VorstellungBegonnen} oder {@code PlatzBereitsVergeben} ab.
     */
    NeueReservierung reserviere(VorstellungId id, Set<Sitzplatz> plaetze);
}
