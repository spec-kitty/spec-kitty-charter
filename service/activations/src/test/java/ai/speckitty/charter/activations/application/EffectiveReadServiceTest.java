package ai.speckitty.charter.activations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import ai.speckitty.charter.activations.application.ActivationService.Read;
import ai.speckitty.charter.activations.application.EffectiveReadService.After;
import ai.speckitty.charter.activations.application.EffectiveReadService.ConsultationRead;
import ai.speckitty.charter.activations.application.EffectiveReadService.ContextRead;
import ai.speckitty.charter.activations.application.EffectiveReadService.GraphRead;
import ai.speckitty.charter.activations.application.EffectiveReadService.Page;
import ai.speckitty.charter.activations.application.EffectiveReadService.PageQuery;
import ai.speckitty.charter.activations.application.EffectiveReadService.Report;
import ai.speckitty.charter.activations.application.EffectiveReadService.StaleCursorException;
import ai.speckitty.charter.activations.application.EffectiveReadService.Viewed;
import ai.speckitty.charter.activations.domain.ActionContext;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.ClosureSnapshots;
import ai.speckitty.charter.activations.domain.Consultation;
import ai.speckitty.charter.activations.domain.EffectiveArtifactRead;
import ai.speckitty.charter.activations.domain.EffectiveContext;
import ai.speckitty.charter.activations.domain.EffectivePrompt;
import ai.speckitty.charter.activations.domain.EffectiveSet;
import ai.speckitty.charter.activations.domain.EffectiveSet.Bucket;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EffectiveSkippedReport.DenyNotApplied;
import ai.speckitty.charter.activations.domain.EffectiveSkippedReport.DenyReason;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.GraphSnapshot;
import ai.speckitty.charter.activations.domain.Include;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.activations.domain.NodeRef;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.transport.EntityTags;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The effective reads over an in-memory register and a counting fake of the packs (IC-09, E19, NFR-007): every request
 * opens exactly one session, asks the merge and the in-force resolution of it once each, and a {@code 304} asks neither.
 * The effective list is ordered by kind and then by id, paged by a keyset cursor that binds the tag of its set, and its
 * {@code summary} counts the whole set. The tags are the {@link EffectiveTag}s of the representation read.
 */
class EffectiveReadServiceTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private static final ArtifactRef A = new ArtifactRef(ArtifactKind.DIRECTIVE, "A");
    private static final ArtifactRef B = new ArtifactRef(ArtifactKind.DIRECTIVE, "B");
    private static final ArtifactRef C = new ArtifactRef(ArtifactKind.DIRECTIVE, "C");
    private static final ArtifactRef T1 = new ArtifactRef(ArtifactKind.TACTIC, "t1");
    private static final String SOURCE = "sha256:source";
    private static final String CLOSURE = "sha256:closure";

    private final InMemoryActivationRepository repository = new InMemoryActivationRepository();
    private FakeAvailablePacks packs;
    private EffectiveReadService service;
    private StoredActivation stored;

    @BeforeEach
    void setUp() {
        packs = new FakeAvailablePacks(closure(CLOSURE));
        packs.merged(merged());
        packs.resolves(query -> answer());
        service = new EffectiveReadService(repository, packs);
        stored = repository
                .create(
                        ID,
                        ActivationDocument.builder()
                                .packs(List.of(PackRef.of(new PackIdentifier("main"))))
                                .selected(ArtifactKind.DIRECTIVE, List.of("A"))
                                .selected(ArtifactKind.TACTIC, List.of("t1"))
                                .deactivated(ArtifactKind.DIRECTIVE, List.of("C"))
                                .build()
                                .document())
                .orElseThrow();
    }

    private static ClosureSnapshot closure(String closureFingerprint) {
        return ClosureSnapshots.snapshot()
                .pack("main", "1.0.0")
                .held(ArtifactKind.DIRECTIVE, "A", "B", "C")
                .held(ArtifactKind.TACTIC, "t1")
                .fingerprint(SOURCE)
                .closureFingerprint(closureFingerprint)
                .build();
    }

    private static MergedSnapshot merged() {
        Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>();
        for (ArtifactRef ref : List.of(T1, C, B, A)) {
            winners.put(ref, new MergedSnapshot.Winner("main", PackLevel.ORG, Policy.OPEN, Optional.empty()));
        }
        MergedSnapshot.Edge suggests =
                new MergedSnapshot.Edge(A, B, RelationType.SUGGESTS, Optional.of("when"), Optional.of("why"));
        return new MergedSnapshot(winners, List.of(suggests), List.of());
    }

    private static ArtifactState state(ArtifactRef ref, State state, Reason reason, Optional<Bucket> bucket) {
        return new ArtifactState(ref, state, reason, false, List.of(), List.of(), bucket);
    }

    private static InForceAnswer answer() {
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>();
        states.put(T1, state(T1, State.ACTIVE, Reason.SELECTED, Optional.empty()));
        states.put(C, state(C, State.EXCLUDED, Reason.DEACTIVATED, Optional.of(Bucket.DEACTIVATED)));
        states.put(B, state(B, State.INACTIVE, Reason.NOT_SELECTED, Optional.empty()));
        states.put(A, state(A, State.ACTIVE, Reason.SELECTED, Optional.empty()));
        return new InForceAnswer(
                states,
                List.of(),
                List.of(new DenyNotApplied(B, DenyReason.LOCKED), new DenyNotApplied(A, DenyReason.REQUIRED)),
                List.of(),
                List.of(),
                List.of(),
                Map.of());
    }

    private static PageQuery everything() {
        return new PageQuery(Optional.empty(), Optional.empty(), 50, Optional.empty(), EnvironmentLens.NONE);
    }

    private Page page(PageQuery query) {
        return found(service.list(ID, query, null)).value();
    }

    /** The found answer, asserted to be one, so a read that is not found fails on an assertion. */
    private static <T> Read.Found<T> found(Read<T> read) {
        assertThat(read).isInstanceOf(Read.Found.class);
        return (Read.Found<T>) read;
    }

    private static EffectiveTag.Query tagQuery(PageQuery query) {
        return new EffectiveTag.Query(query.state(), query.kind(), query.after().map(After::cursor), query.pageSize());
    }

    private String tagOf(PageQuery query) {
        return EffectiveTag.artifacts(stored.revision(), closure(CLOSURE), tagQuery(query))
                .token();
    }

    // ---- listEffectiveArtifacts

    @Test
    void theListHoldsEveryArtifactOfTheMergedClosureOrderedByKindThenId() {
        Page page = page(everything());

        assertThat(page.items()).extracting(EffectiveArtifact::ref).containsExactly(A, B, C, T1);
        assertThat(page.items())
                .extracting(EffectiveArtifact::state)
                .containsExactly(State.ACTIVE, State.INACTIVE, State.EXCLUDED, State.ACTIVE);
        assertThat(page.next()).isEmpty();
        assertThat(page.sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(page.governanceFingerprint()).as("the closure's own digest").isEqualTo(CLOSURE);
        assertThat(page.stored()).isEqualTo(stored);
    }

    @Test
    void theKindAndTheStateFilterTheListAndNotTheSummary() {
        Page directives = page(new PageQuery(
                Optional.of(ArtifactKind.DIRECTIVE), Optional.empty(), 50, Optional.empty(), EnvironmentLens.NONE));
        Page active = page(
                new PageQuery(Optional.empty(), Optional.of(State.ACTIVE), 50, Optional.empty(), EnvironmentLens.NONE));
        Page both = page(new PageQuery(
                Optional.of(ArtifactKind.TACTIC),
                Optional.of(State.INACTIVE),
                50,
                Optional.empty(),
                EnvironmentLens.NONE));

        assertThat(directives.items()).extracting(EffectiveArtifact::ref).containsExactly(A, B, C);
        assertThat(active.items()).extracting(EffectiveArtifact::ref).containsExactly(A, T1);
        assertThat(both.items()).isEmpty();
        assertThat(both.summary().active())
                .as("the summary counts the whole set")
                .isEqualTo(2);
        assertThat(directives.summary()).isEqualTo(active.summary());
    }

    @Test
    void aKeysetCursorPagesTheSetAndTheSummaryIsTheSameOnEveryPage() {
        Page first = page(new PageQuery(Optional.empty(), Optional.empty(), 3, Optional.empty(), EnvironmentLens.NONE));

        assertThat(first.items()).extracting(EffectiveArtifact::ref).containsExactly(A, B, C);
        assertThat(first.next()).isPresent();
        assertThat(first.next().orElseThrow().position()).isEqualTo(C);
        After after = new After(C, first.next().orElseThrow().setTag(), "cursor-1");

        Page second =
                page(new PageQuery(Optional.empty(), Optional.empty(), 3, Optional.of(after), EnvironmentLens.NONE));

        assertThat(second.items()).extracting(EffectiveArtifact::ref).containsExactly(T1);
        assertThat(second.next()).isEmpty();
        assertThat(second.summary()).isEqualTo(first.summary());
        assertThat(second.summary().active()).isEqualTo(2);
        assertThat(second.summary().excluded()).isEqualTo(1);
    }

    @Test
    void aPageHoldsAtMostItsPageSizeAndStopsStrictlyAfterTheCursorsPosition() {
        Page first = page(new PageQuery(Optional.empty(), Optional.empty(), 1, Optional.empty(), EnvironmentLens.NONE));
        After after = new After(A, first.next().orElseThrow().setTag(), "c");

        Page second =
                page(new PageQuery(Optional.empty(), Optional.empty(), 2, Optional.of(after), EnvironmentLens.NONE));

        assertThat(first.items()).extracting(EffectiveArtifact::ref).containsExactly(A);
        assertThat(second.items()).extracting(EffectiveArtifact::ref).containsExactly(B, C);
        assertThat(second.next().orElseThrow().position()).isEqualTo(C);
    }

    @Test
    void theCursorBindsTheTagOfItsSetAndAnotherSetRefusesIt() {
        Page first = page(
                new PageQuery(Optional.empty(), Optional.of(State.ACTIVE), 1, Optional.empty(), EnvironmentLens.NONE));
        String setTag = first.next().orElseThrow().setTag();

        PageQuery sameSet = new PageQuery(
                Optional.empty(),
                Optional.of(State.ACTIVE),
                1,
                Optional.of(new After(A, setTag, "c")),
                EnvironmentLens.NONE);
        PageQuery anotherFilter = new PageQuery(
                Optional.empty(),
                Optional.of(State.INACTIVE),
                1,
                Optional.of(new After(A, setTag, "c")),
                EnvironmentLens.NONE);
        PageQuery anotherKind = new PageQuery(
                Optional.of(ArtifactKind.TACTIC),
                Optional.of(State.ACTIVE),
                1,
                Optional.of(new After(A, setTag, "c")),
                EnvironmentLens.NONE);
        PageQuery foreign = new PageQuery(
                Optional.empty(),
                Optional.of(State.ACTIVE),
                1,
                Optional.of(new After(A, "sha256:" + "0".repeat(64), "c")),
                EnvironmentLens.NONE);

        assertThat(page(sameSet).items()).extracting(EffectiveArtifact::ref).containsExactly(T1);
        for (PageQuery refused : List.of(anotherFilter, anotherKind, foreign)) {
            assertThatThrownBy(() -> service.list(ID, refused, null)).isInstanceOf(StaleCursorException.class);
        }
    }

    @Test
    void aCursorOfTheSetBeforeAPackOfTheClosureChangedIsRefused() {
        Page first = page(new PageQuery(Optional.empty(), Optional.empty(), 1, Optional.empty(), EnvironmentLens.NONE));
        After after = new After(A, first.next().orElseThrow().setTag(), "c");
        packs.answer(closure("sha256:changed"));

        assertThatThrownBy(() -> service.list(
                        ID,
                        new PageQuery(Optional.empty(), Optional.empty(), 1, Optional.of(after), EnvironmentLens.NONE),
                        null))
                .isInstanceOf(StaleCursorException.class);
    }

    @Test
    void aCursorOfTheSetBeforeTheDocumentChangedIsRefused() {
        Page first = page(new PageQuery(Optional.empty(), Optional.empty(), 1, Optional.empty(), EnvironmentLens.NONE));
        After after = new After(A, first.next().orElseThrow().setTag(), "c");
        repository.replace(
                ID,
                Optional.of(stored.revision()),
                ActivationDocument.builder()
                        .packs(List.of(PackRef.of(new PackIdentifier("main"))))
                        .build()
                        .document());

        assertThatThrownBy(() -> service.list(
                        ID,
                        new PageQuery(Optional.empty(), Optional.empty(), 1, Optional.of(after), EnvironmentLens.NONE),
                        null))
                .isInstanceOf(StaleCursorException.class);
    }

    @Test
    void theETagIsTheTagOfTheRepresentationReadAndNoOtherRepresentationHasIt() {
        PageQuery plain = everything();
        PageQuery active =
                new PageQuery(Optional.empty(), Optional.of(State.ACTIVE), 50, Optional.empty(), EnvironmentLens.NONE);
        PageQuery smaller =
                new PageQuery(Optional.empty(), Optional.empty(), 10, Optional.empty(), EnvironmentLens.NONE);

        Read.Found<Page> found = found(service.list(ID, plain, null));

        assertThat(found.etag()).isEqualTo(tagOf(plain));
        assertThat(tagOf(active)).isNotEqualTo(found.etag());
        assertThat(tagOf(smaller)).isNotEqualTo(found.etag());
        assertThat(found(service.list(ID, active, null)).etag()).isEqualTo(tagOf(active));
        assertThat(service.list(ID, active, EntityTags.quote(found.etag())))
                .as("the tag of another representation never matches")
                .isInstanceOf(Read.Found.class);
    }

    @Test
    void aMatchingIfNoneMatchIs304AndAsksNeitherTheMergeNorTheResolution() {
        String etag = tagOf(everything());

        Read<Page> read = service.list(ID, everything(), EntityTags.quote(etag));

        assertThat(read).isEqualTo(new Read.NotModified<Page>(etag));
        assertThat(packs.calls())
                .as("the one verified read that computes the tag")
                .isEqualTo(1);
        assertThat(packs.merges()).isZero();
        assertThat(packs.queries()).isEmpty();
    }

    @Test
    void aReadOpensOneSessionAndAsksTheMergeAndTheResolutionOnceWithTheDocumentsQuery() {
        page(everything());

        assertThat(packs.calls()).as("E19: one verified read").isEqualTo(1);
        assertThat(packs.lastRoots()).isEqualTo(List.of(new PackIdentifier("main")));
        assertThat(packs.merges()).isEqualTo(1);
        assertThat(packs.queries()).hasSize(1);
        assertThat(packs.queries().getFirst().selected()).containsExactlyInAnyOrder(A, T1);
        assertThat(packs.queries().getFirst().deactivated()).containsExactly(C);
    }

    @Test
    void anUnknownActivationIs404AndReadsNothing() {
        assertThatThrownBy(() -> service.list(new ActivationId("nope"), everything(), null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThatThrownBy(() -> service.skipped(new ActivationId("nope"), null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThatThrownBy(() -> service.activation(new ActivationId("nope"), null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThat(packs.calls()).isZero();
    }

    @Test
    void aClosureThatNamesAPackNoLongerConfiguredIs500PackUnreadable() {
        packs.answer(ClosureSnapshot.unresolved(Set.of("main")));

        for (Runnable read : List.<Runnable>of(
                () -> service.list(ID, everything(), null),
                () -> service.skipped(ID, null),
                () -> service.activation(ID, null))) {
            assertThatThrownBy(read::run)
                    .isInstanceOfSatisfying(
                            CharterRefusal.class,
                            refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
        }
    }

    @Test
    void aRefusalOfTheComposeOrTheMergeReachesTheCallerUnchangedAndTheAnswerIsNeverPartial() {
        CharterRefusal compose = new CharterRefusal(RefusalCode.PACK_SIBLING_CONFLICT, "two packs contest A");
        packs.refuse(compose);
        assertThatThrownBy(() -> service.list(ID, everything(), null)).isSameAs(compose);
        assertThatThrownBy(() -> service.skipped(ID, null)).isSameAs(compose);
        assertThatThrownBy(() -> service.activation(ID, null)).isSameAs(compose);

        packs.answer(closure(CLOSURE));
        CharterRefusal merge =
                new CharterRefusal(RefusalCode.OVERRIDE_NOT_PERMITTED, "a layer override breaks the level");
        packs.resolves(query -> {
            throw merge;
        });
        assertThatThrownBy(() -> service.list(ID, everything(), null)).isSameAs(merge);
        assertThatThrownBy(() -> service.skipped(ID, null)).isSameAs(merge);
    }

    // ---- getActivationSkippedReport

    @Test
    void theSkippedReportHoldsTheTypedBucketsTheRevisionAndTheTwoFingerprints() {
        Read.Found<Report> found = found(service.skipped(ID, null));
        assertThat(found.etag())
                .isEqualTo(EffectiveTag.skipped(stored.revision(), closure(CLOSURE))
                        .token());
        assertThat(found.value().stored()).isEqualTo(stored);
        assertThat(found.value().sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(found.value().governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(found.value().skipped().skippedDeactivated()).hasSize(1);
        assertThat(found.value().skipped().denyNotApplied()).hasSize(2);
        assertThat(packs.calls()).isEqualTo(1);
        assertThat(packs.merges()).isEqualTo(1);
        assertThat(packs.queries()).hasSize(1);
    }

    @Test
    void theSkippedReportsTagIsNotTheListsAndAMatchingIfNoneMatchIs304WithoutTheMerge() {
        String skippedTag =
                EffectiveTag.skipped(stored.revision(), closure(CLOSURE)).token();

        assertThat(skippedTag).isNotEqualTo(tagOf(everything()));
        assertThat(service.skipped(ID, EntityTags.quote(skippedTag)))
                .isEqualTo(new Read.NotModified<Report>(skippedTag));
        assertThat(service.skipped(ID, EntityTags.quote(tagOf(everything()))))
                .as("the list's tag is no tag of the report")
                .isInstanceOf(Read.Found.class);
        assertThat(packs.merges()).as("only the second read merged").isEqualTo(1);
    }

    // ---- getActivation

    @Test
    void getActivationAnswersTheClosureTagAndTheDenyEntriesTheFloorOrALockOverrides() {
        Read.Found<Viewed> found = found(service.activation(ID, null));
        assertThat(found.etag())
                .isEqualTo(EffectiveTag.activation(stored.revision(), closure(CLOSURE))
                        .token());
        assertThat(found.etag()).isNotEqualTo(stored.revision().token());
        assertThat(found.value().stored()).isEqualTo(stored);
        assertThat(found.value().denyNotApplied()).containsExactly(A, B);
        assertThat(packs.calls()).isEqualTo(1);
        assertThat(packs.queries()).hasSize(1);
    }

    @Test
    void getActivationOfADocumentWithNothingNotAppliedHasNoDenyEntries() {
        packs.resolves(query -> InForceAnswer.empty());

        Read.Found<Viewed> found = found(service.activation(ID, null));

        assertThat(found.value().denyNotApplied()).isEmpty();
    }

    @Test
    void getActivationTakesTheClosureTagAsIfNoneMatchAndNotTheRevision() {
        String tag =
                EffectiveTag.activation(stored.revision(), closure(CLOSURE)).token();

        assertThat(service.activation(ID, EntityTags.quote(tag))).isEqualTo(new Read.NotModified<Viewed>(tag));
        assertThat(packs.queries()).as("a 304 resolves nothing").isEmpty();
        assertThat(service.activation(ID, EntityTags.quote(stored.revision().token())))
                .as("the revision is no tag of this read")
                .isInstanceOf(Read.Found.class);
    }

    @Test
    void getActivationsTagChangesWithAPackOfTheClosure() {
        String before = found(service.activation(ID, null)).etag();
        packs.answer(closure("sha256:changed"));

        assertThat(service.activation(ID, EntityTags.quote(before))).isInstanceOf(Read.Found.class);
    }

    // ---- getEffectiveGraph and getEffectiveActionContext (IC-11)

    private static final EffectiveTag.ContextQuery IMPLEMENT =
            new EffectiveTag.ContextQuery("software-dev", "implement", 1);
    private static final ArtifactRef STEP_ENHANCER = new ArtifactRef(ArtifactKind.STEP_ENHANCEMENT, "x");

    private static GraphSnapshot graph() {
        return new GraphSnapshot(
                List.of(NodeRef.of(A), NodeRef.of(B)),
                List.of(new GraphSnapshot.Edge(NodeRef.of(A), RelationType.REQUIRES, NodeRef.of(B))),
                List.of());
    }

    private static ActionContext walked() {
        return new ActionContext(
                true,
                List.of(new ActionContext.Reached(A, List.of(T1), ActionContext.AppliesThrough.ACTION)),
                List.of(new ActionContext.SuggestionCandidate(
                        B, Optional.of("when"), Optional.of("why"), ActionContext.AppliesThrough.ACTION)),
                List.of(STEP_ENHANCER));
    }

    private ContextRead context(EffectiveTag.ContextQuery query) {
        return found(service.actionContext(ID, query, EnvironmentLens.NONE, null))
                .value();
    }

    @Test
    void theGraphIsTheSessionsGraphOfTheDocumentsRequestUnderTheTagOfTheGraph() {
        List<InForceQuery> asked = new ArrayList<>();
        packs.graphs(query -> {
            asked.add(query);
            return graph();
        });

        Read.Found<GraphRead> found = found(service.graph(ID, null));

        assertThat(found.value().graph()).isEqualTo(graph());
        assertThat(found.value().stored()).isEqualTo(stored);
        assertThat(found.value().sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(found.value().governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(found.etag())
                .isEqualTo(
                        EffectiveTag.graph(stored.revision(), closure(CLOSURE)).token());
        assertThat(asked).hasSize(1);
        assertThat(asked.getFirst().selected()).containsExactlyInAnyOrder(A, T1);
        assertThat(asked.getFirst().deactivated()).containsExactly(C);
        assertThat(packs.calls()).as("one verified read").isEqualTo(1);
    }

    @Test
    void theGraphAnswers304ToItsOwnTagAndToNoOtherReadsTag() {
        String graphTag =
                EffectiveTag.graph(stored.revision(), closure(CLOSURE)).token();
        String skippedTag =
                EffectiveTag.skipped(stored.revision(), closure(CLOSURE)).token();

        assertThat(service.graph(ID, EntityTags.quote(graphTag))).isEqualTo(new Read.NotModified<GraphRead>(graphTag));
        assertThat(packs.graphReads()).as("a 304 reads no graph").isZero();
        assertThat(service.graph(ID, EntityTags.quote(skippedTag)))
                .as("the skipped report's tag is no tag of the graph")
                .isInstanceOf(Read.Found.class);
        assertThat(packs.graphReads()).isEqualTo(1);
    }

    /** A winner read whose entity is a bare copy of the asked artifact in pack main. */
    private static Optional<EffectiveArtifactRead> winnerOf(FakeAvailablePacks.EffectiveAsk ask) {
        CharterArtifact entity = new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return ask.kind();
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier("main");
            }

            @Override
            public String localId() {
                return ask.id();
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return ask.id();
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
        return Optional.of(
                new EffectiveArtifactRead(entity, "main", PackLevel.ORG, Optional.empty(), ArtifactNodeFacts.NONE));
    }

    @Test
    void aContextThatAsksBodiesAndConsiderationsReadsItsItemsInOneBatchOfTheSameSessionAndOneThatAsksNothingNone() {
        packs.contexts(ask -> walked());
        packs.winners(EffectiveReadServiceTest::winnerOf);

        ContextRead plain = found(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, null))
                .value();
        assertThat(plain.entities()).isEmpty();
        assertThat(packs.entityBatches())
                .as("a read that asks nothing reads no item")
                .isEmpty();
        int sessions = packs.calls();

        ContextRead both = found(service.actionContext(
                        ID,
                        IMPLEMENT,
                        new EnvironmentLens(Map.of(), Set.of(Include.BODY, Include.CONSIDERATIONS)),
                        null))
                .value();

        List<ArtifactRef> listed = both.context().artifacts().stream()
                .map(item -> item.artifact().ref())
                .toList();
        assertThat(both.entities()).containsOnlyKeys(listed);
        assertThat(packs.entityBatches())
                .as("one batch that names each listed item once, whatever it is asked for")
                .containsExactly(listed);
        assertThat(packs.entityBatchNodes())
                .as("the body serves the node, so the batch reads the nodes")
                .containsExactly(true);
        assertThat(packs.effectiveAsks()).as("no read per item").isEmpty();
        assertThat(packs.calls() - sessions).as("one verified read").isEqualTo(1);
    }

    @Test
    void aContextThatAsksConsiderationsAloneReadsNoNode() {
        packs.contexts(ask -> walked());
        packs.winners(EffectiveReadServiceTest::winnerOf);

        ContextRead read = found(service.actionContext(
                        ID, IMPLEMENT, new EnvironmentLens(Map.of(), Set.of(Include.CONSIDERATIONS)), null))
                .value();

        assertThat(read.entities()).isNotEmpty();
        assertThat(packs.entityBatchNodes())
                .as("only the body serves a node, so no graph document is read for the considerations")
                .containsExactly(false);
    }

    @Test
    void aListThatAsksBodiesReadsTheItemsOfItsPageOnlyAndItsTagIsNotTheTagOfTheListWithout() {
        packs.winners(EffectiveReadServiceTest::winnerOf);
        PageQuery bodies = new PageQuery(
                Optional.empty(),
                Optional.empty(),
                2,
                Optional.empty(),
                new EnvironmentLens(Map.of(), Set.of(Include.BODY)));

        Read.Found<Page> found = found(service.list(ID, bodies, null));

        assertThat(found.value().entities().keySet())
                .containsExactlyInAnyOrderElementsOf(found.value().items().stream()
                        .map(EffectiveArtifact::ref)
                        .toList());
        assertThat(packs.entityBatches()).as("one batch of the page's items").hasSize(1);
        assertThat(packs.entityBatches().getFirst()).hasSize(2);
        assertThat(found.etag())
                .isNotEqualTo(found(service.list(
                                ID,
                                new PageQuery(
                                        Optional.empty(), Optional.empty(), 2, Optional.empty(), EnvironmentLens.NONE),
                                null))
                        .etag());
    }

    @Test
    void theContextAnswers304ToItsOwnTagForItsOwnMissionTypeActionAndDepthOnly() {
        String tag = EffectiveTag.context(stored.revision(), closure(CLOSURE), IMPLEMENT)
                .token();
        packs.contexts(ask -> walked());

        assertThat(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, EntityTags.quote(tag)))
                .isEqualTo(new Read.NotModified<ContextRead>(tag));
        assertThat(packs.contextAsks()).as("a 304 walks nothing").isEmpty();
        assertThat(service.actionContext(
                        ID,
                        new EffectiveTag.ContextQuery("software-dev", "implement", 0),
                        EnvironmentLens.NONE,
                        EntityTags.quote(tag)))
                .as("another depth is another representation")
                .isInstanceOf(Read.Found.class);
    }

    @Test
    void theGraphAndTheContextAnswerTagsOfTheirOwnAndAChangeOfThePacksOfTheClosureMovesBoth() {
        packs.contexts(ask -> walked());
        String graph = found(service.graph(ID, null)).etag();
        String context = found(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, null))
                .etag();
        String skipped = found(service.skipped(ID, null)).etag();

        assertThat(new HashSet<>(List.of(graph, context, skipped)))
                .as("three reads, three tags")
                .hasSize(3);
        packs.answer(closure("sha256:changed"));
        assertThat(found(service.graph(ID, null)).etag()).isNotEqualTo(graph);
        assertThat(found(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, null))
                        .etag())
                .isNotEqualTo(context);
    }

    @Test
    void theContextListsTheWalksEntriesAndItsSuggestionThroughTheEffectiveSetsCarrier() {
        packs.contexts(ask -> walked());

        ContextRead read = context(IMPLEMENT);

        assertThat(read.context().artifacts())
                .extracting(item -> item.artifact().ref())
                .as("A is in force and walked, B is not selected and suggested; T1 is in force but not reached")
                .containsExactly(A, B);
        assertThat(read.context().artifacts().get(1).artifact().suggestion())
                .contains(new EffectiveSet.Suggestion(Optional.of("when"), Optional.of("why")));
        assertThat(read.context().enhancements())
                .containsExactly(
                        new EffectiveContext.Enhancement(
                                new NodeRef(NodeKind.ACTION, "software-dev/implement"), List.of(STEP_ENHANCER)),
                        new EffectiveContext.Enhancement(NodeRef.of(A), List.of(T1)));
        assertThat(read.query()).isEqualTo(IMPLEMENT);
        assertThat(read.sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(read.governanceFingerprint()).isEqualTo(CLOSURE);
    }

    @Test
    void theContextNamesThePackOfTheStepsPlaceAndNoneWhenTheSetDoesNotListTheMissionType() {
        packs.contexts(ask -> walked());
        packs.places((type, action) -> Optional.of("main"));

        assertThat(context(IMPLEMENT).stepPack())
                .as("the set lists no mission type")
                .isEmpty();

        ArtifactRef type = new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev");
        packs.answer(ClosureSnapshots.snapshot()
                .pack("main", "1.0.0")
                .held(ArtifactKind.DIRECTIVE, "A", "B", "C")
                .held(ArtifactKind.TACTIC, "t1")
                .held(ArtifactKind.MISSION_TYPE, "software-dev")
                .fingerprint(SOURCE)
                .closureFingerprint("sha256:with-a-mission-type")
                .build());
        MergedSnapshot base = merged();
        Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>(base.winners());
        winners.put(type, new MergedSnapshot.Winner("proj", PackLevel.PROJECT, Policy.OPEN, Optional.empty()));
        packs.merged(new MergedSnapshot(winners, base.edges(), base.layerOverrides()));
        packs.resolves(query -> {
            InForceAnswer plain = answer();
            Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>(plain.states());
            states.put(type, state(type, State.INACTIVE, Reason.NOT_SELECTED, Optional.empty()));
            return new InForceAnswer(
                    states,
                    plain.staleIds(),
                    plain.denyNotApplied(),
                    plain.overrideNotApplied(),
                    plain.requiredNotHeld(),
                    plain.requiredNotInForce(),
                    plain.enhancedTargets());
        });

        assertThat(context(IMPLEMENT).stepPack())
                .as("the step's place, main, which keeps the step proj's winning version drops (A7)")
                .contains("main");
    }

    @Test
    void theContextAsksTheSessionOnceForTheWalkAndResolvesTheInForceStatesOnceForTheSet() {
        packs.contexts(ask -> walked());

        context(IMPLEMENT);

        assertThat(packs.contextAsks()).hasSize(1);
        assertThat(packs.contextAsks().getFirst().missionType()).isEqualTo("software-dev");
        assertThat(packs.contextAsks().getFirst().action()).isEqualTo("implement");
        assertThat(packs.contextAsks().getFirst().depth()).isEqualTo(1);
        assertThat(packs.contextAsks().getFirst().query().selected()).containsExactlyInAnyOrder(A, T1);
        assertThat(packs.calls()).isEqualTo(1);
        assertThat(packs.merges()).isEqualTo(1);
        assertThat(packs.queries()).hasSize(1);
    }

    @Test
    void aMissionTypeNotInForceAnswersAnEmptyContextWithTheMissionTypeInTheSkippedReport() {
        packs.contexts(ask -> ActionContext.notInForce());

        ContextRead read = context(IMPLEMENT);

        assertThat(read.context().artifacts()).isEmpty();
        assertThat(read.context().enhancements()).isEmpty();
        assertThat(read.context().skipped().missionTypeNotInForce())
                .containsExactly(new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev"));
    }

    @Test
    void anUnknownMissionTypeOrActionIsTheRefusalTheSessionThrowsAndNothingElseIsRead() {
        for (RefusalCode code : List.of(RefusalCode.MISSION_TYPE_NOT_FOUND, RefusalCode.ACTION_NOT_FOUND)) {
            packs.contexts(ask -> {
                throw new CharterRefusal(code, "no such name");
            });

            assertThatThrownBy(() -> service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, "*"))
                    .as("a wildcard If-None-Match matches any tag, so only the name check can refuse first")
                    .isInstanceOfSatisfying(
                            CharterRefusal.class,
                            refused -> assertThat(refused.code()).isEqualTo(code));
        }
        assertThat(packs.merges())
                .as("a name refused is refused before the set is built")
                .isZero();
    }

    @Test
    void anUnknownActivationOrOneWhosePackIsNoLongerConfiguredRefusesBothReads() {
        ActivationId unknown = new ActivationId("unknown");

        assertThatThrownBy(() -> service.graph(unknown, null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThatThrownBy(() -> service.actionContext(unknown, IMPLEMENT, EnvironmentLens.NONE, null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        packs.answer(ClosureSnapshot.unresolved(Set.of("main")));
        assertThatThrownBy(() -> service.graph(ID, null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
        assertThatThrownBy(() -> service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, null))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
    }

    @Test
    void anUnknownNameIsRefusedBeforeTheTagIsComparedWhateverIfNoneMatchSays() {
        EffectiveTag.ContextQuery unknown = new EffectiveTag.ContextQuery("software-dev", "missing", 0);
        String tag = EffectiveTag.context(stored.revision(), closure(CLOSURE), unknown)
                .token();
        packs.contexts(ask -> {
            if (ask.action().equals("missing")) {
                throw new CharterRefusal(RefusalCode.ACTION_NOT_FOUND, "no such action");
            }
            return walked();
        });

        assertThatThrownBy(() -> service.actionContext(ID, unknown, EnvironmentLens.NONE, EntityTags.quote(tag)))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND));
        assertThat(packs.contextAsks())
                .as("the names alone were judged, nothing was walked")
                .isEmpty();
        assertThat(packs.merges()).isZero();
        String known = EffectiveTag.context(stored.revision(), closure(CLOSURE), IMPLEMENT)
                .token();
        assertThat(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, EntityTags.quote(known)))
                .as("a known name keeps its 304")
                .isEqualTo(new Read.NotModified<ContextRead>(known));
    }

    // ---- the effective prompt (WP07; FR-003, FR-004; research R10) ----

    private static final EffectiveTag.PromptQuery PLAN = new EffectiveTag.PromptQuery("software-dev", "plan");
    private static final ArtifactRef SOFTWARE_DEV = new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev");
    private static final EffectivePrompt PROMPT = new EffectivePrompt(
            "# Plan\n",
            Optional.of("main"),
            List.of(new EffectivePrompt.Slot(
                    "spdd:reasons-block",
                    List.of(new EffectivePrompt.Fragment("main", "main-pack", PackLevel.ORG, "spdd-plan", "Fill.\n")))),
            List.of());

    private static CharterRefusal refusal(RefusalCode code) {
        return new CharterRefusal(code, code.token());
    }

    @Test
    void thePromptIsTheSessionsPromptOfTheStepUnderItsOwnTagWithTheReadsFingerprints() {
        packs.active((ref, query) -> ref.equals(SOFTWARE_DEV));
        packs.prompts(ask -> PROMPT);

        Read.Found<EffectiveReadService.PromptRead> read = found(service.prompt(ID, PLAN, null));

        assertThat(read.value().prompt()).isEqualTo(PROMPT);
        assertThat(read.value().query()).isEqualTo(PLAN);
        assertThat(read.value().sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(read.value().governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(read.etag())
                .isEqualTo(EffectiveTag.prompt(stored.revision(), closure(CLOSURE), PLAN)
                        .token());
        assertThat(packs.promptAsks()).singleElement().satisfies(ask -> {
            assertThat(ask.missionType()).isEqualTo("software-dev");
            assertThat(ask.action()).isEqualTo("plan");
            assertThat(ask.query().selected()).containsExactlyInAnyOrder(A, T1);
        });
        assertThat(packs.nameChecks()).containsExactly("software-dev/plan");
        assertThat(packs.activeAsks()).containsExactly(SOFTWARE_DEV);
        assertThat(packs.calls()).as("one session for the whole read").isEqualTo(1);
    }

    @Test
    void aMatchingIfNoneMatchIs304AndReadsNoPromptWhileAnotherTagReadsIt() {
        packs.active((ref, query) -> true);
        packs.prompts(ask -> PROMPT);
        String tag =
                EffectiveTag.prompt(stored.revision(), closure(CLOSURE), PLAN).token();

        assertThat(service.prompt(ID, PLAN, EntityTags.quote(tag)))
                .isEqualTo(new Read.NotModified<EffectiveReadService.PromptRead>(tag));
        assertThat(service.prompt(ID, PLAN, "*")).isEqualTo(new Read.NotModified<EffectiveReadService.PromptRead>(tag));
        assertThat(packs.promptAsks()).as("a 304 reads no prompt").isEmpty();
        String contextTag = EffectiveTag.context(stored.revision(), closure(CLOSURE), IMPLEMENT)
                .token();
        assertThat(service.prompt(ID, PLAN, EntityTags.quote(contextTag)))
                .as("the tag of another read is no tag of the prompt")
                .isInstanceOf(Read.Found.class);
        packs.answer(closure("sha256:changed"));
        assertThat(service.prompt(ID, PLAN, EntityTags.quote(tag)))
                .as("a change of a pack of the closure moves the tag")
                .isInstanceOf(Read.Found.class);
    }

    @Test
    void eachNotFoundIsJudgedBeforeTheInForceCheckAndBeforeThe304() {
        packs.active((ref, query) -> true);

        assertThatThrownBy(() -> service.prompt(new ActivationId("unknown"), PLAN, "*"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        for (RefusalCode code : List.of(RefusalCode.MISSION_TYPE_NOT_FOUND, RefusalCode.ACTION_NOT_FOUND)) {
            packs.contexts(ask -> {
                throw refusal(code);
            });

            assertThatThrownBy(() -> service.prompt(ID, PLAN, "*"))
                    .as("a wildcard If-None-Match matches any tag, so only the name check can refuse first")
                    .isInstanceOfSatisfying(
                            CharterRefusal.class,
                            refused -> assertThat(refused.code()).isEqualTo(code));
        }
        assertThat(packs.activeAsks())
                .as("a name refused asks nothing of the in-force resolution")
                .isEmpty();
        assertThat(packs.promptAsks()).isEmpty();
    }

    @Test
    void aMissionTypeTheClosureHoldsAndTheActivationDoesNotPutInForceIs409BeforeTheSlotCheckAndThe304() {
        packs.active((ref, query) -> false);
        packs.resolves(query -> {
            throw refusal(RefusalCode.PROMPT_SLOT_MISSING);
        });

        assertThatThrownBy(() -> service.prompt(ID, PLAN, "*"))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.MISSION_TYPE_NOT_IN_FORCE);
                    assertThat(refused.getMessage()).contains("software-dev").contains("a-1");
                });
        assertThat(packs.queries()).as("the slot check is not reached").isEmpty();
        assertThat(packs.promptAsks()).isEmpty();
    }

    @Test
    void theTwinInForceMeetsTheSlotChecksRefusalBeforeThe304() {
        packs.active((ref, query) -> true);
        packs.resolves(query -> {
            throw refusal(RefusalCode.PROMPT_SLOT_MISSING);
        });

        assertThatThrownBy(() -> service.prompt(ID, PLAN, "*"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PROMPT_SLOT_MISSING));
        assertThat(packs.promptAsks()).isEmpty();
    }

    @Test
    void theContextSaysWhetherItsMissionTypeIsInForce() {
        packs.contexts(ask -> walked());
        for (State state : State.values()) {
            packs.resolves(query -> {
                Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>(answer().states());
                states.put(SOFTWARE_DEV, state(SOFTWARE_DEV, state, Reason.SELECTED, Optional.empty()));
                return new InForceAnswer(states, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
            });
            Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>(merged().winners());
            winners.put(SOFTWARE_DEV, new MergedSnapshot.Winner("main", PackLevel.ORG, Policy.OPEN, Optional.empty()));
            packs.merged(new MergedSnapshot(winners, merged().edges(), List.of()));

            assertThat(context(IMPLEMENT).missionTypeInForce())
                    .as(state.token())
                    .isEqualTo(state == State.ACTIVE);
        }
        packs.merged(merged());
        packs.resolves(query -> answer());
        assertThat(context(IMPLEMENT).missionTypeInForce())
                .as("a mission type the set does not list is not in force")
                .isFalse();
    }

    // ---- getEffectiveConsultationContext (ADR-0088)

    private static final ArtifactRef PROFILE = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "architect");
    private static final EffectiveTag.ConsultationQuery NO_PROFILE =
            new EffectiveTag.ConsultationQuery(Optional.empty(), 0);
    private static final EffectiveTag.ConsultationQuery AS_ARCHITECT =
            new EffectiveTag.ConsultationQuery(Optional.of("architect"), 0);

    /** The fixture with an agent profile the closure holds, in the given state. */
    private void holdProfile(State state, Reason reason) {
        MergedSnapshot base = merged();
        Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>(base.winners());
        winners.put(PROFILE, new MergedSnapshot.Winner("main", PackLevel.ORG, Policy.OPEN, Optional.empty()));
        packs.merged(new MergedSnapshot(winners, base.edges(), List.of()));
        InForceAnswer answer = answer();
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>(answer.states());
        states.put(PROFILE, state(PROFILE, state, reason, Optional.empty()));
        packs.resolves(query -> new InForceAnswer(
                states, List.of(), answer.denyNotApplied(), List.of(), List.of(), List.of(), Map.of()));
    }

    private static Consultation consulted(ArtifactRef ref, ActionContext.AppliesThrough through) {
        return consulted(ref, through, List.of());
    }

    private static Consultation consulted(
            ArtifactRef ref, ActionContext.AppliesThrough through, List<Consultation.NotListed> notListed) {
        return new Consultation(
                ActionContext.consulted(List.of(new ActionContext.Reached(ref, List.of(), through)), List.of()),
                true,
                notListed,
                List.of(),
                List.of());
    }

    private static final Consultation.Statement NOTHING_STATED =
            new Consultation.Statement(Optional.empty(), Optional.empty(), Optional.empty());

    @Test
    void aConsultationListsWhatTheSessionReachedAndCarriesWhatItLeftOut() {
        packs.consultations(ask ->
                consulted(A, ActionContext.AppliesThrough.PROJECT, List.of(new Consultation.NotListed(T1, List.of()))));

        Read.Found<ConsultationRead> found = found(service.consultation(ID, NO_PROFILE, EnvironmentLens.NONE, null));

        ConsultationRead read = found.value();
        assertThat(read.context().artifacts())
                .extracting(item -> item.artifact().ref(), EffectiveContext.Item::appliesThrough)
                .containsExactly(tuple(A, ActionContext.AppliesThrough.PROJECT));
        assertThat(read.consultation().notListed())
                .extracting(Consultation.NotListed::ref, Consultation.NotListed::standing)
                .containsExactly(tuple(T1, Consultation.Standing.IN_FORCE));
        assertThat(read.agentProfile()).isEmpty();
        assertThat(packs.consultationAsks())
                .extracting(FakeAvailablePacks.ConsultationAsk::statement, FakeAvailablePacks.ConsultationAsk::depth)
                .containsExactly(tuple(NOTHING_STATED, 0));
        assertThat(read.governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(found.etag())
                .isEqualTo(EffectiveTag.consultation(
                                stored.revision(),
                                closure(CLOSURE),
                                NO_PROFILE,
                                EnvironmentLens.normalized(Map.of(), Set.of()))
                        .token());
    }

    @Test
    void aStatedMissionTypeOutOfForceIsNamedInTheSkippedReportAndWalksNoStep() {
        packs.consultations(ask -> new Consultation(
                ActionContext.consulted(
                        List.of(new ActionContext.Reached(A, List.of(), ActionContext.AppliesThrough.PROJECT)),
                        List.of()),
                false,
                List.of(),
                List.of(),
                List.of()));
        EffectiveTag.ConsultationQuery implement = new EffectiveTag.ConsultationQuery(
                Optional.of("software-dev"), Optional.of("implement"), Optional.empty(), List.of(), false, 0);

        ConsultationRead read = found(service.consultation(ID, implement, EnvironmentLens.NONE, null))
                .value();

        assertThat(read.context().skipped().missionTypeNotInForce())
                .containsExactly(new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev"));
        assertThat(read.actionWalked()).isFalse();
        assertThat(read.context().enhancements()).isEmpty();
        assertThat(read.context().artifacts())
                .as("the project part still answers")
                .extracting(item -> item.artifact().ref())
                .containsExactly(A);
    }

    @Test
    void eachArtifactAskedByNameIsJudgedOnceInTheOrderFirstAsked() {
        packs.consultations(ask -> consulted(
                A,
                ActionContext.AppliesThrough.PROJECT,
                List.of(new Consultation.NotListed(T1, List.of("action:m/s")))));
        ArtifactRef unknown = new ArtifactRef(ArtifactKind.DIRECTIVE, "NOWHERE");
        EffectiveTag.ConsultationQuery asking = new EffectiveTag.ConsultationQuery(
                Optional.empty(), Optional.empty(), Optional.empty(), List.of(T1, A, unknown, T1), false, 0);

        ConsultationRead read = found(service.consultation(ID, asking, EnvironmentLens.NONE, null))
                .value();

        assertThat(read.consulted())
                .extracting(Consultation.Judged::ref, Consultation.Judged::standing, Consultation.Judged::scopedBy)
                .containsExactly(
                        tuple(T1, Consultation.Standing.IN_FORCE_ELSEWHERE, List.of("action:m/s")),
                        tuple(A, Consultation.Standing.APPLICABLE, List.of()),
                        tuple(unknown, Consultation.Standing.NOT_AVAILABLE, List.of()));
    }

    @Test
    void aStatedProfileInForceIsWalkedAndAnsweredWithItsState() {
        holdProfile(State.ACTIVE, Reason.SELECTED);
        packs.consultations(ask -> consulted(T1, ActionContext.AppliesThrough.PROFILE));

        ConsultationRead read = found(service.consultation(ID, AS_ARCHITECT, EnvironmentLens.NONE, null))
                .value();

        assertThat(packs.consultationAsks())
                .extracting(ask -> ask.statement().profile())
                .containsExactly(Optional.of("architect"));
        assertThat(read.agentProfile().map(EffectiveArtifact::state)).contains(State.ACTIVE);
    }

    @Test
    void aStatedProfileTheActivationDoesNotPutInForceIsAnsweredWithItsState() {
        holdProfile(State.INACTIVE, Reason.NOT_SELECTED);
        packs.consultations(ask -> consulted(A, ActionContext.AppliesThrough.PROJECT));

        ConsultationRead read = found(service.consultation(ID, AS_ARCHITECT, EnvironmentLens.NONE, null))
                .value();

        assertThat(read.agentProfile().map(EffectiveArtifact::state)).contains(State.INACTIVE);
        assertThat(read.agentProfile().map(EffectiveArtifact::reason)).contains(Reason.NOT_SELECTED);
        assertThat(read.context().artifacts())
                .as("the walk judges the profile out of force and lists nothing through it")
                .extracting(EffectiveContext.Item::appliesThrough)
                .doesNotContain(ActionContext.AppliesThrough.PROFILE);
    }

    @Test
    void aStatedProfileNoPackHoldsIsRefusedBeforeAnyTagIsCompared() {
        String tag = EffectiveTag.consultation(
                        stored.revision(),
                        closure(CLOSURE),
                        AS_ARCHITECT,
                        EnvironmentLens.normalized(Map.of(), Set.of()))
                .token();

        assertThatThrownBy(() -> service.consultation(ID, AS_ARCHITECT, EnvironmentLens.NONE, EntityTags.quote(tag)))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.ARTIFACT_NOT_FOUND));
        assertThat(packs.consultationAsks())
                .as("an unknown profile is never read as no profile: the names are judged before the walk")
                .isEmpty();
    }

    @Test
    void aConsultationAnswers304ToItsOwnTagForItsOwnProfileAndDepthOnly() {
        holdProfile(State.ACTIVE, Reason.SELECTED);
        String tag = found(service.consultation(ID, NO_PROFILE, EnvironmentLens.NONE, null))
                .etag();
        int walked = packs.consultationAsks().size();

        assertThat(service.consultation(ID, NO_PROFILE, EnvironmentLens.NONE, EntityTags.quote(tag)))
                .isEqualTo(new Read.NotModified<ConsultationRead>(tag));
        assertThat(packs.consultationAsks()).as("a 304 walks nothing").hasSize(walked);
        assertThat(service.consultation(ID, AS_ARCHITECT, EnvironmentLens.NONE, EntityTags.quote(tag)))
                .as("a stated profile is another representation")
                .isInstanceOf(Read.Found.class);
        assertThat(service.consultation(
                        ID,
                        new EffectiveTag.ConsultationQuery(Optional.empty(), 1),
                        EnvironmentLens.NONE,
                        EntityTags.quote(tag)))
                .as("another depth is another representation")
                .isInstanceOf(Read.Found.class);
        packs.contexts(ask -> walked());
        assertThat(found(service.actionContext(ID, IMPLEMENT, EnvironmentLens.NONE, null))
                        .etag())
                .as("the consultation never shares a tag with an action context")
                .isNotEqualTo(tag);
    }
}
