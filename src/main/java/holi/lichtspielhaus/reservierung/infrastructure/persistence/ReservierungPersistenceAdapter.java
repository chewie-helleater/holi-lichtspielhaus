package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import holi.lichtspielhaus.reservierung.domain.PlatzBereitsVergeben;
import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ReservierungRepository;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ReservierungPersistenceAdapter implements ReservierungRepository {

    private static final String PLATZ_NUR_EINMAL = "uk_platz_je_vorstellung";

    private final ReservierungJpaRepository repository;
    private final ReservierungPersistenceMapper mapper;

    @Override
    public List<Reservierung> findeZuVorstellung(VorstellungId id) {
        return mapper.zuDomain(repository.findeZuVorstellung(id.wert()));
    }

    @Override
    public void legeAn(Reservierung reservierung) {
        try {
            // Sofort schreiben, damit ein vergebener Platz hier auffällt und nicht erst beim Abschluss der Transaktion
            repository.saveAndFlush(mapper.zuEntity(reservierung));
        } catch (DataIntegrityViolationException fehler) {
            if (betrifftPlatz(fehler)) {
                throw new PlatzBereitsVergeben(fehler);
            }
            throw fehler;
        }
    }

    @Override
    public void entferneAbgelaufene(VorstellungId id, Instant jetzt) {
        repository.entferneAbgelaufene(id.wert(), jetzt);
    }

    // Der Name steht bei PostgreSQL und H2 in der Meldung, in unterschiedlicher Schreibweise
    private boolean betrifftPlatz(DataIntegrityViolationException fehler) {
        return String.valueOf(fehler.getMostSpecificCause().getMessage())
                .toLowerCase(Locale.ROOT).contains(PLATZ_NUR_EINMAL);
    }
}
