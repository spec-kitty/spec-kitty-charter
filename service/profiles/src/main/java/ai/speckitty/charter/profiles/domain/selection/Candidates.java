package ai.speckitty.charter.profiles.domain.selection;

import ai.speckitty.charter.profiles.domain.AgentProfile;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What selection chooses from, all in force under one activation (ADR-0069 decision 4, ADR-0078).
 *
 * @param candidates the non-enhancer profiles in force, in any order
 * @param pin the pin of the asked role, or empty
 * @param pinnedSpecializationIds the ids of the pinned profile's in-force specializations; empty without a pin
 * @param fallback the fallback profile in force, or empty
 */
public record Candidates(
        List<SelectionCandidate> candidates,
        Optional<Pin> pin,
        Set<String> pinnedSpecializationIds,
        Optional<SelectionCandidate> fallback) {

    /**
     * The role's pin (ADR-0078 decision 3): the pinned profile as the closure holds it, whether or not it is in force.
     * Selection reads its declared performer: a pin to a human keeps the role with a human (ADR-0078 decision 4,
     * #707, #713).
     *
     * @param profile the pinned profile
     */
    public record Pin(AgentProfile profile) {

        /**
         * Checks the profile.
         *
         * @param profile the pinned profile
         */
        public Pin {
            Objects.requireNonNull(profile, "profile");
        }

        /**
         * The pinned profile's id.
         *
         * @return its id
         */
        public String profileId() {
            return profile.id().value();
        }
    }

    /**
     * Copies the collections.
     *
     * @param candidates the profiles in force
     * @param pin the pin, or empty
     * @param pinnedSpecializationIds the pinned profile's in-force specializations
     * @param fallback the fallback, or empty
     * @throws IllegalArgumentException when specializations are given without a pin
     */
    public Candidates {
        candidates = List.copyOf(candidates);
        Objects.requireNonNull(pin, "pin");
        pinnedSpecializationIds = Set.copyOf(pinnedSpecializationIds);
        Objects.requireNonNull(fallback, "fallback");
        if (pin.isEmpty() && !pinnedSpecializationIds.isEmpty()) {
            throw new IllegalArgumentException("Pinned specializations need a pin.");
        }
    }

    /**
     * Candidates with no pin.
     *
     * @param candidates the profiles in force
     * @param fallback the fallback, or empty
     * @return the candidates
     */
    public static Candidates unpinned(List<SelectionCandidate> candidates, Optional<SelectionCandidate> fallback) {
        return new Candidates(candidates, Optional.empty(), Set.of(), fallback);
    }

    /**
     * Whether a candidate is the pinned profile.
     *
     * @param candidate the candidate
     * @return {@code true} when the role is pinned to it
     */
    boolean isPinned(SelectionCandidate candidate) {
        return pin.map(Pin::profileId).filter(candidate.profileId()::equals).isPresent();
    }

    /**
     * Whether a candidate specializes the pinned profile.
     *
     * @param candidate the candidate
     * @return {@code true} when it is an in-force specialization of the pinned profile
     */
    boolean isPinnedSpecialization(SelectionCandidate candidate) {
        return pinnedSpecializationIds.contains(candidate.profileId());
    }

    /**
     * Whether the role is pinned to a human-performed profile.
     *
     * @return {@code true} when the pinned profile is human-performed
     */
    boolean pinnedToHuman() {
        return pin.map(Pin::profile).filter(AgentProfile::humanPerformed).isPresent();
    }
}
