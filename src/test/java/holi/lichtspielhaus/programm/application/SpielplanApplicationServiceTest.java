package holi.lichtspielhaus.programm.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.VerstellbareUhr;
import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Spielplan;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpielplanApplicationServiceTest {

    // In Berlin ist schon der 15.01.2027, 00:30 Uhr
    private static final Instant JETZT = Instant.parse("2027-01-14T23:30:00Z");
    private static final Instant TAGESBEGINN_IN_BERLIN = Instant.parse("2027-01-14T23:00:00Z");

    @Mock
    private FilmRepository filmRepository;

    @Mock
    private VorstellungRepository vorstellungRepository;

    @Captor
    private ArgumentCaptor<List<Vorstellung>> gespeicherte;

    @Test
    void ergaenztFehlendeVorstellungenAbHeuteInOrtszeit() {
        Film film = new Film(new FilmId(UUID.randomUUID()), "Der letzte Vorhang");
        Vorstellung vorhandene = new Vorstellung(
                new VorstellungId(UUID.randomUUID()), film.getId(), Instant.parse("2027-01-15T14:00:00Z"));
        when(filmRepository.findeAlle()).thenReturn(List.of(film));
        when(vorstellungRepository.findeAb(TAGESBEGINN_IN_BERLIN)).thenReturn(List.of(vorhandene));

        new SpielplanApplicationService(
                filmRepository, vorstellungRepository, new Spielplan(), new VerstellbareUhr(JETZT))
                .ergaenzeVorstellungen();

        verify(vorstellungRepository).speichere(gespeicherte.capture());
        assertThat(gespeicherte.getValue())
                .hasSize(41)
                .first().extracting(Vorstellung::getBeginn).isEqualTo(Instant.parse("2027-01-15T16:30:00Z"));
    }
}
