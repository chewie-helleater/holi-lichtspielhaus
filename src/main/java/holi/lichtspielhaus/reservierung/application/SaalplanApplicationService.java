package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.programm.application.VorstellungUseCase;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class SaalplanApplicationService implements SaalplanUseCase {

    private final VorstellungUseCase vorstellungUseCase;

    @Override
    public Saalplan ladeSaalplan(VorstellungId id) {
        vorstellungUseCase.ladeVorstellung(id.wert());
        return Saalplan.leer();
    }
}
