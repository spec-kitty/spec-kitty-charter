package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.application.ActivationExclusionService;
import ai.speckitty.charter.activations.application.ActivationPresetService;
import ai.speckitty.charter.activations.application.ActivationSelectionService;
import ai.speckitty.charter.activations.application.ActivationService;
import ai.speckitty.charter.activations.application.ActivationWrites;
import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.application.TensionReadService;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.EffectiveSet;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.Include;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.api.ActivationApi;
import ai.speckitty.charter.api.model.Activation;
import ai.speckitty.charter.api.model.ActivationChange;
import ai.speckitty.charter.api.model.ActivationConfig;
import ai.speckitty.charter.api.model.ActivationList;
import ai.speckitty.charter.api.model.ActivationPackList;
import ai.speckitty.charter.api.model.ActivationSkippedReport;
import ai.speckitty.charter.api.model.ActivationTensions;
import ai.speckitty.charter.api.model.EffectiveActionContext;
import ai.speckitty.charter.api.model.EffectiveArtifactList;
import ai.speckitty.charter.api.model.EffectiveArtifactRead;
import ai.speckitty.charter.api.model.EffectiveConsultationContext;
import ai.speckitty.charter.api.model.EffectiveGraph;
import ai.speckitty.charter.api.model.EffectiveStepPrompt;
import ai.speckitty.charter.api.model.ExclusionRequest;
import ai.speckitty.charter.api.model.PresetApplication;
import ai.speckitty.charter.api.model.SelectionRequest;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.kernel.transport.HeaderNames;
import ai.speckitty.charter.web.InvalidParameter;
import ai.speckitty.charter.web.ScopeRefusals;
import ai.speckitty.charter.web.WholeListValues;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * The activation set (ADR-0020). The register is built: {@code createActivation}, {@code listActivations} (#723),
 * {@code getActivation},
 * {@code replaceActivation}, {@code deleteActivation} and the closure read {@code listActivationPacks} answer through
 * {@link ActivationService}; the per-artifact writes ({@code selectActivationArtifact},
 * {@code unselectActivationArtifact}, {@code deactivateActivationArtifact} and {@code reactivateActivationArtifact}) and
 * the preset write ({@code applyActivationPreset}) through {@link ActivationSelectionService},
 * {@link ActivationExclusionService} and {@link ActivationPresetService}, each answering the {@code ActivationChange}
 * with the stored revision as its {@code ETag}. A refusal they throw is answered by the problem handlers. The faults
 * {@link ActivationBodyAdvice} found in a write's body ({@link DeferredBody}) go to the use case, which refuses them
 * once the preconditions hold. {@code getActivation} and the effective reads ({@code listEffectiveArtifacts},
 * {@code getActivationSkippedReport}, {@code getActivationTensions} (through {@link TensionReadService}),
 * {@code getEffectiveGraph}, {@code getEffectiveActionContext}, {@code getEffectiveConsultationContext} and
 * {@code getEffectiveStepPrompt}) answer through {@link EffectiveReadService}. Every operation is built, so none carries a {@code ReservedOperation} mark
 * (ADR-0020 D8); an operation reserved later is marked on its method alone, and the composition root's
 * {@code ReservedOperationInterceptor} answers a marked one {@code 501} before the request is bound. A marked method reads
 * and stores nothing ({@code HexagonalArchitectureTest}).
 *
 * <p>The reads answer {@code 304} themselves when the {@code If-None-Match} matches ({@link EntityTags#noneMatch}, a
 * weak comparison), with the {@code ETag} and no body. Spring's {@code HttpEntityMethodProcessor} re-checks only a
 * {@code 200} carrying an {@code ETag}, by the same weak comparison, so the two agree: a tag the service found not
 * matching is one Spring finds not matching. {@code getActivation}'s {@code ETag} is the strong closure tag, over the
 * revision and the closure's own digest, because its {@code denyNotApplied} is judged against the packs of the closure
 * (decision {@code 01M6Y11E55YP5TG1EJ1MDKCFRP}); the four effective reads' tags also name their representation. The four
 * effective reads are verified reads and send the {@code Charter-Source-Fingerprint} they verified on a {@code 200}; the
 * document read and the closure read send none (the closure read reports a change through its {@code ETag}). The
 * writes answer the revision as their {@code ETag} and take it, or the {@code getActivation} tag, as {@code If-Match}.
 *
 * <p>{@code applyActivationPreset} with {@code replace: true} also needs {@code activation:compose}, which the guard
 * cannot judge from the method and path: it is judged here, once the body is read and before anything is looked up, and
 * refused {@code 403 scope_missing} as the guard refuses ({@link ScopeRefusals}). The other writes under
 * {@code activation:modify} (a select, an additive preset) are judged by their effect once the activation is loaded,
 * by {@link ActivationWrites} through {@link RequestWriteAuthority} (B2-3, the compose guarantee).
 */
@RestController
@RequestMapping("${charter.api.base-path:/api/v1}")
public class ActivationController implements ActivationApi {

    /**
     * The scope a replacing preset needs beside its operation's {@code activation:modify} (ADR-0087 amendment of
     * 2026-12-13): replacing a kind's selections in one write is a composing act, the authority of
     * {@code replaceActivation}, as unselecting and excluding are (B2-3).
     */
    private static final String REPLACING_SCOPE = RequestWriteAuthority.COMPOSE_SCOPE;

    /**
     * The most items a page of the effective list holds when it asks {@code include=body} (J5): each item carries a
     * whole artifact, so the page stays near one context's size; the default page size, 50, is within it.
     */
    private static final int MAX_PAGE_WITH_BODIES = 50;

    /** The consultation's own {@code include} value (ADR-0088): the inventory of what it does not list. */
    private static final String NOT_LISTED = "not_listed";

    private final ActivationService activations;
    private final ActivationSelectionService selections;
    private final ActivationExclusionService exclusions;
    private final ActivationPresetService presets;
    private final ActivationMapper mapper;
    private final ActivationChangeMapper changes;
    private final EffectiveReadService effective;
    private final EffectiveReadMapper reads;
    private final EffectiveArtifactMapper artifacts;
    private final TensionReadService tensions;
    private final TensionReadMapper tensionReads;

    /**
     * A controller over the activation register and its per-artifact writes.
     *
     * @param activations the register's use cases
     * @param selections the select and the unselect
     * @param exclusions the deactivate and the re-activate
     * @param presets the preset write
     * @param mapper the document's wire mapper
     * @param changes the per-artifact writes' wire mapper
     * @param effective the effective reads and the document read
     * @param reads the effective reads' wire mapper
     * @param artifacts the wire mapper of the read of one artifact
     * @param tensions the tensions read
     * @param tensionReads the tensions read's wire mapper
     */
    @Autowired
    public ActivationController(
            ActivationService activations,
            ActivationSelectionService selections,
            ActivationExclusionService exclusions,
            ActivationPresetService presets,
            ActivationMapper mapper,
            ActivationChangeMapper changes,
            EffectiveReadService effective,
            EffectiveReadMapper reads,
            EffectiveArtifactMapper artifacts,
            TensionReadService tensions,
            TensionReadMapper tensionReads) {
        this.activations = Objects.requireNonNull(activations, "activations");
        this.selections = Objects.requireNonNull(selections, "selections");
        this.exclusions = Objects.requireNonNull(exclusions, "exclusions");
        this.presets = Objects.requireNonNull(presets, "presets");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.changes = Objects.requireNonNull(changes, "changes");
        this.effective = Objects.requireNonNull(effective, "effective");
        this.reads = Objects.requireNonNull(reads, "reads");
        this.artifacts = Objects.requireNonNull(artifacts, "artifacts");
        this.tensions = Objects.requireNonNull(tensions, "tensions");
        this.tensionReads = Objects.requireNonNull(tensionReads, "tensionReads");
    }

    @Override
    public ResponseEntity<ActivationChange> applyActivationPreset(
            String activationId, String presetId, PresetApplication presetApplication, @Nullable String ifMatch) {
        boolean force = Boolean.TRUE.equals(presetApplication.getForce());
        boolean replace = Boolean.TRUE.equals(presetApplication.getReplace());
        if (replace) {
            ScopeRefusals.require(RequestContextHolder.currentRequestAttributes(), REPLACING_SCOPE);
        }
        return changed(presets.apply(
                new ActivationId(activationId), presetId, force, replace, DeferredBody.recorded(), ifMatch));
    }

    @Override
    public ResponseEntity<Activation> createActivation(ActivationConfig activationConfig) {
        StoredActivation stored = activations.create(mapper.toDocument(activationConfig));
        return created(stored, mapper.toActivation(stored));
    }

    @Override
    public ResponseEntity<ActivationChange> deactivateActivationArtifact(
            String activationId,
            String kind,
            String artifactId,
            ExclusionRequest exclusionRequest,
            @Nullable String ifMatch) {
        Optional<List<String>> cascade =
                Optional.ofNullable(exclusionRequest.getCascade()).map(List::copyOf);
        return changed(exclusions.deactivate(
                new ActivationId(activationId),
                kind,
                artifactId,
                cascade,
                depthOf(exclusionRequest.getDepth()),
                DeferredBody.recorded(),
                ifMatch));
    }

    @Override
    public ResponseEntity<Void> deleteActivation(String activationId, @Nullable String ifMatch) {
        activations.delete(new ActivationId(activationId), ifMatch);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ActivationList> listActivations() {
        return ResponseEntity.ok(mapper.toList(activations.list()));
    }

    @Override
    public ResponseEntity<Activation> getActivation(String activationId, @Nullable String ifNoneMatch) {
        return answer(
                effective.activation(new ActivationId(activationId), ifNoneMatch),
                viewed -> mapper.toActivation(viewed.stored(), viewed.denyNotApplied()));
    }

    @Override
    public ResponseEntity<ActivationSkippedReport> getActivationSkippedReport(
            String activationId, @Nullable String ifNoneMatch) {
        return verified(
                effective.skipped(new ActivationId(activationId), ifNoneMatch),
                EffectiveReadService.Report::sourceFingerprint,
                reads::toSkipped);
    }

    @Override
    public ResponseEntity<ActivationTensions> getActivationTensions(String activationId, @Nullable String ifNoneMatch) {
        return verified(
                tensions.tensions(new ActivationId(activationId), ifNoneMatch),
                TensionReadService.Tensions::sourceFingerprint,
                tensionReads::toTensions);
    }

    @Override
    public ResponseEntity<EffectiveActionContext> getEffectiveActionContext(
            String activationId,
            String missionType,
            String action,
            @Nullable String ifNoneMatch,
            @Nullable List<String> env,
            @Nullable Set<String> include,
            Integer depth) {
        boolean depthGiven = queryParamGiven("depth");
        EnvironmentLens lens = lens(env);
        return verified(
                effective.actionContext(
                        new ActivationId(activationId),
                        new EffectiveTag.ContextQuery(missionType, action, depth),
                        lens,
                        ifNoneMatch),
                EffectiveReadService.ContextRead::sourceFingerprint,
                read -> reads.toContext(read, depthGiven, lens));
    }

    @Override
    public ResponseEntity<EffectiveConsultationContext> getEffectiveConsultationContext(
            String activationId,
            @Nullable String ifNoneMatch,
            @Nullable String missionType,
            @Nullable String action,
            @Nullable String agentProfile,
            @Nullable List<String> consult,
            @Nullable List<String> env,
            @Nullable Set<String> include,
            Integer depth) {
        if (action != null && missionType == null) {
            throw new InvalidParameter(
                    InvalidParameter.In.QUERY,
                    "action",
                    action,
                    "without missionType; an action is named within its mission type, so state both");
        }
        boolean depthGiven = queryParamGiven("depth");
        boolean notListed = queryValues("include").contains(NOT_LISTED);
        EnvironmentLens lens = lens(env, notListed);
        return verified(
                effective.consultation(
                        new ActivationId(activationId),
                        new EffectiveTag.ConsultationQuery(
                                Optional.ofNullable(missionType),
                                Optional.ofNullable(action),
                                Optional.ofNullable(agentProfile),
                                consulted(consult),
                                notListed,
                                depth),
                        lens,
                        ifNoneMatch),
                EffectiveReadService.ConsultationRead::sourceFingerprint,
                read -> reads.toConsultation(read, depthGiven, lens));
    }

    /**
     * The artifacts a consultation asks by name, as the request repeats them: the answer judges each once and its
     * {@code self} repeats the request. The contract's pattern has checked the form {@code <kind>:<id>}; a kind that is
     * not an activatable kind is a {@code 400} problem without a code.
     */
    private static List<ArtifactRef> consulted(@Nullable List<String> consult) {
        List<ArtifactRef> asked = new ArrayList<>();
        for (String value : consult == null ? List.<String>of() : consult) {
            int colon = value.indexOf(':');
            String kind = value.substring(0, colon);
            ArtifactKind parsed = ArtifactKind.fromToken(kind)
                    .filter(ArtifactKind::activatable)
                    .orElseThrow(() -> new InvalidParameter(
                            InvalidParameter.In.QUERY,
                            "consult",
                            value,
                            "whose kind `" + kind + "` is not an activatable kind; write <kind>:<id>"));
            asked.add(new ArtifactRef(parsed, value.substring(colon + 1)));
        }
        return List.copyOf(asked);
    }

    @Override
    public ResponseEntity<EffectiveArtifactRead> getEffectiveArtifact(
            String activationId,
            String kind,
            String artifactId,
            @Nullable String ifNoneMatch,
            @Nullable List<String> env,
            @Nullable Set<String> include,
            Integer depth) {
        OptionalInt given = queryParamGiven("depth") ? OptionalInt.of(depth) : OptionalInt.empty();
        EnvironmentLens lens = lens(env);
        return verified(
                effective.artifact(new ActivationId(activationId), kind, artifactId, depth, lens, ifNoneMatch),
                EffectiveArtifactAnswer::sourceFingerprint,
                answer -> artifacts.toRead(answer, given, lens));
    }

    @Override
    public ResponseEntity<EffectiveGraph> getEffectiveGraph(String activationId, @Nullable String ifNoneMatch) {
        return verified(
                effective.graph(new ActivationId(activationId), ifNoneMatch),
                EffectiveReadService.GraphRead::sourceFingerprint,
                reads::toGraph);
    }

    @Override
    public ResponseEntity<EffectiveStepPrompt> getEffectiveStepPrompt(
            String activationId, String missionType, String action, @Nullable String ifNoneMatch) {
        return verified(
                effective.prompt(
                        new ActivationId(activationId), new EffectiveTag.PromptQuery(missionType, action), ifNoneMatch),
                EffectiveReadService.PromptRead::sourceFingerprint,
                reads::toPrompt);
    }

    @Override
    public ResponseEntity<ActivationPackList> listActivationPacks(String activationId, @Nullable String ifNoneMatch) {
        Function<ClosureSnapshot, ActivationPackList> body = snapshot -> mapper.toPackList(activationId, snapshot);
        return answer(activations.packs(new ActivationId(activationId), ifNoneMatch), body);
    }

    @Override
    public ResponseEntity<EffectiveArtifactList> listEffectiveArtifacts(
            String activationId,
            @Nullable String ifNoneMatch,
            @Nullable List<String> env,
            @Nullable Set<String> include,
            @Nullable String kind,
            @Nullable String state,
            Integer pageSize,
            @Nullable String pageCursor) {
        EnvironmentLens lens = lens(env);
        if (lens.asks(Include.BODY) && pageSize > MAX_PAGE_WITH_BODIES) {
            throw new InvalidParameter(
                    InvalidParameter.In.QUERY,
                    "pageSize",
                    String.valueOf(pageSize),
                    "above " + MAX_PAGE_WITH_BODIES + ", the most items a page that asks include=body holds");
        }
        EffectiveReadService.PageQuery query = new EffectiveReadService.PageQuery(
                Optional.ofNullable(kind).map(ActivationController::kindFilter),
                Optional.ofNullable(state).map(ActivationController::stateFilter),
                pageSize,
                Optional.ofNullable(pageCursor).map(EffectiveCursor::decode),
                lens);
        try {
            return verified(
                    effective.list(new ActivationId(activationId), query, ifNoneMatch),
                    EffectiveReadService.Page::sourceFingerprint,
                    page -> reads.toList(page, queryParamGiven("pageSize")));
        } catch (EffectiveReadService.StaleCursorException anotherSet) {
            throw new InvalidParameter(
                    InvalidParameter.In.QUERY,
                    "pageCursor",
                    Objects.requireNonNull(pageCursor, "pageCursor"),
                    "which belongs to another set of effective artifacts; read the first page again");
        }
    }

    /**
     * Keeps each {@code env} entry whole (I-1 A2), as {@link WholeListValues} says; {@code env} and {@code include} are
     * the list parameters of these operations, and {@link #lens} reads {@code include} from the query itself, so a
     * comma-joined {@code include} is one value the contract does not declare.
     *
     * @param binder the binder of this controller's requests
     */
    @InitBinder
    void keepListValuesWhole(WebDataBinder binder) {
        WholeListValues.register(binder);
    }

    /**
     * The lens of a read's {@code env}, which the contract's pattern has checked, and its {@code include} values as the
     * query repeats them: the generated parameter is a set, which collapses a repeated value, and its conversion splits
     * a value at each comma, so the values are read from the query itself. A value the contract does not declare, a
     * comma-joined one among them, or a value repeated ({@code uniqueItems}), is a {@code 400} problem without a code.
     */
    private static EnvironmentLens lens(@Nullable List<String> env) {
        return lens(env, false);
    }

    /**
     * The lens, as {@link #lens(List)} reads it, of a read whose {@code include} also takes {@code not_listed} (the
     * consultation's, ADR-0088), which the lens does not carry: the caller has read it from the query, and it is
     * skipped here once, so a repeated {@code not_listed} is refused as any repeated value is.
     */
    private static EnvironmentLens lens(@Nullable List<String> env, boolean notListedAllowed) {
        Set<Include> asked = EnumSet.noneOf(Include.class);
        boolean notListedSeen = false;
        for (String token : queryValues("include")) {
            if (notListedAllowed && NOT_LISTED.equals(token)) {
                if (notListedSeen) {
                    throw new InvalidParameter(
                            InvalidParameter.In.QUERY,
                            "include",
                            token,
                            "which the request repeats; ask each value once");
                }
                notListedSeen = true;
                continue;
            }
            Include value = Include.fromToken(token)
                    .orElseThrow(() -> new InvalidParameter(
                            InvalidParameter.In.QUERY,
                            "include",
                            token,
                            InvalidParameter.oneOf(Arrays.stream(Include.values())
                                    .map(Include::token)
                                    .toList())));
            if (!asked.add(value)) {
                throw new InvalidParameter(
                        InvalidParameter.In.QUERY, "include", token, "which the request repeats; ask each value once");
            }
        }
        return EnvironmentLens.of(env == null ? List.of() : env, asked);
    }

    @Override
    public ResponseEntity<ActivationChange> reactivateActivationArtifact(
            String activationId, String kind, String artifactId, @Nullable String ifMatch) {
        return changed(exclusions.reactivate(new ActivationId(activationId), kind, artifactId, ifMatch));
    }

    @Override
    public ResponseEntity<Activation> replaceActivation(
            String activationId,
            ActivationConfig activationConfig,
            @Nullable String ifMatch,
            @Nullable String ifNoneMatch) {
        ActivationService.Written written = activations.put(
                new ActivationId(activationId), mapper.toDocument(activationConfig), ifMatch, ifNoneMatch);
        if (written.created()) {
            return created(written.stored(), mapper.toReplaced(written));
        }
        return ResponseEntity.ok()
                .eTag(EntityTags.quote(written.stored().revision().token()))
                .body(mapper.toReplaced(written));
    }

    @Override
    public ResponseEntity<ActivationChange> selectActivationArtifact(
            String activationId,
            String kind,
            String artifactId,
            SelectionRequest selectionRequest,
            @Nullable String ifMatch) {
        Optional<List<String>> cascade =
                Optional.ofNullable(selectionRequest.getCascade()).map(List::copyOf);
        boolean includeDeactivated = Boolean.TRUE.equals(selectionRequest.getIncludeDeactivated());
        return changed(selections.select(
                new ActivationId(activationId),
                kind,
                artifactId,
                cascade,
                includeDeactivated,
                depthOf(selectionRequest.getDepth()),
                DeferredBody.recorded(),
                ifMatch));
    }

    @Override
    public ResponseEntity<ActivationChange> unselectActivationArtifact(
            String activationId, String kind, String artifactId, @Nullable String ifMatch) {
        return changed(selections.unselect(new ActivationId(activationId), kind, artifactId, ifMatch));
    }

    /** The body's {@code depth}, which its guard has judged: empty when the body did not send one. */
    private static OptionalInt depthOf(@Nullable Integer depth) {
        return depth == null ? OptionalInt.empty() : OptionalInt.of(depth);
    }

    /** A per-artifact write's answer: {@code 200} with the stored revision as the {@code ETag}, a no-op's unchanged. */
    private ResponseEntity<ActivationChange> changed(ActivationWrites.Outcome outcome) {
        return ResponseEntity.ok()
                .eTag(EntityTags.quote(outcome.stored().revision().token()))
                .body(changes.toChange(outcome));
    }

    private ResponseEntity<Activation> created(StoredActivation stored, Activation body) {
        return ResponseEntity.created(URI.create(mapper.self(stored.id().value())))
                .eTag(EntityTags.quote(stored.revision().token()))
                .body(body);
    }

    /** A read's answer: {@code 304} with the {@code ETag} and no body, or {@code 200} with both. */
    private static <T, B> ResponseEntity<B> answer(ActivationService.Read<T> read, Function<T, B> body) {
        return switch (read) {
            case ActivationService.Read.NotModified<T>(String etag) ->
                ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                        .eTag(EntityTags.quote(etag))
                        .build();
            case ActivationService.Read.Found<T>(T value, String etag) ->
                ResponseEntity.ok().eTag(EntityTags.quote(etag)).body(body.apply(value));
        };
    }

    /**
     * A verified read's answer: as {@link #answer}, and on a {@code 200} the {@code Charter-Source-Fingerprint} the read
     * verified; a {@code 304} sends the tag alone.
     */
    private static <T, B> ResponseEntity<B> verified(
            ActivationService.Read<T> read, Function<T, String> fingerprint, Function<T, B> body) {
        return switch (read) {
            case ActivationService.Read.NotModified<T>(String etag) ->
                ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                        .eTag(EntityTags.quote(etag))
                        .build();
            case ActivationService.Read.Found<T>(T value, String etag) ->
                ResponseEntity.ok()
                        .eTag(EntityTags.quote(etag))
                        .header(HeaderNames.SOURCE_FINGERPRINT, fingerprint.apply(value))
                        .body(body.apply(value));
        };
    }

    /** The values of a query parameter as the request repeats them, each decoded; empty when it is absent. */
    private static List<String> queryValues(String name) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .build()
                .getQueryParams()
                .getOrDefault(name, List.of())
                .stream()
                .map(value -> value == null ? "" : UriUtils.decode(value, StandardCharsets.UTF_8))
                .toList();
    }

    /** Whether the request named a query parameter that has a default, so that this is read from the request itself. */
    private static boolean queryParamGiven(String name) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .build()
                .getQueryParams()
                .containsKey(name);
    }

    /** The kind filter: an activatable kind, or a {@code 400} problem without a code that lists them (#411). */
    private static ArtifactKind kindFilter(String token) {
        return ArtifactKind.fromToken(token)
                .filter(ArtifactKind::activatable)
                .orElseThrow(() -> new InvalidParameter(
                        InvalidParameter.In.QUERY,
                        "kind",
                        token,
                        InvalidParameter.oneOf(Arrays.stream(ArtifactKind.values())
                                .filter(ArtifactKind::activatable)
                                .map(ArtifactKind::token)
                                .toList())));
    }

    /** The state filter: one of the three states, or a {@code 400} problem without a code that lists them (#411). */
    private static EffectiveSet.State stateFilter(String token) {
        return Arrays.stream(EffectiveSet.State.values())
                .filter(state -> state.token().equals(token))
                .findFirst()
                .orElseThrow(() -> new InvalidParameter(
                        InvalidParameter.In.QUERY,
                        "state",
                        token,
                        InvalidParameter.oneOf(Arrays.stream(EffectiveSet.State.values())
                                .map(EffectiveSet.State::token)
                                .toList())));
    }
}
