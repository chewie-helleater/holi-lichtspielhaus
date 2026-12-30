package holi.lichtspielhaus.programm.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/** Prüft zugleich die Filme aus dem Liquibase-Changeset. */
@DataJpaTest
@Import({FilmPersistenceAdapter.class, FilmPersistenceMapperImpl.class})
class FilmPersistenceAdapterTest {

    @Autowired
    private FilmPersistenceAdapter adapter;

    @Test
    void findetAlleFilmeNachTitelSortiert() {
        assertThat(adapter.findeAlle()).extracting(Film::getTitel)
                .containsExactly("Der letzte Vorhang", "Die Nacht der Leuchttürme", "Kaffee auf dem Mond");
    }

    @Test
    void findetFilmNachId() {
        FilmId id = new FilmId(UUID.fromString("3f0c2a54-6b1e-4d57-9a70-1d2f8c4e5b02"));

        assertThat(adapter.finde(id)).hasValueSatisfying(film -> {
            assertThat(film.getId()).isEqualTo(id);
            assertThat(film.getTitel()).isEqualTo("Kaffee auf dem Mond");
        });
    }

    @Test
    void findetUnbekanntenFilmNicht() {
        assertThat(adapter.finde(new FilmId(UUID.randomUUID()))).isEmpty();
    }
}
