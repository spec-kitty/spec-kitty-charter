package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.activations.domain.Applicability.Condition;
import ai.speckitty.charter.activations.domain.Applicability.Mode;
import ai.speckitty.charter.activations.domain.Applicability.Outcome;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The marking of conditionally overridden items (I-1 spec §3.2, L22): each branch of the rule, several overriders, a
 * chain, and an item that writes no condition of its own.
 */
class EnvironmentMarkingTest {

    private static final String ACTIVITY = "foundation::activity";
    private static final String LANGUAGE = "foundation::language";
    private static final FacetIndex INDEX = new FacetIndex(List.of(
            new FacetIndex.Facet(ACTIVITY, false, List.of("analysis", "implementation", "review"), Set.of()),
            new FacetIndex.Facet(LANGUAGE, true, List.of("java", "python"), Set.of())));

    private static final ArtifactRef GENERAL = new ArtifactRef(ArtifactKind.STYLEGUIDE, "general");
    private static final ArtifactRef SPECIAL = new ArtifactRef(ArtifactKind.STYLEGUIDE, "special");
    private static final ArtifactRef OTHER = new ArtifactRef(ArtifactKind.STYLEGUIDE, "other");
    private static final ArtifactRef TOP = new ArtifactRef(ArtifactKind.STYLEGUIDE, "top");

    private static final Condition IMPLEMENTING = new Condition(ACTIVITY, Mode.ANY_OF, List.of("implementation"));
    private static final Condition REVIEWING = new Condition(ACTIVITY, Mode.ANY_OF, List.of("review"));
    private static final Condition JAVA = new Condition(LANGUAGE, Mode.ANY_OF, List.of("java"));

    private final Map<ArtifactRef, List<Condition>> conditions = new LinkedHashMap<>();
    private final Map<ArtifactRef, List<ArtifactRef>> overriders = new LinkedHashMap<>();

    private EnvironmentMarking mark(Map<String, List<String>> request) {
        List<ArtifactRef> inForce = List.of(GENERAL, OTHER, SPECIAL, TOP);
        return EnvironmentMarking.of(inForce, inputs(request));
    }

    private EnvironmentMarking.Inputs inputs(Map<String, List<String>> request) {
        return new EnvironmentMarking.Inputs(
                ref -> conditions.getOrDefault(ref, List.of()),
                ref -> overriders.getOrDefault(ref, List.of()),
                StatedEnvironment.of(Map.of(), request, INDEX),
                INDEX);
    }

    private Applicability markOf(ArtifactRef item, Map<String, List<String>> request) {
        Optional<Applicability> one = EnvironmentMarking.markOne(item, inputs(request));
        assertThat(one)
                .as("markOne agrees with the whole marking")
                .isEqualTo(mark(request).markOf(item));
        return one.orElseThrow();
    }

