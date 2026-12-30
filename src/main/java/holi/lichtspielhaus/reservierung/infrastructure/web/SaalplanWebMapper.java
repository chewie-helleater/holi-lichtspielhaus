package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.domain.Platzbelegung;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface SaalplanWebMapper {

    @Mapping(target = "plaetze", source = "belegungen")
    holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Saalplan zuSaalplan(Saalplan saalplan);

    @Mapping(target = "reihe", source = "sitzplatz.reihe")
    @Mapping(target = "platz", source = "sitzplatz.platz")
    holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Platzbelegung zuPlatzbelegung(
            Platzbelegung belegung);
}
