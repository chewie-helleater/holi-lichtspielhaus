package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.ReservierungRepository;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class SaalplanApplicationService implements SaalplanUseCase {

    private final VorstellungPort vorstellungPort;
    private final ReservierungRepository reservierungRepository;
    private final Clock clock;

    @Override
    public Saalplan ladeSaalplan(VorstellungId id) {
        // Sonst sähe eine unbekannte Vorstellung wie ein leerer Saal aus
        vorstellungPort.finde(id).orElseThrow(() -> new VorstellungNichtGefunden(id));
        return Saalplan.aus(reservierungRepository.findeZuVorstellung(id), clock.instant());
    }
}
