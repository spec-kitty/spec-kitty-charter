package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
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
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompanionFiles;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackNodeRepository;
import ai.speckitty.charter.packs.domain.PackRepository;
import ai.speckitty.charter.packs.domain.PackSources;
import ai.speckitty.charter.packs.domain.Payload;
import ai.speckitty.charter.packs.domain.PromptFacts;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Specialization;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * A profile's governance over a real {@link ClosureQueries} read: the activation-scoped walk over the merged closure
 * ({@link ClosureView#governance}), the winner read ({@link ClosureView#effectiveArtifact}) and the pack-scoped walk
 * ({@link ProfileGovernance}), each with the pack that holds every entry. Every case builds its own two-level closure.
 */
class ClosureViewGovernanceTest {

    private static final Urn P = urn("agent_profile:P");
    private static final Urn Q = urn("agent_profile:Q");
    private static final Urn D = urn("directive:D");

    private final List<ConfiguredPack> configured = new ArrayList<>();
    private final Map<String, PackDescriptor> descriptors = new HashMap<>();
    private final Map<String, PackCompositionFacts> facts = new HashMap<>();
    private final Map<String, Pack> stored = new HashMap<>();
    private final AtomicInteger whole = new AtomicInteger();
    private final AtomicInteger perPack = new AtomicInteger();
    private final AtomicInteger loads = new AtomicInteger();
    private final AtomicInteger nodeReads = new AtomicInteger();
    private final Map<String, Map<Urn, NodeAttribution>> declaredNodes = new HashMap<>();
    private final Map<String, Map<String, PackCompanionFiles.StepFiles>> stepFiles = new HashMap<>();
    private String digest = "1";

    private static Urn urn(String text) {
        return Urn.parse(text).orElseThrow();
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

    private static AgentProfile profile(String pack, String id, String name) {
        return AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(pack))
                .name(name)
                .role("implementer")
                .purpose("Purpose of " + id)
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                .build();
    }

    /** A pack that holds profiles (with their bodies) and other artifacts, and writes edges. */
    private void pack(
            String name,
            PackLevel level,
            List<String> dependsOn,
            List<String> profiles,
            List<String> others,
            Relationship... edges) {
        configured.add(new ConfiguredPack(new PackIdentifier(name), level));
        PackDescriptor descriptor = new PackDescriptor(
                FixtureUlids.of(name),
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                dependsOn.stream()
                        .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                        .toList());
        descriptors.put(name, descriptor);
        List<String> held = Stream.concat(profiles.stream().map(id -> "agent_profile:" + id), others.stream())
                .toList();
        facts.put(
                name,
                CompositionFacts.of(
                        List.of(),
                        held,
                        List.of(),
                        List.of(),
                        MutabilityPolicySource.empty(),
                        List.of(),
                        List.of(edges)));
        Pack.Builder pack = Pack.builder().id(new PackIdentifier(name)).descriptor(descriptor);
        profiles.forEach(id -> pack.artifact(profile(name, id, "Copy of " + id + " in " + name)));
        stored.put(name, pack.build());
    }

    /** A pack like {@link #pack} whose glossary contexts (among {@code others}) hold the terms, as bare URNs. */
    private void termHolder(
            String name,
            PackLevel level,
            List<String> dependsOn,
            List<String> profiles,
            List<String> others,
            List<String> terms,
            Relationship... edges) {
        pack(name, level, dependsOn, profiles, others, edges);
        PackCompositionFacts plain = facts.get(name);
        facts.put(
                name,
                CompositionFacts.of(
                        plain.changed(),
                        plain.held(),
                        plain.declared(),
                        plain.references(),
                        plain.policy(),
                        plain.presets(),
                        plain.edges(),
                        PromptFacts.NONE,
                        terms));
    }

    /**
     * builtin holds P and the glossary context g with lane and mission, and P's vocabulary names both terms; project
     * holds its own copy of g, which wins and holds lane alone.
     */
    private void aProfileWhoseVocabularyNamesTwoTermsOfAnOverriddenContext() {
        termHolder(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of("P"),
                List.of("glossary_context:g"),
                List.of("term:g/lane", "term:g/mission"),
                edge("agent_profile:P", RelationType.VOCABULARY, "term:g/lane"),
                edge("agent_profile:P", RelationType.VOCABULARY, "term:g/mission"));
        termHolder(
                "project",
                PackLevel.PROJECT,
                List.of("builtin"),
                List.of(),
                List.of("glossary_context:g"),
                List.of("term:g/lane"));
    }

    /** The inputs' digest, which tests move; each whole-source digest is counted, a closure's own is not. */
    private PackSources sources() {
        return new PackSources() {
            @Override
            public String fingerprint() {
                whole.incrementAndGet();
                return "sha256:" + digest.repeat(64);
            }

            @Override
            public String fingerprintOf(Collection<String> packNames) {
                perPack.incrementAndGet();
                return "sha256:" + digest.repeat(64);
            }
        };
    }

    private ClosureQueries queries() {
        return queries(true);
    }

    private ClosureQueries queries(boolean withPackStore) {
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
        ConsistentRead read = new ConsistentRead(sources());
        PackCatalogRepository catalog = () -> List.copyOf(configured);
        OfferingReadService offering =
                new OfferingReadService(catalog, repository, pack -> facts.get(pack.value()), read);
        PackRepository packs = new PackRepository() {
            @Override
            public Pack load(PackIdentifier pack) {
                loads.incrementAndGet();
                return stored.get(pack.value());
            }

            @Override
            public Loaded loadDeclared(PackIdentifier pack, PackNodeRepository.Unreadable unreadable) {
                assertThat(unreadable)
                        .as("a composed read judges every graph document")
                        .isEqualTo(PackNodeRepository.Unreadable.REFUSES);
                nodeReads.incrementAndGet();
                return new Loaded(
                        load(pack),
                        new PackNodeRepository.Declarations(
                                declaredNodes.getOrDefault(pack.value(), Map.of()), List.of()));
            }
        };
        PackCompanionFiles companions = (pack, type) -> type.kind() == ArtifactKind.MISSION_TYPE
                ? stepFiles.getOrDefault(pack.value() + " " + type.localId(), Map.of())
                : Map.of();
        return withPackStore
                ? new ClosureQueries(offering, catalog, read, packs, companions)
                : new ClosureQueries(offering, catalog, read);
    }

    private static InForceStates selecting(ClosureView view, Urn... urns) {
        return view.inForce(InForceRequest.selecting(Set.of(urns)));
    }

    /** built-in holds Q, which requires D; project holds P, which specializes from the built-in Q. */
    private void qualifiedParentInAnotherPack() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of("Q"),
                List.of("directive:D"),
                edge("agent_profile:Q", RelationType.REQUIRES, "directive:D"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("builtin"),
                List.of("P"),
                List.of(),
                edge("agent_profile:P", RelationType.SPECIALIZES_FROM, "builtin::agent_profile:Q"));
    }

    private static List<String> listed(ProfileGovernance.Governance governance) {
        return governance.entries().stream()
                .map(entry -> entry.urn().toString())
                .toList();
    }

    // ---- activation-scoped -----------------------------------------------------------------------------------------

    @Test
    void theActivationScopedWalkResolvesAParentQualifiedWithAnotherPackAndNamesTheWinnerOfEachEntry() {
        qualifiedParentInAnotherPack();
        ClosureView view = queries().snapshot(everyPack());

        ProfileGovernance.Governance governance = view.governance(P, 1, selecting(view, P, Q, D));

        assertThat(governance.profile()).isEqualTo(P);
        assertThat(governance.entries())
                .extracting(
                        ProfileGovernance.Entry::urn,
                        ProfileGovernance.Entry::step,
                        ProfileGovernance.Entry::via,
                        entry -> entry.holder().orElseThrow().packId().value(),
                        entry -> entry.holder().orElseThrow().level())
                .containsExactly(
                        tuple(Q, GovernanceWalk.Step.LINEAGE, P, "builtin", PackLevel.BUILT_IN),
                        tuple(D, GovernanceWalk.Step.REQUIRES, Q, "builtin", PackLevel.BUILT_IN));
    }

    @Test
    void anAncestorThePredicateRefusesIsNotListedAndSeedsNothingUnderAnActivation() {
        qualifiedParentInAnotherPack();
        ClosureView view = queries().snapshot(everyPack());

        ProfileGovernance.Governance governance = view.governance(P, 1, selecting(view, P, D));

        assertThat(listed(governance)).isEmpty();
    }

    @Test
    void aProfileOutOfForceIsStillWalkedUnderAnActivation() {
        qualifiedParentInAnotherPack();
        ClosureView view = queries().snapshot(everyPack());

        ProfileGovernance.Governance governance = view.governance(P, 1, selecting(view, Q, D));

        assertThat(listed(governance)).containsExactly("agent_profile:Q", "directive:D");
    }

    @Test
    void whereAHigherLevelPackHoldsACopyOfTheProfileItsEdgesAreTheOnesWalked() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of("P"),
                List.of("directive:Old", "directive:New"),
                edge("agent_profile:P", RelationType.REQUIRES, "directive:Old"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("builtin"),
                List.of("P"),
                List.of(),
                edge("agent_profile:P", RelationType.REQUIRES, "builtin::directive:New"));
        ClosureView view = queries().snapshot(everyPack());
        Urn old = urn("directive:Old");
        Urn fresh = urn("directive:New");

        ProfileGovernance.Governance governance = view.governance(P, 0, selecting(view, P, old, fresh));
        ProfileGovernance.Governance pack = view.packGovernance(P, 0);

        assertThat(listed(governance)).containsExactly("directive:New");
        assertThat(governance.entries().get(0).holder().orElseThrow().packId())
                .isEqualTo(new PackIdentifier("builtin"));
        assertThat(listed(pack))
                .as("the pack-scoped walk walks the merged view too")
                .containsExactly("directive:New");
    }

    // ---- the winner read -------------------------------------------------------------------------------------------

    @Test
    void theWinnerReadAnswersTheWinningEntityItsHolderAndForAProfileTheGovernance() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of("directive:D"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("builtin"),
                List.of("P"),
                List.of(),
                edge("agent_profile:P", RelationType.REQUIRES, "builtin::directive:D"));
        ClosureView view = queries().snapshot(everyPack());

        Optional<ClosureView.EffectiveArtifactView> found =
                view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "P", 1, selecting(view, P, D));

        ClosureView.EffectiveArtifactView winner = found.orElseThrow();
        CharterArtifact artifact = winner.artifact();
        assertThat(artifact).isInstanceOf(AgentProfile.class);
        assertThat(artifact.label()).as("the project's copy wins").isEqualTo("Copy of P in project");
        assertThat(winner.holder().packId()).isEqualTo(new PackIdentifier("project"));
        assertThat(winner.holder().level()).isEqualTo(PackLevel.PROJECT);
        assertThat(winner.governance()).isPresent();
        assertThat(listed(winner.governance().orElseThrow())).containsExactly("directive:D");
    }

    @Test
    void theWinningEntitiesOfManyArtifactsLoadEachHoldingPackOnceAndCheckTheDigestOnce() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P", "Q"), List.of());
        pack("project", PackLevel.PROJECT, List.of("builtin"), List.of("R"), List.of());
        ClosureView view = queries().snapshot(everyPack());
        Urn q = urn("agent_profile:Q");
        Urn r = urn("agent_profile:R");
        declaredNodes.put(
                "builtin",
                Map.of(
                        q, new NodeAttribution(Optional.of("builtin-origin"), List.of("q")),
                        r, new NodeAttribution(Optional.of("not the holder's, never served"), List.of())));
        declaredNodes.put("project", Map.of(r, new NodeAttribution(Optional.of("project-origin"), List.of())));
        Urn missing = urn("agent_profile:Missing");
        view.merged();
        int loadsBefore = loads.get();
        int checksBefore = perPack.get();
        view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "Q", 0, selecting(view, q));
        int loadsOfOne = loads.get() - loadsBefore;
        int checksOfOne = perPack.get() - checksBefore;

        loadsBefore = loads.get();
        checksBefore = perPack.get();
        int nodeReadsBefore = nodeReads.get();
        Map<Urn, ClosureView.WinningEntity> found = view.winningEntities(List.of(P, q, r, missing), true);

        assertThat(found).containsOnlyKeys(P, q, r);
        assertThat(found.get(r).artifact().label()).isEqualTo("Copy of R in project");
        assertThat(found.get(r).node())
                .as("the node the holding pack declares")
                .isEqualTo(new NodeAttribution(Optional.of("project-origin"), List.of()));
        assertThat(found.get(q).node()).isEqualTo(new NodeAttribution(Optional.of("builtin-origin"), List.of("q")));
        assertThat(found.get(P).node()).isEqualTo(NodeAttribution.NONE);
        assertThat(nodeReads.get() - nodeReadsBefore)
                .as("one read of the graph documents per holding pack, not one per artifact")
                .isEqualTo(2);
        assertThat(loads.get() - loadsBefore)
                .as("one load per holding pack, not one per artifact")
                .isEqualTo(2)
                .isLessThan(3 * loadsOfOne);
        assertThat(perPack.get() - checksBefore)
                .as("one check of the closure digest for the batch, as one read makes")
                .isEqualTo(checksOfOne);
    }

    @Test
    void theWinningEntitiesReadNoGraphDocumentWhenTheNodesAreNotAsked() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P", "Q"), List.of());
        ClosureView view = queries().snapshot(everyPack());
        Urn q = urn("agent_profile:Q");
        declaredNodes.put("builtin", Map.of(q, new NodeAttribution(Optional.of("builtin-origin"), List.of("q"))));
        view.merged();
        int nodeReadsBefore = nodeReads.get();

        Map<Urn, ClosureView.WinningEntity> found = view.winningEntities(List.of(P, q), false);

        assertThat(found).containsOnlyKeys(P, q);
        assertThat(found.get(q).node())
                .as("a declared node is not carried when the nodes are not asked")
                .isEqualTo(NodeAttribution.NONE);
        assertThat(nodeReads.get() - nodeReadsBefore)
                .as("a read that serves no node reads no graph document for it")
                .isZero();
        assertThat(view.winningEntities(List.of(q), true).get(q).node())
                .as("the same batch with the nodes asked carries the node")
                .isEqualTo(new NodeAttribution(Optional.of("builtin-origin"), List.of("q")));
        assertThat(nodeReads.get() - nodeReadsBefore).isEqualTo(1);
    }

    @Test
    void aWinningEntityThePackCannotReadIsRefusedAsTheWinnerReadRefusesIt() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of("directive:D"));
        ClosureView view = queries().snapshot(everyPack());

        assertThatThrownBy(() -> view.winningEntities(List.of(P, D), true))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
    }

    @Test
    void theWinnerReadOfAnotherKindCarriesNoGovernanceAndAnAbsentArtifactIsEmpty() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of("directive:D"));
        ClosureView view = queries().snapshot(everyPack());
        InForceStates states = selecting(view, P, D);

        assertThat(view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "Missing", 1, states))
                .isEmpty();
        assertThat(view.effectiveArtifact(ArtifactKind.DIRECTIVE, "Absent", 1, states))
                .isEmpty();
        assertThat(view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "not a valid id!", 1, states))
                .isEmpty();
    }

    @Test
    void theWinnerEntityIsReadAgainstTheDigestOfTheClosureTheViewWasVerifiedAt() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of());
        ClosureView view = queries().snapshot(everyPack());
        digest = "2";

        assertThatThrownBy(() -> view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "P", 0, selecting(view, P)))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.STALE_INPUT));
    }

    private static final String STORED_PROMPT = "# Step s\r\n\n<!-- spdd:notes:start --><!-- spdd:notes:end -->\n";

    /**
     * builtin holds mission type M, whose version declares its step s (the step's place), and s's prompt companion is
     * stored as {@link #STORED_PROMPT}.
     */
    private void aStepWithAStoredPrompt() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of(),
                List.of("mission_type:M", "action:M/s"),
                edge("mission_type:M", RelationType.REQUIRES, "action:M/s"));
        PackCompositionFacts held = facts.get("builtin");
        facts.put(
                "builtin",
                CompositionFacts.of(
                        held.changed(),
                        held.held(),
                        held.declared(),
                        held.references(),
                        held.policy(),
                        held.presets(),
                        held.edges(),
                        new PromptFacts(Map.of(), Map.of(), Map.of(Urn.missionType("M"), List.of("s")))));
        stored.put(
                "builtin",
                Pack.builder()
                        .id(new PackIdentifier("builtin"))
                        .descriptor(descriptors.get("builtin"))
                        .artifact(new MissionTypeStub(new PackIdentifier("builtin"), "M"))
                        .build());
        stepFiles.put(
                "builtin M",
                Map.of(
                        "s",
                        new PackCompanionFiles.StepFiles(
                                Optional.of(Payload.of(STORED_PROMPT.getBytes(StandardCharsets.UTF_8))),
                                Optional.empty())));
    }

    @Test
    void theStepPromptIsReadAgainstTheDigestOfTheClosureTheViewWasVerifiedAt() {
        aStepWithAStoredPrompt();
        ClosureView view = queries().snapshot(everyPack());
        InForceStates states = selecting(view, urn("mission_type:M"));
        digest = "2";

        assertThatThrownBy(() -> view.effectivePrompt("M", "s", states))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.STALE_INPUT));
    }

    @Test
    void theTwinTheStepPromptOfAClosureThatDidNotMoveIsServedAsStored() {
        aStepWithAStoredPrompt();
        ClosureView view = queries().snapshot(everyPack());

        EffectivePromptQuery.EffectivePrompt prompt =
                view.effectivePrompt("M", "s", selecting(view, urn("mission_type:M")));

        assertThat(prompt.prompt()).isEqualTo(Payload.of(STORED_PROMPT.getBytes(StandardCharsets.UTF_8)));
        assertThat(prompt.promptPackId()).contains(new PackIdentifier("builtin"));
    }

    @Test
    void aWinnerThePackStoreCannotProduceIsPackUnreadableWhileTheClosureDigestIsUnchanged() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of());
        stored.put(
                "builtin",
                Pack.builder()
                        .id(new PackIdentifier("builtin"))
                        .descriptor(descriptors.get("builtin"))
                        .build());
        ClosureView view = queries().snapshot(everyPack());

        assertThatThrownBy(() -> view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "P", 0, selecting(view, P)))
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
                    assertThat(refusal.getMessage()).contains("builtin").contains("agent_profile:P");
                });
    }

    @Test
    void aViewBuiltWithoutAPackStoreFailsTheWinnerReadAsAWiringFaultNotAsAnUnreadablePack() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("P"), List.of());
        ClosureView view = queries(false).snapshot(everyPack());

        assertThatThrownBy(() -> view.effectiveArtifact(ArtifactKind.AGENT_PROFILE, "P", 0, selecting(view, P)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("without a pack store");
    }

    /**
     * Operator ruling of 2026-11-14: a profile's vocabulary edge onto a term lists the term while its glossary
     * context's winning copy is in force and holds it. mission, which only the replaced builtin copy holds, is not
     * listed; with g out of force, neither term is.
     */
    @Test
    void aTermIsListedUnderAnActivationWhileItsContextsWinningCopyIsInForceAndHoldsIt() {
        aProfileWhoseVocabularyNamesTwoTermsOfAnOverriddenContext();
        ClosureView view = queries().snapshot(everyPack());
        Urn context = urn("glossary_context:g");

        ProfileGovernance.Governance inForce = view.governance(P, 1, selecting(view, P, context));

        assertThat(inForce.entries())
                .extracting(ProfileGovernance.Entry::urn, ProfileGovernance.Entry::step, ProfileGovernance.Entry::via)
                .containsExactly(tuple(urn("term:g/lane"), GovernanceWalk.Step.VOCABULARY, P));
        assertThat(listed(view.governance(P, 1, selecting(view, P))))
                .as("the control: g is not selected, so no term of it is in force")
                .isEmpty();
    }

    // ---- pack-scoped -----------------------------------------------------------------------------------------------

    @Test
    void thePackScopedWalkResolvesAQualifiedParentAndNamesTheMergeWinnerOfAnOverriddenArtifact() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of("Q"),
                List.of("directive:D"),
                edge("agent_profile:Q", RelationType.REQUIRES, "directive:D"));
        pack(
                "project",
                PackLevel.PROJECT,
                List.of("builtin"),
                List.of("P"),
                List.of("directive:D"),
                edge("agent_profile:P", RelationType.SPECIALIZES_FROM, "builtin::agent_profile:Q"));
        ClosureView view = queries().snapshot(everyPack());

        ProfileGovernance.Governance governance = view.packGovernance(P, 1);

        assertThat(governance.entries())
                .extracting(
                        ProfileGovernance.Entry::urn,
                        ProfileGovernance.Entry::held,
                        entry -> entry.holder().orElseThrow().packId().value())
                .as("the project's directive D overrides builtin's: the entry names the copy whose edges were walked")
                .containsExactly(tuple(Q, true, "builtin"), tuple(D, true, "project"));
        assertThat(view.governance(P, 1, selecting(view, P, Q, D)).entries())
                .as("under an activation the holder is the winner too: the project's copy of directive D")
                .extracting(entry -> entry.holder().orElseThrow().packId().value())
                .containsExactly("builtin", "project");
    }

    @Test
    void aParentTheProfilesPackDoesNotHoldIsListedNotHeldWithNoHolderAndNothingBelowItThoughADependencyHoldsIt() {
        pack(
                "builtin",
                PackLevel.BUILT_IN,
                List.of(),
                List.of("Base"),
                List.of("directive:D", "glossary_context:G"),
                edge("agent_profile:Base", RelationType.REQUIRES, "directive:D"),
                edge("agent_profile:Base", RelationType.VOCABULARY, "glossary_context:G"));
        pack(
                "qa",
                PackLevel.ORG,
                List.of("builtin"),
                List.of("P"),
                List.of(),
                edge("agent_profile:P", RelationType.SPECIALIZES_FROM, "agent_profile:Base"));
        ClosureView view = queries().snapshot(everyPack());

        ProfileGovernance.Governance governance = view.packGovernance(P, 1);

        assertThat(governance.entries())
                .as("the bare parent is qa's own Base, which qa does not hold: builtin's Base requires nothing of P")
                .extracting(
                        ProfileGovernance.Entry::urn, ProfileGovernance.Entry::held, ProfileGovernance.Entry::holder)
                .containsExactly(tuple(urn("agent_profile:Base"), false, Optional.empty()));
    }

    @Test
    void theProfileServiceWalksTheClosureOfOnePackInsideTheCallersVerifiedReadAndNeverReadsAgain() {
        qualifiedParentInAnotherPack();
        pack("unrelated", PackLevel.ORG, List.of(), List.of("Z"), List.of());
        ConsistentRead callerRead = new ConsistentRead(sources());
        ClosureQueries queries = queries();
        ProfileGovernance service = new ProfileGovernance(queries);
        AtomicInteger runs = new AtomicInteger();

        ConsistentRead.Verified<Optional<ProfileGovernance.Governance>> verified = callerRead.read("stale", () -> {
            runs.incrementAndGet();
            return service.ofPack(new PackIdentifier("project"), "P", 1);
        });

        assertThat(runs).hasValue(1);
        assertThat(verified.value().orElseThrow().entries())
                .extracting(entry -> entry.urn().toString())
                .containsExactly("agent_profile:Q", "directive:D");
        assertThat(whole.get())
                .as("the caller's two digests are the only whole-source digests: the walk opened no read of its own")
                .isEqualTo(2);
    }

    @Test
    void aChangeDuringTheCallersSupplierIsTheCallersStaleInputAndTheWalkIsNotRetried() {
        qualifiedParentInAnotherPack();
        ProfileGovernance service = new ProfileGovernance(queries());
        AtomicInteger runs = new AtomicInteger();
        ConsistentRead callerRead = new ConsistentRead(sources());

        assertThatThrownBy(() -> callerRead.read("stale", () -> {
                    runs.incrementAndGet();
                    Optional<ProfileGovernance.Governance> walked =
                            service.ofPack(new PackIdentifier("project"), "P", 1);
                    digest = "3";
                    return walked;
                }))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.STALE_INPUT));
        assertThat(runs).as("no inner retry").hasValue(1);
    }

    @Test
    void aProfileThePackClosureDoesNotHoldIsEmptyAndAClosureThatCannotComposeRefusesAsTheComposeDoes() {
        pack("builtin", PackLevel.BUILT_IN, List.of(), List.of("Q"), List.of());
        pack("broken", PackLevel.ORG, List.of("nowhere"), List.of("P"), List.of());
        ProfileGovernance service = new ProfileGovernance(queries());

        assertThat(service.ofPack(new PackIdentifier("builtin"), "P", 0)).isEmpty();
        assertThatThrownBy(() -> service.ofPack(new PackIdentifier("broken"), "P", 0))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_DEPENDENCY_UNKNOWN));
    }

    /** A mission type as the packs rings hold it: an artifact of kind {@code mission_type}. */
    private record MissionTypeStub(PackIdentifier packId, String localId) implements CharterArtifact {

        @Override
        public ArtifactKind kind() {
            return ArtifactKind.MISSION_TYPE;
        }

        @Override
        public Optional<String> schemaVersion() {
            return Optional.of("1.0");
        }

        @Override
        public String label() {
            return localId;
        }

        @Override
        public Optional<String> description() {
            return Optional.empty();
        }
    }

    /** Every configured pack, as the roots of a closure that holds them all. */
    private List<PackIdentifier> everyPack() {
        return configured.stream().map(ConfiguredPack::id).toList();
    }
}
