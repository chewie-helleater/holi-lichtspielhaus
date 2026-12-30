package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.application.SaalplanUseCase;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.SaalplanApiDelegate;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Saalplan;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SaalplanApiDelegateImpl implements SaalplanApiDelegate {

    private final SaalplanUseCase saalplanUseCase;
    private final SaalplanWebMapper mapper;

    @Override
    public ResponseEntity<Saalplan> ladeSaalplan(UUID vorstellungId) {
        return ResponseEntity.ok(mapper.zuSaalplan(saalplanUseCase.ladeSaalplan(new VorstellungId(vorstellungId))));
    }
}
