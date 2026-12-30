package holi.lichtspielhaus.programm.domain;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class FilmTest {

    @Test
    void lehntLeerenTitelAb() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Film(new FilmId(UUID.randomUUID()), " "))
                .withMessage("Ein Film braucht einen Titel");
    }
}
