package holi.lichtspielhaus.reservierung.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import holi.lichtspielhaus.reservierung.domain.BereitsGebucht;
import holi.lichtspielhaus.reservierung.domain.Buchungsangaben;
import holi.lichtspielhaus.reservierung.domain.Gast;
import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungId;
import holi.lichtspielhaus.reservierung.domain.ReservierungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ReservierungRepository;
import holi.lichtspielhaus.reservierung.domain.ReservierungStatus;
import holi.lichtspielhaus.reservierung.domain.Sitzplatz;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import holi.lichtspielhaus.reservierung.domain.VorstellungNichtGefunden;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import holi.lichtspielhaus.reservierung.domain.Zustimmungen;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservierungApplicationServiceTest {

    private static final VorstellungId ID = new VorstellungId(UUID.randomUUID());
    private static final Instant JETZT = Instant.parse("2027-01-15T18:00:00Z");
    private static final Instant BEGINN = Instant.parse("2027-01-15T19:15:00Z");
    private static final Vorstellung VORSTELLUNG = new Vorstellung(ID, "Der letzte Vorhang", BEGINN);
    private static final Set<Sitzplatz> PLAETZE = Set.of(new Sitzplatz(3, 7), new Sitzplatz(3, 8));

    private static final Buchungsangaben ANGABEN = new Buchungsangaben(
            new Gast("Erika Beispiel", LocalDate.of(1990, 5, 17), "erika@example.org", Optional.empty()),
            new Zustimmungen(true, true, false));

    @Mock
    private VorstellungPort vorstellungPort;

    @Mock
    private ReservierungRepository reservierungRepository;

    @Mock
    private Clock clock;

    @InjectMocks
    private ReservierungApplicationService service;

    @Test
    void legtReservierungAnUndGibtDasTokenHeraus() {
        when(vorstellungPort.finde(ID)).thenReturn(Optional.of(VORSTELLUNG));
        when(clock.instant()).thenReturn(JETZT);
        when(reservierungRepository.findeZuVorstellung(ID)).thenReturn(List.of());

        NeueReservierung neu = service.reserviere(ID, PLAETZE);

        assertThat(neu.reservierung().getVorstellungId()).isEqualTo(ID);
        assertThat(neu.reservierung().getPlaetze()).containsExactlyInAnyOrderElementsOf(PLAETZE);
        assertThat(neu.token().hash()).isEqualTo(neu.reservierung().getTokenHash());
        assertThat(neu.restdauer()).isEqualTo(Duration.ofMinutes(5));
        InOrder reihenfolge = inOrder(vorstellungPort, clock, reservierungRepository);
        reihenfolge.verify(vorstellungPort).finde(ID);
        reihenfolge.verify(clock).instant();
        reihenfolge.verify(reservierungRepository).findeZuVorstellung(ID);
        reihenfolge.verify(reservierungRepository).entferneAbgelaufene(ID, JETZT);
        reihenfolge.verify(reservierungRepository).legeAn(neu.reservierung());
    }

    @Test
    void speichertNichtsWennEinPlatzVergebenIst() {
        when(vorstellungPort.finde(ID)).thenReturn(Optional.of(VORSTELLUNG));
        when(clock.instant()).thenReturn(JETZT);
        when(reservierungRepository.findeZuVorstellung(ID)).thenReturn(List.of(Reservierung.anlegen(
                ZugriffsToken.neu().hash(), ID, BEGINN, Set.of(new Sitzplatz(3, 8)), JETZT)));

        assertThatExceptionOfType(PlatzBereitsVergeben.class).isThrownBy(() -> service.reserviere(ID, PLAETZE));

        verify(reservierungRepository, never()).entferneAbgelaufene(any(), any());
        verify(reservierungRepository, never()).legeAn(any());
    }

    @Test
    void lehntUnbekannteVorstellungAb() {
        when(vorstellungPort.finde(ID)).thenReturn(Optional.empty());

        assertThatExceptionOfType(VorstellungNichtGefunden.class).isThrownBy(() -> service.reserviere(ID, PLAETZE));

        verifyNoInteractions(reservierungRepository);
    }

    @Test
    void buchtUndLiestDieZeitErstNachDemWartenAufDieSperre() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), ID, BEGINN, PLAETZE, JETZT);
        when(reservierungRepository.findeMitSperre(reservierung.getId())).thenReturn(Optional.of(reservierung));
        when(clock.instant()).thenReturn(JETZT);
        when(vorstellungPort.finde(ID)).thenReturn(Optional.of(VORSTELLUNG));

        ReservierungAnsicht ansicht = service.buche(reservierung.getId(), token, ANGABEN);

        assertThat(ansicht).isEqualTo(new ReservierungAnsicht(reservierung, VORSTELLUNG, Optional.empty()));
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.GEBUCHT);
        InOrder reihenfolge = inOrder(reservierungRepository, clock, vorstellungPort);
        reihenfolge.verify(reservierungRepository).findeMitSperre(reservierung.getId());
        reihenfolge.verify(clock).instant();
        reihenfolge.verify(reservierungRepository).speichere(reservierung);
        reihenfolge.verify(vorstellungPort).finde(ID);
    }

    @Test
    void falschesTokenUndUnbekannteIdSindNichtZuUnterscheiden() {
        Reservierung reservierung = Reservierung.anlegen(ZugriffsToken.neu().hash(), ID, BEGINN, PLAETZE, JETZT);
        ReservierungId unbekannt = new ReservierungId(UUID.randomUUID());
        when(reservierungRepository.findeMitSperre(reservierung.getId())).thenReturn(Optional.of(reservierung));
        when(reservierungRepository.findeMitSperre(unbekannt)).thenReturn(Optional.empty());

        for (ReservierungId id : List.of(reservierung.getId(), unbekannt)) {
            assertThatExceptionOfType(ReservierungNichtGefunden.class)
                    .isThrownBy(() -> service.buche(id, ZugriffsToken.neu(), ANGABEN))
                    .withMessage("Diese Reservierung gibt es nicht");
        }

        verify(reservierungRepository, never()).speichere(any());
        assertThat(reservierung.getStatus()).isEqualTo(ReservierungStatus.RESERVIERT);
    }

    @Test
    void brichtAbWennDieVorstellungZurBuchungFehlt() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), ID, BEGINN, PLAETZE, JETZT);
        when(reservierungRepository.findeMitSperre(reservierung.getId())).thenReturn(Optional.of(reservierung));
        when(clock.instant()).thenReturn(JETZT);
        when(vorstellungPort.finde(ID)).thenReturn(Optional.empty());

        assertThatExceptionOfType(VorstellungNichtGefunden.class)
                .isThrownBy(() -> service.buche(reservierung.getId(), token, ANGABEN));
    }

    @Test
    void zeigtDieReservierungMitRestdauer() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), ID, BEGINN, PLAETZE, JETZT);
        when(reservierungRepository.finde(reservierung.getId())).thenReturn(Optional.of(reservierung));
        when(clock.instant()).thenReturn(JETZT.plusSeconds(60));
        when(vorstellungPort.finde(ID)).thenReturn(Optional.of(VORSTELLUNG));

        assertThat(service.zeige(reservierung.getId(), token)).isEqualTo(
                new ReservierungAnsicht(reservierung, VORSTELLUNG, Optional.of(Duration.ofMinutes(4))));
    }

    @Test
    void zeigtBeiFalschemTokenOderUnbekannterIdNichts() {
        Reservierung reservierung = Reservierung.anlegen(ZugriffsToken.neu().hash(), ID, BEGINN, PLAETZE, JETZT);
        ReservierungId unbekannt = new ReservierungId(UUID.randomUUID());
        when(reservierungRepository.finde(reservierung.getId())).thenReturn(Optional.of(reservierung));
        when(reservierungRepository.finde(unbekannt)).thenReturn(Optional.empty());

        for (ReservierungId id : List.of(reservierung.getId(), unbekannt)) {
            assertThatExceptionOfType(ReservierungNichtGefunden.class)
                    .isThrownBy(() -> service.zeige(id, ZugriffsToken.neu()));
        }
    }

    @Test
    void gibtDieReservierungUnterSperreFrei() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung reservierung = Reservierung.anlegen(token.hash(), ID, BEGINN, PLAETZE, JETZT);
        when(reservierungRepository.findeMitSperre(reservierung.getId())).thenReturn(Optional.of(reservierung));

        service.gibFrei(reservierung.getId(), token);

        verify(reservierungRepository).loesche(reservierung.getId());
    }

    @Test
    void gibtFremdeUnbekannteUndGebuchteNichtFrei() {
        ZugriffsToken token = ZugriffsToken.neu();
        Reservierung gebucht = Reservierung.anlegen(token.hash(), ID, BEGINN, PLAETZE, JETZT);
        gebucht.buche(ANGABEN, JETZT);
        ReservierungId unbekannt = new ReservierungId(UUID.randomUUID());
        when(reservierungRepository.findeMitSperre(gebucht.getId())).thenReturn(Optional.of(gebucht));
        when(reservierungRepository.findeMitSperre(unbekannt)).thenReturn(Optional.empty());

        assertThatExceptionOfType(BereitsGebucht.class).isThrownBy(() -> service.gibFrei(gebucht.getId(), token));
        assertThatExceptionOfType(ReservierungNichtGefunden.class)
                .isThrownBy(() -> service.gibFrei(gebucht.getId(), ZugriffsToken.neu()));
        assertThatExceptionOfType(ReservierungNichtGefunden.class)
                .isThrownBy(() -> service.gibFrei(unbekannt, token));

        verify(reservierungRepository, never()).loesche(any());
    }
}
