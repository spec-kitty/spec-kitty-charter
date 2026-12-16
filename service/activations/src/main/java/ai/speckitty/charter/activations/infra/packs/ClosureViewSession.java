package ai.speckitty.charter.activations.infra.packs;

import ai.speckitty.charter.activations.application.EffectiveHeldWinner;
import ai.speckitty.charter.activations.application.PacksSession;
import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.domain.ActionContext;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.Consultation;
import ai.speckitty.charter.activations.domain.EffectiveArtifactRead;
import ai.speckitty.charter.activations.domain.EffectivePrompt;
import ai.speckitty.charter.activations.domain.EffectiveSet;
import ai.speckitty.charter.activations.domain.EffectiveSkippedReport;
import ai.speckitty.charter.activations.domain.GovernanceFacts;
import ai.speckitty.charter.activations.domain.GraphSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.activations.domain.NodeRef;
import ai.speckitty.charter.activations.domain.ProfileResolution;
import ai.speckitty.charter.activations.domain.Reach;
import ai.speckitty.charter.activations.domain.ReachPlan;
import ai.speckitty.charter.activations.domain.TensionSnapshot;
import ai.speckitty.charter.activations.domain.WinningEntity;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.CostTier;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.RoleBearer;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.packs.application.ActionContextWalk;
import ai.speckitty.charter.packs.application.ClosureRoleFacts;
import ai.speckitty.charter.packs.application.ClosureView;
import ai.speckitty.charter.packs.application.EffectivePromptQuery;
import ai.speckitty.charter.packs.application.GovernanceWalk;
import ai.speckitty.charter.packs.application.GraphProjection;
import ai.speckitty.charter.packs.application.InForceProfiles;
import ai.speckitty.charter.packs.application.ProfileGovernance;
import ai.speckitty.charter.packs.application.ReachRequest;
import ai.speckitty.charter.packs.application.ReachResult;
import ai.speckitty.charter.packs.application.TensionsInForce;
import ai.speckitty.charter.packs.domain.Diagnostic;
import ai.speckitty.charter.packs.domain.GlossaryTerm;
import ai.speckitty.charter.packs.domain.InForceRequest;
import ai.speckitty.charter.packs.domain.InForceStates;
import ai.speckitty.charter.packs.domain.LayerOverride;
import ai.speckitty.charter.packs.domain.MergedClosure;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.StepHolding;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * A {@link PacksSession} over one {@link ClosureView}: the snapshot copied from the view, and every walk answered by the
 * same view, so the request reads the packs once (NFR-007). The adapter maps the activation domain's
 * {@link ReachPlan} to the packs slice's {@link ReachRequest} ({@code specializes_from} passing {@code requires} and
 * {@code scope} through when the plan follows the lineage, and the plan's {@code suggests} bound) and its {@link ReachResult} back to a {@link Reach}; a node
 * that is no artifact (an action) is left out of the answer, and a way it was reached by from a step of a mission type is
 * kept as that mission type's.
 */
final class ClosureViewSession implements PacksSession {

    private final ClosureView view;
    private final ClosureSnapshot snapshot;

    /**
     * The in-force states of the last request put to this session, so a request that asks for the set and for the graph or
     * the walk resolves once (NFR-003). A session serves one request, on one thread.
     */
    private @Nullable InForceRequest resolvedFor;

    private @Nullable InForceStates resolved;

    /** Whether the slot check passed for {@link #resolved}. */
    private boolean slotsChecked;

    /**
     * A session over a verified view.
     *
     * @param view the view of the request
     * @param snapshot the view, as the activation domain reads it
     */
    ClosureViewSession(ClosureView view, ClosureSnapshot snapshot) {
        this.view = Objects.requireNonNull(view, "view");
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    }

    @Override
    public ClosureSnapshot snapshot() {
        return snapshot;
    }

    @Override
    public Reach reach(ReachPlan plan) {
        return reachOf(view.reach(requestOf(plan)));
    }

    @Override
    public MergedSnapshot merged() {
        return mergedOf(view.merged(), view::enforcementOf);
    }

    @Override
    public InForceAnswer inForce(InForceQuery query) {
        return inForceOf(statesOf(query));
    }

    /**
     * The slot check of an activation write (C38, squad A3), asked of the document it is about to store. A closure whose
     * merge refuses has nothing to judge here: the write keeps the answer its own rules give it, as before this check,
     * and every composing read of the activation refuses with the merge's code (F6). The slot check's own refusal is
     * never caught.
     */
    @Override
    public void requireComposable(InForceQuery query) {
        InForceStates states;
        try {
            states = resolvedFor(query);
        } catch (CharterRefusal unmergeable) {
            return;
        }
        requireSlotsOnce(states);
    }

    @Override
    public GraphSnapshot graph(InForceQuery query) {
        return graphOf(view.mergedGraph(statesOf(query)));
    }

    @Override
    public List<TensionSnapshot> tensions(InForceQuery query) {
        return tensionsOf(view.tensions(statesOf(query)));
    }

    @Override
    public ActionContext actionContext(String missionType, String action, int depth, InForceQuery query) {
        return contextOf(view.actionContext(missionType, action, depth, statesOf(query)));
    }

    @Override
    public Consultation consultation(Consultation.Statement statement, int depth, InForceQuery query) {
        return consultationOf(view.consultation(statementOf(statement), depth, statesOf(query)));
    }

