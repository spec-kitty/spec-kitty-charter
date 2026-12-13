package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.activations.domain.ClosureSnapshot.PresetView;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Applies a preset to an activation document (ADR-0059 D6, ADR-0020 D6, FR-016), as a pure function:
 *
 * <ul>
 *   <li>By default a preset is additive (J3): each kind the preset lists gains its members in the document's
 *       {@code selected}, {@code mission_type} included, and every selection already there is kept. With
 *       {@code replace}, each kind the preset lists becomes exactly its members instead, a replacement scoped by kind
 *       the client chose. Either way a kind the preset does not list is left as it is, and so are {@code packs} and
 *       {@code languages}, which a preset never names.
 *   <li>A preset lists a key when it holds at least one member for it (A7). The packs read an absent list and an empty
 *       one alike, as an empty one, so an empty list counts as not listed and leaves the document's key untouched.
 *   <li>Without {@code force}, a member the document denies is not selected and its deny entry stays.
 *       With {@code force}, the deny entries of the preset's members are removed first (a deny list that empties is
 *       dropped), so the members are selected; they are the change's {@code cleared}.
 * </ul>
 *
 * <p>A preset never adds a deny entry, so applying one cannot break the floor its own must-have items set. A member the
 * closure does not hold (a stale preset) is selected as the preset says, and {@link DocumentRules} refuses the result
 * with {@code 422 activation_invalid}: a broken preset is a pack fault, not a silent skip.
 *
 * <p>{@code applied} and {@code cleared} are {@link ActivationChange#of}'s, so a replaced key's dropped ids are applied
 * too, as removed (A1), and a kind is never an entry. The skipped report is empty: a preset walks nothing.
 */
public final class PresetRules {

    private static final List<ArtifactKind> ACTIVATABLE = Arrays.stream(ArtifactKind.values())
            .filter(ArtifactKind::activatable)
            .toList();

    private PresetRules() {}

    /**
     * Applies a preset.
     *
     * @param before the stored document less the ids its closure no longer declares (ADR-0059 amendment A5)
     * @param preset the preset, from the activation's closure
     * @param force whether the deny entries of the preset's members are cleared
     * @param replace whether each kind the preset lists becomes exactly its members; when false they are added
     * @return the change
     */
    public static ActivationChange apply(ActivationDocument before, PresetView preset, boolean force, boolean replace) {
        ActivationDocument base = force ? withoutMemberDenies(before, preset) : before;
        ActivationDocument.Builder after = ActivationDocument.builder();
        after.packs(base.packs());
        base.languages().ifPresent(after::languages);
        base.deactivated().forEach(after::deactivated);
        ACTIVATABLE.forEach(kind -> selected(base, preset, kind, replace).ifPresent(ids -> after.selected(kind, ids)));
        return ActivationChange.of(before, after.build().document(), SkippedReport.empty());
    }

    /** The members of one kind the preset lists; empty when it lists none, which is not listing the kind (A7). */
    private static Set<String> members(PresetView preset, ArtifactKind kind) {
        return preset.members().getOrDefault(kind, Set.of());
    }

    private static ActivationDocument withoutMemberDenies(ActivationDocument document, PresetView preset) {
        ActivationDocument out = document;
        for (ArtifactKind kind : ACTIVATABLE) {
            for (String id : members(preset, kind)) {
                out = out.withoutDeny(kind, id);
            }
        }
        return out;
    }

    /** A kind's {@code selected} after the preset: untouched when it lists none, else its members added or in place. */
    private static Optional<? extends Collection<String>> selected(
            ActivationDocument document, PresetView preset, ArtifactKind kind, boolean replace) {
        Set<String> members = members(preset, kind);
        if (members.isEmpty()) {
            return document.selected(kind);
        }
        Set<String> denied = document.deactivated(kind);
        Set<String> ids = new TreeSet<>();
        if (!replace) {
            document.selected(kind).ifPresent(ids::addAll);
        }
        members.stream().filter(id -> !denied.contains(id)).forEach(ids::add);
        return Optional.of(ids);
    }
}
