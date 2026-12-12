package ai.speckitty.charter.packs.infra.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One bearer token the service accepts (ADR-0087), held as its SHA-256 digest and never as text, with the name the audit
 * log knows it by and the scopes it holds. A presented credential is hashed and compared with
 * {@link MessageDigest#isEqual}, so the time a comparison takes depends neither on the content of the credential nor on
 * its length. {@link #toString} names the token and its scopes, never its digest, so a log line, an exception message or
 * a debugger that prints the holder shows no secret.
 */
public final class AccessToken {

    /** The length of a SHA-256 digest, in bytes. */
    public static final int DIGEST_BYTES = 32;

    private final String name;
    private final byte[] digest;
    private final Set<AccessScope> scopes;

    private AccessToken(String name, byte[] digest, Collection<AccessScope> scopes) {
        if (digest.length != DIGEST_BYTES) {
            throw new IllegalArgumentException("a token digest is " + DIGEST_BYTES + " bytes");
        }
        if (scopes.isEmpty()) {
            throw new IllegalArgumentException("the token " + name + " holds no scope");
        }
        this.name = name;
        this.digest = digest.clone();
        this.scopes = Set.copyOf(EnumSet.copyOf(scopes));
    }

    /**
     * A holder of {@code secret}. The secret itself is not kept.
     *
     * @param name the name the audit log knows the token by
     * @param secret the token, as the deployer generated it
     * @param scopes the scopes it holds; at least one
     * @return the holder
     * @throws IllegalArgumentException when {@code scopes} is empty
     */
    public static AccessToken ofSecret(String name, String secret, Collection<AccessScope> scopes) {
        return new AccessToken(name, sha256(secret), scopes);
    }

    /**
     * A holder of the token whose SHA-256 digest is {@code digest}, as a configured list gives it.
     *
     * @param name the name the audit log knows the token by
     * @param digest the SHA-256 digest of the token's UTF-8 bytes
     * @param scopes the scopes it holds; at least one
     * @return the holder
     * @throws IllegalArgumentException when the digest is not 32 bytes or {@code scopes} is empty
     */
    public static AccessToken ofDigest(String name, byte[] digest, Collection<AccessScope> scopes) {
        return new AccessToken(name, digest, scopes);
    }

    /**
     * The name the audit log knows the token by.
     *
     * @return the configured name
     */
    public String name() {
        return name;
    }

    /**
     * The scopes the token holds.
     *
     * @return an unmodifiable, non-empty set
     */
    public Set<AccessScope> scopes() {
        return scopes;
    }

    /**
     * The scopes the token holds, as the contract spells them, in the order of {@link AccessScope}.
     *
     * @return the role names
     */
    public List<String> scopeNames() {
        return EnumSet.copyOf(scopes).stream().map(AccessScope::wire).toList();
    }

    /**
     * Whether the token holds every scope of {@code required}.
     *
     * @param required the scopes an operation requires; empty for any valid token
     * @return {@code true} when none is missing
     */
    public boolean holdsAll(Set<AccessScope> required) {
        return scopes.containsAll(required);
    }

    /**
     * Whether {@code presented} is this token.
     *
     * @param presented the credential the client sent, or {@code null} when it sent none
     * @return {@code true} only when the credential's digest equals the token's
     */
    public boolean matches(@Nullable String presented) {
        return presented != null && MessageDigest.isEqual(digest, sha256(presented));
    }

    /**
     * Whether this token and {@code other} are the same token, whatever their names.
     *
     * @param other another token
     * @return {@code true} when their digests are equal
     */
    public boolean sameDigestAs(AccessToken other) {
        return MessageDigest.isEqual(digest, other.digest);
    }

    /**
     * The form that names the token and never its digest.
     *
     * @return {@code AccessToken[name, scopes]}
     */
    @Override
    public String toString() {
        return "AccessToken[" + name + ", " + scopeNames() + "]";
    }

    /**
     * The SHA-256 digest of a text's UTF-8 bytes.
     *
     * @param text the text
     * @return the 32-byte digest
     */
    static byte[] sha256(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform provides SHA-256.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
