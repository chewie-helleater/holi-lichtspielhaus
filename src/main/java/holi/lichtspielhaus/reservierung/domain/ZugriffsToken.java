package holi.lichtspielhaus.reservierung.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.jmolecules.ddd.types.ValueObject;

/** Geheimer Schlüssel zu einer Reservierung: 256 zufällige Bits, als Base64url 43 Zeichen lang. */
public record ZugriffsToken(String wert) implements ValueObject {

    private static final int BYTES = 32;
    private static final SecureRandom ZUFALL = new SecureRandom();

    public ZugriffsToken {
        if (!wert.matches("[A-Za-z0-9_-]{43}")) {
            throw new IllegalArgumentException("Das Token hat ein falsches Format");
        }
    }

    public static ZugriffsToken neu() {
        byte[] zufall = new byte[BYTES];
        ZUFALL.nextBytes(zufall);
        return new ZugriffsToken(Base64.getUrlEncoder().withoutPadding().encodeToString(zufall));
    }

    public TokenHash hash() {
        return hash("SHA-256");
    }

    TokenHash hash(String verfahren) {
        try {
            byte[] hash = MessageDigest.getInstance(verfahren).digest(wert.getBytes(StandardCharsets.US_ASCII));
            return new TokenHash(HexFormat.of().formatHex(hash));
        } catch (NoSuchAlgorithmException fehler) {
            throw new IllegalStateException("Hashverfahren fehlt: " + verfahren, fehler);
        }
    }

    /** Ohne den Wert, damit er nicht in Logs gerät. */
    @Override
    public String toString() {
        return "ZugriffsToken[geheim]";
    }
}
