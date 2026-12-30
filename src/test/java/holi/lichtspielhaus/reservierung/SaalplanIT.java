package holi.lichtspielhaus.reservierung;

import static org.assertj.core.api.Assertions.assertThat;

import holi.lichtspielhaus.PostgresKonfiguration;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.PlatzStatus;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Saalplan;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresKonfiguration.class)
class SaalplanIT {

    private static final String PFAD = "/api/vorstellungen/{vorstellungId}/saalplan";

    @LocalServerPort
    private int port;

    private RestTestClient client;

    @BeforeEach
    void verbinde() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void zeigt200FreiePlaetze() {
        Saalplan saalplan = client.get().uri(PFAD, ersteVorstellung()).exchange()
                .expectStatus().isOk()
                .expectBody(Saalplan.class)
                .returnResult().getResponseBody();

        assertThat(saalplan.getPlaetze()).hasSize(200)
                .allSatisfy(platz -> assertThat(platz.getStatus()).isEqualTo(PlatzStatus.FREI));
    }

    @Test
    void meldetUnbekannteVorstellung() {
        client.get().uri(PFAD, UUID.randomUUID()).exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.type").isEqualTo("urn:holi:problem:vorstellung-nicht-gefunden");
    }

    private UUID ersteVorstellung() {
        return client.get().uri("/api/filme").exchange()
                .expectBody(new ParameterizedTypeReference<List<Film>>() { })
                .returnResult().getResponseBody()
                .getFirst().getVorstellungen().getFirst().getId();
    }
}
