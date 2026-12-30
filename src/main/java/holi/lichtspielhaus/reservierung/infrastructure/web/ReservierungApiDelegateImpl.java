package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiDelegate;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.NeueReservierung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.ReservierungAnfrage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class ReservierungApiDelegateImpl implements ReservierungApiDelegate {

    private final ReservierungUseCase reservierungUseCase;
    private final ReservierungWebMapper mapper;

    @Override
    @Transactional
    public ResponseEntity<NeueReservierung> reserviere(UUID vorstellungId, ReservierungAnfrage anfrage) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.zuAntwort(reservierungUseCase.reserviere(
                new VorstellungId(vorstellungId), mapper.zuSitzplaetzen(anfrage.getPlaetze()))));
    }
}
