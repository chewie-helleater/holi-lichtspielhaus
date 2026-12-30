package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReservierungTest {

    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");
    private static final Instant ENDE = Instant.parse("2027-01-15T18:05:00Z");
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

    private Reservierung anlegen(Instant jetzt) {
        return Reservierung.anlegen(HASH, VORSTELLUNG_ID, BEGINN, PLAETZE, jetzt);
    }
}
