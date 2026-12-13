package ai.speckitty.charter.profiles.infra.activations;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.application.RoleFilling;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Specialization;
import ai.speckitty.charter.profiles.domain.SpecializationContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * The role filling the compose guarantee compares (B2-3), over the profiles slice's own selection: a role an established
 * profile filled changes when a profile in force takes it over, by routing-priority, by depth in a context it declares,
 * or by a tie; a profile for another role, a role only the fallback filled, the generic role and a role in conflict are
 * not changes. The candidates of each document are read once for no role and once for every role.
 */
class ActivationsRoleFillingTest {

    private static final String PACK = "alpha";

    private final ActivationsRoleFilling filling = new ActivationsRoleFilling();

    private static AgentProfile profile(String id, String role, Optional<Integer> priority, List<String> languages) {
        return profile(id, role, priority, languages, List.of());
    }

    private static AgentProfile profile(
            String id, String role, Optional<Integer> priority, List<String> languages, List<String> frameworks) {
        return AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(PACK))
                .name("Name of " + id)
                .role(role)
                .routingPriority(priority)
                .purpose("Purpose of " + id)
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                .specializationContext(
                        new SpecializationContext(languages, frameworks, List.of(), List.of(), List.of(), List.of()))
                .build();
    }

    private static ProfileCandidates.Candidate root(String id, String role) {
        return new ProfileCandidates.Candidate(profile(id, role, Optional.empty(), List.of()), PACK, 0, 0, Set.of());
    }

    private static final ProfileCandidates.Candidate ANN = root("reviewer-ann", "reviewer");
    private static final ProfileCandidates.Candidate MAX = new ProfileCandidates.Candidate(
            profile("reviewer-max", "reviewer", Optional.of(90), List.of()), PACK, 0, 0, Set.of());
    private static final ProfileCandidates.Candidate JAVA = new ProfileCandidates.Candidate(
            profile("reviewer-java", "reviewer", Optional.empty(), List.of("java")),
            PACK,
            0,
            1,
            Set.of("reviewer-ann"));

    /** A document's reader whose candidates every role shares, with the pin each role is given; it records the asks. */
    private static final class Reading implements RoleFilling.Reader {

        private final List<ProfileCandidates.Candidate> candidates;
        private final ProfileCandidates.Fallback fallback;
        private final Map<String, ProfileCandidates.Pin> pins;
        private final List<Set<String>> asked = new ArrayList<>();

        Reading(List<ProfileCandidates.Candidate> candidates) {
            this(candidates, new ProfileCandidates.Fallback.None(), Map.of());
        }

        Reading(
                List<ProfileCandidates.Candidate> candidates,
                ProfileCandidates.Fallback fallback,
                Map<String, ProfileCandidates.Pin> pins) {
            this.candidates = candidates;
            this.fallback = fallback;
            this.pins = pins;
        }

        @Override
        public ProfileCandidates any() {
            return new ProfileCandidates(candidates, new ProfileCandidates.Pin.None(), fallback);
        }

        @Override
        public Map<String, ProfileCandidates> roles(Set<String> roles) {
            asked.add(Set.copyOf(roles));
            Map<String, ProfileCandidates> read = new TreeMap<>();
            roles.forEach(role -> read.put(
                    role,
                    new ProfileCandidates(
                            candidates, pins.getOrDefault(role, new ProfileCandidates.Pin.None()), fallback)));
            return read;
        }
    }

    @Test
    void aProfileOfHigherRoutingPriorityTakesTheRoleOver() {
        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, MAX))))
                .containsExactly(new RoleChange("reviewer", "", Set.of("reviewer-ann"), Set.of("reviewer-max")));
    }

    @Test
    void aSpecializationThatDeclaresALanguageTakesTheRoleOverInThatLanguageOnly() {
        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, JAVA))))
                .containsExactly(
                        new RoleChange("reviewer", "language java", Set.of("reviewer-ann"), Set.of("reviewer-java")));
    }

    @Test
    void aTieIsAChange() {
        ProfileCandidates.Candidate bea = root("reviewer-bea", "reviewer");

        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, bea))))
                .containsExactly(
                        new RoleChange("reviewer", "", Set.of("reviewer-ann"), Set.of("reviewer-ann", "reviewer-bea")));
    }

    @Test
    void aProfileForAnotherRoleChangesNothing() {
        assertThat(filling.changes(
                        new Reading(List.of(ANN)), new Reading(List.of(ANN, root("implementer-ivan", "implementer")))))
                .isEmpty();
    }

    @Test
    void aRoleOnlyTheFallbackFilledIsNoEstablishedChoice() {
        ProfileCandidates.Candidate generic = root("generic-agent", AgentProfile.GENERIC_ROLE);
        ProfileCandidates.Fallback fallback = new ProfileCandidates.Fallback.Held(generic, PACK);
        Reading before = new Reading(List.of(generic), fallback, Map.of());

        assertThat(filling.changes(before, new Reading(List.of(generic, MAX), fallback, Map.of())))
                .isEmpty();
        assertThat(before.asked)
                .as("the generic role is the fallback's and is never asked")
                .containsExactly(Set.of("reviewer"));
    }

    @Test
    void aRoleWhosePinIsInConflictIsNotJudged() {
        Map<String, ProfileCandidates.Pin> conflict =
                Map.of("reviewer", new ProfileCandidates.Pin.Conflict(List.of("alpha", "beta")));

        assertThat(filling.changes(
                        new Reading(List.of(ANN)),
                        new Reading(List.of(ANN, MAX), new ProfileCandidates.Fallback.None(), conflict)))
                .isEmpty();
    }

    @Test
    void aRoleWhosePinIsOverriddenIsNotJudged() {
        Map<String, ProfileCandidates.Pin> overridden =
                Map.of("reviewer", new ProfileCandidates.Pin.Overridden("human-reviewer", "alpha", "beta"));

        assertThat(filling.changes(
                        new Reading(List.of(ANN)),
                        new Reading(List.of(ANN, MAX), new ProfileCandidates.Fallback.None(), overridden)))
                .isEmpty();
    }

    @Test
    void aRoleWhoseFallbackIsInConflictIsNotJudged() {
        ProfileCandidates.Fallback conflict = new ProfileCandidates.Fallback.Conflict(List.of("alpha", "beta"));

        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, MAX), conflict, Map.of())))
                .isEmpty();
    }

    @Test
    void eachDocumentIsReadOnceForEveryRole() {
        Reading before = new Reading(List.of(ANN));
        Reading after = new Reading(List.of(ANN, MAX, JAVA, root("implementer-ivan", "implementer")));

        filling.changes(before, after);

        assertThat(before.asked).containsExactly(Set.of("implementer", "reviewer"));
        assertThat(after.asked).containsExactly(Set.of("implementer", "reviewer"));
    }

    @Test
    void aSpecializationThatDeclaresALanguageAndAFrameworkIsJudgedWithBothAsked() {
        ProfileCandidates.Candidate spring = new ProfileCandidates.Candidate(
                profile("reviewer-spring", "reviewer", Optional.empty(), List.of("java"), List.of("spring")),
                PACK,
                0,
                1,
                Set.of("reviewer-ann"));

        List<RoleChange> changes = filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, spring)));

        assertThat(changes)
                .contains(new RoleChange(
                        "reviewer",
                        "language java, framework spring",
                        Set.of("reviewer-ann"),
                        Set.of("reviewer-spring")))
                .noneMatch(change -> change.context().isEmpty());
    }
}
