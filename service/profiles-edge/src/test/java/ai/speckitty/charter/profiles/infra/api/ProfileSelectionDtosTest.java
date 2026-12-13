package ai.speckitty.charter.profiles.infra.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import ai.speckitty.charter.api.model.EffectiveApplicability;
import ai.speckitty.charter.api.model.ProfileSelectionCandidate;
import ai.speckitty.charter.api.model.ProfileSelectionConsidered;
import ai.speckitty.charter.api.model.ProfileSelectionRead;
import ai.speckitty.charter.profiles.application.ProfileSelectionService.Selection;
import ai.speckitty.charter.profiles.application.ProfileSelectionService.Subject;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.Considered;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.SelectionAnswer;
import ai.speckitty.charter.profiles.domain.selection.StatedFact;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@link ProfileSelectionDtos}: the wire form of a selection. Each pick keeps its own pack and fit, the order of the
 * picks is the selection's, a candidate links its read under the activation and carries its mark, {@code self} repeats
 * exactly the {@code env} the request stated, and the environment and every considered profile are answered (I-1 A2).
 */
class ProfileSelectionDtosTest {

    private final ProfileSelectionDtos dtos = new ProfileSelectionDtos("/api/v1/");

    private static Selection selection(List<String> env, Pick... picks) {
        return new Selection(
                "a-1",
                new Subject.Role("reviewer"),
                env,
                List.of(),
                Map.of(),
                Optional.empty(),
                new SelectionAnswer.Matched(List.of(picks), picks.length > 1, List.of()));
    }

