package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class BuchungsangabenTest {

    private static final LocalDate GEBURTSDATUM = LocalDate.of(1990, 5, 17);

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "Erika\u0000"})
    void lehntUngueltigenNamenAb(String name) {
        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> new Gast(name, GEBURTSDATUM, "erika@example.org", Optional.empty()))
                .withMessage("Der Name fehlt oder ist ungültig");
    }

    @Test
    void lehntLeereEmailAb() {
        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> new Gast("Erika Beispiel", GEBURTSDATUM, " ", Optional.empty()))
                .withMessage("Die E-Mail-Adresse fehlt");
    }

    @ParameterizedTest
    @CsvSource({"false, true", "true, false"})
    void verlangtAgbUndDatenschutz(boolean agb, boolean datenschutz) {
        assertThatExceptionOfType(AngabenUngueltig.class)
                .isThrownBy(() -> new Zustimmungen(agb, datenschutz, true))
                .withMessage("AGB und Datenschutz müssen akzeptiert sein");
    }

    @Test
    void zeigtKeinePersoenlichenDatenAn() {
        Gast gast = new Gast("Erika Beispiel", GEBURTSDATUM, "erika@example.org", Optional.of("0421 12345"));

        assertThat(gast).hasToString("Gast[vertraulich]");
        assertThat(new Buchungsangaben(gast, new Zustimmungen(true, true, false)).toString())
                .contains("Gast[vertraulich]").doesNotContain("Erika", "1990", "erika", "0421");
    }
}
