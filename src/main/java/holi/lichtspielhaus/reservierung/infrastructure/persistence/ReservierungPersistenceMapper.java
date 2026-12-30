package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.TokenHash;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface ReservierungPersistenceMapper {

    List<Reservierung> zuDomain(List<ReservierungJpaEntity> entities);

    default Reservierung zuDomain(ReservierungJpaEntity entity) {
        return Reservierung.wiederherstellen(
                new ReservierungId(entity.getId()),
                new TokenHash(entity.getTokenHash()),
                new VorstellungId(entity.getVorstellungId()),
                zuSitzplaetzen(entity.getPlaetze()),
                entity.getGueltigBis());
    }

    Set<Sitzplatz> zuSitzplaetzen(List<BelegterPlatz> plaetze);

    @Mapping(target = "id", source = "id.wert")
    @Mapping(target = "vorstellungId", source = "vorstellungId.wert")
    @Mapping(target = "tokenHash", source = "tokenHash.wert")
    @Mapping(target = "plaetze", source = "reservierung")
    ReservierungJpaEntity zuEntity(Reservierung reservierung);

    default List<BelegterPlatz> zuBelegtenPlaetzen(Reservierung reservierung) {
        return reservierung.getPlaetze().stream()
                .map(platz -> new BelegterPlatz(
                        reservierung.getVorstellungId().wert(), platz.reihe(), platz.platz()))
                .toList();
    }
}
