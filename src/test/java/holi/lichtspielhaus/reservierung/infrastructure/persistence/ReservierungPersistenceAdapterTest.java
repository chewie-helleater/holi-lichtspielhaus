package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Gast;
import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.domain.Zustimmungen;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import({ReservierungPersistenceAdapter.class, ReservierungPersistenceMapperImpl.class})
class ReservierungPersistenceAdapterTest {

    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");
    private static final VorstellungId VORSTELLUNG_ID = new VorstellungId(UUID.randomUUID());
    private static final VorstellungId ANDERE_ID = new VorstellungId(UUID.randomUUID());

    @Autowired
    private ReservierungJpaRepository repository;

    @Autowired
    private ReservierungPersistenceAdapter adapter;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void speichertUndLiestAlleAngaben() {
        Reservierung reservierung = legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 8), new Sitzplatz(3, 7));
        legeAn(ANDERE_ID, JETZT, new Sitzplatz(3, 7));

        assertThat(adapter.findeZuVorstellung(VORSTELLUNG_ID)).singleElement()
                .usingRecursiveComparison().isEqualTo(reservierung);
    }

    @Test
    void entferntNurAbgelaufeneDerVorstellung() {
        legeAn(VORSTELLUNG_ID, JETZT.minusSeconds(300), new Sitzplatz(1, 1));
        Reservierung gueltig = legeAn(VORSTELLUNG_ID, JETZT.minusSeconds(299), new Sitzplatz(1, 2));
        Reservierung andere = legeAn(ANDERE_ID, JETZT.minusSeconds(300), new Sitzplatz(1, 1));

        adapter.entferneAbgelaufene(VORSTELLUNG_ID, JETZT);

        assertThat(adapter.findeZuVorstellung(VORSTELLUNG_ID)).extracting(Reservierung::getId)
                .containsExactly(gueltig.getId());
        assertThat(adapter.findeZuVorstellung(ANDERE_ID)).extracting(Reservierung::getId)
                .containsExactly(andere.getId());
        // Der Platz selbst ist auch wieder frei
        legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(1, 1));
        assertThat(adapter.findeZuVorstellung(VORSTELLUNG_ID)).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = "0421 12345")
    @NullSource
    void speichertBuchungUndLaesstPlaetzeUnberuehrt(String telefonnummer) {
        Reservierung reservierung = legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 7), new Sitzplatz(3, 8));

        buche(reservierung, Optional.ofNullable(telefonnummer));

        assertThat(adapter.findeMitSperre(reservierung.getId())).get()
                .usingRecursiveComparison().isEqualTo(reservierung);
        entityManager.clear();
        assertThat(adapter.finde(reservierung.getId())).get()
                .usingRecursiveComparison().isEqualTo(reservierung);
    }

    @Test
    void laedtReservierungSamtPlaetzenOhneOffeneTransaktion() {
        Reservierung reservierung = legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 7), new Sitzplatz(3, 8));

        // Eine Abfrage für alles: Nachladen scheitert ohne Transaktion
        assertThat(repository.finde(reservierung.getId().wert())).get()
                .satisfies(entity -> assertThat(Hibernate.isInitialized(entity.getPlaetze())).isTrue());
    }

    @Test
    void loeschtNurDieEineReservierungSamtPlaetzen() {
        Reservierung freizugeben = legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 7), new Sitzplatz(3, 8));
        Reservierung andere = legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(4, 1));

        adapter.loesche(freizugeben.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.findeZuVorstellung(VORSTELLUNG_ID))
                .extracting(Reservierung::getId).containsExactly(andere.getId());
        assertThat(entityManager.getEntityManager()
                .createNativeQuery("select platz from reservierung_platz").getResultList()).hasSize(1);
    }

    @Test
    void findetUnbekannteReservierungNicht() {
        assertThat(adapter.finde(new ReservierungId(UUID.randomUUID()))).isEmpty();
        assertThat(adapter.findeMitSperre(new ReservierungId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void behaeltGebuchteAuchNachDemEnde() {
        Reservierung gebucht = legeAn(VORSTELLUNG_ID, JETZT.minusSeconds(300), new Sitzplatz(1, 1));
        buche(gebucht, Optional.empty());

        adapter.entferneAbgelaufene(VORSTELLUNG_ID, JETZT);

        assertThat(adapter.findeZuVorstellung(VORSTELLUNG_ID)).singleElement()
                .extracting(Reservierung::getPlaetze).isEqualTo(gebucht.getPlaetze());
    }

    @Test
    void meldetVergebenenPlatz() {
        legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 7));

        assertThatExceptionOfType(PlatzBereitsVergeben.class)
                .isThrownBy(() -> legeAn(VORSTELLUNG_ID, JETZT, new Sitzplatz(3, 6), new Sitzplatz(3, 7)))
                .withCauseInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void reichtAndereVerletzungenWeiter() {
        ReservierungJpaRepository repository = mock(ReservierungJpaRepository.class);
        DataIntegrityViolationException andere = new DataIntegrityViolationException("pk_reservierung");
        when(repository.saveAndFlush(any())).thenThrow(andere);

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> new ReservierungPersistenceAdapter(repository, new ReservierungPersistenceMapperImpl())
                        .legeAn(reservierung(VORSTELLUNG_ID, JETZT, new Sitzplatz(1, 1))))
                .isSameAs(andere);
    }

    private void buche(Reservierung reservierung, Optional<String> telefonnummer) {
        reservierung.buche(new Buchungsangaben(
                new Gast("Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", telefonnummer),
                new Zustimmungen(true, true, false)), JETZT.minusSeconds(1));
        adapter.speichere(reservierung);
        entityManager.flush();
        entityManager.clear();
    }

    private Reservierung legeAn(VorstellungId id, Instant jetzt, Sitzplatz... plaetze) {
        Reservierung reservierung = reservierung(id, jetzt, plaetze);
        adapter.legeAn(reservierung);
        entityManager.clear();
        return reservierung;
    }

    private Reservierung reservierung(VorstellungId id, Instant jetzt, Sitzplatz... plaetze) {
        return Reservierung.anlegen(ZugriffsToken.neu().hash(), id, BEGINN, Set.of(plaetze), jetzt);
    }
}
