package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.application.NeueReservierung;
import holi.lichtspielhaus.reservierung.application.ReservierungAnsicht;
import holi.lichtspielhaus.reservierung.domain.AngabenUngueltig;
import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Gast;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.Zustimmungen;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Buchung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.BuchungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Reservierungsstand;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.mapstruct.BeforeMapping;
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

    @Mapping(target = "gast", source = "anfrage")
    @Mapping(target = "zustimmungen", source = "anfrage")
    Buchungsangaben zuAngaben(BuchungAnfrage anfrage);

    Gast zuGast(BuchungAnfrage anfrage);

    @Mapping(target = "agb", source = "agbAkzeptiert")
    @Mapping(target = "datenschutz", source = "datenschutzAkzeptiert")
    Zustimmungen zuZustimmungen(BuchungAnfrage anfrage);

    @Mapping(target = "vorstellung.id", source = "vorstellung.id.wert")
    @Mapping(target = "plaetze", source = "reservierung.plaetze")
    Buchung zuBuchung(ReservierungAnsicht ansicht);

    @Mapping(target = "status", source = "reservierung.status")
    @Mapping(target = "vorstellung.id", source = "vorstellung.id.wert")
    @Mapping(target = "plaetze", source = "reservierung.plaetze")
    @Mapping(target = "restSekunden", source = "restdauer")
    Reservierungsstand zuStand(ReservierungAnsicht ansicht);

    /** Die generierte Prüfung lässt {@code null} in der Liste durch. */
    @BeforeMapping
    default void pruefePlaetze(
            Set<holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz> plaetze) {
        if (plaetze.stream().anyMatch(Objects::isNull)) {
            throw new AngabenUngueltig("Die Angabe zum Platz fehlt");
        }
    }

    default Optional<String> zuOptional(String wert) {
        return Optional.ofNullable(wert);
    }

    default OffsetDateTime zuUtc(Instant zeitpunkt) {
        return zeitpunkt.atOffset(ZoneOffset.UTC);
    }

    default Integer zuGanzenSekunden(Duration dauer) {
        return Math.toIntExact(dauer.toSeconds());
    }

    default Integer zuGanzenSekunden(Optional<Duration> dauer) {
        return dauer.map(this::zuGanzenSekunden).orElse(null);
    }
}
