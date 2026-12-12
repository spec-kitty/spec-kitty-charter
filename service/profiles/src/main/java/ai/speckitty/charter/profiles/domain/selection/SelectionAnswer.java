package ai.speckitty.charter.profiles.domain.selection;

import java.util.List;

/** What selection answers for a role (ADR-0069 decision 4, ADR-0078): the picked profiles, or no match. */
public sealed interface SelectionAnswer permits SelectionAnswer.Matched, SelectionAnswer.NoMatch {

    /**
     * One or more profiles fill the role.
     *
     * @param picks the picked profiles: one, or every tied one sorted by closure position then id
     * @param tie whether more than one profile is answered
     */
    record Matched(List<Pick> picks, boolean tie) implements SelectionAnswer {

        /**
         * Copies the picks.
         *
         * @param picks the picked profiles
         * @param tie whether more than one is answered
         * @throws IllegalArgumentException when there is no pick, or {@code tie} disagrees with their number
         */
        public Matched {
            picks = List.copyOf(picks);
            if (picks.isEmpty() || tie != (picks.size() > 1)) {
                throw new IllegalArgumentException("A match holds one pick, or a tie of more than one.");
            }
        }
    }

    /**
     * No profile fills the role and no fallback is answered.
     *
     * @param reason why no fallback is answered
     */
    record NoMatch(Reason reason) implements SelectionAnswer {

        /**
         * Checks the reason.
         *
         * @param reason why no fallback is answered
         */
        public NoMatch {
            java.util.Objects.requireNonNull(reason, "reason");
        }

        /** Why no fallback is answered (ADR-0068, ADR-0078 decision 4). */
        public enum Reason {
            /** No fallback profile is in force. */
            NO_FALLBACK,
            /** The role is operator, which never falls back: the fallback is agent-performed. */
            OPERATOR,
            /** The role is pinned to a human-performed profile, which never falls back. */
            PINNED_TO_HUMAN
        }
    }
}
