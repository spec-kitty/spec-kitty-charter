package ai.speckitty.charter.profiles.infra.activations;

import static ai.speckitty.charter.profiles.application.ProfileFixtures.leanProfile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.profiles.application.SelectionCandidates;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.SelectionCandidate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The selection adapter over the activations slice: each candidate keeps the pack that holds its winner (an org-base or
 * a project profile is never given another pack), its closure position and depth; the pin carries the pinned profile's
 * in-force specializations; the fallback is the held profile; the service's refusals pass unchanged, and a conflict the
 * service answered instead of refusing is a fault.
 */
class ActivationsSelectionCandidatesTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private static final List<String> JAVA = List.of("language:java");

    private final EffectiveReadService service = mock(EffectiveReadService.class);
    private final ActivationsSelectionCandidates adapter = new ActivationsSelectionCandidates(service);

    private static ProfileCandidates.Candidate candidate(String id, String pack, int position, String... ancestors) {
        return new ProfileCandidates.Candidate(
                leanProfile(pack, id), pack, position, ancestors.length, Set.of(ancestors));
    }

    private static EffectiveReadService.SelectionRead read(ProfileCandidates candidates) {
        return read(candidates, Map.of());
    }

    private static EffectiveReadService.SelectionRead read(
            ProfileCandidates candidates, Map<String, Applicability> marks) {
        StoredActivation stored = StoredActivation.of(
                ID,
                ActivationDocument.builder()
                        .packs(List.of(PackRef.of(new PackIdentifier("project"))))
                        .build()
                        .document());
        return new EffectiveReadService.SelectionRead(
                stored,
                "sha256:source",
                "sha256:closure",
                Optional.of("implementer"),
                candidates,
                StatedEnvironment.NONE,
                marks,
                "sha256:" + "a".repeat(64));
    }

    @Test
    void aStepsReadIsTheActivationsStepSelectionWithTheRoleItNames() {
        when(service.stepProfileSelection(
                        eq(ID),
                        eq(new EffectiveTag.StepSelectionQuery("software-dev", "implement")),
                        eq(EnvironmentLens.of(JAVA, Set.of()))))
                .thenReturn(read(new ProfileCandidates(
                        List.of(candidate("implementer-ivan", "built-in", 0)),
                        new ProfileCandidates.Pin.None(),
                        new ProfileCandidates.Fallback.None())));

        SelectionCandidates.StepRead read =
                new ActivationsSelectionCandidates(service).readForStep(ID.value(), "software-dev", "implement", JAVA);

        assertThat(read.role()).contains("implementer");
        assertThat(read.read().activationId()).isEqualTo(ID.value());
        assertThat(read.read().candidates().candidates())
                .extracting(SelectionCandidate::profileId)
                .containsExactly("implementer-ivan");
        assertThat(read.read().etag()).isEqualTo("sha256:" + "a".repeat(64));
    }

    @Test
    void eachCandidateKeepsTheRealPackThatHoldsItWithItsPositionAndDepth() {
        when(service.profileSelection(
                        eq(ID),
                        eq(new EffectiveTag.SelectionQuery("implementer")),
                        eq(EnvironmentLens.of(JAVA, Set.of()))))
                .thenReturn(read(new ProfileCandidates(
                        List.of(
                                candidate("implementer-ivan", "built-in", 0),
                                candidate("reviewer-rita", "org-base", 1),
                                candidate("project-reviewer", "project", 2)),
                        new ProfileCandidates.Pin.None(),
                        new ProfileCandidates.Fallback.Held(candidate("generic-agent", "built-in", 0), "project"))));

        SelectionCandidates.Read read = adapter.read("a-1", "implementer", JAVA);

        assertThat(read.activationId()).isEqualTo("a-1");
        assertThat(read.sourceFingerprint()).isEqualTo("sha256:source");
        assertThat(read.etag()).isEqualTo("sha256:" + "a".repeat(64));
        Candidates candidates = read.candidates();
        assertThat(candidates.candidates())
                .extracting(
                        SelectionCandidate::profileId, SelectionCandidate::pack, SelectionCandidate::closurePosition)
                .containsExactly(
                        tuple("implementer-ivan", "built-in", 0),
                        tuple("reviewer-rita", "org-base", 1),
                        tuple("project-reviewer", "project", 2));
        assertThat(candidates.pin()).isEmpty();
        assertThat(candidates.pinnedSpecializationIds()).isEmpty();
        assertThat(candidates.fallback()).hasValueSatisfying(fallback -> {
            assertThat(fallback.profileId()).isEqualTo("generic-agent");
            assertThat(fallback.pack())
                    .as("the pack that holds the fallback, not the declaring one")
                    .isEqualTo("built-in");
        });
    }

    @Test
    void eachMarkReachesItsCandidateAndTheFallbackInTheProfilesOwnWordsAndAnUnmarkedOneIsApplicable() {
        Applicability.Condition java =
                new Applicability.Condition("built-in::language", Applicability.Mode.ANY_OF, List.of("java"));
        Applicability inapplicable = new Applicability(
                Applicability.Outcome.INAPPLICABLE,
                List.of(new Applicability.Failed(
                        "built-in::language",
                        java,
                        new java.util.TreeSet<>(Set.of("python")),
                        StatedEnvironment.Origin.REQUEST)),
                List.of());
        Applicability undetermined = new Applicability(
                Applicability.Outcome.UNDETERMINED,
                List.of(),
                List.of(new Applicability.Open(
                        "built-in::language", Applicability.Reason.UNSTATED, List.of("java", "python"))));
        when(service.profileSelection(any(), any(), any()))
                .thenReturn(read(
                        new ProfileCandidates(
                                List.of(
                                        candidate("implementer-ivan", "built-in", 0),
                                        candidate("java-jenny", "built-in", 0, "implementer-ivan")),
                                new ProfileCandidates.Pin.None(),
                                new ProfileCandidates.Fallback.Held(
                                        candidate("generic-agent", "built-in", 0), "built-in")),
                        Map.of("java-jenny", inapplicable, "generic-agent", undetermined)));

        SelectionCandidates.Read read = adapter.read("a-1", "implementer", List.of("language:python"));

        assertThat(read.candidates().candidates())
                .extracting(SelectionCandidate::profileId, SelectionCandidate::applicable)
                .containsExactly(
                        tuple("implementer-ivan", Applicable.APPLICABLE), tuple("java-jenny", Applicable.INAPPLICABLE));
        assertThat(read.candidates().fallback())
                .hasValueSatisfying(
                        fallback -> assertThat(fallback.applicable()).isEqualTo(Applicable.UNDETERMINED));
        assertThat(read.marks().get("java-jenny"))
                .isEqualTo(new ConditionMark(
                        Applicable.INAPPLICABLE,
                        List.of(new ConditionMark.Failed(
                                "built-in::language", "any_of", List.of("java"), List.of("python"), "request")),
                        List.of()));
        assertThat(read.marks().get("generic-agent").open())
                .containsExactly(new ConditionMark.Open("built-in::language", "unstated", List.of("java", "python")));
        assertThat(read.env()).as("the env as the links repeat it").containsExactly("language:python");
    }

    @Test
    void aMarkAConditionalOverriderDecidesCarriesItsOverriderInTheProfilesOwnWords() {
        ArtifactRef overrider = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "ivan-while-implementing");
        Applicability.Open open =
                new Applicability.Open("built-in::activity", Applicability.Reason.UNSTATED, List.of("implementation"));

        ConditionMark replaced = ActivationsSelectionCandidates.mark(new Applicability(
                Applicability.Outcome.INAPPLICABLE, List.of(), List.of(), Optional.of(overrider), Optional.empty()));
        ConditionMark pending = ActivationsSelectionCandidates.mark(new Applicability(
                Applicability.Outcome.UNDETERMINED,
                List.of(),
                List.of(),
                Optional.empty(),
                Optional.of(new Applicability.PendingReplacement(overrider, List.of(open)))));

        assertThat(replaced.outcome()).isEqualTo(Applicable.INAPPLICABLE);
        assertThat(replaced.replacedBy())
                .contains(new ConditionMark.Replacement("agent_profile", "ivan-while-implementing"));
        assertThat(replaced.replacementUndetermined()).isEmpty();
        assertThat(pending.replacedBy()).isEmpty();
        assertThat(pending.replacementUndetermined())
                .contains(new ConditionMark.PendingReplacement(
                        new ConditionMark.Replacement("agent_profile", "ivan-while-implementing"),
                        List.of(new ConditionMark.Open("built-in::activity", "unstated", List.of("implementation")))));
    }

    @Test
    void aPinCarriesThePinnedProfileAndItsInForceSpecializations() {
        ProfileCandidates.Candidate ivan = candidate("implementer-ivan", "built-in", 0);
        when(service.profileSelection(any(), any(), any()))
                .thenReturn(read(new ProfileCandidates(
                        List.of(
                                ivan,
                                candidate("java-jenny", "built-in", 0, "implementer-ivan"),
                                candidate("project-reviewer", "project", 2)),
                        new ProfileCandidates.Pin.Pinned("implementer-ivan", "project", ivan.profile()),
                        new ProfileCandidates.Fallback.None())));

        Candidates candidates = adapter.read("a-1", "implementer", JAVA).candidates();

        assertThat(candidates.pin())
                .as("the pinned profile itself travels with the pin, for selection to read its performer")
                .contains(new Candidates.Pin((AgentProfile) ivan.profile()));
        assertThat(candidates.pinnedSpecializationIds()).containsExactly("java-jenny");
        assertThat(candidates.candidates())
                .filteredOn(candidate -> candidate.profileId().equals("java-jenny"))
                .singleElement()
                .satisfies(jenny -> assertThat(jenny.depth()).isEqualTo(1));
        assertThat(candidates.fallback()).isEmpty();
    }

    @Test
    void aConflictTheServiceAnsweredIsAFault() {
        when(service.profileSelection(any(), any(), any()))
                .thenReturn(read(new ProfileCandidates(
                        List.of(),
                        new ProfileCandidates.Pin.Conflict(List.of("a", "b")),
                        new ProfileCandidates.Fallback.None())))
                .thenReturn(read(new ProfileCandidates(
                        List.of(),
                        new ProfileCandidates.Pin.None(),
                        new ProfileCandidates.Fallback.Conflict(List.of("a", "b")))));

        assertThatThrownBy(() -> adapter.read("a-1", "implementer", JAVA))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("role pin");
        assertThatThrownBy(() -> adapter.read("a-1", "implementer", JAVA))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("fallback");
    }

    @Test
    void theServicesRefusalPassesUnchanged() {
        when(service.profileSelection(any(), any(), any()))
                .thenThrow(new CharterRefusal(RefusalCode.ROLE_PIN_CONFLICT, "pinned differently"));

        assertThatThrownBy(() -> adapter.read("a-1", "reviewer", List.of()))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ROLE_PIN_CONFLICT));
    }
}
