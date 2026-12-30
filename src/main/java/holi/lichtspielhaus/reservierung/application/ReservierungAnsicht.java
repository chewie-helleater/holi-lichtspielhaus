package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import java.time.Duration;
import java.util.Optional;

/** Die Restdauer fehlt, sobald gebucht ist. */
public record ReservierungAnsicht(Reservierung reservierung, Vorstellung vorstellung, Optional<Duration> restdauer) {
}
