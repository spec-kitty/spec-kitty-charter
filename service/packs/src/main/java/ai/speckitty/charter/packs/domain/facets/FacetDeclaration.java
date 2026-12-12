package ai.speckitty.charter.packs.domain.facets;

import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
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
 */
public record FacetDeclaration(
        String id,
        String title,
        String description,
        FacetUse use,
        FacetCardinality cardinality,
        List<FacetValue> values) {

    /**
     * Checks the parts.
     *
     * @param id the facet id
     * @param title its short meaning
     * @param description its longer meaning
     * @param use what it is for
     * @param cardinality how many values one environment can state
     * @param values the values, in authored order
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
