package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.EstablishedChoices.Effect;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import ai.speckitty.charter.activations.domain.EstablishedChoices.Undermining;
import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * The compose guarantee's comparison (B2-3): what a write undermines of the choices established before it, judged by its
 * effect on the in-force resolution and on the document's own lists, never by the write's name. The resolution is a
 * stand-in that puts in force what the query selects, less what an artifact in force overrides, so each test states its
 * one rule.
 */
class EstablishedChoicesTest {

    private static final ArtifactRef T = new ArtifactRef(ArtifactKind.DIRECTIVE, "T");
    private static final ArtifactRef E = new ArtifactRef(ArtifactKind.DIRECTIVE, "E");
    private static final ArtifactRef U = new ArtifactRef(ArtifactKind.DIRECTIVE, "U");
    private static final ArtifactRef R = new ArtifactRef(ArtifactKind.TACTIC, "r");
    private static final ArtifactRef ALICE = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "alice");
    private static final ArtifactRef BOB = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "bob");

    /** E overrides T: when both are selected, T is out of force, overridden by E. */
    private static final Map<ArtifactRef, ArtifactRef> OVERRIDES = Map.of(T, E);

    private static ActivationDocument document(List<String> selected, List<String> denied) {
        ActivationDocument.Builder builder =
                ActivationDocument.builder().packs(List.of(PackRef.of(new PackIdentifier("main"))));
        if (!selected.isEmpty()) {
            builder.selected(ArtifactKind.DIRECTIVE, selected);
        }
        if (!denied.isEmpty()) {
            builder.deactivated(ArtifactKind.DIRECTIVE, denied);
        }
        return builder.build().document();
    }

    private static InForceAnswer resolve(InForceQuery query) {
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>();
        for (ArtifactRef ref : List.of(ALICE, BOB, E, R, T, U)) {
            states.put(ref, stateOf(ref, query));
        }
        return new InForceAnswer(states, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
    }

    private static ArtifactState stateOf(ArtifactRef ref, InForceQuery query) {
        if (query.deactivated().contains(ref)) {
            return state(ref, EffectiveSet.State.EXCLUDED, EffectiveSet.Reason.DEACTIVATED, List.of());
        }
        if (!query.selected().contains(ref)) {
            return state(ref, EffectiveSet.State.INACTIVE, EffectiveSet.Reason.NOT_SELECTED, List.of());
        }
        ArtifactRef overrider = OVERRIDES.get(ref);
        if (overrider != null && query.selected().contains(overrider)) {
            return state(ref, EffectiveSet.State.INACTIVE, EffectiveSet.Reason.OVERRIDDEN, List.of(overrider));
        }
        return state(ref, EffectiveSet.State.ACTIVE, EffectiveSet.Reason.SELECTED, List.of());
    }

    private static ArtifactState state(
            ArtifactRef ref, EffectiveSet.State state, EffectiveSet.Reason reason, List<ArtifactRef> overriddenBy) {
        return new ArtifactState(ref, state, reason, false, List.of(), overriddenBy, Optional.empty());
    }

    /** The tensions of a stand-in closure: U pulls against T, unreconciled unless the tactic r is in force. */
    private static List<TensionSnapshot> tensions(InForceQuery query) {
        if (!query.selected().containsAll(Set.of(T, U))) {
            return List.of();
        }
        List<NodeRef> reconcilers = query.selected().contains(R) ? List.of(NodeRef.of(R)) : List.of();
        return List.of(
                new TensionSnapshot(NodeRef.of(T), NodeRef.of(U), Optional.empty(), Optional.empty(), reconcilers));
    }

    /** The fillers of a stand-in selection: alice fills reviewer, unless bob is in force, who outranks her. */
    private static Map<String, Set<String>> fillers(InForceQuery query) {
        if (query.selected().contains(BOB)) {
            return Map.of("reviewer", Set.of("bob"));
        }
        return query.selected().contains(ALICE) ? Map.of("reviewer", Set.of("alice")) : Map.of();
    }

    /** The changes of the stand-in selection, with nothing asked. */
    private static List<RoleChange> roles(ActivationDocument before, ActivationDocument after) {
        List<RoleChange> changes = new ArrayList<>();
        fillers(EffectiveSet.queryOf(before)).forEach((role, was) -> {
            Set<String> now = fillers(EffectiveSet.queryOf(after)).getOrDefault(role, Set.of());
            if (!now.equals(was)) {
                changes.add(new RoleChange(role, "", was, now));
            }
        });
        return changes;
    }

    private static List<Undermining> withRoleChanges(List<RoleChange> changes) {
        ActivationDocument before = document(List.of(), List.of()).withSelected(ArtifactKind.AGENT_PROFILE, "alice");
        return EstablishedChoices.undermined(
                before,
                ActivationChange.of(
                        before, before.withSelected(ArtifactKind.AGENT_PROFILE, "bob"), SkippedReport.empty()),
                EstablishedChoicesTest::resolve,
                query -> List.of(),
                (was, now) -> changes);
    }

    private static List<Undermining> undermined(ActivationDocument before, ActivationDocument after) {
        return undermined(before, after, EstablishedChoicesTest::tensions);
    }

    private static List<Undermining> undermined(
            ActivationDocument before,
            ActivationDocument after,
            Function<InForceQuery, List<TensionSnapshot>> tensions) {
        return EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, after, SkippedReport.empty()),
                EstablishedChoicesTest::resolve,
                tensions::apply,
                EstablishedChoicesTest::roles);
    }

    @Test
    void aWriteThatOnlyAddsUnderminesNothing() {
        ActivationDocument before = document(List.of("T"), List.of());

        assertThat(undermined(before, before.withSelected(ArtifactKind.TACTIC, "r")))
                .isEmpty();
    }

    @Test
    void anAdditionThatOverridesAnEstablishedChoiceUnderminesItNamingTheOverrider() {
        ActivationDocument before = document(List.of("T"), List.of());

        List<Undermining> found = undermined(before, before.withSelected(ArtifactKind.DIRECTIVE, "E"));

        assertThat(found).containsExactly(new Undermining(T, Effect.OVERRIDDEN, List.of(E)));
        assertThat(found.getFirst().describe()).isEqualTo("directive:T would be overridden by directive:E");
    }

    @Test
    void anAdditionInAnUnreconciledTensionWithAnEstablishedChoiceUnderminesIt() {
        ActivationDocument before = document(List.of("T"), List.of());

        List<Undermining> found = undermined(before, before.withSelected(ArtifactKind.DIRECTIVE, "U"));

        assertThat(found).containsExactly(new Undermining(T, Effect.CONFLICT, List.of(U)));
        assertThat(found.getFirst().describe())
                .isEqualTo("directive:T would be in an unreconciled tension with directive:U");
    }

    @Test
    void anAdditionWhoseTensionSomethingInForceReconcilesUnderminesNothing() {
        ActivationDocument before = document(List.of("T"), List.of());

        assertThat(undermined(
                        before,
                        before.withSelected(ArtifactKind.DIRECTIVE, "U").withSelected(ArtifactKind.TACTIC, "r")))
                .isEmpty();
    }

    @Test
    void aTensionBetweenTwoArrivalsIsNoEstablishedChoiceUndermined() {
        ActivationDocument before = document(List.of(), List.of());

        assertThat(undermined(
                        before,
                        before.withSelected(ArtifactKind.DIRECTIVE, "T").withSelected(ArtifactKind.DIRECTIVE, "U")))
                .isEmpty();
    }

    @Test
    void theTensionsAreNotAskedWhenTheWritePutsNothingNewInForce() {
        ActivationDocument before = document(List.of("T"), List.of("U"));
        List<InForceQuery> asked = new ArrayList<>();

        undermined(before, before.withSelected(ArtifactKind.DIRECTIVE, "T"), query -> {
            asked.add(query);
            return List.of();
        });

        assertThat(asked).isEmpty();
    }

    @Test
    void clearingAnExclusionUnderminesIt() {
        ActivationDocument before = document(List.of(), List.of("U"));

        List<Undermining> found = undermined(
                before, before.withSelected(ArtifactKind.DIRECTIVE, "U").withoutDeny(ArtifactKind.DIRECTIVE, "U"));

        assertThat(found).containsExactly(new Undermining(U, Effect.EXCLUSION_CLEARED, List.of()));
        assertThat(found.getFirst().describe()).isEqualTo("the exclusion of directive:U would be cleared");
    }

    @Test
    void removingASelectionUnderminesItOnceThoughItAlsoLeavesForce() {
        ActivationDocument before = document(List.of("T"), List.of());

        List<Undermining> found = undermined(before, before.withoutSelected(ArtifactKind.DIRECTIVE, "T"));

        assertThat(found).containsExactly(new Undermining(T, Effect.REMOVED, List.of()));
    }

    @Test
    void anExclusionAddedUnderminesTheSelectionItTakesOutOfForce() {
        ActivationDocument before = document(List.of("T"), List.of());

        assertThat(undermined(before, before.withDeny(ArtifactKind.DIRECTIVE, "T")))
                .containsExactly(new Undermining(T, Effect.REMOVED, List.of()));
    }

    @Test
    void anOverriderWithConditionsHidesNothingSoItUnderminesNothing() {
        // L22: an overrider that writes conditions marks its target, which stays in force.
        ActivationDocument before = document(List.of("T"), List.of());
        ActivationDocument after = before.withSelected(ArtifactKind.DIRECTIVE, "E");
        ArtifactState marked = new ArtifactState(
                T,
                EffectiveSet.State.ACTIVE,
                EffectiveSet.Reason.CONDITIONALLY_OVERRIDDEN,
                false,
                List.of(),
                List.of(E),
                Optional.empty());
        InForceAnswer afterAnswer = new InForceAnswer(
                Map.of(T, marked, E, state(E, EffectiveSet.State.ACTIVE, EffectiveSet.Reason.SELECTED, List.of())),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                Map.of());

        List<Undermining> found = EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, after, SkippedReport.empty()),
                query -> query.selected().contains(E) ? afterAnswer : resolve(query),
                query -> List.of(),
                (was, now) -> List.of());

        assertThat(found).isEmpty();
    }

    @Test
    void anArtifactThatLeavesForceForAnotherReasonIsOutOfForce() {
        ActivationDocument before = document(List.of("T"), List.of());
        ActivationDocument after = before.withSelected(ArtifactKind.TACTIC, "r");
        ArtifactState unbound = new ArtifactState(
                T,
                EffectiveSet.State.INACTIVE,
                EffectiveSet.Reason.MISSION_TYPE_NOT_IN_FORCE,
                false,
                List.of(),
                List.of(),
                Optional.empty());
        InForceAnswer afterAnswer =
                new InForceAnswer(Map.of(T, unbound), List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());

        List<Undermining> found = EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, after, SkippedReport.empty()),
                query -> query.selected().contains(R) ? afterAnswer : resolve(query),
                query -> List.of(),
                (was, now) -> List.of());

        assertThat(found).containsExactly(new Undermining(T, Effect.OUT_OF_FORCE, List.of()));
        assertThat(found.getFirst().describe()).isEqualTo("directive:T would leave force");
    }

    @Test
    void theReasonNamesTheScopeOfCompositionAndEachChoice() {
        assertThat(EstablishedChoices.reason(List.of(
                        new Undermining(T, Effect.OVERRIDDEN, List.of(E)),
                        new Undermining(U, Effect.EXCLUSION_CLEARED, List.of()))))
                .isEqualTo("This write needs activation:compose, which the token does not hold: only activation:compose"
                        + " may undo or undermine a choice the activation has established, and this write would:"
                        + " directive:T would be overridden by directive:E; the exclusion of directive:U would be"
                        + " cleared.");
    }

    @Test
    void aConditionalTensionIsStillAConflict() {
        ActivationDocument before = document(List.of("T"), List.of());

        List<Undermining> found = undermined(
                before,
                before.withSelected(ArtifactKind.DIRECTIVE, "U"),
                query -> List.of(new TensionSnapshot(
                        NodeRef.of(T),
                        NodeRef.of(U),
                        Optional.of("when the change is large"),
                        Optional.of("they pull apart"),
                        List.of())));

        assertThat(found).containsExactly(new Undermining(T, Effect.CONFLICT, List.of(U)));
    }

    @Test
    void aProfileThatTakesOverAnEstablishedProfilesRoleUnderminesIt() {
        ActivationDocument before = document(List.of(), List.of()).withSelected(ArtifactKind.AGENT_PROFILE, "alice");

        List<Undermining> found = undermined(before, before.withSelected(ArtifactKind.AGENT_PROFILE, "bob"));

        assertThat(found)
                .containsExactly(
                        new Undermining(ALICE, Effect.ROLE_SUBSTITUTED, List.of(BOB), Optional.of("reviewer")));
        assertThat(found.getFirst().describe())
                .isEqualTo("the role reviewer, which agent_profile:alice fills, would be filled by agent_profile:bob");
    }

    @Test
    void aProfileForARoleNoEstablishedProfileFilledUnderminesNothing() {
        ActivationDocument before = document(List.of("T"), List.of());

        assertThat(undermined(before, before.withSelected(ArtifactKind.AGENT_PROFILE, "bob")))
                .isEmpty();
    }

    @Test
    void theRolesAreNotAskedWhenTheWritePutsNoProfileInForce() {
        ActivationDocument before = document(List.of(), List.of()).withSelected(ArtifactKind.AGENT_PROFILE, "alice");
        List<ActivationDocument> asked = new ArrayList<>();

        EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, before.withSelected(ArtifactKind.TACTIC, "r"), SkippedReport.empty()),
                EstablishedChoicesTest::resolve,
                query -> List.of(),
                (was, now) -> {
                    asked.add(was);
                    return List.of();
                });

        assertThat(asked).isEmpty();
    }

    @Test
    void aRoleChangeInAnAskedEnvironmentIsNamedWithTheEnvironment() {
        List<Undermining> found = withRoleChanges(
                List.of(new RoleChange("reviewer", "env alpha::language:java", Set.of("alice"), Set.of("bob"))));

        assertThat(found).hasSize(1);
        assertThat(found.getFirst().describe())
                .isEqualTo(
                        "the role reviewer (env alpha::language:java), which agent_profile:alice fills, would be filled by"
                                + " agent_profile:bob");
    }

    @Test
    void aTieIsASubstitution() {
        List<Undermining> found =
                withRoleChanges(List.of(new RoleChange("reviewer", "", Set.of("alice"), Set.of("alice", "bob"))));

        assertThat(found)
                .containsExactly(
                        new Undermining(ALICE, Effect.ROLE_SUBSTITUTED, List.of(ALICE, BOB), Optional.of("reviewer")));
        assertThat(found.getFirst().describe())
                .isEqualTo("the role reviewer, which agent_profile:alice fills, would be filled by agent_profile:alice,"
                        + " agent_profile:bob");
    }

    @Test
    void noRoleChangeUnderminesNothing() {
        assertThat(withRoleChanges(List.of())).isEmpty();
    }
}
