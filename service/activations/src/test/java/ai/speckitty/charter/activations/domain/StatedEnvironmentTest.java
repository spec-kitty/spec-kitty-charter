package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.Applicability.Condition;
import ai.speckitty.charter.activations.domain.Applicability.Mode;
import ai.speckitty.charter.activations.domain.Applicability.Outcome;
import ai.speckitty.charter.activations.domain.Applicability.Reason;
import ai.speckitty.charter.activations.domain.StatedEnvironment.Classification;
import ai.speckitty.charter.activations.domain.StatedEnvironment.Origin;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The environment of a read (I-1 spec §2, §3, §8): statements resolved against the closure's facets, request facts
 * classified against established ones, and conditions evaluated as a strong Kleene conjunction.
 */
class StatedEnvironmentTest {

    private static final FacetIndex.Facet ACTIVITY = new FacetIndex.Facet(
            "foundation::activity", false, List.of("analysis", "implementation", "review"), Set.of());
    private static final FacetIndex.Facet MEDIUM = new FacetIndex.Facet(
            "foundation::medium", true, List.of("human-facing-text", "source-code", "slides"), Set.of("slides"));
    private static final FacetIndex.Facet BOOK_ACTIVITY =
            new FacetIndex.Facet("book::activity", false, List.of("drafting"), Set.of());
    private static final FacetIndex.Facet LANGUAGE =
            new FacetIndex.Facet("foundation::language", true, List.of("java"), Set.of());
    private static final FacetIndex INDEX = new FacetIndex(List.of(ACTIVITY, MEDIUM, LANGUAGE));

    @Test
    void eachStatementTheClosureCannotResolveIsOneFaultWithItsCode() {
        StatedEnvironment.Resolved resolved = StatedEnvironment.resolve(
                Map.of(
                        "nowhere", List.of("x"),
                        "foundation::activity", List.of("analysis", "review"),
                        "medium", List.of("pdf"),
                        "language", List.of("java")),
                INDEX);

        assertThat(resolved.faults())
                .extracting(StatedEnvironment.Fault::code)
                .containsExactlyInAnyOrder(
                        StatedEnvironment.FACET_UNKNOWN,
                        StatedEnvironment.VALUE_CARDINALITY,
                        StatedEnvironment.VALUE_UNKNOWN);
        assertThat(resolved.facts())
                .as("a language is an ordinary facet: its statement resolves as any other's")
                .containsOnlyKeys("foundation::language");
    }

