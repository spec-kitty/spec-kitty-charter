package ai.speckitty.charter.profiles.infra.activations;

import static ai.speckitty.charter.profiles.application.ProfileFixtures.leanProfile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.speckitty.charter.activations.application.ActivationService.Read;
import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EffectiveSet.Suggestion;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.GovernanceFacts;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.ProfileResolution;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.profiles.application.EdgeWords;
import ai.speckitty.charter.profiles.application.EffectiveProfileRead;
import ai.speckitty.charter.profiles.application.EffectiveProfiles;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * The adapter over the activations slice, over its application ring's service: the winner narrowed to the profile, the
 * facts of the winner and of each entry as the profiles slice's own types, the entries in force and the suggestions out
 * of force merged in URN order, and the service's refusals and its {@code 304} unchanged.
 */
class ActivationsEffectiveProfilesTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private static final ArtifactRef P = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "P");
    private static final ArtifactRef PARENT = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "parent");
    private static final ArtifactRef D1 = new ArtifactRef(ArtifactKind.DIRECTIVE, "D1");
    private static final ArtifactRef D2 = new ArtifactRef(ArtifactKind.DIRECTIVE, "D2");
    private static final ArtifactRef S = new ArtifactRef(ArtifactKind.STYLEGUIDE, "S");

    private final EffectiveReadService service = mock(EffectiveReadService.class);
    private final ActivationsEffectiveProfiles adapter = new ActivationsEffectiveProfiles(service);

    private static EffectiveArtifact fact(
            ArtifactRef ref, State state, Reason reason, Optional<Suggestion> suggestion) {
        return new EffectiveArtifact(
                ref,
                "main",
                PackLevel.ORG,
                state,
                false,
                List.of(),
                List.of(),
                Policy.OPEN,
                reason,
                suggestion,
                Optional.empty());
    }

    private static EffectiveArtifact active(ArtifactRef ref) {
        return fact(ref, State.ACTIVE, Reason.SELECTED, Optional.empty());
    }

    private static EffectiveArtifactAnswer.Entry entry(
            EffectiveArtifact artifact, GovernanceFacts.Step step, RelationType relation, ArtifactRef via, int hops) {
        return entry(artifact, step, relation, via, hops, EffectiveArtifactAnswer.EdgeWords.NONE);
    }

    private static EffectiveArtifactAnswer.Entry entry(
            EffectiveArtifact artifact,
            GovernanceFacts.Step step,
            RelationType relation,
            ArtifactRef via,
            int hops,
            EffectiveArtifactAnswer.EdgeWords edge) {
        return new EffectiveArtifactAnswer.Entry(artifact, step, relation, via, hops, edge);
    }

    private static EffectiveArtifactAnswer answer(
            EffectiveArtifact winner,
            CharterArtifact artifact,
            Optional<EffectiveArtifactAnswer.Governance> governance) {
        StoredActivation stored = StoredActivation.of(
                ID,
                ActivationDocument.builder()
                        .packs(List.of(PackRef.of(new PackIdentifier("main"))))
                        .build()
                        .document());
        return new EffectiveArtifactAnswer(
                stored,
                "sha256:source",
                "sha256:closure",
                winner,
                artifact,
                governance,
                ArtifactNodeFacts.NONE,
                Optional.empty(),
                Map.of(),
                Set.of());
    }

    /** The answer with the winner's mark and the entries' marks set, everything else unchanged. */
    private static EffectiveArtifactAnswer marked(
            EffectiveArtifactAnswer plain, Applicability winnerMark, Map<ArtifactRef, Applicability> entryMarks) {
        return new EffectiveArtifactAnswer(
                plain.stored(),
                plain.sourceFingerprint(),
                plain.governanceFingerprint(),
                plain.winner(),
                plain.artifact(),
                plain.governance(),
                plain.node(),
                Optional.of(winnerMark),
                entryMarks,
                Set.of());
    }

    private static EffectiveArtifactAnswer.Governance governance() {
        return new EffectiveArtifactAnswer.Governance(
                List.of(
                        entry(
                                active(S),
                                GovernanceFacts.Step.REQUIRES,
                                RelationType.REQUIRES,
                                P,
                                1,
                                new EffectiveArtifactAnswer.EdgeWords(Optional.empty(), Optional.of("style applies"))),
                        entry(active(PARENT), GovernanceFacts.Step.LINEAGE, RelationType.SPECIALIZES_FROM, P, 1),
                        entry(
                                fact(D1, State.ACTIVE, Reason.REQUIRED, Optional.empty()),
                                GovernanceFacts.Step.REQUIRES,
                                RelationType.REQUIRES,
                                PARENT,
                                2)),
                List.of(new EffectiveArtifactAnswer.Suggested(
                        fact(
                                D2,
                                State.INACTIVE,
                                Reason.NOT_SELECTED,
                                Optional.of(new Suggestion(Optional.of("when it helps"), Optional.of("why it helps")))),
                        P,
                        1,
                        new EffectiveArtifactAnswer.EdgeWords(
                                Optional.of("when it helps"), Optional.of("why it helps")))),
                List.of(),
                List.of());
    }

    private void answers(EffectiveArtifactAnswer answer, String etag) {
        when(service.artifact(
                        eq(ID), eq(ArtifactKind.AGENT_PROFILE), eq("P"), eq(1), any(EnvironmentLens.class), any()))
                .thenReturn(new Read.Found<>(answer, etag));
        when(service.listedKinds()).thenReturn(List.of(ArtifactKind.DIRECTIVE, ArtifactKind.AGENT_PROFILE));
    }

    private EffectiveProfileRead found(String ifNoneMatch) {
        EffectiveProfiles.Outcome outcome = adapter.read("a-1", "P", 1, List.of(), ifNoneMatch);
        assertThat(outcome).isInstanceOf(EffectiveProfiles.Outcome.Found.class);
        return ((EffectiveProfiles.Outcome.Found) outcome).read();
    }

    @Test
    void theProfileIsTheWinnersEntityAndTheFactsAreTheWinnersAndTheFingerprintsAndTagAreTheReads() {
        answers(answer(active(P), leanProfile("main", "P"), Optional.of(governance())), "tag-1");

        EffectiveProfiles.Outcome outcome = adapter.read("a-1", "P", 1, List.of(), "\"x\"");

        assertThat(outcome).isInstanceOfSatisfying(EffectiveProfiles.Outcome.Found.class, found -> {
            assertThat(found.etag()).isEqualTo("tag-1");
            EffectiveProfileRead read = found.read();
            assertThat(read.profile().localId()).isEqualTo("P");
            assertThat(read.activationId()).isEqualTo("a-1");
            assertThat(read.revision()).startsWith("sha256:");
            assertThat(read.sourceFingerprint()).isEqualTo("sha256:source");
            assertThat(read.governanceFingerprint()).isEqualTo("sha256:closure");
            assertThat(read.winner().urn().toString()).isEqualTo("agent_profile:P");
            assertThat(read.winner().pack().value()).isEqualTo("main");
            assertThat(read.winner().level()).isEqualTo(PackLevel.ORG);
            assertThat(read.winner().state()).isEqualTo("active");
            assertThat(read.winner().policy()).isEqualTo("open");
            assertThat(read.winner().reason()).isEqualTo("selected");
            assertThat(read.winner().required()).isFalse();
            assertThat(read.linkableKinds()).containsExactly(ArtifactKind.DIRECTIVE, ArtifactKind.AGENT_PROFILE);
        });
        verify(service).artifact(ID, ArtifactKind.AGENT_PROFILE, "P", 1, EnvironmentLens.NONE, "\"x\"");
    }

    @Test
    void theEntriesInForceAndTheSuggestionsOutOfForceAreOneListInUrnOrderEachWithItsWalkFacts() {
        answers(answer(active(P), leanProfile("main", "P"), Optional.of(governance())), "t");

        List<EffectiveProfileRead.Entry> entries = found(null).governance();

        assertThat(entries)
                .extracting(entry -> entry.facts().urn().toString())
                .containsExactly("agent_profile:parent", "directive:D1", "directive:D2", "styleguide:S");
        assertThat(entries)
                .extracting(entry -> entry.step().token())
                .containsExactly("lineage", "requires", "suggests", "requires");
        assertThat(entries)
                .extracting(entry -> entry.relation().token())
                .containsExactly("specializes_from", "requires", "suggests", "requires");
        assertThat(entries).extracting(EffectiveProfileRead.Entry::hops).containsExactly(1, 2, 1, 1);
        assertThat(entries)
                .extracting(entry -> entry.via().toString())
                .containsExactly("agent_profile:P", "agent_profile:parent", "agent_profile:P", "agent_profile:P");
    }

    @Test
    void anEntryCarriesTheStateAndTheReasonTheActivationGivesItAndLeavesTheWinnersSuggestionToTheWinner() {
        answers(answer(active(P), leanProfile("main", "P"), Optional.of(governance())), "t");

        List<EffectiveProfileRead.Entry> entries = found(null).governance();

        EffectiveProfileRead.Facts required = entries.get(1).facts();
        assertThat(required.state()).isEqualTo("active");
        assertThat(required.reason()).isEqualTo("required");
        assertThat(required.suggestion()).isEmpty();
        EffectiveProfileRead.Facts suggested = entries.get(2).facts();
        assertThat(suggested.state()).isEqualTo("inactive");
        assertThat(suggested.reason()).isEqualTo("not_selected");
        assertThat(suggested.pack().value()).isEqualTo("main");
        assertThat(suggested.suggestion())
                .as("the words of the edge are the entry's edge, not a fact of the winner")
                .isEmpty();
    }

    @Test
    void theWinnerKeepsItsOwnEffectiveSuggestion() {
        EffectiveArtifact winner = fact(
                P,
                State.INACTIVE,
                Reason.NOT_SELECTED,
                Optional.of(new Suggestion(Optional.of("w"), Optional.of("r"))));
        answers(answer(winner, leanProfile("main", "P"), Optional.of(governance())), "t");

        assertThat(found(null).winner().suggestion()).contains(new EdgeWords(Optional.of("w"), Optional.of("r")));
    }

    @Test
    void everyEntryCarriesTheWordsOfItsEdgeWhateverItsStepInForceOrOut() {
        answers(answer(active(P), leanProfile("main", "P"), Optional.of(governance())), "t");

        List<EffectiveProfileRead.Entry> entries = found(null).governance();

        assertThat(entries)
                .extracting(entry -> entry.facts().urn().toString(), EffectiveProfileRead.Entry::edge)
                .containsExactly(
                        org.assertj.core.api.Assertions.tuple("agent_profile:parent", EdgeWords.NONE),
                        org.assertj.core.api.Assertions.tuple("directive:D1", EdgeWords.NONE),
                        org.assertj.core.api.Assertions.tuple(
                                "directive:D2",
                                new EdgeWords(Optional.of("when it helps"), Optional.of("why it helps"))),
                        org.assertj.core.api.Assertions.tuple(
                                "styleguide:S", new EdgeWords(Optional.empty(), Optional.of("style applies"))));
    }

    @Test
    void aSatisfiedByIsTheUrnsOfEveryOverrideInTheOrderGiven() {
        EffectiveArtifact required = new EffectiveArtifact(
                D1,
                "main",
                PackLevel.ORG,
                State.INACTIVE,
                true,
                List.of(D2, S),
                List.of(),
                Policy.LOCKED,
                Reason.OVERRIDDEN,
                Optional.empty(),
                Optional.empty());
        answers(
                answer(
                        active(P),
                        leanProfile("main", "P"),
                        Optional.of(new EffectiveArtifactAnswer.Governance(
                                List.of(entry(required, GovernanceFacts.Step.REQUIRES, RelationType.REQUIRES, P, 1)),
                                List.of(),
                                List.of(),
                                List.of()))),
                "t");

        EffectiveProfileRead.Facts facts = found(null).governance().getFirst().facts();

        assertThat(facts.required()).isTrue();
        assertThat(facts.policy()).isEqualTo("locked");
        assertThat(facts.satisfiedBy()).extracting(Object::toString).containsExactly("directive:D2", "styleguide:S");
    }

    @Test
    void theLineageAndTheProfilesItEnhancesAreTheServicesInTheirOrder() {
        answers(
                answer(
                        active(P),
                        leanProfile("main", "P"),
                        Optional.of(new EffectiveArtifactAnswer.Governance(
                                List.of(),
                                List.of(),
                                List.of(
                                        new ProfileResolution.Lineage("PARENT", "main", 1),
                                        new ProfileResolution.Lineage("ROOT", "built-in", 2)),
                                List.of("BASE")))),
                "t");

        EffectiveProfileRead read = found(null);

        assertThat(read.lineage())
                .containsExactly(
                        new EffectiveProfileRead.Lineage("PARENT", "main", 1),
                        new EffectiveProfileRead.Lineage("ROOT", "built-in", 2));
        assertThat(read.enhances()).containsExactly("BASE");
    }

    @Test
    void aProfileWithNothingToWalkHasNoEntries() {
        answers(
                answer(
                        active(P),
                        leanProfile("main", "P"),
                        Optional.of(
                                new EffectiveArtifactAnswer.Governance(List.of(), List.of(), List.of(), List.of()))),
                "t");

        assertThat(found(null).governance()).isEmpty();
    }

    @Test
    void theEnvIsTheLensAndTheMarksOfTheWinnerAndOfEachEntryInForceAreCarried() {
        EffectiveArtifactAnswer.Governance governance = governance();
        Applicability inapplicable = new Applicability(
                Applicability.Outcome.INAPPLICABLE,
                List.of(new Applicability.Failed(
                        "built-in::activity",
                        new Applicability.Condition(
                                "built-in::activity", Applicability.Mode.ANY_OF, List.of("implementation")),
                        new TreeSet<>(List.of("analysis")),
                        StatedEnvironment.Origin.REQUEST)),
                List.of());
        Applicability undetermined = new Applicability(
                Applicability.Outcome.UNDETERMINED,
                List.of(),
                List.of(new Applicability.Open("built-in::language", Applicability.Reason.UNSTATED, List.of("java"))));
        EffectiveArtifactAnswer plain = answer(active(P), leanProfile("main", "P"), Optional.of(governance));
        EffectiveArtifactAnswer marked = marked(plain, undetermined, Map.of(D1, inapplicable));
        ArgumentCaptor<EnvironmentLens> lens = ArgumentCaptor.forClass(EnvironmentLens.class);
        when(service.artifact(eq(ID), eq(ArtifactKind.AGENT_PROFILE), eq("P"), eq(1), lens.capture(), any()))
                .thenReturn(new Read.Found<>(marked, "t"));
        when(service.listedKinds()).thenReturn(List.of(ArtifactKind.DIRECTIVE, ArtifactKind.AGENT_PROFILE));

        EffectiveProfiles.Outcome outcome = adapter.read("a-1", "P", 1, List.of("activity:analysis"), null);

        assertThat(lens.getValue()).isEqualTo(EnvironmentLens.of(List.of("activity:analysis"), Set.of()));
        EffectiveProfileRead read = ((EffectiveProfiles.Outcome.Found) outcome).read();
        assertThat(read.winner().applicability()).hasValueSatisfying(mark -> {
            assertThat(mark.outcome()).isEqualTo(Applicable.UNDETERMINED);
            assertThat(mark.open())
                    .singleElement()
                    .satisfies(open -> assertThat(open.reason()).isEqualTo("unstated"));
        });
        EffectiveProfileRead.Facts gate = read.governance().stream()
                .map(EffectiveProfileRead.Entry::facts)
                .filter(facts -> facts.urn().id().equals("D1"))
                .findFirst()
                .orElseThrow();
        assertThat(gate.state()).as("the mark changes no adoption").isEqualTo("active");
        assertThat(gate.applicability()).hasValueSatisfying(mark -> {
            assertThat(mark.outcome()).isEqualTo(Applicable.INAPPLICABLE);
            assertThat(mark.failed()).singleElement().satisfies(failed -> {
                assertThat(failed.facet()).isEqualTo("built-in::activity");
                assertThat(failed.mode()).isEqualTo("any_of");
                assertThat(failed.stated()).containsExactly("analysis");
                assertThat(failed.origin()).isEqualTo("request");
            });
        });
        assertThat(read.governance().stream()
                        .map(EffectiveProfileRead.Entry::facts)
                        .filter(facts -> !facts.urn().id().equals("D1")))
                .as("an entry without a mark carries none, an entry out of force included")
                .allSatisfy(facts -> assertThat(facts.applicability()).isEmpty());
    }

    @Test
    void aNotModifiedIsTheServicesTagAndAskedNothingElse() {
        when(service.artifact(
                        eq(ID),
                        eq(ArtifactKind.AGENT_PROFILE),
                        eq("P"),
                        eq(0),
                        any(EnvironmentLens.class),
                        eq("\"t\"")))
                .thenReturn(new Read.NotModified<>("t"));

        assertThat(adapter.read("a-1", "P", 0, List.of(), "\"t\""))
                .isEqualTo(new EffectiveProfiles.Outcome.NotModified("t"));
    }

    @Test
    void aRefusalOfTheServiceIsTheAdaptersRefusalUnchanged() {
        CharterRefusal refusal = new CharterRefusal(RefusalCode.ACTIVATION_NOT_FOUND, "nope");
        when(service.artifact(any(), any(ArtifactKind.class), any(), eq(0), any(EnvironmentLens.class), any()))
                .thenThrow(refusal);

        assertThatThrownBy(() -> adapter.read("a-1", "P", 0, List.of(), null)).isSameAs(refusal);
    }

    @Test
    void aProfileAnswerWithoutGovernanceOrWithAnotherKindOfEntityIsAFault() {
        answers(answer(active(P), leanProfile("main", "P"), Optional.empty()), "t");
        assertThatThrownBy(() -> adapter.read("a-1", "P", 1, List.of(), null)).isInstanceOf(RuntimeException.class);

        CharterArtifact notAProfile = new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return ArtifactKind.DIRECTIVE;
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier("main");
            }

            @Override
            public String localId() {
                return "P";
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return "P";
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
        answers(
                answer(
                        active(P),
                        notAProfile,
                        Optional.of(
                                new EffectiveArtifactAnswer.Governance(List.of(), List.of(), List.of(), List.of()))),
                "t");
        assertThatThrownBy(() -> adapter.read("a-1", "P", 1, List.of(), null)).isInstanceOf(ClassCastException.class);
    }

    @Test
    void everyStateReasonAndPolicyTheActivationsSliceSpellsIsOneTheContractSpells() {
        for (State state : State.values()) {
            assertThat(ai.speckitty.charter.api.model.EffectiveGovernanceEntry.StateEnum.fromValue(state.token()))
                    .isNotNull();
        }
        for (Reason reason : Reason.values()) {
            assertThat(ai.speckitty.charter.api.model.EffectiveGovernanceEntry.ReasonEnum.fromValue(reason.token()))
                    .isNotNull();
        }
        for (Policy policy : Policy.values()) {
            assertThat(ai.speckitty.charter.api.model.EffectiveGovernanceEntry.PolicyEnum.fromValue(policy.token()))
                    .isNotNull();
        }
    }

    @Test
    void theServiceIsRequired() {
        assertThatThrownBy(() -> new ActivationsEffectiveProfiles(null)).isInstanceOf(NullPointerException.class);
    }

    /**
     * A term entry (operator ruling of 2026-11-14) carries its glossary context's facts under the term's own address,
     * term:<context-id>/<term-id>, and sorts by it among the artifacts.
     */
    @Test
    void aTermEntryHasItsContextsFactsUnderTheTermsAddress() {
        ArtifactRef context = new ArtifactRef(ArtifactKind.GLOSSARY, "g");
        EffectiveArtifactAnswer.Governance governance = new EffectiveArtifactAnswer.Governance(
                List.of(
                        new EffectiveArtifactAnswer.Entry(
                                active(context),
                                GovernanceFacts.Step.VOCABULARY,
                                RelationType.VOCABULARY,
                                P,
                                1,
                                EffectiveArtifactAnswer.EdgeWords.NONE,
                                Optional.of("lane")),
                        entry(active(S), GovernanceFacts.Step.REQUIRES, RelationType.REQUIRES, P, 1)),
                List.of(),
                List.of(),
                List.of());
        answers(answer(active(P), leanProfile("main", "P"), Optional.of(governance)), "t");

        EffectiveProfileRead read = found("\"x\"");

        assertThat(read.governance())
                .extracting(
                        entry -> entry.facts().urn().toString(),
                        entry -> entry.facts().state())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("styleguide:S", "active"),
                        org.assertj.core.groups.Tuple.tuple("term:g/lane", "active"));
    }
}
