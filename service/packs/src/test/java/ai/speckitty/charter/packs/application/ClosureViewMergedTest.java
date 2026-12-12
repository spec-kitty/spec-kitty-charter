package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.InForceRequest;
import ai.speckitty.charter.packs.domain.InForceStates;
import ai.speckitty.charter.packs.domain.LayerOverride;
import ai.speckitty.charter.packs.domain.MergedClosure;
import ai.speckitty.charter.packs.domain.MutabilityLevel;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PerPackPolicy;
import ai.speckitty.charter.packs.domain.Preset;
import ai.speckitty.charter.packs.domain.PresetItem;
import ai.speckitty.charter.packs.domain.RequiredFloor;
import ai.speckitty.charter.packs.domain.rules.PackRulesets;
import ai.speckitty.charter.packs.fixtures.ClosureViews;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link ClosureView#merged()} over a real compose and a real {@link ClosureQueries} read (FR-009 to FR-012, FR-023,
 * NFR-007): the layer merge is built lazily from the verified read the view holds, reads nothing more, and leaves
 * {@code holderOf} and the offering as they were.
 */
class ClosureViewMergedTest {

    private static final Urn D = new Urn(NodeKind.DIRECTIVE, "D");
    private static final Urn X = new Urn(NodeKind.DIRECTIVE, "X");

    private final List<ConfiguredPack> configured = new ArrayList<>();
    private final Map<String, PackDescriptor> descriptors = new HashMap<>();
    private final Map<String, PackCompositionFacts> facts = new HashMap<>();
    private final List<String> factsRead = new ArrayList<>();

    private void pack(String name, PackLevel level, List<String> dependsOn, PackCompositionFacts held) {
        configured.add(new ConfiguredPack(new PackIdentifier(name), level));
        descriptors.put(
                name,
                new PackDescriptor(
                        FixtureUlids.of(name),
                        "1.0.0",
                        Optional.empty(),
                        name,
                        Optional.empty(),
                        Optional.empty(),
                        PackPaths.none(),
                        dependsOn.stream()
                                .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                                .toList()));
        facts.put(name, held);
    }

    private static PackCompositionFacts holding(
            MutabilityPolicySource policy,
            Map<String, List<String>> languages,
            List<Relationship> edges,
            String... held) {
        return CompositionFacts.of(List.of(), List.of(held), List.of(), List.of(), policy, List.of(), edges, languages);
    }

    private static PackCompositionFacts holding(String... held) {
        return holding(MutabilityPolicySource.empty(), Map.of(), List.of(), held);
    }

    private static PackCompositionFacts locking(Urn urn, MutabilityLevel level, String... held) {
        return holding(MutabilityPolicySource.builder().entry(urn, level).build(), Map.of(), List.of(), held);
    }

    private static Relationship edge(String from, RelationType type, String to) {
        PackQualifiedReference source = PackQualifiedReference.parse(from);
        PackQualifiedReference target = PackQualifiedReference.parse(to);
        return Relationship.of(
                source.asUrn().orElseThrow(),
                source.packName(),
                target.asUrn().orElseThrow(),
                target.packName(),
                type,
                Optional.empty(),
                Optional.empty());
    }

    private static MergedClosure.Winner winner(ClosureView.MergedView merged, Urn urn) {
        assertThat(merged.closure().winnerOf(urn))
                .as("the merge names a winner of " + urn)
                .isPresent();
        return merged.closure().winnerOf(urn).orElseThrow();
    }

