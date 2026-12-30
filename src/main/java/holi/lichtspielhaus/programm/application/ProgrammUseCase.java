package holi.lichtspielhaus.programm.application;

import holi.lichtspielhaus.programm.domain.Programm;

public interface ProgrammUseCase {

    /** Alle Filme mit ihren Vorstellungen, die noch nicht begonnen haben. */
    Programm ladeProgramm();
}
