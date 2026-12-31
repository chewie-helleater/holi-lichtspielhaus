package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.domain.AngabenUngueltig;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Ergänzt die generierte Prüfung: Die lässt {@code null} in der Liste der Plätze durch. */
@Component
class PlatzangabenPruefung {

    void pruefe(Set<Sitzplatz> plaetze) {
        if (plaetze.stream().anyMatch(Objects::isNull)) {
            throw new AngabenUngueltig("Die Angabe zum Platz fehlt");
        }
    }
}
