package ai.speckitty.charter.activations.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The marking pass of a read (I-1 spec §3, D4): each in-force item that writes conditions marked applicable,
 * inapplicable or undetermined in the read's environment. It only marks: the in-force set, its order and every other
 * member of the answer are what they would be without it, which the property test of I1-1 proves.
 *
 * <p>An item in force that overriders with conditions name (reason {@code conditionally_overridden}, L22, spec §3.2) is
 * judged with them, each overrider by its own mark, in the order the in-force resolution names them (the level of its
 * winning pack, then its URN; #439):
 *
 * <ol>
 *   <li>when an overrider is applicable, the item is inapplicable, and {@code replacedBy} names the first such
 *       overrider;
 *   <li>else, when the item's own conditions make it inapplicable, it is inapplicable on them;
 *   <li>else, when an overrider is undetermined, the item is undetermined, and {@code replacementUndetermined} names the
 *       first such overrider with its open conditions;
 *   <li>else (every overrider inapplicable) the item is judged on its own conditions.
 * </ol>
 *
 * <p>Such an item is marked even when it writes no condition, whenever an overrider decides its mark. An overrider's
 * mark is its own final mark, so a chain of conditional specialisations is judged from its top. An override cycle is
 * refused at adoption, so the walk ends.
 *
 * @param environment the read's environment
 * @param marks the mark of each in-force item that writes conditions, or whose mark an overrider decides
 * @param inapplicable the in-force items marked inapplicable, in the set's order: the answer's index
 */
public record EnvironmentMarking(
        StatedEnvironment environment, Map<ArtifactRef, Applicability> marks, List<ArtifactRef> inapplicable) {

    /**
     * Copies the parts.
     *
     * @param environment the environment
     * @param marks the marks
     * @param inapplicable the inapplicable items
     */
    public EnvironmentMarking {
        marks = Collections.unmodifiableMap(new LinkedHashMap<>(marks));
        inapplicable = List.copyOf(inapplicable);
    }

    /**
     * What the marking reads of the in-force items, besides the environment.
     *
     * @param conditionsOf each item's own conditions, resolved
     * @param overridersOf each item's overriders with conditions in force, in the resolution's order; empty for an item
     *     that is not conditionally overridden
     * @param environment the read's environment
     * @param index the closure's facets
     */
    public record Inputs(
            Function<ArtifactRef, List<Applicability.Condition>> conditionsOf,
            Function<ArtifactRef, List<ArtifactRef>> overridersOf,
            StatedEnvironment environment,
            FacetIndex index) {}

    /**
     * Marks the in-force items.
     *
     * @param inForce the in-force items, in the set's order
     * @param inputs the items' conditions and overriders, the environment and the facets
     * @return the marking
     */
    public static EnvironmentMarking of(List<ArtifactRef> inForce, Inputs inputs) {
        Marker marker = new Marker(inputs);
        Map<ArtifactRef, Applicability> marks = new LinkedHashMap<>();
        List<ArtifactRef> inapplicable = new ArrayList<>();
        for (ArtifactRef item : inForce) {
            marker.carried(item).ifPresent(mark -> {
                marks.put(item, mark);
                if (mark.outcome() == Applicability.Outcome.INAPPLICABLE) {
                    inapplicable.add(item);
                }
            });
        }
        return new EnvironmentMarking(inputs.environment(), marks, inapplicable);
    }

    /**
     * The mark of one in-force item, as {@link #of} would mark it, judging only it and its overriders.
     *
     * @param item the item, in force
     * @param inputs the items' conditions and overriders, the environment and the facets
     * @return its mark; empty when it carries none
     */
    public static Optional<Applicability> markOne(ArtifactRef item, Inputs inputs) {
        return new Marker(inputs).carried(item);
    }

    /**
     * The mark of an item.
     *
     * @param item the item
     * @return its mark; empty when it writes no condition and no overrider decides it, or is not in force
     */
    public Optional<Applicability> markOf(ArtifactRef item) {
        return Optional.ofNullable(marks.get(item));
    }

    /** The marks of one read, each computed once. */
    private static final class Marker {

        private final Inputs inputs;
        private final Map<ArtifactRef, Applicability> judged = new HashMap<>();
        private final Set<ArtifactRef> judging = new HashSet<>();

        Marker(Inputs inputs) {
            this.inputs = inputs;
        }

        /** The item's mark when it carries one: it writes conditions, or an overrider decided it. */
        Optional<Applicability> carried(ArtifactRef item) {
            Applicability mark = markOf(item);
            boolean writes = !inputs.conditionsOf().apply(item).isEmpty();
            return writes || !mark.equals(Applicability.UNCONDITIONED) ? Optional.of(mark) : Optional.empty();
        }

        Applicability markOf(ArtifactRef item) {
            Applicability known = judged.get(item);
            if (known != null) {
                return known;
            }
            if (!judging.add(item)) {
                throw new IllegalStateException(
                        "the conditional overrides of " + item + " form a cycle, which adoption refuses");
            }
            Applicability mark = judge(item);
            judging.remove(item);
            judged.put(item, mark);
            return mark;
        }

        private Applicability judge(ArtifactRef item) {
            Applicability own =
                    Applicability.evaluate(inputs.conditionsOf().apply(item), inputs.environment(), inputs.index());
            List<ArtifactRef> overriders = inputs.overridersOf().apply(item);
            Optional<ArtifactRef> applying = first(overriders, Applicability.Outcome.APPLICABLE);
            if (applying.isPresent()) {
                return own.replacedBy(applying.get());
            }
            if (own.outcome() == Applicability.Outcome.INAPPLICABLE) {
                return own;
            }
            return first(overriders, Applicability.Outcome.UNDETERMINED)
                    .map(pending ->
                            own.replacementUndetermined(pending, markOf(pending).open()))
                    .orElse(own);
        }

        private Optional<ArtifactRef> first(List<ArtifactRef> overriders, Applicability.Outcome outcome) {
            return overriders.stream()
                    .filter(overrider -> markOf(overrider).outcome() == outcome)
                    .findFirst();
        }
    }
}
