package ai.speckitty.charter.packs.domain.facets;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** How many values of a facet one environment can state (I-1 spec §1.1): exactly one, or a set. */
public enum FacetCardinality {
    /** One value at a time, such as the kind of activity under way. */
    ONE("one"),
    /** A set of values, such as the media a piece of work produces. */
    MANY("many");

    private final String token;

    FacetCardinality(String token) {
        this.token = token;
    }

    /**
     * The token as a pack writes it.
     *
     * @return the token
     */
    public String token() {
        return token;
    }

    /**
     * The cardinality a pack's token names.
     *
     * @param token the token as written
     * @return the cardinality, or empty for an unknown token
     */
    public static Optional<FacetCardinality> fromToken(String token) {
        Objects.requireNonNull(token, "token");
        return Arrays.stream(values())
                .filter(value -> value.token.equals(token))
                .findFirst();
    }
}
