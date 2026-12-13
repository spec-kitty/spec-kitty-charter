package ai.speckitty.charter.packs.domain.rules;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.packs.domain.ClosureFault;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PromptFacts;
import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;
import ai.speckitty.charter.packs.domain.facets.FacetDeclaration;
import ai.speckitty.charter.packs.domain.facets.FacetExtension;
import ai.speckitty.charter.packs.domain.facets.FacetId;
import ai.speckitty.charter.packs.domain.facets.FacetUse;
import ai.speckitty.charter.packs.domain.facets.FacetValue;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The facet rules of a composed closure (I-1, D5; ruling C-1): the catalogue follows {@code depends_on} by pack id, a
 * value conflict refuses only the closure that holds both packs, and the reference faults carry Charter's reference
 * codes. The phase in {@link PackRulesets#references} judges only members that hold a facets file.
 */
class FacetRulesTest {

    private static final String FOUNDATION = "foundation";

    private final List<String> read = new ArrayList<>();

    @Test
    void theCatalogueFollowsDependsOnByPackId() {
        List<PackUnderResolution> closure = List.of(pack(FOUNDATION), pack("book", FOUNDATION));
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION,
                facts(declares("activity", "analysis")),
                "book",
                facts(extension("foundation::activity", "drafting")));

        FacetCatalog catalog = FacetRules.catalogOf(
                closure, member -> facts.get(member.configured().id().value()));

        assertThat(catalog.faults()).isEmpty();
        assertThat(catalog.facet(new FacetId(new PackIdentifier(FOUNDATION), "activity"))
                        .orElseThrow()
                        .valueIds())
                .containsExactly("analysis", "drafting");
    }

    @Test
    void aValueConflictRefusesTheClosureThatHoldsBothPacksAsValidationFailed() {
        List<PackUnderResolution> closure =
                List.of(pack(FOUNDATION), pack("book", FOUNDATION), pack("cobol", FOUNDATION));
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION,
                facts(declares("activity", "analysis")),
                "book",
                facts(extension("foundation::activity", "porting")),
                "cobol",
                facts(extension("foundation::activity", "porting")));

        List<ClosureFault> faults = PackRulesets.references(
                closure, member -> facts.get(member.configured().id().value()));

        assertThat(faults).singleElement().satisfies(fault -> {
            assertThat(fault.code()).isEqualTo(RefusalCode.VALIDATION_FAILED);
            assertThat(fault.packs())
                    .extracting(RefusalPack::packId)
                    .extracting(PackIdentifier::value)
                    .containsExactlyInAnyOrder("book", "cobol");
            assertThat(fault.violations()).extracting(RefusalViolation::code).containsExactly("facet_value_conflict");
        });
    }

    @Test
    void theSamePacksInSeparateClosuresComposeEachOnItsOwn() {
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION,
                facts(declares("activity", "analysis")),
                "book",
                facts(extension("foundation::activity", "porting")),
                "cobol",
                facts(extension("foundation::activity", "porting")));

        assertThat(PackRulesets.references(
                        List.of(pack(FOUNDATION), pack("book", FOUNDATION)),
                        member -> facts.get(member.configured().id().value())))
                .isEmpty();
        assertThat(PackRulesets.references(
                        List.of(pack(FOUNDATION), pack("cobol", FOUNDATION)),
                        member -> facts.get(member.configured().id().value())))
                .isEmpty();
    }

    @Test
    void anExtensionWrittenBareIsPackReferenceUnqualified() {
        List<PackUnderResolution> closure = List.of(pack(FOUNDATION), pack("book", FOUNDATION));
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION, facts(declares("activity", "analysis")), "book", facts(extension("activity", "drafting")));

        assertThat(PackRulesets.references(
                        closure, member -> facts.get(member.configured().id().value())))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.code()).isEqualTo(RefusalCode.PACK_REFERENCE_UNQUALIFIED);
                    assertThat(fault.detail()).contains("foundation::activity");
                });
    }

    @Test
    void aMemberWithoutAFacetsFileIsJudgedWithoutBuildingTheCatalogue() {
        List<PackUnderResolution> closure = List.of(pack(FOUNDATION), pack("book", FOUNDATION));
        Map<String, PackCompositionFacts> facts =
                Map.of(FOUNDATION, facts(FacetsDocument.EMPTY), "book", facts(FacetsDocument.EMPTY));

        assertThat(PackRulesets.references(closure, member -> {
                    read.add(member.configured().id().value());
                    return facts.get(member.configured().id().value());
                }))
                .isEmpty();
        assertThat(read)
                .as("each member's facts are read once per phase, and the facets phase reads no other member's")
                .containsExactly(FOUNDATION, "book", FOUNDATION, "book", FOUNDATION, "book", FOUNDATION, "book");
    }

    @Test
    void eachMisnamedConditionIsRefusedWithItsOwnCode() {
        FacetsDocument foundation = new FacetsDocument(
                List.of(
                        declaration("activity", FacetUse.APPLICABILITY, FacetCardinality.ONE, "design", "build"),
                        declaration("tone", FacetUse.VALUE_SCOPING, FacetCardinality.ONE, "formal"),
                        declaration("language", FacetUse.APPLICABILITY, FacetCardinality.MANY, "java")),
                List.of());
        List<PackUnderResolution> closure = List.of(
                pack(FOUNDATION),
                pack("mid", FOUNDATION),
                pack("book", FOUNDATION, "mid"),
                pack("other"),
                pack("org", FOUNDATION));
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION,
                facts(foundation),
                "mid",
                facts(extension("foundation::activity", "deploy")),
                "other",
                facts(declares("medium", "text")),
                "org",
                facts(extension("foundation::activity", "ship")),
                "book",
                facts(
                        FacetsDocument.EMPTY,
                        Map.of(
                                "directive:D",
                                List.of(
                                        condition("foundation::activity", ApplicabilityCondition.Mode.ANY_OF, "test"),
                                        // a value only org adds: outside book's depends_on closure, so not its to name
                                        condition("foundation::activity", ApplicabilityCondition.Mode.NONE_OF, "ship"),
                                        condition("foundation::tone", ApplicabilityCondition.Mode.ANY_OF, "formal"),
                                        condition("foundation::language", ApplicabilityCondition.Mode.ANY_OF, "java"),
                                        condition("nowhere", ApplicabilityCondition.Mode.ANY_OF, "x"),
                                        condition("other::medium", ApplicabilityCondition.Mode.ANY_OF, "text")),
                                // positive control: a value a non-foundation pack inside book's closure adds is its to
                                // name
                                "directive:E",
                                List.of(condition(
                                        "foundation::activity", ApplicabilityCondition.Mode.ANY_OF, "deploy")))));

        List<ClosureFault> faults = PackRulesets.references(
                closure, member -> facts.get(member.configured().id().value()));

        assertThat(faults)
                .flatExtracting(ClosureFault::violations)
                .extracting(RefusalViolation::code)
                .containsExactly(
                        FacetRules.VALUE_UNKNOWN,
                        FacetRules.VALUE_UNKNOWN,
                        FacetRules.NOT_APPLICABLE_USE,
                        FacetRules.FACET_UNKNOWN);
        assertThat(faults).extracting(ClosureFault::code).contains(RefusalCode.PACK_REFERENCE_PACK_MISSING);
        assertThat(faults)
                .flatExtracting(ClosureFault::violations)
                .extracting(RefusalViolation::pointer)
                .containsOnly("directive:D");
    }

    @Test
    void aBareConditionMeansTheMembersOwnFacetAndAnotherPacksIsUnqualified() {
        List<PackUnderResolution> closure = List.of(pack(FOUNDATION), pack("book", FOUNDATION));
        Map<String, PackCompositionFacts> facts = Map.of(
                FOUNDATION,
                facts(declares("activity", "design")),
                "book",
                facts(
                        declares("medium", "text"),
                        Map.of(
                                "tactic:t",
                                List.of(
                                        condition("medium", ApplicabilityCondition.Mode.ANY_OF, "text"),
                                        condition("activity", ApplicabilityCondition.Mode.ANY_OF, "design")))));

        assertThat(PackRulesets.references(
                        closure, member -> facts.get(member.configured().id().value())))
                .singleElement()
                .extracting(ClosureFault::code)
                .isEqualTo(RefusalCode.PACK_REFERENCE_UNQUALIFIED);
    }

    @Test
    void conditionsThatCanNeverAllHoldAreUnsatisfiable() {
        FacetCatalog.Facet one = facetOf(FacetCardinality.ONE);
        FacetCatalog.Facet many = facetOf(FacetCardinality.MANY);
        ApplicabilityCondition anyAB = condition("f", ApplicabilityCondition.Mode.ANY_OF, "a", "b");
        ApplicabilityCondition anyC = condition("f", ApplicabilityCondition.Mode.ANY_OF, "c");
        ApplicabilityCondition noneA = condition("f", ApplicabilityCondition.Mode.NONE_OF, "a");
        ApplicabilityCondition noneAB = condition("f", ApplicabilityCondition.Mode.NONE_OF, "a", "b");
        ApplicabilityCondition empty = condition("f", ApplicabilityCondition.Mode.ANY_OF);

        assertThat(FacetRules.satisfiable(one, List.of(anyAB, noneA))).isTrue();
        assertThat(FacetRules.satisfiable(one, List.of(anyAB, noneAB)))
                .as("overlap")
                .isFalse();
        assertThat(FacetRules.satisfiable(one, List.of(anyAB, anyC)))
                .as("one value in both")
                .isFalse();
        assertThat(FacetRules.satisfiable(many, List.of(anyAB, anyC)))
                .as("a set can hold both")
                .isTrue();
        assertThat(FacetRules.satisfiable(many, List.of(anyAB, noneAB))).isFalse();
        assertThat(FacetRules.satisfiable(one, List.of(empty))).as("no values").isFalse();
        assertThat(FacetRules.satisfiable(one, List.of(noneAB))).isTrue();
    }

    private static FacetCatalog.Facet facetOf(FacetCardinality cardinality) {
        FacetsDocument document = new FacetsDocument(
                List.of(declaration("f", FacetUse.APPLICABILITY, cardinality, "a", "b", "c")), List.of());
        PackIdentifier pack = new PackIdentifier(FOUNDATION);
        return FacetCatalog.compose(Map.of(pack, document), id -> Set.of(id))
                .facet(new FacetId(pack, "f"))
                .orElseThrow();
    }

    private static ApplicabilityCondition condition(String facet, ApplicabilityCondition.Mode mode, String... values) {
        return new ApplicabilityCondition(FacetReference.parse(facet), mode, List.of(values));
    }

    private static FacetDeclaration declaration(
            String id, FacetUse use, FacetCardinality cardinality, String... values) {
        return new FacetDeclaration(id, "Facet " + id, "The facet " + id + ".", use, cardinality, values(values));
    }

    private static PackUnderResolution pack(String name, String... dependsOn) {
        PackDescriptor descriptor = new PackDescriptor(
                FixtureUlids.of(name),
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                Arrays.stream(dependsOn)
                        .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                        .toList());
        return new PackUnderResolution(
                new ConfiguredPack(new PackIdentifier(name), PackLevel.ORG), descriptor, List.of(), List.of());
    }

    private static PackCompositionFacts facts(FacetsDocument facets) {
        return facts(facets, Map.of());
    }

    private static PackCompositionFacts facts(
            FacetsDocument facets, Map<String, List<ApplicabilityCondition>> conditions) {
        return new PackCompositionFacts(
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                MutabilityPolicySource.empty(),
                List.of(),
                List.of(),
                PromptFacts.NONE,
                List.of(),
                List.of(),
                facets,
                conditions,
                Map.of());
    }

    private static FacetsDocument declares(String facet, String... values) {
        return new FacetsDocument(
                List.of(new FacetDeclaration(
                        facet,
                        "Facet " + facet,
                        "The facet " + facet + ".",
                        FacetUse.APPLICABILITY,
                        FacetCardinality.ONE,
                        values(values))),
                List.of());
    }

    private static FacetsDocument extension(String facet, String... values) {
        return new FacetsDocument(List.of(), List.of(new FacetExtension(FacetReference.parse(facet), values(values))));
    }

    private static List<FacetValue> values(String... ids) {
        return Arrays.stream(ids)
                .map(id -> new FacetValue(id, "Value " + id, Optional.empty()))
                .toList();
    }
}
