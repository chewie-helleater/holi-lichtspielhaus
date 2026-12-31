package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.domain.AngabenUngueltig;
import holi.lichtspielhaus.reservierung.domain.BereitsGebucht;
import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.ReservierungAbgelaufen;
import holi.lichtspielhaus.reservierung.domain.ReservierungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.VorstellungBegonnen;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ReservierungFehlerHandler {

    @ExceptionHandler
    ProblemDetail behandle(VorstellungNichtGefunden fehler) {
        return problem(HttpStatus.NOT_FOUND, "vorstellung-nicht-gefunden", "Vorstellung nicht gefunden", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(PlatzBereitsVergeben fehler) {
        return problem(HttpStatus.CONFLICT, "platz-vergeben", "Platz bereits vergeben", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(VorstellungBegonnen fehler) {
        return problem(HttpStatus.CONFLICT, "vorstellung-begonnen", "Vorstellung schon begonnen", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(ReservierungNichtGefunden fehler) {
        return problem(HttpStatus.NOT_FOUND, "reservierung-nicht-gefunden", "Reservierung nicht gefunden", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(ReservierungAbgelaufen fehler) {
        return problem(HttpStatus.GONE, "reservierung-abgelaufen", "Reservierung abgelaufen", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(BereitsGebucht fehler) {
        return problem(HttpStatus.CONFLICT, "bereits-gebucht", "Bereits gebucht", fehler);
    }

    @ExceptionHandler
    ProblemDetail behandle(AngabenUngueltig fehler) {
        return problem(HttpStatus.BAD_REQUEST, "angaben-ungueltig", "Angaben ungültig", fehler);
    }

    private ProblemDetail problem(HttpStatus status, String name, String titel, RuntimeException fehler) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, fehler.getMessage());
        problem.setType(URI.create("urn:holi:problem:" + name));
        problem.setTitle(titel);
        return problem;
    }
}
