package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface VorstellungErgebnisMapper {

    @Mapping(target = "id", source = "vorstellung.id.wert")
    @Mapping(target = "filmTitel", source = "film.titel")
    VorstellungErgebnis zuErgebnis(Vorstellung vorstellung, Film film);
}
