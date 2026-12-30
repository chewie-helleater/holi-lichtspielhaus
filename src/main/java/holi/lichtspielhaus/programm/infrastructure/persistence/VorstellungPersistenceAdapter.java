package holi.lichtspielhaus.programm.infrastructure.persistence;

import holi.lichtspielhaus.programm.domain.Vorstellung;
import holi.lichtspielhaus.programm.domain.VorstellungId;
import holi.lichtspielhaus.programm.domain.VorstellungRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class VorstellungPersistenceAdapter implements VorstellungRepository {

    private final VorstellungJpaRepository repository;
    private final VorstellungPersistenceMapper mapper;

    @Override
    public List<Vorstellung> findeAb(Instant ab) {
        return mapper.zuDomain(repository.findByBeginnGreaterThanEqual(ab));
    }

    @Override
    public Optional<Vorstellung> finde(VorstellungId id) {
        return repository.findById(id.wert()).map(mapper::zuDomain);
    }

    @Override
    public void speichere(List<Vorstellung> vorstellungen) {
        repository.saveAll(mapper.zuEntities(vorstellungen));
    }
}
