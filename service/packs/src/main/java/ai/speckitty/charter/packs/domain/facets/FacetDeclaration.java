package ai.speckitty.charter.packs.domain.facets;

import java.util.List;
import java.util.Objects;

/**
 * One facet a pack declares in its {@code facets.yaml} (I-1 spec §1.1): its id, its meaning, its use, its cardinality
 * and the closed list of values it starts with.
 *
 * @param id the facet id, unique within the declaring pack
 * @param title its short meaning
 * @param description its longer meaning
 * @param use what it is for
 * @param cardinality how many values one environment can state
 * @param values the values, in authored order
 * @param reservedForLanguages whether the declaration carries {@code reserved_by: applies_to_languages}: while that
 *     field carries language, nothing may name the facet (staging B, #712)
 */
public record FacetDeclaration(
        String id,
        String title,
        String description,
        FacetUse use,
        FacetCardinality cardinality,
        List<FacetValue> values,
        boolean reservedForLanguages) {

    /**
     * Checks the parts.
     *
     * @param id the facet id
     * @param title its short meaning
     * @param description its longer meaning
     * @param use what it is for
     * @param cardinality how many values one environment can state
     * @param values the values, in authored order
     * @param reservedForLanguages whether it is reserved for {@code applies_to_languages}
     * @throws IllegalArgumentException when the id is no facet id or the title is blank
     */
    public FacetDeclaration {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(use, "use");
        Objects.requireNonNull(cardinality, "cardinality");
        values = List.copyOf(values);
        if (!FacetReference.isFacetId(id)) {
            throw new IllegalArgumentException(FacetReference.idRefusal(id));
        }
        if (title.isBlank()) {
            throw new IllegalArgumentException("Facet '" + id + "' needs a title.");
        }
    }
}
