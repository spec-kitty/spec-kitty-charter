package ai.speckitty.charter.packs.domain.facets;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * What a facet is for (I-1 spec §1.1): stating where guidance pertains, or scoping a value. Only an applicability facet
 * can be named by an applicability condition.
 */
public enum FacetUse {
    /** A facet that applicability conditions name. */
    APPLICABILITY("applicability"),
    /** A facet that scopes a value (E4), which no applicability condition may name. */
    VALUE_SCOPING("value-scoping");

    private final String token;

    FacetUse(String token) {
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
     * The use a pack's token names.
     *
     * @param token the token as written
     * @return the use, or empty for an unknown token
     */
    public static Optional<FacetUse> fromToken(String token) {
        Objects.requireNonNull(token, "token");
        return Arrays.stream(values())
                .filter(value -> value.token.equals(token))
                .findFirst();
    }
}
