package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * What a consultation lists and reports (ADR-0088), as the activations slice reads it from the packs slice's walk: the
 * listing of the stated context ({@link ActionContext}, whose {@code missionTypeInForce} is always true, since the
 * project part always runs), the stated mission type and profile that the activation holds out of force, and the roots
 * in force that are scoped only to actions and mission types the consultation did not state. It names artifacts, never
 * states: the {@link EffectiveSet} judges them, as it judges an action context.
 *
 * @param listing the artifacts the stated context lists, with the candidates for a suggestion
 * @param notInForce the stated mission type and the stated profile held out of force, in that order
 * @param scopedElsewhere the in-force roots scoped only elsewhere, in URN order
 * @param unadopted the held artifacts out of force that a listed artifact requires, in URN order
 */
public record Consultation(
        ActionContext listing,
        List<ArtifactRef> notInForce,
        List<ScopedElsewhere> scopedElsewhere,
        List<UnadoptedRequirement> unadopted) {

    /**
     * What a consultation states: any combination of a mission type, an action of it and an agent profile, none
     * required. An action is named within its mission type, so it needs one.
     *
     * @param missionType the stated mission type, if any
     * @param action the stated action of the mission type, if any
     * @param profile the stated agent profile's id, if any
     */
    public record Statement(Optional<String> missionType, Optional<String> action, Optional<String> profile) {

        /**
         * Checks the fields.
         *
         * @param missionType the mission type
         * @param action the action
         * @param profile the profile
         * @throws IllegalArgumentException when an action is stated without its mission type
         */
        public Statement {
            Objects.requireNonNull(missionType, "missionType");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(profile, "profile");
            if (action.isPresent() && missionType.isEmpty()) {
                throw new IllegalArgumentException(
                        "an action is named within its mission type: state the mission type");
            }
        }
    }

    /**
     * A root in force that the consultation does not list, and the actions and mission types that scope it.
     *
     * @param ref the directive, tactic or paradigm
     * @param scopedBy its scope owners' URNs, {@code action:<missionType>/<action>} or {@code mission_type:<id>}, in
     *     code point order
     */
    public record ScopedElsewhere(ArtifactRef ref, List<String> scopedBy) {

        /**
         * Checks and copies the fields.
         *
         * @param ref the artifact
         * @param scopedBy its scope owners
         */
        public ScopedElsewhere {
            Objects.requireNonNull(ref, "ref");
            scopedBy = List.copyOf(Objects.requireNonNull(scopedBy, "scopedBy"));
            if (scopedBy.isEmpty()) {
                throw new IllegalArgumentException("a root scoped elsewhere has a scope owner: " + ref);
            }
        }
    }

    /**
     * An artifact the closure holds and the activation does not put in force that a listed artifact requires: listed
     * nowhere else, so the consultation names it rather than drop it without a trace.
     *
     * @param ref the required artifact
     * @param requiredBy the URNs of the listed artifacts that require it, in code point order
     */
    public record UnadoptedRequirement(ArtifactRef ref, List<String> requiredBy) {

        /**
         * Checks and copies the fields.
         *
         * @param ref the required artifact
         * @param requiredBy the listed artifacts that require it
         */
        public UnadoptedRequirement {
            Objects.requireNonNull(ref, "ref");
            requiredBy = List.copyOf(Objects.requireNonNull(requiredBy, "requiredBy"));
        }
    }

    /**
     * The standing of an artifact asked by name toward the consultation: the first that holds, in declaration order.
     * Each says what the actor may take it for; none is a verdict on the work.
     */
    public enum Standing {
        /** The consultation lists it in force: governance that applies to the stated context. */
        LISTED("listed"),
        /** The consultation lists it as a suggestion: material a listed artifact suggests, not adopted. */
        SUGGESTED("suggested"),
        /** In force, and scoped only to actions or mission types the consultation did not state. */
        SCOPED_ELSEWHERE("scoped_elsewhere"),
        /** In force, and reached by no part of the stated context. */
        IN_FORCE_UNREACHED("in_force_unreached"),
        /** Held by the closure and not in force: available material, which binds nothing. */
        NOT_IN_FORCE("not_in_force"),
        /** Held by no pack of the closure: not available under this activation. */
        NOT_HELD("not_held");

        private final String token;

        Standing(String token) {
            this.token = token;
        }

        /**
         * The value the contract spells ({@code GuidanceConsultation.standing}).
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /**
     * Checks and copies the fields.
     *
     * @param listing the listing
     * @param notInForce the stated dimensions out of force
     * @param scopedElsewhere the roots scoped elsewhere
     * @param unadopted the requirements of the listing not adopted
     */
    public Consultation {
        Objects.requireNonNull(listing, "listing");
        notInForce = List.copyOf(Objects.requireNonNull(notInForce, "notInForce"));
        scopedElsewhere = List.copyOf(Objects.requireNonNull(scopedElsewhere, "scopedElsewhere"));
        unadopted = List.copyOf(Objects.requireNonNull(unadopted, "unadopted"));
    }

    /**
     * A consultation that lists nothing and reports nothing: the answer of a session that holds no closure.
     *
     * @return the empty consultation
     */
    public static Consultation empty() {
        return new Consultation(ActionContext.notInForce(), List.of(), List.of(), List.of());
    }

    /**
     * Whether the consultation stated a mission type that the activation holds out of force, so that neither its part nor
     * its action's was walked.
     *
     * @return whether {@link #notInForce()} names a mission type
     */
    public boolean missionTypeOutOfForce() {
        return notInForce.stream().anyMatch(ref -> ref.kind() == ArtifactKind.MISSION_TYPE);
    }

    /**
     * The standing of an artifact asked by name, judged against the answer's listing, this consultation's roots scoped
     * elsewhere and the effective set, in that order.
     *
     * @param asked the artifact asked
     * @param answered the consultation's listing as the effective set states it
     * @param set the effective set of the activation
     * @return its standing
     */
    public Standing standingOf(ArtifactRef asked, EffectiveContext answered, EffectiveSet set) {
        Objects.requireNonNull(asked, "asked");
        Optional<EffectiveArtifact> listed = answered.artifacts().stream()
                .map(EffectiveContext.Item::artifact)
                .filter(artifact -> artifact.ref().equals(asked))
                .findFirst();
        if (listed.isPresent()) {
            return listed.get().suggestion().isPresent() ? Standing.SUGGESTED : Standing.LISTED;
        }
        if (scopedElsewhere.stream().anyMatch(root -> root.ref().equals(asked))) {
            return Standing.SCOPED_ELSEWHERE;
        }
        return set.artifacts().stream()
                .filter(artifact -> artifact.ref().equals(asked))
                .findFirst()
                .map(artifact -> artifact.state() == State.ACTIVE ? Standing.IN_FORCE_UNREACHED : Standing.NOT_IN_FORCE)
                .orElse(Standing.NOT_HELD);
    }
}
