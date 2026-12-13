package ai.speckitty.charter.profiles.domain.selection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Performer;
import ai.speckitty.charter.profiles.domain.Specialization;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** ADR-0069 decision 4 as ADR-0078 rules it (D2 to D4), with I-1 A2's step 5: the selection order, one test per step. */
@DisplayName("ProfileSelection (ADR-0069 d4, ADR-0078)")
class ProfileSelectionTest {

    private static final String BUILT_IN = "built-in";
    private static final String ORG_BASE = "org-base";
    private static final String PROJECT = "project";

    // The example packs' profiles, as plain builders: built-in at closure position 0, org-base 1, project 2.
    private static final SelectionCandidate IVAN =
            candidate(profile("implementer-ivan", "implementer").routingPriority(Optional.of(50)), BUILT_IN, 0, 0);
    private static final SelectionCandidate JENNY =
            candidate(profile("java-jenny", "implementer").routingPriority(Optional.of(80)), BUILT_IN, 0, 1);
    private static final SelectionCandidate PEDRO =
            candidate(profile("python-pedro", "implementer").routingPriority(Optional.of(80)), BUILT_IN, 0, 1);
    private static final SelectionCandidate RENATA =
            candidate(profile("reviewer-renata", "reviewer").routingPriority(Optional.of(50)), BUILT_IN, 0, 0);
    private static final SelectionCandidate RITA = candidate(profile("reviewer-rita", "reviewer"), ORG_BASE, 1, 0);
    private static final SelectionCandidate HUMAN_OPERATOR = candidate(
            profile("human-operator", AgentProfile.OPERATOR_ROLE).performer(Optional.of(Performer.HUMAN)),
            ORG_BASE,
            1,
            0);
    private static final SelectionCandidate HUMAN_REVIEWER =
            candidate(profile("human-reviewer", "reviewer").performer(Optional.of(Performer.HUMAN)), ORG_BASE, 1, 0);
    private static final SelectionCandidate HUMAN_JAVA_REVIEWER = candidate(
            profile("human-java-reviewer", "reviewer").performer(Optional.of(Performer.HUMAN)), ORG_BASE, 1, 1);
    private static final SelectionCandidate PROJECT_REVIEWER =
            candidate(profile("project-reviewer", "reviewer").altRole("implementer"), PROJECT, 2, 0);
    private static final SelectionCandidate GENERIC = candidate(
            profile("generic-agent", AgentProfile.GENERIC_ROLE).routingPriority(Optional.of(10)), BUILT_IN, 0, 0);

    private static final List<SelectionCandidate> EXAMPLE_PACKS =
            List.of(IVAN, JENNY, PEDRO, RENATA, HUMAN_OPERATOR, PROJECT_REVIEWER);

