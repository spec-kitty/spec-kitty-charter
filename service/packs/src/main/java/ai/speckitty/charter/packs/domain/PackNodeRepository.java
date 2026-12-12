package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;

/**
 * The port through which the provenance and tags a pack's graph documents declare for a node are read, whatever the
 * storage (ADR-0045 decision 3). The composition facts keep only a node's URN, so a read that serves these fields asks
 * this port, as a read of the relationships asks {@link PackEdgeRepository}.
 */
@FunctionalInterface
public interface PackNodeRepository {

    /**
     * What one pack's graph documents declare for a node: the first declaration of its URN in the order the edges are
     * read (the root shards by file name, then the fragment), as the composition facts keep the first. A fragment node
     * declares neither field.
     *
     * @param pack the pack's identity
     * @param urn the node's bare URN, {@code kind:id}
     * @return the node's provenance and tags; {@link PackNode#NONE} when no graph document of the pack declares the
     *     node, or it declares neither field
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when a graph document of the
     *     pack cannot be read
     */
    PackNode node(PackIdentifier pack, Urn urn);
}
