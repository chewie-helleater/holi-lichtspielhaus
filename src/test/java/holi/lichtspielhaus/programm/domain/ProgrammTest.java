package holi.lichtspielhaus.programm.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgrammTest {

    private static final Instant FRUEH = Instant.parse("2027-01-15T14:00:00Z");
    private static final Instant SPAET = Instant.parse("2027-01-15T19:15:00Z");

    private final Film mond = new Film(new FilmId(UUID.randomUUID()), "Kaffee auf dem Mond");
    private final Film vorhang = new Film(new FilmId(UUID.randomUUID()), "Der letzte Vorhang");

    @Test
    void ordnetVorstellungenIhremFilmZu() {
        Vorstellung vomMond = vorstellung(mond, FRUEH);
        Vorstellung vomVorhang = vorstellung(vorhang, SPAET);

        Programm programm = Programm.aus(List.of(vorhang, mond), List.of(vomMond, vomVorhang));

        assertThat(programm.eintraege()).containsExactly(
                new Programm.Eintrag(vorhang, List.of(vomVorhang)),
                new Programm.Eintrag(mond, List.of(vomMond)));
    }

    @Test
    void sortiertVorstellungenNachBeginn() {
        Vorstellung spaete = vorstellung(mond, SPAET);
        Vorstellung fruehe = vorstellung(mond, FRUEH);

        Programm programm = Programm.aus(List.of(mond), List.of(spaete, fruehe));

        assertThat(programm.eintraege()).containsExactly(new Programm.Eintrag(mond, List.of(fruehe, spaete)));
    }

    @Test
    void laesstFilmeOhneVorstellungWeg() {
        Vorstellung vomMond = vorstellung(mond, FRUEH);

        Programm programm = Programm.aus(List.of(vorhang, mond), List.of(vomMond));

        assertThat(programm.eintraege()).extracting(Programm.Eintrag::film).containsExactly(mond);
    }

    private Vorstellung vorstellung(Film film, Instant beginn) {
        return new Vorstellung(new VorstellungId(UUID.randomUUID()), film.getId(), beginn);
    }
}
