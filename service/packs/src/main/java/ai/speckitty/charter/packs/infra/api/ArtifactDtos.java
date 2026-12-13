package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.ArtifactNode;
import ai.speckitty.charter.api.model.ArtifactSummary;
import ai.speckitty.charter.api.model.Directive;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.api.model.Paradigm;
import ai.speckitty.charter.api.model.Procedure;
import ai.speckitty.charter.api.model.ProcedureStep;
import ai.speckitty.charter.api.model.Styleguide;
import ai.speckitty.charter.api.model.StyleguidePattern;
import ai.speckitty.charter.api.model.StyleguideToolEntry;
import ai.speckitty.charter.api.model.Tactic;
import ai.speckitty.charter.api.model.TacticStep;
import ai.speckitty.charter.api.model.Toolguide;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.application.ArtifactReadService;
import ai.speckitty.charter.packs.application.GuideFormat;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import java.net.URI;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tools.jackson.databind.json.JsonMapper;

/**
 * The domain-to-contract mappers of the served kinds, one place for the registration controllers and the generic
 * {@link ArtifactController}: each kind's representation, the {@code Artifact} envelope that holds exactly the member its
 * kind names, with the links of the item, and a list's {@code ArtifactSummary}. A storage DSO is never exposed (C-002).
 */
final class ArtifactDtos {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String PACKS = "packs";
    private static final String ARTIFACTS = "artifacts";
    private static final String KIND = "kind";

    private ArtifactDtos() {}

    /**
     * The envelope of one artifact: its kind, id and pack, its links, and the one member its kind names.
     *
     * @param item the artifact read, typed by its kind
     * @param guides the guide format a toolguide's guide is written in
     * @param links the envelope's links
     * @return the envelope; the other kind members are {@code null}, and left out of the JSON
     */
    static Artifact artifact(ArtifactReadService.Item item, GuideFormat guides, Map<String, Link> links) {
        return artifact(item.artifact(), guides, links)
                .orElseThrow(() -> new IllegalStateException("The templated item read answered "
                        + item.artifact().urn() + ", a kind it has no member for."));
    }

    /**
     * The envelope of one artifact of a kind the templated item read answers, from the entity alone: what
     * {@link #artifact(ArtifactReadService.Item, GuideFormat, Map)} answers for it, and what an effective read serves
     * inline as an item's body ({@link PackArtifactBodies}, J5).
     *
     * @param artifact the artifact as its pack stores it
     * @param guides the guide format a toolguide's guide is written in
     * @param links the envelope's links
     * @return the envelope; empty for an entity of a kind the templated item read does not answer, each named
     * @throws ClassCastException when an entity of a served kind is not that kind's domain type: a broken invariant
     */
    static Optional<Artifact> artifact(CharterArtifact artifact, GuideFormat guides, Map<String, Link> links) {
        Artifact envelope = new Artifact(
                artifact.kind().token(), artifact.localId(), artifact.packId().value(), links);
        // Exhaustive over the kinds: a kind added to the kernel must say here whether the templated read answers it.
        return switch (artifact.kind()) {
            case TACTIC -> Optional.of(envelope.tactic(tactic((ai.speckitty.charter.packs.domain.Tactic) artifact)));
            case DIRECTIVE ->
                Optional.of(envelope.directive(directive((ai.speckitty.charter.packs.domain.Directive) artifact)));
            case STYLEGUIDE ->
                Optional.of(envelope.styleguide(styleguide((ai.speckitty.charter.packs.domain.Styleguide) artifact)));
            case PARADIGM ->
                Optional.of(envelope.paradigm(paradigm((ai.speckitty.charter.packs.domain.Paradigm) artifact)));
            case TOOLGUIDE ->
                Optional.of(
                        envelope.toolguide(toolguide((ai.speckitty.charter.packs.domain.Toolguide) artifact, guides)));
            case PROCEDURE ->
                Optional.of(envelope.procedure(procedure((ai.speckitty.charter.packs.domain.Procedure) artifact)));
            case AGENT_PROFILE,
                    GLOSSARY,
                    SKILL,
                    ANTI_PATTERN,
                    ASSET,
                    TEMPLATE,
                    MISSION_TYPE,
                    GUARD,
                    LIFECYCLE,
                    STEP_ENHANCEMENT,
                    ROUTING_CATALOG -> Optional.empty();
        };
    }

