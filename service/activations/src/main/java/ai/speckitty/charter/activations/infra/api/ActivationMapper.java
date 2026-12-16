package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.application.ActivationService;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.api.ActivationApi;
import ai.speckitty.charter.api.EffectiveAgentProfilesApi;
import ai.speckitty.charter.api.EffectiveAssetsApi;
import ai.speckitty.charter.api.EffectiveGlossariesApi;
import ai.speckitty.charter.api.EffectiveMissionTypesApi;
import ai.speckitty.charter.api.EffectiveRoutingCatalogsApi;
import ai.speckitty.charter.api.EffectiveSkillsApi;
import ai.speckitty.charter.api.MissionTypesApi;
import ai.speckitty.charter.api.OfferingApi;
import ai.speckitty.charter.api.VocabularyApi;
import ai.speckitty.charter.api.model.Activation;
import ai.speckitty.charter.api.model.ActivationConfig;
import ai.speckitty.charter.api.model.ActivationList;
import ai.speckitty.charter.api.model.ActivationListEntry;
import ai.speckitty.charter.api.model.ActivationPackList;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.api.model.OfferingPack;
import ai.speckitty.charter.api.model.PackPin;
import ai.speckitty.charter.api.model.ResolvedDependency;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Maps the activation set's wire shapes to the activation domain and back.
 *
 * <ul>
 *   <li>A request's {@link ActivationConfig} becomes an {@link ActivationDocument.Built}: the document and its shape
 *       violations. An absent list and {@code []} stay apart: the generated DTO leaves an absent list {@code null}
 *       ({@code containerDefaultToNull}), and only a {@code null} is left unset on the builder.
 *   <li>A stored document becomes its {@link ActivationConfig} in canonical form, through
 *       {@link ActivationDocument#toCanonicalTree()}, whose members and spellings are the schema's own: version 2,
 *       with mission types under {@code selected.mission_type} and {@code deactivated.mission_type} (IC-20). A
 *       replace's answer adds what the write dropped ({@link #toReplaced}).
 *   <li>A closure becomes an {@link ActivationPackList} of {@link OfferingPack}s, each with the {@code artifacts} link
 *       the offering gives it, built here the same way: activations may not name the packs adapter's link builder.
 * </ul>
 */
@Component
public class ActivationMapper {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<Map<String, @Nullable List<String>>> KIND_LISTS = new TypeReference<>() {};
    private static final String PUT = "PUT";

    private final String basePath;

    /**
     * A mapper whose links start at the base path the controllers are mapped under.
     *
     * @param basePath the server prefix, for example {@code /api/v1}; a trailing {@code /} is ignored
     */
    public ActivationMapper(@Value("${charter.api.base-path:/api/v1}") String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    /**
     * The document a request body states.
     *
     * @param config the body, bound and bean-validated
     * @return the document and its shape violations
     */
    public ActivationDocument.Built toDocument(ActivationConfig config) {
        ActivationDocument.Builder builder = ActivationDocument.builder().schemaVersion(config.getSchemaVersion());
        builder.packs(config.getPacks().stream().map(ActivationMapper::packRef).toList());
        ifPresent(
                config.getEnvironment(),
                environment -> environment
                        .getFacts()
                        .forEach(statement -> builder.fact(statement.getFacet(), statement.getValues())));
        kindLists(config.getSelected()).forEach(builder::selected);
        kindLists(config.getDeactivated()).forEach(builder::deactivated);
        return builder.build();
    }

    /**
     * The canonical config of a document.
     *
     * @param document the document
     * @return its config
     */
    public ActivationConfig toConfig(ActivationDocument document) {
        return JSON.convertValue(document.toCanonicalTree(), ActivationConfig.class);
    }

    /**
     * The answer for a stored activation, with the links of every activation answer ({@link #activationLinks}).
     *
     * @param stored the activation
     * @return the answer
     */
    public Activation toActivation(StoredActivation stored) {
        String id = stored.id().value();
        return new Activation(id, stored.revision().token(), toConfig(stored.document()), activationLinks(id));
    }

    /**
     * The links of an activation answer (#409, ruling {@code DM-01M78RKM6Q23PA9QAC80QJKQFF}): its reads ({@code self},
     * {@code collection}, the list of activations it belongs to, {@code artifacts}, {@code packs}, {@code graph}, {@code skipped}, {@code tensions}, {@code effective-context}, the
     * held assets,
     * skills and glossary contexts: {@code assets}, the templated {@code asset}, {@code skills} and {@code glossaries},
     * and the vocabulary: {@code vocabulary-terms}, {@code vocabulary-contextive} and {@code vocabulary-taboos}), the
     * {@code offering} it chooses from, and its writes ({@code edit}, {@code delete}, {@code select}, {@code exclude},
     * {@code apply-preset}), each write with its method. {@code unselect} and {@code include} suit an artifact already
     * selected or excluded, so the activation carries neither. Each link expands the generated path constant of the
     * operation it names: only {@code {activationId}} is filled in, and a template keeps its other variables.
     *
     * @param activationId the activation's id
     * @return the links, in the contract's order
     */
    private Map<String, Link> activationLinks(String activationId) {
        String self = under(ActivationApi.PATH_GET_ACTIVATION, activationId);
        Map<String, Link> links = new LinkedHashMap<>();
        links.put("self", link(self));
        links.put("collection", link(basePath + ActivationApi.PATH_LIST_ACTIVATIONS));
        links.put(
                "artifacts",
                templated(under(ActivationApi.PATH_LIST_EFFECTIVE_ARTIFACTS, activationId) + "{?kind,state}"));
        links.put("offering", link(basePath + OfferingApi.PATH_GET_OFFERING));
        links.put(
                "edit",
                link(under(ActivationApi.PATH_REPLACE_ACTIVATION, activationId)).method(PUT));
        links.put(
                "delete",
                link(under(ActivationApi.PATH_DELETE_ACTIVATION, activationId)).method("DELETE"));
        links.put(
                "select",
                templated(under(ActivationApi.PATH_SELECT_ACTIVATION_ARTIFACT, activationId))
                        .method(PUT));
        links.put(
                "exclude",
                templated(under(ActivationApi.PATH_DEACTIVATE_ACTIVATION_ARTIFACT, activationId))
                        .method(PUT));
        links.put(
                "apply-preset",
                templated(under(ActivationApi.PATH_APPLY_ACTIVATION_PRESET, activationId))
                        .method(PUT));
        links.put("packs", link(under(ActivationApi.PATH_LIST_ACTIVATION_PACKS, activationId)));
        links.put("graph", link(under(ActivationApi.PATH_GET_EFFECTIVE_GRAPH, activationId)));
        links.put("skipped", link(under(ActivationApi.PATH_GET_ACTIVATION_SKIPPED_REPORT, activationId)));
        links.put("tensions", link(tensions(activationId)));
        links.put("effective-context", effectiveContextTemplate(activationId));
        links.put(
                "consultation",
                templated(under(ActivationApi.PATH_GET_EFFECTIVE_CONSULTATION_CONTEXT, activationId)
                        + "{?missionType,action,agentProfile,consult*,env*,include*,depth}"));
        links.put("assets", link(under(EffectiveAssetsApi.PATH_LIST_EFFECTIVE_ASSETS, activationId)));
        links.put("asset", templated(under(EffectiveAssetsApi.PATH_GET_EFFECTIVE_ASSET, activationId)));
        links.put("skills", link(under(EffectiveSkillsApi.PATH_LIST_EFFECTIVE_SKILLS, activationId)));
        links.put(
                "routing-catalogs",
                link(under(EffectiveRoutingCatalogsApi.PATH_LIST_EFFECTIVE_ROUTING_CATALOGS, activationId)));
        links.put(
                "glossaries", link(under(EffectiveGlossariesApi.PATH_LIST_EFFECTIVE_GLOSSARY_CONTEXTS, activationId)));
        links.put("vocabulary-terms", link(under(VocabularyApi.PATH_LIST_ACTIVATION_VOCABULARY_TERMS, activationId)));
        links.put(
                "vocabulary-contextive",
                link(under(VocabularyApi.PATH_GET_ACTIVATION_VOCABULARY_CONTEXTIVE, activationId)));
        links.put("vocabulary-taboos", link(under(VocabularyApi.PATH_LIST_ACTIVATION_VOCABULARY_TABOOS, activationId)));
        return links;
    }

    /**
     * The base path and a contract path template with its {@code {activationId}} filled in, the id percent-encoded as
     * one segment; the template's other variables are left for the client to expand.
     */
    private String under(String template, String activationId) {
        return basePath
                + template.replace("{activationId}", UriUtils.encodePathSegment(activationId, StandardCharsets.UTF_8));
    }

    /**
     * The answer of {@code getActivation}: the stored activation, with the deny entries the floor or a lock overrides.
     *
     * @param stored the activation
     * @param denyNotApplied those entries, in the order to list them
     * @return the answer
     */
    public Activation toActivation(StoredActivation stored, List<ArtifactRef> denyNotApplied) {
        Activation answer = toActivation(stored);
        if (!denyNotApplied.isEmpty()) {
            answer.setDenyNotApplied(
                    denyNotApplied.stream().map(ArtifactRef::urn).toList());
        }
        return answer;
    }

    /**
     * The answer of a {@code replaceActivation}: the stored activation, with what the write dropped from the body (A4,
     * B1). {@code dropped} and {@code droppedPins} are present only when the write dropped one, so a replace that
     * dropped nothing answers as a read does.
     *
     * @param written the write's outcome
     * @return the answer
     */
    public Activation toReplaced(ActivationService.Written written) {
        Activation answer = toActivation(written.stored());
        if (!written.dropped().isEmpty()) {
            answer.setDropped(ActivationChangeMapper.references(written.dropped()));
        }
        if (!written.droppedPins().isEmpty()) {
            answer.setDroppedPins(ActivationChangeMapper.pins(written.droppedPins()));
        }
        return answer;
    }

    /**
     * The path of an activation, which its {@code self} link and the {@code Location} of its creation name.
     *
     * @param activationId the activation's id
     * @return the absolute path
     */
    public String self(String activationId) {
        return under(ActivationApi.PATH_GET_ACTIVATION, activationId);
    }

    /**
     * The list of activations ({@code listActivations}, #723): each readable one with its revision and its {@code self},
     * and the ids of the unreadable ones.
     *
     * @param listed the stored activations, as the service listed them
     * @return the answer
     */
    public ActivationList toList(ActivationService.Listed listed) {
        List<ActivationListEntry> items = listed.readable().stream()
                .map(stored -> new ActivationListEntry(
                        stored.id().value(),
                        stored.revision().token(),
                        listEntryLinks(stored.id().value())))
                .toList();
        List<String> unreadable =
                listed.unreadable().stream().map(ActivationId::value).toList();
        return new ActivationList(
                items, unreadable, Map.of("self", link(basePath + ActivationApi.PATH_LIST_ACTIVATIONS)));
    }

    private Map<String, Link> listEntryLinks(String activationId) {
        Map<String, Link> links = new LinkedHashMap<>();
        links.put("self", link(self(activationId)));
        links.put("collection", link(basePath + ActivationApi.PATH_LIST_ACTIVATIONS));
        return links;
    }

    /**
     * The path of the tensions read of an activation ({@code getActivationTensions}, ADR-0045 decision 11).
     *
     * @param activationId the activation's id
     * @return the path, with the base path
     */
    public String tensions(String activationId) {
        return under(ActivationApi.PATH_GET_ACTIVATION_TENSIONS, activationId);
    }

    /**
     * The path of the exclusion write of one artifact of an activation ({@code deactivateActivationArtifact}), from the
     * contract's path template, every variable filled in.
     *
     * @param activationId the activation's id
     * @param kindToken the artifact's kind token
     * @param artifactId the artifact's id
     * @return the path, with the base path
     */
    public String exclusion(String activationId, String kindToken, String artifactId) {
        return expand(ActivationApi.PATH_DEACTIVATE_ACTIVATION_ARTIFACT, activationId, kindToken, artifactId);
    }

    /**
     * The path of the read of one artifact under an activation ({@code getEffectiveArtifact}, or the profile's literal
     * route for an agent profile).
     *
     * @param activationId the activation's id
     * @param kindToken the artifact's kind token
     * @param artifactId the artifact's id
     * @return the absolute path, each segment percent-encoded
     */
    public String effectiveArtifact(String activationId, String kindToken, String artifactId) {
        return href("activations", activationId, "artifacts", kindToken, artifactId);
    }

    /**
     * The path of the pack-scoped read of one artifact.
     *
     * @param packId the pack's configured id
     * @param kindToken the artifact's kind token
     * @param artifactId the artifact's id
     * @return the absolute path, each segment percent-encoded
     */
    public String packArtifact(String packId, String kindToken, String artifactId) {
        return href("packs", packId, "artifacts", kindToken, artifactId);
    }

    /**
     * The path of the read of one step of a mission type under an activation ({@code getEffectiveMissionStep}). The
     * missions edge serves it; this slice may not name the missions edge, so it expands the contract's path template.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param stepId the step's id
     * @return the absolute path, each variable strictly percent-encoded
     */
    public String effectiveMissionStep(String activationId, String missionTypeId, String stepId) {
        return expand(EffectiveMissionTypesApi.PATH_GET_EFFECTIVE_MISSION_STEP, activationId, missionTypeId, stepId);
    }

    /**
     * The path of the effective prompt of one step under an activation ({@code getEffectiveStepPrompt}), from the
     * contract's path template.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param action the step's id
     * @return the absolute path, each variable strictly percent-encoded
     */
    public String prompt(String activationId, String missionTypeId, String action) {
        return expand(ActivationApi.PATH_GET_EFFECTIVE_STEP_PROMPT, activationId, missionTypeId, action);
    }

    /**
     * The path of the profile selection of one step under an activation ({@code selectAgentProfileForStep}, FR-012),
     * without a context, from the contract's path template.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param action the step's id
     * @return the absolute path, each variable strictly percent-encoded
     */
    public String stepProfileSelection(String activationId, String missionTypeId, String action) {
        return expand(
                EffectiveAgentProfilesApi.PATH_SELECT_AGENT_PROFILE_FOR_STEP, activationId, missionTypeId, action);
    }

    /**
     * The path of the effective action context of one step under an activation ({@code getEffectiveActionContext}),
     * without a {@code depth}, from the contract's path template.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param action the step's id
     * @return the absolute path, each variable strictly percent-encoded
     */
    public String effectiveContext(String activationId, String missionTypeId, String action) {
        return expand(ActivationApi.PATH_GET_EFFECTIVE_ACTION_CONTEXT, activationId, missionTypeId, action);
    }

    /**
     * The path of the consultation context of an activation ({@code getEffectiveConsultationContext}, ADR-0088),
     * without a query.
     *
     * @param activationId the activation's id
     * @return the absolute path, the id percent-encoded
     */
    public String consultationContext(String activationId) {
        return under(ActivationApi.PATH_GET_EFFECTIVE_CONSULTATION_CONTEXT, activationId);
    }

    /**
     * The path of the effective artifact list of an activation ({@code listEffectiveArtifacts}), without a query.
     *
     * @param activationId the activation's id
     * @return the absolute path, the id percent-encoded
     */
    public String effectiveArtifacts(String activationId) {
        return under(ActivationApi.PATH_LIST_EFFECTIVE_ARTIFACTS, activationId);
    }

    /**
     * The link to the action context of any step under an activation ({@code getEffectiveActionContext}), as the
     * activation's own {@code effective-context} link gives it: a template over the mission type, the action and the
     * depth.
     *
     * @param activationId the activation's id
     * @return the templated link
     */
    public Link effectiveContextTemplate(String activationId) {
        return templated(under(ActivationApi.PATH_GET_EFFECTIVE_ACTION_CONTEXT, activationId) + "{?depth}");
    }

    /**
     * The path of the pack-scoped read of one step of a mission type ({@code getPackMissionStep}).
     *
     * @param packId the pack's configured id
     * @param missionTypeId the mission type's id
     * @param stepId the step's id
     * @return the absolute path, each variable strictly percent-encoded
     */
    public String packMissionStep(String packId, String missionTypeId, String stepId) {
        return expand(MissionTypesApi.PATH_GET_PACK_MISSION_STEP, packId, missionTypeId, stepId);
    }

    /** The base path and a contract path template, its variables strictly encoded, so each stays one segment. */
    private String expand(String template, String... values) {
        return UriComponentsBuilder.fromPath(basePath + template)
                .encode()
                .buildAndExpand((Object[]) values)
                .toUriString();
    }

    /**
     * The answer of the closure read.
     *
     * @param activationId the activation's id
     * @param snapshot its closure
     * @return the packs in dependency order, with the read's {@code self} link
     */
    public ActivationPackList toPackList(String activationId, ClosureSnapshot snapshot) {
        List<OfferingPack> packs =
                snapshot.packs().stream().map(this::offeringPack).toList();
        return new ActivationPackList(packs, Map.of("self", link(href("activations", activationId, "packs"))));
    }

    private OfferingPack offeringPack(ClosureSnapshot.PackEntry entry) {
        return new OfferingPack(
                entry.packId(),
                entry.descriptorPackId(),
                OfferingPack.LevelEnum.fromValue(entry.level()),
                entry.name(),
                entry.version(),
                entry.dependsOn().stream()
                        .map(edge -> new ResolvedDependency(edge.descriptorPackId(), edge.range(), edge.version()))
                        .toList(),
                Map.of("artifacts", link(href("packs", entry.packId(), "artifacts"))));
    }

    private static PackRef packRef(PackPin pin) {
        return new PackRef(new PackIdentifier(pin.getPackId()), Optional.ofNullable(pin.getVersion()));
    }

    private static ArtifactKind kindOf(String token) {
        return ArtifactKind.fromToken(token)
                .orElseThrow(() -> new IllegalArgumentException("The contract names no kind '" + token + "'."));
    }

    /** The lists of a {@code selected} or {@code deactivated} member, by kind; a {@code null} list is left out. */
    private static Map<ArtifactKind, List<String>> kindLists(@Nullable Object member) {
        if (member == null) {
            return Map.of();
        }
        Map<ArtifactKind, List<String>> lists = new LinkedHashMap<>();
        JSON.convertValue(member, KIND_LISTS).forEach((token, ids) -> {
            if (ids != null) {
                lists.put(kindOf(token), ids);
            }
        });
        return lists;
    }

    private static <T> void ifPresent(@Nullable T value, Consumer<T> use) {
        if (value != null) {
            use.accept(value);
        }
    }

    private String href(String... segments) {
        return basePath
                + Arrays.stream(segments)
                        .map(segment -> "/" + UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8))
                        .collect(Collectors.joining());
    }

    private static Link link(String href) {
        return new Link(href);
    }

    private static Link templated(String template) {
        return new Link(template).templated(true);
    }
}
