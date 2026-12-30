package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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

    @Test
    void behaeltGebuchteAuchNachDemEnde() {
        Reservierung gebucht = legeAn(VORSTELLUNG_ID, JETZT.minusSeconds(300), new Sitzplatz(1, 1));
        entityManager.getEntityManager().createNativeQuery("update reservierung set status = 'GEBUCHT'")
                .executeUpdate();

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
