package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
     * What one read of a pack's graph documents answers: the declared nodes, or, when a graph document cannot be read
     * and the read is not refused, no node and the documents that cannot be read.
     *
     * @param nodes the nodes that declare a provenance or tags, by bare URN; a node absent from the map declares neither
     *     field, or is not declared; empty when a document cannot be read
     * @param unreadable the pack-relative paths of the graph documents that cannot be read, sorted, each once; empty when
     *     every document reads
     */
    record Declarations(Map<Urn, NodeAttribution> nodes, List<String> unreadable) {

        /** What a pack with no graph document, or whose graph documents declare nothing, answers. */
        public static final Declarations NONE = new Declarations(Map.of(), List.of());

        /**
         * Copies both, sorts the documents and keeps each once, and checks that a read with an unreadable document carries
         * no node.
         *
         * @param nodes the declared nodes
         * @param unreadable the documents that cannot be read
         * @throws IllegalArgumentException when both are non-empty: no node is served unless every document reads
         */
        public Declarations {
            nodes = Map.copyOf(Objects.requireNonNull(nodes, "nodes"));
            unreadable = Objects.requireNonNull(unreadable, "unreadable").stream()
                    .distinct()
                    .sorted()
                    .toList();
            if (!nodes.isEmpty() && !unreadable.isEmpty()) {
                throw new IllegalArgumentException("no node is declared when a graph document cannot be read");
            }
        }

        /**
         * The declarations of graph documents that cannot all be read: no node.
         *
         * @param documents the pack-relative paths of the documents that cannot be read, at least one
         * @return the declarations, the documents sorted and each once
         * @throws IllegalArgumentException when there is no document
         */
        public static Declarations unreadable(List<String> documents) {
            if (documents.isEmpty()) {
                throw new IllegalArgumentException("at least one document cannot be read");
            }
            return new Declarations(Map.of(), documents);
        }

        /**
         * The node one URN declares.
         *
         * @param urn the node's bare URN
         * @return its provenance and tags; {@link NodeAttribution#NONE} when it declares neither, is not declared, or a
         *     graph document cannot be read
         */
        public NodeAttribution of(Urn urn) {
            return nodes.getOrDefault(urn, NodeAttribution.NONE);
        }

        /**
         * Whether the node of an artifact cannot be known: a graph document of the pack cannot be read, and it may hold
         * the first declaration.
         *
         * @return true when a document cannot be read
         */
        public boolean indeterminate() {
            return !unreadable.isEmpty();
        }
    }

    /**
     * What one pack's graph shards declare for each of their nodes that declares a provenance or tags.
     *
     * @param pack the pack's identity
     * @param unreadable whether a graph document that cannot be read refuses the read or leaves it without nodes
     * @return the declared nodes; when a graph document cannot be read and {@code unreadable} is
     *     {@link Unreadable#DECLARES_NOTHING}, no node and the pack-relative paths of the documents that cannot be read
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when {@code unreadable} is
     *     {@link Unreadable#REFUSES} and a graph document of the pack cannot be read
     */
    Declarations declared(PackIdentifier pack, Unreadable unreadable);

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
        return declared(pack, Unreadable.REFUSES).nodes();
    }

    /**
     * What one pack's graph shards declare when every graph document of the pack reads, for a read that judges only the
     * artifact it names (the pack-scoped item read; operator ruling of 2026-11-04): a graph document that cannot be read
     * is never a refusal, and the read then serves no node and learns, from the same read, which documents cannot be
     * read, so it can say why it serves none.
     *
     * @param pack the pack's identity
     * @return the declared nodes; when a graph document of the pack cannot be read, none, and the documents that cannot
     *     be read
     */
    default Declarations nodesWhenAllRead(PackIdentifier pack) {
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
