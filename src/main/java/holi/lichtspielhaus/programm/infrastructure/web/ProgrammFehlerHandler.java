package holi.lichtspielhaus.programm.infrastructure.web;

import holi.lichtspielhaus.programm.domain.VorstellungNichtGefunden;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Gilt für alle Controller; andere Module brauchen die Exceptions von {@code programm} daher nicht zu kennen. */
@RestControllerAdvice
class ProgrammFehlerHandler {

    @ExceptionHandler
    ProblemDetail behandle(VorstellungNichtGefunden fehler) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, fehler.getMessage());
        problem.setType(URI.create("urn:holi:problem:vorstellung-nicht-gefunden"));
        problem.setTitle("Vorstellung nicht gefunden");
        return problem;
    }
}
