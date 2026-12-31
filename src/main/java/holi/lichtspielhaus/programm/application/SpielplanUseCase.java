package holi.lichtspielhaus.programm.application;

public interface SpielplanUseCase {

    /** Legt die fehlenden Vorstellungen der nächsten Tage an. Mehrfaches Aufrufen schadet nicht. */
    void ergaenzeVorstellungen();
}
