package holi.lichtspielhaus.programm.domain;

import java.util.Objects;
import lombok.Getter;
import org.jmolecules.ddd.types.AggregateRoot;

@Getter
public final class Film implements AggregateRoot<Film, FilmId> {

    private final FilmId id;
    private final String titel;

    public Film(FilmId id, String titel) {
        if (titel.isBlank()) {
            throw new IllegalArgumentException("Ein Film braucht einen Titel");
        }
        this.id = Objects.requireNonNull(id, "id");
        this.titel = titel;
    }
}
