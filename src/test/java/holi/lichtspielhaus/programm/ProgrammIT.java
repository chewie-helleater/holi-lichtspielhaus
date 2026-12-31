package holi.lichtspielhaus.programm;

import static org.assertj.core.api.Assertions.assertThat;

import holi.lichtspielhaus.PostgresKonfiguration;
import holi.lichtspielhaus.VerstellbareUhr;
import holi.lichtspielhaus.programm.application.SpielplanUseCase;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Vorstellung;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresKonfiguration.class)
class ProgrammIT {

    // 16:00 Uhr in Berlin: Die Vorstellung um 15:00 Uhr hat schon begonnen
    private static final Instant JETZT = Instant.parse("2027-01-15T15:00:00Z");

    @Autowired
    private SpielplanUseCase spielplanUseCase;

    @LocalServerPort
    private int port;

    private RestTestClient client;

    @BeforeEach
    void verbinde() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void liefertFilmeMitKommendenVorstellungen() {
        List<Film> filme = ladeFilme();

        assertThat(filme).extracting(Film::getTitel)
                .containsExactly("Der letzte Vorhang", "Die Nacht der Leuchttürme", "Kaffee auf dem Mond");
        assertThat(vorstellungen(filme)).hasSize(41)
                .allSatisfy(vorstellung -> assertThat(vorstellung.getBeginn().toInstant()).isAfterOrEqualTo(JETZT));
    }

    @Test
    void erneutesErgaenzenLegtNichtsDoppeltAn() {
        List<Film> vorher = ladeFilme();

        spielplanUseCase.ergaenzeVorstellungen();

        assertThat(ladeFilme()).isEqualTo(vorher);
    }

    private List<Film> ladeFilme() {
        return client.get().uri("/api/filme").exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Film>>() { })
                .returnResult().getResponseBody();
    }

    private List<Vorstellung> vorstellungen(List<Film> filme) {
        return filme.stream().flatMap(film -> film.getVorstellungen().stream()).toList();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class UhrKonfiguration {

        @Bean
        @Primary
        VerstellbareUhr testuhr() {
            return new VerstellbareUhr(JETZT);
        }
    }
}
