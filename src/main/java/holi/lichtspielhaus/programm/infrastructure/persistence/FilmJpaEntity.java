package holi.lichtspielhaus.programm.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "film")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class FilmJpaEntity {

    @Id
    private UUID id;

    private String titel;
}
