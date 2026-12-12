package ai.speckitty.charter.packs.domain.guidance;

import ai.speckitty.charter.packs.domain.facets.FacetReference;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One applicability condition (I-1 spec §1.3): a facet and the values under which the artifact pertains
 * ({@code any_of}) or does not ({@code none_of}). An artifact's conditions are a conjunction. A condition states
 * pertinence only, never a force.
 *
 * @param facet the facet, as written: bare for the pack's own facet, {@code <pack>::<id>} for another pack's
 * @param mode whether the values are those under which the artifact pertains or those under which it does not
 * @param values the value ids, in authored order
 */
public record ApplicabilityCondition(FacetReference facet, Mode mode, List<String> values) {

    /** How a condition's values are read. */
    public enum Mode {
        /** The artifact pertains when the stated value (or, for a many facet, a stated value) is among them. */
        ANY_OF("any_of"),
        /** The artifact pertains when no stated value is among them. */
        NONE_OF("none_of");

        private final String token;

        Mode(String token) {
            this.token = token;
        }

        /**
         * The key as a pack writes it.
         *
         * @return the token
         */
        public String token() {
            return token;
        }

        /**
         * The mode a pack's key names.
         *
         * @param token the key as written
         * @return the mode, or empty for an unknown key
         */
        public static Optional<Mode> fromToken(String token) {
            return Arrays.stream(values())
                    .filter(mode -> mode.token.equals(token))
                    .findFirst();
        }
    }

    /**
     * Checks the parts.
     *
     * @param facet the facet
     * @param mode how the values are read
     * @param values the value ids
     */
    public ApplicabilityCondition {
        Objects.requireNonNull(facet, "facet");
        Objects.requireNonNull(mode, "mode");
        values = List.copyOf(values);
    }
}
