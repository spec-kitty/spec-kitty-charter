package ai.speckitty.charter.profiles.infra.api;

import ai.speckitty.charter.api.model.ApplicabilityExpectation;
import ai.speckitty.charter.api.model.ApplicabilityFailure;
import ai.speckitty.charter.api.model.ApplicabilityOpen;
import ai.speckitty.charter.api.model.ApplicabilityPendingReplacement;
import ai.speckitty.charter.api.model.ApplicabilityReplacement;
import ai.speckitty.charter.api.model.ArtifactReference;
import ai.speckitty.charter.api.model.EffectiveAgentProfileRead;
import ai.speckitty.charter.api.model.EffectiveApplicability;
import ai.speckitty.charter.api.model.EffectiveArtifactSuggestion;
import ai.speckitty.charter.api.model.EffectiveGovernanceEntry;
import ai.speckitty.charter.api.model.LineageLink;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.profiles.application.EffectiveProfileRead;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

/**
 * The wire form of the profile read under an activation: the facts of the winner as the activation's other reads give
 * them, the effective profile in {@code agentProfile} (mapped by {@link ProfileDtos}, the same closed schema as the
 * pack-scoped read), the {@code lineage} and the governance entries, each with the facts of its own winner and a link to
 * the pack-scoped read of it. It is the profiles edge's own and names nothing of the activations adapter or the packs
 * adapter: the links are built under the base path the controllers are mapped under, the way {@link ProfileDtos} and the
 * activations mappers build theirs.
 *
 * <p>The links of the answer are {@code self} (the request that was made: the {@code env} it stated, then the
 * {@code depth}, repeated only when the request sent one), {@code artifact} (the pack-scoped read of the profile in the pack that holds the version in force,
 * the stored body), {@code up} (the activation) and, for a profile that enhances another agent profile, {@code enhances}
 * (the read under the activation of the profile it enhances, the first by id). An entry links
 * {@code effective-artifact}, its winner's read under the activation, and {@code artifact}, the pack-scoped read of its
 * winner, only for a kind that read serves.
 */
@Component
public class EffectiveProfileDtos {

    private static final String ACTIVATIONS = "activations";
    private static final String PACKS = "packs";
    private static final String ARTIFACTS = "artifacts";
    private static final String DEPTH = "depth";
    private static final String ENV = "env";
    private static final String PROFILE = ArtifactKind.AGENT_PROFILE.token();

    private final String basePath;

