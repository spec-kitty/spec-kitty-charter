package ai.speckitty.charter.activations.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The marking pass of a read (I-1 spec §3, D4): each in-force item that writes conditions marked applicable,
 * inapplicable or undetermined in the read's environment. It only marks: the in-force set, its order and every other
 * member of the answer are what they would be without it, which the property test of I1-1 proves.
 *
 * @param environment the read's environment
 * @param marks the mark of each in-force item that writes conditions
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
     * Marks the in-force items.
     *
     * @param inForce the in-force items, in the set's order
     * @param conditionsOf each item's conditions, resolved
     * @param environment the read's environment
     * @param index the closure's facets
     * @return the marking
     */
    public static EnvironmentMarking of(
            List<ArtifactRef> inForce,
            Function<ArtifactRef, List<Applicability.Condition>> conditionsOf,
            StatedEnvironment environment,
            FacetIndex index) {
        Map<ArtifactRef, Applicability> marks = new LinkedHashMap<>();
        List<ArtifactRef> inapplicable = new ArrayList<>();
        for (ArtifactRef item : inForce) {
            List<Applicability.Condition> conditions = conditionsOf.apply(item);
            if (conditions.isEmpty()) {
                continue;
            }
            Applicability mark = Applicability.evaluate(conditions, environment, index);
            marks.put(item, mark);
            if (mark.outcome() == Applicability.Outcome.INAPPLICABLE) {
                inapplicable.add(item);
            }
        }
        return new EnvironmentMarking(environment, marks, inapplicable);
    }

    /**
     * The mark of an item.
     *
     * @param item the item
     * @return its mark; empty when it writes no condition, or is not in force
     */
    public Optional<Applicability> markOf(ArtifactRef item) {
        return Optional.ofNullable(marks.get(item));
    }
}
