package ai.speckitty.charter.activations.domain;

import static ai.speckitty.charter.activations.domain.Reaches.reach;
import static ai.speckitty.charter.activations.domain.Reaches.ref;
import static ai.speckitty.charter.activations.domain.Reaches.refs;
import static ai.speckitty.charter.kernel.domain.ArtifactKind.AGENT_PROFILE;
import static ai.speckitty.charter.kernel.domain.ArtifactKind.DIRECTIVE;
import static ai.speckitty.charter.kernel.domain.ArtifactKind.TACTIC;
import static ai.speckitty.charter.kernel.domain.RelationType.REQUIRES;
import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * FR-013, FR-034, US3 AS3: {@code includeDeactivated} takes back only the deny entries of what the walk reaches and
 * selects within the cascade's scope, and the target's (ADR-0059 as amended on 2026-11-06, A3; B5): a lineage ancestor
 * it only passes through keeps its deny entry. A denied artifact outside the scope stops the walk and keeps its deny entry, as it would
 * without {@code includeDeactivated}. There is no {@code enhances} pull at write time (A4): the write adds to
 * {@code selected} only the target and what the walk reached, which every test checks with
 * {@link #assertOnlyTheWalkSelected}.
 */
class CascadeRulesClearingTest {

    private static final ArtifactRef D = ref("directive:D");
    private static final ArtifactRef T = ref("tactic:T");

    /** D requires T and X; the walk stops nowhere with includeDeactivated, so X is reached. */
    private static final Reach US3 = reach().start("directive:D")
            .reached("tactic:T", "directive:D", REQUIRES)
            .reached("tactic:X", "directive:D", REQUIRES)
            .build();

    private static ActivationDocument denying(String... urns) {
        ActivationDocument document = ActivationDocument.builder()
                .packs(List.of(PackRef.of(new PackIdentifier("main"))))
                .build()
                .document();
        for (ArtifactRef ref : refs(urns)) {
            document = document.withDeny(ref.kind(), ref.id());
        }
        return document;
    }

    private static ActivationChange include(ActivationDocument before, ArtifactRef target, Reach reach) {
        ActivationChange change = CascadeRules.applySelect(before, target, CascadeScope.all(), true, reach);
        assertOnlyTheWalkSelected(before, change, target, reach);
        return change;
    }

    /** The write adds to {@code selected} only the target and what the walk reached. */
    private static void assertOnlyTheWalkSelected(
            ActivationDocument before, ActivationChange change, ArtifactRef target, Reach reach) {
        Set<ArtifactRef> added = ActivationChange.refs(change.after().selected());
        added.removeAll(ActivationChange.refs(before.selected()));
        Set<ArtifactRef> walked = new TreeSet<>(reach.reached().keySet());
        walked.add(target);
        assertThat(walked).containsAll(added);
    }

    private static final CascadeScope DIRECTIVES =
            CascadeScope.parse(Optional.of(List.of("directive"))).scope();

    @Test
    void theIncludePlanStopsOnlyAtTheDenyEntriesOutsideTheScope() {
        ActivationDocument before = denying("tactic:X", "directive:Z");

        ReachPlan all = CascadeRules.planSelect(before, D, CascadeScope.all(), true);
        ReachPlan directives = CascadeRules.planSelect(before, D, DIRECTIVES, true);

        assertThat(all.stopAt()).isEmpty();
        assertThat(all.walks()).isTrue();
        assertThat(directives.stopAt()).containsExactly(ref("tactic:X"));
    }

    @Test
    void aReachedDeniedArtifactIsSelectedAndCleared() {
        ActivationChange change = include(denying("tactic:X"), D, US3);

        assertThat(change.after().selected(TACTIC).orElseThrow()).containsExactly("T", "X");
        assertThat(change.cleared()).containsExactly(ref("tactic:X"));
        assertThat(change.appliedRefs()).containsExactly(D, T, ref("tactic:X"));
    }

    @Test
    void aDenyListItEmptiesIsDropped() {
        ActivationChange change = include(denying("tactic:X", "directive:Q"), D, US3);

        assertThat(change.after().deactivated()).containsOnlyKeys(DIRECTIVE);
        assertThat(change.after().toString()).doesNotContain("\"tactic\":[]");
    }

    @Test
    void aDeniedArtifactOutsideTheScopeStopsTheWalkAndKeepsItsDenyEntry() {
        // A3: X is a tactic, outside a cascade into directives, so the walk stops at it as it would without
        // includeDeactivated: it is reported in skippedDeactivated and its deny entry stays.
        ActivationDocument before = denying("tactic:X");
        Reach reach = reach().start("directive:D")
                .reached("tactic:T", "directive:D", REQUIRES)
                .stopped("tactic:X", "directive:D", REQUIRES)
                .build();

        ActivationChange change = CascadeRules.applySelect(before, D, DIRECTIVES, true, reach);
        assertOnlyTheWalkSelected(before, change, D, reach);

        assertThat(change.cleared()).isEmpty();
        assertThat(change.after().deactivated(TACTIC)).containsExactly("X");
        assertThat(change.skipped().skippedByScope()).containsExactly(T);
        assertThat(change.skipped().skippedDeactivated())
                .containsExactly(new SkippedReport.SkippedDeactivated(ref("tactic:X"), true, List.of(D)));
    }

    @Test
    void aDenyEntryOutsideTheScopeIsNeverClearedEvenWhenTheWalkReachedIt() {
        // The rule is the domain's, not only the plan's: whatever the walk reached, only in-scope deny entries clear.
        ActivationDocument before = denying("tactic:X");

        ActivationChange change = CascadeRules.applySelect(before, D, DIRECTIVES, true, US3);

        assertThat(change.cleared()).isEmpty();
        assertThat(change.after().deactivated(TACTIC)).containsExactly("X");
    }

    @Test
    void aDeniedAncestorTheWalkPassesKeepsItsDenyEntryAndIsNeverSelected() {
        // B5 (DM-01M6RA9XQSH3E07C7VCPCVD6R4, rule W22): the walk passes through the denied Q to R, but Q is never
        // selected, so its deny entry stays.
        ArtifactRef p = ref("agent_profile:P");
        Reach reach = reach().start("agent_profile:P")
                .ancestor("agent_profile:Q", "agent_profile:P")
                .reached("directive:R", "agent_profile:Q", REQUIRES)
                .build();
        ActivationDocument before = denying("agent_profile:Q");

        ActivationChange change = include(before, p, reach);

        assertThat(change.cleared()).isEmpty();
        assertThat(change.after().deactivated(AGENT_PROFILE)).containsExactly("Q");
        assertThat(change.after().selected(AGENT_PROFILE).orElseThrow()).containsExactly("P");
        assertThat(change.appliedRefs()).containsExactly(p, ref("directive:R"));
    }

    @Test
    void onlyWhatTheWalkReachesAndSelectsIsClearedNeverAnAncestorItOnlyPasses() {
        // B5: lineage A <- B <- C (C specializes from B, B from A), C also requires B; A requires R. A and B are
        // denied. The walk selects C, B (reached by requires) and R (passed through from A); A is only passed.
        ArtifactRef c = ref("agent_profile:C");
        ArtifactRef b = ref("agent_profile:B");
        Reach reach = reach().start("agent_profile:C")
                .reached("agent_profile:B", "agent_profile:C", REQUIRES)
                .ancestor("agent_profile:B", "agent_profile:C")
                .ancestor("agent_profile:A", "agent_profile:B")
                .reached("directive:R", "agent_profile:A", REQUIRES)
                .build();
        ActivationDocument before = denying("agent_profile:A", "agent_profile:B");

        ActivationChange change = include(before, c, reach);

        assertThat(change.cleared()).containsExactly(b);
        assertThat(change.after().deactivated(AGENT_PROFILE)).containsExactly("A");
        assertThat(change.after().selected(AGENT_PROFILE).orElseThrow()).containsExactly("B", "C");
        assertThat(change.appliedRefs()).containsExactly(b, c, ref("directive:R"));
    }

    @Test
    void aDeniedAncestorOutsideTheScopeStopsTheLineageAndKeepsItsDenyEntry() {
        // A3: the ancestor's kind is outside a cascade into directives, so it is a stop, as without includeDeactivated.
        ArtifactRef p = ref("agent_profile:P");
        ActivationDocument before = denying("agent_profile:Q");
        Reach passed = reach().start("agent_profile:P")
                .ancestor("agent_profile:Q", "agent_profile:P")
                .reached("directive:R", "agent_profile:Q", REQUIRES)
                .build();

        ReachPlan plan = CascadeRules.planSelect(before, p, DIRECTIVES, true);
        ActivationChange change = CascadeRules.applySelect(before, p, DIRECTIVES, true, passed);

        assertThat(plan.stopAt()).containsExactly(ref("agent_profile:Q"));
        assertThat(change.cleared()).isEmpty();
        assertThat(change.after().deactivated(AGENT_PROFILE)).containsExactly("Q");
    }
}
