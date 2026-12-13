package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.InForceResolution.Edges;
import ai.speckitty.charter.packs.domain.InForceStates.ArtifactState;
import ai.speckitty.charter.packs.domain.InForceStates.Reason;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * I1-7 at adoption (I-1 spec §3.2, L22): for seeded random closures, requests and overrides edges, each overrider at
 * random a replacement (no conditions) or a conditional specialisation (conditions), an overrider without conditions in
 * force hides every {@code open} target of its edges, and the edges of the overriders with conditions never change the
 * in-force set: the states are those of the same closure without those edges, and each {@code open} target in force of
 * such an overrider in force is {@code conditionally_overridden}, naming it. Adoption takes no environment at all (D4),
 * so the in-force set is the same for every environment, except that a replacement that hides a conditional overrider
 * takes over its edges (the oracle adds them as replacing edges); {@code EnvironmentMarkingPropertyTest} proves the read half.
 * A plain seeded {@link Random} (C-008); the counters prove each shape was reached.
 */
class ConditionalOverridesPropertyTest {

    private static final long SEED = 0x22_2026_12_12L;
    private static final int CASES = 2_000;
    private static final int MIN_SHAPE = 100;
    private static final List<NodeKind> KINDS = List.of(NodeKind.STYLEGUIDE, NodeKind.TACTIC, NodeKind.DIRECTIVE);

    private final Map<String, Integer> reached = new TreeMap<>();

    @Test
    void aReplacementHidesItsTargetAndAConditionalSpecialisationNeverChangesTheInForceSet() {
        Random random = new Random(SEED);
        for (int n = 0; n < CASES; n++) {
            check(n, random);
        }
        assertThat(reached)
                .as("every shape is reached: %s", reached)
                .allSatisfy((shape, count) -> assertThat(count).as(shape).isGreaterThanOrEqualTo(MIN_SHAPE))
                .containsKeys(
                        "hidden", "conditionallyOverridden", "requiredKeptByAConditional", "replacementOutOfForce");
    }

    private void check(int n, Random random) {
        List<Urn> urns = urnsOf(random);
        MergedClosure closure = closureOf(random, urns);
        Map<Urn, Set<Urn>> replacing = new LinkedHashMap<>();
        Map<Urn, Set<Urn>> conditional = new LinkedHashMap<>();
        edges(random, urns, replacing, conditional);
        InForceRequest request = request(random, urns);
        String what = "case " + n + ": replacing " + replacing + ", conditional " + conditional + ", " + request;

        InForceStates with =
                InForceResolution.resolve(closure, new Edges(replacing, conditional, Map.of(), Map.of()), request);
        InForceStates without = InForceResolution.resolve(
                closure, new Edges(takenOver(closure, replacing, conditional), Map.of(), Map.of(), Map.of()), request);

        with.states()
                .forEach((urn, state) -> unchanged(urn, state, without.states().get(urn), what));
        replacing.forEach((overrider, targets) -> replaced(closure, with, overrider, targets, what));
        conditional.forEach((overrider, targets) -> specialised(closure, with, overrider, targets, what));
    }

    /**
     * The replacing edges, plus those a replacement takes over: whatever an {@code open} conditional overrider overrides, an
     * {@code open} target, is overridden by every artifact whose replacing edges reach that overrider, to a fixed point.
     */
    private static Map<Urn, Set<Urn>> takenOver(
            MergedClosure closure, Map<Urn, Set<Urn>> replacing, Map<Urn, Set<Urn>> conditional) {
        Map<Urn, Set<Urn>> edges = new LinkedHashMap<>();
        replacing.forEach((source, targets) -> edges.put(source, new LinkedHashSet<>(targets)));
        boolean grew = true;
        while (grew) {
            grew = false;
            for (Map.Entry<Urn, Set<Urn>> entry : conditional.entrySet()) {
                if (!open(closure, entry.getKey())) {
                    continue;
                }
                Set<Urn> taken = new LinkedHashSet<>(entry.getValue());
                taken.removeIf(target -> !open(closure, target));
                for (Map.Entry<Urn, Set<Urn>> replacer : edges.entrySet()) {
                    if (replacer.getValue().contains(entry.getKey())) {
                        grew |= replacer.getValue().addAll(taken);
                    }
                }
            }
        }
        return edges;
    }

