package holi.lichtspielhaus.programm.infrastructure.persistence;

import holi.lichtspielhaus.programm.domain.Film;
import holi.lichtspielhaus.programm.domain.FilmId;
import holi.lichtspielhaus.programm.domain.FilmRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class FilmPersistenceAdapter implements FilmRepository {

    private final FilmJpaRepository repository;
    private final FilmPersistenceMapper mapper;

    @Override
    public List<Film> findeAlle() {
        return mapper.zuDomain(repository.findAllByOrderByTitel());
    }

    @Override
    public Optional<Film> finde(FilmId id) {
        return repository.findById(id.wert()).map(mapper::zuDomain);
    }
}