    @Test
    void aTieListsEveryPickInOrderWithItsOwnPackFitAndLink() {
        ProfileSelectionRead read = dtos.read(selection(
                List.of(),
                new Pick("reviewer-renata", "built-in", Fit.PRIMARY, Applicable.APPLICABLE),
                new Pick("reviewer-rita", "org-base", Fit.PRIMARY, Applicable.APPLICABLE)));

        assertThat(read.getRole()).isEqualTo("reviewer");
        assertThat(read.getTie()).isTrue();
        assertThat(read.getCandidates())
                .extracting(ProfileSelectionCandidate::getId, ProfileSelectionCandidate::getPack)
                .containsExactly(tuple("reviewer-renata", "built-in"), tuple("reviewer-rita", "org-base"));
        assertThat(read.getCandidates()
                        .get(1)
                        .getLinks()
                        .get("effective-artifact")
                        .getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/reviewer-rita");
        assertThat(read.getLinks().get("self").getHref())
                .as("the trailing / of the base path is ignored, and nothing was asked")
                .isEqualTo("/api/v1/activations/a-1/roles/reviewer/profile-selection");
        assertThat(read.getEnvironment()).isEmpty();
        assertThat(read.getConsidered()).isEmpty();
        assertThat(read.getCandidates())
                .as("a pick without conditions carries no mark")
                .allSatisfy(
                        candidate -> assertThat(candidate.getApplicability()).isNull());
    }

    @Test
    void theSelfLinkRepeatsTheEnvEntryByEntryEncoded() {
        ProfileSelectionRead read = dtos.read(selection(
                List.of("activity:implementation", "language:java,python"),
                new Pick("project-reviewer", "project", Fit.ALT, Applicable.APPLICABLE)));

        assertThat(read.getTie()).isFalse();
        assertThat(read.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/roles/reviewer/profile-selection"
                        + "?env=activity:implementation&env=language:java,python");
    }

    @Test
    void theEnvironmentTheMarkOfEachPickAndEveryConsideredProfileAreAnswered() {
        ConditionMark undetermined = new ConditionMark(
                Applicable.UNDETERMINED,
                List.of(),
                List.of(new ConditionMark.Open("built-in::activity", "unstated", List.of("analysis", "review"))));
        ProfileSelectionRead read = dtos.read(new Selection(
                "a-1",
                new Subject.Role("implementer"),
                List.of("language:java"),
                List.of(new StatedFact("built-in::language", List.of("java"), "request", "supplement")),
                Map.of("java-jenny", undetermined),
                Optional.empty(),
                new SelectionAnswer.Matched(
                        List.of(new Pick("java-jenny", "built-in", Fit.PRIMARY, Applicable.UNDETERMINED)),
                        false,
                        List.of(
                                new Considered(
                                        "java-jenny", "built-in", Applicable.UNDETERMINED, Considered.Outcome.PICKED),
                                new Considered(
                                        "python-pedro",
                                        "built-in",
                                        Applicable.INAPPLICABLE,
                                        Considered.Outcome.INAPPLICABLE)))));

        assertThat(read.getEnvironment()).singleElement().satisfies(fact -> {
            assertThat(fact.getFacet()).isEqualTo("built-in::language");
            assertThat(fact.getValues()).containsExactly("java");
            assertThat(fact.getOrigin().getValue()).isEqualTo("request");
            assertThat(fact.getClassification().getValue()).isEqualTo("supplement");
        });
        assertThat(read.getCandidates().getFirst().getApplicability()).satisfies(mark -> {
            assertThat(mark.getOutcome()).isEqualTo(EffectiveApplicability.OutcomeEnum.UNDETERMINED);
            assertThat(mark.getOpen())
                    .singleElement()
                    .satisfies(open -> assertThat(open.getValues()).containsExactly("analysis", "review"));
        });
        assertThat(read.getConsidered())
                .extracting(
                        ProfileSelectionConsidered::getId,
                        ProfileSelectionConsidered::getOutcome,
                        ProfileSelectionConsidered::getSelection)
                .containsExactly(
                        tuple(
                                "java-jenny",
                                ProfileSelectionConsidered.OutcomeEnum.UNDETERMINED,
                                ProfileSelectionConsidered.SelectionEnum.PICKED),
                        tuple(
                                "python-pedro",
                                ProfileSelectionConsidered.OutcomeEnum.INAPPLICABLE,
                                ProfileSelectionConsidered.SelectionEnum.INAPPLICABLE));
    }

    @Test
    void aReplacedProfileNamesItsOverriderWhenConsideredAndAPickMayBeReplacedAnswersThePendingOne() {
        ConditionMark.Replacement overrider = new ConditionMark.Replacement("agent_profile", "ivan-while-implementing");
        ConditionMark replaced = new ConditionMark(
                Applicable.INAPPLICABLE, List.of(), List.of(), Optional.of(overrider), Optional.empty());
        ConditionMark pending = new ConditionMark(
                Applicable.UNDETERMINED,
                List.of(),
                List.of(),
                Optional.empty(),
                Optional.of(new ConditionMark.PendingReplacement(
                        overrider,
                        List.of(new ConditionMark.Open("built-in::activity", "unstated", List.of("implementation"))))));
        ProfileSelectionRead read = dtos.read(new Selection(
                "a-1",
                new Subject.Role("implementer"),
                List.of(),
                List.of(),
                Map.of("implementer-ivan", pending, "old-ivan", replaced),
                Optional.empty(),
                new SelectionAnswer.Matched(
                        List.of(new Pick("implementer-ivan", "built-in", Fit.PRIMARY, Applicable.UNDETERMINED)),
                        false,
                        List.of(
                                new Considered(
                                        "implementer-ivan",
                                        "built-in",
                                        Applicable.UNDETERMINED,
                                        Considered.Outcome.PICKED),
                                new Considered(
                                        "old-ivan",
                                        "built-in",
                                        Applicable.INAPPLICABLE,
                                        Considered.Outcome.INAPPLICABLE)))));

        assertThat(read.getCandidates().getFirst().getApplicability()).satisfies(mark -> {
            assertThat(mark.getReplacedBy()).isNull();
            assertThat(mark.getReplacementUndetermined().getArtifactId()).isEqualTo("ivan-while-implementing");
            assertThat(mark.getReplacementUndetermined().getOpen())
                    .singleElement()
                    .satisfies(open -> assertThat(open.getFacet()).isEqualTo("built-in::activity"));
        });
        assertThat(read.getConsidered().get(0).getReplacedBy()).isNull();
        assertThat(read.getConsidered().get(1).getReplacedBy()).satisfies(by -> {
            assertThat(by.getKind().getValue()).isEqualTo("agent_profile");
            assertThat(by.getArtifactId()).isEqualTo("ivan-while-implementing");
        });
    }

    @Test
    void anUnsuitablePinAnswersNoCandidateAndReportsThePinWithItsMark() {
        ConditionMark replaced = new ConditionMark(
                Applicable.INAPPLICABLE,
                List.of(),
                List.of(),
                Optional.of(new ConditionMark.Replacement("agent_profile", "ivan-while-implementing")),
                Optional.empty());
        Considered ivan = new Considered(
                "implementer-ivan", "built-in", Applicable.INAPPLICABLE, Considered.Outcome.INAPPLICABLE);
        ProfileSelectionRead read = dtos.read(new Selection(
                "a-1",
                new Subject.Role("implementer"),
                List.of(),
                List.of(),
                Map.of("implementer-ivan", replaced),
                Optional.of("implementer-ivan"),
                new SelectionAnswer.PinUnsuitable(ivan, List.of(ivan))));

        assertThat(read.getCandidates())
                .as("no suitable allocation under the pin")
                .isEmpty();
        assertThat(read.getTie()).isFalse();
        assertThat(read.getPin()).satisfies(pin -> {
            assertThat(pin.getId()).isEqualTo("implementer-ivan");
            assertThat(pin.getPack()).isEqualTo("built-in");
            assertThat(pin.getApplicability().getOutcome()).isEqualTo(EffectiveApplicability.OutcomeEnum.INAPPLICABLE);
            assertThat(pin.getApplicability().getReplacedBy().getArtifactId()).isEqualTo("ivan-while-implementing");
            assertThat(pin.getLinks().get("effective-artifact").getHref())
                    .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/implementer-ivan");
        });
        assertThat(read.getConsidered())
                .singleElement()
                .satisfies(considered -> assertThat(considered.getSelection())
                        .isEqualTo(ProfileSelectionConsidered.SelectionEnum.INAPPLICABLE));
    }

    @Test
    void aPinThatTookTheRoleIsReportedBesideASuitablePickAndAPinNotConsideredIsNot() {
        Considered ivan =
                new Considered("implementer-ivan", "built-in", Applicable.APPLICABLE, Considered.Outcome.PICKED);
        SelectionAnswer.Matched matched = new SelectionAnswer.Matched(
                List.of(new Pick("implementer-ivan", "built-in", Fit.PRIMARY, Applicable.APPLICABLE)),
                false,
                List.of(ivan));

        ProfileSelectionRead pinned = dtos.read(new Selection(
                "a-1",
                new Subject.Role("implementer"),
                List.of(),
                List.of(),
                Map.of(),
                Optional.of("implementer-ivan"),
                matched));
        ProfileSelectionRead outOfForce = dtos.read(new Selection(
                "a-1",
                new Subject.Role("implementer"),
                List.of(),
                List.of(),
                Map.of(),
                Optional.of("old-ivan"),
                matched));

        assertThat(pinned.getPin().getId()).isEqualTo("implementer-ivan");
        assertThat(pinned.getPin().getApplicability())
                .as("a profile that writes no conditions carries no mark")
                .isNull();
        assertThat(outOfForce.getPin())
                .as("a pin to a profile not considered is not reported")
                .isNull();
    }

    @Test
    void aStepsSelectionIsSelfLinkedToTheStepAndCarriesTheStepsRoleOrNone() {
        ProfileSelectionRead review = dtos.read(new Selection(
                "a-1",
                new Subject.Step("software-dev", "review", Optional.of("reviewer")),
                List.of("language:java"),
                List.of(),
                Map.of(),
                Optional.empty(),
                new SelectionAnswer.Matched(
                        List.of(new Pick("reviewer-renata", "built-in", Fit.PRIMARY, Applicable.APPLICABLE)),
                        false,
                        List.of())));
        ProfileSelectionRead specify = dtos.read(new Selection(
                "a-1",
                new Subject.Step("software-dev", "specify", Optional.empty()),
                List.of(),
                List.of(),
                Map.of(),
                Optional.empty(),
                new SelectionAnswer.Matched(
                        List.of(new Pick("generic-agent", "built-in", Fit.FALLBACK, Applicable.APPLICABLE)),
                        false,
                        List.of())));

        assertThat(review.getRole()).isEqualTo("reviewer");
        assertThat(review.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/mission-types/software-dev/actions/review/profile-selection"
                        + "?env=language:java");
        assertThat(specify.getRole()).as("a step that names no role").isNull();
        assertThat(specify.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/mission-types/software-dev/actions/specify/profile-selection");
    }

    @Test
    void everyFitHasItsWireToken() {
        assertThat(ProfileSelectionDtos.fit(Fit.PRIMARY)).isEqualTo(ProfileSelectionCandidate.FitEnum.PRIMARY);
        assertThat(ProfileSelectionDtos.fit(Fit.ALT)).isEqualTo(ProfileSelectionCandidate.FitEnum.ALT);
        assertThat(ProfileSelectionDtos.fit(Fit.FALLBACK)).isEqualTo(ProfileSelectionCandidate.FitEnum.FALLBACK);
        assertThat(ProfileSelectionCandidate.FitEnum.FALLBACK.getValue()).isEqualTo("fallback");
    }

    @Test
    void anUnmarkedPickHasNoApplicabilityOnTheWireAndAnEmptyEnvironmentIsAnEmptyArray() {
        JsonMapper json = JsonMapper.builder()
                .addModule(new ProfileJson().profileJsonModule())
                .build();

        String none = json.writeValueAsString(dtos.read(
                selection(List.of(), new Pick("generic-agent", "built-in", Fit.FALLBACK, Applicable.APPLICABLE))));

        assertThat(none)
                .contains("\"environment\":[]")
                .contains("\"considered\":[]")
                .contains("\"fit\":\"fallback\"")
                .doesNotContain("applicability");
        assertThat(json.writeValueAsString(dtos.read(new Selection(
                        "a-1",
                        new Subject.Step("software-dev", "specify", Optional.empty()),
                        List.of(),
                        List.of(),
                        Map.of(),
                        Optional.empty(),
                        new SelectionAnswer.Matched(
                                List.of(new Pick("generic-agent", "built-in", Fit.FALLBACK, Applicable.APPLICABLE)),
                                false,
                                List.of())))))
                .as("a step that names no role leaves the role out")
                .doesNotContain("\"role\"");
        Considered ivan =
                new Considered("implementer-ivan", "built-in", Applicable.APPLICABLE, Considered.Outcome.PICKED);
        assertThat(json.writeValueAsString(dtos.read(new Selection(
                        "a-1",
                        new Subject.Role("implementer"),
                        List.of(),
                        List.of(),
                        Map.of(),
                        Optional.of("implementer-ivan"),
                        new SelectionAnswer.Matched(
                                List.of(new Pick("implementer-ivan", "built-in", Fit.PRIMARY, Applicable.APPLICABLE)),
                                false,
                                List.of(ivan))))))
                .as("an unmarked pin is written without applicability")
                .contains("\"pin\":{")
                .doesNotContain("applicability");
    }
}