    @Test
    void aBareNameResolvesWhenOneFacetHasItAndIsAmbiguousOtherwise() {
        assertThat(StatedEnvironment.resolve(Map.of("medium", List.of("source-code")), INDEX)
                        .facts())
                .containsOnlyKeys("foundation::medium");
        FacetIndex two = new FacetIndex(List.of(ACTIVITY, BOOK_ACTIVITY));
        assertThat(StatedEnvironment.resolve(Map.of("activity", List.of("drafting")), two)
                        .faults())
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.code()).isEqualTo(StatedEnvironment.FACET_AMBIGUOUS);
                    assertThat(fault.detail()).contains("book::activity", "foundation::activity");
                });
        assertThat(StatedEnvironment.resolve(Map.of("medium", List.of("slides")), INDEX)
                        .faults())
                .as("a value two unrelated packs add is ambiguous")
                .extracting(StatedEnvironment.Fault::code)
                .containsExactly(StatedEnvironment.FACET_AMBIGUOUS);
    }

    @Test
    void requestFactsAreSupplementsRefinementsOrContradictions() {
        Map<String, List<String>> established =
                Map.of("foundation::medium", List.of("human-facing-text", "source-code"), "gone::facet", List.of("x"));

        StatedEnvironment refined =
                StatedEnvironment.of(established, Map.of("foundation::medium", List.of("source-code")), INDEX);
        assertThat(refined.facts())
                .extracting(
                        StatedEnvironment.Fact::facet,
                        StatedEnvironment.Fact::origin,
                        StatedEnvironment.Fact::classification)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                "foundation::medium", Origin.ESTABLISHED, Classification.ESTABLISHED),
                        org.assertj.core.groups.Tuple.tuple(
                                "foundation::medium", Origin.REQUEST, Classification.REFINEMENT),
                        org.assertj.core.groups.Tuple.tuple(
                                "gone::facet", Origin.ESTABLISHED, Classification.UNRESOLVED));
        assertThat(refined.stated("foundation::medium")).containsExactly("source-code");
        assertThat(refined.stated("gone::facet"))
                .as("an unresolved fact is unstated")
                .isEmpty();

        StatedEnvironment supplemented =
                StatedEnvironment.of(established, Map.of("foundation::activity", List.of("review")), INDEX);
        assertThat(supplemented.facts())
                .filteredOn(fact -> fact.facet().equals("foundation::activity"))
                .extracting(StatedEnvironment.Fact::classification)
                .containsExactly(Classification.SUPPLEMENT);

        StatedEnvironment contradicted =
                StatedEnvironment.of(established, Map.of("foundation::medium", List.of("slides")), INDEX);
        assertThat(contradicted.contradicted("foundation::medium")).isTrue();
        assertThat(contradicted.stated("foundation::medium"))
                .as("neither value is chosen")
                .isEmpty();
        assertThat(contradicted.facts())
                .filteredOn(fact -> fact.facet().equals("foundation::medium"))
                .extracting(StatedEnvironment.Fact::classification)
                .containsOnly(Classification.CONTRADICTION);
    }

    @Test
    void conditionsAreAStrongKleeneConjunctionInFacetOrder() {
        Condition implementing = new Condition("foundation::activity", Mode.ANY_OF, List.of("implementation"));
        Condition noSlides = new Condition("foundation::medium", Mode.NONE_OF, List.of("slides"));

        StatedEnvironment designing =
                StatedEnvironment.of(Map.of(), Map.of("foundation::activity", List.of("analysis")), INDEX);
        Applicability failed = Applicability.evaluate(List.of(noSlides, implementing), designing, INDEX);
        assertThat(failed.outcome()).as("a failure wins over an open condition").isEqualTo(Outcome.INAPPLICABLE);
        assertThat(failed.failed()).singleElement().satisfies(fail -> {
            assertThat(fail.facet()).isEqualTo("foundation::activity");
            assertThat(fail.stated()).containsExactly("analysis");
            assertThat(fail.origin()).isEqualTo(Origin.REQUEST);
        });
        assertThat(failed.open()).singleElement().satisfies(open -> {
            assertThat(open.reason()).isEqualTo(Reason.UNSTATED);
            assertThat(open.values()).containsExactly("human-facing-text", "source-code", "slides");
        });

        StatedEnvironment implementingOnly =
                StatedEnvironment.of(Map.of(), Map.of("foundation::activity", List.of("implementation")), INDEX);
        assertThat(Applicability.evaluate(List.of(noSlides, implementing), implementingOnly, INDEX)
                        .outcome())
                .isEqualTo(Outcome.UNDETERMINED);

        StatedEnvironment full = StatedEnvironment.of(
                Map.of("foundation::medium", List.of("source-code")),
                Map.of("foundation::activity", List.of("implementation")),
                INDEX);
        assertThat(Applicability.evaluate(List.of(noSlides, implementing), full, INDEX)
                        .outcome())
                .isEqualTo(Outcome.APPLICABLE);

        assertThat(Applicability.evaluate(List.of(), StatedEnvironment.NONE, INDEX))
                .isSameAs(Applicability.UNCONDITIONED);
    }

    @Test
    void aManyFacetConditionHoldsWhenTheStatedSetMeetsItsValues() {
        Condition text = new Condition("foundation::medium", Mode.ANY_OF, List.of("human-facing-text"));
        StatedEnvironment both = StatedEnvironment.of(
                Map.of("foundation::medium", List.of("human-facing-text", "source-code")), Map.of(), INDEX);

        assertThat(Applicability.evaluate(List.of(text), both, INDEX).outcome()).isEqualTo(Outcome.APPLICABLE);
        assertThat(Applicability.evaluate(
                                List.of(new Condition("foundation::medium", Mode.NONE_OF, List.of("source-code"))),
                                both,
                                INDEX)
                        .outcome())
                .isEqualTo(Outcome.INAPPLICABLE);
    }
}
