package ai.speckitty.charter.profiles.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Performer;
import ai.speckitty.charter.profiles.domain.Specialization;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.SelectionCandidate;
import ai.speckitty.charter.profiles.domain.selection.StatedFact;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link ProfileSelectionService}: the domain's selection over what the port reads, with the live order of the read.
 * The port's refusals come first; a role nothing fills is {@code no_profile_matched}, also against a matching
 * {@code If-None-Match}; only an answer is compared with the tag, so a matching one is a {@code 304}.
 */
class ProfileSelectionServiceTest {

    private static final String TAG = "sha256:" + "c".repeat(64);

    private final List<String> asked = new ArrayList<>();

    private static SelectionCandidate candidate(String id, String role, String pack, int position) {
        AgentProfile profile = AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(pack))
                .name("Name of " + id)
                .purpose("Purpose of " + id)
                .role(role)
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                .build();
        return new SelectionCandidate(profile, pack, position, 0, Applicable.APPLICABLE);
    }

    private SelectionCandidates port(Candidates candidates) {
        return port(candidates, Optional.of("reviewer"));
    }

    /** A port whose every step names the role given, or none. */
    private SelectionCandidates port(Candidates candidates, Optional<String> stepRole) {
        return new SelectionCandidates() {
            @Override
            public Read read(String activationId, String role, List<String> env) {
                asked.add(activationId + "/" + role + "/" + String.join(";", env));
                return readOf(activationId, candidates, env);
            }

            @Override
            public StepRead readForStep(String activationId, String missionType, String action, List<String> env) {
                asked.add(activationId + "/" + missionType + "/" + action + "/" + String.join(";", env));
                return new StepRead(stepRole, readOf(activationId, candidates, env));
            }
        };
    }

    /** What the port reads: the candidates as given, the env echoed and stated as a request fact, no marks. */
    private static SelectionCandidates.Read readOf(String activationId, Candidates candidates, List<String> env) {
        List<StatedFact> environment = env.stream()
                .map(entry -> new StatedFact(
                        "built-in::" + entry.substring(0, entry.indexOf(':')),
                        List.of(entry.substring(entry.indexOf(':') + 1)),
                        "request",
                        "supplement"))
                .toList();
        return new SelectionCandidates.Read(activationId, candidates, env, environment, Map.of(), "sha256:source", TAG);
    }

    /** A port that refuses every read as the activations slice refuses an unknown activation. */
    private static SelectionCandidates refusing() {
        return new SelectionCandidates() {
            @Override
            public Read read(String activationId, String role, List<String> env) {
                throw new CharterRefusal(RefusalCode.ACTIVATION_NOT_FOUND, "no such activation");
            }

            @Override
            public StepRead readForStep(String activationId, String missionType, String action, List<String> env) {
                throw new CharterRefusal(RefusalCode.ACTION_NOT_FOUND, "no such step");
            }
        };
    }

    private static Candidates tie() {
        return Candidates.unpinned(
                List.of(
                        candidate("reviewer-rita", "reviewer", "org-base", 1),
                        candidate("reviewer-renata", "reviewer", "built-in", 0)),
                Optional.of(candidate("generic-agent", "generic", "built-in", 0)));
    }

    @Test
    void theSelectionIsTheDomainsAnswerWithThePortsFingerprintAndTag() {
        ProfileSelectionService service = new ProfileSelectionService(port(tie()));

        ProfileSelectionService.Outcome outcome = service.select("a-1", "reviewer", List.of(), null);

        assertThat(outcome).isInstanceOfSatisfying(ProfileSelectionService.Outcome.Found.class, found -> {
            assertThat(found.etag()).isEqualTo(TAG);
            assertThat(found.sourceFingerprint()).isEqualTo("sha256:source");
            assertThat(found.selection().activationId()).isEqualTo("a-1");
            assertThat(found.selection().subject()).isEqualTo(new ProfileSelectionService.Subject.Role("reviewer"));
            assertThat(found.selection().subject().role()).contains("reviewer");
            assertThat(found.selection().answer().tie()).isTrue();
            assertThat(found.selection().answer().picks())
                    .containsExactly(
                            new Pick("reviewer-renata", "built-in", Fit.PRIMARY, Applicable.APPLICABLE),
                            new Pick("reviewer-rita", "org-base", Fit.PRIMARY, Applicable.APPLICABLE));
        });
        assertThat(asked).containsExactly("a-1/reviewer/");
    }

    @Test
    void aRoleNothingFillsIsTheFallbackAndOperatorIsNoProfileMatchedEvenAgainstAMatchingTag() {
        ProfileSelectionService service = new ProfileSelectionService(port(tie()));

        assertThat(service.select("a-1", "facilitator", List.of(), null))
                .isInstanceOfSatisfying(
                        ProfileSelectionService.Outcome.Found.class,
                        found -> assertThat(found.selection().answer().picks())
                                .containsExactly(
                                        new Pick("generic-agent", "built-in", Fit.FALLBACK, Applicable.APPLICABLE)));
        assertThatThrownBy(() -> service.select("a-1", "operator", List.of(), "*"))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.NO_PROFILE_MATCHED);
                    assertThat(refused.getMessage()).contains("a-1").contains("never falls back");
                });
        ProfileSelectionService unfallen =
                new ProfileSelectionService(port(Candidates.unpinned(List.of(), Optional.empty())));
        assertThatThrownBy(() -> unfallen.select("a-1", "facilitator", List.of(), null))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.NO_PROFILE_MATCHED);
                    assertThat(refused.getMessage()).contains("no fallback profile is in force");
                });
    }

    @Test
    void aRolePinnedToAHumanWithNoHumanLeftNamesThePinNotAMissingFallback() {
        Candidates pinnedToHuman = new Candidates(
                tie().candidates(),
                Optional.of(new Candidates.Pin(AgentProfile.builder()
                        .id(new AgentProfileIdentifier("human-reviewer"))
                        .packId(new PackIdentifier("org-base"))
                        .name("Name of human-reviewer")
                        .purpose("Purpose of human-reviewer")
                        .role("reviewer")
                        .specialization(
                                new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                        .performer(Optional.of(Performer.HUMAN))
                        .build())),
                Set.of(),
                tie().fallback());
        ProfileSelectionService service = new ProfileSelectionService(port(pinnedToHuman));

        assertThatThrownBy(() -> service.select("a-1", "reviewer", List.of(), "*"))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.NO_PROFILE_MATCHED);
                    assertThat(refused.getMessage())
                            .as("the fallback is in force, so the detail names the pin, not a missing fallback")
                            .contains("pinned to the human-performed profile human-reviewer")
                            .contains("never falls back")
                            .doesNotContain("no fallback profile is in force");
                });
    }

    @Test
    void aMatchingIfNoneMatchIs304AndAnotherTagIsTheAnswer() {
        ProfileSelectionService service = new ProfileSelectionService(port(tie()));

        assertThat(service.select("a-1", "reviewer", List.of(), EntityTags.quote(TAG)))
                .isEqualTo(new ProfileSelectionService.Outcome.NotModified(TAG));
        assertThat(service.select("a-1", "reviewer", List.of(), "*"))
                .isEqualTo(new ProfileSelectionService.Outcome.NotModified(TAG));
        assertThat(service.select("a-1", "reviewer", List.of(), "\"sha256:other\""))
                .isInstanceOf(ProfileSelectionService.Outcome.Found.class);
    }

    @Test
    void aStepAnswersTheSelectionOfTheRoleItNamesWithTheStepAsItsSubject() {
        ProfileSelectionService service = new ProfileSelectionService(port(tie(), Optional.of("reviewer")));

        ProfileSelectionService.Outcome outcome =
                service.selectForStep("a-1", "software-dev", "review", List.of("language:java"), null);

        assertThat(outcome).isInstanceOfSatisfying(ProfileSelectionService.Outcome.Found.class, found -> {
            assertThat(found.etag()).isEqualTo(TAG);
            assertThat(found.selection().subject())
                    .isEqualTo(new ProfileSelectionService.Subject.Step(
                            "software-dev", "review", Optional.of("reviewer")));
            assertThat(found.selection().answer().picks())
                    .as("what the role read answers for reviewer")
                    .isEqualTo(
                            ((ProfileSelectionService.Outcome.Found) service.select("a-1", "reviewer", List.of(), null))
                                    .selection()
                                    .answer()
                                    .picks());
        });
        assertThat(asked).startsWith("a-1/software-dev/review/language:java");
        assertThat(((ProfileSelectionService.Outcome.Found) outcome).selection().env())
                .as("the env is kept for the links that repeat the read")
                .containsExactly("language:java");
        assertThat(service.selectForStep("a-1", "software-dev", "review", List.of(), "*"))
                .isEqualTo(new ProfileSelectionService.Outcome.NotModified(TAG));
    }

    @Test
    void aStepThatNamesNoRoleAnswersTheFallbackAndWithNoneIsNoProfileMatchedEvenAgainstAMatchingTag() {
        ProfileSelectionService service = new ProfileSelectionService(port(tie(), Optional.empty()));

        assertThat(service.selectForStep("a-1", "software-dev", "specify", List.of(), null))
                .isInstanceOfSatisfying(ProfileSelectionService.Outcome.Found.class, found -> {
                    assertThat(found.selection().answer().picks())
                            .containsExactly(
                                    new Pick("generic-agent", "built-in", Fit.FALLBACK, Applicable.APPLICABLE));
                    assertThat(found.selection().subject().role()).isEmpty();
                });
        ProfileSelectionService unfallen = new ProfileSelectionService(
                port(Candidates.unpinned(tie().candidates(), Optional.empty()), Optional.empty()));
        assertThatThrownBy(() -> unfallen.selectForStep("a-1", "software-dev", "specify", List.of(), "*"))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.NO_PROFILE_MATCHED);
                    assertThat(refused.getMessage())
                            .contains("software-dev/specify")
                            .contains("names no role")
                            .contains("no fallback profile is in force");
                });
        ProfileSelectionService operator = new ProfileSelectionService(port(tie(), Optional.of("operator")));
        assertThatThrownBy(() -> operator.selectForStep("a-1", "software-dev", "sign-off", List.of(), null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.getMessage())
                                .contains("the role operator of the step software-dev/sign-off")
                                .contains("never falls back"));
    }

    @Test
    void anInapplicableFallbackIsNoProfileMatchedNamingItAndTheMarksReachTheSelection() {
        SelectionCandidate inapplicableFallback = new SelectionCandidate(
                tie().fallback().orElseThrow().profile(), "built-in", 0, 0, Applicable.INAPPLICABLE);
        ProfileSelectionService service = new ProfileSelectionService(
                port(Candidates.unpinned(tie().candidates(), Optional.of(inapplicableFallback))));

        assertThatThrownBy(() -> service.select("a-1", "facilitator", List.of("language:cobol"), "*"))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.NO_PROFILE_MATCHED);
                    assertThat(refused.getMessage())
                            .contains("the fallback profile generic-agent is inapplicable in the stated environment");
                });

        ConditionMark undetermined = new ConditionMark(
                Applicable.UNDETERMINED,
                List.of(),
                List.of(new ConditionMark.Open("built-in::language", "unstated", List.of("java"))));
        ProfileSelectionService marked = new ProfileSelectionService(new SelectionCandidates() {
            @Override
            public Read read(String activationId, String role, List<String> env) {
                return new Read(
                        activationId,
                        tie(),
                        env,
                        List.of(),
                        Map.of("reviewer-renata", undetermined),
                        "sha256:source",
                        TAG);
            }

            @Override
            public StepRead readForStep(String activationId, String missionType, String action, List<String> env) {
                throw new AssertionError("not asked");
            }
        });
        assertThat(marked.select("a-1", "reviewer", List.of(), null))
                .isInstanceOfSatisfying(
                        ProfileSelectionService.Outcome.Found.class,
                        found -> assertThat(found.selection().marks()).containsEntry("reviewer-renata", undetermined));
    }

    @Test
    void thePortsRefusalIsTheAnswer() {
        ProfileSelectionService service = new ProfileSelectionService(refusing());

        assertThatThrownBy(() -> service.select("nope", "reviewer", List.of(), "*"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThatThrownBy(() -> service.selectForStep("a-1", "software-dev", "deploy", List.of(), "*"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND));
        assertThatThrownBy(() -> new ProfileSelectionService(null)).isInstanceOf(NullPointerException.class);
    }
}
