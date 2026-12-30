package holi.lichtspielhaus.reservierung.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.programm.application.VorstellungErgebnis;
import holi.lichtspielhaus.programm.application.VorstellungUseCase;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SaalplanApplicationServiceTest {

    private static final UUID ID = UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02");

    @Mock
    private VorstellungUseCase vorstellungUseCase;

    @InjectMocks
    private SaalplanApplicationService service;

    @Test
    void liefertLeerenSaalplan() {
        when(vorstellungUseCase.ladeVorstellung(ID))
                .thenReturn(new VorstellungErgebnis(ID, "Der letzte Vorhang", Instant.parse("2027-01-15T19:15:00Z")));

        assertThat(service.ladeSaalplan(new VorstellungId(ID))).isEqualTo(Saalplan.leer());
    }

    @Test
    void brichtBeiUnbekannterVorstellungAb() {
        RuntimeException unbekannt = new IllegalStateException("unbekannt");
        when(vorstellungUseCase.ladeVorstellung(ID)).thenThrow(unbekannt);

        assertThatThrownBy(() -> service.ladeSaalplan(new VorstellungId(ID))).isSameAs(unbekannt);
    }
}
