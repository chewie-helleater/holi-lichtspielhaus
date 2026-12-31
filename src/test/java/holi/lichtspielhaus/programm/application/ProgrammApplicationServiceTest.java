package holi.lichtspielhaus.programm.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.VerstellbareUhr;
import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Programm;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProgrammApplicationServiceTest {

    private static final Instant JETZT = Instant.parse("2027-01-15T12:00:00Z");

    @Mock
    private FilmRepository filmRepository;

    @Mock
    private VorstellungRepository vorstellungRepository;

    @Test
    void laedtFilmeMitVorstellungenAbJetzt() {
        Film film = new Film(new FilmId(UUID.randomUUID()), "Der letzte Vorhang");
        Vorstellung vorstellung = new Vorstellung(new VorstellungId(UUID.randomUUID()), film.getId(), JETZT);
        when(filmRepository.findeAlle()).thenReturn(List.of(film));
        when(vorstellungRepository.findeAb(JETZT)).thenReturn(List.of(vorstellung));

        Programm programm = new ProgrammApplicationService(
                filmRepository, vorstellungRepository, new VerstellbareUhr(JETZT)).ladeProgramm();

        assertThat(programm.eintraege()).containsExactly(new Programm.Eintrag(film, List.of(vorstellung)));
    }
}
