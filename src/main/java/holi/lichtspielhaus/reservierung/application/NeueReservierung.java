package holi.lichtspielhaus.reservierung.application;

import holi.lichtspielhaus.reservierung.domain.Reservierung;
import holi.lichtspielhaus.reservierung.domain.ZugriffsToken;
import java.time.Duration;

/** Der einzige Ort, an dem das Token herausgegeben wird; gespeichert ist nur sein Hash. */
public record NeueReservierung(Reservierung reservierung, ZugriffsToken token, Duration restdauer) {
}
