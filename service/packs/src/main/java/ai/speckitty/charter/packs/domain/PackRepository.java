package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;
import java.util.Objects;

/** The aggregating port that fetches a whole {@link Pack}: descriptor, readable tactics and read violations. */
public interface PackRepository {

    /**
     * A pack and the nodes its graph documents declare, from one read of those documents.
     *
     * @param pack the pack aggregate, as {@link #load} assembles it
     * @param declarations the nodes, as {@link PackNodeRepository#declared} answers them
     */
    record Loaded(Pack pack, PackNodeRepository.Declarations declarations) {

        /** Requires both parts. */
        public Loaded {
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(declarations, "declarations");
        }
    }

    /**
     * Loads the pack. Partial-tolerant: an element that cannot be read is left out and reported through
     * {@link Pack#violations()} (the single owner of read violations), and the rest of the pack is still returned.
     *
     * @param pack the pack's identity
     * @return the pack aggregate
     */
    Pack load(PackIdentifier pack);

    /**
     * All readable tactics of a pack. Defaults to the aggregate's tactics; a storage edge may override it with a
     * point-wise read that does not assemble the whole aggregate.
     *
     * @param pack the pack's identity
     * @return the readable tactics, in a stable order
     */
    default List<Tactic> tacticsOf(PackIdentifier pack) {
        return load(pack).tactics();
    }

    /**
     * Loads the pack and the nodes its graph documents declare from one read of those documents: what {@link #load}
     * and {@link PackNodeRepository#declared} answer, so a read that serves an entity and its node (#769) parses the
     * pack's graph documents once. The entity load stays lenient; the nodes follow {@code unreadable}.
     *
     * @param pack the pack's identity
     * @param unreadable whether a graph document that cannot be read refuses the read or leaves it without nodes
     * @return the pack and its declarations
     */
    Loaded loadDeclared(PackIdentifier pack, PackNodeRepository.Unreadable unreadable);
}
