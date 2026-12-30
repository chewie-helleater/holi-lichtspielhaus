package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReservierungTest {

    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");
    private static final Instant ENDE = Instant.parse("2027-01-15T18:05:00Z");
    private static final LocalDate GEBURTSDATUM = LocalDate.of(1990, 5, 17);
    private static final LocalDate ZUKUNFT = LocalDate.of(2100, 1, 1);
    private static final VorstellungId VORSTELLUNG_ID = new VorstellungId(UUID.randomUUID());
    private static final TokenHash HASH = ZugriffsToken.neu().hash();
    private static final Set<Sitzplatz> PLAETZE =
            Set.of(new Sitzplatz(3, 8), new Sitzplatz(3, 7), new Sitzplatz(1, 20));

    @Test
    void neueReservierungHaeltAlleAngabenUndSortiertDiePlaetze() {
        Reservierung reservierung = Reservierung.anlegen(HASH, VORSTELLUNG_ID, BEGINN, PLAETZE, JETZT);

        assertThat(reservierung.getId()).isNotNull();
        assertThat(reservierung.getTokenHash()).isEqualTo(HASH);
        assertThat(reservierung.getVorstellungId()).isEqualTo(VORSTELLUNG_ID);
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);
        assertThat(reservierung.getGueltigBis()).isEqualTo(ENDE);
        assertThat(reservierung.getPlaetze())
                .containsExactly(new Sitzplatz(1, 20), new Sitzplatz(3, 7), new Sitzplatz(3, 8));
    }

    @Test
    void jedeReservierungHatEineEigeneId() {
        assertThat(anlegen(JETZT).getId()).isNotEqualTo(anlegen(JETZT).getId());
    }

    @Test
    void kuerztDasEndeAufMillisekunden() {
        assertThat(anlegen(JETZT.plusNanos(1_999_999)).getGueltigBis()).isEqualTo(ENDE.plusMillis(1));
    }

    @Test
    void giltBisKurzVorDemEnde() {
        Reservierung reservierung = anlegen(JETZT);

        assertThat(reservierung.istGueltig(ENDE.minusMillis(1))).isTrue();
        assertThat(reservierung.istGueltig(ENDE)).isFalse();
    }

    @Test
    void nenntDieRestdauerSolangeSieGilt() {
        Reservierung reservierung = anlegen(JETZT);

        assertThat(reservierung.restdauer(ENDE.minusSeconds(61))).contains(Duration.ofSeconds(61));
        assertThatExceptionOfType(ReservierungAbgelaufen.class).isThrownBy(() -> reservierung.restdauer(ENDE));
    }

    @Test
    void lehntBegonneneVorstellungAb() {
        assertThatExceptionOfType(VorstellungBegonnen.class).isThrownBy(() -> anlegen(BEGINN));
        assertThatExceptionOfType(VorstellungBegonnen.class).isThrownBy(() -> anlegen(BEGINN.plusMillis(1)));
        assertThat(anlegen(BEGINN.minusMillis(1))).isNotNull();
    }

    @Test
    void lehntReservierungOhnePlatzAb() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Reservierung.anlegen(HASH, VORSTELLUNG_ID, BEGINN, Set.of(), JETZT))
                .withMessage("Eine Reservierung braucht mindestens einen Platz");
    }

    @Test
    void buchtMitDenAngabenUndLaeuftNichtMehrAb() {
        Reservierung reservierung = anlegen(JETZT);
        assertThat(reservierung.getBuchungsangaben()).isEmpty();

        reservierung.buche(angaben(GEBURTSDATUM), ENDE.minusMillis(1));

        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
        assertThat(reservierung.getBuchungsangaben()).contains(angaben(GEBURTSDATUM));
        assertThat(reservierung.restdauer(ENDE)).isEmpty();
        assertThat(reservierung.istGueltig(ENDE.plusSeconds(1))).isTrue();
    }

    @Test
    void lehntBuchungNachDemEndeAb() {
        Reservierung reservierung = anlegen(JETZT);

        assertThatExceptionOfType(ReservierungAbgelaufen.class)
                .isThrownBy(() -> reservierung.buche(angaben(ZUKUNFT), ENDE));
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);
    }

    @Test
    void meldetZweiteBuchungAuchNachDemEndeAlsGebucht() {
        Reservierung reservierung = anlegen(JETZT);
        reservierung.buche(angaben(GEBURTSDATUM), JETZT);

        assertThatExceptionOfType(BereitsGebucht.class)
                .isThrownBy(() -> reservierung.buche(angaben(ZUKUNFT), ENDE));
    }

    @Test
    void geburtsdatumMussInDerOrtszeitDesKinosVergangenSein() {
        // In Berlin ist schon der 16. Januar, in UTC noch der 15.
        Instant nachMitternacht = Instant.parse("2027-01-15T23:30:00Z");
        Reservierung reservierung = Reservierung.anlegen(
                HASH, VORSTELLUNG_ID, nachMitternacht.plusSeconds(3600), PLAETZE, nachMitternacht);

        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> reservierung.buche(angaben(LocalDate.of(2027, 1, 16)), nachMitternacht))
                .withMessage("Das Geburtsdatum muss in der Vergangenheit liegen");
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);

        reservierung.buche(angaben(LocalDate.of(2027, 1, 15)), nachMitternacht);
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1899-12-31", "0190-05-17", "-5000-01-01"})
    void lehntUnplausiblesGeburtsdatumOhneDenWertAb(LocalDate geburtsdatum) {
        Reservierung reservierung = anlegen(JETZT);

        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> reservierung.buche(angaben(geburtsdatum), JETZT))
                .withMessage("Das Geburtsdatum darf nicht vor 1900 liegen");
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);
    }

    @Test
    void erlaubtGeburtsdatumAb1900() {
        Reservierung reservierung = anlegen(JETZT);

        reservierung.buche(angaben(LocalDate.of(1900, 1, 1)), JETZT);

        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
    }

    /** Strengere Regeln für neue Buchungen dürfen gespeicherte nicht unlesbar machen. */
    @Test
    void stelltAeltereBuchungMitUnplausiblemGeburtsdatumWiederHer() {
        Reservierung reservierung = Reservierung.wiederherstellen(new ReservierungId(UUID.randomUUID()), HASH,
                VORSTELLUNG_ID, PLAETZE, ENDE, Optional.of(angaben(LocalDate.of(190, 5, 17))));

        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
    }

    @Test
    void laesstSichVorDemBuchenFreigebenDanachNicht() {
        Reservierung reservierung = anlegen(JETZT);
        assertThatNoException().isThrownBy(reservierung::pruefeFreigabe);

        reservierung.buche(angaben(GEBURTSDATUM), JETZT);

        assertThatExceptionOfType(BereitsGebucht.class).isThrownBy(reservierung::pruefeFreigabe);
    }

    @Test
    void erlaubtZugriffNurMitDemRichtigenToken() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), VORSTELLUNG_ID, BEGINN, PLAETZE, JETZT);

        assertThatNoException().isThrownBy(() -> reservierung.pruefeZugriff(token));
        assertThatExceptionOfType(ReservierungNichtGefunden.class)
                .isThrownBy(() -> reservierung.pruefeZugriff(ZugriffsToken.neu()))
                .withMessage(new ReservierungNichtGefunden().getMessage());
    }

    private Buchungsangaben angaben(LocalDate geburtsdatum) {
        return new Buchungsangaben(
                new Gast("Erika Beispiel", geburtsdatum, "erika@example.org", Optional.empty()),
                new Zustimmungen(true, true, false));
    }

    private Reservierung anlegen(Instant jetzt) {
        return Reservierung.anlegen(HASH, VORSTELLUNG_ID, BEGINN, PLAETZE, jetzt);
    }
}
