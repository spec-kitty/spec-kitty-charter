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
 * I-1 acceptance criterion I1-6 (specification section 3.1, A2; E1's ruling on pins): over generated candidates, marks,
 * pins and fallbacks, selection never answers an inapplicable profile but a pinned one, never answers an undetermined
 * profile while an applicable one that took the role is left, never answers an inapplicable fallback, and lists every
 * profile that took the role as considered, the inapplicable ones included. Seeded {@link Random}, not jqwik (C-008);
 * counters prove the rounds reached every kind of answer, so the property is not vacuous.
 */
class ProfileSelectionApplicabilityPropertyTest {

    private static final long SEED = 0xA2_2026_12_12L;
    private static final int ROUNDS = 2_000;
    private static final List<String> ROLES = List.of("implementer", "reviewer");
    private static final Applicable[] MARKS = Applicable.values();

    private final Map<String, Integer> reached = new LinkedHashMap<>();

    @Test
    void selectionNeverAnswersAnInapplicableProfileButThePinnedOneAndListsEveryCandidate() {
        Random random = new Random(SEED);
        for (int round = 0; round < ROUNDS; round++) {
            List<SelectionCandidate> generated = candidates(random);
            Optional<SelectionCandidate> fallback = random.nextInt(4) == 0
                    ? Optional.empty()
                    : Optional.of(candidate("fallback", AgentProfile.GENERIC_ROLE, 0, 0, mark(random)));
            Candidates candidates = pinned(random, generated, fallback);
            String role = ROLES.get(random.nextInt(ROLES.size()));

            SelectionAnswer answer = ProfileSelection.select(role, candidates);

            List<SelectionCandidate> taking = generated.stream()
                    .filter(candidate -> candidates.pin().isEmpty()
                            || candidates.isPinned(candidate)
                            || candidates.isPinnedSpecialization(candidate))
                    .filter(candidate -> candidate.profile().roleFit(role).fits())
                    .toList();
            assertThat(answer.considered())
                    .as("round %d: every profile that took the role is considered", round)
                    .extracting(Considered::profileId)
                    .containsExactlyInAnyOrderElementsOf(
                            taking.stream().map(SelectionCandidate::profileId).toList());
            if (answer instanceof SelectionAnswer.Matched matched) {
                for (Pick pick : matched.picks()) {
                    boolean pinned = candidates
                            .pin()
                            .map(Candidates.Pin::profileId)
                            .filter(pick.profileId()::equals)
                            .isPresent();
                    assertThat(pick.applicable() != Applicable.INAPPLICABLE || pinned)
                            .as("round %d: %s is inapplicable and not pinned", round, pick.profileId())
                            .isTrue();
                    boolean anApplicableOneWasLeft =
                            taking.stream().anyMatch(candidate -> candidate.applicable() == Applicable.APPLICABLE);
                    if (pick.fit() != Fit.FALLBACK && !pinned && anApplicableOneWasLeft) {
                        assertThat(pick.applicable())
                                .as("round %d: an applicable profile was left", round)
                                .isEqualTo(Applicable.APPLICABLE);
                    }
                    count(
                            pick.fit() == Fit.FALLBACK
                                    ? "fallback"
                                    : pinned ? "pinned" : pick.applicable().name());
                }
            } else {
                SelectionAnswer.NoMatch none = (SelectionAnswer.NoMatch) answer;
                count(none.reason().name());
            }
            answer.considered().stream()
                    .filter(considered -> considered.outcome() == Considered.Outcome.INAPPLICABLE)
                    .forEach(considered -> count("considered inapplicable"));
        }
        assertThat(reached)
                .as("the rounds reach every kind of answer")
                .containsKeys(
                        "APPLICABLE",
                        "UNDETERMINED",
                        "pinned",
                        "fallback",
                        "FALLBACK_INAPPLICABLE",
                        "NO_FALLBACK",
                        "considered inapplicable");
    }

    private void count(String key) {
        reached.merge(key, 1, Integer::sum);
    }

    private static Applicable mark(Random random) {
        return MARKS[random.nextInt(MARKS.length)];
    }

    // One to six agent candidates across two roles, at random depths, priorities and closure positions.
    private static List<SelectionCandidate> candidates(Random random) {
        int count = 1 + random.nextInt(6);
        List<SelectionCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            candidates.add(candidate(
                    "p" + i,
                    ROLES.get(random.nextInt(ROLES.size())),
                    random.nextInt(3),
                    random.nextInt(3),
                    mark(random)));
        }
        return candidates;
    }

    // Half the rounds pin one candidate's role to it, with every deeper candidate of its role as its specializations.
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
        return new Candidates(generated, Optional.of(new Candidates.Pin(pin.profile())), specializations, fallback);
    }

    private static SelectionCandidate candidate(String id, String role, int depth, int position, Applicable mark) {
        AgentProfile profile = AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier("p"))
                .name("Name of " + id)
                .purpose("Purpose of " + id)
                .role(role)
                .routingPriority(Optional.of(40 + 10 * (id.hashCode() & 1)))
                .specialization(new Specialization("Focus", Optional.empty(), Optional.empty(), Optional.empty()))
                .build();
        return new SelectionCandidate(profile, "p", position, depth, mark);
    }
}
