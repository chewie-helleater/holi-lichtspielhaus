package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SaalplanTest {

    @Test
    void leererSaalHat200FreiePlaetzeInReihenfolge() {
        Saalplan saalplan = Saalplan.leer();

        assertThat(saalplan.belegungen()).hasSize(200)
                .allSatisfy(belegung -> assertThat(belegung.status()).isEqualTo(PlatzStatus.FREI));
        assertThat(saalplan.belegungen()).extracting(Platzbelegung::sitzplatz).doesNotHaveDuplicates().isSorted();
    }
}
