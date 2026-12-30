package holi.lichtspielhaus.reservierung;

import static org.assertj.core.api.Assertions.assertThat;

import holi.lichtspielhaus.PostgresKonfiguration;
import holi.lichtspielhaus.VerstellbareUhr;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiDelegate;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.PlatzStatus;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Platzbelegung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.ReservierungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Saalplan;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Jeder Test nutzt eine eigene Vorstellung, weil sich alle eine Datenbank teilen. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresKonfiguration.class)
class ReservierenIT {

    private static final Instant JETZT = Instant.parse("2027-01-15T12:00:00Z");

    @Autowired
    private VerstellbareUhr uhr;

    @Autowired
    private ReservierungApiDelegate delegate;

    @LocalServerPort
    private int port;

    private RestTestClient client;

    @BeforeEach
    void bereiteVor() {
        uhr.stelle(JETZT);
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void genauEineVonZwanzigParallelenAnfragenGewinnt() throws Exception {
        UUID vorstellung = vorstellung(0);
        Callable<Integer> anfrage = () -> reserviere(vorstellung, platz(3, 7));

        List<Integer> antworten = gleichzeitig(Collections.nCopies(20, anfrage));

        assertThat(antworten).filteredOn(status -> status == 201).hasSize(1);
        assertThat(antworten).filteredOn(status -> status == 409).hasSize(19);
        assertThat(reserviertePlaetze(vorstellung)).containsExactly(platz(3, 7));
    }

    // Direkt am Delegate: Der Contract lässt bisher nur einen Platz zu, die Transaktionsgrenze bleibt die echte
    @RepeatedTest(10)
    void allesOderNichts(RepetitionInfo wiederholung) throws Exception {
        UUID vorstellung = vorstellung(10 + wiederholung.getCurrentRepetition());
        Set<Sitzplatz> links = Set.of(platz(1, 1), platz(1, 2));
        Set<Sitzplatz> rechts = Set.of(platz(1, 2), platz(1, 3));

        List<Boolean> erfolge = gleichzeitig(List.of(
                () -> gelingt(vorstellung, links), () -> gelingt(vorstellung, rechts)));

        assertThat(erfolge).containsExactlyInAnyOrder(true, false);
        assertThat(reserviertePlaetze(vorstellung))
                .containsExactlyInAnyOrderElementsOf(erfolge.getFirst() ? links : rechts);
    }

    @Test
    void abgelaufenerPlatzIstWiederFrei() {
        UUID vorstellung = vorstellung(1);
        assertThat(reserviere(vorstellung, platz(5, 5))).isEqualTo(201);

        uhr.vor(Duration.ofMinutes(5).minusMillis(1));
        assertThat(reserviertePlaetze(vorstellung)).containsExactly(platz(5, 5));
        assertThat(reserviere(vorstellung, platz(5, 5))).isEqualTo(409);

        uhr.vor(Duration.ofMillis(1));
        assertThat(reserviertePlaetze(vorstellung)).isEmpty();
        assertThat(reserviere(vorstellung, platz(5, 5))).isEqualTo(201);
        assertThat(reserviertePlaetze(vorstellung)).containsExactly(platz(5, 5));
    }

    private <T> List<T> gleichzeitig(List<Callable<T>> aufrufe) throws Exception {
        CyclicBarrier start = new CyclicBarrier(aufrufe.size());
        try (ExecutorService threads = Executors.newFixedThreadPool(aufrufe.size())) {
            List<Future<T>> laufende = aufrufe.stream().map(aufruf -> threads.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return aufruf.call();
            })).toList();
            List<T> ergebnisse = new ArrayList<>();
            for (Future<T> laufender : laufende) {
                ergebnisse.add(laufender.get(30, TimeUnit.SECONDS));
            }
            return ergebnisse;
        }
    }

    private boolean gelingt(UUID vorstellung, Set<Sitzplatz> plaetze) {
        try {
            delegate.reserviere(vorstellung, new ReservierungAnfrage(plaetze));
            return true;
        } catch (PlatzBereitsVergeben vergeben) {
            return false;
        }
    }

    private int reserviere(UUID vorstellung, Sitzplatz platz) {
        return client.post().uri("/api/vorstellungen/{id}/reservierungen", vorstellung)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReservierungAnfrage(Set.of(platz)))
                .exchange()
                .returnResult(String.class).getStatus().value();
    }

    private List<Sitzplatz> reserviertePlaetze(UUID vorstellung) {
        return client.get().uri("/api/vorstellungen/{id}/saalplan", vorstellung).exchange()
                .expectBody(Saalplan.class).returnResult().getResponseBody()
                .getPlaetze().stream()
                .filter(belegung -> belegung.getStatus() == PlatzStatus.RESERVIERT)
                .map(this::sitzplatz)
                .toList();
    }

    private Sitzplatz sitzplatz(Platzbelegung belegung) {
        return platz(belegung.getReihe(), belegung.getPlatz());
    }

    private Sitzplatz platz(int reihe, int platz) {
        return new Sitzplatz(reihe, platz);
    }

    private UUID vorstellung(int index) {
        return client.get().uri("/api/filme").exchange()
                .expectBody(new ParameterizedTypeReference<List<Film>>() { })
                .returnResult().getResponseBody().stream()
                .flatMap(film -> film.getVorstellungen().stream())
                .map(Vorstellung::getId)
                .toList().get(index);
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
