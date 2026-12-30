package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Saalplan;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;

public interface SaalplanUseCase {

    /** Alle Plätze mit ihrem Status. Bricht ab, wenn es die Vorstellung nicht gibt. */
    Saalplan ladeSaalplan(VorstellungId id);
}
