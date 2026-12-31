package holi.lichtspielhaus.programm.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({VorstellungPersistenceAdapter.class, VorstellungPersistenceMapperImpl.class})
class VorstellungPersistenceAdapterTest {

    private static final FilmId FILM_ID = new FilmId(UUID.fromString("3f0c2a54-6b1e-4d57-9a70-1d2f8c4e5b01"));
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");

    @Autowired
    private VorstellungPersistenceAdapter adapter;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void speichertUndLiestAlleAngaben() {
        Vorstellung vorstellung = Vorstellung.planen(FILM_ID, BEGINN);

        speichere(vorstellung);

        assertThat(adapter.finde(vorstellung.getId())).get()
                .usingRecursiveComparison().isEqualTo(vorstellung);
    }

    @Test
    void findetUnbekannteVorstellungNicht() {
        assertThat(adapter.finde(new VorstellungId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void findetVorstellungenAbDemZeitpunkt() {
        Vorstellung vorher = Vorstellung.planen(FILM_ID, BEGINN.minusSeconds(1));
        Vorstellung genauDann = Vorstellung.planen(FILM_ID, BEGINN);
        Vorstellung danach = Vorstellung.planen(FILM_ID, BEGINN.plusSeconds(1));

        speichere(vorher, genauDann, danach);

        assertThat(adapter.findeAb(BEGINN)).extracting(Vorstellung::getId)
                .containsExactlyInAnyOrder(genauDann.getId(), danach.getId());
    }

    private void speichere(Vorstellung... vorstellungen) {
        adapter.speichere(List.of(vorstellungen));
        entityManager.flush();
        entityManager.clear();
    }
}
