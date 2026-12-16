package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.CostTier;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.StepRoles;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.packs.domain.ClosureFacts;
import ai.speckitty.charter.packs.domain.ClosureFault;
import ai.speckitty.charter.packs.domain.ClosureVerdict;
import ai.speckitty.charter.packs.domain.GlossaryTerm;
import ai.speckitty.charter.packs.domain.InForceRequest;
import ai.speckitty.charter.packs.domain.InForceResolution;
import ai.speckitty.charter.packs.domain.InForceStates;
import ai.speckitty.charter.packs.domain.LayerMerge;
import ai.speckitty.charter.packs.domain.MergedClosure;
import ai.speckitty.charter.packs.domain.MergedRelations;
import ai.speckitty.charter.packs.domain.MutabilityLevel;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.PackCompanionFiles;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.Payload;
import ai.speckitty.charter.packs.domain.PerPackPolicy;
import ai.speckitty.charter.packs.domain.Preset;
import ai.speckitty.charter.packs.domain.ProfileEnhancementGateway;
import ai.speckitty.charter.packs.domain.RequiredFloor;
import ai.speckitty.charter.packs.domain.RolePins;
import ai.speckitty.charter.packs.domain.SlotCompose;
import ai.speckitty.charter.packs.domain.StepHolding;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;
import ai.speckitty.charter.packs.domain.rules.FacetRules;
import ai.speckitty.charter.packs.domain.rules.PackRulesets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * What one verified read of a composition closure answers (NFR-007, FR-009, FR-023): a read-only value an adapter maps
 * into its own snapshot, so no caller beyond it holds packs types. Every field comes from the same
 * {@link ConsistentRead}, so they all name the inputs {@link #fingerprint()} digests.
 *
 * @param packs the closure's packs in the offering's shape, in dependency order, each with its resolved edges
 * @param heldIds the ids each pack of the closure holds, per artifact kind, mission types included (one kind model,
 *     IC-20)
 * @param holderOf each held URN with the descriptor {@code pack_id} of the first pack, in the closure's order, that holds
 *     it: the pack a bare reference from outside the holders resolves to
 * @param floor the must-have items of the closure's governing presets, with the requiring packs. It is built from
 *     {@link #heldPresets()}, so it follows the copy of a preset that wins (ADR-0053 d6): the must-have items of a
 *     copy that loses require nothing. It holds held ids only: a must-have item no pack of the closure holds is in
 *     its {@link RequiredFloor#unheld()} report instead (A10)
 * @param policy the mutability policies of the closure's packs, by descriptor {@code pack_id}, each scoped to what
 *     the pack and the packs it builds on hold (A15), so a lock never reaches an unrelated pack's artifact
 * @param closurePackIds the closure's descriptor {@code pack_id}s, in closure order
 * @param heldPresets the closure's presets, each id once with its holding pack. When two packs of the closure hold one
 *     preset id, the last in merge order wins, the rule ADR-0053 d6 applies to layer overrides; {@link #presets()} is
 *     a view by id over this list
 * @param parents each closure pack's {@code parent_pack}, by descriptor {@code pack_id}; a pack without one is absent
 * @param fingerprint the verified digest of the inputs every field was read from
 * @param edges the typed edges of the closure's packs, indexed from the facts the same read holds; the reach answers
 *     from it with no further read
 * @param mergeInputs what {@link #merged()} builds the layer merge from: the composed packs and the facts the same read
 *     holds
 * @param closureFingerprint the verified digest of the packs IN the closure alone, from the same read: the closure's
 *     packs, their configured ids and levels in closure order, and the files of those packs. A change to a configured
 *     pack outside the closure leaves it as it is, where {@link #fingerprint()} (the digest of every configured pack)
 *     changes. It is what the effective reads' entity tags cover
 */
public record ClosureView(
        List<OfferingReadService.OfferingEntry> packs,
        Map<ArtifactKind, Set<String>> heldIds,
        Map<Urn, PackUlid> holderOf,
        RequiredFloor floor,
        PerPackPolicy policy,
        List<PackUlid> closurePackIds,
        List<HeldPreset> heldPresets,
        Map<PackUlid, PackUlid> parents,
        String fingerprint,
        EdgeIndex edges,
        MergeInputs mergeInputs,
        String closureFingerprint)
        implements ClosureFacts {

    /**
     * What the layer merge is built from: the composed closure and the facts the verified read holds, with the merge
     * kept once it is built. The merge never reads again (NFR-007); it is built on the first {@link #merged()} and not
     * before, so a read that never asks for it, {@code /offering} among them, never runs it. The write cascade asks for it
     * through {@link #reach} (FR-038).
     */
    public static final class MergeInputs {

        private static final MergeInputs NONE = new MergeInputs(List.of(), Map.of());

        private final List<PackUnderResolution> packs;
        private final Map<String, PackCompositionFacts> facts;
        private final WinnerSource winners;
        private @Nullable MergedView built;
        private @Nullable MergedRelations relations;
        private @Nullable FacetCatalog catalog;
        private List<ClosureFault> faults = List.of();

        /**
         * The inputs of a closure's merge, with no way to read the entity of a winner.
         *
         * @param packs the composed closure, in closure order
         * @param facts the facts each pack was read with, by configured identifier
         */
        public MergeInputs(List<PackUnderResolution> packs, Map<String, PackCompositionFacts> facts) {
            this(packs, facts, WinnerSource.none());
        }

        /**
         * The inputs of a closure's merge.
         *
         * @param packs the composed closure, in closure order
         * @param facts the facts each pack was read with, by configured identifier
         * @param winners where the entity of a winner is read from, when {@link #effectiveArtifact} asks
         */
        public MergeInputs(
                List<PackUnderResolution> packs, Map<String, PackCompositionFacts> facts, WinnerSource winners) {
            this.packs = List.copyOf(Objects.requireNonNull(packs, "packs"));
            this.facts = Map.copyOf(Objects.requireNonNull(facts, "facts"));
            this.winners = Objects.requireNonNull(winners, "winners");
        }

        WinnerSource winners() {
            return winners;
        }

        /** The composed closure, in closure order. */
        List<PackUnderResolution> packs() {
            return packs;
        }

        /** The facts each pack was read with, by configured identifier. */
        Map<String, PackCompositionFacts> facts() {
            return facts;
        }

        /**
         * The facet catalogue of the closure (I-1, D5), built on first use from the facts already read, never by a
         * second read.
         *
         * @return the catalogue
         */
        synchronized FacetCatalog facets() {
            FacetCatalog known = catalog;
            if (known == null) {
                known = FacetRules.catalogOf(
                        packs, pack -> facts.getOrDefault(pack.configured().id().value(), PackCompositionFacts.NONE));
                catalog = known;
            }
            return known;
        }

        /**
         * The applicability conditions an artifact writes in the pack that holds it.
         *
         * @param holder the configured id of the holding pack
         * @param artifact the artifact
         * @return its conditions, in authored order; empty when it writes none
         */
        List<ApplicabilityCondition> conditionsOf(String holder, Urn artifact) {
            return facts.getOrDefault(holder, PackCompositionFacts.NONE)
                    .conditions()
                    .getOrDefault(artifact.toString(), List.of());
        }

        /**
         * The enforcement a directive declares in the pack that holds it (I-1, D1).
         *
         * @param holder the configured id of the holding pack
         * @param artifact the artifact
         * @return its token; empty for an artifact that is no directive the pack holds
         */
        Optional<String> enforcementOf(String holder, Urn artifact) {
            return Optional.ofNullable(facts.getOrDefault(holder, PackCompositionFacts.NONE)
                    .enforcement()
                    .get(artifact.toString()));
        }

        /**
         * The inputs of a view built without the closure's packs: it merges nothing.
         *
         * @return the empty inputs
         */
        public static MergeInputs none() {
            return NONE;
        }

        /**
         * The union floor (A1), always computed from the composed closure and its facts ({@link LayerMerge#floorOf}),
         * never from the merge: it judges no layer override, so it is the same whether or not the merge was built, and
         * what the impact check compares before and after a write cannot move because a merge was judged. The merged
         * closure's own floor is restricted to its winners and so could differ only by an artifact held by a step that
         * lost its contest; a preset item names an artifact kind, never an action, so it cannot name one and the two
         * floors are equal for every merge that is built.
         */
        RequiredFloor floor() {
            return LayerMerge.floorOf(packs, facts);
        }

        /**
         * The layer merge, built once, and refused when the edge-index rules find a fault in it
         * ({@link PackRulesets#edgeIndexFaults}, #639, operator ruling D2): every fault, each with the code the
         * registration impact check answers for it, whatever the activation. They are a layer override the overridden
         * artifact's level forbids (C21) and an enhancement of a step whose mission type is locked along the closure
         * without the enhancing pack's own policy (C22 and C25 as amended, OD-2 (A)), both
         * {@code override_not_permitted}; an {@code overrides} edge the merge re-points to its own source
         * ({@code self_override}); and another pack's step link that names no step of the type in force
         * ({@code pack_reference_artifact_missing}). A merge that refuses before it ends (a step contest no entry
         * settles) answers its own refusal, unless a layer override it placed first breaks C21: the fault the merge
         * met first is the answer, as when C21 refused at the first artifact that broke it. A merge that stops before
         * it ends is not kept and is attempted again on the next call; a merge with edge-index faults is kept and
         * refused from its kept faults.
         */
        synchronized MergedView merged(PerPackPolicy policy, EdgeIndex edges) {
            Judged judged = judged(policy, edges);
            if (!judged.faults().isEmpty()) {
                throw PackRefusals.of(new ClosureVerdict(judged.faults()));
            }
            return judged.view().orElseThrow(() -> judged.refused().orElseThrow());
        }

        /**
         * The merged closure as the edge-index rules judge it, never refused: built with the merge, or, for a merge
         * that refused, the layer overrides it placed first ({@link MergedRelations#stopped}).
         */
        synchronized MergedRelations relations(PerPackPolicy policy, EdgeIndex edges) {
            return judged(policy, edges).relations();
        }

        /**
         * The edge-index faults the merge was judged with, kept with it: what a write's walker reads, so the rules run
         * once for a closure, however many reads and writes ask.
         */
        synchronized List<ClosureFault> edgeIndexFaults(PerPackPolicy policy, EdgeIndex edges) {
            return judged(policy, edges).faults();
        }

        /** The merge and its edge-index faults, or the refusal the merge met. */
        private record Judged(
                Optional<MergedView> view,
                MergedRelations relations,
                List<ClosureFault> faults,
                Optional<CharterRefusal> refused) {}

        private Judged judged(PerPackPolicy policy, EdgeIndex edges) {
            if (built != null) {
                return new Judged(
                        Optional.of(built),
                        Objects.requireNonNull(relations, "built with the merge"),
                        faults,
                        Optional.empty());
            }
            return switch (LayerMerge.attempt(packs, facts, policy)) {
                case LayerMerge.Refused refused -> {
                    MergedRelations stopped = MergedRelations.stopped(packs, policy, refused.overrides());
                    yield new Judged(
                            Optional.empty(),
                            stopped,
                            PackRulesets.edgeIndexFaults(stopped),
                            Optional.of(refused.refusal()));
                }
                case LayerMerge.Merged answered -> {
                    MergedClosure merged = answered.closure();
                    EdgeIndex placed = edges.merged(merged);
                    MergedRelations judged = MergedRelations.of(
                            packs,
                            pack -> facts.getOrDefault(pack.configured().id().value(), PackCompositionFacts.NONE)
                                    .edges(),
                            policy,
                            merged,
                            edges.placedEdges(),
                            placed.placedEdges());
                    faults = PackRulesets.edgeIndexFaults(judged);
                    relations = judged;
                    built = new MergedView(merged, placed);
                    yield new Judged(Optional.of(built), judged, faults, Optional.empty());
                }
            };
        }
    }

    /**
     * Where the entity of a winning artifact is read from: the one read the merge does not hold, because the facts it
     * is built from name the artifacts and never carry them. The view that {@link ClosureQueries} builds checks every
     * read against the closure digest it was verified at and refuses {@code stale_input} when the packs moved.
     */
    public interface WinnerSource {

        /**
         * Reads one artifact of a pack.
         *
         * @param pack the configured pack that holds the version in force
         * @param kind the artifact's kind
         * @param id the artifact's id
         * @return the entity; empty when the pack holds no readable artifact of that kind and id
         */
        Optional<CharterArtifact> read(PackIdentifier pack, ArtifactKind kind, String id);

        /**
         * Reads several artifacts, each from the pack that holds it and, when the nodes are asked, with the node that
         * pack declares for it, in one batch: a source over the pack store loads each holding pack once, reads its
         * graph documents once when the nodes are asked and not at all when they are not, and checks the closure digest
         * once, after the batch, so a read that asks for many entities (an effective read's {@code include}, J5) pays
         * one load per pack, not one per artifact, and every entity and node of the batch come from the state the check
         * verifies.
         *
         * @param holders each artifact and the configured pack that holds the version in force
         * @param withNodes whether the nodes are read; when not, each entity carries {@link NodeAttribution#NONE} and no
         *     graph document is read for it, nor refuses the read
         * @return the entity and node of each artifact its pack holds readably; an artifact it does not is left out
         */
        default Map<Urn, WinningEntity> readAll(Map<Urn, PackIdentifier> holders, boolean withNodes) {
            Map<Urn, WinningEntity> found = new LinkedHashMap<>();
            holders.forEach((urn, pack) -> {
                urn.kind()
                        .artifactKind()
                        .flatMap(kind -> withNodes
                                ? readWithNode(pack, kind, urn.id())
                                : read(pack, kind, urn.id())
                                        .map(artifact -> new WinningEntity(artifact, NodeAttribution.NONE)))
                        .ifPresent(entity -> found.put(urn, entity));
            });
            return found;
        }

        /**
         * Reads the stored prompt companion of a step in one pack, as {@link PackCompanionFiles#stepFiles} gives it: the
         * bytes as stored, never a re-rendering. A source that cannot read the stored step files answers a wiring fault
         * ({@link IllegalStateException}).
         *
         * @param pack the configured pack at the step's place ({@link StepHolding#placeOf})
         * @param step the step, {@code action:M/s}
         * @return the prompt's bytes; empty when that pack's mission type gives the step no prompt
         */
        default Optional<Payload> stepPrompt(PackIdentifier pack, Urn step) {
            throw new IllegalStateException("this view was built without the stored step files and cannot read the"
                    + " prompt of " + step + " in pack " + pack.value());
        }

        /**
         * The profile enhancement merge and the inheritance along {@code specializes_from} (rulings D5 to D7) that
         * {@link #resolvedProfile} composes the effective agent profile with.
         *
         * @return the merge; empty for a source built without one, whose views compose no effective profile
         */
        default Optional<ProfileEnhancementGateway> profileMerge() {
            return Optional.empty();
        }

        /**
         * Reads one artifact of a pack and the provenance and tags the pack's graph documents declare for its node
         * (ADR-0045 decision 3), served on the effective read of an artifact from the pack that holds the version in
         * force: a source over the pack store reads the pack's graph documents once for both and checks the closure
         * digest after that read, so the entity and the node are of the state the check verifies (#769).
         *
         * @param pack the configured pack that holds the version in force
         * @param kind the artifact's kind
         * @param id the artifact's id
         * @return the entity and its node ({@link NodeAttribution#NONE} when the pack's shards declare neither); empty
         *     when the pack holds no readable artifact of that kind and id
         */
        Optional<WinningEntity> readWithNode(PackIdentifier pack, ArtifactKind kind, String id);

        /**
         * A source for a view built without the closure's packs: it has nothing to read from, so a read is a wiring fault
         * ({@link IllegalStateException}), never an unreadable pack.
         *
         * @return the source that refuses every read
         */
        static WinnerSource none() {
            return new WinnerSource() {
                @Override
                public Optional<CharterArtifact> read(PackIdentifier pack, ArtifactKind kind, String id) {
                    throw new IllegalStateException("this view was built without a pack store and cannot read the"
                            + " winner of " + kind + " " + id);
                }

                @Override
                public Optional<WinningEntity> readWithNode(PackIdentifier pack, ArtifactKind kind, String id) {
                    return read(pack, kind, id).map(artifact -> new WinningEntity(artifact, NodeAttribution.NONE));
                }
            };
        }
    }

    /**
     * The entity of a winning artifact and the node its holding pack declares for it, read together
     * ({@link WinnerSource#readAll}).
     *
     * @param artifact the entity of the version in force, as its pack stores it
     * @param node the provenance and tags that pack's graph documents declare for its node;
     *     {@link NodeAttribution#NONE} also when the read did not ask for the nodes
     */
    public record WinningEntity(CharterArtifact artifact, NodeAttribution node) {

        /**
         * Requires both.
         *
         * @param artifact the entity
         * @param node its node
         */
        public WinningEntity {
            Objects.requireNonNull(artifact, "artifact");
            Objects.requireNonNull(node, "node");
        }
    }

    /**
     * The pack that holds an artifact, as the reads name it.
     *
     * @param packId the configured identifier of the pack
     * @param level the level the pack is configured at
     */
    public record Holder(PackIdentifier packId, PackLevel level) {

        /**
         * Checks the fields.
         *
         * @param packId the holding pack's configured identifier
         * @param level the holding pack's level
         */
        public Holder {
            Objects.requireNonNull(packId, "packId");
            Objects.requireNonNull(level, "level");
        }
    }

    /**
     * An artifact as the winning copy of an activation's closure: the entity, the pack that holds it and, for an agent
     * profile, its governance.
     *
     * @param artifact the winning entity, as the winner's pack stores it (a kernel {@link CharterArtifact}: a caller
     *     narrows it to its kind)
     * @param holder the pack that holds the version in force: its configured identifier and level
     * @param governance the profile's governance under the activation; empty for every kind but {@code agent_profile}
     * @param node the provenance and tags the holding pack's graph documents declare for the winner's node
     */
    public record EffectiveArtifactView(
            CharterArtifact artifact,
            Holder holder,
            Optional<ProfileGovernance.Governance> governance,
            NodeAttribution node) {

        /**
         * Checks the fields.
         *
         * @param artifact the winning entity
         * @param holder the holding pack
         * @param governance the profile's governance
         * @param node the provenance and tags the holding pack's graph documents declare for the winner's node
         */
        public EffectiveArtifactView {
            Objects.requireNonNull(artifact, "artifact");
            Objects.requireNonNull(holder, "holder");
            Objects.requireNonNull(governance, "governance");
            Objects.requireNonNull(node, "node");
        }
    }

    /**
     * The effective agent profile under an activation (R8, #102; rulings D5 to D7 of ADR-0078), as
     * {@link #resolvedProfile} answers it.
     *
     * @param profile the effective profile: the stored winner of a profile that enhances another, else the winner merged
     *     with its in-force enhancers and folded under its in-force ancestors, each merged with its own
     * @param lineage the in-force ancestors, nearest first, each with the pack that holds it and its longest depth
     * @param enhances the agent profiles it enhances, in URN order; empty for a profile that enhances none
     */
    public record ResolvedProfile(
            CharterArtifact profile, List<ProfileGovernance.LineageLink> lineage, List<Urn> enhances) {

        /**
         * Checks and copies the fields.
         *
         * @param profile the effective profile
         * @param lineage the ancestors
         * @param enhances the enhanced profiles
         */
        public ResolvedProfile {
            Objects.requireNonNull(profile, "profile");
            lineage = List.copyOf(Objects.requireNonNull(lineage, "lineage"));
            enhances = List.copyOf(Objects.requireNonNull(enhances, "enhances"));
        }
    }

    /**
     * The closure as the layer merge sees it: the version of each artifact in force, and the typed edges re-homed
     * through the winners (FR-009, FR-010).
     *
     * @param closure the winners, the layer overrides, the languages and the merged presets
     * @param edges the closure's edges with no edge from a losing place and every edge to one ending at the winner
     */
    public record MergedView(MergedClosure closure, EdgeIndex edges) {

        /**
         * Checks the fields.
         *
         * @param closure the layer merge
         * @param edges the merged edges
         */
        public MergedView {
            Objects.requireNonNull(closure, "closure");
            Objects.requireNonNull(edges, "edges");
        }

        /**
         * The forward reach over the merged edges ({@link Reachability#reach}).
         *
         * @param request what to walk
         * @return what the walk reached, stopped at, left behind a stop and passed through
         */
        public ReachResult reach(ReachRequest request) {
            return Reachability.reach(edges, request);
        }

        /**
         * The {@code overrides} and {@code enhances} edges among the winners, as the in-force resolution reads them
         * (FR-013 to FR-016): from the merged index, so an edge a losing version declared is not among them. The binding
         * of a step enhancer is derived here, from the merged edges and before an edge to a non-winner is dropped (OD-6,
         * rule E6 as amended): a {@code step_enhancement} with exactly one {@code enhances} target, an {@code action:},
         * is bound to the mission type of the step when the closure holds the step ({@link StepHolding}), and the edge is
         * not counted; when it does not, the edge is kept though its target is no winner, so the enhancer is pruned for
         * its target. Every other shape keeps rule E6 as built. Every {@code overrides} edge is filed as a replacement
         * here; {@link ClosureView#inForce} files those of an overrider with conditions as conditional specialisations
         * (L22).
         *
         * @return each overrider and enhancer with the winning artifacts it names, and the bindings
         */
        InForceResolution.Edges resolutionEdges() {
            Map<Urn, Set<Urn>> overrides = new LinkedHashMap<>();
            Map<Urn, Set<Urn>> enhances = new LinkedHashMap<>();
            Map<Urn, Urn> derived = new LinkedHashMap<>();
            closure.winners().forEach((urn, winner) -> {
                List<Relationship> written = edges.inPack(winner.descriptorPackId())
                        .resolve(urn)
                        .map(CharterArtifact::derivedRelationships)
                        .orElse(List.of());
                written.stream()
                        .filter(edge -> edge.type() == RelationType.OVERRIDES)
                        .filter(edge -> closure.winners().containsKey(edge.to()))
                        .forEach(edge -> overrides
                                .computeIfAbsent(urn, ignored -> new LinkedHashSet<>())
                                .add(edge.to()));
                enhancements(urn, written, enhances, derived);
            });
            return new InForceResolution.Edges(overrides, Map.of(), enhances, derived);
        }

        /** Files the {@code enhances} edges of one winner, or the binding that stands for them (OD-6). */
        private void enhancements(
                Urn source, List<Relationship> written, Map<Urn, Set<Urn>> enhances, Map<Urn, Urn> derived) {
            Set<Urn> targets = new LinkedHashSet<>();
            written.stream()
                    .filter(edge -> edge.type() == RelationType.ENHANCES)
                    .forEach(edge -> targets.add(edge.to()));
            Optional<Urn> step = StepHolding.soleActionTarget(source, targets);
            if (step.isPresent() && edges.holdsStep(step.get())) {
                StepHolding.missionTypeOf(step.get()).ifPresent(missionType -> derived.put(source, missionType));
            } else if (step.isPresent()) {
                enhances.put(source, Set.of(step.get()));
            } else {
                targets.stream()
                        .filter(closure.winners()::containsKey)
                        .forEach(target -> enhances.computeIfAbsent(source, ignored -> new LinkedHashSet<>())
                                .add(target));
            }
        }
    }

    /**
     * A preset of the closure with the pack that holds it.
     *
     * @param preset the preset
     * @param descriptorPackId the descriptor {@code pack_id} of the holding pack
     */
    public record HeldPreset(Preset preset, PackUlid descriptorPackId) {

        /**
         * Checks the fields.
         *
         * @param preset the preset
         * @param descriptorPackId the holding pack
         */
        public HeldPreset {
            Objects.requireNonNull(preset, "preset");
            Objects.requireNonNull(descriptorPackId, "descriptorPackId");
        }
    }

    /**
     * Checks and copies every field.
     *
     * @param packs the closure's packs
     * @param heldIds the held ids per kind
     * @param holderOf the holder of each held URN
     * @param floor the required floor
     * @param policy the per-pack policies
     * @param closurePackIds the closure's {@code pack_id}s
     * @param heldPresets the presets, each id once
     * @param parents the parent of each pack that has one
     * @param fingerprint the verified digest
     * @param edges the closure's typed edges
     * @param mergeInputs what the layer merge is built from
     * @param closureFingerprint the digest of the closure's own packs
     */
    public ClosureView {
        packs = List.copyOf(Objects.requireNonNull(packs, "packs"));
        heldIds = copyOfHeld(Objects.requireNonNull(heldIds, "heldIds"));
        holderOf = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(holderOf, "holderOf")));
        Objects.requireNonNull(floor, "floor");
        Objects.requireNonNull(policy, "policy");
        closurePackIds = List.copyOf(Objects.requireNonNull(closurePackIds, "closurePackIds"));
        heldPresets = List.copyOf(Objects.requireNonNull(heldPresets, "heldPresets"));
        parents = Map.copyOf(Objects.requireNonNull(parents, "parents"));
        Objects.requireNonNull(fingerprint, "fingerprint");
        Objects.requireNonNull(edges, "edges");
        Objects.requireNonNull(mergeInputs, "mergeInputs");
        Objects.requireNonNull(closureFingerprint, "closureFingerprint");
    }

    /**
     * The forward reach over the merged edges ({@link MergedView#reach}), so the write cascade never follows an edge of
     * an artifact a later level replaced (FR-038, rule E20). Where no layer override exists the merged and the unmerged
     * walks agree. It builds the layer merge on its first call, from the read this view holds.
     *
     * @param request what to walk
     * @return what the walk reached, stopped at, left behind a stop and passed through
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged()} does
     */
    public ReachResult reach(ReachRequest request) {
        return merged().reach(request);
    }

    /**
     * The must-have items of the copy of every governing preset in force at each level the closure holds, with the requiring packs (A1, rule
     * C31): the floor the effective reads answer. Unlike {@link #floor()}, which follows the copy of a preset that wins,
     * it is the union across levels. It judges no layer override, so it is answered for a closure whose {@link #merged()}
     * refuses.
     *
     * @return the union floor
     */
    public RequiredFloor mergedFloor() {
        return mergeInputs.floor();
    }

    /**
     * The closure under the layer merge (FR-009 to FR-012): the version of each artifact in force across levels, every
     * version a later level replaced, and the typed edges re-homed through the winners. It is built from the composed
     * packs and the facts this verified read holds, on the first call, and kept: nothing is read again (NFR-007).
     * {@link #holderOf()} stays the first holder in closure order, which the compose's reference checks use; the merged
     * view answers the winner.
     *
     * @return the merge of the closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with every edge-index fault of the merge, each with its
     *     own code ({@link PackRulesets#edgeIndex}, #639): a layer override that breaks the owner's level (C21) or an
     *     enhancement of a step whose mission type is locked, {@code override_not_permitted}; an {@code overrides} edge
     *     the merge re-points to its own source (A12), {@code self_override}; another pack's step link that names no
     *     step of the type in force, {@code pack_reference_artifact_missing}
     */
    public MergedView merged() {
        return mergeInputs.merged(policy, edges);
    }

    /**
     * The facet catalogue of the closure (I-1, D5): the facets its packs declare and extend, and the faults of their
     * compose. A read never refuses for a fault; a value conflict makes the facts that name the value ambiguous.
     *
     * @return the catalogue
     */
    public FacetCatalog facetCatalog() {
        return mergeInputs.facets();
    }

    /**
     * The applicability conditions an artifact writes in the pack that holds it (I-1): those of the winner a read
     * serves, never merged across layers (C18).
     *
     * @param holder the configured id of the holding pack
     * @param artifact the artifact
     * @return its conditions, in authored order; empty when it writes none
     */
    public List<ApplicabilityCondition> conditionsOf(PackIdentifier holder, Urn artifact) {
        return mergeInputs.conditionsOf(holder.value(), artifact);
    }

    /**
     * The enforcement a directive declares in the pack that holds it (I-1, D1): that of the winner a read serves, as
     * authored, so that an inapplicable obligation is served as one.
     *
     * @param holder the configured id of the holding pack
     * @param artifact the artifact
     * @return its token; empty for an artifact that is no directive the pack holds
     */
    public Optional<String> enforcementOf(PackIdentifier holder, Urn artifact) {
        return mergeInputs.enforcementOf(holder.value(), artifact);
    }

    /**
     * The closure under the layer merge as the edge-index rules judge it (#639, ADR-0082 slice 4): what registration
     * and every write run those rules on, after the relation rules ({@link PackRulesets#composedClosure}). It is built
     * with {@link #merged()}, once, and never refused, so the write places each fault the read would refuse with.
     *
     * @return the merged relations; for a merge that refuses with its own code, the layer overrides it placed first
     */
    public MergedRelations mergedRelations() {
        return mergeInputs.relations(policy, edges);
    }

    /**
     * The edge-index faults of the closure's merge, as {@link #merged()} refuses with them, judged once with the merge
     * and kept: what registration and every write read, so they never run the rules again over a merge a read judged.
     *
     * @return the faults, rule by rule; empty when the merge is sound
     */
    public List<ClosureFault> edgeIndexFaults() {
        return mergeInputs.edgeIndexFaults(policy, edges);
    }

    /**
     * What is in force under a request, over the merged closure (FR-013 to FR-016). An overrider whose winner writes
     * applicability conditions is a conditional specialisation (I-1 spec §3.2, L22): it hides nothing at adoption.
     *
     * @param request what the document selects, denies and filters
     * @return one state per winning artifact and the rules not applied
     */
    public InForceStates inForce(InForceRequest request) {
        MergedView view = merged();
        MergedClosure closure = view.closure();
        return InForceResolution.resolve(
                closure,
                view.resolutionEdges()
                        .splitBy(overrider -> closure.winnerOf(overrider)
                                .filter(winner -> !mergeInputs
                                        .conditionsOf(winner.packId().value(), overrider)
                                        .isEmpty())
                                .isPresent()),
                request);
    }

    /**
     * Refuses a request whose step enhancements in force name a slot the prompt in force of their step does not declare
     * (C38, FR-001; {@link SlotCompose}): an enhancement in force, its winning copy only, judged against the prompt at
     * its step's place ({@link StepHolding#placeOf}). {@link #inForce} stays a pure resolution: a caller that composes asks this
     * explicitly, once the states are resolved (squad A3): the composing reads, the registration gate per stored
     * activation and the activation writes before they store. It reads nothing more than this view (NFR-007).
     *
     * @param states what {@link #inForce} answered for the request
     * @throws CharterRefusal with {@code PROMPT_SLOT_MISSING} for the first missing slot, by enhancement in the order the
     *     closure first holds them and then by fill, naming the enhancing pack and then the pack of the prompt in force;
     *     or as {@link #merged()} does
     */
    public void requireSlots(InForceStates states) {
        Objects.requireNonNull(states, "states");
        MergedView view = merged();
        Optional<SlotCompose.SlotViolation> first =
                SlotCompose.missing(view.closure(), mergeInputs.facts(), states).stream()
                        .findFirst();
        if (first.isEmpty()) {
            return;
        }
        Map<PackIdentifier, PackUnderResolution> byId = new LinkedHashMap<>();
        mergeInputs.packs().forEach(pack -> byId.putIfAbsent(pack.configured().id(), pack));
        SlotCompose.SlotViolation missing = first.get();
        throw new CharterRefusal(
                RefusalCode.PROMPT_SLOT_MISSING,
                missing.detail(pack -> Optional.ofNullable(byId.get(pack))
                        .map(held -> held.descriptor().name())
                        .orElse(pack.value())),
                missing.packs().stream().map(this::refusalPack).toList());
    }

    /**
     * The effective prompt of a step over the merged closure (FR-003, FR-005; ADR-0066 decisions 4, 5 and 9; research
     * R8 as amended by operator ruling Q3, 2026-11-13): the stored prompt companion at the step's place
     * ({@link #stepPlace}, the rule the step read and the action context use), every slot it declares and, per slot, the
     * fragments of the winning copies of the step enhancements in force ({@link EffectivePromptQuery}). It judges nothing
     * itself: the caller has run {@link #requireAction}, the mission-type check and {@link #requireSlots} on the same
     * states. The versions and the prompt are read from the packs against the closure digest this view was verified at;
     * the slots and fragments come from the facts this view holds.
     *
     * @param missionType the mission type
     * @param action the action
     * @param states what {@link #inForce} answered for the request
     * @return the effective prompt; no byte, no slot and no pack for a step with no prompt companion
     * @throws CharterRefusal as {@link #merged()} does, with {@code PACK_UNREADABLE} when the place's pack cannot read
     *     the companion, and with {@code STALE_INPUT} when the packs changed since this view was verified
     */
    public EffectivePromptQuery.EffectivePrompt effectivePrompt(
            String missionType, String action, InForceStates states) {
        Objects.requireNonNull(missionType, "missionType");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(states, "states");
        Urn step = Urn.action(missionType, action);
        Map<PackIdentifier, String> names = new LinkedHashMap<>();
        mergeInputs
                .packs()
                .forEach(pack -> names.putIfAbsent(
                        pack.configured().id(), pack.descriptor().name()));
        return EffectivePromptQuery.answer(
                step,
                stepPlace(missionType, action),
                merged().closure(),
                mergeInputs.facts(),
                urn -> states.stateOf(urn)
                        .filter(InForceStates.ArtifactState::active)
                        .isPresent(),
                pack -> Optional.ofNullable(names.get(pack))
                        .orElseThrow(() -> new IllegalStateException(
                                "pack " + pack.value() + " wins in the merge but is not a pack of the closure")),
                pack -> mergeInputs.winners().stepPrompt(pack, step));
    }

    /**
     * The effective graph over the merged closure (FR-018, rule E15): the artifacts in force plus each held step whose
     * mission type is in force, the merged edges among them, and the layer overrides of those nodes. The node predicate
     * is built here from the in-force states, never handed in (decision {@code 01M7037ZNKJ6JTRKGD7G695ZV1}); it reads
     * nothing more than this view (NFR-007).
     *
     * @param states what {@link #inForce} answered for the request
     * @return the graph
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged()} does
     */
    public GraphProjection mergedGraph(InForceStates states) {
        MergedView view = merged();
        Predicate<Urn> effective = effective(states);
        return GraphProjection.of(view.edges(), view.closure(), effective, tensions(view, effective));
    }

    /**
     * The tensions in force under a request (ADR-0045 decisions 8 to 10): each pair resolved symmetrically through the
     * layer merge from the edge its authoring pack wrote, with both sides in force, once, with the artifacts in force
     * that reconcile it ({@link TensionsInForce}). It reads nothing more than this view (NFR-007).
     *
     * @param states what {@link #inForce} answered for the request
     * @return the tensions in force
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged()} does
     */
    public TensionsInForce tensions(InForceStates states) {
        return tensions(merged(), effective(states));
    }

    private TensionsInForce tensions(MergedView view, Predicate<Urn> effective) {
        return TensionsInForce.of(mergeInputs.packs(), mergeInputs.facts(), edges, view, effective);
    }

    /**
     * The action context over the merged closure (FR-015, FR-019, rule E16 as amended by FR-008): the effective form of
     * ADR-0018's walk ({@link ActionContextWalk#walkEffective}) from the held step
     * {@code action:<missionType>/<action>} over the artifacts in force, with their enhancers, {@code depth} counting
     * {@code suggests} hops. Beside what the action's five steps reach, it lists under the ownership rule what the
     * mission type scopes and what no action and no mission type scopes, each entry naming its pass.
     *
     * @param missionType the mission type
     * @param action the action
     * @param depth the number of {@code suggests} hops, at least 0
     * @param states what {@link #inForce} answered for the request
     * @return what the action reaches; no entry, and {@code missionTypeInForce} false, for a mission type not in force
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code MISSION_TYPE_NOT_FOUND} or
     *     {@code ACTION_NOT_FOUND}, judged on the merged closure, or as {@link #merged()} does
     */
    public ActionContextWalk.Context actionContext(String missionType, String action, int depth, InForceStates states) {
        return new ActionContextWalk(merged().edges()).walkEffective(missionType, action, depth, effective(states));
    }

    /**
     * A consultation over the merged closure (ADR-0088): {@link ActionContextWalk#walkConsultation}, the ownership rule
     * with every dimension optional, over the artifacts in force; the profile's part takes the predicate of
     * {@link #governance}'s walk, terms included, as the profile's own read does.
     *
     * @param statement what the consultation states
     * @param depth the number of {@code suggests} hops, at least 0
     * @param states what {@link #inForce} answered for the request
     * @return the listing, what in force it leaves out, and the requirements it reaches that are not adopted
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link ActionContextWalk#requireStatement} refuses
     *     the names, or as {@link #merged()} does
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public ActionContextWalk.Consultation consultation(
            ActionContextWalk.Statement statement, int depth, InForceStates states) {
        return new ActionContextWalk(merged().edges())
                .walkConsultation(statement, depth, effective(states), effectiveOrTermInForce(states));
    }

    /**
     * Judges the names a consultation states on the merged closure and walks nothing: the same refusals as
     * {@link #consultation}, without an in-force resolution.
     *
     * @param statement what the consultation states
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link ActionContextWalk#requireStatement} refuses,
     *     or as {@link #merged()} does
     */
    public void requireConsultation(ActionContextWalk.Statement statement) {
        new ActionContextWalk(merged().edges()).requireStatement(statement);
    }

    /**
     * Judges the names of an action context on the merged closure and walks nothing: the same refusals as
     * {@link #actionContext}, without an in-force resolution.
     *
     * @param missionType the mission type
     * @param action the action
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code MISSION_TYPE_NOT_FOUND} or
     *     {@code ACTION_NOT_FOUND}, judged on the merged closure, or as {@link #merged()} does
     */
    public void requireAction(String missionType, String action) {
        new ActionContextWalk(merged().edges()).requireKnown(missionType, action);
    }

    /**
     * A profile's governance over the merged closure (FR-003, operator rulings on the walker rules): the profile walk
     * ({@link GovernanceWalk}) over the merged edges with the effective set as the predicate, as {@link #actionContext}
     * walks an action. The profile is the start and is exempt from the predicate. Each entry names the winner.
     *
     * @param profile the profile, {@code agent_profile:<id>}
     * @param depth the number of {@code suggests} hops, at least 0
     * @param states what {@link #inForce} answered for the request
     * @return the governance; no entry for a profile the merged closure does not hold
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged()} does
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public ProfileGovernance.Governance governance(Urn profile, int depth, InForceStates states) {
        MergedView view = merged();
        GovernanceWalk.Result walked =
                GovernanceWalk.over(view.edges()).walk(profile, depth, effectiveOrTermInForce(states));
        return ProfileGovernance.Governance.of(walked, urn -> winnerOf(view, urn));
    }

    /**
     * A profile's governance over this closure, taken as one pack's composed {@code depends_on} closure (fold W5): the
     * profile walk over the merged edges with every node in force, plus the edges written to a target the edge's place
     * does not hold, which are listed with {@code held} false and never walked from. Each held entry names the merge
     * winner, the copy whose edges the walk followed, as {@link #governance} does (operator ruling, decision {@code
     * 01M72NRA73EZ02HYYMBQQVRJF3}). {@link ProfileGovernance#ofPack} builds the view and calls this inside the caller's
     * verified read.
     *
     * @param profile the profile, {@code agent_profile:<id>}
     * @param depth the number of {@code suggests} hops, at least 0
     * @return the governance
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged()} does
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public ProfileGovernance.Governance packGovernance(Urn profile, int depth) {
        MergedView view = merged();
        GovernanceWalk.Result walked = GovernanceWalk.overWritten(view.edges()).walk(profile, depth, urn -> true);
        return ProfileGovernance.Governance.of(walked, urn -> winnerOf(view, urn));
    }

    private static Optional<Holder> winnerOf(MergedView view, Urn urn) {
        return view.closure().winnerOf(urn).map(winner -> new Holder(winner.packId(), winner.level()));
    }

    /**
     * The winning copy of an artifact under an activation: the entity of the version in force across levels, the pack
     * that holds it and, for an agent profile, its governance ({@link #governance}). The entity is read from the
     * winner's pack, against the closure digest this view was verified at; the merge, the holder and the governance read
     * nothing.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @param depth the number of {@code suggests} hops of a profile's governance, at least 0
     * @param states what {@link #inForce} answered for the request
     * @return the winner; empty when no pack of the closure holds the artifact
     * @throws CharterRefusal as {@link #merged()} does, with {@code PACK_UNREADABLE} when the winner's pack holds the
     *     artifact and cannot read it, and with {@code STALE_INPUT} when the packs changed since this view was verified
     */
    public Optional<EffectiveArtifactView> effectiveArtifact(
            ArtifactKind kind, String id, int depth, InForceStates states) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(states, "states");
        Optional<Urn> urn = urnOf(kind, id);
        MergedView view = merged();
        Optional<MergedClosure.Winner> winner = urn.flatMap(view.closure()::winnerOf);
        if (winner.isEmpty()) {
            return Optional.empty();
        }
        MergedClosure.Winner won = winner.get();
        // The entity and its node from one read, which checks the closure unchanged after it, so the check covers both.
        WinningEntity entity = mergeInputs
                .winners()
                .readWithNode(won.packId(), kind, id)
                .orElseThrow(() -> new CharterRefusal(
                        RefusalCode.PACK_UNREADABLE,
                        "pack `" + won.packId().value() + "` holds " + won.urn() + " and cannot read it"));
        Optional<ProfileGovernance.Governance> governance = kind == ArtifactKind.AGENT_PROFILE
                ? Optional.of(governance(won.urn(), depth, states))
                : Optional.empty();
        return Optional.of(new EffectiveArtifactView(
                entity.artifact(), new Holder(won.packId(), won.level()), governance, entity.node()));
    }

    /**
     * The winning entities of several artifacts under an activation, in one batch ({@link WinnerSource#readAll}): each
     * read from the pack that holds the version in force, with the node that pack declares for it when the nodes are
     * asked, against the closure digest this view was verified at. What {@link #effectiveArtifact} answers as its
     * {@code artifact} and, when asked, its {@code node} for each, without a governance, for a read that needs many
     * entities at once (an effective read's {@code include}, J5).
     *
     * @param urns the artifacts
     * @param withNodes whether each holding pack's graph documents are read for the nodes (an inline body serves the
     *     node); when not, no graph document is read and each entity carries {@link NodeAttribution#NONE}
     * @return the entity and node of each artifact the closure holds, by URN; an artifact no pack of the closure holds
     *     is left out
     * @throws CharterRefusal as {@link #effectiveArtifact} does
     */
    public Map<Urn, WinningEntity> winningEntities(Collection<Urn> urns, boolean withNodes) {
        Objects.requireNonNull(urns, "urns");
        MergedView view = merged();
        Map<Urn, PackIdentifier> holders = new LinkedHashMap<>();
        for (Urn urn : urns) {
            view.closure().winnerOf(urn).ifPresent(winner -> holders.put(urn, winner.packId()));
        }
        Map<Urn, WinningEntity> found = mergeInputs.winners().readAll(holders, withNodes);
        holders.forEach((urn, pack) -> {
            if (!found.containsKey(urn)) {
                throw new CharterRefusal(
                        RefusalCode.PACK_UNREADABLE,
                        "pack `" + pack.value() + "` holds " + urn + " and cannot read it");
            }
        });
        return found;
    }

    /**
     * The effective agent profile under an activation (R8, #102; rulings D5, D6 and D7 of ADR-0078). The chain is the
     * profile's in-force {@code specializes_from} ancestors, as the lineage step of the governance walk answers them
     * ({@link ProfileGovernance.Governance#lineage()}), the deepest first, then by the closure position of the pack that
     * holds each and by URN, and the profile last. Each profile of the chain is merged with its own in-force enhancers in
     * closure order, the nearest pack last ({@link ProfileEnhancers}), then the chain is folded root to leaf by per-field
     * replacement, identity fields never inherited ({@link ProfileEnhancementGateway#compose}). A profile that enhances
     * another agent profile answers its own stored body: it is merged into what it enhances, and never itself composed.
     *
     * @param id the profile's id
     * @param states what {@link #inForce} answered for the request
     * @return the effective profile with its lineage; empty when no pack of the closure holds the profile
     * @throws CharterRefusal as {@link #effectiveArtifact} does, and with {@code PROFILE_ENHANCEMENT_DROPS_FIELD} when an
     *     in-force enhancement of a profile of the chain would drop part of it: content stored before the rule, so the
     *     packs are at fault. The refusal names the enhancing pack
     * @throws IllegalStateException when the view was built without the profile merge
     */
    public Optional<ResolvedProfile> resolvedProfile(String id, InForceStates states) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(states, "states");
        MergedView view = merged();
        Optional<MergedClosure.Winner> winner =
                urnOf(ArtifactKind.AGENT_PROFILE, id).flatMap(view.closure()::winnerOf);
        if (winner.isEmpty()) {
            return Optional.empty();
        }
        MergedClosure.Winner won = winner.get();
        List<ProfileGovernance.LineageLink> lineage =
                governance(won.urn(), 0, states).lineage();
        List<Urn> enhances = ProfileEnhancers.targetsOf(view, won.urn());
        if (!enhances.isEmpty()) {
            return Optional.of(new ResolvedProfile(profileOf(won), lineage, enhances));
        }
        ProfileEnhancementGateway merge = mergeInputs
                .winners()
                .profileMerge()
                .orElseThrow(() -> new IllegalStateException(
                        "this view was built without the profile merge and cannot compose " + won.urn()));
        Map<Urn, List<MergedClosure.Winner>> enhancers = ProfileEnhancers.of(view, closurePackIds);
        Predicate<Urn> inForce = effective(states);
        List<ProfileEnhancementGateway.Layer> chain = new ArrayList<>();
        for (MergedClosure.Winner profile : chainOf(view, lineage, won)) {
            List<ProfileEnhancementGateway.Enhancing> enhancing =
                    enhancers.getOrDefault(profile.urn(), List.of()).stream()
                            .filter(enhancer -> inForce.test(enhancer.urn()))
                            .map(enhancer ->
                                    new ProfileEnhancementGateway.Enhancing(profileOf(enhancer), enhancer.packId()))
                            .toList();
            chain.add(new ProfileEnhancementGateway.Layer(profileOf(profile), enhancing));
        }
        return switch (merge.compose(chain)) {
            case ProfileEnhancementGateway.Effective effective ->
                Optional.of(new ResolvedProfile(effective.profile(), lineage, List.of()));
            case ProfileEnhancementGateway.Dropped dropped ->
                throw new CharterRefusal(
                        RefusalCode.PROFILE_ENHANCEMENT_DROPS_FIELD,
                        dropped.detail(),
                        List.of(refusalPack(dropped.pack())));
        };
    }

    /** The chain of a profile, root to leaf: its ancestors, the deepest first, then the profile. */
    private List<MergedClosure.Winner> chainOf(
            MergedView view, List<ProfileGovernance.LineageLink> lineage, MergedClosure.Winner profile) {
        Comparator<MergedClosure.Winner> closureOrder = Comparator.comparingInt(
                        (MergedClosure.Winner held) -> closurePackIds.indexOf(held.descriptorPackId()))
                .thenComparing(MergedClosure.Winner::urn);
        record Ancestor(MergedClosure.Winner winner, int depth) {}
        List<MergedClosure.Winner> chain = lineage.stream()
                .flatMap(link ->
                        view.closure().winnerOf(link.urn()).map(held -> new Ancestor(held, link.depth())).stream())
                .sorted(Comparator.comparingInt((Ancestor ancestor) -> -ancestor.depth())
                        .thenComparing(Ancestor::winner, closureOrder))
                .map(Ancestor::winner)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        chain.add(profile);
        return chain;
    }

    /** The entity of a winner, read from the pack that holds it. */
    private CharterArtifact profileOf(MergedClosure.Winner winner) {
        return mergeInputs
                .winners()
                .read(winner.packId(), ArtifactKind.AGENT_PROFILE, winner.urn().id())
                .orElseThrow(() -> new CharterRefusal(
                        RefusalCode.PACK_UNREADABLE,
                        "pack `" + winner.packId().value() + "` holds " + winner.urn() + " and cannot read it"));
    }

    /**
     * A refusal's pack: its descriptor id and name, as the closure composed it. Every pack the merge names (a winner's,
     * an enhancer's, a slot's) is a pack of the closure, so the refusal names the pack the closure holds and never one
     * it does not.
     *
     * @throws IllegalStateException when no pack of the closure is registered under {@code pack}
     */
    private RefusalPack refusalPack(PackIdentifier pack) {
        return mergeInputs.packs().stream()
                .filter(held -> held.configured().id().equals(pack))
                .findFirst()
                .map(held -> new RefusalPack(
                        held.descriptorId(), pack, held.descriptor().name()))
                .orElseThrow(() -> new IllegalStateException(
                        "pack " + pack.value() + " is named by the merge but is not a pack of the closure"));
    }

    /**
     * The place of a step over the merged closure ({@link StepHolding#placeOf}; research R8 as amended by operator ruling
     * Q3, A7, DIV-243): the pack whose version of the mission type the step is read from, the winner of
     * {@code mission_type:<missionType>} when that version declares the step, else the merged winner of
     * {@code action:<missionType>/<action>} when its version does. The one rule places the step for the step read, the
     * action context's links, the prompt read ({@link #effectivePrompt}) and the slot check
     * ({@link #requireSlots}), so none names or judges another version. It answers from the merge and the facts this view
     * was verified with, and reads nothing.
     *
     * @param missionType the mission type
     * @param action the step
     * @return the place's pack; empty when no version at either place declares the step, and for a name that is no step
     * @throws CharterRefusal as {@link #merged()} does
     */
    public Optional<PackIdentifier> stepPlace(String missionType, String action) {
        Objects.requireNonNull(missionType, "missionType");
        Objects.requireNonNull(action, "action");
        Optional<Urn> step;
        try {
            step = Optional.of(Urn.action(missionType, action));
        } catch (IllegalArgumentException invalid) {
            step = Optional.empty();
        }
        MergedClosure closure = merged().closure();
        return step.flatMap(held -> StepHolding.placeOf(held, closure, mergeInputs.facts()));
    }

    /**
     * The role a step names at its place ({@link #stepPlace}; ADR-0032 decision 1): the role the version of the mission
     * type at the step's place gives the step, so the step-keyed profile selection reads the step the step read, the
     * action context and the prompt read answer. A step names a role and never a profile, and a substep never delegates
     * to one (slice F), so the role is the only source of a step's profile. The version is read from the place's pack
     * against the closure digest this view was verified at.
     *
     * @param missionType the mission type
     * @param action the step
     * @return the step's role; empty when the step declares none, or no version at either place declares the step
     * @throws CharterRefusal as {@link #merged()} does, with {@code PACK_UNREADABLE} when the place's pack cannot read the
     *     mission type, and with {@code STALE_INPUT} when the packs changed since this view was verified
     */
    public Optional<String> stepRole(String missionType, String action) {
        return stepPlace(missionType, action).flatMap(place -> {
            CharterArtifact type = mergeInputs
                    .winners()
                    .read(place, ArtifactKind.MISSION_TYPE, missionType)
                    .orElseThrow(() -> new CharterRefusal(
                            RefusalCode.PACK_UNREADABLE,
                            "pack `" + place.value() + "` holds the step " + missionType + "/" + action
                                    + " and cannot read its mission type"));
            return type instanceof StepRoles roles ? roles.stepRole(action) : Optional.empty();
        });
    }

    /**
     * The model tier one step declares at its place (ADR-0080 decision 13), read as {@link #stepRole} reads the role.
     *
     * @param missionType the mission type of the step
     * @param action the step
     * @return the step's tier; empty when the step declares none, or no version at either place declares the step
     * @throws CharterRefusal as {@link #stepRole} does
     */
    public Optional<CostTier> stepModelTier(String missionType, String action) {
        return stepPlace(missionType, action).flatMap(place -> {
            CharterArtifact type = mergeInputs
                    .winners()
                    .read(place, ArtifactKind.MISSION_TYPE, missionType)
                    .orElseThrow(() -> new CharterRefusal(
                            RefusalCode.PACK_UNREADABLE,
                            "pack `" + place.value() + "` holds the step " + missionType + "/" + action
                                    + " and cannot read its mission type"));
            return type instanceof StepRoles steps ? steps.stepModelTier(action) : Optional.empty();
        });
    }

    /**
     * The pack that holds the version of an artifact in force across the closure's levels, read from the merge alone:
     * what a rule over the closure, such as the fallback-profile rule (ADR-0068), loads the entity from.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @return the winner's pack; empty when no pack of the closure holds the artifact
     */
    @Override
    public Optional<PackIdentifier> winnerPackOf(ArtifactKind kind, String id) {
        return heldWinner(kind, id).map(MergedClosure.Winner::packId);
    }

    /**
     * The winner of one artifact across the closure's levels, read from the merge alone, as {@link #heldWinners} lists
     * it: looked up by its URN in the merged closure, not found by filtering the list of its kind.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @return the winner; empty when no pack of the closure holds the artifact, or the id is no URN id
     * @throws CharterRefusal as {@link #merged()} does
     */
    public Optional<MergedClosure.Winner> heldWinner(ArtifactKind kind, String id) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        return urnOf(kind, id).flatMap(merged().closure()::winnerOf);
    }

    /**
     * The versions of an artifact that some of the closure's packs hold among themselves, read from those packs' own
     * copies (never from the merge's override records, which keep no record of a same-level contest a distribution
     * pack settles): of the given packs that hold the artifact, the copies at the most derived level, in closure order.
     * It is how a pack sees an artifact its own closure holds when another pack of this closure overrides it (#717: the
     * version a pinning pack pinned). If the packs' closure holds two copies at one level, one human and one agent,
     * the pinner counts as a human author and the pin read refuses: deliberately erring toward refusal.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @param packs the packs whose copies count
     * @return the copies at the most derived level any of the packs holds one at; empty when none of them holds it
     */
    public List<CharterArtifact> versionsWithin(ArtifactKind kind, String id, Set<PackIdentifier> packs) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(packs, "packs");
        EnumMap<PackLevel, List<CharterArtifact>> byLevel = new EnumMap<>(PackLevel.class);
        for (OfferingReadService.OfferingEntry entry : packs()) {
            if (packs.contains(entry.id())) {
                mergeInputs()
                        .winners()
                        .read(entry.id(), kind, id)
                        .ifPresent(copy -> byLevel.computeIfAbsent(entry.level(), level -> new ArrayList<>())
                                .add(copy));
            }
        }
        // An EnumMap iterates in level order (built-in, org, project), so the last group is the most derived level.
        List<CharterArtifact> mostDerived = List.of();
        for (List<CharterArtifact> copies : byLevel.values()) {
            mostDerived = copies;
        }
        return List.copyOf(mostDerived);
    }

    /**
     * The winners of one kind across the closure's levels, read from the merge alone: the version of each artifact of
     * the kind that the layer merge keeps, with the pack and level that hold it and its policy, whatever the kind. It is
     * what the activation reads of a kind the effective set does not resolve (an asset, research R2) list, since the
     * effective reads never list such a kind (decision {@code 01M702A71YF7WNDTG2AA89K8ZA}); a copy a nearer level
     * replaces is not among them.
     *
     * @param kind the artifacts' kind
     * @return the winners of the kind, by id in code-point order; empty when no pack of the closure holds one
     * @throws CharterRefusal as {@link #merged()} does
     */
    public List<MergedClosure.Winner> heldWinners(ArtifactKind kind) {
        Objects.requireNonNull(kind, "kind");
        NodeKind node = NodeKind.of(kind);
        return merged().closure().winners().values().stream()
                .filter(winner -> winner.urn().kind() == node)
                .sorted((left, right) -> Arrays.compare(
                        left.urn().id().codePoints().toArray(),
                        right.urn().id().codePoints().toArray()))
                .toList();
    }

    private static Optional<Urn> urnOf(ArtifactKind kind, String id) {
        try {
            return Optional.of(new Urn(NodeKind.of(kind), id));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    /**
     * The effective set as a predicate over URNs: the artifacts of an activatable kind in force. A step is none, and
     * neither is a template, an asset, a guard or a lifecycle, even when a lock puts it in force inside packs: the
     * effective reads never list them (decision {@code 01M702A71YF7WNDTG2AA89K8ZA}).
     */
    private static Predicate<Urn> effective(InForceStates states) {
        Objects.requireNonNull(states, "states");
        return urn ->
                urn.kind().artifactKind().filter(ArtifactKind::activatable).isPresent()
                        && states.stateOf(urn)
                                .filter(InForceStates.ArtifactState::active)
                                .isPresent();
    }

    /**
     * The effective set as a predicate over URNs, with the terms in force (operator ruling of 2026-11-14): a term is in
     * force while its glossary context is. The merged index links a term only where the context's winning copy holds it
     * (a losing copy holds none of its terms, {@link EdgeIndex}), so a term the winner does not hold is never reached.
     * Only the profile walk lists terms: the action walk and the graph projection keep {@link #effective}.
     */
    private static Predicate<Urn> effectiveOrTermInForce(InForceStates states) {
        Predicate<Urn> effective = effective(states);
        return urn -> effective.test(GlossaryTerm.contextOf(urn).orElse(urn));
    }

    /**
     * The closure's presets by id: a view over {@link #heldPresets()}, in its order.
     *
     * @return each preset id with the winning copy and its holding pack
     */
    public Map<String, HeldPreset> presets() {
        Map<String, HeldPreset> byId = new LinkedHashMap<>();
        heldPresets.forEach(held -> byId.put(held.preset().id(), held));
        return Collections.unmodifiableMap(byId);
    }

    /**
     * The {@code parent_pack} of a closure pack: the pack its descriptor extends.
     *
     * @param descriptorPackId the pack's descriptor {@code pack_id}
     * @return the parent's descriptor {@code pack_id}; empty for a pack that extends none
     */
    public Optional<PackUlid> parentOf(PackUlid descriptorPackId) {
        return Optional.ofNullable(parents.get(descriptorPackId));
    }

    /**
     * Whether a pack of the closure holds the artifact.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @return {@code true} when the closure holds it
     */
    @Override
    public boolean holds(ArtifactKind kind, String id) {
        return heldIds.getOrDefault(kind, Set.of()).contains(id);
    }

    /**
     * The level of a target along the closure, and the pack that set it ({@link PerPackPolicy#levelIn}).
     *
     * @param urn the target
     * @return the highest level the closure's packs declare, with the setting pack
     */
    public PerPackPolicy.Level lockOf(Urn urn) {
        return policy.levelIn(closurePackIds, urn);
    }

    /**
     * Whether a pack of the closure locks the target.
     *
     * @param urn the target
     * @return {@code true} when its level along the closure is {@link MutabilityLevel#LOCKED}
     */
    @Override
    public boolean isLocked(Urn urn) {
        return lockOf(urn).level() == MutabilityLevel.LOCKED;
    }

    // ---- what the closure walk reads (#556, ClosureFacts) ----------------------------------------------------------

    @Override
    public RolePins pinsOf(PackIdentifier pack) {
        return ClosureRoleFacts.of(this).pinsOf(pack);
    }

    @Override
    public List<String> pinnedRoles() {
        return ClosureRoleFacts.of(this).pinnedRoles();
    }

    @Override
    public List<PackIdentifier> pinConflict(String role) {
        return ClosureRoleFacts.of(this).pinFor(role) instanceof ClosureRoleFacts.PinFact.Conflict conflict
                ? conflict.packs()
                : List.of();
    }

    @Override
    public Optional<ProfileEnhancements> profileEnhancements() {
        boolean anyProfileEnhanced = edges.links().stream()
                .anyMatch(link -> link.relation() == RelationType.ENHANCES
                        && link.source().kind() == NodeKind.of(ArtifactKind.AGENT_PROFILE)
                        && link.target().kind() == NodeKind.of(ArtifactKind.AGENT_PROFILE));
        if (!anyProfileEnhanced) {
            return Optional.empty();
        }
        MergedView view;
        try {
            view = merged();
        } catch (CharterRefusal unmerged) {
            // A closure whose layers do not merge is not the walk's to judge: the write that leaves it so is refused by
            // the rules and the stores that own the layer merge, with their own code.
            return Optional.empty();
        }
        return Optional.of(
                new ProfileEnhancements(view.closure().winners(), ProfileEnhancers.of(view, closurePackIds)));
    }

    @Override
    public List<RefusalPack> named(List<PackIdentifier> named) {
        return named.stream()
                .flatMap(id -> packs.stream().filter(entry -> entry.id().equals(id)).findFirst().stream())
                .map(entry -> new RefusalPack(entry.descriptorPackId(), entry.id(), entry.name()))
                .toList();
    }

    /**
     * Whether the closure requires the target: a governing preset requires it, or a pack locks it (ADR-0012 D7, locked
     * implies required).
     *
     * @param urn the target
     * @return {@code true} when it is on the floor or locked
     */
    public boolean isRequired(Urn urn) {
        return floor.isRequired(urn) || isLocked(urn);
    }

    private static Map<ArtifactKind, Set<String>> copyOfHeld(Map<ArtifactKind, Set<String>> held) {
        Map<ArtifactKind, Set<String>> copy = new EnumMap<>(ArtifactKind.class);
        held.forEach((kind, ids) -> copy.put(kind, Set.copyOf(ids)));
        return Collections.unmodifiableMap(copy);
    }
}
