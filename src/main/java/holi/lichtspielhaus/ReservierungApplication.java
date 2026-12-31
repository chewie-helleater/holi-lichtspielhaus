package holi.lichtspielhaus;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ReservierungApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservierungApplication.class, args);
    }

    /** Einzige Zeitquelle der Anwendung, damit Tests sie ersetzen können. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
