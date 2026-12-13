package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.Urn;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What an activation document asks of the in-force resolution (FR-013 to FR-016): its selection, its deny entries and its
 * version pins, as plain values. The resolution lives in {@code packs}, since each of its strata
 * walks edges (C-002), and the {@code activations} slice reaches it only through the port, so nothing here names a
 * document type.
 *
 * @param selected the ids the document selects, of every kind, mission types included (one kind model, IC-20)
 * @param deactivated the ids the document denies, of every kind
 * @param pins the version pins of the document, by configured pack id. The resolution carries them and never consults
 *     them: a pin decides which packs compose, upstream of the merged closure, and the {@code pinNotHeld} report is the
 *     adapter's (B1)
 */
public record InForceRequest(Set<Urn> selected, Set<Urn> deactivated, Map<String, String> pins) {

    /** A request that selects nothing, denies nothing and pins no pack. */
    public static final InForceRequest NOTHING = new InForceRequest(Set.of(), Set.of(), Map.of());

    /**
     * Checks and copies the fields.
     *
     * @param selected the selected ids
     * @param deactivated the denied ids
     * @param pins the version pins by configured pack id
     */
    public InForceRequest {
        selected = Collections.unmodifiableSet(new LinkedHashSet<>(Objects.requireNonNull(selected, "selected")));
        deactivated =
                Collections.unmodifiableSet(new LinkedHashSet<>(Objects.requireNonNull(deactivated, "deactivated")));
        pins = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(pins, "pins")));
    }

    /**
     * The request with a selection.
     *
     * @param urns the ids to select
     * @return a request that selects them and asks nothing else
     */
    public static InForceRequest selecting(Set<Urn> urns) {
        return new InForceRequest(urns, Set.of(), Map.of());
    }
}