    private ClosureView snapshot() {
        PackDescriptorRepository repository = new PackDescriptorRepository() {
            @Override
            public PackDescriptor get(PackIdentifier pack) {
                return descriptors.get(pack.value());
            }

            @Override
            public Optional<PackDescriptor> find(PackIdentifier pack) {
                return Optional.ofNullable(descriptors.get(pack.value()));
            }

            @Override
            public void save(PackIdentifier pack, PackDescriptor descriptor) {
                throw new UnsupportedOperationException("the closure never writes");
            }
        };
        ConsistentRead read = new ConsistentRead(() -> "sha256:" + "1".repeat(64));
        PackCatalogRepository catalog = () -> List.copyOf(configured);
        OfferingReadService offering = new OfferingReadService(
                catalog,
                repository,
                pack -> {
                    factsRead.add(pack.value());
                    return facts.get(pack.value());
                },
                read);
        return new ClosureQueries(offering, catalog, read).snapshot(everyPack());
    }

    /** built-in, org and project each hold directive D. */
    private void threeLevels() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), holding("directive:D"));
        pack("org", PackLevel.ORG, List.of("builtin"), holding("directive:D"));
        pack("project", PackLevel.PROJECT, List.of("org"), holding("directive:D"));
    }

    @Test
    void theMergeNamesTheWinnerAndRecordsEveryReplacedVersion() {
        threeLevels();

        ClosureView.MergedView merged = snapshot().merged();

        assertThat(winner(merged, D).packId()).isEqualTo(new PackIdentifier("project"));
        assertThat(winner(merged, D).descriptorPackId()).isEqualTo(FixtureUlids.ulid("project"));
        assertThat(merged.closure().layerOverrides())
                .extracting(LayerOverride::loser)
                .extracting(LayerOverride.Side::level)
                .containsExactly(PackLevel.BUILT_IN, PackLevel.ORG);
    }

    @Test
    void holderOfStaysTheFirstHolderInClosureOrderWhileTheMergeAnswersTheWinner() {
        threeLevels();

        ClosureView view = snapshot();

        assertThat(view.holderOf()).containsEntry(D, FixtureUlids.ulid("builtin"));
        assertThat(winner(view.merged(), D).descriptorPackId()).isEqualTo(FixtureUlids.ulid("project"));
    }

    @Test
    void theMergeReadsNothingBeyondTheVerifiedReadAndIsBuiltOnce() {
        threeLevels();
        ClosureView view = snapshot();
        List<String> read = List.copyOf(factsRead);

        ClosureView.MergedView first = view.merged();
        ClosureView.MergedView second = view.merged();

        assertThat(factsRead).as("NFR-007: the merge reads no pack").isEqualTo(read);
        assertThat(second).isSameAs(first);
    }

    @Test
    void theMergeIsBuiltOnlyWhenAskedForSoARefusedOverrideDoesNotRefuseTheRead() {
        pack("org", PackLevel.ORG, List.of(), locking(D, MutabilityLevel.LOCKED, "directive:D"));
        pack("project", PackLevel.PROJECT, List.of("org"), holding("directive:D"));

        ClosureView view = snapshot();

        assertThat(view.holderOf()).containsKey(D);
        assertThatThrownBy(view::merged).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code())
                    .as("ruling Q-B: C21 answers the registration's code on the read")
                    .isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(refusal.getMessage()).contains("directive:D", "locked");
        });
    }

    @Test
    void anOverrideOfAnArtifactAnUnrelatedPackLocksIsAllowedByTheLockScope() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), holding("directive:X"));
        pack("guard", PackLevel.ORG, List.of(), locking(X, MutabilityLevel.LOCKED, "directive:G"));
        pack("project", PackLevel.PROJECT, List.of("builtin"), holding("directive:X"));

        ClosureView view = snapshot();

        assertThat(winner(view.merged(), X).packId()).isEqualTo(new PackIdentifier("project"));
        assertThat(view.merged().closure().layerOverrides()).hasSize(1);
    }

    @Test
    void anOverrideOfAnArtifactAPackThatBuildsOnTheHolderLocksIsRefused() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), holding("directive:X"));
        pack("guard", PackLevel.ORG, List.of("builtin"), locking(X, MutabilityLevel.LOCKED, "directive:G"));
        pack("project", PackLevel.PROJECT, List.of("builtin", "guard"), holding("directive:X"));

        ClosureView view = snapshot();

        assertThatThrownBy(view::merged)
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED));
    }

    @Test
    void theMergedLanguagesAreTheWinnersOwn() {
        pack(
                "org",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of("directive:D", List.of("java")),
                        List.of(),
                        "directive:D"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("org"),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of("directive:D", List.of("rust")),
                        List.of(),
                        "directive:D"));

        assertThat(snapshot().merged().closure().languages()).containsEntry(D, Set.of("rust"));
    }

    @Test
    void aReachOverTheMergedEdgesNeverFollowsAnEdgeOfAnOverriddenArtifact() {
        pack(
                "org",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.REQUIRES, "tactic:T1")),
                        "directive:D",
                        "tactic:T1"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("org"),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.REQUIRES, "tactic:T2")),
                        "directive:D",
                        "tactic:T2"));
        ClosureView view = snapshot();
        ReachRequest request = new ReachRequest(
                Set.of(D), EnumSet.of(RelationType.REQUIRES), urn -> false, Optional.empty(), OptionalInt.empty());

        assertThat(Reachability.reach(view.edges(), request).reached().keySet())
                .as("the unmerged index keeps both versions' edges")
                .contains(new Urn(NodeKind.TACTIC, "T1"), new Urn(NodeKind.TACTIC, "T2"));
        assertThat(view.reach(request))
                .as("the cascade walks the merged edges (FR-038)")
                .isEqualTo(view.merged().reach(request));
        assertThat(view.merged().reach(request).reached().keySet())
                .as("the merged one follows the version in force only")
                .contains(new Urn(NodeKind.TACTIC, "T2"))
                .doesNotContain(new Urn(NodeKind.TACTIC, "T1"));
    }

    @Test
    void aViewBuiltWithoutThePacksMergesNothing() {
        ClosureView view = ClosureViews.of(
                List.of(),
                Map.of(),
                Map.of(),
                new RequiredFloor(Map.of()),
                new PerPackPolicy(Map.of()),
                List.of(),
                List.of(),
                Map.of(),
                "sha256:" + "0".repeat(64));

        assertThat(view.merged().closure().winners()).isEmpty();
    }

    private static ReachRequest cascadeFrom(Urn start) {
        return new ReachRequest(Set.of(start), Set.of(RelationType.REQUIRES), urn -> false, Optional.empty());
    }

    @Test
    void theCascadeNeverFollowsAnEdgeOfAnOverriddenArtifact() {
        pack(
                "org",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.REQUIRES, "directive:X")),
                        "directive:D",
                        "directive:X"));
        pack("project", PackLevel.PROJECT, List.of("org"), holding("directive:D"));

        ClosureView view = snapshot();

        assertThat(view.reach(cascadeFrom(D)).reached()).containsOnlyKeys(D);
    }

    @Test
    void theCascadeWalksTheSameEdgesWhereNoLayerOverrideExists() {
        pack(
                "alpha",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.REQUIRES, "directive:X")),
                        "directive:D",
                        "directive:X"));

        ClosureView view = snapshot();

        assertThat(view.reach(cascadeFrom(D)).reached()).containsOnlyKeys(D, X);
        assertThat(view.reach(cascadeFrom(D))).isEqualTo(Reachability.reach(view.edges(), cascadeFrom(D)));
    }

    private static InForceRequest selecting(Urn... urns) {
        return InForceRequest.selecting(Set.of(urns));
    }

    @Test
    void whatIsInForceAppliesTheOverridesOfTheWinnersEdges() {
        pack(
                "alpha",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.OVERRIDES, "directive:X")),
                        "directive:D",
                        "directive:X"));

        InForceStates states = snapshot().inForce(selecting(D, X));

        assertThat(states.stateOf(D))
                .hasValueSatisfying(state -> assertThat(state.active()).isTrue());
        assertThat(states.stateOf(X)).hasValueSatisfying(state -> {
            assertThat(state.active()).isFalse();
            assertThat(state.reason()).isEqualTo(InForceStates.Reason.OVERRIDDEN);
        });
    }

    @Test
    void whatIsInForceIgnoresTheOverridesAnOverriddenArtifactDeclared() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.OVERRIDES, "directive:X")),
                        "directive:D",
                        "directive:X"));
        pack("project", PackLevel.PROJECT, List.of("builtin"), holding("directive:D"));

        InForceStates states = snapshot().inForce(selecting(D, X));

        assertThat(states.stateOf(X))
                .hasValueSatisfying(state -> assertThat(state.active()).isTrue());
    }

    @Test
    void whatIsInForceReportsAnOverrideOfALockedTargetAsNotApplied() {
        pack("alpha", PackLevel.ORG, List.of(), locking(X, MutabilityLevel.LOCKED, "directive:D", "directive:X"));
        pack(
                "beta",
                PackLevel.ORG,
                List.of("alpha"),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:E", RelationType.OVERRIDES, "alpha::directive:X")),
                        "directive:E"));

        InForceStates states = snapshot().inForce(selecting(new Urn(NodeKind.DIRECTIVE, "E")));

        assertThat(states.overrideNotApplied())
                .containsExactly(new InForceStates.OverrideNotApplied(X, List.of(new Urn(NodeKind.DIRECTIVE, "E"))));
    }

    @Test
    void whatIsInForcePrunesAnEnhancerWhoseTargetIsNotInForce() {
        pack(
                "alpha",
                PackLevel.ORG,
                List.of(),
                holding(
                        MutabilityPolicySource.empty(),
                        Map.of(),
                        List.of(edge("directive:D", RelationType.ENHANCES, "directive:X")),
                        "directive:D",
                        "directive:X"));

        InForceStates states = snapshot().inForce(selecting(D));

        assertThat(states.stateOf(D)).hasValueSatisfying(state -> {
            assertThat(state.active()).isFalse();
            assertThat(state.reason()).isEqualTo(InForceStates.Reason.ENHANCED_TARGET_NOT_IN_FORCE);
        });
    }

    // ---- the edge-index faults of the merge, in the order the merge met them (#639, review F1, F6b) ---------------

    private static PackCompositionFacts held(MutabilityPolicySource policy, List<Relationship> edges, String... held) {
        return holding(policy, Map.of(), edges, held);
    }

    /** org-a locks L and holds L and the step M/s, in the order given; org-b holds M/s too; proj replaces L. */
    private void aForbiddenOverrideBesideAnUnsettledStepContest(String... orgAHolds) {
        pack(
                "org-a",
                PackLevel.ORG,
                List.of(),
                held(
                        MutabilityPolicySource.builder()
                                .entry(new Urn(NodeKind.DIRECTIVE, "L"), MutabilityLevel.LOCKED)
                                .build(),
                        List.of(),
                        orgAHolds));
        pack("org-b", PackLevel.ORG, List.of(), holding("action:M/s"));
        pack("project", PackLevel.PROJECT, List.of("org-a"), holding("directive:L"));
    }

    @Test
    void aForbiddenLayerOverrideTheMergeMeetsBeforeAnUnsettledStepContestIsTheAnswer() {
        // Review F1: C21 refused at the first artifact that broke it, before the merge met a later step contest, so
        // the fault the merge meets first stays the answer, whichever kind it is.
        aForbiddenOverrideBesideAnUnsettledStepContest("directive:L", "action:M/s");

        assertThatThrownBy(snapshot()::merged).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(refusal.getMessage()).contains("directive:L", "locked");
        });
    }

    @Test
    void theTwinAnUnsettledStepContestTheMergeMeetsFirstIsTheAnswer() {
        aForbiddenOverrideBesideAnUnsettledStepContest("action:M/s", "directive:L");

        assertThatThrownBy(snapshot()::merged).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
            assertThat(refusal.getMessage()).contains("action:M/s");
        });
    }

    @Test
    void aMergeThatRefusesWithItsOwnCodeGivesTheWritesNoEdgeIndexFault() {
        // Review F1: what registration and the impact-checked writes judge is the merged relations, never refused. A
        // merge that refuses with a code no ruling covers (an unsettled step contest) has no edge-index fault there, so
        // the write is judged as before the edge-index phase; the read still answers the merge's refusal. The compose
        // keeps every action out of the sibling contest (contestableDefinitions), so only the merge judges this one.
        // The fixture gives both packs the step as held; a stored pack holds a step only with its mission type
        // (PackCompositionFacts.referable), so a sibling that merely declares the step's node holds nothing.
        pack("org-a", PackLevel.ORG, List.of(), holding("action:M/s"));
        pack("org-b", PackLevel.ORG, List.of(), holding("action:M/s"));
        ClosureView view = snapshot();

        assertThat(PackRulesets.edgeIndexFaults(view.mergedRelations())).isEmpty();
        assertThatThrownBy(view::merged)
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT));
    }

    @Test
    void aReadOfAClosureWithAForbiddenOverrideASelfOverrideAndAStrayStepLinkNamesThemInTheRulesOrder() {
        // Review F6b: every edge-index fault in one refusal, rule by rule: C21, then the self-override, then the link.
        pack(
                "org",
                PackLevel.ORG,
                List.of(),
                held(
                        MutabilityPolicySource.builder()
                                .entry(X, MutabilityLevel.LOCKED)
                                .build(),
                        List.of(edge("mission_type:rx", RelationType.REQUIRES, "action:rx/a")),
                        "directive:X",
                        "directive:D",
                        "mission_type:rx",
                        "action:rx/a",
                        "action:rx/c"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("org"),
                held(
                        MutabilityPolicySource.empty(),
                        List.of(
                                edge("org::mission_type:rx", RelationType.REQUIRES, "org::action:rx/c"),
                                edge("directive:D", RelationType.OVERRIDES, "org::directive:D")),
                        "directive:X",
                        "directive:D"));

        assertThatThrownBy(snapshot()::merged).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(refusal.violations())
                    .extracting(violation -> violation.code())
                    .containsExactly(
                            "override_not_permitted",
                            "self_override",
                            "pack_reference_artifact_missing",
                            "mission_step_unlinked");
        });
    }

    @Test
    void theFloorTheNoticesCompareIsTheMergedFloorOfASoundMerge() {
        // Review F3 and N2: the notices compare the floor on both sides of a write, and it is the same whether or
        // not the merge was judged, so judging the after view's merge leaves the notices as they were. A preset item
        // names an artifact kind, never an action, so it cannot name the one kind of held URN a sound merge leaves
        // without a winner (a step of a mission type that lost its contest).
        pack(
                "org",
                PackLevel.ORG,
                List.of(),
                CompositionFacts.of(
                        List.of(),
                        List.of("directive:D", "directive:E"),
                        List.of(),
                        List.of(),
                        MutabilityPolicySource.empty(),
                        List.of(new Preset(
                                "team",
                                "a preset",
                                Map.of(
                                        ArtifactKind.DIRECTIVE,
                                        List.of(PresetItem.mustHave("D"), PresetItem.mustHave("E"))))),
                        List.of()));
        pack("project", PackLevel.PROJECT, List.of("org"), holding("directive:D"));
        ClosureView view = snapshot();
        RequiredFloor unmerged = view.mergedFloor();

        view.merged();

        assertThat(view.mergedFloor())
                .as("the floor, now that the merge is built")
                .isEqualTo(unmerged);
        assertThat(unmerged.requiredBy()).containsOnlyKeys(D, new Urn(NodeKind.DIRECTIVE, "E"));
    }

    /** Every configured pack, as the roots of a closure that holds them all. */
    private List<PackIdentifier> everyPack() {
        return configured.stream().map(ConfiguredPack::id).toList();
    }
}
