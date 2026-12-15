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
import ai.speckitty.charter.packs.application.ActionContextWalk.Context;
import ai.speckitty.charter.packs.application.ActionContextWalk.Entry;
import ai.speckitty.charter.packs.application.ActionContextWalk.Guidance;
import ai.speckitty.charter.packs.application.ActionContextWalk.Pass;
import ai.speckitty.charter.packs.application.ActionContextWalk.ScopedElsewhere;
import ai.speckitty.charter.packs.application.ActionContextWalk.Statement;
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
 * The consultation walk (ADR-0088): the ownership rule with every dimension optional and a profile part. The fixture is
 * one closure: mission type {@code M} with steps {@code a} and {@code b}; a directive {@code P} no one scopes
 * (project-wide), {@code A} scoped by step {@code a}, {@code T} scoped by the mission type and {@code B} by step
 * {@code b}; a profile {@code child} that specializes {@code parent}, which requires styleguide {@code PS} (no root kind, so it reaches a consultation only through the profile); and {@code child}
 * requires {@code A}, the step-scoped directive.
 */
class ActionContextWalkGuidanceTest {

    private static final List<String> ARTIFACTS = List.of(
            "directive:P",
            "directive:A",
            "directive:T",
            "directive:B",
            "agent_profile:child",
            "agent_profile:parent",
            "styleguide:PS");

    private static final Relationship[] EDGES = {
        edge("action:M/a", RelationType.SCOPE, "directive:A"),
        edge("action:M/b", RelationType.SCOPE, "directive:B"),
        edge("mission_type:M", RelationType.SCOPE, "directive:T"),
        edge("agent_profile:child", RelationType.SPECIALIZES_FROM, "agent_profile:parent"),
        edge("agent_profile:parent", RelationType.REQUIRES, "styleguide:PS"),
        edge("agent_profile:child", RelationType.REQUIRES, "directive:A"),
    };

    private static Closure closure() {
        List<String> held = new ArrayList<>(List.of("mission_type:M", "action:M/a", "action:M/b"));
        held.addAll(ARTIFACTS);
        return new Closure().pack("alpha", held, linked("M", List.of("a", "b"), EDGES));
    }

    private static Predicate<Urn> inForce(String... urns) {
        Set<Urn> set = Set.copyOf(Stream.of(urns).map(EdgeIndexTest::urn).toList());
        return set::contains;
    }

    private static boolean everything(Urn urn) {
        return true;
    }

    private static Guidance consult(Statement statement, Predicate<Urn> inForce) {
        return new ActionContextWalk(closure().merged()).walkGuidance(statement, 0, inForce);
    }

