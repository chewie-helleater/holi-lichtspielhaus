package holi.lichtspielhaus.programm.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VorstellungApplicationServiceTest {

    private static final UUID ID = UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");

    @Mock
    private VorstellungRepository vorstellungRepository;

    @Mock
    private FilmRepository filmRepository;

    @InjectMocks
    private VorstellungApplicationService service;

    @Test
    void liefertFilmtitelUndBeginn() {
        Film film = new Film(new FilmId(UUID.randomUUID()), "Der letzte Vorhang");
        VorstellungId id = new VorstellungId(ID);
        when(vorstellungRepository.finde(id)).thenReturn(Optional.of(new Vorstellung(id, film.getId(), BEGINN)));
        when(filmRepository.finde(film.getId())).thenReturn(Optional.of(film));

        assertThat(service.ladeVorstellung(ID)).isEqualTo(new VorstellungErgebnis(ID, "Der letzte Vorhang", BEGINN));
    }

    @Test
    void lehntUnbekannteVorstellungAb() {
        when(vorstellungRepository.finde(new VorstellungId(ID))).thenReturn(Optional.empty());

        assertThatExceptionOfType(VorstellungNichtGefunden.class)
                .isThrownBy(() -> service.ladeVorstellung(ID))
                .withMessage("Vorstellung 6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02 gibt es nicht");
    }
}