    /**
     * The activation domain's consultation for the packs slice's walk: the listing as {@link #consultedOf} maps it, and
     * the artifacts in force left out, the enhancers reported beside the listing and the requirements not adopted, each
     * of an activatable kind. A term the
     * profile's part lists is an item as its glossary context, so that context is never also left out.
     *
     * @param walked what the walk listed and reported
     * @return the consultation, as values
     */
    static Consultation consultationOf(ActionContextWalk.Consultation walked) {
        ActionContext listing = consultedOf(walked);
        // A term the profile's part lists is an item as its glossary context, so that context is listed, not left out.
        Set<ArtifactRef> listedRefs =
                listing.entries().stream().map(ActionContext.Reached::ref).collect(Collectors.toSet());
        return new Consultation(
                listing,
                walked.missionTypeInForce(),
                notListedOf(walked.notListed(), listedRefs),
                notListedOf(walked.reportedEnhancers(), listedRefs),
                walked.unadopted().stream()
                        .flatMap(required -> activatable(required.urn()).stream()
                                .map(ref -> new Consultation.UnadoptedRequirement(
                                        ref,
                                        required.requiredBy().stream()
                                                .map(Urn::toString)
                                                .toList())))
                        .toList());
    }

    /** The artifacts of an activatable kind among them that the listing does not hold, each with its owners. */
    private static List<Consultation.NotListed> notListedOf(
            List<ActionContextWalk.NotListed> artifacts, Set<ArtifactRef> listedRefs) {
        return artifacts.stream()
                .flatMap(left -> activatable(left.urn()).stream()
                        .filter(ref -> !listedRefs.contains(ref))
                        .map(ref -> new Consultation.NotListed(
                                ref, left.owners().stream().map(Urn::toString).toList())))
                .toList();
    }

    @Override
    public void requireConsultation(Consultation.Statement statement) {
        view.requireConsultation(statementOf(statement));
    }

    /**
     * The walk's statement. A profile id that is no URN id (empty, or holding the {@code ::} pack qualifier) names no
     * profile the closure can hold: it is refused {@code artifact_not_found}, as an unknown profile is.
     */
    private static ActionContextWalk.Statement statementOf(Consultation.Statement statement) {
        return new ActionContextWalk.Statement(
                statement.missionType(), statement.action(), statement.profile().map(ClosureViewSession::profileUrn));
    }

    private static Urn profileUrn(String id) {
        try {
            return new Urn(NodeKind.AGENT_PROFILE, id);
        } catch (IllegalArgumentException notAnId) {
            throw new CharterRefusal(
                    RefusalCode.ARTIFACT_NOT_FOUND, "no pack of the closure holds the agent profile `" + id + "`");
        }
    }

    @Override
    public Optional<EffectiveArtifactRead> effectiveArtifact(
            ArtifactKind kind, String id, int depth, InForceQuery query) {
        // One view answers the winner and the governance, against the digest the view was verified at; the states are
        // the ones every other question of this request put to the session already resolved.
        return view.effectiveArtifact(kind, id, depth, statesOf(query))
                .map(winner -> new EffectiveArtifactRead(
                        winner.artifact(),
                        winner.holder().packId().value(),
                        winner.holder().level(),
                        winner.governance().map(ClosureViewSession::governanceOf),
                        nodeOf(winner.node())));
    }

    /** The packs slice's node in this slice's own type: the edge re-maps, and neither slice's type crosses it. */
    private static ArtifactNodeFacts nodeOf(NodeAttribution node) {
        return new ArtifactNodeFacts(node.provenance(), node.tags());
    }

    @Override
    public Map<ArtifactRef, WinningEntity> winningEntities(List<ArtifactRef> artifacts, boolean withNodes) {
        Map<Urn, ArtifactRef> byUrn = new LinkedHashMap<>();
        artifacts.forEach(ref -> byUrn.put(new Urn(NodeKind.of(ref.kind()), ref.id()), ref));
        Map<ArtifactRef, WinningEntity> entities = new LinkedHashMap<>();
        view.winningEntities(byUrn.keySet(), withNodes)
                .forEach((urn, won) -> entities.put(
                        Objects.requireNonNull(byUrn.get(urn), "an asked urn"),
                        new WinningEntity(won.artifact(), nodeOf(won.node()))));
        return entities;
    }

    /**
     * Whether the pure resolution of the query, kept for the request, puts the artifact in force: no slot check, so a
     * read can refuse an artifact out of force before the closure's slot check refuses (research R10).
     */
    @Override
    public Optional<ProfileResolution> profileResolution(String id, InForceQuery query) {
        return view.resolvedProfile(id, statesOf(query))
                .map(resolved -> new ProfileResolution(
                        resolved.profile(),
                        resolved.lineage().stream()
                                .map(link -> new ProfileResolution.Lineage(
                                        link.urn().id(), link.pack().value(), link.depth()))
                                .toList(),
                        resolved.enhances().stream().map(Urn::id).toList()));
    }

    @Override
    public boolean isInForce(ArtifactRef artifact, InForceQuery query) {
        return resolvedFor(query)
                .stateOf(new Urn(NodeKind.of(artifact.kind()), artifact.id()))
                .filter(InForceStates.ArtifactState::active)
                .isPresent();
    }

    @Override
    public EffectivePrompt prompt(String missionType, String action, InForceQuery query) {
        return promptOf(view.effectivePrompt(missionType, action, statesOf(query)));
    }

