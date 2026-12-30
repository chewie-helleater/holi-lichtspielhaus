package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Programm;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ProgrammApplicationService implements ProgrammUseCase {

    private final FilmRepository filmRepository;
    private final VorstellungRepository vorstellungRepository;
    private final Clock clock;

    @Override
    public Programm ladeProgramm() {
        return Programm.aus(filmRepository.findeAlle(), vorstellungRepository.findeAb(clock.instant()));
    }
}
