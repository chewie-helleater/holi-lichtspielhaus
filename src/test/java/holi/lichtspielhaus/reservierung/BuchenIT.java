package holi.lichtspielhaus.reservierung;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import holi.lichtspielhaus.PostgresKonfiguration;
import holi.lichtspielhaus.VerstellbareUhr;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Vorstellung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiDelegate;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.BuchungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.NeueReservierung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.PlatzStatus;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.ReservierungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.ReservierungStatus;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Reservierungsstand;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Saalplan;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Jeder Test nutzt eine eigene Vorstellung, weil sich alle eine Datenbank teilen. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresKonfiguration.class)
class BuchenIT {

    private static final Instant JETZT = Instant.parse("2027-01-15T12:00:00Z");
    private static final Duration FUENF_MINUTEN = Duration.ofMinutes(5);
    private static final Sitzplatz PLATZ = new Sitzplatz(3, 7);

    @Autowired
    private VerstellbareUhr uhr;

    @Autowired
    private ReservierungApiDelegate delegate;

    @Autowired
    private PlatformTransactionManager transaktionen;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @LocalServerPort
    private int port;

    private RestTestClient client;

    @BeforeEach
    void bereiteVor() {
        uhr.stelle(JETZT);
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void gebuchterPlatzBleibtVergeben() {
        UUID vorstellung = vorstellung(0);
        NeueReservierung reservierung = reserviere(vorstellung);

        assertThat(buche(reservierung.getReservierungId(), reservierung.getToken()).getStatus().value())
                .isEqualTo(201);

        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.GEBUCHT);
        uhr.vor(FUENF_MINUTEN);
        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.GEBUCHT);
        assertThat(versucheZuReservieren(vorstellung)).isEqualTo(409);
        assertThat(buche(reservierung.getReservierungId(), reservierung.getToken()).getStatus().value())
                .isEqualTo(409);
    }

    @Test
    void falschesTokenUndUnbekannteIdLiefernDieselbeAntwort() {
        NeueReservierung reservierung = reserviere(vorstellung(1));

        EntityExchangeResult<String> falschesToken = buche(reservierung.getReservierungId(), "A".repeat(43));
        EntityExchangeResult<String> unbekannteId = buche(UUID.randomUUID(), reservierung.getToken());

        assertThat(falschesToken.getStatus().value()).isEqualTo(404);
        assertThat(unbekannteId.getStatus()).isEqualTo(falschesToken.getStatus());
        assertThat(unbekannteId.getResponseBody()).isEqualTo(falschesToken.getResponseBody());
    }

    @Test
    void zeigtDenStandVomReservierenBisNachDemBuchen() {
        NeueReservierung reservierung = reserviere(vorstellung(5));
        uhr.vor(Duration.ofMinutes(1));

        Reservierungsstand reserviert = lade(reservierung);
        assertThat(reserviert.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);
        assertThat(reserviert.getRestSekunden()).isEqualTo(240);
        assertThat(reserviert.getPlaetze()).containsExactly(PLATZ);

        buche(reservierung.getReservierungId(), reservierung.getToken());
        uhr.vor(FUENF_MINUTEN);

        Reservierungsstand gebucht = lade(reservierung);
        assertThat(gebucht.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
        assertThat(gebucht.getRestSekunden()).isNull();
    }

    @Test
    void zeigtNachAblaufOderMitFalschemTokenNichts() {
        NeueReservierung reservierung = reserviere(vorstellung(6));

        EntityExchangeResult<String> falschesToken = ansehen(reservierung.getReservierungId(), "A".repeat(43));
        EntityExchangeResult<String> unbekannteId = ansehen(UUID.randomUUID(), reservierung.getToken());
        assertThat(falschesToken.getStatus().value()).isEqualTo(404);
        assertThat(unbekannteId.getStatus()).isEqualTo(falschesToken.getStatus());

        uhr.vor(FUENF_MINUTEN);
        assertThat(ansehen(reservierung.getReservierungId(), reservierung.getToken()).getStatus().value())
                .isEqualTo(410);
    }

    @Test
    void freigegebenerPlatzIstSofortWiederReservierbar() {
        UUID vorstellung = vorstellung(7);
        NeueReservierung reservierung = reserviere(vorstellung);

        assertThat(gibFrei(reservierung.getReservierungId(), reservierung.getToken())).isEqualTo(204);

        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.FREI);
        assertThat(gibFrei(reservierung.getReservierungId(), reservierung.getToken())).isEqualTo(404);
        assertThat(versucheZuReservieren(vorstellung)).isEqualTo(201);
    }

    @Test
    void gibtMitFalschemTokenNichtsFrei() {
        UUID vorstellung = vorstellung(8);
        NeueReservierung reservierung = reserviere(vorstellung);

        assertThat(gibFrei(reservierung.getReservierungId(), "A".repeat(43))).isEqualTo(404);

        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.RESERVIERT);
    }

    @Test
    void gibtGebuchteNichtFrei() {
        UUID vorstellung = vorstellung(9);
        NeueReservierung reservierung = reserviere(vorstellung);
        buche(reservierung.getReservierungId(), reservierung.getToken());

        assertThat(gibFrei(reservierung.getReservierungId(), reservierung.getToken())).isEqualTo(409);

        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.GEBUCHT);
    }

    @Test
    void lehntBuchungNachAblaufAb() {
        NeueReservierung reservierung = reserviere(vorstellung(2));

        uhr.vor(FUENF_MINUTEN);

        assertThat(buche(reservierung.getReservierungId(), reservierung.getToken()).getStatus().value())
                .isEqualTo(410);
    }

    @Test
    void buchenGewinntGegenVerfall() throws Exception {
        UUID vorstellung = vorstellung(3);
        NeueReservierung reservierung = reserviere(vorstellung);

        CompletableFuture<Integer> andererGast = new TransactionTemplate(transaktionen).execute(transaktion -> {
            delegate.buche(reservierung.getReservierungId(), reservierung.getToken(), angaben());
            // Die Buchung muss in der Datenbank stehen, bevor der andere Gast kommt
            transaktion.flush();
            uhr.vor(FUENF_MINUTEN);
            CompletableFuture<Integer> anfrage =
                    CompletableFuture.supplyAsync(() -> versucheZuReservieren(vorstellung));
            warteBisJemandAufEineSperreWartet();
            return anfrage;
        });

        assertThat(andererGast.get(10, TimeUnit.SECONDS)).isEqualTo(409);
        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.GEBUCHT);
    }

    @Test
    void buchenGewinntGegenFreigeben() throws Exception {
        UUID vorstellung = vorstellung(10);
        NeueReservierung reservierung = reserviere(vorstellung);

        CompletableFuture<Integer> freigabe = new TransactionTemplate(transaktionen).execute(transaktion -> {
            delegate.buche(reservierung.getReservierungId(), reservierung.getToken(), angaben());
            transaktion.flush();
            CompletableFuture<Integer> anfrage = CompletableFuture.supplyAsync(
                    () -> gibFrei(reservierung.getReservierungId(), reservierung.getToken()));
            warteBisJemandAufEineSperreWartet();
            return anfrage;
        });

        assertThat(freigabe.get(10, TimeUnit.SECONDS)).isEqualTo(409);
        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.GEBUCHT);
    }

    @Test
    void verfallGewinntGegenBuchen() throws Exception {
        UUID vorstellung = vorstellung(4);
        NeueReservierung alte = reserviere(vorstellung);
        uhr.vor(FUENF_MINUTEN);

        CompletableFuture<Integer> buchung = new TransactionTemplate(transaktionen).execute(transaktion -> {
            delegate.reserviere(vorstellung, new ReservierungAnfrage(Set.of(PLATZ)));
            CompletableFuture<Integer> anfrage = CompletableFuture.supplyAsync(
                    () -> buche(alte.getReservierungId(), alte.getToken()).getStatus().value());
            warteBisJemandAufEineSperreWartet();
            return anfrage;
        });

        assertThat(buchung.get(10, TimeUnit.SECONDS)).isEqualTo(404);
        assertThat(status(vorstellung)).isEqualTo(PlatzStatus.RESERVIERT);
    }

    private void warteBisJemandAufEineSperreWartet() {
        await().atMost(Duration.ofSeconds(10)).until(() -> jdbcTemplate.queryForObject(
                "select count(*) from pg_locks where not granted", Integer.class) > 0);
    }

    private NeueReservierung reserviere(UUID vorstellung) {
        return client.post().uri("/api/vorstellungen/{id}/reservierungen", vorstellung)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReservierungAnfrage(Set.of(PLATZ)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(NeueReservierung.class).returnResult().getResponseBody();
    }

    private int versucheZuReservieren(UUID vorstellung) {
        return client.post().uri("/api/vorstellungen/{id}/reservierungen", vorstellung)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReservierungAnfrage(Set.of(PLATZ)))
                .exchange()
                .returnResult(String.class).getStatus().value();
    }

    private EntityExchangeResult<String> buche(UUID reservierungId, String token) {
        return client.post().uri("/api/reservierungen/{id}/buchung", reservierungId)
                .header("Reservierung-Token", token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(angaben())
                .exchange()
                .expectBody(String.class).returnResult();
    }

    private EntityExchangeResult<String> ansehen(UUID reservierungId, String token) {
        return client.get().uri("/api/reservierungen/{id}", reservierungId)
                .header("Reservierung-Token", token)
                .exchange()
                .expectBody(String.class).returnResult();
    }

    private int gibFrei(UUID reservierungId, String token) {
        return client.delete().uri("/api/reservierungen/{id}", reservierungId)
                .header("Reservierung-Token", token)
                .exchange()
                .returnResult(String.class).getStatus().value();
    }

    private Reservierungsstand lade(NeueReservierung reservierung) {
        return client.get().uri("/api/reservierungen/{id}", reservierung.getReservierungId())
                .header("Reservierung-Token", reservierung.getToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody(Reservierungsstand.class).returnResult().getResponseBody();
    }

    private BuchungAnfrage angaben() {
        return new BuchungAnfrage(
                "Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", true, true, false);
    }

    private PlatzStatus status(UUID vorstellung) {
        return client.get().uri("/api/vorstellungen/{id}/saalplan", vorstellung).exchange()
                .expectBody(Saalplan.class).returnResult().getResponseBody()
                .getPlaetze().stream()
                .filter(platz -> platz.getReihe().equals(PLATZ.getReihe()) && platz.getPlatz().equals(PLATZ.getPlatz()))
                .findFirst().orElseThrow().getStatus();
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
