package ai.speckitty.charter.profiles.domain.selection;

import java.util.List;
import java.util.Objects;

/**
 * One fact of the environment a selection was asked in (I-1 D2, A2), as the activation's marking states it: the
 * activation's established facts and the request's {@code env}, each with its origin and classification.
 *
 * @param facet the facet, {@code <pack>::<id>}
 * @param values its values, sorted
 * @param origin where it comes from, as its wire token ({@code established} or {@code request})
 * @param classification how a request fact relates to the established one, as its wire token
 */
public record StatedFact(String facet, List<String> values, String origin, String classification) {

    /**
     * Checks and copies the parts.
     *
     * @param facet the facet
     * @param values its values
     * @param origin its origin
     * @param classification its classification
     */
    public StatedFact {
        Objects.requireNonNull(facet, "facet");
        values = List.copyOf(values);
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(classification, "classification");
    }
}
