package holi.lichtspielhaus.programm.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpielplanTest {

    private static final LocalDate AB = LocalDate.of(2027, 1, 15);

    private final Film ersterFilm = film("A");
    private final Film zweiterFilm = film("B");
    private final Film dritterFilm = film("C");
    private final List<Film> filme = List.of(ersterFilm, zweiterFilm, dritterFilm);

    private final Spielplan spielplan = new Spielplan();

    @Test
    void plantDreiVorstellungenAnVierzehnTagen() {
        List<Vorstellung> geplante = spielplan.ergaenze(filme, List.of(), AB);

        assertThat(geplante).hasSize(42).extracting(Vorstellung::getId).doesNotHaveDuplicates();
        assertThat(geplante).extracting(Vorstellung::getBeginn)
                .startsWith(
                        Instant.parse("2027-01-15T14:00:00Z"),
                        Instant.parse("2027-01-15T16:30:00Z"),
                        Instant.parse("2027-01-15T19:15:00Z"),
                        Instant.parse("2027-01-16T14:00:00Z"))
                .endsWith(Instant.parse("2027-01-28T19:15:00Z"));
    }

    @Test
    void wechseltDieFilmeSodassJederZuVerschiedenenZeitenLaeuft() {
        // 15.01.2027 ist Tag 20833 seit 1970, 20833 mod 3 = 1
        List<Vorstellung> geplante = spielplan.ergaenze(filme, List.of(), AB);

        assertThat(geplante).extracting(Vorstellung::getFilmId).startsWith(
                zweiterFilm.getId(), dritterFilm.getId(), ersterFilm.getId(),
                dritterFilm.getId(), ersterFilm.getId(), zweiterFilm.getId());
    }

    @Test
    void plantVorhandeneTermineNichtErneut() {
        Instant belegt = Instant.parse("2027-01-15T16:30:00Z");
        Vorstellung vorhandene = new Vorstellung(new VorstellungId(UUID.randomUUID()), ersterFilm.getId(), belegt);

        List<Vorstellung> geplante = spielplan.ergaenze(filme, List.of(vorhandene), AB);

        assertThat(geplante).hasSize(41).extracting(Vorstellung::getBeginn).doesNotContain(belegt);
    }

    @Test
    void plantOhneFilmeNichts() {
        assertThat(spielplan.ergaenze(List.of(), List.of(), AB)).isEmpty();
    }

    @Test
    void behaeltDieOrtszeitUeberDieZeitumstellung() {
        List<Vorstellung> geplante = spielplan.ergaenze(filme, List.of(), LocalDate.of(2027, 3, 27));

        assertThat(geplante).extracting(Vorstellung::getBeginn).contains(
                Instant.parse("2027-03-27T19:15:00Z"),
                Instant.parse("2027-03-28T18:15:00Z"));
    }

    private Film film(String titel) {
        return new Film(new FilmId(UUID.randomUUID()), titel);
    }
}