    private static Statement nothing() {
        return new Statement(Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static Statement profile(String id) {
        return new Statement(Optional.empty(), Optional.empty(), Optional.of(urn("agent_profile:" + id)));
    }

    private static Statement step(String action) {
        return new Statement(Optional.of("M"), Optional.of(action), Optional.empty());
    }

    private static List<String> listed(Context context) {
        return context.entries().stream().map(entry -> entry.urn().toString()).toList();
    }

    @Test
    void aConsultationThatStatesNothingListsTheProjectWideGovernanceAndNamesWhatIsScopedElsewhere() {
        Guidance guidance = consult(nothing(), ActionContextWalkGuidanceTest::everything);

        assertThat(guidance.context().entries())
                .extracting(entry -> entry.urn().toString(), Entry::pass)
                .containsExactly(tuple("directive:P", Pass.PROJECT));
        assertThat(guidance.scopedElsewhere())
                .as("each in-force root whose owners were not stated, with its owners; the profile walk's styleguide is"
                        + " no root and is not named")
                .extracting(root -> root.urn().toString(), ScopedElsewhere::owners)
                .containsExactly(
                        tuple("directive:A", List.of(urn("action:M/a"))),
                        tuple("directive:B", List.of(urn("action:M/b"))),
                        tuple("directive:T", List.of(urn("mission_type:M"))));
        assertThat(guidance.notInForce()).isEmpty();
        assertThat(guidance.context().actionEnhancedBy()).isEmpty();
    }

    @Test
    void aProfileListsItselfItsInForceAncestorsAndWhatTheyRequireThroughTheProfile() {
        Guidance guidance = consult(profile("child"), ActionContextWalkGuidanceTest::everything);

        assertThat(guidance.context().entries())
                .extracting(entry -> entry.urn().toString(), Entry::pass)
                .containsExactly(
                        tuple("agent_profile:child", Pass.PROFILE),
                        tuple("agent_profile:parent", Pass.PROFILE),
                        tuple("directive:A", Pass.PROFILE),
                        tuple("directive:P", Pass.PROJECT),
                        tuple("styleguide:PS", Pass.PROFILE));
        assertThat(guidance.scopedElsewhere())
                .as("A is listed through the profile, so it is not scoped elsewhere for this consultation")
                .extracting(root -> root.urn().toString())
                .containsExactly("directive:B", "directive:T");
    }

    @Test
    void anAncestorOutOfForceIsNeitherListedNorWalkedThrough() {
        Guidance guidance = consult(
                profile("child"),
                inForce("agent_profile:child", "styleguide:PS", "directive:A", "directive:P", "mission_type:M"));

        assertThat(listed(guidance.context())).containsExactly("agent_profile:child", "directive:A", "directive:P");
    }

    @Test
    void aProfileOutOfForceListsNothingThroughItAndIsReportedWhileTheProjectPartStillAnswers() {
        Guidance guidance = consult(profile("child"), inForce("directive:P", "agent_profile:parent", "styleguide:PS"));

        assertThat(listed(guidance.context())).containsExactly("directive:P");
        assertThat(guidance.notInForce()).containsExactly(urn("agent_profile:child"));
    }

    @Test
    void aMissionTypeOutOfForceWalksNeitherItsPartNorItsActionsAndTheProjectPartStillAnswers() {
        Guidance guidance = consult(step("a"), inForce("directive:P", "directive:A", "directive:T"));

        assertThat(listed(guidance.context())).containsExactly("directive:P");
        assertThat(guidance.notInForce()).containsExactly(urn("mission_type:M"));
        assertThat(guidance.scopedElsewhere())
                .as("what the out-of-force mission type and its steps scope is governance for that work, not listed")
                .extracting(root -> root.urn().toString())
                .containsExactly("directive:A", "directive:T");
    }

    @Test
    void aStatedMissionTypeAndActionListExactlyWhatTheActionContextLists() {
        for (String action : List.of("a", "b")) {
            ActionContextWalk walk = new ActionContextWalk(closure().merged());
            Context context = walk.walkEffective("M", action, 1, ActionContextWalkGuidanceTest::everything);
            Guidance guidance = walk.walkGuidance(step(action), 1, ActionContextWalkGuidanceTest::everything);

            assertThat(guidance.context().entries()).as("action %s", action).isEqualTo(context.entries());
            assertThat(guidance.context().suggestionCandidates()).isEqualTo(context.suggestionCandidates());
            assertThat(guidance.context().actionEnhancedBy()).isEqualTo(context.actionEnhancedBy());
        }
    }

    @Test
    void aMissionTypeAloneAddsItsScopedRootsAndLeavesTheStepScopedOnesElsewhere() {
        Guidance guidance = consult(
                new Statement(Optional.of("M"), Optional.empty(), Optional.empty()),
                ActionContextWalkGuidanceTest::everything);

        assertThat(guidance.context().entries())
                .extracting(entry -> entry.urn().toString(), Entry::pass)
                .containsExactly(tuple("directive:P", Pass.PROJECT), tuple("directive:T", Pass.MISSION_TYPE));
        assertThat(guidance.scopedElsewhere())
                .extracting(root -> root.urn().toString())
                .containsExactly("directive:A", "directive:B");
    }

    @Test
    void theActionPartListsFirstSoAnArtifactTheProfileAlsoReachesIsLabelledByTheAction() {
        Guidance guidance = consult(
                new Statement(Optional.of("M"), Optional.of("a"), Optional.of(urn("agent_profile:child"))),
                ActionContextWalkGuidanceTest::everything);

        assertThat(guidance.context().entries())
                .extracting(entry -> entry.urn().toString(), Entry::pass)
                .contains(tuple("directive:A", Pass.ACTION), tuple("styleguide:PS", Pass.PROFILE));
    }

    @Test
    void aRequirementTheActivationDoesNotAdoptIsNamedWithWhatRequiresItAndNotListed() {
        Guidance guidance = consult(
                profile("child"), inForce("agent_profile:child", "agent_profile:parent", "directive:A", "directive:P"));

        assertThat(listed(guidance.context()))
                .containsExactly("agent_profile:child", "agent_profile:parent", "directive:A", "directive:P");
        assertThat(guidance.unadopted())
                .extracting(required -> required.urn().toString(), UnadoptedRequirement::requiredBy)
                .containsExactly(tuple("styleguide:PS", List.of(urn("agent_profile:parent"))));
        assertThat(consult(profile("child"), ActionContextWalkGuidanceTest::everything)
                        .unadopted())
                .as("nothing is unadopted when everything is in force")
                .isEmpty();
    }

    @Test
    void theNamesAreJudgedAloneAsTheWalkJudgesThem() {
        ActionContextWalk walk = new ActionContextWalk(closure().merged());

        assertThat(walk.requireStatement(step("a"))).contains(urn("mission_type:M"));
        assertThat(walk.requireStatement(nothing())).isEmpty();
        assertThatThrownBy(() -> walk.requireStatement(profile("nobody")))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ARTIFACT_NOT_FOUND));
    }

    @Test
    void unknownNamesAreRefusedOnTheMergedClosure() {
        ActionContextWalk walk = new ActionContextWalk(closure().merged());

        assertThatThrownBy(() -> walk.walkGuidance(profile("nobody"), 0, ActionContextWalkGuidanceTest::everything))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ARTIFACT_NOT_FOUND));
        assertThatThrownBy(() -> walk.walkGuidance(
                        new Statement(Optional.of("Z"), Optional.empty(), Optional.empty()),
                        0,
                        ActionContextWalkGuidanceTest::everything))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.MISSION_TYPE_NOT_FOUND));
        assertThatThrownBy(() -> walk.walkGuidance(step("zz"), 0, ActionContextWalkGuidanceTest::everything))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND));
        assertThatThrownBy(() -> new Statement(Optional.empty(), Optional.of("a"), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
