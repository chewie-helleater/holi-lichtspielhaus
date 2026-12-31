package holi.lichtspielhaus.reservierung.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import holi.lichtspielhaus.reservierung.domain.AngabenUngueltig;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Sitzplatz;
import java.util.Collections;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlatzangabenPruefungTest {

    private final PlatzangabenPruefung pruefung = new PlatzangabenPruefung();

    @Test
    void lehntFehlendenPlatzAb() {
        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> pruefung.pruefe(Collections.singleton(null)))
                .withMessage("Die Angabe zum Platz fehlt");
    }

    @Test
    void erlaubtVollstaendigePlaetze() {
        assertThatNoException().isThrownBy(() -> pruefung.pruefe(Set.of(new Sitzplatz(3, 7))));
    }
}
