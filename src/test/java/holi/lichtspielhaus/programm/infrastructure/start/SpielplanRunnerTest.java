package holi.lichtspielhaus.programm.infrastructure.start;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import holi.lichtspielhaus.programm.application.SpielplanUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class SpielplanRunnerTest {

    @Test
    void ergaenztBeimStartDieVorstellungen() {
        SpielplanUseCase spielplanUseCase = mock();

        new SpielplanRunner(spielplanUseCase).run(new DefaultApplicationArguments());

        verify(spielplanUseCase).ergaenzeVorstellungen();
    }
}
