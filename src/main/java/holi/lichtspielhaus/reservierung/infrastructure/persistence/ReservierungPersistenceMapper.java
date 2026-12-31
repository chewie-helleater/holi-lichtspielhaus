package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Gast;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.ReservierungStatus;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.TokenHash;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.Zustimmungen;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
interface ReservierungPersistenceMapper {

    List<Reservierung> zuDomain(List<ReservierungJpaEntity> entities);

    default Reservierung zuDomain(ReservierungJpaEntity entity) {
        return Reservierung.wiederherstellen(
                new ReservierungId(entity.getId()),
                new TokenHash(entity.getTokenHash()),
                new VorstellungId(entity.getVorstellungId()),
                zuSitzplaetzen(entity.getPlaetze()),
                entity.getGueltigBis(),
                zuBuchungsangaben(entity));
    }

    default Optional<Buchungsangaben> zuBuchungsangaben(ReservierungJpaEntity entity) {
        if (entity.getStatus() == ReservierungStatus.RESERVIERT) {
            return Optional.empty();
        }
        return Optional.of(new Buchungsangaben(zuGast(entity), zuZustimmungen(entity)));
    }

    Gast zuGast(ReservierungJpaEntity entity);

    Zustimmungen zuZustimmungen(ReservierungJpaEntity entity);

    Set<Sitzplatz> zuSitzplaetzen(List<BelegterPlatz> plaetze);

    /** Neue Reservierungen haben noch keine Buchungsangaben. */
    @Mapping(target = "id", source = "id.wert")
    @Mapping(target = "vorstellungId", source = "vorstellungId.wert")
    @Mapping(target = "tokenHash", source = "tokenHash.wert")
    @Mapping(target = "plaetze", source = "reservierung")
    @Mapping(target = "name", ignore = true)
    @Mapping(target = "geburtsdatum", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "telefonnummer", ignore = true)
    @Mapping(target = "agb", ignore = true)
    @Mapping(target = "datenschutz", ignore = true)
    @Mapping(target = "newsletter", ignore = true)
    ReservierungJpaEntity zuEntity(Reservierung reservierung);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "status", constant = "GEBUCHT")
    @Mapping(target = "name", source = "gast.name")
    @Mapping(target = "geburtsdatum", source = "gast.geburtsdatum")
    @Mapping(target = "email", source = "gast.email")
    @Mapping(target = "telefonnummer", source = "gast.telefonnummer")
    @Mapping(target = "agb", source = "zustimmungen.agb")
    @Mapping(target = "datenschutz", source = "zustimmungen.datenschutz")
    @Mapping(target = "newsletter", source = "zustimmungen.newsletter")
    void uebernimmBuchung(Buchungsangaben angaben, @MappingTarget ReservierungJpaEntity entity);

    default Optional<String> zuOptional(String wert) {
        return Optional.ofNullable(wert);
    }

    default String zuText(Optional<String> wert) {
        return wert.orElse(null);
    }

    default List<BelegterPlatz> zuBelegtenPlaetzen(Reservierung reservierung) {
        return reservierung.getPlaetze().stream()
                .map(platz -> new BelegterPlatz(
                        reservierung.getVorstellungId().wert(), platz.reihe(), platz.platz()))
                .toList();
    }
}