    /**
     * A mapper whose links start at the base path the controllers are mapped under.
     *
     * @param basePath the server prefix, for example {@code /api/v1}; a trailing {@code /} is ignored
     */
    @Autowired
    public EffectiveProfileDtos(@Value("${charter.api.base-path:/api/v1}") String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    /**
     * The answer of a profile read under an activation.
     *
     * @param read what the application ring read
     * @param depth the depth the request named; empty when it named none, so that {@code self} is the request that was
     *     made
     * @param env the request's {@code env} entries, verbatim, repeated by {@code self}
     * @return the profile with the facts of its winner, its mark and its governance with the mark of each entry
     */
    public EffectiveAgentProfileRead read(EffectiveProfileRead read, OptionalInt depth, List<String> env) {
        EffectiveProfileRead.Facts winner = read.winner();
        EffectiveAgentProfileRead wire = new EffectiveAgentProfileRead(
                read.activationId(),
                read.revision(),
                read.governanceFingerprint(),
                EffectiveAgentProfileRead.KindEnum.fromValue(ProfileDtos.artifactKindToken(winner.urn())),
                winner.urn().id(),
                winner.pack().value(),
                EffectiveAgentProfileRead.LevelEnum.fromValue(winner.level().token()),
                EffectiveAgentProfileRead.StateEnum.fromValue(winner.state()),
                winner.required(),
                EffectiveAgentProfileRead.PolicyEnum.fromValue(winner.policy()),
                EffectiveAgentProfileRead.ReasonEnum.fromValue(winner.reason()),
                ProfileDtos.profile(read.profile()),
                read.lineage().stream()
                        .map(link -> new LineageLink(link.id(), link.pack(), link.depth()))
                        .toList(),
                read.governance().stream().map(entry -> entry(entry, read)).toList(),
                links(read, depth, env));
        references(winner.satisfiedBy()).ifPresent(wire::setSatisfiedBy);
        references(winner.conditionallyOverriddenBy()).ifPresent(wire::setConditionallyOverriddenBy);
        winner.suggestion().map(EffectiveProfileDtos::suggestion).ifPresent(wire::setSuggestion);
        winner.applicability().map(EffectiveProfileDtos::applicability).ifPresent(wire::setApplicability);
        return wire;
    }

    /** A mark's wire form, as the effective reads answer an item's (I-1, D1). */
    static EffectiveApplicability applicability(EffectiveProfileRead.Mark mark) {
        EffectiveApplicability wire = new EffectiveApplicability(
                EffectiveApplicability.OutcomeEnum.fromValue(mark.outcome()),
                mark.failed().stream()
                        .map(failed -> new ApplicabilityFailure(
                                failed.facet(),
                                new ApplicabilityExpectation(
                                        ApplicabilityExpectation.ModeEnum.fromValue(failed.mode()), failed.expected()),
                                failed.stated(),
                                ApplicabilityFailure.OriginEnum.fromValue(failed.origin())))
                        .toList(),
                open(mark.open()));
        mark.replacedBy()
                .map(overrider -> new ApplicabilityReplacement(
                        ApplicabilityReplacement.KindEnum.fromValue(overrider.kind()), overrider.id()))
                .ifPresent(wire::setReplacedBy);
        mark.replacementUndetermined()
                .map(pending -> new ApplicabilityPendingReplacement(
                        ApplicabilityPendingReplacement.KindEnum.fromValue(
                                pending.overrider().kind()),
                        pending.overrider().id(),
                        open(pending.open())))
                .ifPresent(wire::setReplacementUndetermined);
        return wire;
    }

    private static List<ApplicabilityOpen> open(List<EffectiveProfileRead.Mark.Open> open) {
        return open.stream()
                .map(each -> new ApplicabilityOpen(
                        each.facet(), ApplicabilityOpen.ReasonEnum.fromValue(each.reason()), each.values()))
                .toList();
    }

    private Map<String, Link> links(EffectiveProfileRead read, OptionalInt depth, List<String> env) {
        String id = read.winner().urn().id();
        String self = href(ACTIVATIONS, read.activationId(), ARTIFACTS, PROFILE, id);
        List<String> query = new ArrayList<>();
        env.forEach(entry -> query.add(ENV + "=" + UriUtils.encodeQueryParam(entry, StandardCharsets.UTF_8)));
        depth.ifPresent(asked -> query.add(DEPTH + "=" + asked));
        Map<String, Link> links = new LinkedHashMap<>();
        links.put("self", new Link(query.isEmpty() ? self : self + "?" + String.join("&", query)));
        links.put("artifact", new Link(href(PACKS, read.winner().pack().value(), ARTIFACTS, PROFILE, id)));
        links.put("up", new Link(href(ACTIVATIONS, read.activationId())));
        if (!read.enhances().isEmpty()) {
            links.put(
                    "enhances",
                    new Link(href(
                            ACTIVATIONS,
                            read.activationId(),
                            ARTIFACTS,
                            PROFILE,
                            read.enhances().getFirst())));
        }
        return links;
    }

    private EffectiveGovernanceEntry entry(EffectiveProfileRead.Entry entry, EffectiveProfileRead read) {
        EffectiveProfileRead.Facts facts = entry.facts();
        if (facts.urn().kind() == NodeKind.TERM) {
            return termEntry(entry, read);
        }
        Map<String, Link> links = new LinkedHashMap<>();
        if (read.linksArtifact(entry)) {
            links.put(
                    "effective-artifact",
                    new Link(href(
                            ACTIVATIONS,
                            read.activationId(),
                            ARTIFACTS,
                            ProfileDtos.artifactKindToken(facts.urn()),
                            facts.urn().id())));
            links.put(
                    "artifact",
                    new Link(href(
                            PACKS,
                            facts.pack().value(),
                            ARTIFACTS,
                            ProfileDtos.artifactKindToken(facts.urn()),
                            facts.urn().id())));
        }
        EffectiveGovernanceEntry wire = new EffectiveGovernanceEntry(
                EffectiveGovernanceEntry.KindEnum.fromValue(ProfileDtos.artifactKindToken(facts.urn())),
                facts.urn().id(),
                facts.pack().value(),
                EffectiveGovernanceEntry.LevelEnum.fromValue(facts.level().token()),
                EffectiveGovernanceEntry.StateEnum.fromValue(facts.state()),
                facts.required(),
                EffectiveGovernanceEntry.PolicyEnum.fromValue(facts.policy()),
                EffectiveGovernanceEntry.ReasonEnum.fromValue(facts.reason()),
                EffectiveGovernanceEntry.StepEnum.fromValue(entry.step().token()),
                EffectiveGovernanceEntry.RelationEnum.fromValue(entry.relation().token()),
                entry.via().toString(),
                entry.hops(),
                ProfileDtos.edge(entry.edge()),
                links);
        references(facts.satisfiedBy()).ifPresent(wire::setSatisfiedBy);
        references(facts.conditionallyOverriddenBy()).ifPresent(wire::setConditionallyOverriddenBy);
        facts.enforcement().ifPresent(wire::setEnforcement);
        facts.applicability().map(EffectiveProfileDtos::applicability).ifPresent(wire::setApplicability);
        return wire;
    }

    /**
     * A term the governance lists (operator ruling of 2026-11-14): kind {@code glossary} and the id of its context, the
     * term's id in {@code termId}, the facts of the context's winning copy, and a link to the term's read under the
     * activation ({@code effective-term}).
     */
    private EffectiveGovernanceEntry termEntry(EffectiveProfileRead.Entry entry, EffectiveProfileRead read) {
        EffectiveProfileRead.Facts facts = entry.facts();
        String address = facts.urn().id();
        String contextId = address.substring(0, address.indexOf('/'));
        String termId = address.substring(address.indexOf('/') + 1);
        Map<String, Link> links = new LinkedHashMap<>();
        links.put(
                "effective-term",
                new Link(href(
                        ACTIVATIONS,
                        read.activationId(),
                        ARTIFACTS,
                        ArtifactKind.GLOSSARY.token(),
                        contextId,
                        "terms",
                        termId)));
        EffectiveGovernanceEntry wire = new EffectiveGovernanceEntry(
                EffectiveGovernanceEntry.KindEnum.fromValue(ArtifactKind.GLOSSARY.token()),
                contextId,
                facts.pack().value(),
                EffectiveGovernanceEntry.LevelEnum.fromValue(facts.level().token()),
                EffectiveGovernanceEntry.StateEnum.fromValue(facts.state()),
                facts.required(),
                EffectiveGovernanceEntry.PolicyEnum.fromValue(facts.policy()),
                EffectiveGovernanceEntry.ReasonEnum.fromValue(facts.reason()),
                EffectiveGovernanceEntry.StepEnum.fromValue(entry.step().token()),
                EffectiveGovernanceEntry.RelationEnum.fromValue(entry.relation().token()),
                entry.via().toString(),
                entry.hops(),
                ProfileDtos.edge(entry.edge()),
                links);
        wire.setTermId(termId);
        references(facts.satisfiedBy()).ifPresent(wire::setSatisfiedBy);
        references(facts.conditionallyOverriddenBy()).ifPresent(wire::setConditionallyOverriddenBy);
        facts.applicability().map(EffectiveProfileDtos::applicability).ifPresent(wire::setApplicability);
        return wire;
    }

    /**
     * The overriders of a {@code satisfiedBy}, in the order the read gives (#439); absent when there is none, since the
     * member is absent rather than empty ({@code minItems: 1}).
     */
    private static Optional<List<ArtifactReference>> references(List<ai.speckitty.charter.kernel.domain.Urn> urns) {
        return urns.isEmpty()
                ? Optional.empty()
                : Optional.of(urns.stream().map(EffectiveProfileDtos::reference).toList());
    }

    static ArtifactReference reference(ai.speckitty.charter.kernel.domain.Urn urn) {
        return new ArtifactReference(
                ArtifactReference.KindEnum.fromValue(ProfileDtos.artifactKindToken(urn)), urn.id());
    }

    private static EffectiveArtifactSuggestion suggestion(
            ai.speckitty.charter.profiles.application.EdgeWords suggestion) {
        EffectiveArtifactSuggestion carrier = new EffectiveArtifactSuggestion();
        suggestion.when().ifPresent(carrier::setWhen);
        suggestion.reason().ifPresent(carrier::setReason);
        return carrier;
    }

    private String href(String... segments) {
        return basePath
                + Arrays.stream(segments)
                        .map(segment -> "/" + UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8))
                        .collect(Collectors.joining());
    }
}
