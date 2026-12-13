package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.Map;

/**
 * The port through which the provenance and tags a pack's graph documents declare for its nodes are read, whatever the
 * storage (ADR-0045 decision 3). The composition facts keep only a node's URN, so a read that serves these fields asks
 * this port, as a read of the relationships asks {@link PackEdgeRepository}.
 *
 * <p>Both ways of reading answer the same map of a pack whose graph documents all read. The first declaration of a URN
 * in the order the documents are read (the root shards by file name) is the only one that counts, as
 * {@link ai.speckitty.charter.kernel.domain.DoctrineGraph} keeps the first node of a URN (ADR-0045 decision 7), and it
 * counts even when it declares neither field: a later shard's provenance or tags for the same URN are never served.
 * That holds also when a graph document cannot be read, because then no node is served at all: the document that
 * cannot be read may hold the first declaration, and a later one's would be a different attribution. A fragment node
 * declares neither field. A blank provenance and a blank tag count as none. A node of a kind no graph
 * document may declare is not a node. One call reads the pack's graph documents once, so a read that looks up several
 * nodes of a pack asks once.
 */
@FunctionalInterface
public interface PackNodeRepository {

    /** What a read of a pack's nodes answers when a graph document of the pack cannot be read. */
    enum Unreadable {
        /** The read is refused. */
        REFUSES,
        /** The read answers, and declares no node: none is served unless every graph document reads. */
        DECLARES_NOTHING
    }

    /**
     * What one pack's graph shards declare for each of their nodes that declares a provenance or tags.
     *
     * @param pack the pack's identity
     * @param unreadable whether a graph document that cannot be read refuses the read or leaves it without nodes
     * @return the declared nodes, by bare URN; a node absent from the map declares neither field, or is not declared;
     *     empty when a graph document cannot be read and {@code unreadable} is {@link Unreadable#DECLARES_NOTHING}
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when {@code unreadable} is
     *     {@link Unreadable#REFUSES} and a graph document of the pack cannot be read
     */
    Map<Urn, NodeAttribution> declared(PackIdentifier pack, Unreadable unreadable);

    /**
     * What one pack's graph shards declare, for a read that judges the pack whole (a composed read: the references of
     * an artifact, an effective read).
     *
     * @param pack the pack's identity
     * @return the declared nodes, by bare URN
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when a graph document of the
     *     pack cannot be read
     */
    default Map<Urn, NodeAttribution> nodes(PackIdentifier pack) {
        return declared(pack, Unreadable.REFUSES);
    }

    /**
     * What one pack's graph shards declare when every graph document of the pack reads, for a read that judges only the
     * artifact it names (the pack-scoped item read; operator ruling of 2026-11-04): a graph document that cannot be read
     * is never a refusal, and the read then serves no node.
     *
     * @param pack the pack's identity
     * @return the declared nodes, by bare URN; empty when a graph document of the pack cannot be read
     */
    default Map<Urn, NodeAttribution> nodesWhenAllRead(PackIdentifier pack) {
        return declared(pack, Unreadable.DECLARES_NOTHING);
    }

    /**
     * What one pack's graph shards declare for one node, as {@link #nodes} reads them.
     *
     * @param pack the pack's identity
     * @param urn the node's bare URN
     * @return the node's provenance and tags; {@link NodeAttribution#NONE} when none
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #nodes} refuses
     */
    default NodeAttribution node(PackIdentifier pack, Urn urn) {
        return nodes(pack).getOrDefault(urn, NodeAttribution.NONE);
    }
}
