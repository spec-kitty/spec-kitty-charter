package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EffectiveTag.Query;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CostTier;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The entity tag of the reads that depend on the packs of the closure: the revision, the fingerprint of the packs in
 * the closure and the normalized query decide it, and nothing else does (T123, research R5).
 */
class EffectiveTagTest {

    private static final Revision REVISION = ActivationDocument.builder()
            .packs(List.of(PackRef.of(new PackIdentifier("alpha"))))
            .build()
            .document()
            .revision();
    private static final Query FIRST_PAGE = new Query(Optional.empty(), Optional.empty(), Optional.empty(), 100);

    private static ClosureSnapshot closure(String closureFingerprint) {
        return ClosureSnapshots.snapshot()
                .pack("alpha", "1.0.0")
                .fingerprint("sha256:every-configured-pack")
                .closureFingerprint(closureFingerprint)
                .build();
    }

    @Test
    void theSameInputsGiveTheSameTag() {
        EffectiveTag first = EffectiveTag.artifacts(REVISION, closure("sha256:one"), FIRST_PAGE);
        EffectiveTag again = EffectiveTag.artifacts(
                REVISION, closure("sha256:one"), new Query(Optional.empty(), Optional.empty(), Optional.empty(), 100));

        assertThat(again).isEqualTo(first);
        assertThat(first.token()).matches("sha256:[0-9a-f]{64}");
        assertThat(first.token()).as("a digest, not a placeholder").isNotEqualTo("sha256:" + "0".repeat(64));
    }

    @Test
    void aChangedPackOfTheClosureGivesANewTag() {
        EffectiveTag before = EffectiveTag.artifacts(REVISION, closure("sha256:one"), FIRST_PAGE);
        EffectiveTag after = EffectiveTag.artifacts(REVISION, closure("sha256:two"), FIRST_PAGE);

        assertThat(after).isNotEqualTo(before);
        assertThat(EffectiveTag.activation(REVISION, closure("sha256:two")))
                .isNotEqualTo(EffectiveTag.activation(REVISION, closure("sha256:one")));
        assertThat(EffectiveTag.skipped(REVISION, closure("sha256:two")))
                .isNotEqualTo(EffectiveTag.skipped(REVISION, closure("sha256:one")));
    }

    @Test
    void aChangedPackOutsideTheClosureLeavesTheTagAsItIs() {
        ClosureSnapshot before = closure("sha256:one");
        ClosureSnapshot after = ClosureSnapshots.snapshot()
                .pack("alpha", "1.0.0")
                .fingerprint("sha256:a-pack-outside-the-closure-changed")
                .closureFingerprint("sha256:one")
                .build();

        assertThat(after.fingerprint()).isNotEqualTo(before.fingerprint());
        assertThat(EffectiveTag.artifacts(REVISION, after, FIRST_PAGE))
                .as("the tag covers the digest of the closure's own packs, not the one of every configured pack")
                .isEqualTo(EffectiveTag.artifacts(REVISION, before, FIRST_PAGE));
        assertThat(EffectiveTag.activation(REVISION, after)).isEqualTo(EffectiveTag.activation(REVISION, before));
        assertThat(EffectiveTag.skipped(REVISION, after)).isEqualTo(EffectiveTag.skipped(REVISION, before));
    }

    @Test
    void eachQueryVariantHasItsOwnTag() {
        ClosureSnapshot closure = closure("sha256:one");
        List<Query> variants = List.of(
                FIRST_PAGE,
                new Query(Optional.of(State.ACTIVE), Optional.empty(), Optional.empty(), 100),
                new Query(Optional.of(State.INACTIVE), Optional.empty(), Optional.empty(), 100),
                new Query(Optional.empty(), Optional.of(ArtifactKind.DIRECTIVE), Optional.empty(), 100),
                new Query(Optional.empty(), Optional.of(ArtifactKind.TACTIC), Optional.empty(), 100),
                new Query(Optional.empty(), Optional.empty(), Optional.of("c1"), 100),
                new Query(Optional.empty(), Optional.empty(), Optional.of("c2"), 100),
                new Query(Optional.empty(), Optional.empty(), Optional.empty(), 50),
                new Query(Optional.of(State.ACTIVE), Optional.of(ArtifactKind.DIRECTIVE), Optional.of("c1"), 50));

        Set<EffectiveTag> tags = new HashSet<>();
        variants.forEach(query -> tags.add(EffectiveTag.artifacts(REVISION, closure, query)));

        assertThat(tags).as("no two representations share a tag").hasSize(variants.size());
    }

