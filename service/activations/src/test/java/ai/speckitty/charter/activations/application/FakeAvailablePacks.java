package ai.speckitty.charter.activations.application;

import ai.speckitty.charter.activations.domain.ActionContext;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.Consultation;
import ai.speckitty.charter.activations.domain.EffectiveArtifactRead;
import ai.speckitty.charter.activations.domain.EffectivePrompt;
import ai.speckitty.charter.activations.domain.EffectiveSet;
import ai.speckitty.charter.activations.domain.GraphSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.activations.domain.ProfileResolution;
import ai.speckitty.charter.activations.domain.Reach;
import ai.speckitty.charter.activations.domain.ReachPlan;
import ai.speckitty.charter.activations.domain.TensionSnapshot;
import ai.speckitty.charter.activations.domain.WinningEntity;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * An {@link AvailablePacks} that answers one snapshot a test sets, or one refusal, and counts the reads, so a test pins
 * that a use case reads the packs exactly as often as NFR-007 allows. It records the roots of each read. A session's
 * walks answer from a graph a test sets ({@link #walks}); every walk is recorded, so a test sees what the use case
 * asked. {@link #merged} and {@link #resolves} set what a session answers for the merged closure and the in-force
 * resolution; each asked question is counted, so a test sees that the whole request answered from the one read.
 */
public final class FakeAvailablePacks implements AvailablePacks {

    private ClosureSnapshot snapshot;
    private @Nullable CharterRefusal refusal;
    private final List<List<PackIdentifier>> calls = new ArrayList<>();
    private Function<ReachPlan, Reach> graph = plan -> Reach.empty();
    private final List<ReachPlan> walked = new ArrayList<>();
    private MergedSnapshot merged = MergedSnapshot.empty();
    private Function<InForceQuery, InForceAnswer> resolution = query -> InForceAnswer.empty();
    private Function<InForceQuery, Optional<CharterRefusal>> composability = query -> Optional.empty();
    private final List<InForceQuery> composabilityChecks = new ArrayList<>();
    private int merges;
    private final List<InForceQuery> queries = new ArrayList<>();
    private Function<InForceQuery, GraphSnapshot> graphAnswer = query -> GraphSnapshot.empty();
    private Function<ContextAsk, ActionContext> contextAnswer = ask -> ActionContext.notInForce();
    private final List<ContextAsk> contextAsks = new ArrayList<>();
    private Function<ConsultationAsk, Consultation> consultationAnswer = ask -> Consultation.empty();
    private final List<ConsultationAsk> consultationAsks = new ArrayList<>();
    private int graphReads;
    private Function<InForceQuery, List<TensionSnapshot>> tensionsAnswer = query -> List.of();
    private int tensionReads;
    private final List<String> nameChecks = new ArrayList<>();
    private Function<EffectiveAsk, Optional<EffectiveArtifactRead>> winnerAnswer = ask -> Optional.empty();
    private final List<EffectiveAsk> effectiveAsks = new ArrayList<>();
    private final List<List<ArtifactRef>> entityBatches = new ArrayList<>();
    private final List<Boolean> entityBatchNodes = new ArrayList<>();
    /** By default the effective profile is the stored winner with no ancestor and no enhanced profile. */
    private BiFunction<String, InForceQuery, Optional<ProfileResolution>> resolutionAnswer = (id, query) -> winnerAnswer
            .apply(new EffectiveAsk(ArtifactKind.AGENT_PROFILE, id, 0, query))
            .map(winner -> new ProfileResolution(winner.artifact(), List.of(), List.of()));

    private final List<String> resolutionAsks = new ArrayList<>();
    private BiPredicate<ArtifactRef, InForceQuery> active =
            (ref, query) -> Optional.ofNullable(resolution.apply(query).states().get(ref))
                    .filter(state -> state.state() == EffectiveSet.State.ACTIVE)
                    .isPresent();
    private final List<ArtifactRef> activeAsks = new ArrayList<>();
    private Function<PromptAsk, EffectivePrompt> promptAnswer = ask -> EffectivePrompt.NONE;
    private final List<PromptAsk> promptAsks = new ArrayList<>();
    private BiFunction<String, String, Optional<String>> placeAnswer = (missionType, action) -> Optional.empty();
    private BiFunction<ArtifactRef, String, List<Applicability.Condition>> conditionsAnswer =
            (artifact, packId) -> List.of();
    private BiFunction<String, String, Optional<String>> roleAnswer = (missionType, action) -> Optional.empty();
    private Function<ArtifactKind, List<EffectiveHeldWinner>> heldAnswer = kind -> List.of();
    private final List<ArtifactKind> heldAsks = new ArrayList<>();
    private BiFunction<Optional<String>, InForceQuery, ProfileCandidates> candidatesAnswer =
            (role, query) -> ProfileCandidates.NONE;
    private final List<Optional<String>> candidateAsks = new ArrayList<>();
    private List<ArtifactKind> listedKinds = List.of(
            ArtifactKind.TACTIC,
            ArtifactKind.DIRECTIVE,
            ArtifactKind.STYLEGUIDE,
            ArtifactKind.PARADIGM,
            ArtifactKind.TOOLGUIDE,
            ArtifactKind.AGENT_PROFILE);

    /**
     * What a session was asked of the action context.
     *
     * @param missionType the mission type
     * @param action the action
     * @param depth the depth
     * @param query the document's request
     */
    public record ContextAsk(String missionType, String action, int depth, InForceQuery query) {}

    /**
     * One consultation question a session was asked.
     *
     * @param statement the stated mission type, action and agent profile
     * @param depth the depth
     * @param query the document's request
     */
    public record ConsultationAsk(Consultation.Statement statement, int depth, InForceQuery query) {}

    /**
     * What a session was asked of the winner read.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id
     * @param depth the number of {@code suggests} hops of a profile's governance
     * @param query the document's request
     */
    public record EffectiveAsk(ArtifactKind kind, String id, int depth, InForceQuery query) {}

    /**
     * What a session was asked of the effective prompt.
     *
     * @param missionType the mission type
     * @param action the step
     * @param query the document's request
     */
    public record PromptAsk(String missionType, String action, InForceQuery query) {}

    /**
     * A fake that answers the snapshot.
     *
     * @param snapshot the answer of every call
     */
    public FakeAvailablePacks(ClosureSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    /**
     * Answers another snapshot from now on.
     *
     * @param next the answer
     */
    public void answer(ClosureSnapshot next) {
        this.snapshot = next;
        this.refusal = null;
    }

    /**
     * Refuses every call from now on, as the compose would.
     *
     * @param next the refusal
     */
    public void refuse(CharterRefusal next) {
        this.refusal = next;
    }

    /**
     * Answers every walk of a session with this graph from now on.
     *
     * @param next the walks' answers, by plan
     */
    public void walks(Function<ReachPlan, Reach> next) {
        this.graph = next;
    }

    /**
     * Answers this merged closure to every session from now on.
     *
     * @param next the answer of {@link PacksSession#merged}
     */
    public void merged(MergedSnapshot next) {
        this.merged = next;
    }

    /**
     * Answers every in-force question of a session with this resolution from now on.
     *
     * @param next the answers of {@link PacksSession#inForce}, by query
     */
    public void resolves(Function<InForceQuery, InForceAnswer> next) {
        this.resolution = next;
    }

    /**
     * Refuses the compose of the documents the function names from now on, as the slot check of a session does (C38).
     *
     * @param next the refusal for a document's request; empty when it composes
     */
    public void composes(Function<InForceQuery, Optional<CharterRefusal>> next) {
        this.composability = next;
    }

    /**
     * The requests whose compose a session was asked to judge, in order.
     *
     * @return the requests
     */
    public List<InForceQuery> composabilityChecks() {
        return List.copyOf(composabilityChecks);
    }

    /**
     * Answers every graph question of a session with this graph from now on.
     *
     * @param next the answers of {@link PacksSession#graph}, by query
     */
    public void graphs(Function<InForceQuery, GraphSnapshot> next) {
        this.graphAnswer = next;
    }

    /**
     * Answers every tensions question of a session with these tensions from now on.
     *
     * @param next the answers of {@link PacksSession#tensions}, by query
     */
    public void tensions(Function<InForceQuery, List<TensionSnapshot>> next) {
        this.tensionsAnswer = next;
    }

    /**
     * Answers every action-context question of a session with this walk from now on; a function that throws a refusal
     * answers as the packs slice does for an unknown name.
     *
     * @param next the answers of {@link PacksSession#actionContext}, by question
     */
    public void contexts(Function<ContextAsk, ActionContext> next) {
        this.contextAnswer = next;
    }

    /**
     * Answers every consultation question of a session with this walk from now on.
     *
     * @param next the answers of {@link PacksSession#consultation}, by question
     */
    public void consultations(Function<ConsultationAsk, Consultation> next) {
        this.consultationAnswer = next;
    }

    /**
     * The consultation questions the sessions were asked, in order.
     *
     * @return the questions
     */
    public List<ConsultationAsk> consultationAsks() {
        return List.copyOf(consultationAsks);
    }

    /**
     * Answers every winner read of a session with this function from now on; a function that throws a refusal answers
     * as the packs slice does for a stale input.
     *
     * @param next the answers of {@link PacksSession#effectiveArtifact}, by question
     */
    public void winners(Function<EffectiveAsk, Optional<EffectiveArtifactRead>> next) {
        this.winnerAnswer = next;
    }

    /**
     * The winner reads the sessions were asked, in order.
     *
     * @return the questions
     */
    public List<EffectiveAsk> effectiveAsks() {
        return List.copyOf(effectiveAsks);
    }

    /**
     * The batches of winning entities the sessions were asked, in order, each the artifacts it named.
     *
     * @return the batches
     */
    public List<List<ArtifactRef>> entityBatches() {
        return List.copyOf(entityBatches);
    }

    /**
     * Whether each batch of {@link #entityBatches} asked for the nodes, in the same order.
     *
     * @return whether each batch read the nodes
     */
    public List<Boolean> entityBatchNodes() {
        return List.copyOf(entityBatchNodes);
    }

    /**
     * Answers whether an artifact is in force with this predicate from now on, where by default the resolution's state
     * of it decides; a predicate that throws a refusal answers as the in-force resolution does.
     *
     * @param next the answers of {@link PacksSession#isInForce}
     */
    public void active(BiPredicate<ArtifactRef, InForceQuery> next) {
        this.active = next;
    }

    /**
     * The artifacts the sessions were asked whether they are in force, in order.
     *
     * @return the artifacts
     */
    public List<ArtifactRef> activeAsks() {
        return List.copyOf(activeAsks);
    }

    /**
     * Answers every effective prompt of a session with this function from now on.
     *
     * @param next the answers of {@link PacksSession#prompt}, by question
     */
    public void prompts(Function<PromptAsk, EffectivePrompt> next) {
        this.promptAnswer = next;
    }

    /**
     * Answers every step place of a session with this function from now on, where by default no step has one.
     *
     * @param next the answers of {@link PacksSession#stepPlace}, by mission type and step
     */
    public void places(BiFunction<String, String, Optional<String>> next) {
        this.placeAnswer = next;
    }

    /**
     * Answers every artifact's conditions with this function from now on, where by default no artifact writes any.
     *
     * @param next the answers of {@link PacksSession#conditions}, by artifact and holding pack
     */
    public void conditions(BiFunction<ArtifactRef, String, List<Applicability.Condition>> next) {
        this.conditionsAnswer = next;
    }

    /**
     * Answers every step role of a session with this function from now on, where by default no step names one.
     *
     * @param next the answers of {@link PacksSession#stepRole}, by mission type and step
     */
    public void stepRoles(BiFunction<String, String, Optional<String>> next) {
        this.roleAnswer = next;
    }

    /**
     * The effective prompts the sessions were asked, in order.
     *
     * @return the questions
     */
    public List<PromptAsk> promptAsks() {
        return List.copyOf(promptAsks);
    }

    /**
     * Answers every held-winner read of a session with this function from now on; a function that throws a refusal
     * answers as the packs slice does for a merge it refuses.
     *
     * @param next the answers of {@link PacksSession#heldWinners}, by kind; {@link PacksSession#heldWinner} filters them
     */
    public void heldWinners(Function<ArtifactKind, List<EffectiveHeldWinner>> next) {
        this.heldAnswer = next;
    }

    /**
     * Answers every effective profile read of a session with this function from now on; a function that throws a
     * refusal answers as the packs slice does.
     *
     * @param next the answers of {@link PacksSession#profileResolution}, by id and query
     */
    public void profileResolutions(BiFunction<String, InForceQuery, Optional<ProfileResolution>> next) {
        this.resolutionAnswer = next;
    }

    /**
     * The profiles the sessions were asked the effective profile of, in order.
     *
     * @return the ids
     */
    public List<String> resolutionAsks() {
        return List.copyOf(resolutionAsks);
    }

    /**
     * Answers every profile-candidates read of a session with this function from now on; a function that throws a
     * refusal answers as the packs slice does.
     *
     * @param next the answers of {@link PacksSession#profileCandidates}, by role and query
     */
    public void profileCandidates(BiFunction<Optional<String>, InForceQuery, ProfileCandidates> next) {
        this.candidatesAnswer = next;
    }

    /**
     * The roles the sessions were asked the profile candidates of, in order.
     *
     * @return the roles
     */
    public List<Optional<String>> candidateAsks() {
        return List.copyOf(candidateAsks);
    }

    /**
     * The kinds the sessions were asked the held winners of, in order, an item read included.
     *
     * @return the kinds
     */
    public List<ArtifactKind> heldAsks() {
        return List.copyOf(heldAsks);
    }

    /**
     * Lists these kinds from now on.
     *
     * @param next the answer of {@link AvailablePacks#listedKinds}
     */
    public void listedKinds(List<ArtifactKind> next) {
        this.listedKinds = List.copyOf(next);
    }

    @Override
    public List<ArtifactKind> listedKinds() {
        return listedKinds;
    }

    /**
     * The action-context questions the sessions were asked, in order.
     *
     * @return the questions
     */
    public List<ContextAsk> contextAsks() {
        return List.copyOf(contextAsks);
    }

    /**
     * The action names the sessions were asked to judge on their own, as {@code <missionType>/<action>}, in order.
     *
     * @return the names
     */
    public List<String> nameChecks() {
        return List.copyOf(nameChecks);
    }

    /**
     * How often the sessions were asked for the graph.
     *
     * @return the number of {@link PacksSession#graph} calls
     */
    public int graphReads() {
        return graphReads;
    }

    /**
     * How often the sessions were asked for the tensions.
     *
     * @return the number of {@link PacksSession#tensions} calls
     */
    public int tensionReads() {
        return tensionReads;
    }

    @Override
    public PacksSession session(List<PackIdentifier> packIds) {
        calls.add(packIds);
        if (refusal != null) {
            throw refusal;
        }
        return new Session(snapshot);
    }

    /**
     * How often the packs were read.
     *
     * @return the number of {@link #session} calls, a {@link #snapshot} included
     */
    public int calls() {
        return calls.size();
    }

    /**
     * The roots of the last call.
     *
     * @return the roots
     */
    public List<PackIdentifier> lastRoots() {
        return calls.getLast();
    }

    /**
     * How often the sessions were asked for the merged closure.
     *
     * @return the number of {@link PacksSession#merged} calls
     */
    public int merges() {
        return merges;
    }

    /**
     * The in-force questions the sessions were asked, in order.
     *
     * @return the queries
     */
    public List<InForceQuery> queries() {
        return List.copyOf(queries);
    }

    /**
     * The plans the sessions walked, in order.
     *
     * @return the plans
     */
    public List<ReachPlan> walked() {
        return List.copyOf(walked);
    }

    /** A session over the snapshot it was opened with and the fake's graph. */
    private final class Session implements PacksSession {

        private final ClosureSnapshot opened;

        Session(ClosureSnapshot opened) {
            this.opened = opened;
        }

        @Override
        public ClosureSnapshot snapshot() {
            return opened;
        }

        @Override
        public Reach reach(ReachPlan plan) {
            walked.add(plan);
            return graph.apply(plan);
        }

        @Override
        public MergedSnapshot merged() {
            merges++;
            return merged;
        }

        @Override
        public InForceAnswer inForce(InForceQuery query) {
            queries.add(query);
            return resolution.apply(query);
        }

        @Override
        public void requireComposable(InForceQuery query) {
            composabilityChecks.add(query);
            composability.apply(query).ifPresent(refusal -> {
                throw refusal;
            });
        }

        @Override
        public GraphSnapshot graph(InForceQuery query) {
            graphReads++;
            return graphAnswer.apply(query);
        }

        @Override
        public List<TensionSnapshot> tensions(InForceQuery query) {
            tensionReads++;
            return tensionsAnswer.apply(query);
        }

        @Override
        public ProfileCandidates profileCandidates(Optional<String> role, InForceQuery query) {
            candidateAsks.add(role);
            return candidatesAnswer.apply(role, query);
        }

        @Override
        public void requireAction(String missionType, String action) {
            nameChecks.add(missionType + "/" + action);
            java.util.Objects.requireNonNull(contextAnswer.apply(
                    new ContextAsk(missionType, action, 0, new InForceQuery(Set.of(), Set.of(), Map.of()))));
        }

        @Override
        public Optional<EffectiveArtifactRead> effectiveArtifact(
                ArtifactKind kind, String id, int depth, InForceQuery query) {
            EffectiveAsk ask = new EffectiveAsk(kind, id, depth, query);
            effectiveAsks.add(ask);
            return winnerAnswer.apply(ask);
        }

        @Override
        public Map<ArtifactRef, WinningEntity> winningEntities(List<ArtifactRef> artifacts, boolean withNodes) {
            entityBatches.add(List.copyOf(artifacts));
            entityBatchNodes.add(withNodes);
            Map<ArtifactRef, WinningEntity> entities = new LinkedHashMap<>();
            for (ArtifactRef ref : artifacts) {
                winnerAnswer
                        .apply(new EffectiveAsk(
                                ref.kind(), ref.id(), 0, new InForceQuery(Set.of(), Set.of(), Map.of())))
                        .ifPresent(read -> entities.put(
                                ref,
                                new WinningEntity(read.artifact(), withNodes ? read.node() : ArtifactNodeFacts.NONE)));
            }
            return entities;
        }

        @Override
        public Optional<ProfileResolution> profileResolution(String id, InForceQuery query) {
            resolutionAsks.add(id);
            return resolutionAnswer.apply(id, query);
        }

        @Override
        public boolean isInForce(ArtifactRef artifact, InForceQuery query) {
            activeAsks.add(artifact);
            return active.test(artifact, query);
        }

        @Override
        public EffectivePrompt prompt(String missionType, String action, InForceQuery query) {
            PromptAsk ask = new PromptAsk(missionType, action, query);
            promptAsks.add(ask);
            return promptAnswer.apply(ask);
        }

        @Override
        public Optional<String> stepPlace(String missionType, String action) {
            return placeAnswer.apply(missionType, action);
        }

        @Override
        public List<Applicability.Condition> conditions(ArtifactRef artifact, String packId) {
            return conditionsAnswer.apply(artifact, packId);
        }

        @Override
        public Optional<String> stepRole(String missionType, String action) {
            return roleAnswer.apply(missionType, action);
        }

        @Override
        public List<EffectiveHeldWinner> heldWinners(ArtifactKind kind) {
            heldAsks.add(kind);
            return heldAnswer.apply(kind);
        }

        @Override
        public Optional<EffectiveHeldWinner> heldWinner(ArtifactKind kind, String id) {
            heldAsks.add(kind);
            return heldAnswer.apply(kind).stream()
                    .filter(winner -> winner.ref().id().equals(id))
                    .findFirst();
        }

        @Override
        public ActionContext actionContext(String missionType, String action, int depth, InForceQuery query) {
            ContextAsk ask = new ContextAsk(missionType, action, depth, query);
            contextAsks.add(ask);
            return contextAnswer.apply(ask);
        }

        @Override
        public Consultation consultation(Consultation.Statement statement, int depth, InForceQuery query) {
            ConsultationAsk ask = new ConsultationAsk(statement, depth, query);
            consultationAsks.add(ask);
            return consultationAnswer.apply(ask);
        }

        @Override
        public void requireConsultation(Consultation.Statement statement) {
            // the fake judges the stated profile on the merged winners, as the walk judges it on the merged closure
            statement
                    .profile()
                    .filter(id -> !merged.winners().containsKey(new ArtifactRef(ArtifactKind.AGENT_PROFILE, id)))
                    .ifPresent(id -> {
                        throw new ai.speckitty.charter.kernel.domain.CharterRefusal(
                                ai.speckitty.charter.kernel.domain.RefusalCode.ARTIFACT_NOT_FOUND,
                                "no pack of the closure holds the agent profile `" + id + "`");
                    });
        }
    }
}