    @Test
    void anApplicableOverriderReplacesTheTargetWhichKeepsItsOwnConditions() {
        conditions.put(GENERAL, List.of(JAVA));
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));

        Applicability mark = markOf(GENERAL, Map.of(ACTIVITY, List.of("implementation")));

        assertThat(mark.outcome()).isEqualTo(Outcome.INAPPLICABLE);
        assertThat(mark.replacedBy()).contains(SPECIAL);
        assertThat(mark.replacementUndetermined()).isEmpty();
        assertThat(mark.failed()).isEmpty();
        assertThat(mark.open())
                .as("the target's own open condition keeps its meaning")
                .singleElement()
                .satisfies(open -> assertThat(open.facet()).isEqualTo(LANGUAGE));
        assertThat(mark(Map.of(ACTIVITY, List.of("implementation"))).inapplicable())
                .containsExactly(GENERAL);
    }

    @Test
    void anInapplicableOverriderLeavesTheTargetToItsOwnConditions() {
        conditions.put(GENERAL, List.of(JAVA));
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));

        Applicability applicable = markOf(GENERAL, Map.of(ACTIVITY, List.of("analysis"), LANGUAGE, List.of("java")));
        Applicability failed = markOf(GENERAL, Map.of(ACTIVITY, List.of("analysis"), LANGUAGE, List.of("python")));

        assertThat(applicable)
                .isEqualTo(Applicability.evaluate(
                        List.of(JAVA),
                        StatedEnvironment.of(
                                Map.of(), Map.of(ACTIVITY, List.of("analysis"), LANGUAGE, List.of("java")), INDEX),
                        INDEX));
        assertThat(applicable.outcome()).isEqualTo(Outcome.APPLICABLE);
        assertThat(failed.outcome()).isEqualTo(Outcome.INAPPLICABLE);
        assertThat(failed.replacedBy()).isEmpty();
    }

    @Test
    void anUndeterminedOverriderLeavesTheTargetUndeterminedNamingItsOpenConditions() {
        conditions.put(GENERAL, List.of(JAVA));
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));

        Applicability mark = markOf(GENERAL, Map.of(LANGUAGE, List.of("java")));

        assertThat(mark.outcome()).isEqualTo(Outcome.UNDETERMINED);
        assertThat(mark.open()).isEmpty();
        assertThat(mark.replacementUndetermined()).hasValueSatisfying(pending -> {
            assertThat(pending.overrider()).isEqualTo(SPECIAL);
            assertThat(pending.open()).singleElement().satisfies(open -> {
                assertThat(open.facet()).isEqualTo(ACTIVITY);
                assertThat(open.reason()).isEqualTo(Applicability.Reason.UNSTATED);
                assertThat(open.values()).containsExactly("analysis", "implementation", "review");
            });
        });
    }

    @Test
    void anUndeterminedOverriderDoesNotSaveATargetItsOwnConditionsMakeInapplicable() {
        conditions.put(GENERAL, List.of(JAVA));
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));

        Applicability mark = markOf(GENERAL, Map.of(LANGUAGE, List.of("python")));

        assertThat(mark.outcome()).isEqualTo(Outcome.INAPPLICABLE);
        assertThat(mark.replacementUndetermined()).isEmpty();
        assertThat(mark.failed())
                .singleElement()
                .satisfies(failed -> assertThat(failed.facet()).isEqualTo(LANGUAGE));
    }

    @Test
    void aTargetWithoutConditionsIsMarkedOnlyWhenAnOverriderDecidesIt() {
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));

        assertThat(mark(Map.of(ACTIVITY, List.of("analysis"))).markOf(GENERAL))
                .as("its overrider does not apply: it applies, and carries no mark")
                .isEmpty();
        assertThat(markOf(GENERAL, Map.of(ACTIVITY, List.of("implementation"))).replacedBy())
                .contains(SPECIAL);
        assertThat(markOf(GENERAL, Map.of()).outcome()).isEqualTo(Outcome.UNDETERMINED);
    }

    @Test
    void ofSeveralOverridersTheFirstApplicableReplacesElseTheFirstUndeterminedIsNamed() {
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        conditions.put(OTHER, List.of(REVIEWING, JAVA));
        overriders.put(GENERAL, List.of(OTHER, SPECIAL));

        assertThat(markOf(GENERAL, Map.of(ACTIVITY, List.of("implementation"))).replacedBy())
                .as("the second applies though the first is inapplicable")
                .contains(SPECIAL);
        assertThat(markOf(GENERAL, Map.of(ACTIVITY, List.of("review"), LANGUAGE, List.of("java")))
                        .replacedBy())
                .as("with review and java the first applies, and is named")
                .contains(OTHER);
        assertThat(markOf(GENERAL, Map.of(ACTIVITY, List.of("review")))
                        .replacementUndetermined()
                        .map(Applicability.PendingReplacement::overrider))
                .as("none applies, the first undetermined one is named")
                .contains(OTHER);
        assertThat(mark(Map.of(ACTIVITY, List.of("analysis"))).markOf(GENERAL))
                .as("every overrider inapplicable: judged on its own, unconditioned")
                .isEmpty();
    }

    @Test
    void anOverriderIsJudgedByItsOwnFinalMarkSoAChainIsJudgedFromItsTop() {
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        conditions.put(TOP, List.of(JAVA));
        overriders.put(GENERAL, List.of(SPECIAL));
        overriders.put(SPECIAL, List.of(TOP));

        EnvironmentMarking marking = mark(Map.of(ACTIVITY, List.of("implementation"), LANGUAGE, List.of("java")));

        assertThat(marking.markOf(SPECIAL).orElseThrow().replacedBy()).contains(TOP);
        assertThat(marking.markOf(GENERAL))
                .as("its overrider is itself replaced, so it is judged on its own: unconditioned")
                .isEmpty();
        assertThat(marking.inapplicable()).containsExactly(SPECIAL);
    }

    @Test
    void aCycleOfConditionalOverridesIsABrokenInvariant() {
        conditions.put(SPECIAL, List.of(IMPLEMENTING));
        conditions.put(GENERAL, List.of(IMPLEMENTING));
        overriders.put(GENERAL, List.of(SPECIAL));
        overriders.put(SPECIAL, List.of(GENERAL));

        assertThatThrownBy(() -> mark(Map.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aReplacementMustAgreeWithTheOutcome() {
        assertThatThrownBy(() -> new Applicability(
                        Outcome.APPLICABLE, List.of(), List.of(), Optional.of(SPECIAL), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Applicability(
                        Outcome.INAPPLICABLE,
                        List.of(),
                        List.of(),
                        Optional.empty(),
                        Optional.of(new Applicability.PendingReplacement(SPECIAL, List.of()))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
