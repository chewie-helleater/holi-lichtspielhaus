package holi.lichtspielhaus.programm.infrastructure;

import holi.lichtspielhaus.programm.domain.Spielplan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registriert Domain Services, weil {@code domain} keine Spring-Annotationen verwenden darf. */
@Configuration(proxyBeanMethods = false)
class ProgrammConfiguration {

    @Bean
    Spielplan spielplan() {
        return new Spielplan();
    }
}
