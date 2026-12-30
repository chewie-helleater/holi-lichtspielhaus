package holi.lichtspielhaus.reservierung.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReservierungStatus {
    RESERVIERT(PlatzStatus.RESERVIERT),
    GEBUCHT(PlatzStatus.GEBUCHT);

    /** Status, den die Plätze der Reservierung im Saalplan haben. */
    private final PlatzStatus platzStatus;
}
