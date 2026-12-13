package ai.speckitty.charter.profiles.infra.activations;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.application.RoleFilling;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Specialization;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * The role filling the compose guarantee compares (B2-3), over the profiles slice's own selection: a role an established
 * profile filled changes when a profile in force takes it over, by routing-priority, by depth in an environment where
 * its conditions hold, or by a tie; a profile for another role, a role only the fallback filled, the generic role and a
 * role in conflict are not changes. The candidates of each document are read once for no role and once for every role,
 * and marked once per environment asked. The marks are a stand-in: a condition holds when its facet is stated with a
 * value it names, and is open when the facet is unstated.
 */
class ActivationsRoleFillingTest {

    private static final String PACK = "alpha";

    private final ActivationsRoleFilling filling = new ActivationsRoleFilling();

    private static final String LANGUAGE = "alpha::language";
    private static final String FRAMEWORK = "alpha::framework";

    private static AgentProfile profile(String id, String role, Optional<Integer> priority) {
        return AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(PACK))
                .name("Name of " + id)
                .role(role)
                .routingPriority(priority)
                .purpose("Purpose of " + id)
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                .build();
    }

    private static ProfileCandidates.Candidate root(String id, String role) {
        return new ProfileCandidates.Candidate(profile(id, role, Optional.empty()), PACK, 0, 0, Set.of());
    }

    private static ProfileCandidates.Candidate specialization(String id) {
        return new ProfileCandidates.Candidate(
                profile(id, "reviewer", Optional.empty()), PACK, 0, 1, Set.of("reviewer-ann"));
    }

    private static Applicability.Condition anyOf(String facet, String value) {
        return new Applicability.Condition(facet, Applicability.Mode.ANY_OF, List.of(value));
    }

    private static final ProfileCandidates.Candidate ANN = root("reviewer-ann", "reviewer");
    private static final ProfileCandidates.Candidate MAX =
            new ProfileCandidates.Candidate(profile("reviewer-max", "reviewer", Optional.of(90)), PACK, 0, 0, Set.of());
    private static final ProfileCandidates.Candidate JAVA = specialization("reviewer-java");
    private static final ProfileCandidates.Candidate SPRING = specialization("reviewer-spring");

    /** The conditions of the stand-in closure: reviewer-java asks for java, reviewer-spring for java and spring. */
    private static final Map<String, List<Applicability.Condition>> CONDITIONS = Map.of(
            "reviewer-java", List.of(anyOf(LANGUAGE, "java")),
            "reviewer-spring", List.of(anyOf(LANGUAGE, "java"), anyOf(FRAMEWORK, "spring")));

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

        @Override
        public List<Applicability.Condition> conditions(ProfileCandidates.Candidate candidate) {
            return CONDITIONS.getOrDefault(candidate.id(), List.of());
        }

        @Override
        public Map<String, Applicability> marks(
                List<ProfileCandidates.Candidate> marked, Map<String, ? extends Collection<String>> requested) {
            Map<String, Applicability> marks = new TreeMap<>();
            marked.forEach(candidate -> {
                List<Applicability.Condition> conditions = conditions(candidate);
                if (!conditions.isEmpty()) {
                    marks.put(candidate.id(), new Applicability(outcome(conditions, requested), List.of(), List.of()));
                }
            });
            return marks;
        }

        private static Applicability.Outcome outcome(
                List<Applicability.Condition> conditions, Map<String, ? extends Collection<String>> requested) {
            Applicability.Outcome outcome = Applicability.Outcome.APPLICABLE;
            for (Applicability.Condition condition : conditions) {
                Collection<String> stated = requested.get(condition.facet());
                if (stated == null) {
                    outcome = Applicability.Outcome.UNDETERMINED;
                } else if (condition.values().stream().noneMatch(stated::contains)) {
                    return Applicability.Outcome.INAPPLICABLE;
                }
            }
            return outcome;
        }
    }

    @Test
    void aProfileOfHigherRoutingPriorityTakesTheRoleOver() {
        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, MAX))))
                .containsExactly(new RoleChange("reviewer", "", Set.of("reviewer-ann"), Set.of("reviewer-max")));
    }

    @Test
    void aSpecializationWhoseConditionsHoldInAnEnvironmentTakesTheRoleOverThereOnly() {
        assertThat(filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, JAVA))))
                .containsExactly(new RoleChange(
                        "reviewer", "env alpha::language:java", Set.of("reviewer-ann"), Set.of("reviewer-java")));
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
    void aSpecializationWithConditionsOnTwoFacetsIsJudgedWithBothStated() {
        List<RoleChange> changes = filling.changes(new Reading(List.of(ANN)), new Reading(List.of(ANN, SPRING)));

        assertThat(changes)
                .containsExactly(new RoleChange(
                        "reviewer",
                        "env alpha::framework:spring, alpha::language:java",
                        Set.of("reviewer-ann"),
                        Set.of("reviewer-spring")));
    }

    @Test
    void aSpecializationWhoseConditionsFailFillsNothingThere() {
        Reading before = new Reading(List.of(ANN, JAVA));

        assertThat(filling.changes(before, new Reading(List.of(ANN))))
                .as("reviewer-java filled the role only where java is stated, and its unselect hands it back to ann")
                .containsExactly(new RoleChange(
                        "reviewer", "env alpha::language:java", Set.of("reviewer-java"), Set.of("reviewer-ann")));
    }
}
