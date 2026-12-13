package ai.speckitty.charter.activations.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EffectiveSet.Suggestion;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.Include;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.EffectiveArtifactRead;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.web.ArtifactBodies;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

/** The wire form of the read of one artifact: the facts of the winner, and links that follow the effective reads' style. */
class EffectiveArtifactMapperTest {

    private static final ActivationId ID = new ActivationId("a-1");
    /** The packs slice's body of a tactic, stood in by an envelope that names the pack the link names. */
    private static final ArtifactBodies BODIES = (packId, entity, node) -> entity.kind() == ArtifactKind.TACTIC
            ? Optional.of(new Artifact(entity.kind().token(), entity.localId(), packId, Map.of()).node(node))
            : Optional.empty();

    private final EffectiveArtifactMapper mapper = new EffectiveArtifactMapper("/api/v1/", BODIES);
    private final StoredActivation stored = new InMemoryActivationRepository()
            .create(
                    ID,
                    ActivationDocument.builder()
                            .packs(List.of(PackRef.of(new PackIdentifier("alpha"))))
                            .build()
                            .document())
            .orElseThrow();

    private EffectiveArtifactAnswer answer(EffectiveArtifact winner) {
        return answer(winner, Set.of());
    }

    private EffectiveArtifactAnswer answer(EffectiveArtifact winner, Set<Include> includes) {
        return answer(winner, includes, ArtifactNodeFacts.NONE);
    }

    private EffectiveArtifactAnswer answer(EffectiveArtifact winner, Set<Include> includes, ArtifactNodeFacts node) {
        CharterArtifact entity = new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return winner.kind();
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier(winner.packId());
            }

            @Override
            public String localId() {
                return winner.artifactId();
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return winner.artifactId();
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
        return new EffectiveArtifactAnswer(
                stored,
                "sha256:source",
                "sha256:closure",
                winner,
                entity,
                Optional.empty(),
                node,
                Optional.empty(),
                Map.of(),
                includes);
    }

    private static EffectiveArtifact winner(
            ArtifactKind kind, String id, String pack, List<ArtifactRef> satisfiedBy, Optional<Suggestion> hint) {
        return new EffectiveArtifact(
                new ArtifactRef(kind, id),
                pack,
                PackLevel.PROJECT,
                State.INACTIVE,
                true,
                satisfiedBy,
                List.of(),
                Policy.LOCKED,
                Reason.OVERRIDDEN,
                hint,
                Optional.empty());
    }

