package ai.speckitty.charter.packs.domain.facets;

import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import java.util.List;
import java.util.Objects;

/**
 * Values a pack adds to a facet another pack of its {@code depends_on} closure declares (D5, I-1 spec §1.1). An
 * extension only adds: it never removes a value, and it cannot change the cardinality or the use.
 *
 * @param facet the extended facet, as written
 * @param values the added values, in authored order
 */
public record FacetExtension(FacetReference facet, List<FacetValue> values) {

    /**
     * Checks the parts.
     *
     * @param facet the extended facet
     * @param values the added values
     */
    public FacetExtension {
        Objects.requireNonNull(facet, "facet");
        values = List.copyOf(values);
    }
}
