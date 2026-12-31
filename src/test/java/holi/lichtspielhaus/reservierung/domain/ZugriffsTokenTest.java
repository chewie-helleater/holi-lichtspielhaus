package holi.lichtspielhaus.reservierung.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;

class ZugriffsTokenTest {

    private static final ZugriffsToken TOKEN = new ZugriffsToken("A".repeat(43));

    @Test
    void neuesTokenHat43ZeichenUndIstJedesMalAnders() {
        assertThat(ZugriffsToken.neu().wert()).matches("[A-Za-z0-9_-]{43}")
                .isNotEqualTo(ZugriffsToken.neu().wert());
    }

    @Test
    void hashIstSha256DesWertes() {
        assertThat(TOKEN.hash())
                .isEqualTo(new TokenHash("0f007385b6f9d4b7eeb2748605afe1a984a0a3bfa3f014d09e2a784ce9e5cd1a"));
    }

    @Test
    void meldetFehlendesHashverfahren() {
        assertThatIllegalStateException().isThrownBy(() -> TOKEN.hash("gibt-es-nicht"));
    }

    @Test
    void zeigtDenWertNichtAn() {
        assertThat(TOKEN).hasToString("ZugriffsToken[geheim]");
    }

    @Test
    void lehntFalschesFormatAbOhneDenWertZuNennen() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ZugriffsToken("falsch"))
                .withMessage("Das Token hat ein falsches Format");
    }

    @Test
    void hashLehntFalschesFormatAb() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TokenHash("falsch"))
                .withMessage("Der Hash hat ein falsches Format");
    }
}
