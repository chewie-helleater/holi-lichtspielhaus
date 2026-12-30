package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.ReservierungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ReservierungRepository;
import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ReservierungApplicationService implements ReservierungUseCase {

    private final VorstellungPort vorstellungPort;
    private final ReservierungRepository reservierungRepository;
    private final Clock clock;

    @Override
    public NeueReservierung reserviere(VorstellungId id, Set<Sitzplatz> plaetze) {
        Vorstellung vorstellung = vorstellungPort.finde(id).orElseThrow(() -> new VorstellungNichtGefunden(id));
        Instant jetzt = clock.instant();
        List<Reservierung> vorhandene = reservierungRepository.findeZuVorstellung(id);
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), id, vorstellung.beginn(), plaetze, jetzt);
        Saalplan.aus(vorhandene, jetzt).pruefeFrei(plaetze);
        reservierungRepository.entferneAbgelaufene(id, jetzt);
        reservierungRepository.legeAn(reservierung);
        return new NeueReservierung(reservierung, token, reservierung.restdauer(jetzt).orElseThrow());
    }

    @Override
    public ReservierungAnsicht zeige(ReservierungId id, ZugriffsToken token) {
        Reservierung reservierung = reservierungRepository.finde(id).orElseThrow(ReservierungNichtGefunden::new);
        reservierung.pruefeZugriff(token);
        return ansicht(reservierung, clock.instant());
    }

    @Override
    public ReservierungAnsicht buche(ReservierungId id, ZugriffsToken token, Buchungsangaben angaben) {
        Reservierung reservierung = reservierungRepository.findeMitSperre(id)
                .orElseThrow(ReservierungNichtGefunden::new);
        reservierung.pruefeZugriff(token);
        // Erst jetzt: Das Warten auf die Sperre kann dauern
        Instant jetzt = clock.instant();
        reservierung.buche(angaben, jetzt);
        reservierungRepository.speichere(reservierung);
        return ansicht(reservierung, jetzt);
    }

    @Override
    public void gibFrei(ReservierungId id, ZugriffsToken token) {
        Reservierung reservierung = reservierungRepository.findeMitSperre(id)
                .orElseThrow(ReservierungNichtGefunden::new);
        reservierung.pruefeZugriff(token);
        reservierung.pruefeFreigabe();
        reservierungRepository.loesche(id);
    }

    private ReservierungAnsicht ansicht(Reservierung reservierung, Instant jetzt) {
        VorstellungId vorstellungId = reservierung.getVorstellungId();
        Vorstellung vorstellung = vorstellungPort.finde(vorstellungId)
                .orElseThrow(() -> new VorstellungNichtGefunden(vorstellungId));
        return new ReservierungAnsicht(reservierung, vorstellung, reservierung.restdauer(jetzt));
    }
}
