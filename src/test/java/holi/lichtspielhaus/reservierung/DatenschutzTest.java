package holi.lichtspielhaus.reservierung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTracing
@ActiveProfiles("h2")
@ExtendWith(OutputCaptureExtension.class)
class DatenschutzTest {

    private static final String EMAIL = "erika.beispiel@example.org";
    private static final String GEBURTSDATUM = "1990-05-17";
    private static final String ANFRAGE = """
            {"name": "Erika Beispiel", "geburtsdatum": "1990-05-17", "email": "erika.beispiel@example.org",
             "telefonnummer": "0421 987654", "agbAkzeptiert": true, "datenschutzAkzeptiert": true,
             "newsletter": true}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemorySpanExporter spanExporter;

    @Autowired
    private ObjectProvider<SdkTracerProvider> tracerProvider;

    @Autowired
    private MeterRegistry metriken;

    @Test
    void persoenlicheDatenUndTokenStehenWederInLogsNochInSpansNochInMetriken(CapturedOutput ausgabe) throws Exception {
        String filme = mockMvc.perform(get("/api/filme")).andReturn().getResponse().getContentAsString();
        String vorstellungId = JsonPath.read(filme, "$[0].vorstellungen[-1].id");
        String reservierung = mockMvc.perform(post("/api/vorstellungen/{id}/reservierungen", vorstellungId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plaetze\": [{\"reihe\": 10, \"platz\": 20}]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(reservierung, "$.reservierungId");
        String token = JsonPath.read(reservierung, "$.token");

        buche(id, token, ANFRAGE.replace(EMAIL, "erika.beispiel"), status().isBadRequest());
        buche(id, token, ANFRAGE.replace(GEBURTSDATUM, "1990-05-17x"), status().isBadRequest());
        buche(id, token, ANFRAGE.replace(GEBURTSDATUM, "-" + GEBURTSDATUM), status().isBadRequest());
        buche(id, token, ANFRAGE, status().isCreated());
        buche(id, token, ANFRAGE, status().isConflict());
        String stand = mockMvc.perform(get("/api/reservierungen/{id}", id).header("Reservierung-Token", token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        List<String> geheim = List.of("Erika", "erika.beispiel", "987654", GEBURTSDATUM, token);
        assertThat(spans()).contains("/reservierungen/{reservierungId}/buchung").doesNotContain(geheim);
        assertThat(metriken()).contains("/reservierungen/{reservierungId}/buchung").doesNotContain(geheim);
        assertThat(ausgabe.getAll()).doesNotContain(geheim);
        assertThat(stand).contains("GEBUCHT").doesNotContain(geheim);
    }

    private void buche(String id, String token, String anfrage, ResultMatcher erwartet) throws Exception {
        String antwort = mockMvc.perform(post("/api/reservierungen/{id}/buchung", id)
                        .header("Reservierung-Token", token)
                        .contentType(MediaType.APPLICATION_JSON).content(anfrage))
                .andExpect(erwartet).andReturn().getResponse().getContentAsString();
        assertThat(antwort).doesNotContain("Erika", "erika.beispiel", "987654", GEBURTSDATUM, token);
    }

    private String metriken() {
        return metriken.getMeters().stream().map(Meter::getId).map(Meter.Id::toString)
                .collect(Collectors.joining("\n"));
    }

    private String spans() {
        tracerProvider.ifAvailable(provider -> provider.forceFlush().join(5, TimeUnit.SECONDS));
        return spanExporter.getFinishedSpanItems().stream()
                .map(span -> "%s %s %s %s".formatted(
                        span.getName(), span.getAttributes(), span.getEvents(), span.getStatus()))
                .collect(Collectors.joining("\n"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SpanExporterKonfiguration {

        @Bean
        InMemorySpanExporter spanExporter() {
            return InMemorySpanExporter.create();
        }
    }
}