    private static AgentProfile.Builder profile(String id, String role) {
        return AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(BUILT_IN))
                .name("Name of " + id)
                .purpose("Purpose of " + id)
                .role(role)
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()));
    }

    private static SelectionCandidate candidate(AgentProfile.Builder profile, String pack, int position, int depth) {
        return new SelectionCandidate(profile.build(), pack, position, depth, Applicable.APPLICABLE);
    }

    // The candidate as the marking marks it where an overrider with conditions replaces it (L22's replacedBy).
    private static SelectionCandidate replaced(SelectionCandidate candidate, SelectionCandidate overrider) {
        return new SelectionCandidate(
                candidate.profile(),
                candidate.pack(),
                candidate.closurePosition(),
                candidate.depth(),
                Applicable.INAPPLICABLE,
                Optional.of(overrider.profileId()));
    }

    // The candidate as the activation's marking marks it in some environment (I-1 A2): the domain judges the mark, the
    // activations slice computes it.
    private static SelectionCandidate marked(SelectionCandidate candidate, Applicable applicable) {
        return new SelectionCandidate(
                candidate.profile(), candidate.pack(), candidate.closurePosition(), candidate.depth(), applicable);
    }

    // The candidates as Java work marks them: python-pedro is for Python only.
    private static List<SelectionCandidate> javaWork(List<SelectionCandidate> candidates) {
        return candidates.stream()
                .map(candidate -> candidate.equals(PEDRO) ? marked(candidate, Applicable.INAPPLICABLE) : candidate)
                .toList();
    }

    // An answer compared on what it picks: the considered profiles are pinned by the applicability tests.
    private static SelectionAnswer picked(SelectionAnswer answer) {
        return switch (answer) {
            case SelectionAnswer.Matched matched ->
                new SelectionAnswer.Matched(matched.picks(), matched.tie(), List.of());
            case SelectionAnswer.PinUnsuitable pin -> pin;
            case SelectionAnswer.NoMatch none -> new SelectionAnswer.NoMatch(none.reason(), List.of());
        };
    }

    private static Candidates unpinned(List<SelectionCandidate> candidates) {
        return Candidates.unpinned(candidates, Optional.of(GENERIC));
    }

    // The pin's performer is the pinned candidate's own, as the activations slice reads it from the closure. A pinned
    // profile that is not among the candidates reads as agent here: pin an out-of-force human with pinnedTo.
    private static Candidates pinned(List<SelectionCandidate> candidates, String pin, Set<String> specializations) {
        AgentProfile pinned = candidates.stream()
                .filter(candidate -> candidate.profileId().equals(pin))
                .map(SelectionCandidate::profile)
                .findFirst()
                .orElseThrow();
        return pinnedTo(candidates, new Candidates.Pin(pinned), specializations);
    }

    private static Candidates pinnedTo(
            List<SelectionCandidate> candidates, Candidates.Pin pin, Set<String> specializations) {
        return new Candidates(candidates, Optional.of(pin), specializations, Optional.of(GENERIC));
    }

    private static SelectionAnswer.Matched single(String id, String pack, Fit fit) {
        return new SelectionAnswer.Matched(List.of(new Pick(id, pack, fit, Applicable.APPLICABLE)), false, List.of());
    }

    private static final SelectionAnswer.Matched FALLBACK = single("generic-agent", BUILT_IN, Fit.FALLBACK);

    @Nested
    @DisplayName("step 1, reserved roles")
    class Reserved {

        @Test
        @DisplayName("generic is refused: it is served only as a fallback")
        void genericRefused() {
            assertThatThrownBy(
                            () -> picked(ProfileSelection.select(AgentProfile.GENERIC_ROLE, unpinned(EXAMPLE_PACKS))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("generic");
        }

        @Test
        @DisplayName("operator answers the human operator")
        void operatorAnswersHuman() {
            assertThat(picked(ProfileSelection.select(AgentProfile.OPERATOR_ROLE, unpinned(EXAMPLE_PACKS))))
                    .isEqualTo(single("human-operator", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName(
                "operator keeps human candidates: an unpinned human alt-operator is not dropped by the performer step")
        void operatorKeepsHumansOnly() {
            SelectionCandidate humanAlt = candidate(
                    profile("lead", "reviewer")
                            .altRole(AgentProfile.OPERATOR_ROLE)
                            .performer(Optional.of(Performer.HUMAN)),
                    ORG_BASE,
                    1,
                    0);

            assertThat(picked(ProfileSelection.select(AgentProfile.OPERATOR_ROLE, unpinned(List.of(IVAN, humanAlt)))))
                    .isEqualTo(single("lead", ORG_BASE, Fit.ALT));
        }

        @Test
        @DisplayName("operator with no human operator is no match, never the fallback")
        void operatorNeverFallsBack() {
            assertThat(picked(ProfileSelection.select(AgentProfile.OPERATOR_ROLE, unpinned(List.of(IVAN, RENATA)))))
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.OPERATOR, List.of()));
        }
    }

    @Nested
    @DisplayName("step 2, pin")
    class Pin {

        @Test
        @DisplayName("a pin to renata excludes project-reviewer")
        void pinExcludesOthers() {
            assertThat(picked(ProfileSelection.select(
                            "reviewer", pinned(List.of(RENATA, RITA, PROJECT_REVIEWER), "reviewer-renata", Set.of()))))
                    .isEqualTo(single("reviewer-renata", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("a pin to a profile with a deeper specialization that applies: the specialization wins")
        void pinNarrowsToDeeperSpecialization() {
            assertThat(picked(ProfileSelection.select(
                            "implementer",
                            pinned(javaWork(EXAMPLE_PACKS), "implementer-ivan", Set.of("java-jenny", "python-pedro")))))
                    .isEqualTo(single("java-jenny", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName(
                "an inapplicable pinned profile is kept as the constraint, never picked: a pin never falls through "
                        + "(I-1 A2, the Architect's ruling on #747)")
        void inapplicablePinnedProfileIsTheConstraint() {
            List<SelectionCandidate> kotlinWork = EXAMPLE_PACKS.stream()
                    .map(candidate -> candidate.equals(JENNY) ? marked(candidate, Applicable.INAPPLICABLE) : candidate)
                    .toList();

            SelectionAnswer answer = ProfileSelection.select("implementer", pinned(kotlinWork, "java-jenny", Set.of()));

            Considered jenny =
                    new Considered("java-jenny", BUILT_IN, Applicable.INAPPLICABLE, Considered.Outcome.INAPPLICABLE);
            assertThat(answer).isEqualTo(new SelectionAnswer.PinUnsuitable(jenny, List.of(jenny)));
        }

        @Test
        @DisplayName("through a pin, an inapplicable specialization and an inapplicable pinned profile are set aside, "
                + "and an applicable specialization is answered")
        void pinnedSpecializationsAreJudged() {
            List<SelectionCandidate> candidates =
                    List.of(marked(IVAN, Applicable.INAPPLICABLE), JENNY, marked(PEDRO, Applicable.INAPPLICABLE));

            SelectionAnswer answer = ProfileSelection.select(
                    "implementer", pinned(candidates, "implementer-ivan", Set.of("java-jenny", "python-pedro")));

            assertThat(picked(answer)).isEqualTo(single("java-jenny", BUILT_IN, Fit.PRIMARY));
            assertThat(answer.considered())
                    .extracting(Considered::profileId, Considered::outcome)
                    .containsExactly(
                            tuple("implementer-ivan", Considered.Outcome.INAPPLICABLE),
                            tuple("java-jenny", Considered.Outcome.PICKED),
                            tuple("python-pedro", Considered.Outcome.INAPPLICABLE));
        }

        @Test
        @DisplayName(
                "through a pin, an applicable pinned profile is preferred to an undetermined specialization (E1 iii)")
        void applicablePinBeforeUndeterminedSpecialization() {
            List<SelectionCandidate> candidates = List.of(IVAN, marked(JENNY, Applicable.UNDETERMINED));

            assertThat(picked(ProfileSelection.select(
                            "implementer", pinned(candidates, "implementer-ivan", Set.of("java-jenny")))))
                    .isEqualTo(single("implementer-ivan", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("through a pin, the mark ranks before the tier: an applicable alt specialization beats an "
                + "undetermined primary pin (E1 iii)")
        void markBeforeTierThroughAPin() {
            SelectionCandidate altSpecialist =
                    candidate(profile("ivan-reviewing", "reviewer").altRole("implementer"), PROJECT, 2, 1);
            List<SelectionCandidate> candidates = List.of(marked(IVAN, Applicable.UNDETERMINED), altSpecialist);

            assertThat(picked(ProfileSelection.select(
                            "implementer", pinned(candidates, "implementer-ivan", Set.of("ivan-reviewing")))))
                    .isEqualTo(single("ivan-reviewing", PROJECT, Fit.ALT));
        }

        @Test
        @DisplayName("regression: adding an applicable specialization never turns the answer into the inapplicable pin")
        void addingAnApplicableSpecializationIsMonotonic() {
            SelectionCandidate deeper = candidate(profile("ivan-deeper", "implementer"), PROJECT, 2, 2);
            SelectionCandidate altSpecialist =
                    candidate(profile("ivan-reviewing", "reviewer").altRole("implementer"), PROJECT, 2, 1);
            SelectionCandidate inapplicablePin = marked(IVAN, Applicable.INAPPLICABLE);

            assertThat(picked(ProfileSelection.select(
                            "implementer",
                            pinned(
                                    List.of(inapplicablePin, marked(deeper, Applicable.UNDETERMINED)),
                                    "implementer-ivan",
                                    Set.of("ivan-deeper")))))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(new Pick("ivan-deeper", PROJECT, Fit.PRIMARY, Applicable.UNDETERMINED)),
                            false,
                            List.of()));
            assertThat(picked(ProfileSelection.select(
                            "implementer",
                            pinned(
                                    List.of(inapplicablePin, marked(deeper, Applicable.UNDETERMINED), altSpecialist),
                                    "implementer-ivan",
                                    Set.of("ivan-deeper", "ivan-reviewing")))))
                    .as("the applicable specialization is answered, not the inapplicable pin")
                    .isEqualTo(single("ivan-reviewing", PROJECT, Fit.ALT));
        }

        @Test
        @DisplayName(
                "a pin to a profile out of force, whose specializations are all inapplicable, falls back as before "
                        + "(E1 b)")
        void pinOutOfForceFallsBackAsBefore() {
            assertThat(picked(ProfileSelection.select(
                            "implementer",
                            pinnedTo(
                                    List.of(marked(JENNY, Applicable.INAPPLICABLE)),
                                    new Candidates.Pin(IVAN.profile()),
                                    Set.of("java-jenny")))))
                    .isEqualTo(FALLBACK);
        }

        @Test
        @DisplayName(
                "a role pinned to an inapplicable human stays with that human, as the constraint, and is never given "
                        + "to an agent (ADR-0078 decision 4)")
        void inapplicablePinnedHumanStaysWithTheHuman() {
            SelectionCandidate inapplicableHuman = marked(HUMAN_REVIEWER, Applicable.INAPPLICABLE);

            Considered human = new Considered(
                    "human-reviewer", ORG_BASE, Applicable.INAPPLICABLE, Considered.Outcome.INAPPLICABLE);
            assertThat(ProfileSelection.select(
                            "reviewer", pinned(List.of(inapplicableHuman, RENATA), "human-reviewer", Set.of())))
                    .isEqualTo(new SelectionAnswer.PinUnsuitable(human, List.of(human)));
        }

        @Test
        @DisplayName("the pinned profile is never among the tied: a same-tier specialization is deeper (D2)")
        void pinNeverTies() {
            SelectionCandidate kotlinKim = candidate(profile("kotlin-kim", "implementer"), PROJECT, 2, 1);

            SelectionAnswer answer = picked(ProfileSelection.select(
                    "implementer", pinned(List.of(IVAN, kotlinKim), "implementer-ivan", Set.of("kotlin-kim"))));

            assertThat(answer).isEqualTo(single("kotlin-kim", PROJECT, Fit.PRIMARY));
        }

        @Test
        @DisplayName("specializations without a pin are refused")
        void specializationsNeedPin() {
            assertThatThrownBy(
                            () -> new Candidates(List.of(), Optional.empty(), Set.of("java-jenny"), Optional.empty()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("step 3, performer")
    class PerformerStep {

        @Test
        @DisplayName("a human reviewer without a pin is excluded")
        void humanUnpinnedExcluded() {
            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(HUMAN_REVIEWER, RENATA)))))
                    .isEqualTo(single("reviewer-renata", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("a human reviewer pinned is answered")
        void humanPinnedAnswered() {
            assertThat(picked(ProfileSelection.select(
                            "reviewer", pinned(List.of(HUMAN_REVIEWER, RENATA), "human-reviewer", Set.of()))))
                    .isEqualTo(single("human-reviewer", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName("a human specialization of a pinned human that applies is answered over the pinned profile (#707)")
        void humanSpecializationOfPinnedHumanAnswered() {
            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            pinned(
                                    List.of(HUMAN_REVIEWER, HUMAN_JAVA_REVIEWER, RENATA),
                                    "human-reviewer",
                                    Set.of("human-java-reviewer")))))
                    .isEqualTo(single("human-java-reviewer", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName("where the specialization is inapplicable, the pinned human answers (the control)")
        void pinnedHumanWhereTheSpecializationIsInapplicable() {
            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            pinned(
                                    List.of(
                                            HUMAN_REVIEWER,
                                            marked(HUMAN_JAVA_REVIEWER, Applicable.INAPPLICABLE),
                                            RENATA),
                                    "human-reviewer",
                                    Set.of("human-java-reviewer")))))
                    .isEqualTo(single("human-reviewer", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName("an agent specialization of a pinned human is no candidate: the role stays with a human (#713)")
        void agentSpecializationOfPinnedHumanExcluded() {
            SelectionCandidate agentBot = candidate(profile("review-bot", "reviewer"), PROJECT, 2, 1);
            SelectionCandidate declaredAgent = candidate(
                    profile("review-agent", "reviewer").performer(Optional.of(Performer.AGENT)), PROJECT, 2, 1);

            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            pinned(
                                    List.of(HUMAN_REVIEWER, agentBot, declaredAgent, RENATA),
                                    "human-reviewer",
                                    Set.of("review-bot", "review-agent")))))
                    .isEqualTo(single("human-reviewer", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName("a role pinned to a human with no human candidate left is no match, never the agent fallback")
        void pinnedHumanNeverFallsBack() {
            SelectionCandidate agentBot = candidate(profile("review-bot", "reviewer"), PROJECT, 2, 1);

            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            pinnedTo(
                                    List.of(agentBot, RENATA),
                                    new Candidates.Pin(HUMAN_REVIEWER.profile()),
                                    Set.of("review-bot")))))
                    .as("the pinned human is out of force, and its agent specialization is no candidate")
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.PINNED_TO_HUMAN, List.of()));
        }

        @Test
        @DisplayName("a human specialization of a pinned agent serves through the pin")
        void humanSpecializationOfPinnedAgentAnswered() {
            SelectionCandidate humanRenata = candidate(
                    profile("human-renata", "reviewer").performer(Optional.of(Performer.HUMAN)), PROJECT, 2, 1);

            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            pinned(List.of(RENATA, humanRenata, RITA), "reviewer-renata", Set.of("human-renata")))))
                    .isEqualTo(single("human-renata", PROJECT, Fit.PRIMARY));
        }

        @Test
        @DisplayName("a role pinned to an agent with nothing left answers the fallback")
        void pinnedAgentFallsBack() {
            assertThat(picked(ProfileSelection.select(
                            "reviewer", pinnedTo(List.of(RITA), new Candidates.Pin(RENATA.profile()), Set.of()))))
                    .isEqualTo(FALLBACK);
        }

        @Test
        @DisplayName("an agent declared as such is kept like an absent performer")
        void declaredAgentKept() {
            SelectionCandidate agent = candidate(
                    profile("agent-reviewer", "reviewer").performer(Optional.of(Performer.AGENT)), PROJECT, 2, 0);

            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(agent)))))
                    .isEqualTo(single("agent-reviewer", PROJECT, Fit.PRIMARY));
        }
    }

    @Nested
    @DisplayName("step 4, role fit")
    class RoleFitStep {

        @Test
        @DisplayName("implementer answers ivan: the reviewers and the operator do not take it as primary")
        void implementerAnswersIvan() {
            assertThat(picked(ProfileSelection.select(
                            "implementer", unpinned(List.of(IVAN, RENATA, HUMAN_OPERATOR, PROJECT_REVIEWER)))))
                    .isEqualTo(single("implementer-ivan", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("with nothing marking them, the specializations are deeper than ivan and tie (I-1 A2)")
        void unmarkedSpecializationsAreDeeper() {
            assertThat(picked(ProfileSelection.select("implementer", unpinned(EXAMPLE_PACKS))))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(
                                    new Pick("java-jenny", BUILT_IN, Fit.PRIMARY, Applicable.APPLICABLE),
                                    new Pick("python-pedro", BUILT_IN, Fit.PRIMARY, Applicable.APPLICABLE)),
                            true,
                            List.of()));
        }

        @Test
        @DisplayName("facilitator, which no candidate takes, answers the fallback")
        void facilitatorFallsBack() {
            assertThat(picked(ProfileSelection.select("facilitator", unpinned(EXAMPLE_PACKS))))
                    .isEqualTo(FALLBACK);
        }

        @Test
        @DisplayName("a step that names no role answers the fallback, whatever the candidates take; none is no match")
        void anyRoleFallsBack() {
            assertThat(picked(ProfileSelection.selectForAnyRole(unpinned(EXAMPLE_PACKS))))
                    .isEqualTo(FALLBACK);
            assertThat(picked(ProfileSelection.selectForAnyRole(Candidates.unpinned(EXAMPLE_PACKS, Optional.empty()))))
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.NO_FALLBACK, List.of()));
        }
    }

    @Nested
    @DisplayName("step 5, applicability (I-1 A2)")
    class ApplicabilityStep {

        @Test
        @DisplayName("an inapplicable candidate is never selected: Java work answers jenny, not pedro")
        void inapplicableNeverSelected() {
            assertThat(picked(ProfileSelection.select("implementer", unpinned(javaWork(EXAMPLE_PACKS)))))
                    .isEqualTo(single("java-jenny", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("an applicable candidate is preferred to an undetermined one, however deep the undetermined one")
        void applicableBeforeUndetermined() {
            List<SelectionCandidate> candidates =
                    List.of(IVAN, marked(JENNY, Applicable.UNDETERMINED), marked(PEDRO, Applicable.UNDETERMINED));

            assertThat(picked(ProfileSelection.select("implementer", unpinned(candidates))))
                    .isEqualTo(single("implementer-ivan", BUILT_IN, Fit.PRIMARY));
        }

        @Test
        @DisplayName("with no applicable candidate, the undetermined ones are ordered as usual, and the pick says so")
        void undeterminedOrderedAsUsual() {
            List<SelectionCandidate> candidates = List.of(
                    marked(IVAN, Applicable.UNDETERMINED),
                    marked(JENNY, Applicable.UNDETERMINED),
                    marked(PEDRO, Applicable.INAPPLICABLE));

            assertThat(picked(ProfileSelection.select("implementer", unpinned(candidates))))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(new Pick("java-jenny", BUILT_IN, Fit.PRIMARY, Applicable.UNDETERMINED)),
                            false,
                            List.of()));
        }

        @Test
        @DisplayName("a root is judged on its own conditions: an inapplicable root yields to its applicable refinement")
        void rootJudgedOnItsOwnConditions() {
            SelectionCandidate refined = candidate(profile("ivan-refined", "implementer"), PROJECT, 2, 1);

            assertThat(picked(ProfileSelection.select(
                            "implementer", unpinned(List.of(marked(IVAN, Applicable.INAPPLICABLE), refined)))))
                    .isEqualTo(single("ivan-refined", PROJECT, Fit.PRIMARY));
        }

        @Test
        @DisplayName("every primary inapplicable: the alt candidate is answered")
        void altWhenEveryPrimaryIsInapplicable() {
            List<SelectionCandidate> candidates = List.of(
                    marked(IVAN, Applicable.INAPPLICABLE),
                    marked(JENNY, Applicable.INAPPLICABLE),
                    marked(PEDRO, Applicable.INAPPLICABLE),
                    PROJECT_REVIEWER);

            assertThat(picked(ProfileSelection.select("implementer", unpinned(candidates))))
                    .isEqualTo(single("project-reviewer", PROJECT, Fit.ALT));
        }

        @Test
        @DisplayName("every candidate inapplicable: the fallback, with its own mark")
        void everyCandidateInapplicableFallsBack() {
            Candidates candidates = Candidates.unpinned(
                    List.of(marked(IVAN, Applicable.INAPPLICABLE)),
                    Optional.of(marked(GENERIC, Applicable.UNDETERMINED)));

            assertThat(picked(ProfileSelection.select("implementer", candidates)))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(new Pick("generic-agent", BUILT_IN, Fit.FALLBACK, Applicable.UNDETERMINED)),
                            false,
                            List.of()));
        }

        @Test
        @DisplayName("an inapplicable fallback is never answered: no match")
        void inapplicableFallbackIsNoMatch() {
            Candidates candidates = Candidates.unpinned(
                    List.of(marked(IVAN, Applicable.INAPPLICABLE)),
                    Optional.of(marked(GENERIC, Applicable.INAPPLICABLE)));

            assertThat(ProfileSelection.select("implementer", candidates))
                    .isEqualTo(new SelectionAnswer.NoMatch(
                            SelectionAnswer.NoMatch.Reason.FALLBACK_INAPPLICABLE,
                            List.of(new Considered(
                                    "implementer-ivan",
                                    BUILT_IN,
                                    Applicable.INAPPLICABLE,
                                    Considered.Outcome.INAPPLICABLE))));
            assertThat(ProfileSelection.selectForAnyRole(candidates))
                    .isEqualTo(new SelectionAnswer.NoMatch(
                            SelectionAnswer.NoMatch.Reason.FALLBACK_INAPPLICABLE, List.of()));
        }

        @Test
        @DisplayName("a fallback an applicable agent overrider replaces answers the overrider, as the fallback")
        void replacedFallbackAnswersItsOverrider() {
            SelectionCandidate overrider =
                    candidate(profile("generic-implementing", AgentProfile.GENERIC_ROLE), PROJECT, 2, 0);
            Candidates candidates =
                    Candidates.unpinned(List.of(IVAN, overrider), Optional.of(replaced(GENERIC, overrider)));
            SelectionAnswer.Matched asFallback = single("generic-implementing", PROJECT, Fit.FALLBACK);

            assertThat(picked(ProfileSelection.select("facilitator", candidates)))
                    .isEqualTo(asFallback);
            assertThat(ProfileSelection.selectForAnyRole(candidates)).isEqualTo(asFallback);
            assertThat(picked(ProfileSelection.select(AgentProfile.OPERATOR_ROLE, candidates)))
                    .as("operator never falls back, so never to the replacement")
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.OPERATOR, List.of()));
            assertThat(picked(ProfileSelection.select(
                            "reviewer",
                            new Candidates(
                                    List.of(IVAN, overrider),
                                    Optional.of(new Candidates.Pin(HUMAN_REVIEWER.profile())),
                                    Set.of(),
                                    Optional.of(replaced(GENERIC, overrider))))))
                    .as("a role pinned to a human never falls back, so never to the replacement")
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.PINNED_TO_HUMAN, List.of()));
        }

        @Test
        @DisplayName("a replaced fallback whose overrider is not applicable, or is human-performed, is no match")
        void replacedFallbackWithoutASuitableOverriderIsNoMatch() {
            SelectionCandidate undetermined = marked(
                    candidate(profile("generic-maybe", AgentProfile.GENERIC_ROLE), PROJECT, 2, 0),
                    Applicable.UNDETERMINED);
            SelectionCandidate human = candidate(
                    profile("generic-human", AgentProfile.GENERIC_ROLE).performer(Optional.of(Performer.HUMAN)),
                    PROJECT,
                    2,
                    0);
            SelectionAnswer.NoMatch inapplicable =
                    new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.FALLBACK_INAPPLICABLE, List.of());

            for (SelectionCandidate overrider : List.of(undetermined, human)) {
                Candidates candidates =
                        Candidates.unpinned(List.of(overrider), Optional.of(replaced(GENERIC, overrider)));
                assertThat(picked(ProfileSelection.select("facilitator", candidates)))
                        .as(overrider.profileId())
                        .isEqualTo(inapplicable);
            }
        }

        @Test
        @DisplayName("every candidate that took the role is considered, the inapplicable one shown, in closure order")
        void everyCandidateConsidered() {
            List<SelectionCandidate> candidates =
                    javaWork(List.of(PROJECT_REVIEWER, PEDRO, JENNY, IVAN, RENATA, HUMAN_OPERATOR));

            assertThat(ProfileSelection.select("implementer", unpinned(candidates))
                            .considered())
                    .containsExactly(
                            new Considered(
                                    "implementer-ivan", BUILT_IN, Applicable.APPLICABLE, Considered.Outcome.OUTRANKED),
                            new Considered("java-jenny", BUILT_IN, Applicable.APPLICABLE, Considered.Outcome.PICKED),
                            new Considered(
                                    "python-pedro", BUILT_IN, Applicable.INAPPLICABLE, Considered.Outcome.INAPPLICABLE),
                            new Considered(
                                    "project-reviewer", PROJECT, Applicable.APPLICABLE, Considered.Outcome.OUTRANKED));
        }
    }

    @Nested
    @DisplayName("step 6, tier")
    class Tier {

        @Test
        @DisplayName("a primary fit outranks an alt fit, whatever its depth and priority")
        void primaryBeforeAlt() {
            SelectionCandidate deepAlt = candidate(
                    profile("deep-alt", "reviewer").altRole("implementer").routingPriority(Optional.of(100)),
                    PROJECT,
                    2,
                    3);

            assertThat(picked(ProfileSelection.select("implementer", unpinned(List.of(deepAlt, IVAN)))))
                    .isEqualTo(single("implementer-ivan", BUILT_IN, Fit.PRIMARY));
        }
    }

    @Nested
    @DisplayName("step 7, depth")
    class Depth {

        @Test
        @DisplayName("the longest in-force chain wins over a higher priority")
        void deepestWins() {
            SelectionCandidate shallow =
                    candidate(profile("shallow", "implementer").routingPriority(Optional.of(100)), PROJECT, 2, 1);
            SelectionCandidate deep = candidate(profile("deep", "implementer"), PROJECT, 2, 2);

            assertThat(picked(ProfileSelection.select("implementer", unpinned(List.of(shallow, deep)))))
                    .isEqualTo(single("deep", PROJECT, Fit.PRIMARY));
        }
    }

    @Nested
    @DisplayName("step 8, priority")
    class Priority {

        @Test
        @DisplayName("the highest routing priority wins")
        void highestWins() {
            SelectionCandidate low =
                    candidate(profile("low", "reviewer").routingPriority(Optional.of(49)), PROJECT, 2, 0);

            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(low, RITA)))))
                    .isEqualTo(single("reviewer-rita", ORG_BASE, Fit.PRIMARY));
        }

        @Test
        @DisplayName("an absent routing priority counts as 50")
        void absentCountsAsFifty() {
            SelectionCandidate high =
                    candidate(profile("high", "reviewer").routingPriority(Optional.of(51)), PROJECT, 2, 0);

            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(RITA, high)))))
                    .isEqualTo(single("high", PROJECT, Fit.PRIMARY));
            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(RITA, RENATA)))))
                    .isInstanceOfSatisfying(
                            SelectionAnswer.Matched.class,
                            answer -> assertThat(answer.tie()).isTrue());
            assertThat(ProfileSelection.DEFAULT_ROUTING_PRIORITY).isEqualTo(50);
        }
    }

    @Nested
    @DisplayName("step 9, tie")
    class Tie {

        @Test
        @DisplayName("renata and rita tie, answered in closure order whatever the input order")
        void renataAndRitaTie() {
            SelectionAnswer.Matched expected = new SelectionAnswer.Matched(
                    List.of(
                            new Pick("reviewer-renata", BUILT_IN, Fit.PRIMARY, Applicable.APPLICABLE),
                            new Pick("reviewer-rita", ORG_BASE, Fit.PRIMARY, Applicable.APPLICABLE)),
                    true,
                    List.of());

            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(RITA, RENATA)))))
                    .isEqualTo(expected);
            assertThat(picked(ProfileSelection.select("reviewer", unpinned(List.of(RENATA, RITA)))))
                    .isEqualTo(expected);
        }

        @Test
        @DisplayName("a tie in one pack is sorted by id")
        void sameClosurePositionSortedById() {
            SelectionCandidate zed = candidate(profile("zed", "planner"), PROJECT, 2, 0);
            SelectionCandidate abe = candidate(profile("abe", "planner"), PROJECT, 2, 0);

            assertThat(picked(ProfileSelection.select("planner", unpinned(List.of(zed, abe)))))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(
                                    new Pick("abe", PROJECT, Fit.PRIMARY, Applicable.APPLICABLE),
                                    new Pick("zed", PROJECT, Fit.PRIMARY, Applicable.APPLICABLE)),
                            true,
                            List.of()));
        }

        @Test
        @DisplayName("closure position orders a tie before id")
        void closurePositionBeforeId() {
            SelectionCandidate abe = candidate(profile("abe", "planner"), PROJECT, 2, 0);
            SelectionCandidate zed = candidate(profile("zed", "planner"), BUILT_IN, 0, 0);

            assertThat(picked(ProfileSelection.select("planner", unpinned(List.of(abe, zed)))))
                    .isEqualTo(new SelectionAnswer.Matched(
                            List.of(
                                    new Pick("zed", BUILT_IN, Fit.PRIMARY, Applicable.APPLICABLE),
                                    new Pick("abe", PROJECT, Fit.PRIMARY, Applicable.APPLICABLE)),
                            true,
                            List.of()));
        }

        @Test
        @DisplayName("a match holds one pick, or a tie of more than one")
        void matchedShape() {
            Pick pick = new Pick("a", PROJECT, Fit.PRIMARY, Applicable.APPLICABLE);

            assertThatThrownBy(() -> new SelectionAnswer.Matched(List.of(), false, List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SelectionAnswer.Matched(List.of(pick), true, List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SelectionAnswer.Matched(List.of(pick, pick), false, List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("step 10, none")
    class None {

        @Test
        @DisplayName("no candidate fits: the fallback, marked fallback")
        void fallback() {
            assertThat(picked(ProfileSelection.select("facilitator", unpinned(List.of()))))
                    .isEqualTo(FALLBACK);
        }

        @Test
        @DisplayName("no candidate fits and no fallback: no match")
        void noFallbackNoMatch() {
            assertThat(picked(ProfileSelection.select(
                            "facilitator", Candidates.unpinned(EXAMPLE_PACKS, Optional.empty()))))
                    .isEqualTo(new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.NO_FALLBACK, List.of()));
        }
    }

    @Nested
    @DisplayName("value types")
    class Values {

        @Test
        @DisplayName("a candidate's closure position and depth must not be negative")
        void candidateBounds() {
            AgentProfile ivan = IVAN.profile();

            assertThatThrownBy(() -> new SelectionCandidate(ivan, BUILT_IN, -1, 0, Applicable.APPLICABLE))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SelectionCandidate(ivan, BUILT_IN, 0, -1, Applicable.APPLICABLE))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(new SelectionCandidate(ivan, BUILT_IN, 0, 0, Applicable.APPLICABLE).profileId())
                    .isEqualTo("implementer-ivan");
        }

        @Test
        @DisplayName("a pick and a considered profile need every part")
        void partsRequired() {
            assertThatThrownBy(() -> new Pick("a", PROJECT, null, Applicable.APPLICABLE))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new Pick("a", PROJECT, Fit.PRIMARY, null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new Considered("a", PROJECT, Applicable.APPLICABLE, null))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
