package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.EstablishedChoices.Effect;
import ai.speckitty.charter.activations.domain.EstablishedChoices.ProfileRoles;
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
import java.util.TreeMap;
import java.util.TreeSet;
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
    private static final ArtifactRef CARA = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "cara");
    private static final ArtifactRef DAN = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "dan");
    private static final ArtifactRef GAIL = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "gail");

    /** The roles each stand-in profile can take: dan takes tester, and reviewer as an alt-role. */
    private static final Map<String, Set<String>> ROLES = Map.of(
            "alice", Set.of("reviewer"),
            "bob", Set.of("reviewer"),
            "cara", Set.of("implementer"),
            "dan", Set.of("tester", "reviewer"),
            "gail", Set.of("architect"));

    /** The specializes_from ancestors of the stand-in profiles: bob specializes gail. */
    private static final Map<String, Set<String>> ANCESTORS = Map.of("bob", Set.of("gail"));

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
        for (ArtifactRef ref : List.of(ALICE, BOB, CARA, DAN, GAIL, E, R, T, U)) {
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

    /** The roles of the stand-in profiles a query puts in force, each with its ancestors in force. */
    private static Map<String, ProfileRoles> roles(InForceQuery query) {
        Map<String, ProfileRoles> roles = new TreeMap<>();
        Set<String> inForce = new TreeSet<>();
        query.selected().stream()
                .filter(ref -> ref.kind() == ArtifactKind.AGENT_PROFILE)
                .forEach(ref -> inForce.add(ref.id()));
        inForce.forEach(id -> {
            Set<String> ancestors = new TreeSet<>(ANCESTORS.getOrDefault(id, Set.of()));
            ancestors.retainAll(inForce);
            roles.put(id, new ProfileRoles(ROLES.get(id), ancestors));
        });
        return roles;
    }

    private static ActivationDocument withAlice() {
        return document(List.of(), List.of()).withSelected(ArtifactKind.AGENT_PROFILE, "alice");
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
    void anOverriderWithConditionsUnderminesItsTarget() {
        // L22: the target stays in force, marked, but every reader meeting the conditions has it replaced.
        ActivationDocument before = document(List.of("T"), List.of());
        ActivationDocument after = before.withSelected(ArtifactKind.DIRECTIVE, "E");

        List<Undermining> found = EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, after, SkippedReport.empty()),
                query -> query.selected().contains(E) ? conditionallyOverridden(List.of(E)) : resolve(query),
                query -> List.of(),
                query -> Map.of());

        assertThat(found).containsExactly(new Undermining(T, Effect.CONDITIONALLY_OVERRIDDEN, List.of(E)));
        assertThat(found.getFirst().describe())
                .isEqualTo("directive:T would be overridden by directive:E wherever their conditions hold");
    }

    @Test
    void aConditionalOverriderTheTargetAlreadyHadUnderminesNothing() {
        ActivationDocument before = document(List.of("T", "E"), List.of());
        ActivationDocument after = before.withSelected(ArtifactKind.DIRECTIVE, "U");

        List<Undermining> found = EstablishedChoices.undermined(
                before,
                ActivationChange.of(before, after, SkippedReport.empty()),
                query -> conditionallyOverridden(List.of(E)),
                query -> List.of(),
                query -> Map.of());

        assertThat(found).isEmpty();
    }

    // T in force, marked conditionally overridden by the given overriders, which are in force with U.
    private static InForceAnswer conditionallyOverridden(List<ArtifactRef> overriders) {
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>();
        states.put(
                T,
                new ArtifactState(
                        T,
                        EffectiveSet.State.ACTIVE,
                        EffectiveSet.Reason.CONDITIONALLY_OVERRIDDEN,
                        false,
                        List.of(),
                        overriders,
                        Optional.empty()));
        for (ArtifactRef ref : List.of(E, U)) {
            states.put(ref, state(ref, EffectiveSet.State.ACTIVE, EffectiveSet.Reason.SELECTED, List.of()));
        }
        return new InForceAnswer(states, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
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
                query -> Map.of());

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
    void aProfileThatCanTakeAnEstablishedProfilesRoleUnderminesIt() {
        List<Undermining> found = undermined(withAlice(), withAlice().withSelected(ArtifactKind.AGENT_PROFILE, "bob"));

        assertThat(found)
                .containsExactly(new Undermining(ALICE, Effect.ROLE_CONTESTED, List.of(BOB), Optional.of("reviewer")));
        assertThat(found.getFirst().describe())
                .isEqualTo("agent_profile:bob would compete for the role reviewer, which agent_profile:alice fills");
    }

    @Test
    void aProfileThatTakesTheRoleAsAnAltRoleUnderminesItToo() {
        assertThat(undermined(withAlice(), withAlice().withSelected(ArtifactKind.AGENT_PROFILE, "dan")))
                .containsExactly(new Undermining(ALICE, Effect.ROLE_CONTESTED, List.of(DAN), Optional.of("reviewer")));
    }

    @Test
    void everyCompetitorIsNamed() {
        ActivationDocument after = withAlice()
                .withSelected(ArtifactKind.AGENT_PROFILE, "bob")
                .withSelected(ArtifactKind.AGENT_PROFILE, "dan");

        assertThat(undermined(withAlice(), after))
                .containsExactly(
                        new Undermining(ALICE, Effect.ROLE_CONTESTED, List.of(BOB, DAN), Optional.of("reviewer")));
    }

    @Test
    void anAncestorThatDeepensAnEstablishedProfileContestsTheRoleItShares() {
        // gail takes no established role, but bob specializes her: his depth, which ranks before
        // routing-priority, grows, so he may take reviewer from alice.
        ActivationDocument both = withAlice().withSelected(ArtifactKind.AGENT_PROFILE, "bob");

        assertThat(undermined(both, both.withSelected(ArtifactKind.AGENT_PROFILE, "gail")))
                .containsExactly(new Undermining(ALICE, Effect.ROLE_CONTESTED, List.of(BOB), Optional.of("reviewer")));
    }

    @Test
    void anAncestorOfAProfileThatSharesNoRoleUnderminesNothing() {
        ActivationDocument bob = document(List.of(), List.of()).withSelected(ArtifactKind.AGENT_PROFILE, "bob");

        assertThat(undermined(bob, bob.withSelected(ArtifactKind.AGENT_PROFILE, "gail")))
                .isEmpty();
    }

    @Test
    void aProfileForARoleNoEstablishedProfileCanTakeUnderminesNothing() {
        assertThat(undermined(withAlice(), withAlice().withSelected(ArtifactKind.AGENT_PROFILE, "cara")))
                .isEmpty();
        ActivationDocument before = document(List.of("T"), List.of());
        assertThat(undermined(before, before.withSelected(ArtifactKind.AGENT_PROFILE, "bob")))
                .isEmpty();
    }

    @Test
    void theRolesAreNotAskedWhenTheWritePutsNoProfileInForce() {
        List<InForceQuery> asked = new ArrayList<>();

        EstablishedChoices.undermined(
                withAlice(),
                ActivationChange.of(
                        withAlice(), withAlice().withSelected(ArtifactKind.TACTIC, "r"), SkippedReport.empty()),
                EstablishedChoicesTest::resolve,
                query -> List.of(),
                query -> {
                    asked.add(query);
                    return Map.of();
                });

        assertThat(asked).isEmpty();
    }
}
