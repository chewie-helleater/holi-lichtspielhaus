package holi.lichtspielhaus.reservierung.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import lombok.Getter;
import org.jmolecules.ddd.types.AggregateRoot;

/** Reserviert Plätze einer Vorstellung für fünf Minuten. Mit den Angaben des Gastes wird daraus eine Buchung. */
@Getter
public final class Reservierung implements AggregateRoot<Reservierung, ReservierungId> {

    private static final Duration DAUER = Duration.ofMinutes(5);
    private static final LocalDate FRUEHESTES_GEBURTSDATUM = LocalDate.of(1900, 1, 1);
    private static final ZoneId ORTSZEIT = ZoneId.of("Europe/Berlin");

    private final ReservierungId id;
    private final TokenHash tokenHash;
    private final VorstellungId vorstellungId;
    private final SortedSet<Sitzplatz> plaetze;
    private final Instant gueltigBis;
    /** Fehlt, solange nur reserviert ist. */
    private Buchungsangaben buchungsangaben;

    private Reservierung(ReservierungId id, TokenHash tokenHash, VorstellungId vorstellungId, Set<Sitzplatz> plaetze,
            Instant gueltigBis) {
        if (plaetze.isEmpty()) {
            throw new IllegalArgumentException("Eine Reservierung braucht mindestens einen Platz");
        }
        this.id = Objects.requireNonNull(id, "id");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
        this.vorstellungId = Objects.requireNonNull(vorstellungId, "vorstellungId");
        this.plaetze = Collections.unmodifiableSortedSet(new TreeSet<>(plaetze));
        this.gueltigBis = Objects.requireNonNull(gueltigBis, "gueltigBis");
    }

    /** Neue Reservierung ab jetzt; nur möglich, solange die Vorstellung noch nicht begonnen hat. */
    public static Reservierung anlegen(TokenHash tokenHash, VorstellungId vorstellungId, Instant beginn,
            Set<Sitzplatz> plaetze, Instant jetzt) {
        if (!jetzt.isBefore(beginn)) {
            throw new VorstellungBegonnen();
        }
        // Die Datenbank speichert nur Mikrosekunden; gekürzt bleibt der Wert nach dem Laden gleich
        Instant gueltigBis = jetzt.truncatedTo(ChronoUnit.MILLIS).plus(DAUER);
        return new Reservierung(
                new ReservierungId(UUID.randomUUID()), tokenHash, vorstellungId, plaetze, gueltigBis);
    }

    /** Nur für die Persistenz. */
    public static Reservierung wiederherstellen(ReservierungId id, TokenHash tokenHash, VorstellungId vorstellungId,
            Set<Sitzplatz> plaetze, Instant gueltigBis, Optional<Buchungsangaben> buchungsangaben) {
        Reservierung reservierung = new Reservierung(id, tokenHash, vorstellungId, plaetze, gueltigBis);
        reservierung.buchungsangaben = buchungsangaben.orElse(null);
        return reservierung;
    }

    /** Bricht mit {@link ReservierungNichtGefunden} ab, wenn das Token nicht zur Reservierung gehört. */
    public void pruefeZugriff(ZugriffsToken token) {
        if (!tokenHash.gleicht(token.hash())) {
            throw new ReservierungNichtGefunden();
        }
    }

    /** Bricht mit {@link BereitsGebucht} ab. Eine abgelaufene Reservierung darf freigegeben werden. */
    public void pruefeFreigabe() {
        pruefeNichtGebucht();
    }

    /** Danach läuft die Reservierung nicht mehr ab. */
    public void buche(Buchungsangaben angaben, Instant jetzt) {
        pruefeNichtGebucht();
        if (!istGueltig(jetzt)) {
            throw new ReservierungAbgelaufen();
        }
        if (!angaben.gast().geburtsdatum().isBefore(LocalDate.ofInstant(jetzt, ORTSZEIT))) {
            throw new AngabenUngueltig("Das Geburtsdatum muss in der Vergangenheit liegen");
        }
        // Fängt Tippfehler im Jahr ab und Werte, die PostgreSQL ablehnt und dabei ins Log schreibt
        if (angaben.gast().geburtsdatum().isBefore(FRUEHESTES_GEBURTSDATUM)) {
            throw new AngabenUngueltig("Das Geburtsdatum darf nicht vor 1900 liegen");
        }
        buchungsangaben = angaben;
    }

    public Optional<Buchungsangaben> getBuchungsangaben() {
        return Optional.ofNullable(buchungsangaben);
    }

    public boolean istGueltig(Instant jetzt) {
        return getStatus() == ReservierungStatus.GEBUCHT || jetzt.isBefore(gueltigBis);
    }

    /** Leer, wenn gebucht ist. Bricht mit {@link ReservierungAbgelaufen} ab, wenn die Zeit um ist. */
    public Optional<Duration> restdauer(Instant jetzt) {
        if (!istGueltig(jetzt)) {
            throw new ReservierungAbgelaufen();
        }
        return getStatus() == ReservierungStatus.GEBUCHT
                ? Optional.empty()
                : Optional.of(Duration.between(jetzt, gueltigBis));
    }

    public ReservierungStatus getStatus() {
        return buchungsangaben == null ? ReservierungStatus.RESERVIERT : ReservierungStatus.GEBUCHT;
    }

    private void pruefeNichtGebucht() {
        if (getStatus() == ReservierungStatus.GEBUCHT) {
            throw new BereitsGebucht();
        }
    }
}
