package ai.speckitty.charter.profiles.infra.activations;

import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.profiles.application.SelectionCandidates;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.SelectionCandidate;
import ai.speckitty.charter.profiles.domain.selection.StatedFact;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * The {@link SelectionCandidates} over the activations slice: it asks {@link EffectiveReadService#profileSelection}
 * for the candidates of a role, the pin and the fallback in force, each marked in the stated environment by the
 * activations slice's one evaluator (I-1 A2), and narrows each entity to the slice's own
 * {@link AgentProfile}. Each candidate keeps the pack the activation names as its holder, the winner's pack, never a
 * default. It decides nothing: the refusals, their order and the tag are the activations slice's, unchanged, and so is
 * the role a step names ({@link EffectiveReadService#stepProfileSelection}).
 */
@Component
public final class ActivationsSelectionCandidates implements SelectionCandidates {

    private static final String AGENT_PROFILE = ArtifactKind.AGENT_PROFILE.token();

    private final EffectiveReadService effective;

    /**
     * An adapter over the activations slice's effective reads.
     *
     * @param effective the reads under an activation
     */
    @Autowired
    public ActivationsSelectionCandidates(EffectiveReadService effective) {
        this.effective = Objects.requireNonNull(effective, "effective");
    }

    @Override
    public Read read(String activationId, String role, List<String> env) {
        EnvironmentLens lens = EnvironmentLens.of(env, Set.of());
        EffectiveReadService.SelectionRead read =
                effective.profileSelection(new ActivationId(activationId), new EffectiveTag.SelectionQuery(role), lens);
        return readOf(read, lens);
    }

    @Override
    public StepRead readForStep(String activationId, String missionType, String action, List<String> env) {
        EnvironmentLens lens = EnvironmentLens.of(env, Set.of());
        EffectiveReadService.SelectionRead read = effective.stepProfileSelection(
                new ActivationId(activationId), new EffectiveTag.StepSelectionQuery(missionType, action), lens);
        return new StepRead(read.role(), readOf(read, lens));
    }

    private static Read readOf(EffectiveReadService.SelectionRead read, EnvironmentLens lens) {
        Map<String, ConditionMark> marks = new LinkedHashMap<>();
        read.marks().forEach((profileId, mark) -> marks.put(profileId, mark(mark)));
        return new Read(
                read.stored().id().value(),
                candidates(read.candidates(), marks),
                lens.entries(),
                environment(read.environment()),
                marks,
                read.sourceFingerprint(),
                read.etag());
    }

    /** The environment the selection is asked in, in the profiles slice's own words. */
    static List<StatedFact> environment(StatedEnvironment environment) {
        return environment.facts().stream()
                .map(fact -> new StatedFact(
                        fact.facet(),
                        List.copyOf(fact.values()),
                        fact.origin().token(),
                        fact.classification().token()))
                .toList();
    }

    /** A candidate's mark, in the profiles slice's own words, with the overrider that replaces or may replace it. */
    static ConditionMark mark(Applicability mark) {
        return new ConditionMark(
                applicable(mark.outcome()),
                mark.failed().stream()
                        .map(failed -> new ConditionMark.Failed(
                                failed.facet(),
                                failed.expected().mode().token(),
                                failed.expected().values(),
                                List.copyOf(failed.stated()),
                                failed.origin().token()))
                        .toList(),
                open(mark.open()),
                mark.replacedBy().map(ActivationsSelectionCandidates::replacement),
                mark.replacementUndetermined()
                        .map(pending -> new ConditionMark.PendingReplacement(
                                replacement(pending.overrider()), open(pending.open()))));
    }

    private static List<ConditionMark.Open> open(List<Applicability.Open> open) {
        return open.stream()
                .map(condition -> new ConditionMark.Open(
                        condition.facet(), condition.reason().token(), condition.values()))
                .toList();
    }

    private static ConditionMark.Replacement replacement(ArtifactRef overrider) {
        return new ConditionMark.Replacement(overrider.kind().token(), overrider.id());
    }

    private static Applicable applicable(Applicability.Outcome outcome) {
        return switch (outcome) {
            case APPLICABLE -> Applicable.APPLICABLE;
            case UNDETERMINED -> Applicable.UNDETERMINED;
            case INAPPLICABLE -> Applicable.INAPPLICABLE;
        };
    }

    /**
     * The domain's candidates for the activation's: the profiles, each with its mark, the pin with its specializations
     * and the fallback.
     */
    static Candidates candidates(ProfileCandidates read, Map<String, ConditionMark> marks) {
        Optional<Candidates.Pin> pinned = switch (read.pin()) {
            case ProfileCandidates.Pin.Pinned pin ->
                Optional.of(new Candidates.Pin(AgentProfile.class.cast(pin.profile())));
            case ProfileCandidates.Pin.None _ -> Optional.empty();
            case ProfileCandidates.Pin.Overridden overridden ->
                throw new IllegalStateException("The activations slice answered the override of the profile "
                        + overridden.profileId() + " pinned to a human instead of refusing it.");
            case ProfileCandidates.Pin.Conflict conflict ->
                throw new IllegalStateException("The activations slice answered a role pin conflict among the packs "
                        + conflict.packs() + " instead of refusing it.");
        };
        Optional<SelectionCandidate> fallback = switch (read.fallback()) {
            case ProfileCandidates.Fallback.Held held -> Optional.of(candidate(held.profile(), marks));
            case ProfileCandidates.Fallback.None _ -> Optional.empty();
            case ProfileCandidates.Fallback.Conflict conflict ->
                throw new IllegalStateException("The activations slice answered a fallback conflict among the packs "
                        + conflict.packs() + " instead of refusing it.");
        };
        return new Candidates(
                read.candidates().stream()
                        .map(candidate -> candidate(candidate, marks))
                        .toList(),
                pinned,
                pinned.isPresent() ? read.pinnedSpecializations() : Set.of(),
                fallback);
    }

    private static SelectionCandidate candidate(
            ProfileCandidates.Candidate candidate, Map<String, ConditionMark> marks) {
        Optional<ConditionMark> mark = Optional.ofNullable(marks.get(candidate.id()));
        return new SelectionCandidate(
                AgentProfile.class.cast(candidate.profile()),
                candidate.pack(),
                candidate.closurePosition(),
                candidate.depth(),
                mark.map(ConditionMark::outcome).orElse(Applicable.APPLICABLE),
                mark.flatMap(ConditionMark::replacedBy)
                        .filter(by -> AGENT_PROFILE.equals(by.kind()))
                        .map(ConditionMark.Replacement::id));
    }
}
