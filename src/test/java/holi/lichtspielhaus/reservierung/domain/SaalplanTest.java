package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SaalplanTest {

    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Sitzplatz ERSTER = new Sitzplatz(1, 1);
    private static final Sitzplatz ZWEITER = new Sitzplatz(1, 2);
    private static final Sitzplatz DRITTER = new Sitzplatz(1, 3);

    @Test
    void ohneReservierungenSindAlle200PlaetzeFreiUndSortiert() {
        Saalplan saalplan = Saalplan.aus(List.of(), JETZT);

        assertThat(saalplan.belegungen()).hasSize(200)
                .allSatisfy(belegung -> assertThat(belegung.status()).isEqualTo(PlatzStatus.FREI));
        assertThat(saalplan.belegungen()).extracting(Platzbelegung::sitzplatz).doesNotHaveDuplicates().isSorted();
    }

    @Test
    void zeigtNurGueltigeReservierungen() {
        Saalplan saalplan = Saalplan.aus(
                List.of(bis(JETZT.plusMillis(1), ERSTER, ZWEITER), bis(JETZT, DRITTER)), JETZT);

        assertThat(saalplan.belegungen()).hasSize(200).startsWith(
                new Platzbelegung(ERSTER, PlatzStatus.RESERVIERT),
                new Platzbelegung(ZWEITER, PlatzStatus.RESERVIERT),
                new Platzbelegung(DRITTER, PlatzStatus.FREI));
    }

    @Test
    void zeigtGebuchteAuchNachDemEnde() {
        Reservierung gebucht = bis(JETZT.plusMillis(1), ERSTER);
        gebucht.buche(new Buchungsangaben(
                new Gast("Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", Optional.empty()),
                new Zustimmungen(true, true, false)), JETZT);

        Saalplan saalplan = Saalplan.aus(List.of(gebucht), JETZT.plusSeconds(1));

        assertThat(saalplan.belegungen()).startsWith(
                new Platzbelegung(ERSTER, PlatzStatus.GEBUCHT), new Platzbelegung(ZWEITER, PlatzStatus.FREI));
        assertThatExceptionOfType(PlatzBereitsVergeben.class).isThrownBy(() -> saalplan.pruefeFrei(Set.of(ERSTER)));
    }

    @Test
    void lehntWunschAbSobaldEinPlatzVergebenIst() {
        Saalplan saalplan = Saalplan.aus(List.of(bis(JETZT.plusMillis(1), ZWEITER)), JETZT);

        assertThatExceptionOfType(PlatzBereitsVergeben.class)
                .isThrownBy(() -> saalplan.pruefeFrei(Set.of(ERSTER, ZWEITER)));
        assertThatNoException().isThrownBy(() -> saalplan.pruefeFrei(Set.of(ERSTER, DRITTER)));
    }

    private Reservierung bis(Instant gueltigBis, Sitzplatz... plaetze) {
        return Reservierung.wiederherstellen(new ReservierungId(UUID.randomUUID()), ZugriffsToken.neu().hash(),
                new VorstellungId(UUID.randomUUID()), Set.of(plaetze), gueltigBis, Optional.empty());
    }
}
