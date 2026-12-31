package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.BereitsGebucht;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.ReservierungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiController;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ReservierungApiController.class)
@Import({ReservierungApiDelegateImpl.class, PlatzangabenPruefung.class, ReservierungWebMapperImpl.class})
class FreigebenTest {

    private static final ReservierungId ID =
            new ReservierungId(UUID.fromString("0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01"));
    private static final ZugriffsToken TOKEN = new ZugriffsToken("A".repeat(43));

    private static final List<Arguments> FEHLER = List.of(
            Arguments.of(new ReservierungNichtGefunden(), 404, "reservierung-nicht-gefunden"),
            Arguments.of(new BereitsGebucht(), 409, "bereits-gebucht"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservierungUseCase reservierungUseCase;

    @Test
    void gibtFreiOhneInhaltInDerAntwort() throws Exception {
        gibFrei().andExpect(status().isNoContent()).andExpect(content().string(""));

        verify(reservierungUseCase).gibFrei(ID, TOKEN);
    }

    @ParameterizedTest
    @FieldSource("FEHLER")
    void meldetFachlicheFehler(RuntimeException fehler, int status, String name) throws Exception {
        doThrow(fehler).when(reservierungUseCase).gibFrei(ID, TOKEN);

        gibFrei().andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:holi:problem:" + name));
    }

    @Test
    void verlangtDasTokenImHeader() throws Exception {
        mockMvc.perform(delete("/api/reservierungen/{id}", ID.wert())).andExpect(status().isBadRequest());

        verifyNoInteractions(reservierungUseCase);
    }

    private ResultActions gibFrei() throws Exception {
        return mockMvc.perform(
                delete("/api/reservierungen/{id}", ID.wert()).header("Reservierung-Token", TOKEN.wert()));
    }
}
