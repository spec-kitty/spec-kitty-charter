package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.kernel.markdown.SlotId;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.Preset;
import ai.speckitty.charter.packs.domain.PresetItem;
import ai.speckitty.charter.packs.domain.PromptFacts;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The facts a pack will have once a write is stored, laid over the facts it has now (IC-15). */
class WriteFactsTest {

    private static final SlotId REASONS = new SlotId("spdd:reasons-block");

    /** A mission type step only a graph node names: declared by the pack, never held as a file. */
    private static final String STEP = "action:software-dev/plan";

    private static Urn directive(String id) {
        return Urn.parse("directive:" + id).orElseThrow();
    }

    private static Relationship edge(String from, String to, RelationType type, String toPack) {
        return Relationship.of(
                directive(from),
                Optional.empty(),
                directive(to),
                Optional.ofNullable(toPack),
                type,
                Optional.empty(),
                Optional.empty());
    }

    private static PackCompositionFacts facts(List<Relationship> edges, List<Preset> presets) {
        return CompositionFacts.of(
                List.of("base::directive:OLD"),
                List.of("directive:A", "directive:B"),
                List.of(STEP),
                List.of("directive:A", "base::directive:OLD"),
                MutabilityPolicySource.empty(),
                presets,
                edges);
    }

    @Test
    void anArtifactIsAddedOnceAndAReplaceChangesNothing() {
        PackCompositionFacts facts = facts(List.of(), List.of());

        PackCompositionFacts added = WriteFacts.withArtifact(facts, directive("C"), List.of(), Optional.empty());

        assertThat(added.held()).containsExactly("directive:A", "directive:B", "directive:C");
        assertThat(WriteFacts.withArtifact(added, directive("C"), List.of(), Optional.empty()))
                .as("a replace")
                .isEqualTo(added);
        assertThat(WriteFacts.withArtifact(facts, directive("A"), List.of(), Optional.empty()))
                .as("the control: an id the pack holds")
                .isEqualTo(facts);
    }

    @Test
    void aWriteReplacesTheConditionsTheArtifactWroteAndARemovalDropsThem() {
        ApplicabilityCondition design = new ApplicabilityCondition(
                FacetReference.parse("activity"), ApplicabilityCondition.Mode.ANY_OF, List.of("design"));
        PackCompositionFacts conditioned =
                WriteFacts.withArtifact(facts(List.of(), List.of()), directive("A"), List.of(design), Optional.empty());

        assertThat(conditioned.conditions()).containsExactly(Map.entry("directive:A", List.of(design)));
        assertThat(WriteFacts.withArtifact(conditioned, directive("A"), List.of(), Optional.empty())
                        .conditions())
                .as("a rewrite without conditions")
                .isEmpty();
        assertThat(WriteFacts.withoutArtifact(conditioned, directive("A"), List.of())
                        .conditions())
                .isEmpty();
    }

    @Test
    void aWriteRecordsTheEnforcementADirectiveDeclaresAndARewriteOrRemovalReplacesIt() {
        PackCompositionFacts enforced = WriteFacts.withArtifact(
                facts(List.of(), List.of()), directive("A"), List.of(), Optional.of("required"));

        assertThat(enforced.enforcement()).containsExactly(Map.entry("directive:A", "required"));
        assertThat(WriteFacts.withArtifact(enforced, directive("A"), List.of(), Optional.of("advisory"))
                        .enforcement())
                .as("a rewrite with another enforcement")
                .containsExactly(Map.entry("directive:A", "advisory"));
        assertThat(WriteFacts.withoutArtifact(enforced, directive("A"), List.of())
                        .enforcement())
                .isEmpty();
        assertThat(WriteFacts.withRegisteredEdges(enforced, List.of(), List.of())
                        .enforcement())
                .as("an edge write keeps it")
                .containsExactly(Map.entry("directive:A", "required"));
    }

    @Test
    void anArtifactWriteHoldsItAndDeclaresItAndKeepsTheGraphOnlyNodes() {
        PackCompositionFacts after =
                WriteFacts.withArtifact(facts(List.of(), List.of()), directive("C"), List.of(), Optional.empty());

        assertThat(after.held()).containsExactly("directive:A", "directive:B", "directive:C");
        assertThat(after.declared()).containsExactlyInAnyOrder(STEP, "directive:A", "directive:B", "directive:C");
    }

