package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.RegistrationJobs.Staged;
import ai.speckitty.charter.packs.application.RegistrationJobs.Stager;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * What stages a source for the registration job (FR-004, IC-05): the fetcher of the request's kind, which writes the tree
 * into the job's staging directory, and then the one check that is the source's own, that the name the fetched
 * descriptor declares is the target {@code packId} ({@code name_mismatch}). The tree reaches the job unchanged, with
 * that name required of it ({@link StagedPack#declaring}): the registration checks it once it has read and judged the
 * tree, so the tree is read and judged once, as an upload is (#554, F8). A kind no fetcher serves, or whose fetcher is
 * not available, is unavailable.
 */
public final class PackSourceStagers {

    private final Map<PackSourceKind, PackSourceFetcher> fetchers = new EnumMap<>(PackSourceKind.class);
    /**
     * Stagers over the fetchers of the kinds that are built.
     *
     * @param fetchers the fetchers, one per kind
     * @throws IllegalArgumentException when two fetchers serve one kind
     */
    public PackSourceStagers(Collection<PackSourceFetcher> fetchers) {
        for (PackSourceFetcher fetcher : fetchers) {
            if (this.fetchers.putIfAbsent(fetcher.kind(), fetcher) != null) {
                throw new IllegalArgumentException(
                        "two fetchers serve the source kind " + fetcher.kind().wire());
            }
        }
    }

    /**
     * The fetcher of a kind.
     *
     * @param kind the kind
     * @return the fetcher; empty when the kind is not built, or its fetcher says it is not available (NFR-011)
     */
    public Optional<PackSourceFetcher> fetcherFor(PackSourceKind kind) {
        return Optional.ofNullable(fetchers.get(kind)).filter(PackSourceFetcher::available);
    }

    /**
     * Why a kind is not served, for the detail of the {@code 503 pack_source_unavailable}: the reason its fetcher gives
     * when it is built but not available (a git source without a usable git), else that it is not available.
     *
     * @param kind the kind
     * @return the detail
     */
    public String unavailableReason(PackSourceKind kind) {
        PackSourceFetcher fetcher = fetchers.get(kind);
        return fetcher == null
                ? "The " + kind.wire() + " source is not available in this service."
                : fetcher.unavailableReason();
    }

    /**
     * The stager of a request: it runs in the job, outside every lock.
     *
     * @param request the source as the request named it
     * @param target the target pack id the fetched pack's name must equal
     * @return the stager
     * @throws CharterRefusal {@code pack_source_unavailable} when no fetcher serves the kind
     */
    public Stager stagerFor(PackSourceRequest request, String target) {
        PackSourceFetcher fetcher = fetcherFor(request.kind())
                .orElseThrow(() ->
                        new CharterRefusal(RefusalCode.PACK_SOURCE_UNAVAILABLE, unavailableReason(request.kind())));
        return directory -> {
            Staged staged = fetcher.fetch(request, directory);
            return new Staged(staged.pack().declaring(target), staged.source());
        };
    }
}
