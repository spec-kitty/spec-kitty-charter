package ai.speckitty.charter.profiles.domain.selection;

import java.util.Objects;

/**
 * A profile a selection judged for the role, with what became of it (I-1 §3.1: an inapplicable candidate is shown, not
 * hidden).
 *
 * @param profileId the profile's id
 * @param pack the pack that holds it
 * @param applicable its mark in the asked environment
 * @param outcome what selection made of it
 */
public record Considered(String profileId, String pack, Applicable applicable, Outcome outcome) {

    /** What selection made of a considered profile. */
    public enum Outcome {
        /** It is answered. */
        PICKED,
        /**
         * It fits, and another candidate came first: a better mark, role fit, depth or priority; a pinned profile a
         * deeper specialization came before is outranked, whatever its mark.
         */
        OUTRANKED,
        /** Its conditions fail in the asked environment, so it is never answered; never the pinned profile. */
        INAPPLICABLE
    }

    /**
     * Checks that every part is present.
     *
     * @param profileId the profile's id
     * @param pack the pack that holds it
     * @param applicable its mark
     * @param outcome what selection made of it
     */
    public Considered {
        Objects.requireNonNull(profileId, "profileId");
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(applicable, "applicable");
        Objects.requireNonNull(outcome, "outcome");
    }
}
