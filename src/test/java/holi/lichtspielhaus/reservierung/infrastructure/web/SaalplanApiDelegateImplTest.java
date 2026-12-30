package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import holi.lichtspielhaus.programm.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.reservierung.application.SaalplanUseCase;
import holi.lichtspielhaus.reservierung.domain.PlatzStatus;
import holi.lichtspielhaus.reservierung.domain.Platzbelegung;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.SaalplanApiController;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SaalplanApiController.class)
@Import({SaalplanApiDelegateImpl.class, SaalplanWebMapperImpl.class})
class SaalplanApiDelegateImplTest {

    private static final UUID ID = UUID.fromString("6a3f1b8e-2f64-4e0a-8a57-0c9d5e7b1c02");
    private static final String PFAD = "/api/vorstellungen/{vorstellungId}/saalplan";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SaalplanUseCase saalplanUseCase;

    @Test
    void liefertPlaetzeMitStatus() throws Exception {
        when(saalplanUseCase.ladeSaalplan(new VorstellungId(ID))).thenReturn(new Saalplan(List.of(
                new Platzbelegung(new Sitzplatz(1, 2), PlatzStatus.FREI),
                new Platzbelegung(new Sitzplatz(3, 7), PlatzStatus.RESERVIERT),
                new Platzbelegung(new Sitzplatz(10, 20), PlatzStatus.GEBUCHT))));

        mockMvc.perform(get(PFAD, ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"plaetze": [
                          {"reihe": 1, "platz": 2, "status": "FREI"},
                          {"reihe": 3, "platz": 7, "status": "RESERVIERT"},
                          {"reihe": 10, "platz": 20, "status": "GEBUCHT"}
                        ]}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void meldetUnbekannteVorstellung() throws Exception {
        when(saalplanUseCase.ladeSaalplan(new VorstellungId(ID))).thenThrow(
                new VorstellungNichtGefunden(new holi.lichtspielhaus.programm.domain.VorstellungId(ID)));

        mockMvc.perform(get(PFAD, ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:holi:problem:vorstellung-nicht-gefunden"))
                .andExpect(jsonPath("$.title").value("Vorstellung nicht gefunden"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void lehntUngueltigeIdAb() throws Exception {
        mockMvc.perform(get(PFAD, "keine-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }
}
