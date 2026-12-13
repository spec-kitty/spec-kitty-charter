package ai.speckitty.charter.activations.application;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.application.ActivationService.Read;
import ai.speckitty.charter.activations.application.EffectiveReadService.Page;
import ai.speckitty.charter.activations.application.EffectiveReadService.PageQuery;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.ClosureSnapshots;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.FacetIndex;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * I1-1, the approved shape's proof that applicability is a marking-only pass (D4): for random established facts,
 * random request facts and random conditions on random items, the effective list answers the same in-force set, in the
 * same order, with the same states, summary, paging and set tag (the cursor's binding) as a read with no environment
 * and no condition; and the conditions never enter a tag. Seeded {@link Random}, not jqwik (C-008); counters prove
 * that the rounds reached every outcome, classification and an empty-marking control, so the property is not vacuous.
 *
 * <p>The rounds also hold conditional specialisations (I1-7, L22): items in force that overriders with conditions name.
 * Across every environment the in-force set is the same, and each such item's mark follows the rule: replaced exactly
 * when an overrider applies, naming an applicable one; else undetermined through an overrider only when none applies
 * and the one named is undetermined.
 */
class EnvironmentMarkingPropertyTest {

    private static final long SEED = 0x1A_2026_12_12L;
    private static final int ROUNDS = 300;
    private static final List<State> STATES = List.of(State.ACTIVE, State.INACTIVE, State.EXCLUDED);
    private static final List<String> ACTIVITY = List.of("analysis", "implementation", "review", "drafting");
    private static final List<String> MEDIUM = List.of("human-facing-text", "source-code", "slides");
    private static final FacetIndex FACETS = new FacetIndex(List.of(
            new FacetIndex.Facet("foundation::activity", false, ACTIVITY, Set.of()),
            new FacetIndex.Facet("foundation::medium", true, MEDIUM, Set.of())));
    private static final List<ArtifactRef> ITEMS = List.of(
            new ArtifactRef(ArtifactKind.DIRECTIVE, "D1"),
            new ArtifactRef(ArtifactKind.DIRECTIVE, "D2"),
            new ArtifactRef(ArtifactKind.DIRECTIVE, "D3"),
            new ArtifactRef(ArtifactKind.STYLEGUIDE, "S1"),
            new ArtifactRef(ArtifactKind.TACTIC, "T1"),
            new ArtifactRef(ArtifactKind.TACTIC, "T2"),
            new ArtifactRef(ArtifactKind.TACTIC, "T3"));

    private final Map<String, Integer> reached = new LinkedHashMap<>();

    @Test
    void theMarkingNeverChangesTheInForceSetItsOrderItsPagingOrItsTags() {
        Random random = new Random(SEED);
        for (int round = 0; round < ROUNDS; round++) {
            Map<ArtifactRef, State> states = states(random);
            Map<ArtifactRef, List<Applicability.Condition>> conditions = conditions(random);
            Map<ArtifactRef, List<ArtifactRef>> overriders = overriders(random, states, conditions);
            Map<String, List<String>> established = facts(random);
            List<String> env = env(random);
            int pageSize = 1 + random.nextInt(ITEMS.size() + 1);

            Fixture plain = new Fixture(states, overriders, Map.of(), Map.of());
            Fixture marked = new Fixture(states, overriders, conditions, established);

            PageQuery bare = query(pageSize, EnvironmentLens.NONE);
            PageQuery lensed = query(pageSize, EnvironmentLens.of(env, java.util.Set.of()));
            Read.Found<Page> without = plain.list(bare);
            Read.Found<Page> with = marked.list(lensed);

            assertThat(with.value().items())
                    .as("round %d: the items", round)
                    .isEqualTo(without.value().items());
            assertThat(with.value().summary())
                    .as("round %d: the summary", round)
                    .isEqualTo(without.value().summary());
            assertThat(with.value().next().map(EffectiveReadService.After::position))
                    .as("round %d: the page's end", round)
                    .isEqualTo(without.value().next().map(EffectiveReadService.After::position));
            assertThat(with.value().next().map(EffectiveReadService.After::setTag))
                    .as("round %d: the set tag a cursor binds", round)
                    .isEqualTo(marked.list(bare).value().next().map(EffectiveReadService.After::setTag));
            assertThat(marked.list(bare).etag())
                    .as("round %d: the conditions never enter a tag", round)
                    .isEqualTo(new Fixture(states, overriders, Map.of(), established)
                            .list(bare)
                            .etag());
            assertThat(with.value().marking().marks().keySet())
                    .as(
                            "round %d: only in-force items that write conditions or are conditionally overridden are marked",
                            round)
                    .allSatisfy(ref -> {
                        assertThat(states.get(ref)).isEqualTo(State.ACTIVE);
                        assertThat(!conditions.get(ref).isEmpty() || overriders.containsKey(ref))
                                .isTrue();
                    });
            int judgedRound = round;
            overriders.forEach((target, by) -> judged(judgedRound, with.value(), target, by, conditions.get(target)));
            count(with.value());
        }
        assertEveryShapeReached();
    }

    /** The counters: every outcome, classification and L22 branch was reached, so the property is not vacuous. */
    private void assertEveryShapeReached() {
        assertThat(reached)
                .as("the rounds reach every outcome and classification, and the empty marking")
                .containsKeys(
                        "applicable",
                        "inapplicable",
                        "undetermined",
                        "supplement",
                        "refinement",
                        "contradiction",
                        "established",
                        "unmarked",
                        "replaced",
                        "replacementUndetermined",
                        "overriddenJudgedOnItsOwn",
                        "pendingButOwnConditionsFail");
    }

    /** The rule of a conditionally overridden item (L22), checked on its overriders' marks and its own conditions. */
    private void judged(
            int round, Page page, ArtifactRef target, List<ArtifactRef> by, List<Applicability.Condition> conditions) {
        Applicability mark = page.marking().markOf(target).orElse(Applicability.UNCONDITIONED);
        Applicability own = Applicability.evaluate(conditions, page.marking().environment(), FACETS);
        List<Applicability.Outcome> outcomes = by.stream()
                .map(overrider -> page.marking().markOf(overrider).orElseThrow().outcome())
                .toList();
        boolean applies = outcomes.contains(Applicability.Outcome.APPLICABLE);
        boolean pending = outcomes.contains(Applicability.Outcome.UNDETERMINED);
        assertThat(mark.replacedBy().isPresent())
                .as("round %d: %s is replaced exactly when an overrider applies", round, target)
                .isEqualTo(applies);
        if (applies) {
            assertThat(mark.replacedBy()).contains(by.get(outcomes.indexOf(Applicability.Outcome.APPLICABLE)));
            assertThat(mark.outcome()).isEqualTo(Applicability.Outcome.INAPPLICABLE);
            reached.merge("replaced", 1, Integer::sum);
            return;
        }
        boolean ownFails = own.outcome() == Applicability.Outcome.INAPPLICABLE;
        assertThat(mark.replacementUndetermined().isPresent())
                .as(
                        "round %d: %s is pending exactly when an overrider is undetermined and its own conditions hold or"
                                + " are open",
                        round, target)
                .isEqualTo(pending && !ownFails);
        if (pending && !ownFails) {
            assertThat(mark.replacementUndetermined().orElseThrow().overrider())
                    .isEqualTo(by.get(outcomes.indexOf(Applicability.Outcome.UNDETERMINED)));
            assertThat(mark.outcome()).isEqualTo(Applicability.Outcome.UNDETERMINED);
            reached.merge("replacementUndetermined", 1, Integer::sum);
            return;
        }
        assertThat(mark)
                .as("round %d: %s is judged on its own conditions", round, target)
                .isEqualTo(own);
        reached.merge(pending ? "pendingButOwnConditionsFail" : "overriddenJudgedOnItsOwn", 1, Integer::sum);
    }

    /**
     * Some in-force items conditionally overridden by in-force items after them that write conditions, so the overrides
     * never form a cycle.
     */
    private static Map<ArtifactRef, List<ArtifactRef>> overriders(
            Random random, Map<ArtifactRef, State> states, Map<ArtifactRef, List<Applicability.Condition>> conditions) {
        Map<ArtifactRef, List<ArtifactRef>> overriders = new LinkedHashMap<>();
        for (int i = 0; i < ITEMS.size(); i++) {
            ArtifactRef target = ITEMS.get(i);
            if (states.get(target) != State.ACTIVE) {
                continue;
            }
            for (int j = i + 1; j < ITEMS.size(); j++) {
                ArtifactRef overrider = ITEMS.get(j);
                if (states.get(overrider) == State.ACTIVE
                        && !conditions.get(overrider).isEmpty()
                        && random.nextInt(3) == 0) {
                    overriders.computeIfAbsent(target, k -> new ArrayList<>()).add(overrider);
                }
            }
        }
        return overriders;
    }

    private void count(Page page) {
        if (page.marking().marks().isEmpty()) {
            reached.merge("unmarked", 1, Integer::sum);
        }
        page.marking()
                .marks()
                .values()
                .forEach(mark -> reached.merge(mark.outcome().token(), 1, Integer::sum));
        page.marking().environment().facts().stream()
                .map(StatedEnvironment.Fact::classification)
                .forEach(kind -> reached.merge(kind.token(), 1, Integer::sum));
    }

    private static PageQuery query(int pageSize, EnvironmentLens lens) {
        return new PageQuery(Optional.empty(), Optional.empty(), pageSize, Optional.empty(), lens);
    }

    private static Map<ArtifactRef, State> states(Random random) {
        Map<ArtifactRef, State> states = new LinkedHashMap<>();
        for (ArtifactRef item : ITEMS) {
            states.put(item, STATES.get(random.nextInt(STATES.size())));
        }
        return states;
    }

    private static Map<ArtifactRef, List<Applicability.Condition>> conditions(Random random) {
        Map<ArtifactRef, List<Applicability.Condition>> out = new LinkedHashMap<>();
        for (ArtifactRef item : ITEMS) {
            List<Applicability.Condition> written = new ArrayList<>();
            if (random.nextBoolean()) {
                written.add(condition(random, "foundation::activity", ACTIVITY));
            }
            if (random.nextInt(3) == 0) {
                written.add(condition(random, "foundation::medium", MEDIUM));
            }
            out.put(item, written);
        }
        return out;
    }

    private static Applicability.Condition condition(Random random, String facet, List<String> values) {
        return new Applicability.Condition(
                facet,
                random.nextBoolean() ? Applicability.Mode.ANY_OF : Applicability.Mode.NONE_OF,
                some(random, values));
    }

    private static Map<String, List<String>> facts(Random random) {
        Map<String, List<String>> facts = new LinkedHashMap<>();
        if (random.nextBoolean()) {
            facts.put("foundation::activity", List.of(ACTIVITY.get(random.nextInt(ACTIVITY.size()))));
        }
        if (random.nextBoolean()) {
            facts.put("foundation::medium", some(random, MEDIUM));
        }
        return facts;
    }

    private static List<String> env(Random random) {
        List<String> env = new ArrayList<>();
        if (random.nextBoolean()) {
            env.add("activity:" + ACTIVITY.get(random.nextInt(ACTIVITY.size())));
        }
        if (random.nextInt(3) == 0) {
            env.add("foundation::medium:" + String.join(",", some(random, MEDIUM)));
        }
        return env;
    }

    private static List<String> some(Random random, List<String> values) {
        List<String> out = new ArrayList<>();
        for (String value : values) {
            if (random.nextBoolean()) {
                out.add(value);
            }
        }
        return out.isEmpty() ? List.of(values.get(random.nextInt(values.size()))) : out;
    }

    /** One activation over a counting fake of the packs, with the states, conditions and facts of a round. */
    private static final class Fixture {

        private static final ActivationId ID = new ActivationId("a-1");

        private final EffectiveReadService service;

        Fixture(
                Map<ArtifactRef, State> states,
                Map<ArtifactRef, List<ArtifactRef>> overriders,
                Map<ArtifactRef, List<Applicability.Condition>> conditions,
                Map<String, List<String>> established) {
            ClosureSnapshots snapshot = ClosureSnapshots.snapshot().pack("main", "1.0.0");
            Map<ArtifactKind, List<String>> held = new EnumMap<>(ArtifactKind.class);
            ITEMS.forEach(item ->
                    held.computeIfAbsent(item.kind(), k -> new ArrayList<>()).add(item.id()));
            held.forEach((kind, ids) -> snapshot.held(kind, ids.toArray(String[]::new)));
            ClosureSnapshot closure = snapshot.fingerprint("sha256:source")
                    .closureFingerprint("sha256:closure")
                    .facets(FACETS)
                    .build();
            FakeAvailablePacks packs = new FakeAvailablePacks(closure);
            Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>();
            ITEMS.forEach(item ->
                    winners.put(item, new MergedSnapshot.Winner("main", PackLevel.ORG, Policy.OPEN, Optional.empty())));
            packs.merged(new MergedSnapshot(winners, List.of(), List.of()));
            Map<ArtifactRef, ArtifactState> answered = new LinkedHashMap<>();
            states.forEach((ref, state) -> answered.put(
                    ref,
                    new ArtifactState(
                            ref,
                            state,
                            reasonOf(state, overriders.containsKey(ref)),
                            false,
                            List.of(),
                            overriders.getOrDefault(ref, List.of()),
                            Optional.empty())));
            packs.resolves(query ->
                    new InForceAnswer(answered, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of()));
            packs.conditions((ref, pack) -> conditions.getOrDefault(ref, List.of()));
            InMemoryActivationRepository repository = new InMemoryActivationRepository();
            ActivationDocument.Builder document =
                    ActivationDocument.builder().packs(List.of(PackRef.of(new PackIdentifier("main"))));
            established.forEach(document::fact);
            assertThat(repository.create(ID, document.build().document())).isPresent();
            service = new EffectiveReadService(repository, packs);
        }

        private static Reason reasonOf(State state, boolean overridden) {
            if (state != State.ACTIVE) {
                return Reason.NOT_SELECTED;
            }
            return overridden ? Reason.CONDITIONALLY_OVERRIDDEN : Reason.SELECTED;
        }

        Read.Found<Page> list(PageQuery query) {
            Read<Page> read = service.list(ID, query, null);
            assertThat(read).isInstanceOf(Read.Found.class);
            return (Read.Found<Page>) read;
        }
    }
}
