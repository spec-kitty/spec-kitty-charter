package ai.speckitty.charter.profiles.infra.activations;

import ai.speckitty.charter.activations.application.ActivationService.Read;
import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.Suggestion;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.GovernanceFacts;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.profiles.application.EdgeWords;
import ai.speckitty.charter.profiles.application.EffectiveProfileRead;
import ai.speckitty.charter.profiles.application.EffectiveProfiles;
import ai.speckitty.charter.profiles.application.GovernanceEntry;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * The {@link EffectiveProfiles} over the activations slice: the one class of the profiles edge that asks it, and only its
 * application ring ({@link EffectiveReadService}) and its domain values. The activations slice reads the effective
 * profile, its state, its lineage and its governance in one session, once (the packs slice composes the profile with
 * the profiles slice's merge and inheritance, through its {@code ProfileEnhancementGateway}, where the verified view and
 * the packs a refusal names are), and this adapter narrows the entity to the slice's own {@link AgentProfile} and maps
 * the facts, the lineage and the governance to the slice's own {@link EffectiveProfileRead}, so nothing above it names an
 * activations type. It decides nothing: the refusals, the {@code 304} and the order of the judgements
 * are the service's, unchanged.
 *
 * <p>The activations slice carries the artifacts in force that the walk lists apart from the artifacts out of force that
 * a listed artifact suggests. The wire lists them together, so they are merged here in URN order; a suggestion is a
 * {@code suggests} entry of its suggesting artifact. Every entry, whatever its relation and whether it is in force or
 * not, carries the words of the edge that listed it (FR-004).
 */
@Component
public final class ActivationsEffectiveProfiles implements EffectiveProfiles {

    private final EffectiveReadService effective;

    /**
     * An adapter over the activations slice's effective reads.
     *
     * @param effective the read of one artifact under an activation
     */
    @Autowired
    public ActivationsEffectiveProfiles(EffectiveReadService effective) {
        this.effective = Objects.requireNonNull(effective, "effective");
    }

    @Override
    public Outcome read(
            String activationId, String profileId, int depth, List<String> env, @Nullable String ifNoneMatch) {
        Read<EffectiveArtifactAnswer> read = effective.artifact(
                new ActivationId(activationId),
                ArtifactKind.AGENT_PROFILE,
                profileId,
                depth,
                EnvironmentLens.of(env, Set.of()),
                ifNoneMatch);
        return switch (read) {
            case Read.NotModified<EffectiveArtifactAnswer> notModified -> new Outcome.NotModified(notModified.etag());
            case Read.Found<EffectiveArtifactAnswer> found -> new Outcome.Found(read(found.value()), found.etag());
        };
    }

    private EffectiveProfileRead read(EffectiveArtifactAnswer answer) {
        // The read of an agent profile answers the governance of a profile and an entity of the kind it was asked for.
        EffectiveArtifactAnswer.Governance governance = answer.governance()
                .orElseThrow(() -> new IllegalStateException("The read of the agent profile "
                        + answer.winner().artifactId() + " under activation "
                        + answer.stored().id().value()
                        + " carries no governance."));
        return new EffectiveProfileRead(
                AgentProfile.class.cast(answer.artifact()),
                answer.stored().id().value(),
                answer.stored().revision().token(),
                answer.governanceFingerprint(),
                answer.sourceFingerprint(),
                facts(answer.winner(), answer.winner().suggestion(), answer.applicability()),
                entries(governance, answer.entryMarks()),
                effective.listedKinds(),
                governance.lineage().stream()
                        .map(link -> new EffectiveProfileRead.Lineage(link.id(), link.pack(), link.depth()))
                        .toList(),
                governance.enhances());
    }

