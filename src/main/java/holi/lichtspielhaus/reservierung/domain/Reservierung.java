package holi.lichtspielhaus.reservierung.domain;

import java.time.Duration;
import java.time.Instant;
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

/** Reserviert Plätze einer Vorstellung für fünf Minuten. */
@Getter
public final class Reservierung implements AggregateRoot<Reservierung, ReservierungId> {

    private static final Duration DAUER = Duration.ofMinutes(5);

    private final ReservierungId id;
    private final TokenHash tokenHash;
    private final VorstellungId vorstellungId;
    private final SortedSet<Sitzplatz> plaetze;
    private final Instant gueltigBis;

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
            Set<Sitzplatz> plaetze, Instant gueltigBis) {
        return new Reservierung(id, tokenHash, vorstellungId, plaetze, gueltigBis);
    }

    public boolean istGueltig(Instant jetzt) {
        return jetzt.isBefore(gueltigBis);
    }

    /** Bricht mit {@link ReservierungAbgelaufen} ab, wenn die Zeit um ist. */
    public Optional<Duration> restdauer(Instant jetzt) {
        if (!istGueltig(jetzt)) {
            throw new ReservierungAbgelaufen();
        }
        return Optional.of(Duration.between(jetzt, gueltigBis));
    }

    public ReservierungStatus getStatus() {
        return ReservierungStatus.RESERVIERT;
    }
}
