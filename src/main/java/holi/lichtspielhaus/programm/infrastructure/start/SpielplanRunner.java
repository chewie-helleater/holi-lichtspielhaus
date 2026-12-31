package holi.lichtspielhaus.programm.infrastructure.start;

import holi.lichtspielhaus.programm.application.SpielplanUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Ergänzt bei jedem Start die Vorstellungen der nächsten Tage. */
@Component
@RequiredArgsConstructor
class SpielplanRunner implements ApplicationRunner {

    private final SpielplanUseCase spielplanUseCase;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        spielplanUseCase.ergaenzeVorstellungen();
    }
}
