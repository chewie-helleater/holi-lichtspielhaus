package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

/** Enthält die Vorstellung noch einmal, damit die Datenbank je Vorstellung und Platz nur eine Zeile zulassen kann. */
@Embeddable
record BelegterPlatz(UUID vorstellungId, int reihe, int platz) {
}
