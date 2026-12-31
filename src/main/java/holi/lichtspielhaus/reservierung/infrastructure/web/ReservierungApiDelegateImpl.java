package holi.lichtspielhaus.reservierung.infrastructure.web;

import holi.lichtspielhaus.reservierung.application.ReservierungUseCase;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.api.ReservierungApiDelegate;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Buchung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.BuchungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.NeueReservierung;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.ReservierungAnfrage;
import holi.lichtspielhaus.reservierung.infrastructure.web.generated.model.Reservierungsstand;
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
    private final PlatzangabenPruefung platzangabenPruefung;
    private final ReservierungWebMapper mapper;

    @Override
    @Transactional
    public ResponseEntity<NeueReservierung> reserviere(UUID vorstellungId, ReservierungAnfrage anfrage) {
        platzangabenPruefung.pruefe(anfrage.getPlaetze());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.zuAntwort(reservierungUseCase.reserviere(
                new VorstellungId(vorstellungId), mapper.zuSitzplaetzen(anfrage.getPlaetze()))));
    }

    @Override
    public ResponseEntity<Reservierungsstand> ladeReservierung(UUID reservierungId, String token) {
        return ResponseEntity.ok(mapper.zuStand(
                reservierungUseCase.zeige(new ReservierungId(reservierungId), new ZugriffsToken(token))));
    }

    @Override
    @Transactional
    public ResponseEntity<Buchung> buche(UUID reservierungId, String token, BuchungAnfrage anfrage) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.zuBuchung(reservierungUseCase.buche(
                new ReservierungId(reservierungId), new ZugriffsToken(token), mapper.zuAngaben(anfrage))));
    }

    @Override
    @Transactional
    public ResponseEntity<Void> gibReservierungFrei(UUID reservierungId, String token) {
        reservierungUseCase.gibFrei(new ReservierungId(reservierungId), new ZugriffsToken(token));
        return ResponseEntity.noContent().build();
    }
}
