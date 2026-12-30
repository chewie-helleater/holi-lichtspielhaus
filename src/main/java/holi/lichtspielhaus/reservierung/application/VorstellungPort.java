package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Vorstellung;
import holi.lichtspielhaus.reservierung.domain.VorstellungId;
import java.util.Optional;

/** Ausgehender Port zu den Vorstellungen, die ein anderes Modul verwaltet. */
public interface VorstellungPort {

    Optional<Vorstellung> finde(VorstellungId id);
}
