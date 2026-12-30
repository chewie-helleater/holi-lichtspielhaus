package holi.lichtspielhaus.reservierung.infrastructure.programm;

import holi.lichtspielhaus.programm.application.VorstellungErgebnis;
import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.util.UUID;
import org.mapstruct.Mapper;

@Mapper
interface ProgrammMapper {

    Vorstellung zuVorstellung(VorstellungErgebnis ergebnis);

    default VorstellungId zuVorstellungId(UUID wert) {
        return new VorstellungId(wert);
    }
}
