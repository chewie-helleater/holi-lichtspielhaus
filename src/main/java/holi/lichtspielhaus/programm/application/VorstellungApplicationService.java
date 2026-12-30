package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class VorstellungApplicationService implements VorstellungUseCase {

    private final VorstellungRepository vorstellungRepository;
    private final FilmRepository filmRepository;

    @Override
    public Optional<VorstellungErgebnis> findeVorstellung(UUID id) {
        return vorstellungRepository.finde(new VorstellungId(id)).map(this::zuErgebnis);
    }

    private VorstellungErgebnis zuErgebnis(Vorstellung vorstellung) {
        Film film = filmRepository.finde(vorstellung.getFilmId()).orElseThrow();
        return new VorstellungErgebnis(vorstellung.getId().wert(), film.getTitel(), vorstellung.getBeginn());
    }
}
