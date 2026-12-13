package ai.speckitty.charter.activations.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * What an effective read serves beyond its default body (I-1, J5): the values of its repeatable {@code include}, in the
 * order the contract's enum declares them, which is the order a link repeats them and a tag digests them.
 */
public enum Include {

    /** Each guided item's considerations, and a directive item's explicit allowances. */
    CONSIDERATIONS("considerations"),

    /** Each item's body, the envelope its {@code artifact} link answers, for a kind the templated pack read serves. */
    BODY("body");

    private final String token;

    Include(String token) {
        this.token = token;
    }

    /**
     * The value as the query writes it.
     *
     * @return the token
     */
    public String token() {
        return token;
    }

    /**
     * The value a query token names.
     *
     * @param token the token, as written
     * @return the value; empty for a token the contract does not declare
     */
    public static Optional<Include> fromToken(String token) {
        return Arrays.stream(values())
                .filter(value -> value.token.equals(token))
                .findFirst();
    }
}
