package holi.lichtspielhaus;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ReservierungApplicationTest {

    @Test
    void mainStartetDieAnwendung(CapturedOutput ausgabe) {
        ReservierungApplication.main(new String[] {
            "--spring.profiles.active=h2",
            "--spring.main.web-application-type=none"
        });

        assertThat(ausgabe).contains("Started ReservierungApplication");
    }
}
