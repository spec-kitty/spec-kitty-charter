package ai.speckitty.charter.kernel.domain.guidance;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The three states of a directive's allowances (D10, I-1 spec §1.5): unspecified, explicitly none declared, or
 * specified. None declared says only that the author declared no allowance: it does not establish that no governing
 * authority can authorise an exception, and it attests nothing.
 */
public sealed interface Allowances {

    /** The allowances of a directive that says nothing about them. */
    Allowances UNSPECIFIED = new Unspecified();

    /**
     * The state's token, as the contract writes it.
     *
     * @return {@code unspecified}, {@code none_declared} or {@code specified}
     */
    String state();

    /** The author said nothing about allowances. */
    record Unspecified() implements Allowances {

        @Override
        public String state() {
            return "unspecified";
        }
    }

    /**
     * The author declared that the directive has no allowance.
     *
     * @param note the author's note, when written
     * @param ref the source it cites, when written
     */
    record NoneDeclared(Optional<String> note, Optional<String> ref) implements Allowances {

        /**
         * Checks the parts.
         *
         * @param note the note
         * @param ref the source
         */
        public NoneDeclared {
            Objects.requireNonNull(note, "note");
            Objects.requireNonNull(ref, "ref");
        }

        @Override
        public String state() {
            return "none_declared";
        }
    }

    /**
     * The author listed the allowances.
     *
     * @param allowances the allowances, in authored order, at least one
     */
    record Specified(List<String> allowances) implements Allowances {

        /**
         * Copies the list.
         *
         * @param allowances the allowances
         * @throws IllegalArgumentException when the list is empty
         */
        public Specified {
            allowances = List.copyOf(allowances);
            if (allowances.isEmpty()) {
                throw new IllegalArgumentException("Specified allowances list at least one.");
            }
        }

        @Override
        public String state() {
            return "specified";
        }
    }
}
