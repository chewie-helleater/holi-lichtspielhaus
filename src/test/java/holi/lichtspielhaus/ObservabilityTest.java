package holi.lichtspielhaus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTracing
@ActiveProfiles("h2")
class ObservabilityTest {

    private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemorySpanExporter spanExporter;

    @Autowired
    private ObjectProvider<SdkTracerProvider> tracerProvider;

    @BeforeEach
    void spansVerwerfen() {
        exportierteSpans();
        spanExporter.reset();
    }

    @Test
    void anfrageErzeugtSpanMitServiceName() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());

        assertThat(exportierteSpans()).singleElement().satisfies(span ->
                assertThat(span.getResource().getAttribute(AttributeKey.stringKey("service.name")))
                        .isEqualTo("reservierung"));
    }

    @Test
    void jedeAnfrageWirdAufgezeichnet() throws Exception {
        int anfragen = 50;
        for (int i = 0; i < anfragen; i++) {
            mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        }

        assertThat(exportierteSpans()).hasSize(anfragen);
    }

    @Test
    void anfrageSetztVorhandenenTraceFort() throws Exception {
        mockMvc.perform(get("/actuator/health").header("traceparent", "00-" + TRACE_ID + "-00f067aa0ba902b7-01"))
                .andExpect(status().isOk());

        assertThat(exportierteSpans()).extracting(SpanData::getTraceId).containsExactly(TRACE_ID);
    }

    private List<SpanData> exportierteSpans() {
        tracerProvider.ifAvailable(provider -> provider.forceFlush().join(5, TimeUnit.SECONDS));
        return spanExporter.getFinishedSpanItems();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SpanExporterKonfiguration {

        @Bean
        InMemorySpanExporter spanExporter() {
            return InMemorySpanExporter.create();
        }
    }
}
