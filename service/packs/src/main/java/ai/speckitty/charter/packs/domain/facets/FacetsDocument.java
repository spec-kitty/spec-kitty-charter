package ai.speckitty.charter.packs.domain.facets;

import java.util.List;

/**
 * A pack's {@code facets.yaml} as read: the facets it declares and the extensions it makes. A pack without the file has
 * the {@link #EMPTY} document.
 *
 * @param facets the declared facets, in authored order
 * @param extensions the extensions, in authored order
 */
public record FacetsDocument(List<FacetDeclaration> facets, List<FacetExtension> extensions) {

    /** The document of a pack that declares and extends nothing. */
    public static final FacetsDocument EMPTY = new FacetsDocument(List.of(), List.of());

    /**
     * Copies the lists.
     *
     * @param facets the declared facets
     * @param extensions the extensions
     */
    public FacetsDocument {
        facets = List.copyOf(facets);
        extensions = List.copyOf(extensions);
    }

    /**
     * Whether the pack declares and extends nothing.
     *
     * @return {@code true} for an empty document
     */
    public boolean isEmpty() {
        return facets.isEmpty() && extensions.isEmpty();
    }
}
