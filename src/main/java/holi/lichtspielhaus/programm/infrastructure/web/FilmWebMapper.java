package holi.lichtspielhaus.programm.infrastructure.web;

import holi.lichtspielhaus.programm.domain.Programm;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface FilmWebMapper {

    List<Film> zuFilmen(List<Programm.Eintrag> eintraege);

    @Mapping(target = "id", source = "film.id.wert")
    @Mapping(target = "titel", source = "film.titel")
    Film zuFilm(Programm.Eintrag eintrag);

    @Mapping(target = "id", source = "id.wert")
    holi.lichtspielhaus.programm.infrastructure.web.generated.model.Vorstellung zuVorstellung(Vorstellung vorstellung);

    default OffsetDateTime zuUtc(Instant zeitpunkt) {
        return zeitpunkt.atOffset(ZoneOffset.UTC);
    }
}