    @Test
    void aFilterThatMovesBetweenFieldsIsAnotherRepresentation() {
        ClosureSnapshot closure = closure("sha256:one");

        assertThat(EffectiveTag.artifacts(
                        REVISION, closure, new Query(Optional.empty(), Optional.empty(), Optional.of("active"), 100)))
                .isNotEqualTo(EffectiveTag.artifacts(
                        REVISION,
                        closure,
                        new Query(Optional.of(State.ACTIVE), Optional.empty(), Optional.empty(), 100)));
    }

    @Test
    void theV1ToV2WriteGivesANewTag() {
        Revision v1 = Revision.of("{\"schemaVersion\":1}".getBytes(StandardCharsets.UTF_8));
        ClosureSnapshot closure = closure("sha256:one");

        assertThat(v1).isNotEqualTo(REVISION);
        assertThat(EffectiveTag.artifacts(REVISION, closure, FIRST_PAGE))
                .isNotEqualTo(EffectiveTag.artifacts(v1, closure, FIRST_PAGE));
        assertThat(EffectiveTag.activation(REVISION, closure)).isNotEqualTo(EffectiveTag.activation(v1, closure));
    }

    @Test
    void theReadsOfOneActivationAndClosureNeverShareATag() {
        ClosureSnapshot closure = closure("sha256:one");

        Set<EffectiveTag> tags = new HashSet<>(List.of(
                EffectiveTag.activation(REVISION, closure),
                EffectiveTag.skipped(REVISION, closure),
                EffectiveTag.artifacts(REVISION, closure, FIRST_PAGE)));

        assertThat(tags)
                .as("getActivation, the skipped report and the unfiltered list")
                .hasSize(3);
    }

    @Test
    void eachReadOfTheSameArtifactHasATagNamespaceOfItsOwn() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.ArtifactQuery skill = new EffectiveTag.ArtifactQuery(ArtifactKind.SKILL, "land-pr", 0);
        EffectiveTag.ArtifactQuery asset = new EffectiveTag.ArtifactQuery(ArtifactKind.ASSET, "run", 0);

        Set<EffectiveTag> ofTheSkill = new HashSet<>(List.of(
                EffectiveTag.artifact(REVISION, closure, skill),
                EffectiveTag.winner(EffectiveTag.Read.SKILL, REVISION, closure, skill),
                EffectiveTag.profile(REVISION, closure, skill)));
        Set<EffectiveTag> ofTheAsset = new HashSet<>(List.of(
                EffectiveTag.artifact(REVISION, closure, asset),
                EffectiveTag.winner(EffectiveTag.Read.ASSET, REVISION, closure, asset),
                EffectiveTag.winner(EffectiveTag.Read.ASSET_PAYLOAD, REVISION, closure, asset)));
        Set<EffectiveTag> listsOfOneKind = new HashSet<>(List.of(
                EffectiveTag.winners(EffectiveTag.Read.SKILLS, ArtifactKind.SKILL, REVISION, closure),
                EffectiveTag.winners(EffectiveTag.Read.ASSETS, ArtifactKind.SKILL, REVISION, closure)));

