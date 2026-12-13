package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.ArtifactNode;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * The {@code node} member the item and references reads serve (ADR-0045 decision 3), mapped in one place for every
 * inbound adapter that serves it: the pack reads, the effective reads and the inline body of {@link ArtifactBodies}.
 * Each slice carries the provenance and the tags in a type of its own, so the mapping takes the two fields and names no
 * slice.
 */
public final class ArtifactNodes {

    private ArtifactNodes() {}

    /**
     * The member for what a node declares: absent when it declares neither field, and {@code tags} absent when empty,
     * so neither the member nor its {@code tags} is ever sent empty.
     *
     * @param provenance the node's provenance; empty when it declares none
     * @param tags the node's tags in written order; empty when it declares none
     * @return the member; {@code null} when there is nothing to serve, which leaves it out of the JSON
     */
    public static @Nullable ArtifactNode wire(Optional<String> provenance, List<String> tags) {
        if (provenance.isEmpty() && tags.isEmpty()) {
            return null;
        }
        ArtifactNode node = new ArtifactNode();
        provenance.ifPresent(node::setProvenance);
        if (!tags.isEmpty()) {
            node.setTags(List.copyOf(tags));
        }
        return node;
    }
}