    /**
     * The activation domain's effective prompt for the packs slice's: the stored bytes as UTF-8 text (the load checks
     * read every prompt as UTF-8), the configured id of each pack, and each diagnostic by an exhaustive switch.
     *
     * @param answer the packs slice's answer
     * @return the effective prompt, as values
     */
    static EffectivePrompt promptOf(EffectivePromptQuery.EffectivePrompt answer) {
        List<EffectivePrompt.Slot> slots = new ArrayList<>();
        for (EffectivePromptQuery.Slot slot : answer.slots()) {
            slots.add(new EffectivePrompt.Slot(
                    slot.slot().value(),
                    slot.fragments().stream()
                            .map(fragment -> new EffectivePrompt.Fragment(
                                    fragment.packId().value(),
                                    fragment.packName(),
                                    fragment.level(),
                                    fragment.enhancement(),
                                    fragment.text()))
                            .toList()));
        }
        return new EffectivePrompt(
                new String(answer.prompt().bytes(), StandardCharsets.UTF_8),
                answer.promptPackId().map(pack -> pack.value()),
                slots,
                answer.diagnostics().stream()
                        .map(ClosureViewSession::diagnosticOf)
                        .toList());
    }

    /**
     * A finding of the prompt read. The prompt query lists only a slot that holds text, the one code it carries; any
     * other is a fault (only the pack policy names the level diagnostic, {@code HexagonalArchitectureTest}).
     */
    private static EffectivePrompt.Diagnostic diagnosticOf(Diagnostic diagnostic) {
        if (diagnostic.code() != Diagnostic.Code.PROMPT_SLOT_NOT_EMPTY) {
            throw new IllegalStateException(
                    "The prompt read lists no " + diagnostic.code().token() + " diagnostic: " + diagnostic.detail());
        }
        return new EffectivePrompt.Diagnostic(
                EffectivePrompt.Diagnostic.Code.PROMPT_SLOT_NOT_EMPTY, diagnostic.detail());
    }

    @Override
    public List<EffectiveHeldWinner> heldWinners(ArtifactKind kind) {
        // The merge alone: the version each id keeps across the levels, whatever the kind, so an asset, which the
        // activation-domain merge leaves out, is answered too. No state is resolved.
        return view.heldWinners(kind).stream().map(ClosureViewSession::heldOf).toList();
    }

