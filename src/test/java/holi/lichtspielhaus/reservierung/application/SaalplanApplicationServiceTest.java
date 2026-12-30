package holi.lichtspielhaus.reservierung.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import java.time.Instant;
import java.util.Optional;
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

    @Mock
    private VorstellungPort vorstellungPort;

    @InjectMocks
    private SaalplanApplicationService service;

    @Test
    void liefertLeerenSaalplan() {
        when(vorstellungPort.finde(ID)).thenReturn(
                Optional.of(new Vorstellung(ID, "Der letzte Vorhang", Instant.parse("2027-01-15T19:15:00Z"))));

        assertThat(service.ladeSaalplan(ID)).isEqualTo(Saalplan.leer());
    }

    @Test
    void lehntUnbekannteVorstellungAb() {
        when(vorstellungPort.finde(ID)).thenReturn(Optional.empty());

        assertThatExceptionOfType(VorstellungNichtGefunden.class)
                .isThrownBy(() -> service.ladeSaalplan(ID))
                .withMessage("Vorstellung 6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02 gibt es nicht");
    }
}
