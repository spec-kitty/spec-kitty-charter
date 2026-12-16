package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.activations.domain.ActionContext.AppliesThrough;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What {@code getEffectiveActionContext} answers (IC-11, FR-019, rule E16 as amended by FR-008), assembled from the
 * {@link EffectiveSet} and what the walk reached under the ownership rule: the artifacts that apply to the action, sorted
 * by URN, each as the effective list gives it with the part of the rule that lists it (FR-009); the enhancers in force of
 * each node; the tensions in force between two artifacts the context lists in force (ADR-0045 decision 10); and the
 * skipped report.
 *
 * @param artifacts the listed artifacts in URN order: those in force, then each suggestion among them by its URN
 * @param enhancements the enhancers in force of the step and of each listed artifact in force
 * @param tensions the tensions in force whose two sides the context lists in state active, in (source, target) order;
 *     a suggestion never counts as a side
 * @param skipped the skipped report, whose {@code missionTypeNotInForce} is the mission type itself when it is not in force
 */
public record EffectiveContext(
        List<Item> artifacts,
        List<Enhancement> enhancements,
        List<TensionSnapshot> tensions,
        EffectiveSkippedReport skipped) {

    /**
     * One artifact of the context: the artifact as the effective list gives it, and the part of the ownership rule that
     * lists it for this action. A suggestion carries its candidate's.
     *
     * @param artifact the artifact, as the effective list gives it
     * @param appliesThrough the part of the rule that lists it
     */
    public record Item(EffectiveArtifact artifact, AppliesThrough appliesThrough) {

        /**
         * Checks the fields.
         *
         * @param artifact the artifact
         * @param appliesThrough the part of the rule that lists it
         */
        public Item {
            Objects.requireNonNull(artifact, "artifact");
            Objects.requireNonNull(appliesThrough, "appliesThrough");
        }
    }

    /**
     * A node of the context and the enhancers in force that enhance it.
     *
     * @param target the step, or a listed artifact
     * @param enhancedBy the enhancers in force, sorted by kind and id whatever order they are given in
     */
    public record Enhancement(NodeRef target, List<ArtifactRef> enhancedBy) {

        /**
         * Checks and copies the fields.
         *
         * @param target the enhanced node
         * @param enhancedBy its enhancers
         */
        public Enhancement {
            Objects.requireNonNull(target, "target");
            enhancedBy = Objects.requireNonNull(enhancedBy, "enhancedBy").stream()
                    .sorted()
                    .toList();
        }
    }

    /**
     * Checks and copies the fields.
     *
     * @param artifacts the listed artifacts
     * @param enhancements the enhancements
     * @param tensions the tensions among the listed artifacts in force
     * @param skipped the skipped report
     */
    public EffectiveContext {
        artifacts = List.copyOf(Objects.requireNonNull(artifacts, "artifacts"));
        enhancements = List.copyOf(Objects.requireNonNull(enhancements, "enhancements"));
        tensions = List.copyOf(Objects.requireNonNull(tensions, "tensions"));
        Objects.requireNonNull(skipped, "skipped");
    }

    /**
     * The context of an action.
     *
     * @param set the effective set of the activation
     * @param walked what the walk reached from the action's step
     * @param missionType the mission type of the action
     * @param step the action's step
     * @param inForce the tensions in force of the activation, in (source, target) order
     * @return the context; for a mission type not in force it lists nothing, no tension, and names the mission type itself
     *     in the skipped report's {@code missionTypeNotInForce}, as an action context's report does
     * @throws IllegalStateException when the walk lists an artifact the set does not hold
     */
    public static EffectiveContext of(
            EffectiveSet set,
            ActionContext walked,
            ArtifactRef missionType,
            NodeRef step,
            List<TensionSnapshot> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        if (!walked.missionTypeInForce()) {
            return new EffectiveContext(
                    List.of(), List.of(), List.of(), set.skipped().withMissionTypeNotInForce(List.of(missionType)));
        }
        return listed(set, walked, Optional.of(step), inForce, set.skipped().withMissionTypeNotInForce(List.of()));
    }

    /**
     * The consultation context of an activation (ADR-0088): what applies with no mission stated, assembled as
     * {@link #of} assembles an action's. It starts from no step, so no enhancement names one, and its skipped report is
     * the activation's own, unchanged: no mission type is asked about.
     *
     * @param set the effective set of the activation
     * @param walked what the consultation reached ({@link ActionContext#consulted})
     * @param inForce the tensions in force of the activation, in (source, target) order
     * @return the context
     * @throws IllegalStateException when the walk lists an artifact the set does not hold
     */
    public static EffectiveContext consulted(EffectiveSet set, ActionContext walked, List<TensionSnapshot> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        return listed(set, walked, Optional.empty(), inForce, set.skipped());
    }

    /**
     * The consultation context of a statement that may name a mission type and its action (ADR-0088): as
     * {@link #consulted(EffectiveSet, ActionContext, List)}, with the walked step's enhancers when an action was walked,
     * and the skipped report naming the stated mission type in {@code missionTypeNotInForce} when it is out of force, as
     * an action context's report names it.
     *
     * @param set the effective set of the activation
     * @param walked what the consultation reached
     * @param step the stated action's step, when the action was walked
     * @param missionTypeNotInForce the stated mission type, when it is held and out of force
     * @param inForce the tensions in force of the activation, in (source, target) order
     * @return the context
     * @throws IllegalStateException when the walk lists an artifact the set does not hold
     */
    public static EffectiveContext consulted(
            EffectiveSet set,
            ActionContext walked,
            Optional<NodeRef> step,
            Optional<ArtifactRef> missionTypeNotInForce,
            List<TensionSnapshot> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        EffectiveSkippedReport skipped = missionTypeNotInForce
                .map(type -> set.skipped().withMissionTypeNotInForce(List.of(type)))
                .orElse(set.skipped());
        return listed(set, walked, step, inForce, skipped);
    }

    /**
     * The artifacts in force (state active, no suggestion) the context lists: the ones a tension may stand between,
     * and the ones a consultation's {@code notListed} leaves out.
     *
     * @return the listed artifacts in force, as references
     */
    public Set<ArtifactRef> listedInForce() {
        return artifacts.stream()
                .map(Item::artifact)
                .filter(artifact -> artifact.state() == EffectiveSet.State.ACTIVE
                        && artifact.suggestion().isEmpty())
                .map(EffectiveArtifact::ref)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static EffectiveContext listed(
            EffectiveSet set,
            ActionContext walked,
            Optional<NodeRef> step,
            List<TensionSnapshot> inForce,
            EffectiveSkippedReport skipped) {
        Map<ArtifactRef, EffectiveArtifact> byRef = new HashMap<>();
        set.artifacts().forEach(artifact -> byRef.put(artifact.ref(), artifact));
        List<Item> artifacts = Stream.concat(
                        walked.entries().stream()
                                .map(entry -> new Item(inForce(byRef, entry.ref()), entry.appliesThrough())),
                        walked.suggestionCandidates().stream()
                                .flatMap(candidate -> set
                                        .suggested(candidate.ref(), candidate.when(), candidate.reason())
                                        .map(suggestion -> new Item(suggestion, candidate.appliesThrough()))
                                        .stream()))
                .sorted(Comparator.comparing(item -> item.artifact().ref().urn(), ActivationDocument.CODE_POINT_ORDER))
                .toList();
        Set<NodeRef> active = artifacts.stream()
                .map(Item::artifact)
                .filter(artifact -> artifact.state() == EffectiveSet.State.ACTIVE
                        && artifact.suggestion().isEmpty())
                .map(artifact -> NodeRef.of(artifact.ref()))
                .collect(Collectors.toSet());
        List<TensionSnapshot> tensions =
                inForce.stream().filter(tension -> tension.between(active)).toList();
        return new EffectiveContext(artifacts, enhancements(walked, step), tensions, skipped);
    }

    private static EffectiveArtifact inForce(Map<ArtifactRef, EffectiveArtifact> byRef, ArtifactRef ref) {
        EffectiveArtifact artifact = byRef.get(ref);
        if (artifact == null) {
            throw new IllegalStateException("The walk lists " + ref.urn() + ", which the effective set does not hold.");
        }
        return artifact;
    }

    /** The enhancers in force of the step, when the context starts from one, and of each listed artifact, by node. */
    private static List<Enhancement> enhancements(ActionContext walked, Optional<NodeRef> step) {
        Stream<Enhancement> ofStep = step.stream().map(node -> new Enhancement(node, walked.stepEnhancedBy()));
        Stream<Enhancement> ofArtifacts =
                walked.entries().stream().map(entry -> new Enhancement(NodeRef.of(entry.ref()), entry.enhancedBy()));
        return Stream.concat(ofStep, ofArtifacts)
                .filter(enhancement -> !enhancement.enhancedBy().isEmpty())
                .sorted(Comparator.comparing(Enhancement::target))
                .toList();
    }
}
