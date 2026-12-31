package holi.lichtspielhaus.reservierung.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jmolecules.ddd.types.Repository;

public interface ReservierungRepository extends Repository<Reservierung, ReservierungId> {

    /** Alle gespeicherten Reservierungen der Vorstellung, auch abgelaufene. */
    List<Reservierung> findeZuVorstellung(VorstellungId id);

    Optional<Reservierung> finde(ReservierungId id);

    /** Sperrt die Reservierung bis zum Ende der Transaktion. Wer warten musste, bekommt den neuen Stand. */
    Optional<Reservierung> findeMitSperre(ReservierungId id);

    /** Legt die Reservierung mit allen Plätzen an oder bricht mit {@link PlatzBereitsVergeben} ab. */
    void legeAn(Reservierung reservierung);

    /** Speichert die Buchung einer vorhandenen Reservierung; ihre Plätze ändern sich nie. */
    void speichere(Reservierung reservierung);

    /** Löscht die Reservierung samt Plätzen. */
    void loesche(ReservierungId id);

    /** Gibt die Plätze abgelaufener Reservierungen der Vorstellung für neue frei. */
    void entferneAbgelaufene(VorstellungId id, Instant jetzt);
}
