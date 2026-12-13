package ai.speckitty.charter.profiles.domain.selection;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A candidate's mark in the environment a selection was asked in (I-1 D3, A2), as the activation's marking computes
 * it for any item: its outcome, the conditions that fail and the ones that are open, and, for a profile a conditional
 * overrider decides (L22), the overrider that replaces it or may replace it. A profile that writes no conditions and
 * that no overrider decides has none, and is applicable.
 *
 * @param outcome the outcome
 * @param failed the conditions that fail, by facet
 * @param open the conditions that are open, by facet
 * @param replacedBy the overrider with conditions that applies, and so replaces the profile here: it is then
 *     inapplicable
 * @param replacementUndetermined the overrider with conditions that may replace the profile, with its open conditions
 */
public record ConditionMark(
        Applicable outcome,
        List<Failed> failed,
        List<Open> open,
        Optional<Replacement> replacedBy,
        Optional<PendingReplacement> replacementUndetermined) {

    /**
     * Checks and copies the parts.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     * @param replacedBy the overrider that replaces the profile
     * @param replacementUndetermined the overrider that may replace it
     */
    public ConditionMark {
        Objects.requireNonNull(outcome, "outcome");
        failed = List.copyOf(failed);
        open = List.copyOf(open);
        Objects.requireNonNull(replacedBy, "replacedBy");
        Objects.requireNonNull(replacementUndetermined, "replacementUndetermined");
    }

    /**
     * A mark that no overrider decides.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     */
    public ConditionMark(Applicable outcome, List<Failed> failed, List<Open> open) {
        this(outcome, failed, open, Optional.empty(), Optional.empty());
    }

    /**
     * An overrider, as an artifact reference.
     *
     * @param kind its kind, as its wire token
     * @param id its declared id
     */
    public record Replacement(String kind, String id) {

        /**
         * Checks the parts.
         *
         * @param kind the kind
         * @param id the id
         */
        public Replacement {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(id, "id");
        }
    }

    /**
     * An overrider that may replace the profile, and its conditions that are open.
     *
     * @param overrider the overrider
     * @param open its open conditions
     */
    public record PendingReplacement(Replacement overrider, List<Open> open) {

        /**
         * Checks and copies the parts.
         *
         * @param overrider the overrider
         * @param open its open conditions
         */
        public PendingReplacement {
            Objects.requireNonNull(overrider, "overrider");
            open = List.copyOf(open);
        }
    }

    /**
     * A condition that fails.
     *
     * @param facet the facet
     * @param mode how the condition reads its values, as its wire token ({@code any_of} or {@code none_of})
     * @param expected the values the condition names
     * @param stated the values the environment states
     * @param origin where the stated values come from, as its wire token
     */
    public record Failed(String facet, String mode, List<String> expected, List<String> stated, String origin) {

        /**
         * Checks and copies the parts.
         *
         * @param facet the facet
         * @param mode the mode
         * @param expected the condition's values
         * @param stated the stated values
         * @param origin their origin
         */
        public Failed {
            Objects.requireNonNull(facet, "facet");
            Objects.requireNonNull(mode, "mode");
            expected = List.copyOf(expected);
            stated = List.copyOf(stated);
            Objects.requireNonNull(origin, "origin");
        }
    }

    /**
     * A condition that is open: its facet is unstated or contradicted.
     *
     * @param facet the facet
     * @param reason why it is open, as its wire token ({@code unstated} or {@code contradicted})
     * @param values the facet's declared values, so an actor can state one
     */
    public record Open(String facet, String reason, List<String> values) {

        /**
         * Checks and copies the parts.
         *
         * @param facet the facet
         * @param reason why it is open
         * @param values the declared values
         */
        public Open {
            Objects.requireNonNull(facet, "facet");
            Objects.requireNonNull(reason, "reason");
            values = List.copyOf(values);
        }
    }
}
