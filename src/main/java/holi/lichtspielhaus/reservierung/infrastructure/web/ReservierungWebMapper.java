package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.application.NeueReservierung;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface ReservierungWebMapper {

    Set<Sitzplatz> zuSitzplaetzen(
            Set<holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz> plaetze);

    @Mapping(target = "reservierungId", source = "reservierung.id.wert")
    @Mapping(target = "token", source = "token.wert")
    @Mapping(target = "gueltigBis", source = "reservierung.gueltigBis")
    @Mapping(target = "restSekunden", source = "restdauer")
    @Mapping(target = "plaetze", source = "reservierung.plaetze")
    holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.NeueReservierung zuAntwort(
            NeueReservierung neueReservierung);

    default OffsetDateTime zuUtc(Instant zeitpunkt) {
        return zeitpunkt.atOffset(ZoneOffset.UTC);
    }

    default Integer zuGanzenSekunden(Duration dauer) {
        return Math.toIntExact(dauer.toSeconds());
    }
}
