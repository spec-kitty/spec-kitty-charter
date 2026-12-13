package ai.speckitty.charter.testfixtures;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** The digest form a configured scoped token takes (ADR-0087), for the tests that configure one. */
public final class TokenDigests {

    private TokenDigests() {}

    /**
     * The SHA-256 of a token's UTF-8 bytes, as 64 lowercase hex digits.
     *
     * @param token the token
     * @return the hex digest, without the {@code sha256:} prefix
     */
    public static String sha256Hex(String token) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /**
     * One entry of {@code charter.scoped-tokens}.
     *
     * @param name the token's name
     * @param token the token
     * @param scopes the scopes it holds, separated by spaces
     * @return the entry: name, {@code sha256:} digest and scopes
     */
    public static String entry(String name, String token, String scopes) {
        return name + " sha256:" + sha256Hex(token) + " " + scopes;
    }
}
