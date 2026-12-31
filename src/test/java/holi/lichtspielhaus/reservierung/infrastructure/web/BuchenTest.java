package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.reservierung.application.ReservierungAnsicht;
import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.AngabenUngueltig;
import holi.lichtspielhaus.reservierung.domain.BereitsGebucht;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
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
class BuchenTest {

    private static final ReservierungId ID =
            new ReservierungId(UUID.fromString("0b0e7a52-5d0b-4c39-9d0c-1f7f3c1d2a01"));
    private static final VorstellungId VORSTELLUNG_ID =
            new VorstellungId(UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02"));
    private static final ZugriffsToken TOKEN = new ZugriffsToken("A".repeat(43));
    private static final String TELEFON = "\"telefonnummer\": \"+49 421 12345\",";
    private static final String ANFRAGE = """
            {
              "name": "Erika Beispiel",
              "geburtsdatum": "1990-05-17",
              "email": "erika@example.org",
              "telefonnummer": "+49 421 12345",
              "agbAkzeptiert": true,
              "datenschutzAkzeptiert": true,
              "newsletter": false
            }""";

    private static final List<Arguments> FEHLER = List.of(
            Arguments.of(new AngabenUngueltig("Grund"), 400, "angaben-ungueltig"),
            Arguments.of(new ReservierungNichtGefunden(), 404, "reservierung-nicht-gefunden"),
            Arguments.of(new BereitsGebucht(), 409, "bereits-gebucht"),
            Arguments.of(new ReservierungAbgelaufen(), 410, "reservierung-abgelaufen"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservierungUseCase reservierungUseCase;

    @Test
    void buchtMitAllenAngaben() throws Exception {
        when(reservierungUseCase.buche(ID, TOKEN, angaben(Optional.of("+49 421 12345")))).thenReturn(ansicht());

        buche(ANFRAGE)
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {
                          "vorstellung": {
                            "id": "6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02",
                            "filmTitel": "Der letzte Vorhang",
                            "beginn": "2027-01-15T19:15:00Z"
                          },
                          "plaetze": [{"reihe": 3, "platz": 7}]
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void buchtOhneTelefonnummer() throws Exception {
        when(reservierungUseCase.buche(ID, TOKEN, angaben(Optional.empty()))).thenReturn(ansicht());

        buche(ANFRAGE.replace(TELEFON, "")).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @FieldSource("FEHLER")
    void meldetFachlicheFehler(RuntimeException fehler, int status, String name) throws Exception {
        when(reservierungUseCase.buche(any(), any(), any())).thenThrow(fehler);

        buche(ANFRAGE)
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:holi:problem:" + name))
                .andExpect(jsonPath("$.detail").value(fehler.getMessage()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            "name": "Erika Beispiel",        | ''
            "Erika Beispiel"                 | "   "
            "Erika Beispiel"                 | "\\u00a0"
            "1990-05-17"                     | "1990-02-30"
            "erika@example.org"              | "erika"
            "+49 421 12345"                  | "ruf an"
            "agbAkzeptiert": true            | "agbAkzeptiert": null
            "agbAkzeptiert": true            | "agbAkzeptiert": false
            "datenschutzAkzeptiert": true    | "datenschutzAkzeptiert": false
            """, quoteCharacter = '\'')
    void lehntUngueltigeAngabenAb(String gueltig, String ungueltig) throws Exception {
        buche(ANFRAGE.replace(gueltig, ungueltig))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(reservierungUseCase);
    }

    @Test
    void verlangtDasTokenImHeader() throws Exception {
        mockMvc.perform(post("/api/reservierungen/{id}/buchung", ID.wert())
                        .contentType(MediaType.APPLICATION_JSON).content(ANFRAGE))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/reservierungen/{id}/buchung", ID.wert())
                        .header("Reservierung-Token", "!".repeat(43))
                        .contentType(MediaType.APPLICATION_JSON).content(ANFRAGE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reservierungUseCase);
    }

    private ResultActions buche(String anfrage) throws Exception {
        return mockMvc.perform(post("/api/reservierungen/{id}/buchung", ID.wert())
                .header("Reservierung-Token", TOKEN.wert())
                .contentType(MediaType.APPLICATION_JSON)
                .content(anfrage));
    }

    private Buchungsangaben angaben(Optional<String> telefonnummer) {
        return new Buchungsangaben(
                new Gast("Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", telefonnummer),
                new Zustimmungen(true, true, false));
    }

    private ReservierungAnsicht ansicht() {
        return new ReservierungAnsicht(
                Reservierung.wiederherstellen(ID, TOKEN.hash(), VORSTELLUNG_ID, Set.of(new Sitzplatz(3, 7)),
                        Instant.parse("2027-01-15T18:05:00Z"), Optional.of(angaben(Optional.empty()))),
                new Vorstellung(VORSTELLUNG_ID, "Der letzte Vorhang", Instant.parse("2027-01-15T19:15:00Z")),
                Optional.empty());
    }
}
