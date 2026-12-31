package holi.lichtspielhaus.programm.infrastructure.persistence;

import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface VorstellungPersistenceMapper {

    List<Vorstellung> zuDomain(List<VorstellungJpaEntity> entities);

    Vorstellung zuDomain(VorstellungJpaEntity entity);

    List<VorstellungJpaEntity> zuEntities(List<Vorstellung> vorstellungen);

    @Mapping(target = "id", source = "id.wert")
    @Mapping(target = "filmId", source = "filmId.wert")
    VorstellungJpaEntity zuEntity(Vorstellung vorstellung);

    default VorstellungId zuVorstellungId(UUID wert) {
        return new VorstellungId(wert);
    }

    default FilmId zuFilmId(UUID wert) {
        return new FilmId(wert);
    }
}
