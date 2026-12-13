package ai.speckitty.charter.activations.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * What the graph documents of the pack that holds the version in force declare about an artifact's node besides its
 * identity: its provenance and its tags (ADR-0045 decision 3).
 *
 * @param provenance the node's provenance, as written; empty when it declares none
 * @param tags the node's tags in written order, duplicates kept; empty when it declares none
 */
public record ArtifactNodeFacts(Optional<String> provenance, List<String> tags) {

    /** A node that declares neither field, or no node. */
    public static final ArtifactNodeFacts NONE = new ArtifactNodeFacts(Optional.empty(), List.of());

    /**
     * Checks the fields and copies the tags.
     *
     * @param provenance the provenance, possibly empty
     * @param tags the tags, possibly empty
     */
    public ArtifactNodeFacts {
        Objects.requireNonNull(provenance, "provenance");
        tags = List.copyOf(Objects.requireNonNull(tags, "tags"));
    }

    /**
     * Whether the node declares neither field, so the read leaves the member out.
     *
     * @return true when there is nothing to serve
     */
    public boolean isEmpty() {
        return provenance.isEmpty() && tags.isEmpty();
    }
}
