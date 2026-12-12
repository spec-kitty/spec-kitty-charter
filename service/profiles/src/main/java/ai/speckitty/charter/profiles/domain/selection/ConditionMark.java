package ai.speckitty.charter.profiles.domain.selection;

import java.util.List;
import java.util.Objects;

/**
 * A candidate's mark in the environment a selection was asked in (I-1 D3, A2), as the activation's marking computes
 * it for any item: its outcome, the conditions that fail and the ones that are open. A profile that writes no
 * conditions has none, and is applicable.
 *
 * @param outcome the outcome
 * @param failed the conditions that fail, by facet
 * @param open the conditions that are open, by facet
 */
public record ConditionMark(Applicable outcome, List<Failed> failed, List<Open> open) {

    /**
     * Checks and copies the parts.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     */
    public ConditionMark {
        Objects.requireNonNull(outcome, "outcome");
        failed = List.copyOf(failed);
        open = List.copyOf(open);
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
