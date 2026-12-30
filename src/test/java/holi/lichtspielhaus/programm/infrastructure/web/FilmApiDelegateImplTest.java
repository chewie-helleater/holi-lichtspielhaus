package holi.lichtspielhaus.programm.infrastructure.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.programm.application.ProgrammUseCase;
import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.Programm;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.infrastructure.web.generated.api.FilmApiController;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FilmApiController.class)
@Import({FilmApiDelegateImpl.class, FilmWebMapperImpl.class})
class FilmApiDelegateImplTest {

    private static final FilmId FILM_ID = new FilmId(UUID.fromString("0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01"));
    private static final VorstellungId VORSTELLUNG_ID =
            new VorstellungId(UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProgrammUseCase programmUseCase;

    @Test
    void liefertFilmeMitVorstellungenInUtc() throws Exception {
        Film film = new Film(FILM_ID, "Kaffee auf dem Mond");
        Vorstellung vorstellung = new Vorstellung(VORSTELLUNG_ID, FILM_ID, Instant.parse("2027-01-15T19:15:00Z"));
        when(programmUseCase.ladeProgramm())
                .thenReturn(new Programm(List.of(new Programm.Eintrag(film, List.of(vorstellung)))));

        mockMvc.perform(get("/api/filme"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{
                          "id": "0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01",
                          "titel": "Kaffee auf dem Mond",
                          "vorstellungen": [{
                            "id": "6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02",
                            "beginn": "2027-01-15T19:15:00Z"
                          }]
                        }]
                        """, JsonCompareMode.STRICT));
    }
}
