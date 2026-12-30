package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class VorstellungApplicationService implements VorstellungUseCase {

    private final VorstellungRepository vorstellungRepository;
    private final FilmRepository filmRepository;

    @Override
    public VorstellungErgebnis ladeVorstellung(UUID id) {
        VorstellungId vorstellungId = new VorstellungId(id);
        Vorstellung vorstellung = vorstellungRepository.finde(vorstellungId)
                .orElseThrow(() -> new VorstellungNichtGefunden(vorstellungId));
        Film film = filmRepository.finde(vorstellung.getFilmId()).orElseThrow();
        return new VorstellungErgebnis(id, film.getTitel(), vorstellung.getBeginn());
    }
}