    @Override
    public Optional<EffectiveHeldWinner> heldWinner(ArtifactKind kind, String id) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        // The merged closure's own lookup by URN, the one winnerPackOf and the governance use.
        return view.heldWinner(kind, id).map(ClosureViewSession::heldOf);
    }

    /** The activation domain's value of a winner of the packs slice's merge, of any kind. */
    private static EffectiveHeldWinner heldOf(MergedClosure.Winner winner) {
        ArtifactRef ref = ArtifactRef.of(winner.urn())
                .orElseThrow(() -> new IllegalStateException(
                        "The merge listed " + winner.urn() + " as a winner of an artifact kind."));
        return new EffectiveHeldWinner(
                ref,
                winner.packId().value(),
                winner.level(),
                EffectiveSet.Policy.valueOf(winner.policy().level().name()));
    }

    @Override
    public void requireAction(String missionType, String action) {
        // The packs slice judges the names, whether or not the mission type is in force, so no in-force resolution and
        // no walk is paid for.
        view.requireAction(missionType, action);
    }

    /**
     * The profile candidates of one role: the packs slice's in-force profiles ({@link InForceProfiles}) and its closure
     * role facts ({@link ClosureRoleFacts}), over this session's view and its kept resolution, mapped to the activation
     * slice's values. A fallback the closure does not hold, which registration refuses, puts no fallback in force.
     */
    @Override
    public ProfileCandidates profileCandidates(Optional<String> role, InForceQuery query) {
        Objects.requireNonNull(role, "role");
        InForceStates states = statesOf(query);
        List<InForceProfiles.Profile> inForce = InForceProfiles.candidates(view, states);
        List<ProfileCandidates.Candidate> candidates =
                inForce.stream().map(ClosureViewSession::candidateOf).toList();
        ClosureRoleFacts facts = ClosureRoleFacts.of(view);
        ProfileCandidates.Pin pin = switch (role.map(facts::pinFor).orElseGet(ClosureRoleFacts.PinFact.None::new)) {
            case ClosureRoleFacts.PinFact.None _ -> new ProfileCandidates.Pin.None();
            case ClosureRoleFacts.PinFact.Pinned pinned -> pinOf(role.orElseThrow(), pinned, facts, inForce, states);
            case ClosureRoleFacts.PinFact.Conflict conflict ->
                new ProfileCandidates.Pin.Conflict(values(conflict.packs()));
        };
        ProfileCandidates.Fallback fallback = switch (facts.fallbackInForce()) {
            case ClosureRoleFacts.FallbackFact.None _ -> new ProfileCandidates.Fallback.None();
            case ClosureRoleFacts.FallbackFact.Declared declared ->
                InForceProfiles.held(view, declared.profileId(), states)
                        .<ProfileCandidates.Fallback>map(held -> new ProfileCandidates.Fallback.Held(
                                candidateOf(held), declared.pack().value()))
                        .orElseGet(ProfileCandidates.Fallback.None::new);
            case ClosureRoleFacts.FallbackFact.Conflict conflict ->
                new ProfileCandidates.Fallback.Conflict(values(conflict.packs()));
        };
        return new ProfileCandidates(candidates, pin, fallback);
    }

    /**
     * The pin of a role, judged by its authors' view (#717, ADR-0078 decision 4 as amended). Every pack of the closure
     * that pins the role is an author, and each sees the pinned profile as the most derived copies its own closure
     * holds ({@link ClosureView#versionsWithin}). The pin is to a human when any author's copy, or the version that
     * wins this closure, declares {@code performer: human}. Judging every author means a pack cannot loosen a pin by
     * repeating it over an override of its own. When an author holds the profile as human-performed and the version
     * that wins this closure is not, the pin is {@link ProfileCandidates.Pin.Overridden}, which the selection reads
     * refuse: the override would hand a role pinned to a human to an agent. If a pinner's own closure holds two copies
     * at one level, one human and one agent, the pinner counts as a human author and the read refuses: deliberately
     * erring toward refusal.
     *
     * <p>The winning version is read from the candidates already resolved when it is in force, and resolved again only
     * when it is not. Registration refuses a pin to a profile the pinning pack's closure does not hold
     * ({@code role_pin_unknown}), so a pin whose winner or whose author's copy is missing is a broken invariant, and it
     * fails closed rather than reading the pin as agent.
     */
    private ProfileCandidates.Pin pinOf(
            String role,
            ClosureRoleFacts.PinFact.Pinned pinned,
            ClosureRoleFacts facts,
            List<InForceProfiles.Profile> inForce,
            InForceStates states) {
        String profileId = pinned.profileId();
        InForceProfiles.Profile winner = inForce.stream()
                .filter(held -> held.profile().localId().equals(profileId))
                .findFirst()
                .or(() -> InForceProfiles.held(view, profileId, states))
                .orElseThrow(() -> new IllegalStateException(
                        "The pinned agent profile " + profileId + " is not held by the closure."));
        boolean winnerHuman = humanPerformed(winner.profile());
        if (winnerHuman) {
            // A human winner can only be Pinned: no author's copy changes that, so the authors are not read.
            return new ProfileCandidates.Pin.Pinned(profileId, pinned.pack().value(), winner.profile());
        }
        Optional<PackIdentifier> humanAuthor = Optional.empty();
        for (PackIdentifier author : facts.pinnersOf(role)) {
            List<CharterArtifact> copies =
                    view.versionsWithin(ArtifactKind.AGENT_PROFILE, profileId, facts.ownClosureOf(author));
            if (copies.isEmpty()) {
                throw new IllegalStateException("The pinned agent profile " + profileId
                        + " is not held by the closure of the pack " + author.value() + ", which pins it.");
            }
            if (humanAuthor.isEmpty() && copies.stream().anyMatch(ClosureViewSession::humanPerformed)) {
                humanAuthor = Optional.of(author);
            }
        }
        if (humanAuthor.isPresent()) {
            return new ProfileCandidates.Pin.Overridden(
                    profileId,
                    humanAuthor.get().value(),
                    winner.holder().packId().value());
        }
        // Not refused: no author holds the profile as human over a non-human winner, so the pin is to a human exactly
        // when the version in force is, and the pin carries that version.
        return new ProfileCandidates.Pin.Pinned(profileId, pinned.pack().value(), winner.profile());
    }

    /** Whether an agent profile declares {@code performer: human}; every profile the closure holds is a role bearer. */
    private static boolean humanPerformed(CharterArtifact profile) {
        if (!(profile instanceof RoleBearer bearer)) {
            throw new IllegalStateException("The agent profile " + profile.localId() + " is held as a "
                    + profile.getClass() + ", which declares no performer.");
        }
        return bearer.humanPerformed();
    }

    private static ProfileCandidates.Candidate candidateOf(InForceProfiles.Profile profile) {
        return new ProfileCandidates.Candidate(
                profile.profile(),
                profile.holder().packId().value(),
                profile.closurePosition(),
                profile.depth(),
                Set.copyOf(profile.ancestors()));
    }

    private static List<String> values(List<PackIdentifier> packs) {
        return packs.stream().map(PackIdentifier::value).toList();
    }

    /**
     * The winner's conditions as its holding pack writes them, each facet resolved in that pack
     * ({@link FacetCatalog#resolveInContent}).
     *
     * @throws IllegalStateException when a condition names no facet of the closure, which registration makes unreachable
     */
    @Override
    public List<Applicability.Condition> conditions(ArtifactRef artifact, String packId) {
        PackIdentifier holder = new PackIdentifier(packId);
        FacetCatalog catalog = view.facetCatalog();
        List<Applicability.Condition> out = new ArrayList<>();
        for (ApplicabilityCondition condition :
                view.conditionsOf(holder, Urn.parse(artifact.urn()).orElseThrow())) {
            if (!(catalog.resolveInContent(holder, condition.facet()) instanceof FacetCatalog.Resolution.Found found)) {
                // Registration and validate mode refuse a condition that names no facet of the closure, so none reaches
                // here.
                throw new IllegalStateException("pack " + packId + " holds " + artifact.urn() + ", whose condition on '"
                        + condition.facet().written() + "' names no facet of its closure");
            }
            out.add(new Applicability.Condition(
                    found.id().qualified(),
                    condition.mode() == ApplicabilityCondition.Mode.ANY_OF
                            ? Applicability.Mode.ANY_OF
                            : Applicability.Mode.NONE_OF,
                    condition.values()));
        }
        return out;
    }

    /** The step's place by the packs slice's one rule ({@link ClosureView#stepPlace}). */
    @Override
    public Optional<String> stepPlace(String missionType, String action) {
        return view.stepPlace(missionType, action).map(PackIdentifier::value);
    }

    /** The step's role at its place, by the packs slice's one place rule ({@link ClosureView#stepRole}). */
    @Override
    public Optional<String> stepRole(String missionType, String action) {
        return view.stepRole(missionType, action);
    }

    /** The step's model tier at its place, by the packs slice's one place rule ({@link ClosureView#stepModelTier}). */
    @Override
    public Optional<CostTier> stepModelTier(String missionType, String action) {
        return view.stepModelTier(missionType, action);
    }

    /**
     * What is in force under the query: resolved on the first ask and kept for a read request that asks again. The cache
     * holds one query: a write that asks for another document (a deactivate judges the early floor, then the committed
     * document) resolves again. Every states this session answers compose: the slot check (C38,
     * {@link ClosureView#requireSlots}) runs once per resolution, after the merge's own refusals (F6), so every composing
     * read of the request refuses {@code prompt_slot_missing} alike, and a states that refused is never answered.
     */
    InForceStates statesOf(InForceQuery query) {
        InForceStates states = resolvedFor(query);
        requireSlotsOnce(states);
        return states;
    }

    /** The pure resolution of the query, kept for the request ({@link ClosureView#inForce}). */
    private InForceStates resolvedFor(InForceQuery query) {
        InForceRequest request = requestOf(query);
        InForceStates states = resolved;
        if (states == null || !request.equals(resolvedFor)) {
            states = view.inForce(request);
            resolved = states;
            resolvedFor = request;
            slotsChecked = false;
        }
        return states;
    }

    /** The slot check of the kept resolution, once: a states that refused is judged, and refuses, again. */
    private void requireSlotsOnce(InForceStates states) {
        if (!slotsChecked) {
            view.requireSlots(states);
            slotsChecked = true;
        }
    }

    /**
     * The activation domain's graph for the packs slice's projection: every node a node reference can name, the edges
     * among them and the layer overrides of those nodes, in the order the projection gave them.
     *
     * @param graph the projection
     * @return the graph, as values
     */
    static GraphSnapshot graphOf(GraphProjection graph) {
        List<GraphSnapshot.Edge> edges = new ArrayList<>();
        for (GraphProjection.Edge edge : graph.edges()) {
            NodeRef.of(edge.source())
                    .ifPresent(source -> NodeRef.of(edge.target())
                            .ifPresent(target -> edges.add(new GraphSnapshot.Edge(
                                    source,
                                    edge.relation(),
                                    target,
                                    edge.when(),
                                    edge.reason(),
                                    nodesOf(edge.reconciledBy())))));
        }
        List<MergedSnapshot.LayerOverride> overrides = new ArrayList<>();
        for (LayerOverride replaced : graph.layerOverrides()) {
            NodeRef.of(replaced.urn())
                    .ifPresent(node -> overrides.add(
                            new MergedSnapshot.LayerOverride(node, side(replaced.winner()), side(replaced.loser()))));
        }
        return new GraphSnapshot(nodesOf(graph.nodes()), edges, overrides);
    }

    /**
     * The activation domain's context for the packs slice's walk: the artifacts in force the walk lists with their
     * enhancers, the candidates for a suggestion, and the enhancers in force of the step. Each entry and each candidate
     * keeps the pass that listed it, as its {@link ActionContext.AppliesThrough} (FR-009). The walk's step, via, hops and
     * pass root are its own: the context names artifacts, and the effective set decides their states.
     *
     * @param walked what the walk reached
     * @return the context, as values
     */
    static ActionContext contextOf(ActionContextWalk.Context walked) {
        if (!walked.missionTypeInForce()) {
            return ActionContext.notInForce();
        }
        List<ActionContext.Reached> entries = new ArrayList<>();
        for (ActionContextWalk.Entry entry : walked.entries()) {
            activatable(entry.urn())
                    .ifPresent(ref -> entries.add(new ActionContext.Reached(
                            ref, listOf(entry.enhancedBy()), appliesThroughOf(entry.pass()))));
        }
        List<ActionContext.SuggestionCandidate> candidates = new ArrayList<>();
        for (ActionContextWalk.SuggestionCandidate candidate : walked.suggestionCandidates()) {
            activatable(candidate.urn())
                    .ifPresent(ref -> candidates.add(new ActionContext.SuggestionCandidate(
                            ref, candidate.when(), candidate.reason(), appliesThroughOf(candidate.pass()))));
        }
        return new ActionContext(true, entries, candidates, listOf(walked.actionEnhancedBy()));
    }

    /**
     * The activation domain's context for the packs slice's consultation (ADR-0088), as {@link #contextOf} copies an
     * action's: the artifacts in force it lists with their enhancers and the part that listed each, and the candidates
     * for a suggestion. A term the profile's vocabulary step lists is carried as its glossary context, which is in
     * force while the term is listed (operator ruling of 2026-11-14), as {@link #governanceOf} carries it: an item of
     * the context is an artifact, and the term itself is answered by the profile's own read. Several terms of one
     * context, and the context listed in its own right, make one entry, of the earliest part that reached any of
     * them. What is no artifact an activation can select is dropped.
     *
     * @param consulted what the consultation reached
     * @return the context, as values
     */
    static ActionContext consultedOf(ActionContextWalk.Consultation consulted) {
        Map<ArtifactRef, ActionContext.Reached> byRef = new LinkedHashMap<>();
        for (ActionContextWalk.Entry entry : consulted.entries()) {
            Urn listed = GlossaryTerm.contextOf(entry.urn()).orElse(entry.urn());
            activatable(listed)
                    .ifPresent(ref -> byRef.merge(
                            ref,
                            new ActionContext.Reached(ref, listOf(entry.enhancedBy()), appliesThroughOf(entry.pass())),
                            (first, second) ->
                                    second.appliesThrough().compareTo(first.appliesThrough()) < 0 ? second : first));
        }
        List<ActionContext.Reached> entries = byRef.values().stream()
                .sorted(Comparator.comparing(reached -> reached.ref().urn(), ActivationDocument.CODE_POINT_ORDER))
                .toList();
        List<ActionContext.SuggestionCandidate> candidates = new ArrayList<>();
        for (ActionContextWalk.SuggestionCandidate candidate : consulted.suggestionCandidates()) {
            activatable(candidate.urn())
                    .ifPresent(ref -> candidates.add(new ActionContext.SuggestionCandidate(
                            ref, candidate.when(), candidate.reason(), appliesThroughOf(candidate.pass()))));
        }
        return ActionContext.consulted(entries, candidates, listOf(consulted.actionEnhancedBy()));
    }

    /**
     * The activation domain's name for a part of the ownership rule: the passes of the effective walk and the
     * consultation's, in the same order (research R3; ADR-0088).
     *
     * @param pass the pass that listed an entry or reached a candidate
     * @return its appliesThrough
     */
    static ActionContext.AppliesThrough appliesThroughOf(ActionContextWalk.Pass pass) {
        return switch (pass) {
            case ACTION -> ActionContext.AppliesThrough.ACTION;
            case MISSION_TYPE -> ActionContext.AppliesThrough.MISSION_TYPE;
            case PROFILE -> ActionContext.AppliesThrough.PROFILE;
            case PROJECT -> ActionContext.AppliesThrough.PROJECT;
        };
    }

    /**
     * The activation domain's governance for the packs slice's profile walk: the artifacts in force the walk lists, with
     * the step, relation, via and hops it reached them by (which {@link #contextOf} drops for an action), and the
     * candidates for a suggestion. The predicate of an activation admits only artifacts of an activatable kind, so an
     * entry that is none is dropped as every other part of the answer drops what is no artifact; a via is the profile or
     * an entry, so one that is no artifact is a fault. A term the walk lists (a {@code vocabulary} target, in force
     * while its glossary context's winning copy is in force and holds it) is kept as its context with its term id
     * (operator ruling of 2026-11-14).
     *
     * @param governance the walk's answer, with holders
     * @return the governance, as values
     * @throws IllegalStateException when the via of an entry names no artifact
     */
    static GovernanceFacts governanceOf(ProfileGovernance.Governance governance) {
        List<GovernanceFacts.Entry> entries = new ArrayList<>();
        for (ProfileGovernance.Entry entry : governance.entries()) {
            Optional<Urn> context = GlossaryTerm.contextOf(entry.urn());
            Optional<String> termId = context.map(held -> termIdOf(entry.urn()));
            activatable(context.orElse(entry.urn()))
                    .ifPresent(ref -> entries.add(new GovernanceFacts.Entry(
                            ref,
                            stepOf(entry.step()),
                            entry.relation(),
                            viaOf(entry.via()),
                            entry.hops(),
                            entry.when(),
                            entry.reason(),
                            termId)));
        }
        List<GovernanceFacts.Candidate> candidates = new ArrayList<>();
        for (ActionContextWalk.SuggestionCandidate candidate : governance.suggestionCandidates()) {
            activatable(candidate.urn())
                    .ifPresent(ref -> candidates.add(new GovernanceFacts.Candidate(
                            ref, viaOf(candidate.via()), candidate.hops(), candidate.when(), candidate.reason())));
        }
        return new GovernanceFacts(viaOf(governance.profile()), entries, candidates);
    }

    /** The term id of a term's address, {@code term:<context-id>/<term-id>}: the segment after the slash. */
    private static String termIdOf(Urn term) {
        return term.id().substring(term.id().indexOf('/') + 1);
    }

    /** The activations slice's step for the packs slice's, by an exhaustive switch and never by name. */
    static GovernanceFacts.Step stepOf(GovernanceWalk.Step step) {
        return switch (step) {
            case LINEAGE -> GovernanceFacts.Step.LINEAGE;
            case REQUIRES -> GovernanceFacts.Step.REQUIRES;
            case SUGGESTS -> GovernanceFacts.Step.SUGGESTS;
            case REQUIRES_OF_SUGGESTED -> GovernanceFacts.Step.REQUIRES_OF_SUGGESTED;
            case VOCABULARY -> GovernanceFacts.Step.VOCABULARY;
        };
    }

    private static ArtifactRef viaOf(Urn urn) {
        return ArtifactRef.of(urn)
                .orElseThrow(() -> new IllegalStateException(
                        "The governance walk was reached through " + urn + ", which is no artifact."));
    }

    /**
     * The packs slice's in-force request for a document's query.
     *
     * @param query the query
     * @return the request
     */
    static InForceRequest requestOf(InForceQuery query) {
        return new InForceRequest(urns(query.selected()), urns(query.deactivated()), query.pins());
    }

    /**
     * The activation domain's merged closure for the packs slice's merge: the winners of an activatable kind, each
     * directive's carrying the enforcement its holder declares (I-1, D1), the edges among them re-homed through the
     * winners and the layer overrides.
     *
     * @param merged the merged view
     * @param enforcementOf the enforcement a directive declares in the pack that holds it
     * @return the snapshot, as values
     */
    static MergedSnapshot mergedOf(
            ClosureView.MergedView merged, BiFunction<PackIdentifier, Urn, Optional<String>> enforcementOf) {
        MergedClosure closure = merged.closure();
        Map<ArtifactRef, MergedSnapshot.Winner> winners = winnersOf(closure, enforcementOf);
        return new MergedSnapshot(winners, edgesOf(merged, winners.keySet()), overridesOf(closure));
    }

    /**
     * The version in force of each artifact of an activatable kind: the configured id and level of the pack that holds
     * it, its mutability level and, for a directive, the enforcement its holder declares (I-1, D1).
     *
     * @param closure the layer merge
     * @param enforcementOf the enforcement a directive declares in the pack that holds it
     * @return the winners, in the order the closure first holds the artifacts
     */
    static Map<ArtifactRef, MergedSnapshot.Winner> winnersOf(
            MergedClosure closure, BiFunction<PackIdentifier, Urn, Optional<String>> enforcementOf) {
        Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>();
        closure.winners()
                .forEach((urn, winner) -> activatable(urn)
                        .ifPresent(ref -> winners.put(
                                ref,
                                new MergedSnapshot.Winner(
                                        winner.packId().value(),
                                        winner.level(),
                                        EffectiveSet.Policy.valueOf(
                                                winner.policy().level().name()),
                                        enforcementOf.apply(winner.packId(), urn)))));
        return winners;
    }

    /** The edges of the winners that end at a winner, from the merged index the layer merge re-homed. */
    private static List<MergedSnapshot.Edge> edgesOf(ClosureView.MergedView merged, Set<ArtifactRef> held) {
        List<MergedSnapshot.Edge> edges = new ArrayList<>();
        merged.closure()
                .winners()
                .forEach((urn, winner) -> activatable(urn)
                        .filter(held::contains)
                        .ifPresent(source -> merged.edges()
                                .inPack(winner.descriptorPackId())
                                .resolve(urn)
                                .ifPresent(node -> node.derivedRelationships()
                                        .forEach(edge ->
                                                edgeOf(source, edge, held).ifPresent(edges::add)))));
        return edges;
    }

    private static Optional<MergedSnapshot.Edge> edgeOf(ArtifactRef source, Relationship edge, Set<ArtifactRef> held) {
        return activatable(edge.to())
                .filter(held::contains)
                .map(target -> new MergedSnapshot.Edge(source, target, edge.type(), edge.when(), edge.rationale()));
    }

    private static List<MergedSnapshot.LayerOverride> overridesOf(MergedClosure closure) {
        List<MergedSnapshot.LayerOverride> overrides = new ArrayList<>();
        for (LayerOverride replaced : closure.layerOverrides()) {
            activatable(replaced.urn())
                    .ifPresent(ref -> overrides.add(new MergedSnapshot.LayerOverride(
                            NodeRef.of(ref), side(replaced.winner()), side(replaced.loser()))));
        }
        return overrides;
    }

    private static MergedSnapshot.LayerOverride.Side side(LayerOverride.Side side) {
        return new MergedSnapshot.LayerOverride.Side(side.packId().value(), side.level());
    }

    /**
     * The activation domain's answer for the packs slice's in-force states, restricted to artifacts of an activatable
     * kind. The enums of the two slices share their constants' names, and a test pins that.
     *
     * @param states the states
     * @return the answer, as values
     */
    static InForceAnswer inForceOf(InForceStates states) {
        Map<ArtifactRef, MergedSnapshot.ArtifactState> byRef = new LinkedHashMap<>();
        states.states().forEach((urn, state) -> activatable(urn).ifPresent(ref -> byRef.put(ref, stateOf(ref, state))));
        Map<ArtifactRef, List<NodeRef>> targets = new LinkedHashMap<>();
        states.enhancedTargets()
                .forEach((urn, list) -> activatable(urn).ifPresent(ref -> targets.put(ref, nodesOf(list))));
        return new InForceAnswer(
                byRef,
                listOf(states.staleIds()),
                denyNotApplied(states),
                overrideNotApplied(states),
                listOf(states.requiredNotHeld()),
                requiredNotInForce(states),
                targets);
    }

    private static MergedSnapshot.ArtifactState stateOf(ArtifactRef ref, InForceStates.ArtifactState state) {
        return new MergedSnapshot.ArtifactState(
                ref,
                EffectiveSet.State.valueOf(state.state().name()),
                EffectiveSet.Reason.valueOf(state.reason().name()),
                state.required(),
                activatableOf(state.satisfiedBy()),
                activatableOf(state.overriddenBy()),
                state.bucket().map(bucket -> EffectiveSet.Bucket.valueOf(bucket.name())));
    }

    private static List<EffectiveSkippedReport.DenyNotApplied> denyNotApplied(InForceStates states) {
        List<EffectiveSkippedReport.DenyNotApplied> denied = new ArrayList<>();
        for (InForceStates.DenyNotApplied entry : states.denyNotApplied()) {
            activatable(entry.urn())
                    .ifPresent(ref -> denied.add(new EffectiveSkippedReport.DenyNotApplied(
                            ref,
                            EffectiveSkippedReport.DenyReason.valueOf(
                                    entry.reason().name()))));
        }
        return denied;
    }

    private static List<EffectiveSkippedReport.OverrideNotApplied> overrideNotApplied(InForceStates states) {
        List<EffectiveSkippedReport.OverrideNotApplied> kept = new ArrayList<>();
        for (InForceStates.OverrideNotApplied entry : states.overrideNotApplied()) {
            List<ArtifactRef> by = activatableOf(entry.overriddenBy());
            activatable(entry.target())
                    .filter(target -> !by.isEmpty())
                    .ifPresent(target -> kept.add(new EffectiveSkippedReport.OverrideNotApplied(target, by)));
        }
        return kept;
    }

    /**
     * The overriders the resolution names, in its order (the level of the winning pack, then the URN; #439), less any
     * that is no artifact of an activatable kind (decision D16).
     */
    private static List<ArtifactRef> activatableOf(List<Urn> overriders) {
        return overriders.stream().flatMap(urn -> activatable(urn).stream()).toList();
    }

    /**
     * The required or locked artifacts the resolution pruned. Only an artifact an activation can select is carried: no
     * preset and no pack lock can name a step (the policy and preset schemas exclude {@code action}), so the required floor
     * holds activatable kinds by construction and the resolution never lists a step here. Were one fed in, it is dropped
     * explicitly, as every other part of the report drops what is no artifact (decision D16;
     * {@code ClosureViewSessionStepRefsTest} pins the drop and the schemas).
     */
    private static List<EffectiveSkippedReport.RequiredNotInForce> requiredNotInForce(InForceStates states) {
        List<EffectiveSkippedReport.RequiredNotInForce> dropped = new ArrayList<>();
        for (InForceStates.RequiredNotInForce entry : states.requiredNotInForce()) {
            activatable(entry.urn())
                    .ifPresent(ref -> dropped.add(
                            new EffectiveSkippedReport.RequiredNotInForce(ref, pruningReason(entry.reason()))));
        }
        return dropped;
    }

    /** The activations slice's pruning reason for the packs slice's, by an exhaustive switch and never by name. */
    static EffectiveSkippedReport.PruningReason pruningReason(InForceStates.PruningReason reason) {
        return switch (reason) {
            case MISSION_TYPE_NOT_IN_FORCE -> EffectiveSkippedReport.PruningReason.MISSION_TYPE_NOT_IN_FORCE;
            case ENHANCED_TARGET_NOT_IN_FORCE -> EffectiveSkippedReport.PruningReason.ENHANCED_TARGET_NOT_IN_FORCE;
        };
    }

    /** The artifact a URN names, when it is one of an activatable kind: an action, a template or an asset is none. */
    private static Optional<ArtifactRef> activatable(Urn urn) {
        return ArtifactRef.of(urn).filter(ref -> ref.kind().activatable());
    }

    /**
     * The activation domain's tensions for the packs slice's: each pair as values, in the order the packs slice gave
     * them, which is (source, target).
     *
     * @param tensions the tensions in force
     * @return the tensions, as values
     */
    static List<TensionSnapshot> tensionsOf(TensionsInForce tensions) {
        List<TensionSnapshot> snapshots = new ArrayList<>();
        for (TensionsInForce.TensionInForce tension : tensions.all()) {
            NodeRef.of(tension.source())
                    .ifPresent(source -> NodeRef.of(tension.target())
                            .ifPresent(target -> snapshots.add(new TensionSnapshot(
                                    source,
                                    target,
                                    tension.when(),
                                    tension.reason(),
                                    nodesOf(tension.reconciledBy())))));
        }
        return snapshots;
    }

    /**
     * The nodes the URNs name, steps included: the targets of an enhancer are the one part of the report whose type is a
     * node, so a step an enhancer enhances is carried and not dropped (#429, D4(a)).
     */
    private static List<NodeRef> nodesOf(Collection<Urn> urns) {
        return urns.stream().flatMap(urn -> NodeRef.of(urn).stream()).toList();
    }

    private static List<ArtifactRef> listOf(Collection<Urn> urns) {
        return urns.stream().flatMap(urn -> activatable(urn).stream()).toList();
    }

    /**
     * The packs slice's request for a plan.
     *
     * @param plan the plan
     * @return the request
     */
    static ReachRequest requestOf(ReachPlan plan) {
        Set<Urn> stops = urns(plan.stopAt());
        return new ReachRequest(
                urns(plan.starts()),
                plan.relations(),
                stops::contains,
                plan.lineage() ? Optional.of(ReachRequest.Lineage.specializesFrom()) : Optional.empty(),
                plan.suggestsBound());
    }

    /**
     * The activation domain's reach for a walk's answer.
     *
     * @param result the answer
     * @return the reach
     */
    static Reach reachOf(ReachResult result) {
        return new Reach(
                vias(result.reached()),
                vias(result.stopped()),
                refs(result.behindStopped()),
                refs(result.ancestorsPassed()),
                vias(result.ancestry()),
                refs(result.beyondBound()));
    }

    private static Map<ArtifactRef, List<Reach.Via>> vias(Map<Urn, List<ReachResult.Via>> byUrn) {
        Map<ArtifactRef, List<Reach.Via>> vias = new LinkedHashMap<>();
        byUrn.forEach((urn, list) -> ArtifactRef.of(urn).ifPresent(ref -> vias.put(ref, viasOf(list))));
        return vias;
    }

    private static List<Reach.Via> viasOf(List<ReachResult.Via> list) {
        return list.stream()
                .flatMap(
                        via -> writer(via.predecessor())
                                .flatMap(ArtifactRef::of)
                                .map(from -> new Reach.Via(from, via.relation()))
                                .stream())
                .toList();
    }

    /**
     * The node that answers for a relation's predecessor: a step of a mission type ({@code action:<M>/<step>}, which is
     * no artifact) writes the relation for its mission type, so the via is kept as {@code mission_type:<M>}.
     */
    private static Optional<Urn> writer(Urn predecessor) {
        return predecessor.kind() != NodeKind.ACTION
                ? Optional.of(predecessor)
                : StepHolding.missionTypeOf(predecessor);
    }

    private static Set<Urn> urns(Set<ArtifactRef> refs) {
        Set<Urn> urns = new TreeSet<>();
        refs.forEach(ref -> urns.add(new Urn(NodeKind.of(ref.kind()), ref.id())));
        return urns;
    }

    private static Set<ArtifactRef> refs(Collection<Urn> urns) {
        Set<ArtifactRef> refs = new TreeSet<>();
        urns.forEach(urn -> ArtifactRef.of(urn).ifPresent(refs::add));
        return refs;
    }
}
