package ai.speckitty.charter.packs.infra.api;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The bearer tokens the service accepts (ADR-0087): the local profile's one token, {@code charter.token}, which holds
 * every scope, and the scoped tokens a deployer configures beside it. No two share a name or a digest, so a presented
 * credential is at most one of them.
 */
public final class AccessTokens {

    /** The name the audit log gives the token of {@code charter.token}; no configured token may take it. */
    public static final String LOCAL_TOKEN_NAME = "charter-token";

    private final List<AccessToken> tokens;

    private AccessTokens(List<AccessToken> tokens) {
        this.tokens = List.copyOf(tokens);
    }

    /**
     * The tokens of a list.
     *
     * @param tokens the tokens, at least one
     * @return the set of tokens
     * @throws IllegalArgumentException when the list is empty or two tokens share a name or a digest
     */
    public static AccessTokens of(List<AccessToken> tokens) {
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("at least one token is needed");
        }
        Set<String> names = new HashSet<>();
        for (int i = 0; i < tokens.size(); i++) {
            AccessToken token = tokens.get(i);
            if (!names.add(token.name())) {
                throw new IllegalArgumentException("two tokens are named " + token.name());
            }
            for (int j = 0; j < i; j++) {
                if (tokens.get(j).sameDigestAs(token)) {
                    throw new IllegalArgumentException(
                            "the tokens " + tokens.get(j).name() + " and " + token.name() + " are the same token");
                }
            }
        }
        return new AccessTokens(tokens);
    }

    /**
     * The local profile's one token, holding every scope, under {@link #LOCAL_TOKEN_NAME}.
     *
     * @param secret the token
     * @return the set holding that token alone
     */
    public static AccessTokens local(String secret) {
        return of(List.of(localToken(secret)));
    }

    /**
     * The token of {@code charter.token}: every scope, under {@link #LOCAL_TOKEN_NAME}.
     *
     * @param secret the token
     * @return the holder
     */
    public static AccessToken localToken(String secret) {
        return AccessToken.ofSecret(LOCAL_TOKEN_NAME, secret, EnumSet.allOf(AccessScope.class));
    }

    /**
     * The token a credential is. Every token is compared, whichever matches, so the time taken does not tell which.
     *
     * @param presented the credential the client sent, or {@code null} when it sent none
     * @return the token; empty when the credential is none of them
     */
    public Optional<AccessToken> match(@Nullable String presented) {
        AccessToken found = null;
        for (AccessToken token : tokens) {
            if (token.matches(presented)) {
                found = token;
            }
        }
        return Optional.ofNullable(found);
    }

    /**
     * The tokens, in the order configured.
     *
     * @return an unmodifiable list
     */
    public List<AccessToken> tokens() {
        return tokens;
    }

    /**
     * The form that names the tokens and never a digest.
     *
     * @return {@code AccessTokens[...]}
     */
    @Override
    public String toString() {
        return "AccessTokens" + tokens;
    }
}
