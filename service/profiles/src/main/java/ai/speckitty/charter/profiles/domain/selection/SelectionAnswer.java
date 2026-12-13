package ai.speckitty.charter.profiles.domain.selection;

import java.util.List;
import java.util.Objects;

/**
 * What selection answers for a role (ADR-0069 decision 4, ADR-0078, I-1 §3.1): the picked profiles, an unsuitable pin,
 * or no match, and every profile it judged for the role.
 */
public sealed interface SelectionAnswer
        permits SelectionAnswer.Matched, SelectionAnswer.PinUnsuitable, SelectionAnswer.NoMatch {

    /**
     * Every profile that took the role (after the pin, the performer and the role fit), with what became of it, sorted by closure
     * position then id; empty for a step that names no role.
     *
     * @return the considered profiles
     */
    List<Considered> considered();

    /**
     * One or more profiles fill the role.
     *
     * @param picks the picked profiles: one, or every tied one sorted by closure position then id
     * @param tie whether more than one profile is answered
     * @param considered every profile judged for the role
     */
    record Matched(List<Pick> picks, boolean tie, List<Considered> considered) implements SelectionAnswer {

        /**
         * Copies the picks.
         *
         * @param picks the picked profiles
         * @param tie whether more than one is answered
         * @param considered every profile judged for the role
         * @throws IllegalArgumentException when there is no pick, or {@code tie} disagrees with their number
         */
        public Matched {
            picks = List.copyOf(picks);
            considered = List.copyOf(considered);
            if (picks.isEmpty() || tie != (picks.size() > 1)) {
                throw new IllegalArgumentException("A match holds one pick, or a tie of more than one.");
            }
        }
    }

    /**
     * The role is pinned to a profile in force that took it, and every candidate that took it is inapplicable in the asked
     * environment: no suitable allocation exists under the pin. The pin is the adopter's established allocation, so it
     * is reported as the role's constraint with its mark, and is never answered as a pick nor passed over for another
     * profile or the fallback (the Architect's ruling on #747, I-1 §3.1, ADR-0078 decision 4).
     *
     * @param pin the pinned profile, inapplicable, as it is considered
     * @param considered every profile judged for the role, the pinned one included, none of them answered
     */
    record PinUnsuitable(Considered pin, List<Considered> considered) implements SelectionAnswer {

        /**
         * Checks that the pin is considered and inapplicable, and copies the considered profiles.
         *
         * @param pin the pinned profile
         * @param considered every profile judged for the role
         * @throws IllegalArgumentException when the pin is not considered, or a considered profile is not set aside as
         *     inapplicable
         */
        public PinUnsuitable {
            Objects.requireNonNull(pin, "pin");
            considered = List.copyOf(considered);
            if (!considered.contains(pin)
                    || considered.stream().anyMatch(profile -> profile.outcome() != Considered.Outcome.INAPPLICABLE)) {
                throw new IllegalArgumentException(
                        "An unsuitable pin is a considered pinned profile, and every considered profile is inapplicable.");
            }
        }
    }

    /**
     * No profile fills the role and no fallback is answered.
     *
     * @param reason why no fallback is answered
     * @param considered every profile judged for the role, none of them answered
     */
    record NoMatch(Reason reason, List<Considered> considered) implements SelectionAnswer {

        /**
         * Checks the reason.
         *
         * @param reason why no fallback is answered
         * @param considered every profile judged for the role
         */
        public NoMatch {
            Objects.requireNonNull(reason, "reason");
            considered = List.copyOf(considered);
        }

        /** Why no fallback is answered (ADR-0068, ADR-0078 decision 4). */
        public enum Reason {
            /** No fallback profile is in force. */
            NO_FALLBACK,
            /** The role is operator, which never falls back: the fallback is agent-performed. */
            OPERATOR,
            /** The role is pinned to a human-performed profile, which never falls back. */
            PINNED_TO_HUMAN,
            /** The fallback in force is inapplicable in the asked environment, so it is never answered (I-1 §3.1). */
            FALLBACK_INAPPLICABLE
        }
    }
}