    private static List<EffectiveProfileRead.Entry> entries(
            EffectiveArtifactAnswer.Governance governance, Map<ArtifactRef, Applicability> marks) {
        List<EffectiveProfileRead.Entry> entries = new ArrayList<>();
        for (EffectiveArtifactAnswer.Entry entry : governance.entries()) {
            EffectiveProfileRead.Facts facts = facts(
                    entry.artifact(),
                    Optional.empty(),
                    Optional.ofNullable(marks.get(entry.artifact().ref())));
            entries.add(new EffectiveProfileRead.Entry(
                    entry.termId()
                            .map(termId -> facts.of(termUrn(entry.artifact().ref(), termId)))
                            .orElse(facts),
                    step(entry.step()),
                    urn(entry.via()),
                    entry.hops(),
                    edge(entry.edge())));
        }
        for (EffectiveArtifactAnswer.Suggested suggested : governance.suggested()) {
            entries.add(new EffectiveProfileRead.Entry(
                    facts(suggested.artifact(), Optional.empty(), Optional.empty()),
                    GovernanceEntry.Step.SUGGESTS,
                    urn(suggested.via()),
                    suggested.hops(),
                    edge(suggested.edge())));
        }
        entries.sort(Comparator.comparing(entry -> entry.facts().urn()));
        return entries;
    }

    private static EdgeWords edge(EffectiveArtifactAnswer.EdgeWords words) {
        return new EdgeWords(words.when(), words.reason());
    }

    /**
     * The facts of an artifact with the effective-set suggestion it has. The winner keeps its own; an entry leaves it
     * empty, since the words of the edge that listed an entry are the entry's {@link EffectiveProfileRead.Entry#edge()}.
     * The mark is the artifact's in the read's environment, when it carries one (I-1, D1).
     */
    private static EffectiveProfileRead.Facts facts(
            EffectiveArtifact artifact, Optional<Suggestion> suggestion, Optional<Applicability> mark) {
        return new EffectiveProfileRead.Facts(
                urn(artifact.ref()),
                new PackIdentifier(artifact.packId()),
                artifact.level(),
                artifact.state().token(),
                artifact.required(),
                artifact.policy().token(),
                artifact.reason().token(),
                artifact.satisfiedBy().stream()
                        .map(ActivationsEffectiveProfiles::urn)
                        .toList(),
                artifact.conditionallyOverriddenBy().stream()
                        .map(ActivationsEffectiveProfiles::urn)
                        .toList(),
                suggestion.map(words -> new EdgeWords(words.when(), words.reason())),
                artifact.enforcement(),
                mark.map(ActivationsEffectiveProfiles::mark));
    }

    /** A mark in the contract's spelling, the profiles slice's own (I-1, D1). */
    private static EffectiveProfileRead.Mark mark(Applicability mark) {
        return new EffectiveProfileRead.Mark(
                mark.outcome().token(),
                mark.failed().stream()
                        .map(failed -> new EffectiveProfileRead.Mark.Failed(
                                failed.facet(),
                                failed.expected().mode().token(),
                                failed.expected().values(),
                                List.copyOf(failed.stated()),
                                failed.origin().token()))
                        .toList(),
                open(mark.open()),
                mark.replacedBy().map(ActivationsEffectiveProfiles::overrider),
                mark.replacementUndetermined()
                        .map(pending -> new EffectiveProfileRead.Mark.PendingReplacement(
                                overrider(pending.overrider()), open(pending.open()))));
    }

    private static List<EffectiveProfileRead.Mark.Open> open(List<Applicability.Open> open) {
        return open.stream()
                .map(each -> new EffectiveProfileRead.Mark.Open(
                        each.facet(), each.reason().token(), each.values()))
                .toList();
    }

    private static EffectiveProfileRead.Mark.Overrider overrider(ArtifactRef ref) {
        return new EffectiveProfileRead.Mark.Overrider(ref.kind().token(), ref.id());
    }

    /** The address of a term of the glossary context {@code context}: {@code term:<context-id>/<term-id>}. */
    private static Urn termUrn(ArtifactRef context, String termId) {
        return new Urn(NodeKind.TERM, context.id() + "/" + termId);
    }

    private static Urn urn(ArtifactRef ref) {
        return new Urn(NodeKind.of(ref.kind()), ref.id());
    }

    private static GovernanceEntry.Step step(GovernanceFacts.Step step) {
        return switch (step) {
            case LINEAGE -> GovernanceEntry.Step.LINEAGE;
            case REQUIRES -> GovernanceEntry.Step.REQUIRES;
            case SUGGESTS -> GovernanceEntry.Step.SUGGESTS;
            case REQUIRES_OF_SUGGESTED -> GovernanceEntry.Step.REQUIRES_OF_SUGGESTED;
            case VOCABULARY -> GovernanceEntry.Step.VOCABULARY;
        };
    }
}
