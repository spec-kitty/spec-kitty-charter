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
        return listing(set, walked, Optional.of(step), inForce, set.skipped().withMissionTypeNotInForce(List.of()));
    }

    /**
     * The listing of a consultation (ADR-0088): the items, enhancements and tensions of the stated context, as
     * {@link #of} answers them for an action, from a walk that always lists, since its project part always runs. The
     * skipped report is the activation's, unchanged; the consultation reports its stated dimensions out of force itself.
     *
     * @param set the effective set of the activation
     * @param walked what the consultation's walk reached
     * @param step the stated action's step, when an action was walked; its enhancers in force are the walk's
     * @param inForce the tensions in force of the activation, in (source, target) order
     * @return the listing
     * @throws IllegalStateException when the walk lists an artifact the set does not hold
     */
    public static EffectiveContext ofConsultation(
            EffectiveSet set, ActionContext walked, Optional<NodeRef> step, List<TensionSnapshot> inForce) {
        Objects.requireNonNull(inForce, "inForce");
        return listing(set, walked, step, inForce, set.skipped());
    }

    private static EffectiveContext listing(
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

    /** The enhancers in force of the step and of each listed artifact that has one, by node. */
    private static List<Enhancement> enhancements(ActionContext walked, Optional<NodeRef> step) {
        Stream<Enhancement> ofStep = step.map(node -> new Enhancement(node, walked.stepEnhancedBy())).stream();
        Stream<Enhancement> ofArtifacts =
                walked.entries().stream().map(entry -> new Enhancement(NodeRef.of(entry.ref()), entry.enhancedBy()));
        return Stream.concat(ofStep, ofArtifacts)
                .filter(enhancement -> !enhancement.enhancedBy().isEmpty())
                .sorted(Comparator.comparing(Enhancement::target))
                .toList();
    }
}