    @Test
    void anArtifactRemovalNeitherHoldsNorDeclaresItAndKeepsTheGraphOnlyNodes() {
        PackCompositionFacts after = WriteFacts.withoutArtifact(facts(List.of(), List.of()), directive("A"), List.of());

        assertThat(after.held()).containsExactly("directive:B");
        assertThat(after.declared()).containsExactlyInAnyOrder(STEP, "directive:B");
    }

    @Test
    void aRegisteredEdgeWriteKeepsWhatIsHeldAndDeclared() {
        PackCompositionFacts facts = facts(List.of(), List.of());

        PackCompositionFacts after = WriteFacts.withRegisteredEdges(
                facts, List.of(), List.of(edge("A", "OTHER", RelationType.OVERRIDES, "base")));

        assertThat(after.held()).isEqualTo(facts.held());
        assertThat(after.declared()).isEqualTo(facts.declared()).contains(STEP);
    }

    @Test
    void aRegisteredEdgeIsAddedWithItsOverridesTargetAndItsReferences() {
        PackCompositionFacts facts = facts(List.of(), List.of());
        Relationship overrides = edge("A", "OTHER", RelationType.OVERRIDES, "base");

        PackCompositionFacts after = WriteFacts.withRegisteredEdges(facts, List.of(), List.of(overrides));

        assertThat(after.edges()).containsExactly(overrides);
        assertThat(after.changed()).containsExactly("base::directive:OLD", "base::directive:OTHER");
        assertThat(after.references()).contains("directive:A", "base::directive:OTHER");
    }

    @Test
    void aReplacedEdgeTakesItsOldTargetAndReferencesWithIt() {
        Relationship old = edge("A", "OTHER", RelationType.OVERRIDES, "base");
        PackCompositionFacts facts =
                WriteFacts.withRegisteredEdges(facts(List.of(), List.of()), List.of(), List.of(old));
        Relationship replacing = edge("A", "OTHER", RelationType.SUGGESTS, "base");

        PackCompositionFacts after = WriteFacts.withRegisteredEdges(facts, List.of(old), List.of(replacing));

        assertThat(after.edges()).containsExactly(replacing);
        assertThat(after.changed())
                .as("nothing overrides base::directive:OTHER any longer")
                .containsExactly("base::directive:OLD");
        assertThat(after.references()).contains("base::directive:OTHER");
    }

    @Test
    void aTargetAnotherEdgeStillOverridesStaysChanged() {
        Relationship first = edge("A", "OTHER", RelationType.OVERRIDES, "base");
        Relationship second = edge("B", "OTHER", RelationType.OVERRIDES, "base");
        PackCompositionFacts facts =
                WriteFacts.withRegisteredEdges(facts(List.of(), List.of()), List.of(), List.of(first, second));

        PackCompositionFacts after = WriteFacts.withRegisteredEdges(facts, List.of(first, second), List.of(second));

        assertThat(after.edges()).containsExactly(second);
        assertThat(after.changed()).contains("base::directive:OTHER");
    }