    /**
     * The provenance and tags a node declares, as the reads serve them (ADR-0045 decision 3): absent when it declares
     * neither, and {@code tags} absent when empty, so the member is never sent empty.
     *
     * @param node what the node declares
     * @return the wire member; {@code null} when there is nothing to serve, which leaves it out of the JSON
     */
    static @org.jspecify.annotations.Nullable ArtifactNode node(NodeAttribution node) {
        if (node.isEmpty()) {
            return null;
        }
        ArtifactNode wire = new ArtifactNode();
        node.provenance().ifPresent(wire::setProvenance);
        if (!node.tags().isEmpty()) {
            wire.setTags(node.tags());
        }
        return wire;
    }

    /**
     * The envelope of one artifact before its kind's member is set: its kind, id and pack, and the links of its item,
     * {@code self} and {@code collection} (the list of its kind). A write answers it with the member it wrote, so its
     * links are the item read's (there is no {@code edit} link, R-24).
     *
     * @param kind the artifact's kind
     * @param pack the pack that holds it
     * @param id its identity within the kind and pack
     * @param links the link builder
     * @return the envelope, with no member set
     */
    static Artifact envelope(ArtifactKind kind, PackIdentifier pack, String id, Hypermedia links) {
        return new Artifact(kind.token(), id, pack.value(), itemLinks(kind.token(), pack.value(), id, links));
    }

    /**
     * The links of one artifact's item: {@code self}, its path, and {@code collection}, the list of its kind.
     *
     * @param kind the kind's token, as the path names it
     * @param packId the pack's identity, as the path names it
     * @param id the artifact's identity
     * @param links the link builder
     * @return the wire links
     */
    static Map<String, Link> itemLinks(String kind, String packId, String id, Hypermedia links) {
        return Hypermedia.wire(itemRelations(kind, packId, id, links));
    }

    private static Map<Relation, Hypermedia.LinkValue> itemRelations(
            String kind, String packId, String id, Hypermedia links) {
        Map<Relation, Hypermedia.LinkValue> item = new EnumMap<>(Relation.class);
        item.put(Relation.SELF, links.link(PACKS, packId, ARTIFACTS, kind, id));
        item.put(Relation.COLLECTION, links.link(Map.of(KIND, kind), PACKS, packId, ARTIFACTS));
        return item;
    }

