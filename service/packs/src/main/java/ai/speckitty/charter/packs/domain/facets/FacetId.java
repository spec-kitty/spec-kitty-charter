package ai.speckitty.charter.packs.domain.facets;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import java.util.Objects;

/**
 * A facet's identity (D5): the pack that declares it and the id it declares, written {@code <pack>::<id>}. Two packs
 * that each declare {@code activity} declare two facets.
 *
 * @param pack the declaring pack
 * @param id the id the pack declares
 */
public record FacetId(PackIdentifier pack, String id) implements Comparable<FacetId> {

    /**
     * Checks the parts.
     *
     * @param pack the declaring pack
     * @param id the declared id
     * @throws IllegalArgumentException when the id is no facet id ({@link FacetReference#isFacetId})
     */
    public FacetId {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(id, "id");
        if (!FacetReference.isFacetId(id)) {
            throw new IllegalArgumentException(FacetReference.idRefusal(id));
        }
    }

    /**
     * The qualified spelling.
     *
     * @return {@code <pack>::<id>}
     */
    public String qualified() {
        return pack.value() + FacetReference.SEPARATOR + id;
    }

    @Override
    public int compareTo(FacetId other) {
        int byId = id.compareTo(other.id);
        return byId != 0 ? byId : pack.value().compareTo(other.pack.value());
    }

    @Override
    public String toString() {
        return qualified();
    }
}
