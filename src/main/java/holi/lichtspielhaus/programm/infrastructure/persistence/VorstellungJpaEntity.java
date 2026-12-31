package holi.lichtspielhaus.programm.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vorstellung")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class VorstellungJpaEntity {

    @Id
    private UUID id;

    private UUID filmId;

    private Instant beginn;
}
