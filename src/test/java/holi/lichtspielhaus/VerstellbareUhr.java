package holi.lichtspielhaus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/** Uhr für Tests, die nur auf Anweisung weiterläuft. Mit {@code withZone} erzeugte Uhren gehen mit. */
public class VerstellbareUhr extends Clock {

    private final AtomicReference<Instant> jetzt;
    private final ZoneId zone;

    public VerstellbareUhr(Instant start) {
        this(new AtomicReference<>(start), ZoneOffset.UTC);
    }

    private VerstellbareUhr(AtomicReference<Instant> jetzt, ZoneId zone) {
        this.jetzt = jetzt;
        this.zone = zone;
    }

    public void stelle(Instant zeitpunkt) {
        jetzt.set(zeitpunkt);
    }

    public void vor(Duration dauer) {
        jetzt.updateAndGet(zeitpunkt -> zeitpunkt.plus(dauer));
    }

    @Override
    public Instant instant() {
        return jetzt.get();
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId andereZone) {
        return new VerstellbareUhr(jetzt, andereZone);
    }
}
