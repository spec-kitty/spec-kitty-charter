package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.Map;

/**
 * The port through which the provenance and tags a pack's graph documents declare for its nodes are read, whatever the
 * storage (ADR-0045 decision 3). The composition facts keep only a node's URN, so a read that serves these fields asks
 * this port, as a read of the relationships asks {@link PackEdgeRepository}.
 */
@FunctionalInterface
public interface PackNodeRepository {

    /**
     * What one pack's graph shards declare for each of their nodes that declares a provenance or tags: the first
     * declaration of a URN in the order the edges are read (the root shards by file name, then the fragment), as the
     * composition facts keep the first. A fragment node declares neither field, and a blank provenance counts as none.
     * One call reads the pack's graph documents once, so a read that looks up several nodes of a pack asks once.
     *
     * @param pack the pack's identity
     * @return the declared nodes, by bare URN; a node absent from the map declares neither field, or is not declared
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when a graph document of the
     *     pack cannot be read
     */
    Map<Urn, NodeAttribution> nodes(PackIdentifier pack);

    /**
     * What one pack's graph shards declare for one node.
     *
     * @param pack the pack's identity
     * @param urn the node's bare URN
     * @return the node's provenance and tags; {@link NodeAttribution#NONE} when none
     */
    default NodeAttribution node(PackIdentifier pack, Urn urn) {
        return nodes(pack).getOrDefault(urn, NodeAttribution.NONE);
    }
}
