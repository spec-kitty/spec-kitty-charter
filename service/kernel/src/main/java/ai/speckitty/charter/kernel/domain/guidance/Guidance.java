package ai.speckitty.charter.kernel.domain.guidance;

import java.util.List;
import java.util.Objects;

/**
 * What a tactic, directive or styleguide says about where it pertains and how to weigh it (I-1): its applicability
 * conditions, a conjunction, and its considerations.
 *
 * @param applicability the conditions, in authored order; empty means the artifact pertains everywhere
 * @param considerations its considerations
 */
public record Guidance(List<ApplicabilityCondition> applicability, Considerations considerations) {

    /** The guidance of an artifact that states no condition and writes no consideration. */
    public static final Guidance NONE = new Guidance(List.of(), Considerations.NONE);

    /**
     * Copies the conditions.
     *
     * @param applicability the conditions
     * @param considerations the considerations
     */
    public Guidance {
        applicability = List.copyOf(applicability);
        Objects.requireNonNull(considerations, "considerations");
    }
}
