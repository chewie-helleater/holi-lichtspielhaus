package holi.lichtspielhaus.reservierung.infrastructure.programm;

import holi.lichtspielhaus.programm.application.VorstellungUseCase;
import holi.lichtspielhaus.reservierung.application.VorstellungPort;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Einzige Stelle, an der {@code reservierung} das Modul {@code programm} aufruft. */
@Component
@RequiredArgsConstructor
class ProgrammAdapter implements VorstellungPort {

    private final VorstellungUseCase vorstellungUseCase;
    private final ProgrammMapper mapper;

    @Override
    public Optional<Vorstellung> finde(VorstellungId id) {
        return vorstellungUseCase.findeVorstellung(id.wert()).map(mapper::zuVorstellung);
    }
}
