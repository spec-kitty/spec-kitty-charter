package ai.speckitty.charter.packs.fixtures;

import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Considerations;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import java.util.List;

/**
 * A language as a test writes it (I-1, A1): an ordinary {@code any_of} applicability condition on the writing pack's
 * own {@code language} facet.
 */
public final class LanguageApplicability {

    private LanguageApplicability() {}

    /**
     * The condition that the artifact pertains to any of the given languages.
     *
     * @param languages the language value ids, in authored order
     * @return the condition on the writing pack's own language facet
     */
    public static ApplicabilityCondition anyOf(String... languages) {
        return new ApplicabilityCondition(
                FacetReference.parse("language"), ApplicabilityCondition.Mode.ANY_OF, List.of(languages));
    }

    /**
     * Guidance whose only part is that condition.
     *
     * @param languages the language value ids, in authored order
     * @return the guidance, with no considerations
     */
    public static Guidance guidance(String... languages) {
        return new Guidance(List.of(anyOf(languages)), Considerations.NONE);
    }
}