        assertThat(ofTheSkill)
                .as("the generic read, the skill read and the profile read of one id and depth")
                .hasSize(3);
        assertThat(ofTheAsset)
                .as("the generic read, the asset read and the payload read of one id and depth")
                .hasSize(3);
        assertThat(listsOfOneKind).as("two lists over the same query").hasSize(2);
    }

    @Test
    void theGlossaryReadsNeverShareATagAndTheTermsTagNamesTheContextAndTheTerm() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.ArtifactQuery core = new EffectiveTag.ArtifactQuery(ArtifactKind.GLOSSARY, "core", 0);

        Set<EffectiveTag> tags = new HashSet<>(List.of(
                EffectiveTag.artifact(REVISION, closure, core),
                EffectiveTag.winner(EffectiveTag.Read.GLOSSARY, REVISION, closure, core),
                EffectiveTag.winners(EffectiveTag.Read.GLOSSARIES, ArtifactKind.GLOSSARY, REVISION, closure),
                EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "lane")),
                EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "mission")),
                EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("qa", "lane"))));

        assertThat(tags)
                .as("the generic read, the context read, the list and three terms: one tag each")
                .hasSize(6);
        assertThat(EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "lane")))
                .as("the same inputs, the same tag")
                .isEqualTo(EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "lane")));
        assertThat(EffectiveTag.term(REVISION, closure("sha256:two"), new EffectiveTag.TermQuery("core", "lane")))
                .as("a change of a pack of the closure moves the term's tag")
                .isNotEqualTo(EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "lane")));
    }

    @ParameterizedTest
    @EnumSource(
            value = EffectiveTag.Read.class,
            names = {"SKILL", "GLOSSARY", "ASSET", "ASSET_PAYLOAD", "ROUTING_CATALOG"},
            mode = EnumSource.Mode.EXCLUDE)
    void noOtherReadIsTheReadOfOneWinnerAtALiteralPath(EffectiveTag.Read read) {
        EffectiveTag.ArtifactQuery query = new EffectiveTag.ArtifactQuery(ArtifactKind.GLOSSARY, "core", 0);

        assertThatThrownBy(() -> EffectiveTag.winner(read, REVISION, closure("sha256:one"), query))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The read " + read + " is no read of one winner at a literal path.");
    }

    @ParameterizedTest
    @EnumSource(
            value = EffectiveTag.Read.class,
            names = {"SKILLS", "ASSETS", "GLOSSARIES", "ROUTING_CATALOGS"},
            mode = EnumSource.Mode.EXCLUDE)
    void noOtherReadListsTheWinnersOfOneKind(EffectiveTag.Read read) {
        assertThatThrownBy(() -> EffectiveTag.winners(read, ArtifactKind.GLOSSARY, REVISION, closure("sha256:one")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The read " + read + " lists no winners of one kind.");
    }

    @Test
    void theVocabularyReadsEachHaveATagOfTheirOwnThatNoGlossaryReadShares() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.ArtifactQuery core = new EffectiveTag.ArtifactQuery(ArtifactKind.GLOSSARY, "core", 0);

        Set<EffectiveTag> tags = new HashSet<>(List.of(
                EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TERMS, REVISION, closure),
                EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_CONTEXTIVE, REVISION, closure),
                EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TABOOS, REVISION, closure),
                EffectiveTag.artifact(REVISION, closure, core),
                EffectiveTag.winner(EffectiveTag.Read.GLOSSARY, REVISION, closure, core),
                EffectiveTag.winners(EffectiveTag.Read.GLOSSARIES, ArtifactKind.GLOSSARY, REVISION, closure),
                EffectiveTag.term(REVISION, closure, new EffectiveTag.TermQuery("core", "lane"))));

        assertThat(tags)
                .as("three vocabulary reads, the generic read, the context, the list and a term: one tag each")
                .hasSize(7);
        assertThat(EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TERMS, REVISION, closure("sha256:two")))
                .as("a change of a pack of the closure moves the tag")
                .isNotEqualTo(EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TERMS, REVISION, closure));
        assertThat(EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TABOOS, REVISION, closure))
                .as("the same inputs, the same tag")
                .isEqualTo(EffectiveTag.vocabulary(EffectiveTag.Read.VOCABULARY_TABOOS, REVISION, closure));
    }

    @ParameterizedTest
    @EnumSource(
            value = EffectiveTag.Read.class,
            names = {"VOCABULARY_TERMS", "VOCABULARY_CONTEXTIVE", "VOCABULARY_TABOOS"},
            mode = EnumSource.Mode.EXCLUDE)
    void noOtherReadIsAVocabularyRead(EffectiveTag.Read read) {
        assertThatThrownBy(() -> EffectiveTag.vocabulary(read, REVISION, closure("sha256:one")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The read " + read + " is no vocabulary read of an activation.");
    }

    // ---- the graph and the action context (T140, T141): each representation has its own tag ----

    private static final EffectiveTag.ContextQuery IMPLEMENT =
            new EffectiveTag.ContextQuery("software-dev", "implement", 0);

    @Test
    void theGraphAndTheContextEachHaveATagOfTheirOwnOverTheSameRevisionAndClosure() {
        ClosureSnapshot closure = closure("sha256:one");

        Set<EffectiveTag> tags = new HashSet<>(List.of(
                EffectiveTag.activation(REVISION, closure),
                EffectiveTag.skipped(REVISION, closure),
                EffectiveTag.artifacts(REVISION, closure, FIRST_PAGE),
                EffectiveTag.graph(REVISION, closure),
                EffectiveTag.context(REVISION, closure, IMPLEMENT)));

        assertThat(tags)
                .as("getActivation, the skipped report, the list, the graph and the context: five reads, five tags")
                .hasSize(5);
        assertThat(EffectiveTag.graph(REVISION, closure))
                .isEqualTo(EffectiveTag.graph(REVISION, closure("sha256:one")));
    }

    @Test
    void aChangeOfTheClosureMovesBothTagsAndALaterPackOutsideTheClosureMovesNeither() {
        ClosureSnapshot before = closure("sha256:one");
        ClosureSnapshot after = closure("sha256:two");
        ClosureSnapshot outside = ClosureSnapshots.snapshot()
                .pack("alpha", "1.0.0")
                .fingerprint("sha256:a-pack-outside-the-closure-changed")
                .closureFingerprint("sha256:one")
                .build();

        assertThat(EffectiveTag.graph(REVISION, after)).isNotEqualTo(EffectiveTag.graph(REVISION, before));
        assertThat(EffectiveTag.context(REVISION, after, IMPLEMENT))
                .isNotEqualTo(EffectiveTag.context(REVISION, before, IMPLEMENT));
        assertThat(EffectiveTag.graph(REVISION, outside)).isEqualTo(EffectiveTag.graph(REVISION, before));
        assertThat(EffectiveTag.context(REVISION, outside, IMPLEMENT))
                .isEqualTo(EffectiveTag.context(REVISION, before, IMPLEMENT));
    }

    @Test
    void aChangeOfTheDocumentMovesBothTags() {
        Revision other = Revision.of("{\"schemaVersion\":2,\"selected\":{}}".getBytes(StandardCharsets.UTF_8));
        ClosureSnapshot closure = closure("sha256:one");

        assertThat(other).isNotEqualTo(REVISION);
        assertThat(EffectiveTag.graph(other, closure)).isNotEqualTo(EffectiveTag.graph(REVISION, closure));
        assertThat(EffectiveTag.context(other, closure, IMPLEMENT))
                .isNotEqualTo(EffectiveTag.context(REVISION, closure, IMPLEMENT));
    }

    @Test
    void eachMissionTypeActionAndDepthHasItsOwnContextTag() {
        ClosureSnapshot closure = closure("sha256:one");
        List<EffectiveTag.ContextQuery> variants = List.of(
                IMPLEMENT,
                new EffectiveTag.ContextQuery("software-dev", "implement", 1),
                new EffectiveTag.ContextQuery("software-dev", "review", 0),
                new EffectiveTag.ContextQuery("research", "implement", 0),
                new EffectiveTag.ContextQuery("software-dev/implement", "", 0));

        Set<EffectiveTag> tags = new HashSet<>();
        variants.forEach(query -> tags.add(EffectiveTag.context(REVISION, closure, query)));

        assertThat(tags).as("no two contexts share a tag").hasSize(variants.size());
    }

    // ---- the effective prompt (WP07, research R10): a tag of its own, per mission type and action ----

    @Test
    void thePromptHasATagOfItsOwnPerStepThatMovesWithTheClosureAndNotWithAPackOutsideIt() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.PromptQuery plan = new EffectiveTag.PromptQuery("software-dev", "implement");
        List<EffectiveTag.PromptQuery> variants = List.of(
                plan,
                new EffectiveTag.PromptQuery("software-dev", "review"),
                new EffectiveTag.PromptQuery("research", "implement"),
                new EffectiveTag.PromptQuery("software-dev/implement", ""));
        Set<EffectiveTag> tags = new HashSet<>();
        variants.forEach(query -> tags.add(EffectiveTag.prompt(REVISION, closure, query)));
        ClosureSnapshot outside = ClosureSnapshots.snapshot()
                .pack("alpha", "1.0.0")
                .fingerprint("sha256:a-pack-outside-the-closure-changed")
                .closureFingerprint("sha256:one")
                .build();

        assertThat(tags).as("no two steps share a prompt tag").hasSize(variants.size());
        assertThat(EffectiveTag.prompt(REVISION, closure, plan))
                .as("the context of the same step is another representation")
                .isNotEqualTo(EffectiveTag.context(REVISION, closure, IMPLEMENT));
        assertThat(EffectiveTag.prompt(REVISION, closure("sha256:two"), plan))
                .isNotEqualTo(EffectiveTag.prompt(REVISION, closure, plan));
        assertThat(EffectiveTag.prompt(REVISION, outside, plan))
                .isEqualTo(EffectiveTag.prompt(REVISION, closure, plan));
    }

    // ---- one golden vector: it guards an accidental edit to DOMAIN or to the hash-input format, not a forgotten
    // ---- domain bump (a rule change that moves no input leaves the token as it was). ----

    private static final Revision GOLDEN_REVISION =
            new Revision("sha256:0e9561cfb83d50990a103b3896fe249a11fe27fa28985448187f93ec12116d72");

    @Test
    void theGraphTagOfAFixedInputIsAFixedLiteral() {
        assertThat(EffectiveTag.graph(GOLDEN_REVISION, closure("sha256:one")).token())
                .as("graph, domain v5")
                .isEqualTo("sha256:6b99ba65ab2a8384f6906906e1c5d107d284c94676ce8bb7361748e125442fe0");
    }

    @Test
    void theContextTagOfAFixedInputIsAFixedLiteral() {
        assertThat(EffectiveTag.context(
                                GOLDEN_REVISION,
                                closure("sha256:one"),
                                new EffectiveTag.ContextQuery("software-dev", "implement", 0))
                        .token())
                .as("context, domain v5, the empty lens")
                .isEqualTo("sha256:f71da82379b1624b7333d35fc62ee00a184ffa25ae94454889fb2f17221785e4");
    }

    /**
     * Rule E17 as amended (research R10, squad D1) and slice A2's links (#536): the context answers the ownership rule,
     * and existing reads carry new links, under an unchanged revision and closure fingerprint, so the domain moved once
     * to {@code v3} for every effective read, and a tag a client kept from {@code v2} never matches again. The {@code v2} tokens are the literals the earlier recipe gave for the same inputs.
     */
    @Test
    void aTagOfTheV2RecipeNoLongerMatchesAnyEffectiveRead() {
        String graphV2 = "sha256:a01f7179ac5e8f92de38adcaa3b6af17adbd68e4ac36e4f9c509da95de2654e9";
        String contextV2 = "sha256:2abe372a3a96ccbb03e1f250bd6f7f34bff98e0a12e0fc43e766ebf03300705a";

        assertThat(sha256("charter-effective-read\0v2\ngraph\n" + GOLDEN_REVISION.token() + "\nsha256:one\n"))
                .as("the v2 literal is the v2 recipe over the same inputs")
                .isEqualTo(graphV2);
        assertThat(sha256("charter-effective-read\0v2\ncontext\n" + GOLDEN_REVISION.token()
                        + "\nsha256:one\nmissionType=software-dev\naction=implement\ndepth=0"))
                .as("the v2 literal is the v2 recipe over the same inputs")
                .isEqualTo(contextV2);
        assertThat(EffectiveTag.graph(GOLDEN_REVISION, closure("sha256:one")).token())
                .isNotEqualTo(graphV2);
        assertThat(EffectiveTag.context(
                                GOLDEN_REVISION,
                                closure("sha256:one"),
                                new EffectiveTag.ContextQuery("software-dev", "implement", 0))
                        .token())
                .isNotEqualTo(contextV2);
        assertThat(sha256("charter-effective-read\0v5\ngraph\n" + GOLDEN_REVISION.token() + "\nsha256:one\n"))
                .as("the control: the v5 recipe over the same inputs is the tag")
                .isEqualTo(EffectiveTag.graph(GOLDEN_REVISION, closure("sha256:one"))
                        .token());
    }

    @Test
    void eachInputOfTheRecommendationHasItsOwnTagAndAnAbsentPartIsStable() {
        ClosureSnapshot closure = closure("sha256:one");
        Optional<EffectiveTag.StepRef> step = Optional.of(new EffectiveTag.StepRef("software-dev", "review"));
        EffectiveTag.RecommendationQuery base =
                new EffectiveTag.RecommendationQuery("review", "java-jenny", step, Optional.of(CostTier.LOW));
        List<EffectiveTag.RecommendationQuery> variants = List.of(
                base,
                new EffectiveTag.RecommendationQuery("design", "java-jenny", step, Optional.of(CostTier.LOW)),
                new EffectiveTag.RecommendationQuery("review", "generic-agent", step, Optional.of(CostTier.LOW)),
                new EffectiveTag.RecommendationQuery(
                        "review",
                        "java-jenny",
                        Optional.of(new EffectiveTag.StepRef("research", "review")),
                        Optional.of(CostTier.LOW)),
                new EffectiveTag.RecommendationQuery(
                        "review",
                        "java-jenny",
                        Optional.of(new EffectiveTag.StepRef("software-dev", "implement")),
                        Optional.of(CostTier.LOW)),
                new EffectiveTag.RecommendationQuery("review", "java-jenny", step, Optional.of(CostTier.PREMIUM)),
                new EffectiveTag.RecommendationQuery(
                        "review", "java-jenny", Optional.empty(), Optional.of(CostTier.LOW)),
                new EffectiveTag.RecommendationQuery("review", "java-jenny", step, Optional.empty()));
        Set<EffectiveTag> tags = new HashSet<>();
        variants.forEach(query -> tags.add(EffectiveTag.recommendation(REVISION, closure, query)));

        assertThat(tags)
                .as("the task type, profile, mission type, step and tier each move the tag")
                .hasSize(variants.size());
        assertThat(EffectiveTag.recommendation(
                        REVISION,
                        closure,
                        new EffectiveTag.RecommendationQuery(
                                "review", "java-jenny", Optional.empty(), Optional.empty())))
                .isEqualTo(EffectiveTag.recommendation(
                        REVISION,
                        closure,
                        new EffectiveTag.RecommendationQuery(
                                "review", "java-jenny", Optional.empty(), Optional.empty())));
        assertThat(EffectiveTag.recommendation(REVISION, closure("sha256:two"), base))
                .isNotEqualTo(EffectiveTag.recommendation(REVISION, closure, base));
        assertThat(EffectiveTag.recommendation(REVISION, closure, base))
                .as("the recommendation's tag is not the step selection's")
                .isNotEqualTo(EffectiveTag.stepSelection(
                        REVISION,
                        closure,
                        new EffectiveTag.StepSelectionQuery("software-dev", "review"),
                        EnvironmentLens.normalized(java.util.Map.of(), Set.of())));
    }

    /**
     * ADR-0045 decisions 9 and 10 (#602): the graph answers each tension in force with its words and reconcilers, and
     * the context a required tensions member, under an unchanged revision and closure fingerprint. {@code v3} was
     * released, so the domain moved to {@code v4}, and a tag a client kept from {@code v3} never matches again. The
     * {@code v3} tokens are the literals the earlier recipe gave for the same inputs.
     */
    @Test
    void aTagOfTheV3RecipeNoLongerMatchesAnyEffectiveRead() {
        String graphV3 = "sha256:2fbffbb0d62e9a547dc75f1adfa62a4aa6dbf5af7a6cef81a54179685ee8412b";
        String contextV3 = "sha256:e70a49ba757301126af1b78987c6b4a3036178fce258f36bdbe9e048faf0d3e3";

        assertThat(sha256("charter-effective-read\0v3\ngraph\n" + GOLDEN_REVISION.token() + "\nsha256:one\n"))
                .as("the v3 literal is the v3 recipe over the same inputs")
                .isEqualTo(graphV3);
        assertThat(sha256("charter-effective-read\0v3\ncontext\n" + GOLDEN_REVISION.token()
                        + "\nsha256:one\nmissionType=software-dev\naction=implement\ndepth=0"))
                .as("the v3 literal is the v3 recipe over the same inputs")
                .isEqualTo(contextV3);
        assertThat(EffectiveTag.graph(GOLDEN_REVISION, closure("sha256:one")).token())
                .isNotEqualTo(graphV3);
        assertThat(EffectiveTag.context(
                                GOLDEN_REVISION,
                                closure("sha256:one"),
                                new EffectiveTag.ContextQuery("software-dev", "implement", 0))
                        .token())
                .isNotEqualTo(contextV3);
    }

    /**
     * Two changes moved the domain to {@code v5} under an unchanged revision and closure fingerprint: ADR-0078 decision
     * 4 as amended 2026-12-12 (#707, #713: a role pinned to a human keeps human-performed candidates only and never
     * falls back), and I-1 (the effective list, item and context answer each conditioned item's applicability and the
     * read's environment, and their tags digest the read's lens). {@code v4} was released (contract 0.2.0-rc.3), so a
     * tag a client kept from {@code v4} never matches again. The {@code v4} tokens are the literals the earlier recipe
     * gave for the same inputs.
     */
    @Test
    void aTagOfTheV4RecipeNoLongerMatchesAnyEffectiveRead() {
        String graphV4 = "sha256:fa64a657d7dfc9267fa8814bfeff1337b8a7b00f496c719dd3a76276b4081ecc";
        String contextV4 = "sha256:a79c8507ccb766f3bd996d5afe4ab0cfac64964c3139c9d9127d10ba682107d1";

        assertThat(sha256("charter-effective-read\0v4\ngraph\n" + GOLDEN_REVISION.token() + "\nsha256:one\n"))
                .as("the v4 literal is the v4 recipe over the same inputs")
                .isEqualTo(graphV4);
        assertThat(sha256("charter-effective-read\0v4\ncontext\n" + GOLDEN_REVISION.token()
                        + "\nsha256:one\nmissionType=software-dev\naction=implement\ndepth=0"))
                .as("the v4 literal is the v4 recipe over the same inputs")
                .isEqualTo(contextV4);
        assertThat(EffectiveTag.graph(GOLDEN_REVISION, closure("sha256:one")).token())
                .isNotEqualTo(graphV4);
        assertThat(EffectiveTag.context(
                                GOLDEN_REVISION,
                                closure("sha256:one"),
                                new EffectiveTag.ContextQuery("software-dev", "implement", 0))
                        .token())
                .isNotEqualTo(contextV4);
    }

    @Test
    void theLensIsPartOfTheTagAndTheEmptyLensIsTheTagOfAReadThatStatesNothing() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.ContextQuery query = new EffectiveTag.ContextQuery("software-dev", "implement", 0);
        String none = EnvironmentLens.normalized(java.util.Map.of(), java.util.Set.of());
        String design = EnvironmentLens.normalized(
                new java.util.TreeMap<>(
                        java.util.Map.of("foundation::activity", new java.util.TreeSet<>(java.util.Set.of("design")))),
                java.util.Set.of());

        assertThat(EffectiveTag.context(GOLDEN_REVISION, closure, query, none))
                .isEqualTo(EffectiveTag.context(GOLDEN_REVISION, closure, query));
        assertThat(EffectiveTag.context(GOLDEN_REVISION, closure, query, design))
                .isNotEqualTo(EffectiveTag.context(GOLDEN_REVISION, closure, query, none));
        assertThat(EffectiveTag.context(
                        GOLDEN_REVISION,
                        closure,
                        query,
                        EnvironmentLens.normalized(java.util.Map.of(), java.util.Set.of(Include.CONSIDERATIONS))))
                .as("include is part of the tag")
                .isNotEqualTo(EffectiveTag.context(GOLDEN_REVISION, closure, query, none));
    }

    @Test
    void everyIncludeIsPartOfTheTagAndTheOrderTheRequestWroteThemInIsNot() {
        ClosureSnapshot closure = closure("sha256:one");
        EffectiveTag.ContextQuery query = new EffectiveTag.ContextQuery("software-dev", "implement", 0);
        java.util.function.Function<java.util.Set<Include>, EffectiveTag> tag = includes -> EffectiveTag.context(
                GOLDEN_REVISION, closure, query, EnvironmentLens.normalized(java.util.Map.of(), includes));

        EffectiveTag none = tag.apply(java.util.Set.of());
        EffectiveTag considerations = tag.apply(java.util.Set.of(Include.CONSIDERATIONS));
        EffectiveTag body = tag.apply(java.util.Set.of(Include.BODY));
        EffectiveTag both = tag.apply(java.util.Set.of(Include.BODY, Include.CONSIDERATIONS));

        assertThat(java.util.List.of(none, considerations, body, both))
                .as("each include, and both, is its own representation")
                .doesNotHaveDuplicates();
        assertThat(tag.apply(new java.util.LinkedHashSet<>(java.util.List.of(Include.CONSIDERATIONS, Include.BODY))))
                .isEqualTo(both);
        assertThat(EnvironmentLens.normalized(
                        java.util.Map.of(), java.util.Set.of(Include.BODY, Include.CONSIDERATIONS)))
                .isEqualTo("env=-\ninclude=considerations,body");
        assertThat(EnvironmentLens.normalized(java.util.Map.of(), java.util.Set.of()))
                .isEqualTo("env=-\ninclude=-");
    }

    private static String sha256(String preimage) {
        try {
            return "sha256:"
                    + java.util.HexFormat.of()
                            .formatHex(java.security.MessageDigest.getInstance("SHA-256")
                                    .digest(preimage.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
