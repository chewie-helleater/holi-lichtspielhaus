package holi.lichtspielhaus.programm.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface FilmJpaRepository extends JpaRepository<FilmJpaEntity, UUID> {

    List<FilmJpaEntity> findAllByOrderByTitel();
}
