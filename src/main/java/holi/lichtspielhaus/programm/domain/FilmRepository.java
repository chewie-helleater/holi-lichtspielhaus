package holi.lichtspielhaus.programm.domain;

import java.util.List;
import java.util.Optional;
import org.jmolecules.ddd.types.Repository;

public interface FilmRepository extends Repository<Film, FilmId> {

    /** Nach Titel sortiert. */
    List<Film> findeAlle();

    Optional<Film> finde(FilmId id);
}
