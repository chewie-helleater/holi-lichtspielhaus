package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Spielplan;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class SpielplanApplicationService implements SpielplanUseCase {

    private final FilmRepository filmRepository;
    private final VorstellungRepository vorstellungRepository;
    private final Spielplan spielplan;
    private final Clock clock;

    @Override
    public void ergaenzeVorstellungen() {
        LocalDate heute = LocalDate.now(clock.withZone(Spielplan.ORTSZEIT));
        // Ab Tagesbeginn, sonst würden heute schon begonnene Vorstellungen ein zweites Mal geplant
        List<Vorstellung> vorhandene =
                vorstellungRepository.findeAb(heute.atStartOfDay(Spielplan.ORTSZEIT).toInstant());
        vorstellungRepository.speichere(spielplan.ergaenze(filmRepository.findeAlle(), vorhandene, heute));
    }
}
