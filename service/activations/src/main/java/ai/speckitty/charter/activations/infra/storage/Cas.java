package ai.speckitty.charter.activations.infra.storage;

import ai.speckitty.charter.activations.domain.ActivationRepository.CasResult;
import ai.speckitty.charter.activations.domain.ActivationRepository.DeleteResult;
import ai.speckitty.charter.activations.domain.ActivationRepository.Held;
import ai.speckitty.charter.activations.domain.Revision;
import ai.speckitty.charter.activations.domain.StoredActivation;
import java.util.Optional;

/**
 * The compare-and-set decisions both adapters share. Pure: each adapter calls them where its own atomicity holds (the
 * in-memory adapter inside {@code compute}, the file adapter under the id's lock) and carries out what they decide.
 */
final class Cas {

    private Cas() {}

    /**
     * Whether, and how, a replace writes.
     *
     * @param current what is stored under the id
     * @param expected the revision the caller read, or empty for the last writer wins
     * @param next the activation to store
     * @return {@code Written} when the write goes ahead, else {@code Stale} or {@code Missing}
     * @throws RuntimeException the read fault of a stored document that does not read, when a revision is expected:
     *     no revision names it, and the write fails closed
     */
    static CasResult replace(Held current, Optional<Revision> expected, StoredActivation next) {
        return switch (current) {
            case Held.Absent() -> expected.isPresent() ? new CasResult.Missing() : new CasResult.Written(next, true);
            case Held.Unreadable(RuntimeException fault) -> {
                if (expected.isPresent()) {
                    throw fault;
                }
                yield new CasResult.Written(next, false);
            }
            case Held.Present(StoredActivation stored) ->
                expected.filter(e -> !e.equals(stored.revision())).isPresent()
                        ? new CasResult.Stale(stored.revision())
                        : new CasResult.Written(next, false);
        };
    }

    /**
     * Whether a replace of a stored document that does not read writes ({@code If-Match: *} over it, #738).
     *
     * @param current what is stored under the id
     * @param next the activation to store
     * @return {@code Written} while the stored document does not read; {@code Stale} once one that reads is stored,
     *     {@code Missing} when nothing is
     */
    static CasResult replaceUnreadable(Held current, StoredActivation next) {
        return switch (current) {
            case Held.Absent() -> new CasResult.Missing();
            case Held.Unreadable _ -> new CasResult.Written(next, false);
            case Held.Present(StoredActivation stored) -> new CasResult.Stale(stored.revision());
        };
    }

    /**
     * Whether a delete goes ahead.
     *
     * @param current what is stored under the id
     * @param expected the revision the caller read, or empty for an unconditional delete
     * @return {@code Deleted} when the delete goes ahead, else {@code Stale} or {@code Missing}
     * @throws RuntimeException the read fault of a stored document that does not read, when a revision is expected
     */
    static DeleteResult delete(Held current, Optional<Revision> expected) {
        return switch (current) {
            case Held.Absent() -> new DeleteResult.Missing();
            case Held.Unreadable(RuntimeException fault) -> {
                if (expected.isPresent()) {
                    throw fault;
                }
                yield new DeleteResult.Deleted();
            }
            case Held.Present(StoredActivation stored) ->
                expected.filter(e -> !e.equals(stored.revision())).isPresent()
                        ? new DeleteResult.Stale(stored.revision())
                        : new DeleteResult.Deleted();
        };
    }
}