    /**
     * The edges of the specialisations change nothing but the reason and the overriders of their targets: every other
     * artifact keeps its whole state, and a target keeps its state, floor, satisfiers and bucket.
     */
    private void unchanged(Urn urn, ArtifactState with, ArtifactState without, String what) {
        if (with.reason() != Reason.CONDITIONALLY_OVERRIDDEN) {
            assertThat(with).as(what + ": " + urn + " is untouched").isEqualTo(without);
            return;
        }
        assertThat(with.state()).as(what + ": the state of " + urn).isEqualTo(without.state());
        assertThat(with.required()).as(what + ": the floor of " + urn).isEqualTo(without.required());
        assertThat(with.satisfiedBy()).as(what + ": the satisfiers of " + urn).isEqualTo(without.satisfiedBy());
        assertThat(with.bucket()).as(what + ": the bucket of " + urn).isEqualTo(without.bucket());
        assertThat(without.overriddenBy())
                .as(what + ": " + urn + " without the edges")
                .isEmpty();
    }

    private void replaced(MergedClosure closure, InForceStates states, Urn overrider, Set<Urn> targets, String what) {
        if (!active(states, overrider)) {
            if (targets.stream().anyMatch(target -> open(closure, target))) {
                reached.merge("replacementOutOfForce", 1, Integer::sum);
            }
            return;
        }
        targets.stream().filter(target -> open(closure, target)).forEach(target -> {
            assertThat(active(states, target))
                    .as(what + ": " + overrider + " hides " + target)
                    .isFalse();
            reached.merge("hidden", 1, Integer::sum);
        });
    }

    private void specialised(
            MergedClosure closure, InForceStates states, Urn overrider, Set<Urn> targets, String what) {
        if (!active(states, overrider)) {
            return;
        }
        for (Urn target : targets) {
            if (!open(closure, target) || !active(states, target)) {
                continue;
            }
            ArtifactState state = states.states().get(target);
            assertThat(state.reason()).as(what + ": " + target).isEqualTo(Reason.CONDITIONALLY_OVERRIDDEN);
            assertThat(state.overriddenBy()).as(what + ": " + target).contains(overrider);
            reached.merge("conditionallyOverridden", 1, Integer::sum);
            if (state.required()) {
                reached.merge("requiredKeptByAConditional", 1, Integer::sum);
            }
        }
    }

    private static boolean active(InForceStates states, Urn urn) {
        return states.stateOf(urn).filter(ArtifactState::active).isPresent();
    }

    private static boolean open(MergedClosure closure, Urn urn) {
        return closure.winners().get(urn).policy().level() == MutabilityLevel.OPEN;
    }

    private static List<Urn> urnsOf(Random random) {
        List<Urn> urns = new ArrayList<>();
        int size = 3 + random.nextInt(8);
        for (int i = 0; i < size; i++) {
            urns.add(new Urn(KINDS.get(random.nextInt(KINDS.size())), "a" + i));
        }
        return urns;
    }

    private static MergedClosure closureOf(Random random, List<Urn> urns) {
        Map<Urn, MergedClosure.Winner> winners = new LinkedHashMap<>();
        Map<Urn, List<String>> required = new LinkedHashMap<>();
        for (Urn urn : urns) {
            int roll = random.nextInt(10);
            MutabilityLevel level =
                    roll == 0 ? MutabilityLevel.LOCKED : roll == 1 ? MutabilityLevel.EXTENDABLE : MutabilityLevel.OPEN;
            PerPackPolicy.Level policy = level == MutabilityLevel.OPEN
                    ? PerPackPolicy.Level.OPEN
                    : new PerPackPolicy.Level(level, Optional.of(FixtureUlids.ulid("pack")));
            winners.put(
                    urn,
                    new MergedClosure.Winner(
                            urn, new PackIdentifier("pack"), FixtureUlids.ulid("pack"), PackLevel.ORG, policy));
            if (random.nextInt(4) == 0) {
                required.put(urn, List.of(FixtureUlids.of("pack")));
            }
        }
        return new MergedClosure(winners, List.of(), Map.of(), new RequiredFloor(required, Map.of()));
    }

    /** Forward edges only, so no override cycle; each overrider is a replacement or a specialisation, at random. */
    private static void edges(
            Random random, List<Urn> urns, Map<Urn, Set<Urn>> replacing, Map<Urn, Set<Urn>> conditional) {
        for (int i = 0; i < urns.size(); i++) {
            Map<Urn, Set<Urn>> into = random.nextBoolean() ? replacing : conditional;
            for (int j = i + 1; j < urns.size(); j++) {
                if (random.nextInt(4) == 0) {
                    into.computeIfAbsent(urns.get(i), k -> new LinkedHashSet<>())
                            .add(urns.get(j));
                }
            }
        }
    }

    private static InForceRequest request(Random random, List<Urn> urns) {
        Set<Urn> selected = new LinkedHashSet<>();
        Set<Urn> denied = new LinkedHashSet<>();
        for (Urn urn : urns) {
            int roll = random.nextInt(10);
            if (roll < 7) {
                selected.add(urn);
            } else if (roll == 7) {
                denied.add(urn);
            }
        }
        return new InForceRequest(selected, denied, Map.of());
    }
}
