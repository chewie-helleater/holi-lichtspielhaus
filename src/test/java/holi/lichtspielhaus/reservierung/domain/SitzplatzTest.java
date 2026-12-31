package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SitzplatzTest {

    @ParameterizedTest
    @CsvSource({"1, 1", "10, 20"})
    void nimmtPlaetzeAmRandAn(int reihe, int platz) {
        Sitzplatz sitzplatz = new Sitzplatz(reihe, platz);

        assertThat(sitzplatz.reihe()).isEqualTo(reihe);
        assertThat(sitzplatz.platz()).isEqualTo(platz);
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "11, 1", "1, 0", "1, 21"})
    void lehntPlaetzeAusserhalbDesSaalsAb(int reihe, int platz) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Sitzplatz(reihe, platz))
                .withMessage("Reihe %d, Platz %d gibt es nicht", reihe, platz);
    }

    @Test
    void sortiertNachReiheUndDannNachPlatz() {
        assertThat(Stream.of(new Sitzplatz(2, 1), new Sitzplatz(1, 10), new Sitzplatz(1, 2)).sorted())
                .containsExactly(new Sitzplatz(1, 2), new Sitzplatz(1, 10), new Sitzplatz(2, 1));
    }
}
