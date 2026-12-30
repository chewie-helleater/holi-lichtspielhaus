package holi.lichtspielhaus.programm.infrastructure.web;

import holi.lichtspielhaus.programm.application.ProgrammUseCase;
import holi.lichtspielhaus.programm.infrastructure.web.generated.api.FilmApiDelegate;
import holi.lichtspielhaus.programm.infrastructure.web.generated.model.Film;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class FilmApiDelegateImpl implements FilmApiDelegate {

    private final ProgrammUseCase programmUseCase;
    private final FilmWebMapper mapper;

    @Override
    public ResponseEntity<List<Film>> ladeFilme() {
        return ResponseEntity.ok(mapper.zuFilmen(programmUseCase.ladeProgramm().eintraege()));
    }
}
