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
    private final VorstellungErgebnisMapper mapper;

    @Override
    public Optional<VorstellungErgebnis> findeVorstellung(UUID id) {
        return vorstellungRepository.finde(new VorstellungId(id)).map(this::ergaenzeFilm);
    }

    private VorstellungErgebnis ergaenzeFilm(Vorstellung vorstellung) {
        Film film = filmRepository.finde(vorstellung.getFilmId()).orElseThrow();
        return mapper.zuErgebnis(vorstellung, film);
    }
}
