package holi.lichtspielhaus.reservierung.infrastructure.programm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.programm.application.VorstellungErgebnis;
import holi.lichtspielhaus.programm.application.VorstellungUseCase;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgrammAdapterTest {

    private static final UUID ID = UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");

    private final VorstellungUseCase vorstellungUseCase = mock(VorstellungUseCase.class);
    private final ProgrammAdapter adapter = new ProgrammAdapter(vorstellungUseCase, new ProgrammMapperImpl());

    @Test
    void uebersetztVorstellungInEigenesModell() {
        when(vorstellungUseCase.findeVorstellung(ID))
                .thenReturn(Optional.of(new VorstellungErgebnis(ID, "Der letzte Vorhang", BEGINN)));

        assertThat(adapter.finde(new VorstellungId(ID)))
                .contains(new Vorstellung(new VorstellungId(ID), "Der letzte Vorhang", BEGINN));
    }

    @Test
    void findetUnbekannteVorstellungNicht() {
        when(vorstellungUseCase.findeVorstellung(ID)).thenReturn(Optional.empty());

        assertThat(adapter.finde(new VorstellungId(ID))).isEmpty();
    }
}
