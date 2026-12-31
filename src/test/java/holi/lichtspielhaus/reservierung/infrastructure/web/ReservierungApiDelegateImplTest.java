package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.reservierung.application.NeueReservierung;
import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungBegonnen;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiController;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ReservierungApiController.class)
@Import({ReservierungApiDelegateImpl.class, PlatzangabenPruefung.class, ReservierungWebMapperImpl.class})
class ReservierungApiDelegateImplTest {

    private static final VorstellungId VORSTELLUNG_ID =
            new VorstellungId(UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02"));
    private static final ReservierungId ID =
            new ReservierungId(UUID.fromString("0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01"));
    private static final ZugriffsToken TOKEN = new ZugriffsToken("A".repeat(43));
    private static final Set<Sitzplatz> PLAETZE = Set.of(new Sitzplatz(3, 7));
    private static final String ANFRAGE = """
            {"plaetze": [{"reihe": 3, "platz": 7}]}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservierungUseCase reservierungUseCase;

    @Test
    void reserviertUndRundetDieRestzeitAb() throws Exception {
        when(reservierungUseCase.reserviere(VORSTELLUNG_ID, PLAETZE)).thenReturn(new NeueReservierung(
                Reservierung.wiederherstellen(
                        ID, TOKEN.hash(), VORSTELLUNG_ID, PLAETZE, Instant.parse("2027-01-15T18:05:00Z"),
                        Optional.empty()),
                TOKEN,
                Duration.ofMillis(299_999)));

        reserviere(ANFRAGE)
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {
                          "reservierungId": "0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01",
                          "token": "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                          "gueltigBis": "2027-01-15T18:05:00Z",
                          "restSekunden": 299,
                          "plaetze": [{"reihe": 3, "platz": 7}]
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void meldetVergebenenPlatz() throws Exception {
        when(reservierungUseCase.reserviere(VORSTELLUNG_ID, PLAETZE)).thenThrow(new PlatzBereitsVergeben());

        erwarteProblem(409, "platz-vergeben");
    }

    @Test
    void meldetBegonneneVorstellung() throws Exception {
        when(reservierungUseCase.reserviere(VORSTELLUNG_ID, PLAETZE)).thenThrow(new VorstellungBegonnen());

        erwarteProblem(409, "vorstellung-begonnen");
    }

    @Test
    void meldetUnbekannteVorstellung() throws Exception {
        when(reservierungUseCase.reserviere(VORSTELLUNG_ID, PLAETZE))
                .thenThrow(new VorstellungNichtGefunden(VORSTELLUNG_ID));

        erwarteProblem(404, "vorstellung-nicht-gefunden");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"plaetze\": []}",
        "{\"plaetze\": [null]}",
        "{\"plaetze\": [{\"reihe\": 1.9, \"platz\": 1.2}]}",
        "{\"plaetze\": [{\"reihe\": 3, \"platz\": 7}, {\"reihe\": 3, \"platz\": 8}]}",
        "{\"plaetze\": [{\"reihe\": 11, \"platz\": 7}]}",
        "{\"plaetze\": [{\"reihe\": 3}]}"})
    void lehntUngueltigeAnfrageAb(String anfrage) throws Exception {
        reserviere(anfrage)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(reservierungUseCase);
    }

    private void erwarteProblem(int status, String name) throws Exception {
        reserviere(ANFRAGE)
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:holi:problem:" + name))
                .andExpect(jsonPath("$.title").isNotEmpty());
    }

    private ResultActions reserviere(String anfrage) throws Exception {
        return mockMvc.perform(post("/api/vorstellungen/{vorstellungId}/reservierungen", VORSTELLUNG_ID.wert())
                .contentType(MediaType.APPLICATION_JSON)
                .content(anfrage));
    }
}
