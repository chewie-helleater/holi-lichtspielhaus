package holi.lichtspielhaus.reservierung.infrastructure.web;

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
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, fehler.getMessage());
        problem.setType(URI.create("urn:holi:problem:vorstellung-nicht-gefunden"));
        problem.setTitle("Vorstellung nicht gefunden");
        return problem;
    }
}
