package ai.speckitty.charter.profiles.domain.selection;

import ai.speckitty.charter.profiles.domain.AgentProfile;
import java.util.Objects;
import java.util.Optional;

/**
 * An agent profile that selection may answer (ADR-0069 decision 4, ADR-0078): an in-force, non-enhancer candidate, or
 * the fallback the closure holds.
 *
 * @param profile the profile, as authored: selection reads its declared fields only, never inherited ones
 * @param pack the pack that holds it
 * @param closurePosition its pack's position in the activation's closure; orders a tie
 * @param depth the length of its longest in-force {@code specializes_from} chain; 0 for a root
 * @param applicable its mark in the asked environment, as the effective reads mark it (I-1 §3.1, L22)
 * @param replacedBy the id of the agent profile that overrides it with conditions and replaces it in the asked
 *     environment (L22's {@code replacedBy}); empty unless the mark is inapplicable for that reason
 */
public record SelectionCandidate(
        AgentProfile profile,
        String pack,
        int closurePosition,
        int depth,
        Applicable applicable,
        Optional<String> replacedBy) {

    /**
     * Checks the parts.
     *
     * @param profile the profile
     * @param pack the pack that holds it
     * @param closurePosition its pack's closure position, 0 or above
     * @param depth its longest in-force chain, 0 or above
     * @param applicable its mark
     * @param replacedBy the profile that replaces it here
     * @throws IllegalArgumentException when the position or the depth is negative, or a replaced candidate is not
     *     inapplicable
     */
    public SelectionCandidate {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(applicable, "applicable");
        Objects.requireNonNull(replacedBy, "replacedBy");
        if (closurePosition < 0 || depth < 0) {
            throw new IllegalArgumentException("A candidate's closure position and depth must not be negative.");
        }
        if (replacedBy.isPresent() && applicable != Applicable.INAPPLICABLE) {
            throw new IllegalArgumentException("A candidate an overrider replaces is inapplicable.");
        }
    }

    /**
     * A candidate no overrider replaces.
     *
     * @param profile the profile
     * @param pack the pack that holds it
     * @param closurePosition its pack's closure position, 0 or above
     * @param depth its longest in-force chain, 0 or above
     * @param applicable its mark
     */
    public SelectionCandidate(
            AgentProfile profile, String pack, int closurePosition, int depth, Applicable applicable) {
        this(profile, pack, closurePosition, depth, applicable, Optional.empty());
    }

    /**
     * The profile's id.
     *
     * @return the profile id
     */
    public String profileId() {
        return profile.id().value();
    }
}
