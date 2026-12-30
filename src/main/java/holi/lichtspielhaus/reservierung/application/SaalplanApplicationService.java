package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class SaalplanApplicationService implements SaalplanUseCase {

    private final VorstellungPort vorstellungPort;

    @Override
    public Saalplan ladeSaalplan(VorstellungId id) {
        vorstellungPort.finde(id).orElseThrow(() -> new VorstellungNichtGefunden(id));
        return Saalplan.leer();
    }
}
