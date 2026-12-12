package ai.speckitty.charter.activations.infra.packs;

import ai.speckitty.charter.activations.domain.FacetIndex;
import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;

/** Copies the packs slice's facet catalogue into the activation domain's {@link FacetIndex} (I-1, D5). */
final class FacetIndexes {

    private FacetIndexes() {}

    /**
     * The index of a catalogue: every facet, by qualified name, with its values and its conflicted values.
     *
     * @param catalog the closure's catalogue
     * @return the index
     */
    static FacetIndex of(FacetCatalog catalog) {
        return new FacetIndex(catalog.facets().stream()
                .map(facet -> new FacetIndex.Facet(
                        facet.id().qualified(),
                        facet.declaration().cardinality() == FacetCardinality.MANY,
                        facet.declaration().reservedForLanguages(),
                        facet.valueIds(),
                        facet.conflicted()))
                .toList());
    }
}
