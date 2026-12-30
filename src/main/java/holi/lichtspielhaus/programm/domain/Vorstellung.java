package holi.lichtspielhaus.programm.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import org.jmolecules.ddd.types.AggregateRoot;

@Getter
public final class Vorstellung implements AggregateRoot<Vorstellung, VorstellungId> {

    private final VorstellungId id;
    private final FilmId filmId;
    private final Instant beginn;

    public Vorstellung(VorstellungId id, FilmId filmId, Instant beginn) {
        this.id = Objects.requireNonNull(id, "id");
        this.filmId = Objects.requireNonNull(filmId, "filmId");
        this.beginn = Objects.requireNonNull(beginn, "beginn");
    }

    /** Neue Vorstellung mit eigener ID. */
    public static Vorstellung planen(FilmId filmId, Instant beginn) {
        return new Vorstellung(new VorstellungId(UUID.randomUUID()), filmId, beginn);
    }
}
