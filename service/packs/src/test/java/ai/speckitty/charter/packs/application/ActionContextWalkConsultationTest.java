package ai.speckitty.charter.packs.application;

import static ai.speckitty.charter.packs.application.EdgeIndexTest.edge;
import static ai.speckitty.charter.packs.application.EdgeIndexTest.linked;
import static ai.speckitty.charter.packs.application.EdgeIndexTest.urn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.application.ActionContextWalk.Consultation;
import ai.speckitty.charter.packs.application.ActionContextWalk.Context;
import ai.speckitty.charter.packs.application.ActionContextWalk.Entry;
import ai.speckitty.charter.packs.application.ActionContextWalk.NotListed;
import ai.speckitty.charter.packs.application.ActionContextWalk.Pass;
import ai.speckitty.charter.packs.application.ActionContextWalk.Statement;
import ai.speckitty.charter.packs.application.ActionContextWalk.SuggestionCandidate;
import ai.speckitty.charter.packs.application.ActionContextWalk.UnadoptedRequirement;
import ai.speckitty.charter.packs.application.EdgeIndexTest.Closure;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The consultation as the packs slice walks it (ADR-0088): the ownership rule with every dimension optional
 * ({@link ActionContextWalk#walkConsultation}). With no mission stated, the project-wide part runs from no step, and the
 * part of a stated profile is listed before it. An artifact an action or a mission type scopes is never a project-wide
 * root, whether or not its owner is in force; it is listed when a stated dimension reaches it, and otherwise reported as
 * not listed with its owners. A stated mission type and action list exactly what the action context lists.
 */
class ActionContextWalkConsultationTest {

    private static final String PROFILE = "agent_profile:architect";

    private static Predicate<Urn> inForce(String... urns) {
        Set<Urn> set = Set.copyOf(Stream.of(urns).map(EdgeIndexTest::urn).toList());
        return set::contains;
    }

    private static boolean everything(Urn urn) {
        return true;
    }

    /** A closure of one pack that holds mission type {@code M}, its step {@code a}, and the rest. */
    private static Closure closure(List<String> artifacts, Relationship... edges) {
        List<String> held = new ArrayList<>(List.of("mission_type:M", "action:M/a"));
        held.addAll(artifacts);
        return new Closure().pack("alpha", held, linked("M", List.of("a"), edges));
    }

    private static Consultation consult(Closure closure, Optional<String> profile, int depth, Predicate<Urn> inForce) {
        return consult(
                closure,
                new Statement(Optional.empty(), Optional.empty(), profile.map(EdgeIndexTest::urn)),
                depth,
                inForce);
    }

    private static Consultation consult(Closure closure, Statement statement, int depth, Predicate<Urn> inForce) {
        return new ActionContextWalk(closure.merged()).walkConsultation(statement, depth, inForce, inForce);
    }

    private static Statement step(String missionType, String action) {
        return new Statement(Optional.of(missionType), Optional.of(action), Optional.empty());
    }

    private static List<String> listed(Consultation result) {
        return result.entries().stream()
                .map(entry -> entry.urn() + " " + entry.pass())
                .toList();
    }

    @Test
    void anUnscopedDirectiveInForceIsARootOfItsOwnAndWhatItRequiresComesWithIt() {
        Closure closure = closure(
                List.of("directive:U", "procedure:P", "styleguide:S"),
                edge("directive:U", RelationType.REQUIRES, "procedure:P"));

        Consultation walked = consult(closure, Optional.empty(), 0, ActionContextWalkConsultationTest::everything);

        assertThat(walked.entries())
                .as("the root is its own parent at no hops: the walk starts from no step")
                .extracting(Entry::urn, Entry::pass, Entry::root, Entry::via, Entry::hops)
                .containsExactly(
                        tuple(urn("directive:U"), Pass.PROJECT, Optional.of(urn("directive:U")), urn("directive:U"), 0),
                        tuple(
                                urn("procedure:P"),
                                Pass.PROJECT,
                                Optional.of(urn("directive:U")),
                                urn("directive:U"),
                                1));
        assertThat(walked.entries())
                .as("an unscoped styleguide is no root, and nothing listed reaches it")
                .extracting(Entry::urn)
                .doesNotContain(urn("styleguide:S"));
    }

    @Test
    void aDirectiveAnActionOrAMissionTypeScopesIsNoRootWhetherOrNotItsOwnerIsInForce() {
        Closure closure = closure(
                List.of("directive:A", "directive:T", "directive:U"),
                edge("action:M/a", RelationType.SCOPE, "directive:A"),
                edge("mission_type:M", RelationType.SCOPE, "directive:T"));

        for (Predicate<Urn> inForce : List.<Predicate<Urn>>of(
                ActionContextWalkConsultationTest::everything, inForce("directive:A", "directive:T", "directive:U"))) {
            assertThat(listed(consult(closure, Optional.empty(), 1, inForce)))
                    .as("ownership is the authored scope edge: turning the mission type off frees nothing")
                    .containsExactly("directive:U PROJECT");
        }
    }

    @Test
    void anArtifactOutOfForceIsNeverListedAndNeverWalkedThrough() {
        Closure closure = closure(
                List.of("directive:U", "directive:OFF", "procedure:P"),
                edge("directive:OFF", RelationType.REQUIRES, "procedure:P"));

        assertThat(listed(consult(closure, Optional.empty(), 1, inForce("directive:U", "procedure:P"))))
                .as("procedure:P is in force and only an artifact out of force requires it")
                .containsExactly("directive:U PROJECT");
    }

    @Test
    void theStatedProfilesWalkIsListedFirstAndTheProjectWidePartAddsTheRest() {
        Closure closure = closure(
                List.of(PROFILE, "directive:BOTH", "directive:U", "styleguide:S", "directive:A"),
                edge(PROFILE, RelationType.REQUIRES, "directive:BOTH"),
                edge(PROFILE, RelationType.REQUIRES, "styleguide:S"),
                edge(PROFILE, RelationType.REQUIRES, "directive:A"),
                edge("action:M/a", RelationType.SCOPE, "directive:A"));

        assertThat(listed(consult(closure, Optional.of(PROFILE), 0, ActionContextWalkConsultationTest::everything)))
                .as("directive:BOTH is project-wide too, and the first part that reaches it lists it; the profile "
                        + "reaches the action-scoped directive:A and the unscoped styleguide by its own edges")
                .containsExactly(
                        "directive:A PROFILE", "directive:BOTH PROFILE", "directive:U PROJECT", "styleguide:S PROFILE");
        assertThat(listed(consult(closure, Optional.empty(), 0, ActionContextWalkConsultationTest::everything)))
                .as("with no profile stated, what only the profile reaches is not listed")
                .containsExactly("directive:BOTH PROJECT", "directive:U PROJECT");
    }

    @Test
    void theProfileItselfIsNoEntry() {
        Closure closure = closure(List.of(PROFILE, "directive:U"), edge(PROFILE, RelationType.REQUIRES, "directive:U"));

        assertThat(consult(closure, Optional.of(PROFILE), 0, ActionContextWalkConsultationTest::everything)
                        .entries())
                .extracting(Entry::urn)
                .containsExactly(urn("directive:U"));
    }

    @Test
    void aSuggestedArtifactOutOfForceIsACandidateOfThePartThatReachedIt() {
        Closure closure = closure(
                List.of(PROFILE, "directive:U", "directive:R", "tactic:FROM_PROFILE", "tactic:FROM_PROJECT"),
                edge(PROFILE, RelationType.REQUIRES, "directive:R"),
                edge(PROFILE, RelationType.SUGGESTS, "tactic:FROM_PROFILE"),
                edge("directive:U", RelationType.SUGGESTS, "tactic:FROM_PROJECT"));

        Consultation result = consult(closure, Optional.of(PROFILE), 1, inForce(PROFILE, "directive:U", "directive:R"));

        assertThat(result.suggestionCandidates())
                .extracting(SuggestionCandidate::urn, SuggestionCandidate::pass)
                .containsExactly(
                        tuple(urn("tactic:FROM_PROFILE"), Pass.PROFILE),
                        tuple(urn("tactic:FROM_PROJECT"), Pass.PROJECT));
        assertThat(consult(closure, Optional.of(PROFILE), 0, inForce(PROFILE, "directive:U", "directive:R"))
                        .suggestionCandidates())
                .as("depth counts suggests hops: at 0 no suggestion is reached")
                .isEmpty();
    }

    @Test
    void aListedArtifactBringsItsEnhancersInForce() {
        Closure closure = closure(
                List.of("directive:U", "directive:E", "directive:OFF"),
                edge("directive:E", RelationType.ENHANCES, "directive:U"),
                edge("directive:OFF", RelationType.ENHANCES, "directive:U"));

        Consultation result = consult(closure, Optional.empty(), 0, inForce("directive:U", "directive:E"));

        assertThat(result.entries())
                .filteredOn(entry -> entry.urn().equals(urn("directive:U")))
                .extracting(Entry::enhancedBy)
                .containsExactly(List.of(urn("directive:E")));
    }

    @Test
    void nothingInForceAnswersNothing() {
        Closure closure = closure(List.of("directive:U"));

        Consultation result = consult(closure, Optional.empty(), 1, urn -> false);

        assertThat(result.entries()).isEmpty();
        assertThat(result.suggestionCandidates()).isEmpty();
    }

    // ---- every dimension optional: the mission type, its action and the profile combined
    // ------------------------------

    /**
     * Mission type {@code M} with steps {@code a} and {@code b}; directive {@code P} no one scopes, {@code A} scoped by
     * step {@code a}, {@code T} by the mission type and {@code B} by step {@code b}; profile {@code child} specializes
     * {@code parent}, which requires styleguide {@code PS} (no root kind, so only the profile reaches it), and
     * {@code child} requires the step-scoped {@code A}.
     */
    private static Closure dimensions() {
        List<String> held = new ArrayList<>(List.of("mission_type:M", "action:M/a", "action:M/b"));
        held.addAll(List.of(
                "directive:P",
                "directive:A",
                "directive:T",
                "directive:B",
                "agent_profile:child",
                "agent_profile:parent",
                "styleguide:PS"));
        return new Closure()
                .pack(
                        "alpha",
                        held,
                        linked(
                                "M",
                                List.of("a", "b"),
                                edge("action:M/a", RelationType.SCOPE, "directive:A"),
                                edge("action:M/b", RelationType.SCOPE, "directive:B"),
                                edge("mission_type:M", RelationType.SCOPE, "directive:T"),
                                edge("agent_profile:child", RelationType.SPECIALIZES_FROM, "agent_profile:parent"),
                                edge("agent_profile:parent", RelationType.REQUIRES, "styleguide:PS"),
                                edge("agent_profile:child", RelationType.REQUIRES, "directive:A")));
    }

    private static Statement child() {
        return new Statement(Optional.empty(), Optional.empty(), Optional.of(urn("agent_profile:child")));
    }

    @Test
    void aStatedMissionTypeAndActionListExactlyWhatTheActionContextLists() {
        for (String action : List.of("a", "b")) {
            ActionContextWalk walk = new ActionContextWalk(dimensions().merged());
            Context context = walk.walkEffective("M", action, 1, ActionContextWalkConsultationTest::everything);
            Consultation consulted = walk.walkConsultation(
                    step("M", action), 1, ActionContextWalkConsultationTest::everything, urn -> true);

            assertThat(consulted.entries()).as("action %s", action).isEqualTo(context.entries());
            assertThat(listed(consulted))
                    .as("the step's walk, the mission type's root and the project root, each by its own part")
                    .containsExactly(
                            "directive:" + action.toUpperCase(java.util.Locale.ROOT) + " ACTION",
                            "directive:P PROJECT",
                            "directive:T MISSION_TYPE");
            assertThat(consulted.suggestionCandidates()).isEqualTo(context.suggestionCandidates());
            assertThat(consulted.actionEnhancedBy()).isEqualTo(context.actionEnhancedBy());
        }
    }

    @Test
    void theProfilesPartListsItsInForceAncestorsAndWhatTheyRequireAndNotTheProfileItself() {
        Consultation consulted = consult(dimensions(), child(), 0, ActionContextWalkConsultationTest::everything);

        assertThat(listed(consulted))
                .containsExactly(
                        "agent_profile:parent PROFILE",
                        "directive:A PROFILE",
                        "directive:P PROJECT",
                        "styleguide:PS PROFILE");
        assertThat(consulted.notListed())
                .as("what in force is left out, with the owners of what is scoped elsewhere; never the stated profile")
                .extracting(left -> left.urn().toString(), NotListed::owners)
                .containsExactly(
                        tuple("directive:B", List.of(urn("action:M/b"))),
                        tuple("directive:T", List.of(urn("mission_type:M"))),
                        tuple("mission_type:M", List.of()));
    }

    @Test
    void theMissionTypeAndTheProfileCombineAndTheFirstPartThatReachesAnArtifactLabelsIt() {
        Consultation consulted = consult(
                dimensions(),
                new Statement(Optional.of("M"), Optional.of("a"), Optional.of(urn("agent_profile:child"))),
                0,
                ActionContextWalkConsultationTest::everything);

        assertThat(listed(consulted))
                .containsExactly(
                        "agent_profile:parent PROFILE",
                        "directive:A ACTION",
                        "directive:P PROJECT",
                        "directive:T MISSION_TYPE",
                        "styleguide:PS PROFILE");
    }

    @Test
    void aMissionTypeOutOfForceRunsNeitherItsPartNorItsActionsAndTheOtherPartsStillAnswer() {
        Consultation consulted =
                consult(dimensions(), step("M", "a"), 0, inForce("directive:P", "directive:A", "directive:T"));

        assertThat(consulted.missionTypeInForce()).isFalse();
        assertThat(listed(consulted)).containsExactly("directive:P PROJECT");
        assertThat(consulted.notListed())
                .as("what the out-of-force mission type and its step scope is governance for that work, not listed")
                .extracting(left -> left.urn().toString())
                .containsExactly("directive:A", "directive:T");
    }

    @Test
    void aProfileOutOfForceRunsNoPartAndAnAncestorOutOfForceIsNeitherListedNorWalkedThrough() {
        assertThat(listed(consult(dimensions(), child(), 0, inForce("directive:P", "agent_profile:parent"))))
                .containsExactly("directive:P PROJECT");
        assertThat(listed(consult(
                        dimensions(),
                        child(),
                        0,
                        inForce("agent_profile:child", "styleguide:PS", "directive:A", "directive:P"))))
                .containsExactly("directive:A PROFILE", "directive:P PROJECT");
    }

    @Test
    void aRequirementTheActivationDoesNotAdoptIsNamedWithWhatRequiresItAndNotListed() {
        Consultation consulted = consult(
                dimensions(),
                child(),
                0,
                inForce("agent_profile:child", "agent_profile:parent", "directive:A", "directive:P"));

        assertThat(consulted.unadopted())
                .extracting(required -> required.urn().toString(), UnadoptedRequirement::requiredBy)
                .containsExactly(tuple("styleguide:PS", List.of(urn("agent_profile:parent"))));
        assertThat(consult(dimensions(), child(), 0, ActionContextWalkConsultationTest::everything)
                        .unadopted())
                .isEmpty();
    }

    @Test
    void theNamesAreJudgedOnTheMergedClosureWithoutAWalk() {
        ActionContextWalk walk = new ActionContextWalk(dimensions().merged());

        assertThat(walk.requireStatement(step("M", "a"))).contains(urn("mission_type:M"));
        assertThatThrownBy(() -> walk.requireStatement(
                        new Statement(Optional.empty(), Optional.empty(), Optional.of(urn("agent_profile:nobody")))))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ARTIFACT_NOT_FOUND));
        assertThatThrownBy(() ->
                        walk.requireStatement(new Statement(Optional.of("Z"), Optional.empty(), Optional.empty())))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.MISSION_TYPE_NOT_FOUND));
        assertThatThrownBy(() -> walk.requireStatement(step("M", "zz")))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND));
        assertThatThrownBy(() -> new Statement(Optional.empty(), Optional.of("a"), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void whatTheAnswerReportsElsewhereIsNotLeftOutAndAWalkedOwnerScopesNothingElsewhere() {
        Closure closure = new Closure()
                .pack(
                        "alpha",
                        List.of(
                                "mission_type:M",
                                "action:M/a",
                                "action:M/b",
                                "directive:P",
                                "styleguide:MS",
                                "directive:E",
                                "agent_profile:child"),
                        linked(
                                "M",
                                List.of("a", "b"),
                                edge("mission_type:M", RelationType.SCOPE, "styleguide:MS"),
                                edge("action:M/b", RelationType.SCOPE, "directive:E"),
                                edge("directive:E", RelationType.ENHANCES, "directive:P")));

        Consultation consulted = consult(
                closure,
                new Statement(Optional.of("M"), Optional.of("a"), Optional.of(urn("agent_profile:child"))),
                0,
                ActionContextWalkConsultationTest::everything);

        assertThat(consulted.notListed())
                .as("not the stated mission type or profile, not the enhancer of a listed artifact (scoped to step b) "
                        + "that the answer reports; the styleguide the walked mission type scopes is unreached")
                .extracting(left -> left.urn().toString(), NotListed::owners)
                .containsExactly(tuple("styleguide:MS", List.of()));
        assertThat(consulted.reportedEnhancers())
                .as("the enhancer is reported, not left out, and keeps the step the consultation did not walk as owner")
                .extracting(left -> left.urn().toString(), NotListed::owners)
                .containsExactly(tuple("directive:E", List.of(urn("action:M/b"))));
        assertThat(consult(
                                closure,
                                new Statement(
                                        Optional.of("M"), Optional.of("b"), Optional.of(urn("agent_profile:child"))),
                                0,
                                ActionContextWalkConsultationTest::everything)
                        .reportedEnhancers())
                .as("with step b stated, its walk lists the enhancer: it is an item, no longer only reported")
                .isEmpty();
    }

    // ---- the profile part against the profile's own governance walk (ADR-0088 decision 2, ADR-0078) ----

    /**
     * A lineage of three profiles with what each requires and suggests, a term, an action-scoped directive the profile
     * requires, an artifact only something out of force reaches, and a project-wide directive the profile does not
     * reach.
     */
    private static Closure governed() {
        return new Closure()
                .glossaryHolder(
                        "alpha",
                        ai.speckitty.charter.kernel.domain.PackLevel.ORG,
                        List.of(
                                "mission_type:M",
                                "action:M/a",
                                "agent_profile:child",
                                "agent_profile:parent",
                                "agent_profile:grandparent",
                                "agent_profile:off",
                                "directive:C",
                                "directive:G",
                                "directive:SCOPED",
                                "directive:WIDE",
                                "directive:BEHIND_OFF",
                                "styleguide:S",
                                "tactic:T",
                                "procedure:OF_T",
                                "tactic:FAR",
                                "glossary_context:g"),
                        List.of("term:g/lane"),
                        linked(
                                "M",
                                List.of("a"),
                                edge("agent_profile:child", RelationType.SPECIALIZES_FROM, "agent_profile:parent"),
                                edge(
                                        "agent_profile:parent",
                                        RelationType.SPECIALIZES_FROM,
                                        "agent_profile:grandparent"),
                                edge("agent_profile:child", RelationType.SPECIALIZES_FROM, "agent_profile:off"),
                                edge("agent_profile:off", RelationType.REQUIRES, "directive:BEHIND_OFF"),
                                edge("agent_profile:child", RelationType.REQUIRES, "directive:C"),
                                edge("agent_profile:child", RelationType.REQUIRES, "directive:SCOPED"),
                                edge("action:M/a", RelationType.SCOPE, "directive:SCOPED"),
                                edge("agent_profile:grandparent", RelationType.REQUIRES, "directive:G"),
                                edge("directive:G", RelationType.REQUIRES, "styleguide:S"),
                                edge("agent_profile:parent", RelationType.SUGGESTS, "tactic:T"),
                                edge("tactic:T", RelationType.REQUIRES, "procedure:OF_T"),
                                edge("tactic:T", RelationType.SUGGESTS, "tactic:FAR"),
                                edge("directive:C", RelationType.VOCABULARY, "term:g/lane")));
    }

    @Test
    void theProfilePartListsExactlyWhatTheProfilesOwnGovernanceWalkLists() {
        Closure closure = governed();
        Urn profile = urn("agent_profile:child");
        Predicate<Urn> allButOff = candidate -> !candidate.equals(urn("agent_profile:off"));

        for (int depth : List.of(0, 1, 2)) {
            for (Predicate<Urn> inForce :
                    List.of(allButOff, allButOff.and(candidate -> !candidate.equals(urn("tactic:T"))))) {
                EdgeIndex merged = closure.merged();
                List<Urn> governance = GovernanceWalk.over(merged).walk(profile, depth, inForce).entries().stream()
                        .map(GovernanceWalk.Entry::urn)
                        .toList();
                List<Urn> profilePart = new ActionContextWalk(merged)
                                .walkConsultation(
                                        new Statement(Optional.empty(), Optional.empty(), Optional.of(profile)),
                                        depth,
                                        inForce,
                                        inForce)
                                .entries()
                                .stream()
                                .filter(entry -> entry.pass() == Pass.PROFILE)
                                .map(Entry::urn)
                                .toList();

                assertThat(profilePart)
                        .as("depth %d: the profile part and GovernanceWalk reach the same artifacts", depth)
                        .containsExactlyElementsOf(governance);
                assertThat(governance)
                        .as("the fixture is not vacuous: lineage, a scoped requirement and a term are reached, and "
                                + "nothing behind the ancestor out of force")
                        .contains(
                                urn("agent_profile:grandparent"),
                                urn("directive:SCOPED"),
                                urn("styleguide:S"),
                                urn("term:g/lane"))
                        .doesNotContain(urn("directive:BEHIND_OFF"), urn("directive:WIDE"));
            }
        }
    }
}
