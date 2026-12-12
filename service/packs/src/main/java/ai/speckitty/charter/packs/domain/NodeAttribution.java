package ai.speckitty.charter.packs.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * What a pack's graph documents declare about one node besides its identity: its {@code provenance} and its {@code tags}
 * (ADR-0045 decision 3). Served on the item and references reads, so a client can attribute an artifact to where it came
 * from without reading the pack's files.
 *
 * @param provenance where the node came from, as written; empty when the node declares none
 * @param tags the node's tags in written order, duplicates kept; empty when it declares none
 */
public record NodeAttribution(Optional<String> provenance, List<String> tags) {

    /** A node that declares neither, or no node at all. */
    public static final NodeAttribution NONE = new NodeAttribution(Optional.empty(), List.of());

    /**
     * Checks the fields and copies the tags.
     *
     * @param provenance the provenance, possibly empty
     * @param tags the tags, possibly empty
     */
    public NodeAttribution {
        Objects.requireNonNull(provenance, "provenance");
        tags = List.copyOf(Objects.requireNonNull(tags, "tags"));
    }

    /**
     * Whether the node declares neither field: the reads then leave the member out (ADR-0045: an absent field is not
     * written, and an absent and an empty {@code tags} mean the same).
     *
     * @return true when there is nothing to serve
     */
    public boolean isEmpty() {
        return provenance.isEmpty() && tags.isEmpty();
    }
}