    @Test
    void anArtifactGoesWithItsOutgoingRegisteredEdgesAndItsPresetItems() {
        Relationship outgoing = edge("A", "B", RelationType.SUGGESTS, null);
        Preset team = new Preset(
                "team",
                "The team.",
                Map.of(
                        ArtifactKind.DIRECTIVE,
                        List.of(PresetItem.of("A"), PresetItem.of("B")),
                        ArtifactKind.TACTIC,
                        List.of(PresetItem.of("A"))));
        Preset onlyA = new Preset("only-a", "Only A.", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.of("A"))));
        PackCompositionFacts facts = facts(List.of(outgoing), List.of(team, onlyA));

        PackCompositionFacts after = WriteFacts.withoutArtifact(facts, directive("A"), List.of(outgoing));

        assertThat(after.held()).containsExactly("directive:B");
        assertThat(after.edges()).isEmpty();
        assertThat(after.presets())
                .as("a directive item goes, the tactic of the same id stays, and a key left empty is left out")
                .containsExactly(
                        new Preset(
                                "team",
                                "The team.",
                                Map.of(
                                        ArtifactKind.DIRECTIVE,
                                        List.of(PresetItem.of("B")),
                                        ArtifactKind.TACTIC,
                                        List.of(PresetItem.of("A")))),
                        new Preset("only-a", "Only A.", Map.of()));
    }

    @Test
    void aPresetNoItemNamesIsLeftAsItIs() {
        Preset team = new Preset("team", "The team.", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.of("B"))));

        assertThat(WriteFacts.withoutItems(team, directive("A"))).isSameAs(team);
    }

    // ---- the prompt facts (R9) -----------------------------------------------------------------------------------

    private static Urn enhancement(String id) {
        return Urn.parse("step_enhancement:" + id).orElseThrow();
    }

    private static PackCompositionFacts withPrompts(List<Relationship> edges) {
        PackCompositionFacts facts = facts(edges, List.of());
        return CompositionFacts.of(
                facts.changed(),
                facts.held(),
                facts.declared(),
                facts.references(),
                facts.policy(),
                facts.presets(),
                facts.edges(),
                new PromptFacts(
                        Map.of(
                                Urn.action("software-dev", "plan"),
                                List.of(new PromptFacts.DeclaredSlot(REASONS, false)),
                                Urn.action("documentation", "write"),
                                List.of()),
                        Map.of(enhancement("reasons"), List.of(new PromptFacts.Fill(REASONS, "Reasons.\n")))));
    }

    @Test
    void anArtifactWriteKeepsThePromptFacts() {
        PackCompositionFacts facts = withPrompts(List.of());

        assertThat(WriteFacts.withArtifact(facts, directive("C"), List.of(), Optional.empty())
                        .prompts())
                .as("a per-artifact write writes no step prompt and no enhancement")
                .isEqualTo(facts.prompts());
    }

    @Test
    void aRegisteredEdgeWriteKeepsThePromptFacts() {
        PackCompositionFacts facts = withPrompts(List.of());
        Relationship overrides = edge("A", "OTHER", RelationType.OVERRIDES, "base");

        PackCompositionFacts added = WriteFacts.withRegisteredEdges(facts, List.of(), List.of(overrides));

        assertThat(added.prompts()).isEqualTo(facts.prompts());
        assertThat(WriteFacts.withRegisteredEdges(added, List.of(overrides), List.of())
                        .prompts())
                .isEqualTo(facts.prompts());
    }

    @Test
    void aRemovalOfAnotherKindKeepsThePromptFacts() {
        Relationship outgoing = edge("A", "B", RelationType.SUGGESTS, null);
        PackCompositionFacts facts = withPrompts(List.of(outgoing));

        assertThat(WriteFacts.withoutArtifact(facts, directive("A"), List.of(outgoing))
                        .prompts())
                .isEqualTo(facts.prompts());
    }

    @Test
    void aRemovedMissionTypeTakesItsStepPromptsAndARemovedEnhancementItsFills() {
        PackCompositionFacts facts = withPrompts(List.of());

        PackCompositionFacts typeless = WriteFacts.withoutArtifact(facts, Urn.missionType("software-dev"), List.of());
        PackCompositionFacts unenhanced = WriteFacts.withoutArtifact(facts, enhancement("reasons"), List.of());

        assertThat(typeless.prompts().declared().keySet()).containsExactly(Urn.action("documentation", "write"));
        assertThat(typeless.prompts().fills()).isEqualTo(facts.prompts().fills());
        assertThat(unenhanced.prompts().fills()).isEmpty();
        assertThat(unenhanced.prompts().declared()).isEqualTo(facts.prompts().declared());
    }

    private static PackCompositionFacts withTerms() {
        PackCompositionFacts facts = withPrompts(List.of());
        return CompositionFacts.of(
                facts.changed(),
                List.of("glossary_context:g", "glossary_context:h", "directive:A"),
                List.of(),
                facts.references(),
                facts.policy(),
                facts.presets(),
                facts.edges(),
                facts.prompts(),
                List.of("term:g/lane", "term:h/lane", "term:g/track"));
    }

    @Test
    void aRemovedGlossaryContextTakesItsTermsAndEveryOtherWriteKeepsThem() {
        PackCompositionFacts facts = withTerms();
        Relationship overrides = edge("A", "OTHER", RelationType.OVERRIDES, "base");

        assertThat(WriteFacts.withoutArtifact(
                                facts, Urn.parse("glossary_context:g").orElseThrow(), List.of())
                        .terms())
                .containsExactly("term:h/lane");
        assertThat(WriteFacts.withoutArtifact(facts, directive("A"), List.of()).terms())
                .as("the control: a removal of another kind keeps every term")
                .isEqualTo(facts.terms());
        assertThat(WriteFacts.withArtifact(facts, directive("C"), List.of(), Optional.empty())
                        .terms())
                .isEqualTo(facts.terms());
        assertThat(WriteFacts.withRegisteredEdges(facts, List.of(), List.of(overrides))
                        .terms())
                .isEqualTo(facts.terms());
    }
}
