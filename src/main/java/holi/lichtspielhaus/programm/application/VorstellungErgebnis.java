package holi.lichtspielhaus.programm.application;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public record VorstellungErgebnis(UUID id, String filmTitel, Instant beginn) {
}
