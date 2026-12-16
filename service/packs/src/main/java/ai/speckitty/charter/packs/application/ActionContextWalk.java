package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.application.EdgeIndex.Link;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * The action-context walk (ADR-0018 D2 and D3, rule E16): from {@code action:<missionType>/<action>} over the merged
 * index, five breadth-first steps, each visiting a node at most once, with minimum-step semantics:
 *
 * <ol>
 *   <li>scope: the artifacts the action node scopes, one hop;
 *   <li>requires: the scoped artifacts' {@code requires}, transitive;
 *   <li>suggests: the scoped artifacts' {@code suggests}, {@code depth} hops (suggestions of required artifacts are not
 *       followed);
 *   <li>requires of the suggested artifacts, transitive, never walked for {@code suggests};
 *   <li>vocabulary: one hop from every artifact steps 1 to 4 list.
 * </ol>
 *
 * <p>An artifact an earlier step listed is never listed again and still seeds the later steps. Each entry names the
 * step that listed it, its parent ({@code via}: the action node for scope, otherwise another entry of the answer) and
 * its {@code hops}, the length of the path from the action. A node takes as its parent the one of the minimum-step
 * frontier with the fewest hops, then the smallest URN.
 *
 * <p>The predicate is the effective set: a node it refuses is neither listed nor walked through, so a step (no artifact
 * of an activatable kind) is never an entry and never changes a hop count. The one exception is the start node, the
 * held step the action names: the walk starts there when the mission type is in force, and the context carries its own
 * enhancers in force and what it enhances ({@link Context#actionEnhancedBy()}, {@link Context#actionEnhances()}). Each
 * entry brings the enhancers in force that enhance it and the artifacts in force it enhances, and pulls none of them
 * into the answer (rule E12). An entry the {@code suggests} step lists carries the {@code when} and the {@code reason}
 * of the edge that reached it.
 *
 * <p>The walk reads the merged index it was built over and nothing else (NFR-007). Entries are sorted by full URN
 * string (ADR-0018 D3), whatever step listed them, and no answer depends on the order of the closure, the iteration or
 * the writing of an edge.
 *
 * <p>{@link #walk} is the offering form (ADR-0018 D1): the five steps alone. {@link #walkEffective} is the effective
 * form, which applies the ownership rule (research R1, Decision Moment {@code 01M774HQ8N5EVYDRTP16MBJCN3}) in three
 * {@link Pass passes} over one listing.
 */
public final class ActionContextWalk {

    /**
     * A step of a breadth-first walk over the typed edges: the relation its entries are listed by. The action walk's
     * {@link Step} is one, and so is any other walk's, so {@link Engine} serves them all.
     */
    interface WalkStep {

        /**
         * The relation the step's entries are listed by.
         *
         * @return the relation
         */
        RelationType relation();
    }

    /** One of the five steps, with the relation its entries are listed by. */
    public enum Step implements WalkStep {
        /** The artifacts the action node scopes. */
        SCOPE(RelationType.SCOPE),
        /** What the scoped artifacts require, transitively. */
        REQUIRES(RelationType.REQUIRES),
        /** What the scoped artifacts suggest, {@code depth} hops. */
        SUGGESTS(RelationType.SUGGESTS),
        /** What the suggested artifacts require, transitively. */
        REQUIRES_OF_SUGGESTED(RelationType.REQUIRES),
        /** One hop of vocabulary from every artifact the earlier steps list. */
        VOCABULARY(RelationType.VOCABULARY);

        private final RelationType relation;

        Step(RelationType relation) {
            this.relation = relation;
        }

        /**
         * The relation the step's entries are listed by (ADR-0018 D3: the step 4 entries are {@code requires}).
         *
         * @return the relation
         */
        @Override
        public RelationType relation() {
            return relation;
        }
    }

    /**
     * Which part of the ownership rule brings an entry into the effective action context (research R1 and R3): the
     * pass of {@link #walkEffective} that listed it. The passes run in this order over one listing, and the first pass
     * that reaches an artifact lists it.
     */
    public enum Pass {
        /** The action's own five steps (ADR-0018 D2, as built); the offering form lists nothing else. */
        ACTION,
        /** The five steps seeded by the in-force directives, tactics and paradigms the action's mission type scopes. */
        MISSION_TYPE,
        /**
         * The stated agent profile's part (ADR-0088): the profile and its in-force ancestors as roots, walked as
         * {@link GovernanceWalk} walks them. {@link #walkConsultation} runs it after the mission type's part and before
         * the project-wide one; {@link #walkEffective} states no profile and never runs it.
         */
        PROFILE,
        /** The five steps seeded by the in-force directives, tactics and paradigms no action and no mission type scopes. */
        PROJECT
    }

    /**
     * One artifact the walk lists, and how it was reached.
     *
     * @param urn the artifact
     * @param step the step that listed it
     * @param via its parent: the action node for scope, otherwise another entry of the answer; a root of
     *     consultation that walks no action ({@link ActionContextWalk#walkConsultation}) is its own parent
     * @param hops the length of the path from the action node, {@code hops(via) + 1}; 0 for such a root
     * @param when the {@code when} of the {@code suggests} edge that reached it; empty for any other step, and for an
     *     edge that states none
     * @param reason the {@code reason} of that edge; empty likewise
     * @param enhancedBy the enhancers in force that enhance it, in URN order
     * @param enhances the artifacts in force it enhances, in URN order
     * @param pass the pass that listed it; {@link Pass#ACTION} for every entry of the offering form
     * @param root the root of its pass whose steps listed it, the entry itself for a root; empty for
     *     {@link Pass#ACTION}, present for the other passes
     */
    public record Entry(
            Urn urn,
            Step step,
            Urn via,
            int hops,
            Optional<String> when,
            Optional<String> reason,
            List<Urn> enhancedBy,
            List<Urn> enhances,
            Pass pass,
            Optional<Urn> root) {

        /**
         * Checks and copies the fields.
         *
         * @param urn the artifact
         * @param step the step
         * @param via the parent
         * @param hops the path length
         * @param when the suggests edge's condition
         * @param reason the suggests edge's reason
         * @param enhancedBy the enhancers in force
         * @param enhances the artifacts it enhances
         * @param pass the pass that listed it
         * @param root the root of its pass
         * @throws IllegalArgumentException when the root is present for {@link Pass#ACTION} or absent for another pass
         */
        public Entry {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(via, "via");
            Objects.requireNonNull(when, "when");
            Objects.requireNonNull(reason, "reason");
            enhancedBy = List.copyOf(Objects.requireNonNull(enhancedBy, "enhancedBy"));
            enhances = List.copyOf(Objects.requireNonNull(enhances, "enhances"));
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(root, "root");
            if (root.isPresent() == (pass == Pass.ACTION)) {
                throw new IllegalArgumentException(
                        "an entry of pass " + pass + " has a root exactly when its pass is" + " not ACTION: " + urn);
            }
        }

        /**
         * An entry the action's own steps list ({@link Pass#ACTION}, no root): the offering form's every entry.
         *
         * @param urn the artifact
         * @param step the step
         * @param via the parent
         * @param hops the path length
         * @param when the suggests edge's condition
         * @param reason the suggests edge's reason
         * @param enhancedBy the enhancers in force
         * @param enhances the artifacts it enhances
         */
        public Entry(
                Urn urn,
                Step step,
                Urn via,
                int hops,
                Optional<String> when,
                Optional<String> reason,
                List<Urn> enhancedBy,
                List<Urn> enhances) {
            this(urn, step, via, hops, when, reason, enhancedBy, enhances, Pass.ACTION, Optional.empty());
        }

        /**
         * The relation the entry is listed by.
         *
         * @return the step's relation
         */
        public RelationType relation() {
            return step.relation();
        }
    }

    /**
     * An artifact a listed artifact suggests that is held in the merged closure but not in force: a candidate for a
     * conditional suggestion (decision {@code 01M7059T4K64TAVKXN3T1FKWYG}). The walk reports it and goes no further:
     * step 4 does not expand it and step 5 does not take its vocabulary. Whether it is {@code not_selected} is the
     * activations slice's to judge.
     *
     * @param urn the suggested artifact
     * @param via the listed artifact whose {@code suggests} edge reaches it
     * @param hops {@code hops(via) + 1}
     * @param when the {@code when} of that edge; empty when it states none
     * @param reason the {@code reason} of that edge; empty when it states none
     * @param pass the pass whose {@code suggests} step first reached it (research R3); {@link Pass#ACTION} for the
     *     offering form and for the profile walk, which run one pass
     */
    public record SuggestionCandidate(
            Urn urn, Urn via, int hops, Optional<String> when, Optional<String> reason, Pass pass) {

        /**
         * Checks the fields.
         *
         * @param urn the suggested artifact
         * @param via the suggesting artifact
         * @param hops the path length
         * @param when the edge's condition
         * @param reason the edge's reason
         * @param pass the pass that reached it
         */
        public SuggestionCandidate {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(via, "via");
            Objects.requireNonNull(when, "when");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(pass, "pass");
        }

        /**
         * A candidate the action's own steps reach ({@link Pass#ACTION}).
         *
         * @param urn the suggested artifact
         * @param via the suggesting artifact
         * @param hops the path length
         * @param when the edge's condition
         * @param reason the edge's reason
         */
        public SuggestionCandidate(Urn urn, Urn via, int hops, Optional<String> when, Optional<String> reason) {
            this(urn, via, hops, when, reason, Pass.ACTION);
        }
    }

    /**
     * What the walk answers.
     *
     * @param action the action node
     * @param missionTypeInForce whether the mission type is in force; when it is not, there is no entry
     * @param entries the entries, sorted by full URN string (ADR-0018 D3)
     * @param suggestionCandidates the out-of-force candidates step 3 reached, in URN order; see
     *     {@link ActionContextWalk#walk}
     * @param actionEnhancedBy the enhancers in force that enhance the start step itself, in URN order; empty when the
     *     mission type is not in force
     * @param actionEnhances the artifacts in force the start step enhances, in URN order; empty likewise
     */
    public record Context(
            Urn action,
            boolean missionTypeInForce,
            List<Entry> entries,
            List<SuggestionCandidate> suggestionCandidates,
            List<Urn> actionEnhancedBy,
            List<Urn> actionEnhances) {

        /**
         * Checks and copies the fields.
         *
         * @param action the action node
         * @param missionTypeInForce whether the mission type is in force
         * @param entries the entries
         * @param suggestionCandidates the out-of-force suggestions
         * @param actionEnhancedBy the enhancers in force of the start step
         * @param actionEnhances the artifacts in force the start step enhances
         */
        public Context {
            Objects.requireNonNull(action, "action");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            suggestionCandidates = List.copyOf(Objects.requireNonNull(suggestionCandidates, "suggestionCandidates"));
            actionEnhancedBy = List.copyOf(Objects.requireNonNull(actionEnhancedBy, "actionEnhancedBy"));
            actionEnhances = List.copyOf(Objects.requireNonNull(actionEnhances, "actionEnhances"));
        }
    }

    /**
     * What a walk lists before the caller adds what is its own (the enhancers of an action entry, the holder of a profile's).
     * {@code when} and {@code reason} are the words of the edge that reached the node, whatever its relation: the edge of
     * the parent the walk keeps, which is the first reach (the fewest hops, then the smallest parent, then the smallest
     * edge). A node a later step, or another edge, would also reach keeps the words of its first reach.
     */
    record Listed<S extends WalkStep>(
            Urn urn, S step, Urn via, int hops, Optional<String> when, Optional<String> reason, boolean held) {}

    /**
     * The order of two edges of one parent to one target: a held edge before a dangling one, then the smaller
     * {@code when}, then the smaller {@code reason}, an absent word as the empty string.
     */
    private static final Comparator<Link> EDGE_TIE_ORDER = Comparator.comparing((Link link) -> !link.held())
            .thenComparing(link -> link.when().orElse(""))
            .thenComparing(link -> link.reason().orElse(""));

    /** The kinds a root of the mission-type and project passes may have (research R3). */
    private static final Set<NodeKind> ROOT_KINDS = Set.of(NodeKind.DIRECTIVE, NodeKind.TACTIC, NodeKind.PARADIGM);

    /** The relations that reach an artifact for certain: the cascade's, but {@code suggests} and {@code enhances}. */
    private static final Set<RelationType> HARD_RELATIONS =
            Set.of(RelationType.REQUIRES, RelationType.REFINES, RelationType.SCOPE, RelationType.INSTANTIATES);

    private final EdgeIndex merged;
    private final Map<Urn, List<Link>> outgoing = new HashMap<>();
    private final Map<Urn, List<Link>> enhancing = new HashMap<>();

    /**
     * A walk over the merged index of one verified read.
     *
     * @param merged the closure's merged index
     */
    public ActionContextWalk(EdgeIndex merged) {
        this.merged = Objects.requireNonNull(merged, "merged");
        for (Link link : merged.links()) {
            outgoing.computeIfAbsent(link.source(), ignored -> new ArrayList<>())
                    .add(link);
            if (link.relation() == RelationType.ENHANCES) {
                enhancing
                        .computeIfAbsent(link.target(), ignored -> new ArrayList<>())
                        .add(link);
            }
        }
    }

    /**
     * Walks the action's context.
     *
     * @param missionType the mission type
     * @param action the action
     * @param depth the number of {@code suggests} hops, at least 0
     * @param inForce whether an artifact is in force: the effective set, which holds no step
     * @return what the action reaches. Beside the entries, {@link Context#suggestionCandidates()} holds each target of
     *     a {@code suggests} edge of step 3 (from a scoped or suggested artifact in force, within {@code depth}) that
     *     the closure holds and the predicate refuses, unless the start step or a listed artifact also reaches it
     *     through a hard relation ({@code requires}, {@code refines}, {@code scope}, {@code instantiates}). They are
     *     candidates only: never listed, expanded or given vocabulary; whether one is {@code not_selected} is the
     *     activations slice's to judge. Where several {@code suggests} edges reach one target, the parent is the one of
     *     the frontier with the fewest hops, then the smallest source URN, then the smallest edge ({@code when}, then
     *     {@code reason}); the candidates come in URN order
     * @throws CharterRefusal with {@code MISSION_TYPE_NOT_FOUND} when no pack of the closure holds the mission type,
     *     and with {@code ACTION_NOT_FOUND} when the closure holds no such step ({@link
     *     ai.speckitty.charter.packs.domain.StepHolding}); both are judged on the merged closure, whether or not the
     *     mission type is in force
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public Context walk(String missionType, String action, int depth, Predicate<Urn> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        if (depth < 0) {
            throw new IllegalArgumentException("depth counts suggests hops and is at least 0: " + depth);
        }
        Urn type = requireKnown(missionType, action);
        Urn start = Urn.action(missionType, action);
        if (!inForce.test(type)) {
            return new Context(start, false, List.of(), List.of(), List.of(), List.of());
        }
        Engine<Step> run = new Engine<>(start, inForce, outgoing);
        List<Urn> scoped = run.expand(List.of(start), Step.SCOPE, 1);
        run.expand(scoped, Step.REQUIRES, Integer.MAX_VALUE);
        List<Urn> suggested = run.expand(scoped, Step.SUGGESTS, depth);
        run.expand(suggested, Step.REQUIRES_OF_SUGGESTED, Integer.MAX_VALUE);
        run.expand(run.listedUrns(), Step.VOCABULARY, 1);
        List<Entry> entries = run.listed().stream()
                .map(item -> new Entry(
                        item.urn(),
                        item.step(),
                        item.via(),
                        item.hops(),
                        suggestsOnly(item, item.when()),
                        suggestsOnly(item, item.reason()),
                        enhancersOf(item.urn(), inForce),
                        enhancedTargetsOf(item.urn(), inForce)))
                .toList();
        return new Context(
                start,
                true,
                entries,
                run.suggestions(),
                enhancersOf(start, inForce),
                enhancedTargetsOf(start, inForce));
    }

    /**
     * Walks the action's effective context (FR-008, rule E16 as amended): the ownership rule (research R1, Decision
     * Moment {@code 01M774HQ8N5EVYDRTP16MBJCN3}) in three passes over one listing (research R3).
     *
     * <ol>
     *   <li>{@link Pass#ACTION}: the five steps from {@code action:<missionType>/<action>}, exactly as {@link #walk}
     *       runs them;
     *   <li>{@link Pass#MISSION_TYPE}: the roots are the in-force directives, tactics and paradigms that
     *       {@code mission_type:<missionType>} scopes; each root no earlier step listed is listed by the scope step,
     *       its {@code via} the mission type and its {@code hops} 1, and steps 2 to 5 run from the roots;
     *   <li>{@link Pass#PROJECT}: the roots are the in-force directives, tactics and paradigms that no action and no
     *       mission type scopes ({@link EdgeIndex#isProjectWide}, research R2: every authored {@code scope} edge from
     *       an action or a mission type owns its target, held or not); each is listed as in pass 2, its {@code via} the
     *       action node, and steps 2 to 5 run from the roots.
     * </ol>
     *
     * <p>An artifact an earlier step or pass listed is never listed again and still seeds the later steps, a root
     * included (ADR-0018 D3 within the walk): the first reach wins, vocabulary included, so a root the action's
     * vocabulary step listed is listed through the action and still seeds its own pass. A pass root's hops are seeded
     * explicitly (1, from the pass's own origin), never asked of a node the walk has not reached (squad A7). An
     * artifact scoped only by other actions or other mission types is not a root. A suggestion candidate carries the
     * pass whose {@code suggests} step first reached it. Entries are sorted by full URN string, and each brings its
     * enhancers in force (E12), whatever pass listed it.
     *
     * @param missionType the mission type
     * @param action the action
     * @param depth the number of {@code suggests} hops, at least 0
     * @param inForce whether an artifact is in force: the effective set, which holds no step
     * @return what applies to the action; no entry and no candidate when the mission type is not in force
     * @throws CharterRefusal as {@link #walk} refuses the names
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public Context walkEffective(String missionType, String action, int depth, Predicate<Urn> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        if (depth < 0) {
            throw new IllegalArgumentException("depth counts suggests hops and is at least 0: " + depth);
        }
        Urn type = requireKnown(missionType, action);
        if (!inForce.test(type)) {
            return new Context(Urn.action(missionType, action), false, List.of(), List.of(), List.of(), List.of());
        }
        // The action context reads the listing alone: the consultation's reports are not computed for it.
        Consultation walked = walk(
                new Statement(Optional.of(missionType), Optional.of(action), Optional.empty()),
                depth,
                inForce,
                inForce,
                false);
        return new Context(
                Urn.action(missionType, action),
                true,
                walked.entries(),
                walked.suggestionCandidates(),
                walked.actionEnhancedBy(),
                walked.actionEnhances());
    }

    /**
     * What a consultation states: any combination of a mission type, an action of it and an agent profile, none
     * required (ADR-0088). An action is named within its mission type, so it needs one.
     *
     * @param missionType the stated mission type, if any
     * @param action the stated action of the mission type, if any
     * @param profile the stated agent profile, {@code agent_profile:<id>}, if any
     */
    public record Statement(Optional<String> missionType, Optional<String> action, Optional<Urn> profile) {

        /**
         * Checks the fields.
         *
         * @param missionType the mission type
         * @param action the action
         * @param profile the profile
         * @throws IllegalArgumentException when an action is stated without its mission type, or the profile is not an
         *     agent profile's URN
         */
        public Statement {
            Objects.requireNonNull(missionType, "missionType");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(profile, "profile");
            if (action.isPresent() && missionType.isEmpty()) {
                throw new IllegalArgumentException(
                        "an action is named within its mission type: state the mission type");
            }
            if (profile.filter(urn -> urn.kind() != NodeKind.AGENT_PROFILE).isPresent()) {
                throw new IllegalArgumentException("the profile is an agent profile: " + profile.get());
            }
        }
    }

    /**
     * An artifact in force that a consultation does not list, with the actions and mission types whose authored
     * {@code scope} edges own it ({@link EdgeIndex#scopeOwners()}): none for an artifact that no stated dimension and no
     * project-wide root reaches, one or more for governance scoped to work the consultation did not state, or stated and
     * out of force.
     *
     * @param urn the artifact
     * @param owners its scope owners, in URN order; empty when nothing scopes it
     */
    public record NotListed(Urn urn, List<Urn> owners) {

        /**
         * Checks and copies the fields.
         *
         * @param urn the artifact
         * @param owners its scope owners
         */
        public NotListed {
            Objects.requireNonNull(urn, "urn");
            owners = List.copyOf(Objects.requireNonNull(owners, "owners"));
        }
    }

    /**
     * An artifact the closure holds and the activation does not put in force that a listed artifact requires.
     *
     * @param urn the required artifact
     * @param requiredBy the listed artifacts that require it, in URN order
     */
    public record UnadoptedRequirement(Urn urn, List<Urn> requiredBy) {

        /**
         * Checks and copies the fields.
         *
         * @param urn the required artifact
         * @param requiredBy the listed artifacts that require it
         */
        public UnadoptedRequirement {
            Objects.requireNonNull(urn, "urn");
            requiredBy = List.copyOf(Objects.requireNonNull(requiredBy, "requiredBy"));
        }
    }

    /**
     * What a consultation answers: the listing of the stated context, every artifact in force it does not list, and the
     * requirements of the listing the activation does not adopt.
     *
     * @param missionTypeInForce false exactly when a stated mission type is out of force, so neither its part nor its
     *     action's ran
     * @param entries the listed artifacts, sorted by full URN string
     * @param suggestionCandidates the out-of-force candidates a {@code suggests} step reached, in URN order
     * @param actionEnhancedBy the enhancers in force of the stated action's step; empty when no action was walked
     * @param actionEnhances the artifacts in force that step enhances; empty likewise
     * @param notListed the held artifacts in force the listing leaves out, in URN order
     * @param reportedEnhancers the enhancers in force the answer reports beside the listing (of the walked step and of
     *     the listed artifacts) and does not list, each with the owners the consultation did not walk, in URN order.
     *     They are not left out, so {@code notListed} does not hold them; asked by name, one that an unwalked action or
     *     mission type scopes is still governance in force for that work
     * @param unadopted the held artifacts out of force that a listed artifact requires, in URN order
     */
    public record Consultation(
            boolean missionTypeInForce,
            List<Entry> entries,
            List<SuggestionCandidate> suggestionCandidates,
            List<Urn> actionEnhancedBy,
            List<Urn> actionEnhances,
            List<NotListed> notListed,
            List<NotListed> reportedEnhancers,
            List<UnadoptedRequirement> unadopted) {

        /**
         * Checks and copies the fields.
         *
         * @param missionTypeInForce whether a stated mission type is in force
         * @param entries the listed artifacts
         * @param suggestionCandidates the candidates
         * @param actionEnhancedBy the step's enhancers
         * @param actionEnhances what the step enhances
         * @param notListed the artifacts in force not listed
         * @param reportedEnhancers the enhancers reported beside the listing
         * @param unadopted the requirements not adopted
         */
        public Consultation {
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            suggestionCandidates = List.copyOf(Objects.requireNonNull(suggestionCandidates, "suggestionCandidates"));
            actionEnhancedBy = List.copyOf(Objects.requireNonNull(actionEnhancedBy, "actionEnhancedBy"));
            actionEnhances = List.copyOf(Objects.requireNonNull(actionEnhances, "actionEnhances"));
            notListed = List.copyOf(Objects.requireNonNull(notListed, "notListed"));
            reportedEnhancers = List.copyOf(Objects.requireNonNull(reportedEnhancers, "reportedEnhancers"));
            unadopted = List.copyOf(Objects.requireNonNull(unadopted, "unadopted"));
        }
    }

    /**
     * Walks a consultation (ADR-0088): the ownership rule with each part run only for a dimension the statement names,
     * and a profile part, over one listing, in this order; the first part that reaches an artifact lists it.
     *
     * <ol>
     *   <li>{@link Pass#ACTION}: ADR-0018's five steps from the stated action, when its mission type is in force;
     *   <li>{@link Pass#MISSION_TYPE}: the in-force directives, tactics and paradigms the stated mission type scopes, when
     *       it is in force;
     *   <li>{@link Pass#PROFILE}: the stated profile and its in-force {@code specializes_from} ancestors as roots, when
     *       the profile is in force, then steps 2 to 5 from them under {@code profileInForce}, the predicate of the
     *       profile's governance walk ({@link GovernanceWalk}), which also admits a term. The stated profile itself is
     *       answered beside the listing, never as an entry, as the profile's own read answers it;
     *   <li>{@link Pass#PROJECT}: the in-force directives, tactics and paradigms that no action and no mission type
     *       scopes, always.
     * </ol>
     *
     * <p>A stated mission type and action with no profile list exactly what the action context lists; {@link
     * #walkEffective} is this walk. A walk with no action starts from no node: each part's roots are their own parents,
     * and nothing stands for a mission or a step. A stated dimension out of force runs no part; the other parts answer
     * as if it were not stated.
     *
     * @param statement what the consultation states
     * @param depth the number of {@code suggests} hops, at least 0
     * @param inForce whether an artifact is in force: the effective set
     * @param profileInForce the profile part's predicate
     * @return the listing, what in force it leaves out, and the requirements it reaches that are not adopted
     * @throws CharterRefusal as {@link #requireStatement} refuses the names
     * @throws IllegalArgumentException when {@code depth} is negative
     */
    public Consultation walkConsultation(
            Statement statement, int depth, Predicate<Urn> inForce, Predicate<Urn> profileInForce) {
        return walk(statement, depth, inForce, profileInForce, true);
    }

    /** The consultation walk; {@code reports} false skips {@code notListed} and {@code unadopted} (left empty). */
    private Consultation walk(
            Statement statement, int depth, Predicate<Urn> inForce, Predicate<Urn> profileInForce, boolean reports) {
        Objects.requireNonNull(inForce, "inForce");
        Objects.requireNonNull(profileInForce, "profileInForce");
        if (depth < 0) {
            throw new IllegalArgumentException("depth counts suggests hops and is at least 0: " + depth);
        }
        Optional<Urn> type = requireStatement(statement);
        boolean typeInForce = type.filter(inForce).isPresent();
        Optional<Urn> action = typeInForce
                ? statement
                        .action()
                        .map(name -> Urn.action(statement.missionType().orElseThrow(), name))
                : Optional.empty();
        Engine<Step> run = new Engine<>(action.orElse(null), inForce, outgoing, merged::visitEdge);
        action.ifPresent(start -> runActionPart(run, start, depth));
        Optional<Urn> walkedType = type.filter(urn -> typeInForce);
        List<Urn> typeRoots = new ArrayList<>();
        List<Urn> projectRoots = new ArrayList<>();
        sortRoots(walkedType, inForce, typeRoots, projectRoots);
        if (typeInForce) {
            runPart(run, Pass.MISSION_TYPE, typeRoots, action.isPresent() ? type : Optional.empty(), depth);
        }
        Optional<Urn> profile = statement.profile().filter(inForce);
        if (profile.isPresent()) {
            run.usePredicate(profileInForce);
            runPart(run, Pass.PROFILE, profileRoots(profile.get(), inForce), Optional.empty(), depth);
            run.usePredicate(inForce);
        }
        runPart(run, Pass.PROJECT, projectRoots, action, depth);
        // The stated profile is the dimension the consultation starts from, answered beside the listing: it is never an
        // entry, and never an artifact the consultation leaves out.
        Optional<Urn> stated = statement.profile();
        Set<Urn> listed = new HashSet<>(run.listedUrns());
        List<Entry> entries = entriesOf(run, inForce);
        Reports reported = reports
                ? reportsOf(listed, entries, stated, walkedType, action, inForce)
                : new Reports(List.of(), List.of());
        List<UnadoptedRequirement> unadopted = reports ? unadoptedRequirements(listed, inForce) : List.of();
        return new Consultation(
                type.isEmpty() || typeInForce,
                entries.stream()
                        .filter(entry -> !stated.equals(Optional.of(entry.urn())))
                        .toList(),
                run.suggestions(),
                action.map(start -> enhancersOf(start, inForce)).orElse(List.of()),
                action.map(start -> enhancedTargetsOf(start, inForce)).orElse(List.of()),
                reported.notListed(),
                reported.enhancers(),
                unadopted);
    }

    /** What the listing leaves out, and the enhancers the answer reports beside it, each with its unwalked owners. */
    private record Reports(List<NotListed> notListed, List<NotListed> enhancers) {}

    /**
     * The artifacts in force the consultation leaves out, and the enhancers it reports. What the answer reports
     * elsewhere is not left out: the stated profile, the walked mission type, and the enhancers in force of the walked
     * step and of the listed artifacts.
     */
    private Reports reportsOf(
            Set<Urn> listed,
            List<Entry> entries,
            Optional<Urn> stated,
            Optional<Urn> walkedType,
            Optional<Urn> action,
            Predicate<Urn> inForce) {
        Set<Urn> walkedOwners = new HashSet<>();
        walkedType.ifPresent(walkedOwners::add);
        action.ifPresent(walkedOwners::add);
        Set<Urn> enhancers = reportedEnhancers(listed, entries, action, inForce);
        Set<Urn> answered = new HashSet<>(listed);
        stated.ifPresent(answered::add);
        walkedType.ifPresent(answered::add);
        answered.addAll(enhancers);
        List<NotListed> notListed = withOwners(
                merged.heldUrns().stream()
                        .filter(held ->
                                held.kind() != NodeKind.ACTION && !answered.contains(held) && inForce.test(held)),
                walkedOwners);
        return new Reports(notListed, withOwners(enhancers.stream(), walkedOwners));
    }

    /** The action's own part: ADR-0018's five steps from the stated step (ADR-0018 D2, as built). */
    private static void runActionPart(Engine<Step> run, Urn start, int depth) {
        List<Urn> scoped = run.expand(List.of(start), Step.SCOPE, 1);
        run.expand(scoped, Step.REQUIRES, Integer.MAX_VALUE);
        List<Urn> suggested = run.expand(scoped, Step.SUGGESTS, depth);
        run.expand(suggested, Step.REQUIRES_OF_SUGGESTED, Integer.MAX_VALUE);
        run.expand(run.listedUrns(), Step.VOCABULARY, 1);
    }

    /**
     * Sorts the in-force directives, tactics and paradigms into the walked mission type's roots and the project-wide
     * roots (research R2: ownership is the authored scope edges, whether or not their owner is in force).
     */
    private void sortRoots(
            Optional<Urn> walkedType, Predicate<Urn> inForce, List<Urn> typeRoots, List<Urn> projectRoots) {
        for (Urn held : merged.heldUrns()) {
            if (!ROOT_KINDS.contains(held.kind()) || !inForce.test(held)) {
                continue;
            }
            if (walkedType.filter(type -> merged.isScopedBy(held, type)).isPresent()) {
                typeRoots.add(held);
            } else if (merged.isProjectWide(held)) {
                projectRoots.add(held);
            }
        }
    }

    /**
     * The enhancers in force the answer reports beside the listing and does not list: those of the walked step and of
     * the listed artifacts, in URN order. The consultation does not leave them out, since the answer names them in its
     * enhancements.
     */
    private Set<Urn> reportedEnhancers(
            Set<Urn> listed, List<Entry> entries, Optional<Urn> action, Predicate<Urn> inForce) {
        Set<Urn> enhancers = new TreeSet<>();
        entries.forEach(entry -> enhancers.addAll(entry.enhancedBy()));
        action.ifPresent(start -> enhancers.addAll(enhancersOf(start, inForce)));
        enhancers.removeAll(listed);
        return enhancers;
    }

    /**
     * Each artifact with the actions and mission types whose authored {@code scope} edges own it, but the ones the
     * consultation walked: an owner it walked does not make an artifact in force elsewhere. One rule serves the
     * artifacts left out and the enhancers reported, so both read their owners the same way.
     */
    private List<NotListed> withOwners(Stream<Urn> artifacts, Set<Urn> walkedOwners) {
        Map<Urn, Set<Urn>> owners = merged.scopeOwners();
        return artifacts
                .map(artifact -> new NotListed(
                        artifact,
                        owners.getOrDefault(artifact, Set.of()).stream()
                                .filter(owner -> !walkedOwners.contains(owner))
                                .sorted()
                                .toList()))
                .toList();
    }

    /**
     * Lists a part's roots and runs steps 2 to 5 from them: from the origin node when the walk started from one (the
     * parts after an action's walk, as {@link #walkEffective} ran them), else with each root its own parent.
     */
    private static void runPart(Engine<Step> run, Pass pass, List<Urn> roots, Optional<Urn> origin, int depth) {
        if (origin.isPresent()) {
            run.beginPass(pass, roots, Step.SCOPE, origin.get());
        } else {
            run.beginRoots(pass, roots, Step.SCOPE);
        }
        runSteps(run, roots, depth);
    }

    /**
     * Judges the names a consultation states on the merged closure and walks nothing: the mission type, then its action,
     * then the profile.
     *
     * @param statement what the consultation states
     * @return the stated mission type's URN, if one is stated
     * @throws CharterRefusal with {@code MISSION_TYPE_NOT_FOUND}, {@code ACTION_NOT_FOUND} or {@code ARTIFACT_NOT_FOUND}
     */
    public Optional<Urn> requireStatement(Statement statement) {
        Objects.requireNonNull(statement, "statement");
        Optional<Urn> type = statement
                .missionType()
                .map(missionType -> statement
                        .action()
                        .map(action -> requireKnown(missionType, action))
                        .orElseGet(() -> requireMissionType(missionType)));
        statement.profile().ifPresent(profile -> {
            if (merged.placesOf(profile).isEmpty()) {
                throw new CharterRefusal(
                        RefusalCode.ARTIFACT_NOT_FOUND,
                        "no pack of the closure holds the agent profile `" + profile.id() + "`");
            }
        });
        return type;
    }

    /**
     * The roots of the profile part: the profile and its in-force {@code specializes_from} ancestors, transitively, as
     * the lineage step of {@link GovernanceWalk} lists them; an ancestor out of force is neither a root nor walked
     * through.
     */
    private List<Urn> profileRoots(Urn profile, Predicate<Urn> inForce) {
        Set<Urn> roots = new TreeSet<>();
        roots.add(profile);
        List<Urn> frontier = new ArrayList<>(List.of(profile));
        while (!frontier.isEmpty()) {
            List<Urn> next = new ArrayList<>();
            for (Urn source : frontier) {
                for (Link link : outgoing.getOrDefault(source, List.of())) {
                    merged.visitEdge();
                    if (link.relation() == RelationType.SPECIALIZES_FROM
                            && inForce.test(link.target())
                            && roots.add(link.target())) {
                        next.add(link.target());
                    }
                }
            }
            frontier = next;
        }
        return List.copyOf(roots);
    }

    /**
     * The requirements of the listing that the activation does not adopt: each artifact the closure holds and the
     * predicate refuses that a listed artifact {@code requires}, with every listed artifact that requires it.
     */
    private List<UnadoptedRequirement> unadoptedRequirements(Set<Urn> listed, Predicate<Urn> inForce) {
        Map<Urn, Set<Urn>> requiredBy = new TreeMap<>();
        for (Urn source : new TreeSet<>(listed)) {
            for (Link link : outgoing.getOrDefault(source, List.of())) {
                merged.visitEdge();
                if (link.relation() == RelationType.REQUIRES
                        && !listed.contains(link.target())
                        && !inForce.test(link.target())
                        && !merged.placesOf(link.target()).isEmpty()) {
                    requiredBy
                            .computeIfAbsent(link.target(), ignored -> new TreeSet<>())
                            .add(source);
                }
            }
        }
        return requiredBy.entrySet().stream()
                .map(entry -> new UnadoptedRequirement(entry.getKey(), List.copyOf(entry.getValue())))
                .toList();
    }

    /** The entries of an effective walk, each with its enhancers in force, the pass that listed it and its root. */
    private List<Entry> entriesOf(Engine<Step> run, Predicate<Urn> inForce) {
        return run.listed().stream()
                .map(item -> new Entry(
                        item.urn(),
                        item.step(),
                        item.via(),
                        item.hops(),
                        suggestsOnly(item, item.when()),
                        suggestsOnly(item, item.reason()),
                        enhancersOf(item.urn(), inForce),
                        enhancedTargetsOf(item.urn(), inForce),
                        run.passOf(item.urn()),
                        run.rootOf(item.urn())))
                .toList();
    }

    /** Steps 2 to 5 from the roots of a pass, each seeded as {@link #runPart} says. */
    private static void runSteps(Engine<Step> run, List<Urn> roots, int depth) {
        List<Urn> required = run.expandReaching(roots, Step.REQUIRES, Integer.MAX_VALUE);
        List<Urn> suggested = run.expandReaching(roots, Step.SUGGESTS, depth);
        List<Urn> requiredOfSuggested = run.expandReaching(suggested, Step.REQUIRES_OF_SUGGESTED, Integer.MAX_VALUE);
        Set<Urn> worded = new TreeSet<>(roots);
        worded.addAll(required);
        worded.addAll(suggested);
        worded.addAll(requiredOfSuggested);
        run.expand(worded, Step.VOCABULARY, 1);
    }

    /**
     * The action context lists the words of a {@code suggests} edge only (E12); the engine carries the words of every
     * edge, for the profile walk.
     */
    private static Optional<String> suggestsOnly(Listed<Step> item, Optional<String> words) {
        return item.step().relation() == RelationType.SUGGESTS ? words : Optional.empty();
    }

    /**
     * Judges the names alone, on the merged closure (OD-9, closure form), and walks nothing: the mission type is judged
     * first, whether or not it is in force, then the step.
     *
     * @param missionType the mission type
     * @param action the action
     * @return the mission type's URN
     * @throws CharterRefusal with {@code MISSION_TYPE_NOT_FOUND} when no pack of the closure holds the mission type,
     *     and with {@code ACTION_NOT_FOUND} when the closure holds no such step
     */
    public Urn requireKnown(String missionType, String action) {
        Urn type = requireMissionType(missionType);
        Optional<Urn> step = urnOf(() -> Urn.action(missionType, action));
        if (step.isEmpty() || !merged.holdsStep(step.get())) {
            throw new CharterRefusal(
                    RefusalCode.ACTION_NOT_FOUND,
                    "the closure holds no action `" + action + "` of the mission type `" + missionType + "`");
        }
        return type;
    }

    /**
     * Judges a mission type's name alone on the merged closure, as {@link #requireKnown} judges it first.
     *
     * @param missionType the mission type
     * @return the mission type's URN
     * @throws CharterRefusal with {@code MISSION_TYPE_NOT_FOUND} when no pack of the closure holds it
     */
    public Urn requireMissionType(String missionType) {
        Optional<Urn> type = urnOf(() -> Urn.missionType(missionType));
        if (type.isEmpty() || merged.placesOf(type.get()).isEmpty()) {
            throw new CharterRefusal(
                    RefusalCode.MISSION_TYPE_NOT_FOUND,
                    "no pack of the closure holds the mission type `" + missionType + "`");
        }
        return type.get();
    }

    private static Optional<Urn> urnOf(Supplier<Urn> urn) {
        try {
            return Optional.of(urn.get());
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    /** The enhancers in force of a node, in URN order (rule E12). */
    List<Urn> enhancersOf(Urn target, Predicate<Urn> inForce) {
        Set<Urn> enhancers = new TreeSet<>();
        enhancing.getOrDefault(target, List.of()).stream()
                .peek(ignored -> merged.visitEdge())
                .map(Link::source)
                .filter(inForce)
                .forEach(enhancers::add);
        return List.copyOf(enhancers);
    }

    private List<Urn> enhancedTargetsOf(Urn enhancer, Predicate<Urn> inForce) {
        Set<Urn> targets = new TreeSet<>();
        outgoing.getOrDefault(enhancer, List.of()).stream()
                .peek(ignored -> merged.visitEdge())
                .filter(link -> link.relation() == RelationType.ENHANCES)
                .map(Link::target)
                .filter(inForce)
                .forEach(targets::add);
        return List.copyOf(targets);
    }

    /**
     * One walk of the steps a caller runs in order, over the links it hands in: what the steps have listed so far, and
     * the hops of everything the walk has reached. It is the engine the action walk and the profile walk
     * share; each caller states its start node, the steps it runs and their seeds, so the
     * rules that make a walk (minimum step, the parent tie order, the predicate) are written once.
     *
     * @param <S> the walk's step type
     */
    static final class Engine<S extends WalkStep> {

        private final @Nullable Urn start;
        private Predicate<Urn> inForce;
        private final Map<Urn, List<Link>> outgoing;
        private final Map<Urn, Listed<S>> listed = new LinkedHashMap<>();
        private final Map<Urn, Integer> hops = new HashMap<>();
        private final Map<Urn, Link> refused = new TreeMap<>();
        private final Set<Urn> unheld = new HashSet<>();
        private final Map<Urn, Pass> passes = new HashMap<>();
        private final Map<Urn, Urn> rootOf = new HashMap<>();
        private final Map<Urn, Pass> refusedPasses = new HashMap<>();
        private final Map<Urn, Urn> passReach = new HashMap<>();
        private final EdgeIndex.Visits visits;
        private Pass pass = Pass.ACTION;

        /**
         * A walk from the start node.
         *
         * @param start the start node; the walk never lists it, whatever the predicate says of it
         * @param inForce the predicate: a node it refuses is neither listed nor walked through
         * @param outgoing the links by source
         */
        Engine(Urn start, Predicate<Urn> inForce, Map<Urn, List<Link>> outgoing) {
            this(start, inForce, outgoing, EdgeIndex.Visits.NONE);
        }

        /**
         * A walk from the start node that counts each link it visits (NFR-003).
         *
         * @param start the start node; the walk never lists it, whatever the predicate says of it. {@code null} for a
         *     walk that starts from no node and lists its roots itself ({@link #beginRoots})
         * @param inForce the predicate: a node it refuses is neither listed nor walked through
         * @param outgoing the links by source
         * @param visits the count of the links it visits
         */
        Engine(@Nullable Urn start, Predicate<Urn> inForce, Map<Urn, List<Link>> outgoing, EdgeIndex.Visits visits) {
            this.start = start;
            this.inForce = inForce;
            this.outgoing = outgoing;
            this.visits = visits;
            if (start != null) {
                hops.put(start, 0);
            }
        }

        /** The links from a node, each counted as visited when it is handed out. */
        private List<Link> linksFrom(Urn source) {
            List<Link> links = outgoing.getOrDefault(source, List.of());
            links.forEach(ignored -> visits.visit());
            return links;
        }

        private int hopsOf(Urn urn) {
            return Objects.requireNonNull(hops.get(urn), "a node of the frontier has been reached");
        }

        List<Urn> listedUrns() {
            return List.copyOf(listed.keySet());
        }

        /**
         * Starts a pass of the effective form ({@link ActionContextWalk#walkEffective}): what the steps list from now on
         * belongs to {@code next}, and each root no earlier step listed is listed by {@code step} from {@code origin}
         * at one hop. The hops are seeded explicitly: the origin is never asked its own, which the walk may not have
         * reached (squad A7). A root an earlier step listed keeps its entry and still seeds the pass.
         *
         * @param next the pass
         * @param passRoots the pass's roots
         * @param step the step that lists a root
         * @param origin the root's parent: the node the pass starts from
         */
        void beginPass(Pass next, Collection<Urn> passRoots, S step, Urn origin) {
            pass = next;
            passReach.clear();
            passRoots.forEach(root -> passReach.put(root, root));
            for (Urn root : new TreeSet<>(passRoots)) {
                if (!listed.containsKey(root)) {
                    hops.put(root, 1);
                    passes.put(root, next);
                    rootOf.put(root, root);
                    listed.put(root, new Listed<>(root, step, origin, 1, Optional.empty(), Optional.empty(), true));
                }
            }
        }

        /**
         * Starts a part of a walk that has no start node (a consultation that walks no action, ADR-0088): each root no
         * earlier part listed is listed by {@code step} as its own parent, at no hops, and every root is the root of what
         * the steps list from it; a root an earlier part listed keeps that listing (the first reach wins).
         *
         * @param next the pass
         * @param passRoots the roots
         * @param step the step that lists a root
         */
        void beginRoots(Pass next, Collection<Urn> passRoots, S step) {
            pass = next;
            passReach.clear();
            passRoots.forEach(root -> passReach.put(root, root));
            for (Urn root : new TreeSet<>(passRoots)) {
                if (listed.containsKey(root)) {
                    continue;
                }
                hops.put(root, 0);
                passes.put(root, next);
                rootOf.put(root, root);
                listed.put(root, new Listed<>(root, step, root, 0, Optional.empty(), Optional.empty(), true));
            }
        }

        /**
         * Walks the steps that follow under another predicate (the profile part's, ADR-0088), until it is set again.
         *
         * @param next the predicate: a node it refuses is neither listed nor walked through
         */
        void usePredicate(Predicate<Urn> next) {
            inForce = Objects.requireNonNull(next, "next");
        }

        /** The pass that listed the node; {@link Pass#ACTION} for a walk that never began another. */
        Pass passOf(Urn urn) {
            return passes.getOrDefault(urn, Pass.ACTION);
        }

        /** The root of the pass that listed the node; empty for {@link Pass#ACTION}. */
        Optional<Urn> rootOf(Urn urn) {
            return Optional.ofNullable(rootOf.get(urn));
        }

        /**
         * The root of the current pass under which a step of the pass reached the node: itself for a root, the root it
         * was listed under for a node the pass listed, the root that walked through it for a node an earlier pass listed
         * (the first one stands); {@code null} for a node the pass has not reached, and for every node of
         * {@link Pass#ACTION}.
         */
        private @Nullable Urn ownRoot(Urn urn) {
            return passReach.get(urn);
        }

        /** What the steps listed, in URN order (ADR-0018 D3). */
        List<Listed<S>> listed() {
            return listed.values().stream()
                    .sorted(Comparator.comparing(Listed::urn))
                    .toList();
        }

        /**
         * One step over the step's relation from the seeds: lists each node reached that no earlier step listed, and
         * walks through the ones already listed. A node listed with {@code held} false is never walked from, by this
         * step or a later one, whether it is a seed or reached again through a held edge (fold W2): an entry with
         * {@code held} false has nothing below it.
         *
         * <p>The step's reach is breadth-first from every seed at once, as far as {@code layers} hops from the nearest
         * seed. Within that reach, each node takes as its parent the node it can be reached from with the fewest hops
         * from the start, then the smallest URN, then the smallest edge: the nodes are walked from in the order of their
         * hops, so a seed deep in a lineage does not fix a node that a shorter path reaches, and {@code hops} is the
         * fewest the step allows.
         *
         * @return the nodes this step listed
         */
        List<Urn> expand(Collection<Urn> seeds, S step, int layers) {
            return run(seeds, step, layers).fresh();
        }

        /**
         * One step as {@link #expand} runs it, answering every node the step reached but its seeds: the ones it listed
         * and the ones an earlier step or pass listed that it walked through or reached again. A later step of a pass
         * seeds from them (ADR-0018 D3: a listed node still seeds the later steps).
         *
         * @return the nodes this step reached, in URN order
         */
        List<Urn> expandReaching(Collection<Urn> seeds, S step, int layers) {
            return run(seeds, step, layers).reached();
        }

        /** What one step listed, and every node it reached but its seeds, in URN order. */
        private record Reached(List<Urn> fresh, List<Urn> reached) {}

        private Reached run(Collection<Urn> seeds, S step, int layers) {
            Set<Urn> blocked = new HashSet<>(seeds);
            if (start != null) {
                blocked.add(start);
            }
            Map<Urn, Urn> origins = new HashMap<>();
            Map<Urn, Integer> reach = reachOf(seeds, step.relation(), layers, blocked, origins);
            origins.forEach(passReach::putIfAbsent);
            TreeMap<Integer, Set<Urn>> byHops = new TreeMap<>();
            reach.keySet().stream()
                    .filter(listed::containsKey)
                    .forEach(relay -> byHops.computeIfAbsent(hopsOf(relay), ignored -> new TreeSet<>())
                            .add(relay));
            seeds.stream()
                    .filter(reach::containsKey)
                    .forEach(seed -> byHops.computeIfAbsent(hopsOf(seed), ignored -> new TreeSet<>())
                            .add(seed));
            Set<Urn> reached = new HashSet<>(blocked);
            List<Urn> fresh = new ArrayList<>();
            while (!byHops.isEmpty()) {
                List<Urn> frontier = byHops.pollFirstEntry().getValue().stream()
                        .filter(parent -> reach.getOrDefault(parent, layers) < layers)
                        .toList();
                Map<Urn, Link> parents = parentsOf(frontier, step.relation(), reached);
                for (Map.Entry<Urn, Link> next : parents.entrySet()) {
                    Urn node = next.getKey();
                    reached.add(node);
                    if (!listed.containsKey(node)) {
                        list(node, step, next.getValue());
                        fresh.add(node);
                        if (next.getValue().held() && reach.containsKey(node)) {
                            byHops.computeIfAbsent(hopsOf(node), ignored -> new TreeSet<>())
                                    .add(node);
                        }
                    }
                }
            }
            Set<Urn> touched = new TreeSet<>(fresh);
            reach.keySet().stream().filter(node -> !seeds.contains(node)).forEach(touched::add);
            return new Reached(List.copyOf(fresh), List.copyOf(touched));
        }

        /**
         * The nodes the step may walk from, each with its distance from the nearest seed: breadth-first from the seeds
         * through held edges to nodes in force, for at most {@code layers} layers. A seed is at 0; a node listed with
         * {@code held} false is not among them, and neither is a target only a dangling edge reaches.
         *
         * <p>In a pass with roots, {@code origins} receives the root each reached node is walked under: its own
         * ({@link #ownRoot}) when it has one, else the one of the first node, in URN order, of the layer before that
         * reaches it. A node an earlier pass listed is walked through under the root that reaches it now.
         */
        private Map<Urn, Integer> reachOf(
                Collection<Urn> seeds, RelationType relation, int layers, Set<Urn> blocked, Map<Urn, Urn> origins) {
            Map<Urn, Integer> reach = new HashMap<>();
            List<Urn> frontier =
                    new TreeSet<>(seeds).stream().filter(this::expandable).toList();
            frontier.forEach(seed -> {
                reach.put(seed, 0);
                inherit(origins, seed, null);
            });
            for (int layer = 0; layer < layers && !frontier.isEmpty(); layer++) {
                Set<Urn> next = new TreeSet<>();
                for (Urn parent : frontier) {
                    for (Link link : linksFrom(parent)) {
                        Urn target = link.target();
                        if (link.relation() == relation
                                && link.held()
                                && !blocked.contains(target)
                                && !reach.containsKey(target)
                                && expandable(target)
                                && inForce.test(target)) {
                            next.add(target);
                            inherit(origins, target, origins.get(parent));
                        }
                    }
                }
                int distance = layer + 1;
                next.forEach(target -> reach.put(target, distance));
                frontier = List.copyOf(next);
            }
            return reach;
        }

        /** Records the node's root: its own when it has one, else the one handed down; the first record stands. */
        private void inherit(Map<Urn, Urn> origins, Urn node, @Nullable Urn handedDown) {
            Urn own = ownRoot(node);
            Urn root = own != null ? own : handedDown;
            if (root != null) {
                origins.putIfAbsent(node, root);
            }
        }

        /**
         * The nodes of the next layer, each with the edge of its parent: the one of the frontier with the fewest hops,
         * then the smallest URN, then the smallest edge. The map is in URN order.
         */
        private Map<Urn, Link> parentsOf(List<Urn> frontier, RelationType relation, Set<Urn> visited) {
            Comparator<Link> byParent = Comparator.comparingInt((Link link) -> hopsOf(link.source()))
                    .thenComparing(Link::source)
                    .thenComparing(EDGE_TIE_ORDER);
            Map<Urn, Link> parents = new TreeMap<>();
            for (Urn parent : frontier) {
                for (Link link : linksFrom(parent)) {
                    recordRefusedSuggestion(link, relation, visited, byParent);
                    if (link.relation() == relation
                            && !visited.contains(link.target())
                            && inForce.test(link.target())) {
                        parents.merge(
                                link.target(),
                                link,
                                (first, second) -> byParent.compare(first, second) <= 0 ? first : second);
                    }
                }
            }
            return parents;
        }

        /**
         * Records, for the report of refused suggestions, a {@code suggests} edge of a suggests layer whose target is
         * out of force: the one with the fewest hops, then the smallest parent and edge, is kept per target. It is
         * recorded while the layer is walked, whether or not the target is reached by another edge later. A target an
         * earlier pass recorded keeps that pass's record: the first pass that reaches it wins.
         */
        private void recordRefusedSuggestion(
                Link link, RelationType relation, Set<Urn> visited, Comparator<Link> byParent) {
            if (relation == RelationType.SUGGESTS
                    && link.relation() == RelationType.SUGGESTS
                    && !link.target().equals(start)
                    && !visited.contains(link.target())
                    && !inForce.test(link.target())
                    && refusedPasses.getOrDefault(link.target(), pass) == pass) {
                refused.merge(
                        link.target(), link, (first, second) -> byParent.compare(first, second) <= 0 ? first : second);
                refusedPasses.put(link.target(), pass);
            }
        }

        /**
         * The out-of-force suggestion candidates that neither the start step nor a listed artifact reaches through a
         * hard relation (the start step's own {@code scope} edges count), in URN order.
         */
        List<SuggestionCandidate> suggestions() {
            Set<Urn> hard = new HashSet<>();
            Set<Urn> reaching = new HashSet<>(listed.keySet());
            if (start != null) {
                reaching.add(start);
            }
            for (Urn source : reaching) {
                linksFrom(source).stream()
                        .filter(link -> HARD_RELATIONS.contains(link.relation()))
                        .forEach(link -> hard.add(link.target()));
            }
            return refused.entrySet().stream()
                    .filter(candidate -> !hard.contains(candidate.getKey()))
                    .map(candidate -> new SuggestionCandidate(
                            candidate.getKey(),
                            candidate.getValue().source(),
                            hopsOf(candidate.getValue().source()) + 1,
                            candidate.getValue().when(),
                            candidate.getValue().reason(),
                            refusedPasses.getOrDefault(candidate.getKey(), Pass.ACTION)))
                    .toList();
        }

        /** Whether a node may be walked from: not one an earlier reach listed with {@code held} false (fold W2). */
        private boolean expandable(Urn urn) {
            return !unheld.contains(urn);
        }

        private void list(Urn urn, S step, Link parent) {
            int reached = hopsOf(parent.source()) + 1;
            hops.put(urn, reached);
            passes.put(urn, pass);
            Urn root = ownRoot(parent.source());
            if (root != null) {
                rootOf.put(urn, root);
                passReach.put(urn, root);
            }
            if (!parent.held()) {
                unheld.add(urn);
            }
            listed.put(
                    urn,
                    new Listed<>(urn, step, parent.source(), reached, parent.when(), parent.reason(), parent.held()));
        }
    }
}
