package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import java.util.Set;

public interface ReservierungUseCase {

    /**
     * Reserviert alle gewünschten Plätze oder keinen.
     *
     * <p>Bricht mit {@code VorstellungNichtGefunden}, {@code VorstellungBegonnen} oder {@code PlatzBereitsVergeben} ab.
     */
    NeueReservierung reserviere(VorstellungId id, Set<Sitzplatz> plaetze);

    /** Bricht mit {@code ReservierungNichtGefunden} oder {@code ReservierungAbgelaufen} ab. */
    ReservierungAnsicht zeige(ReservierungId id, ZugriffsToken token);

    /**
     * Gibt alle Plätze der Reservierung sofort frei.
     *
     * <p>Bricht mit {@code ReservierungNichtGefunden} oder {@code BereitsGebucht} ab.
     */
    void gibFrei(ReservierungId id, ZugriffsToken token);

    /**
     * Bucht alle Plätze der Reservierung verbindlich.
     *
     * <p>Bricht mit {@code ReservierungNichtGefunden}, {@code BereitsGebucht}, {@code ReservierungAbgelaufen} oder
     * {@code AngabenUngueltig} ab.
     */
    ReservierungAnsicht buche(ReservierungId id, ZugriffsToken token, Buchungsangaben angaben);
}
