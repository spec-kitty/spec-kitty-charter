package ai.speckitty.charter.web;

import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.io.Serial;
import java.util.List;

/**
 * A request body that breaks its operation's schema, refused before anything else of the request is judged: the
 * {@code 400} problem without a code whose {@code violations} name each breach at its JSON Pointer (J11), answered by
 * {@link ProblemHandler}. A body guard throws it with every breach it found, so a client fixes the body in one round
 * trip.
 */
public final class InvalidBody extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The breaches, in the order the guard found them. */
    @SuppressWarnings("serial") // An immutable list of records; a refusal is never serialized.
    private final List<RefusalViolation> violations;

    /**
     * A refusal of a body.
     *
     * @param violations the breaches, at least one
     * @throws IllegalArgumentException when there are none
     */
    public InvalidBody(List<RefusalViolation> violations) {
        super("The request body breaks its schema in " + violations.size() + " place(s).", null, false, false);
        if (violations.isEmpty()) {
            throw new IllegalArgumentException("an invalid body names at least one violation");
        }
        this.violations = List.copyOf(violations);
    }

    /**
     * The breaches.
     *
     * @return the violations, in the order they were found
     */
    public List<RefusalViolation> violations() {
        return violations;
    }
}
