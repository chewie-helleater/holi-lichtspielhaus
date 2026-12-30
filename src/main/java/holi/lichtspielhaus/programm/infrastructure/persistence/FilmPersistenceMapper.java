package holi.lichtspielhaus.programm.infrastructure.persistence;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;

@Mapper
interface FilmPersistenceMapper {

    List<Film> zuDomain(List<FilmJpaEntity> entities);

    Film zuDomain(FilmJpaEntity entity);

    default FilmId zuFilmId(UUID wert) {
        return new FilmId(wert);
    }
}
