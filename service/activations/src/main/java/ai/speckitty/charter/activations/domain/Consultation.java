package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What a consultation lists and reports (ADR-0088), as the activations slice reads it from the packs slice's walk: the
 * listing of the stated context ({@link ActionContext}), whether a stated mission type is in force, the artifacts in
 * force the listing leaves out with their scope owners, and the requirements of the listing the activation does not
 * adopt. It names artifacts, never states: the {@link EffectiveSet} judges them, as it judges an action context.
 *
 * @param listing the artifacts the stated context lists, with the candidates for a suggestion and the walked step's
 *     enhancers
 * @param missionTypeInForce false exactly when a stated mission type is out of force, so neither its part nor its
 *     action's ran
 * @param notListed the artifacts in force the listing leaves out, but the stated profile, in URN order
 * @param reportedEnhancers the enhancers in force the answer reports in its enhancements and does not list, each with
 *     the owners the consultation did not walk, in URN order. They are not left out and not counted; one asked by name
 *     takes its standing from here, so an enhancer an unwalked action scopes reads in force elsewhere, as an artifact
 *     left out does
 * @param unadopted the held artifacts out of force that a listed artifact requires, in URN order
 */
public record Consultation(
        ActionContext listing,
        boolean missionTypeInForce,
        List<NotListed> notListed,
        List<NotListed> reportedEnhancers,
        List<UnadoptedRequirement> unadopted) {

    private static final Consultation EMPTY =
            new Consultation(ActionContext.notInForce(), true, List.of(), List.of(), List.of());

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
     * An artifact in force the consultation does not list, and the actions and mission types that scope it.
     *
     * @param ref the artifact
     * @param scopedBy its scope owners' URNs in code point order; empty when no action and no mission type scopes it
     */
    public record NotListed(ArtifactRef ref, List<String> scopedBy) {

        /**
         * Checks and copies the fields.
         *
         * @param ref the artifact
         * @param scopedBy its scope owners
         */
        public NotListed {
            Objects.requireNonNull(ref, "ref");
            scopedBy = List.copyOf(Objects.requireNonNull(scopedBy, "scopedBy"));
        }

        /**
         * Its standing: in force elsewhere when an action or a mission type scopes it, else in force.
         *
         * @return the standing
         */
        public Standing standing() {
            return scopedBy.isEmpty() ? Standing.IN_FORCE : Standing.IN_FORCE_ELSEWHERE;
        }
    }

    /**
     * An artifact the closure holds and the activation does not put in force that a listed artifact requires.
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
     * How an artifact stands toward a consultation: the first that holds, in declaration order. Each says what the actor
     * may take it for; none is a verdict on the work.
     */
    public enum Standing {
        /** Listed in force, and it pertains in the stated environment: governance a stated dimension reaches. */
        APPLICABLE("applicable"),
        /** Listed in force, and its applicability mark is inapplicable in the stated environment (it stays in force). */
        INAPPLICABLE("inapplicable"),
        /** Listed in force, and its applicability mark is undetermined in the stated environment. */
        UNDETERMINED("undetermined"),
        /** Listed as a suggestion: available material a listed artifact suggests, not adopted. */
        AVAILABLE_SUGGESTED("available_suggested"),
        /** In force, and scoped only to actions or mission types not stated, or stated and out of force. */
        IN_FORCE_ELSEWHERE("in_force_elsewhere"),
        /** In force, scoped to no action and no mission type, and reached by nothing stated. */
        IN_FORCE("in_force"),
        /** Held by the closure and not in force: available material, which binds nothing. */
        AVAILABLE("available"),
        /** Held by no pack of the closure: not available under this activation. */
        NOT_AVAILABLE("not_available");

        private final String token;

        Standing(String token) {
            this.token = token;
        }

        /**
         * The value the contract spells ({@code ArtifactStanding.standing}).
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /**
     * An artifact asked by name and how it stands.
     *
     * @param ref the artifact asked
     * @param standing its standing
     * @param scopedBy its scope owners when it is in force elsewhere; empty otherwise
     */
    public record Judged(ArtifactRef ref, Standing standing, List<String> scopedBy) {

        /**
         * Checks and copies the fields.
         *
         * @param ref the artifact
         * @param standing its standing
         * @param scopedBy its scope owners
         */
        public Judged {
            Objects.requireNonNull(ref, "ref");
            Objects.requireNonNull(standing, "standing");
            scopedBy = List.copyOf(Objects.requireNonNull(scopedBy, "scopedBy"));
        }
    }

    /**
     * Checks and copies the fields.
     *
     * @param listing the listing
     * @param missionTypeInForce whether a stated mission type is in force
     * @param notListed the artifacts in force not listed
     * @param reportedEnhancers the enhancers reported beside the listing
     * @param unadopted the requirements of the listing not adopted
     */
    public Consultation {
        Objects.requireNonNull(listing, "listing");
        notListed = List.copyOf(Objects.requireNonNull(notListed, "notListed"));
        reportedEnhancers = List.copyOf(Objects.requireNonNull(reportedEnhancers, "reportedEnhancers"));
        unadopted = List.copyOf(Objects.requireNonNull(unadopted, "unadopted"));
    }

    /**
     * A consultation that lists nothing and reports nothing: the answer of a session that holds no closure.
     *
     * @return the empty consultation
     */
    public static Consultation empty() {
        return EMPTY;
    }

    /**
     * The standing of an artifact asked by name, judged against the answer's items, the artifacts in force the
     * consultation leaves out, and the effective set, in that order. A stated profile or mission type is a dimension,
     * not an item: it is neither listed nor left out, so in force it reads in force. A listed item in force reads
     * applicable, inapplicable or undetermined by its applicability outcome in the read's environment, applicable when
     * the read marks it with none.
     *
     * @param asked the artifact asked
     * @param answered the consultation's listing as the effective set states it
     * @param set the effective set of the activation
     * @param outcomeOf the applicability outcome of an item in force in the read's environment, empty when unmarked
     * @return its standing, with its scope owners when it is in force elsewhere
     */
    public Judged judge(
            ArtifactRef asked,
            EffectiveContext answered,
            EffectiveSet set,
            Function<ArtifactRef, Optional<Applicability.Outcome>> outcomeOf) {
        Objects.requireNonNull(asked, "asked");
        Objects.requireNonNull(outcomeOf, "outcomeOf");
        Optional<EffectiveArtifact> listed = answered.artifacts().stream()
                .map(EffectiveContext.Item::artifact)
                .filter(artifact -> artifact.ref().equals(asked))
                .findFirst();
        if (listed.isPresent()) {
            Standing standing = listed.get().suggestion().isPresent()
                    ? Standing.AVAILABLE_SUGGESTED
                    : outcomeOf.apply(asked).map(Consultation::standingOf).orElse(Standing.APPLICABLE);
            return new Judged(asked, standing, List.of());
        }
        // An artifact left out and an enhancer the answer reports are judged by one rule: its unwalked scope owners.
        Map<ArtifactRef, NotListed> leftOut = Stream.concat(notListed.stream(), reportedEnhancers.stream())
                .collect(Collectors.toMap(NotListed::ref, Function.identity(), (first, second) -> first));
        NotListed left = leftOut.get(asked);
        if (left != null) {
            return new Judged(asked, left.standing(), left.scopedBy());
        }
        Standing standing = set.artifacts().stream()
                .filter(artifact -> artifact.ref().equals(asked))
                .findFirst()
                .map(artifact -> artifact.state() == State.ACTIVE ? Standing.IN_FORCE : Standing.AVAILABLE)
                .orElse(Standing.NOT_AVAILABLE);
        return new Judged(asked, standing, List.of());
    }

    private static Standing standingOf(Applicability.Outcome outcome) {
        return switch (outcome) {
            case APPLICABLE -> Standing.APPLICABLE;
            case INAPPLICABLE -> Standing.INAPPLICABLE;
            case UNDETERMINED -> Standing.UNDETERMINED;
        };
    }
}