    /**
     * Where a created artifact is: the current request's scheme and authority with the envelope's {@code self} path,
     * so the path of {@code Location} is the {@code _links.self.href} of the answer.
     *
     * @param envelope the created artifact's envelope
     * @return the absolute URI of the created artifact
     */
    static URI location(Artifact envelope) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .replacePath(Objects.requireNonNull(envelope.getLinks().get(Relation.SELF.wireKey()), "self")
                        .getHref())
                .replaceQuery(null)
                .build(true)
                .toUri();
    }

    /**
     * One artifact as a list names it.
     *
     * @param summary the summary the list read
     * @param links its links
     * @return the contract's summary
     */
    static ArtifactSummary summary(ArtifactReadService.Summary summary, Map<String, Link> links) {
        return new ArtifactSummary(
                summary.position().kind().token(), summary.position().id(), summary.title(), links);
    }

    // ---- tactic -------------------------------------------------------------------------------------------------

    static Tactic tactic(ai.speckitty.charter.packs.domain.Tactic tactic) {
        return new Tactic(
                tactic.id().value(),
                tactic.schemaVersion().orElseThrow(),
                tactic.name(),
                tactic.purpose().orElse(null),
                tactic.notes().orElse(null),
                tactic.steps().stream().map(ArtifactDtos::tacticStep).toList(),
                tactic.failureModes(),
                GuidanceDtos.applicability(tactic.guidance()),
                GuidanceDtos.considerations(tactic.guidance().considerations()));
    }

    private static TacticStep tacticStep(ai.speckitty.charter.packs.domain.TacticStep step) {
        return new TacticStep(step.title(), step.description().orElse(null), step.examples());
    }

    // ---- directive ----------------------------------------------------------------------------------------------

    static Directive directive(ai.speckitty.charter.packs.domain.Directive directive) {
        return new Directive(
                directive.id().value(),
                directive.schemaVersion().orElseThrow(),
                directive.title(),
                directive.intent(),
                directive.enforcement().token(),
                directive.scope().orElse(null),
                directive.integrityRules(),
                directive.validationCriteria(),
                GuidanceDtos.allowances(directive.allowances()),
                GuidanceDtos.applicability(directive.guidance()),
                GuidanceDtos.considerations(directive.guidance().considerations()));
    }

    // ---- styleguide ---------------------------------------------------------------------------------------------

    static Styleguide styleguide(ai.speckitty.charter.packs.domain.Styleguide styleguide) {
        return new Styleguide(
                styleguide.id().value(),
                styleguide.schemaVersion().orElseThrow(),
                styleguide.title(),
                styleguide.scope().token(),
                styleguide.principles().stream().map(ArtifactDtos::principle).toList(),
                styleguide.patterns().stream()
                        .map(ArtifactDtos::styleguidePattern)
                        .toList(),
                styleguideTooling(styleguide.tooling()),
                styleguide.qualityTest().orElse(null),
                styleguide
                        .structuralLintConfig()
                        .map(ArtifactDtos::styleguideConfig)
                        .orElse(null),
                GuidanceDtos.applicability(styleguide.guidance()),
                GuidanceDtos.considerations(styleguide.guidance().considerations()));
    }

    private static StyleguidePattern styleguidePattern(ai.speckitty.charter.packs.domain.StyleguidePattern pattern) {
        return new StyleguidePattern(
                pattern.name(),
                pattern.description(),
                pattern.badExample().orElse(null),
                pattern.goodExample().orElse(null));
    }

    private static List<StyleguideToolEntry> styleguideTooling(Optional<Map<String, String>> tooling) {
        return tooling.map(map -> map.entrySet().stream()
                        .map(entry -> new StyleguideToolEntry(entry.getKey(), entry.getValue()))
                        .toList())
                .orElse(List.of());
    }

    private static String styleguideConfig(ConfigValue config) {
        return JSON.writeValueAsString(config.toParsed());
    }

    static ai.speckitty.charter.api.model.Principle principle(ai.speckitty.charter.packs.domain.Principle principle) {
        return new ai.speckitty.charter.api.model.Principle(principle.name(), principle.description());
    }

    // ---- paradigm -----------------------------------------------------------------------------------------------

    static Paradigm paradigm(ai.speckitty.charter.packs.domain.Paradigm paradigm) {
        return new Paradigm(
                paradigm.id().value(),
                paradigm.schemaVersion().orElseThrow(),
                paradigm.name(),
                paradigm.summary(),
                paradigm.principles().stream().map(ArtifactDtos::principle).toList());
    }

    // ---- toolguide ----------------------------------------------------------------------------------------------

    static Toolguide toolguide(ai.speckitty.charter.packs.domain.Toolguide toolguide, GuideFormat guides) {
        return new Toolguide(
                toolguide.id().value(),
                toolguide.schemaVersion().orElseThrow(),
                toolguide.tool(),
                toolguide.title(),
                guides.write(toolguide.title(), toolguide.guide()),
                toolguide.summary(),
                toolguide.commands(),
                toolguide.lastUpdated().orElse(null),
                GuidanceDtos.applicability(toolguide.guidance()),
                GuidanceDtos.considerations(toolguide.guidance().considerations()));
    }

    // ---- procedure ----------------------------------------------------------------------------------------------

    static Procedure procedure(ai.speckitty.charter.packs.domain.Procedure procedure) {
        return new Procedure(
                procedure.id().value(),
                procedure.schemaVersion().orElseThrow(),
                procedure.title(),
                procedure.description().orElseThrow(),
                procedure.entryCondition(),
                procedure.exitCondition(),
                procedure.steps().stream().map(ArtifactDtos::procedureStep).toList(),
                procedure.notes().orElse(null),
                GuidanceDtos.applicability(procedure.guidance()),
                GuidanceDtos.considerations(procedure.guidance().considerations()));
    }

    private static ProcedureStep procedureStep(ai.speckitty.charter.packs.domain.ProcedureStep step) {
        return new ProcedureStep(
                step.title(),
                step.description().orElse(null),
                step.role().orElse(null),
                step.onSuccess().orElse(null),
                step.onFailure().orElse(null));
    }
}
