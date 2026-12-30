package holi.lichtspielhaus.reservierung.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungRepository;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SaalplanApplicationServiceTest {

    private static final VorstellungId ID =
            new VorstellungId(UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02"));
    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");

    @Mock
    private VorstellungPort vorstellungPort;

    @Mock
    private ReservierungRepository reservierungRepository;

    @Mock
    private Clock clock;

    @InjectMocks
    private SaalplanApplicationService service;

    @Test
    void berechnetSaalplanAusDenReservierungen() {
        List<Reservierung> reservierungen = List.of(Reservierung.anlegen(
                ZugriffsToken.neu().hash(), ID, BEGINN, Set.of(new Sitzplatz(3, 7)), JETZT));
        when(vorstellungPort.finde(ID)).thenReturn(Optional.of(new Vorstellung(ID, "Der letzte Vorhang", BEGINN)));
        when(reservierungRepository.findeZuVorstellung(ID)).thenReturn(reservierungen);
        when(clock.instant()).thenReturn(JETZT);

        assertThat(service.ladeSaalplan(ID)).isEqualTo(Saalplan.aus(reservierungen, JETZT));
    }

    @Test
    void lehntUnbekannteVorstellungAb() {
        when(vorstellungPort.finde(ID)).thenReturn(Optional.empty());

        assertThatExceptionOfType(VorstellungNichtGefunden.class)
                .isThrownBy(() -> service.ladeSaalplan(ID))
                .withMessage("Vorstellung 6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02 gibt es nicht");
    }
}
