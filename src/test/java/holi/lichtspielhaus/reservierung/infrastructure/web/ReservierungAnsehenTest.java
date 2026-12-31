package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.reservierung.application.ReservierungAnsicht;
import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Gast;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungAbgelaufen;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.ReservierungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.domain.Zustimmungen;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiController;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ReservierungApiController.class)
@Import({ReservierungApiDelegateImpl.class, PlatzangabenPruefung.class, ReservierungWebMapperImpl.class})
class ReservierungAnsehenTest {

    private static final ReservierungId ID =
            new ReservierungId(UUID.fromString("0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01"));
    private static final VorstellungId VORSTELLUNG_ID =
            new VorstellungId(UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02"));
    private static final ZugriffsToken TOKEN = new ZugriffsToken("A".repeat(43));
    private static final String ANTWORT = """
            {
              "status": "%s",
              "vorstellung": {
                "id": "6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02",
                "filmTitel": "Der letzte Vorhang",
                "beginn": "2027-01-15T19:15:00Z"
              },
              "plaetze": [{"reihe": 3, "platz": 7}]%s
            }
            """;

    private static final List<Arguments> FEHLER = List.of(
            Arguments.of(new ReservierungNichtGefunden(), 404, "reservierung-nicht-gefunden"),
            Arguments.of(new ReservierungAbgelaufen(), 410, "reservierung-abgelaufen"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservierungUseCase reservierungUseCase;

    @Test
    void zeigtReservierungMitRestzeit() throws Exception {
        when(reservierungUseCase.zeige(ID, TOKEN))
                .thenReturn(ansicht(Optional.empty(), Optional.of(Duration.ofMillis(200_900))));

        lade().andExpect(status().isOk()).andExpect(content().json(
                ANTWORT.formatted("RESERVIERT", ", \"restSekunden\": 200"), JsonCompareMode.STRICT));
    }

    @Test
    void zeigtBuchungOhneRestzeitUndOhneAngabenZumGast() throws Exception {
        Buchungsangaben angaben = new Buchungsangaben(
                new Gast("Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", Optional.empty()),
                new Zustimmungen(true, true, false));
        when(reservierungUseCase.zeige(ID, TOKEN)).thenReturn(ansicht(Optional.of(angaben), Optional.empty()));

        lade().andExpect(status().isOk())
                .andExpect(content().json(ANTWORT.formatted("GEBUCHT", ""), JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @FieldSource("FEHLER")
    void meldetFachlicheFehler(RuntimeException fehler, int status, String name) throws Exception {
        when(reservierungUseCase.zeige(ID, TOKEN)).thenThrow(fehler);

        lade().andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:holi:problem:" + name));
    }

    @Test
    void verlangtDasTokenImHeader() throws Exception {
        mockMvc.perform(get("/api/reservierungen/{id}", ID.wert())).andExpect(status().isBadRequest());
    }

    private ResultActions lade() throws Exception {
        return mockMvc.perform(get("/api/reservierungen/{id}", ID.wert()).header("Reservierung-Token", TOKEN.wert()));
    }

    private ReservierungAnsicht ansicht(Optional<Buchungsangaben> angaben, Optional<Duration> restdauer) {
        return new ReservierungAnsicht(
                Reservierung.wiederherstellen(ID, TOKEN.hash(), VORSTELLUNG_ID, Set.of(new Sitzplatz(3, 7)),
                        Instant.parse("2027-01-15T18:05:00Z"), angaben),
                new Vorstellung(VORSTELLUNG_ID, "Der letzte Vorhang", Instant.parse("2027-01-15T19:15:00Z")),
                restdauer);
    }
}