    @Test
    void everyFactOfTheWinnerIsCopiedAndTheFingerprintsAreTheAnswers() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty())), OptionalInt.empty());

        assertThat(wire.getActivationId()).isEqualTo("a-1");
        assertThat(wire.getRevision()).isEqualTo(stored.revision().token());
        assertThat(wire.getGovernanceFingerprint()).isEqualTo("sha256:closure");
        assertThat(wire.getKind()).isEqualTo(EffectiveArtifactRead.KindEnum.TACTIC);
        assertThat(wire.getArtifactId()).isEqualTo("t");
        assertThat(wire.getPackId()).isEqualTo("proj");
        assertThat(wire.getLevel()).isEqualTo(EffectiveArtifactRead.LevelEnum.PROJECT);
        assertThat(wire.getState()).isEqualTo(EffectiveArtifactRead.StateEnum.INACTIVE);
        assertThat(wire.getRequired()).isTrue();
        assertThat(wire.getPolicy()).isEqualTo(EffectiveArtifactRead.PolicyEnum.LOCKED);
        assertThat(wire.getReason()).isEqualTo(EffectiveArtifactRead.ReasonEnum.OVERRIDDEN);
        assertThat(wire.getSatisfiedBy()).isNull();
        assertThat(wire.getSuggestion()).isNull();
    }

    @Test
    void theSatisfierAndTheSuggestionAreCarriedWhenTheWinnerHasThem() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(
                        ArtifactKind.DIRECTIVE,
                        "D",
                        "main",
                        List.of(
                                new ArtifactRef(ArtifactKind.TACTIC, "F"),
                                new ArtifactRef(ArtifactKind.DIRECTIVE, "E")),
                        Optional.of(new Suggestion(Optional.of("when"), Optional.empty())))),
                OptionalInt.empty());

        assertThat(wire.getSatisfiedBy())
                .as("every overrider, in the resolution's order (#439)")
                .extracting(reference -> reference.getKind().getValue() + ":" + reference.getArtifactId())
                .containsExactly("tactic:F", "directive:E");
        assertThat(wire.getSuggestion().getWhen()).isEqualTo("when");
        assertThat(wire.getSuggestion().getReason()).isNull();

        EffectiveArtifactRead both = mapper.toRead(
                answer(winner(
                        ArtifactKind.DIRECTIVE,
                        "D",
                        "main",
                        List.of(),
                        Optional.of(new Suggestion(Optional.empty(), Optional.of("why"))))),
                OptionalInt.empty());
        assertThat(both.getSuggestion().getWhen()).isNull();
        assertThat(both.getSuggestion().getReason()).isEqualTo("why");
    }

    @Test
    void theLinksAreTheRequestThePackScopedReadOfTheWinnersPackAndTheActivation() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(ArtifactKind.AGENT_PROFILE, "java jenny", "my pack", List.of(), Optional.empty())),
                OptionalInt.empty());

        assertThat(wire.getLinks().keySet()).containsExactly("self", "artifact", "up");
        assertThat(wire.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/java%20jenny");
        assertThat(wire.getLinks().get("artifact").getHref())
                .as("the winner's pack, not the first pack of the activation")
                .isEqualTo("/api/v1/packs/my%20pack/artifacts/agent_profile/java%20jenny");
        assertThat(wire.getLinks().get("up").getHref()).isEqualTo("/api/v1/activations/a-1");
    }

    @Test
    void theWinnersNodeIsServedOnTheReadAndOnItsInlineBodyAndLeftOutWhenItDeclaresNothing() {
        EffectiveArtifact winner = winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty());
        EnvironmentLens lens = new EnvironmentLens(Map.of(), Set.of(Include.BODY));
        ArtifactNodeFacts declared = new ArtifactNodeFacts(Optional.of("interview#3"), List.of("confirmed"));
        ai.speckitty.charter.api.model.ArtifactNode expected = new ai.speckitty.charter.api.model.ArtifactNode()
                .provenance("interview#3")
                .tags(List.of("confirmed"));

        EffectiveArtifactRead served =
                mapper.toRead(answer(winner, lens.includes(), declared), OptionalInt.empty(), lens);
        EffectiveArtifactRead plain = mapper.toRead(answer(winner, lens.includes()), OptionalInt.empty(), lens);
        EffectiveArtifactRead tagsOnly = mapper.toRead(
                answer(winner, Set.of(), new ArtifactNodeFacts(Optional.empty(), List.of("confirmed"))),
                OptionalInt.empty());
        EffectiveArtifactRead provenanceOnly = mapper.toRead(
                answer(winner, Set.of(), new ArtifactNodeFacts(Optional.of("interview#3"), List.of())),
                OptionalInt.empty());

        assertThat(served.getNode()).isEqualTo(expected);
        assertThat(served.getBody().getNode())
                .as("the inline body carries the node the read answers, not one read again")
                .isEqualTo(expected);
        assertThat(plain.getNode()).isNull();
        assertThat(plain.getBody().getNode()).isNull();
        assertThat(tagsOnly.getNode().getProvenance()).isNull();
        assertThat(tagsOnly.getNode().getTags()).containsExactly("confirmed");
        assertThat(provenanceOnly.getNode().getProvenance()).isEqualTo("interview#3");
        assertThat(provenanceOnly.getNode().getTags())
                .as("an empty tags is never sent")
                .isNull();
    }

    @Test
    void aReadThatAsksTheBodyServesTheBodyOfItsArtifactLinkAndItsSelfRepeatsTheInclude() {
        EffectiveArtifact winner = winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty());
        EnvironmentLens lens = new EnvironmentLens(Map.of(), Set.of(Include.BODY));

        EffectiveArtifactRead asked = mapper.toRead(answer(winner, lens.includes()), OptionalInt.empty(), lens);
        EffectiveArtifactRead unasked = mapper.toRead(answer(winner), OptionalInt.empty());

        assertThat(asked.getBody()).isNotNull();
        assertThat(asked.getBody().getPackId())
                .as("the pack the artifact link names")
                .isEqualTo("proj");
        assertThat(asked.getConsiderations()).isNull();
        assertThat(asked.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/tactic/t?include=body");
        assertThat(unasked.getBody()).isNull();
        assertThat(mapper.toRead(
                                answer(
                                        winner(ArtifactKind.AGENT_PROFILE, "p", "proj", List.of(), Optional.empty()),
                                        lens.includes()),
                                OptionalInt.empty(),
                                lens)
                        .getBody())
                .as("a kind the templated pack read does not answer carries no body")
                .isNull();
    }

    @Test
    void theSelfLinkRepeatsTheDepthTheRequestSent() {
        EffectiveArtifact winner = winner(ArtifactKind.DIRECTIVE, "D", "main", List.of(), Optional.empty());

        assertThat(mapper.toRead(answer(winner), OptionalInt.of(1))
                        .getLinks()
                        .get("self")
                        .getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/directive/D?depth=1");
        assertThat(mapper.toRead(answer(winner), OptionalInt.of(0))
                        .getLinks()
                        .get("self")
                        .getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/directive/D?depth=0");
        assertThat(mapper.toRead(answer(winner), OptionalInt.empty())
                        .getLinks()
                        .get("self")
                        .getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/directive/D");
    }

    @Test
    void theNativeExecutableCanWriteTheAnswer() {
        RuntimeHints hints = new RuntimeHints();

        new ActivationRuntimeHints().registerHints(hints, getClass().getClassLoader());

        assertThat(RuntimeHintsPredicates.reflection().onType(EffectiveArtifactRead.class))
                .accepts(hints);
    }
}
