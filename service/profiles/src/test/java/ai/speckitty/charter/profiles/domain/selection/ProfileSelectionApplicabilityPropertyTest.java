package ai.speckitty.charter.profiles.domain.selection;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.Specialization;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * I-1 acceptance criterion I1-6 (specification section 3.1, A2; E1's rulings on pins): over generated candidates, marks,
 * alt-roles, pins and fallbacks, selection
 *
 * <ul>
 *   <li>never answers an inapplicable profile, the pinned one included;
 *   <li>answers an undetermined profile only when no candidate that took the role is applicable;
 *   <li>answers an unsuitable pin exactly when a pinned profile in force takes the role and every candidate that took
 *       it is inapplicable, and then nothing else: no other profile and no fallback (the Architect's ruling on #747);
 *   <li>never answers an inapplicable fallback, and never the fallback while a pinned profile in force takes the role;
 *   <li>lists every profile that took the role as considered, an inapplicable one as {@code inapplicable}.
 * </ul>
 *
 * <p>Seeded {@link Random}, not jqwik (C-008); counters prove the rounds reached every kind of answer, an unsuitable
 * pin among them, so the property is not vacuous.
 */
class ProfileSelectionApplicabilityPropertyTest {

    private static final long SEED = 0xA2_2026_12_12L;
    private static final int ROUNDS = 3_000;
    private static final List<String> ROLES = List.of("implementer", "reviewer");
    private static final Applicable[] MARKS = Applicable.values();

    private final Map<String, Integer> reached = new LinkedHashMap<>();

    @Test
    void selectionNeverAnswersAnInapplicableProfileAndKeepsAnUnsuitablePinAsTheConstraint() {
        Random random = new Random(SEED);
        for (int round = 0; round < ROUNDS; round++) {
            List<SelectionCandidate> generated = candidates(random);
            Optional<SelectionCandidate> fallback = random.nextInt(4) == 0
                    ? Optional.empty()
                    : Optional.of(candidate("fallback", AgentProfile.GENERIC_ROLE, null, 0, 0, mark(random)));
            Candidates candidates = pinned(random, generated, fallback);
            String role = ROLES.get(random.nextInt(ROLES.size()));

            SelectionAnswer answer = ProfileSelection.select(role, candidates);

            List<SelectionCandidate> taking = taking(candidates.candidates(), candidates, role);
            checkConsidered(round, answer, taking);
            countPinOutranked(answer, candidates);
            boolean pinTakes = taking.stream().anyMatch(candidates::isPinned);
            boolean everyInapplicable =
                    taking.stream().allMatch(candidate -> candidate.applicable() == Applicable.INAPPLICABLE);
            assertThat(answer instanceof SelectionAnswer.PinUnsuitable)
                    .as(
                            "round %d: an unsuitable pin exactly when the pin takes the role and all are inapplicable",
                            round)
                    .isEqualTo(pinTakes && everyInapplicable);
            switch (answer) {
                case SelectionAnswer.Matched matched -> checkPicks(round, matched, taking, candidates);
                case SelectionAnswer.PinUnsuitable pin -> {
                    assertThat(candidates.isPinned(taking.stream()
                                    .filter(candidate -> candidate
                                            .profileId()
                                            .equals(pin.pin().profileId()))
                                    .findFirst()
                                    .orElseThrow()))
                            .as("round %d: the unsuitable pin is the pinned profile", round)
                            .isTrue();
                    count("pin unsuitable");
                }
                case SelectionAnswer.NoMatch none -> {
                    assertThat(taking.stream().anyMatch(candidates::isPinned))
                            .as("round %d: a pinned profile in force that takes the role is never dropped", round)
                            .isFalse();
                    count(none.reason().name());
                }
            }
        }
        assertThat(reached)
                .as("the rounds reach every kind of answer")
                .containsKeys(
                        "APPLICABLE",
                        "UNDETERMINED",
                        "pin unsuitable",
                        "fallback",
                        "FALLBACK_INAPPLICABLE",
                        "NO_FALLBACK",
                        "considered inapplicable",
                        "pin outranked");
    }

    private static List<SelectionCandidate> taking(
            List<SelectionCandidate> generated, Candidates candidates, String role) {
        return generated.stream()
                .filter(candidate -> candidates.pin().isEmpty()
                        || candidates.isPinned(candidate)
                        || candidates.isPinnedSpecialization(candidate))
                .filter(candidate -> candidate.profile().roleFit(role).fits())
                .toList();
    }

    private void countPinOutranked(SelectionAnswer answer, Candidates candidates) {
        answer.considered().stream()
                .filter(considered -> candidates
                        .pin()
                        .map(Candidates.Pin::profileId)
                        .filter(considered.profileId()::equals)
                        .isPresent())
                .filter(considered -> considered.outcome() == Considered.Outcome.OUTRANKED)
                .forEach(considered -> count("pin outranked"));
    }

    private void checkConsidered(int round, SelectionAnswer answer, List<SelectionCandidate> taking) {
        assertThat(answer.considered())
                .as("round %d: every profile that took the role is considered", round)
                .extracting(Considered::profileId)
                .containsExactlyInAnyOrderElementsOf(
                        taking.stream().map(SelectionCandidate::profileId).toList());
        for (Considered considered : answer.considered()) {
            assertThat(considered.outcome() == Considered.Outcome.INAPPLICABLE)
                    .as("round %d: %s is set aside as inapplicable exactly when it is", round, considered.profileId())
                    .isEqualTo(considered.applicable() == Applicable.INAPPLICABLE);
            if (considered.outcome() == Considered.Outcome.INAPPLICABLE) {
                count("considered inapplicable");
            }
        }
    }

    private void checkPicks(
            int round, SelectionAnswer.Matched matched, List<SelectionCandidate> taking, Candidates candidates) {
        boolean anyApplicable = taking.stream().anyMatch(candidate -> candidate.applicable() == Applicable.APPLICABLE);
        for (Pick pick : matched.picks()) {
            assertThat(pick.applicable())
                    .as("round %d: %s is inapplicable but answered", round, pick.profileId())
                    .isNotEqualTo(Applicable.INAPPLICABLE);
            if (pick.fit() == Fit.FALLBACK) {
                assertThat(pick.applicable()).isNotEqualTo(Applicable.INAPPLICABLE);
                assertThat(taking.stream().anyMatch(candidates::isPinned))
                        .as("round %d: never the fallback while a pinned profile in force takes the role", round)
                        .isFalse();
                count("fallback");
                continue;
            }
            if (pick.applicable() == Applicable.UNDETERMINED) {
                assertThat(anyApplicable)
                        .as("round %d: %s is undetermined while an applicable one was left", round, pick.profileId())
                        .isFalse();
                count("UNDETERMINED");
            } else {
                count("APPLICABLE");
            }
        }
    }

    private void count(String key) {
        reached.merge(key, 1, Integer::sum);
    }

    private static Applicable mark(Random random) {
        return MARKS[random.nextInt(MARKS.length)];
    }

    // One to six agent candidates across two roles, some taking the other role as an alt-role, at random depths, marks
    // and closure positions.
    private static List<SelectionCandidate> candidates(Random random) {
        int count = 1 + random.nextInt(6);
        List<SelectionCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String role = ROLES.get(random.nextInt(ROLES.size()));
            String alt = random.nextInt(3) == 0 ? ROLES.get(1 - ROLES.indexOf(role)) : null;
            candidates.add(candidate("p" + i, role, alt, random.nextInt(3), random.nextInt(3), mark(random)));
        }
        return candidates;
    }

    // Half the rounds pin one candidate, with every deeper candidate as its specializations (role fit filters them
    // later); a tenth pin a profile out of force, which narrows to the same specializations.
    private static Candidates pinned(
            Random random, List<SelectionCandidate> generated, Optional<SelectionCandidate> fallback) {
        if (random.nextBoolean()) {
            return Candidates.unpinned(generated, fallback);
        }
        SelectionCandidate pin = generated.get(random.nextInt(generated.size()));
        Set<String> specializations = generated.stream()
                .filter(candidate -> candidate.depth() > pin.depth())
                .map(SelectionCandidate::profileId)
                .collect(Collectors.toSet());
        List<SelectionCandidate> inForce = random.nextInt(5) == 0
                ? generated.stream().filter(candidate -> !candidate.equals(pin)).toList()
                : generated;
        return new Candidates(inForce, Optional.of(new Candidates.Pin(pin.profile())), specializations, fallback);
    }

    private static SelectionCandidate candidate(
            String id, String role, String alt, int depth, int position, Applicable mark) {
        AgentProfile.Builder profile = AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier("p"))
                .name("Name of " + id)
                .purpose("Purpose of " + id)
                .role(role)
                .routingPriority(Optional.of(40 + 10 * (id.hashCode() & 1)))
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()));
        if (alt != null) {
            profile.altRole(alt);
        }
        return new SelectionCandidate(profile.build(), "p", position, depth, mark);
    }
}
