package ai.speckitty.charter.kernel.domain.guidance;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One actor-interpretable statement of a considerations section (D7, I-1 spec §1.4). Charter serves it and never
 * interprets it.
 *
 * @param text the statement
 * @param basis where the statement comes from, when stated
 * @param ref the source it cites, when stated
 * @param id the id other entries of the same block refer to it by, when given
 * @param addresses on a mitigation, the ids of the disadvantages or resisting forces it addresses, in authored order
 * @param artefact on an alternative, the artifact it names, when it names one
 */
public record Consideration(
        String text,
        Optional<Basis> basis,
        Optional<String> ref,
        Optional<String> id,
        List<String> addresses,
        Optional<String> artefact) {

    /** Where a statement comes from. */
    public enum Basis {
        /** Stated by the source it cites. */
        SOURCE_STATED("source-stated"),
        /** Current practice, stated by the author. */
        CURRENT("current"),
        /** Derived, and not confirmed by the author. */
        DERIVED("derived");

        private final String token;

        Basis(String token) {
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
         * The basis a pack's token names.
         *
         * @param token the token as written
         * @return the basis, or empty for an unknown token
         */
        public static Optional<Basis> fromToken(String token) {
            return Arrays.stream(values())
                    .filter(basis -> basis.token.equals(token))
                    .findFirst();
        }
    }

    /**
     * Checks the parts.
     *
     * @param text the statement
     * @param basis where it comes from
     * @param ref the source it cites
     * @param id its id within the block
     * @param addresses the ids it addresses
     * @param artefact the artifact it names
     * @throws IllegalArgumentException when the text is blank
     */
    public Consideration {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(basis, "basis");
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(id, "id");
        addresses = List.copyOf(addresses);
        Objects.requireNonNull(artefact, "artefact");
        if (text.isBlank()) {
            throw new IllegalArgumentException("A consideration needs a text.");
        }
    }
}
