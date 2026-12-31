package holi.lichtspielhaus.programm.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface VorstellungJpaRepository extends JpaRepository<VorstellungJpaEntity, UUID> {

    List<VorstellungJpaEntity> findByBeginnGreaterThanEqual(Instant ab);
}
