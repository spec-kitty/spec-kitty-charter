package ai.speckitty.charter.packs.domain.facets;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog.Fault;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog.Resolution;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * The facet catalogue of a compose (I-1 spec §1.1, §1.2; D5): identity by pack, extension within the {@code depends_on}
 * closure, value conflicts judged per compose, and the two resolution rules.
 */
class FacetCatalogTest {

    private static final PackIdentifier FOUNDATION = new PackIdentifier("foundation");
    private static final PackIdentifier BOOK = new PackIdentifier("book");
    private static final PackIdentifier COBOL = new PackIdentifier("cobol-migrations");
    private static final PackIdentifier OTHER = new PackIdentifier("other");

    @Test
    void aDeclaredFacetHasItsValuesInAuthoredOrder() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(FOUNDATION, declares("activity", "analysis", "drafting")), closure(Map.of()));

        assertThat(catalog.faults()).isEmpty();
        assertThat(catalog.facet(new FacetId(FOUNDATION, "activity")))
                .get()
                .extracting(FacetCatalog.Facet::valueIds)
                .isEqualTo(List.of("analysis", "drafting"));
    }

    @Test
    void twoPacksThatEachDeclareAFacetDeclareTwoFacets() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(FOUNDATION, declares("activity", "analysis"), OTHER, declares("activity", "rehearsal")),
                closure(Map.of()));

        assertThat(catalog.faults()).isEmpty();
        assertThat(catalog.facets())
                .extracting(FacetCatalog.Facet::id)
                .containsExactly(new FacetId(FOUNDATION, "activity"), new FacetId(OTHER, "activity"));
        assertThat(catalog.resolveStated(FacetReference.parse("activity")))
                .isEqualTo(new Resolution.Ambiguous(
                        List.of(new FacetId(FOUNDATION, "activity"), new FacetId(OTHER, "activity"))));
        assertThat(catalog.resolveStated(FacetReference.parse("other::activity")))
                .isEqualTo(new Resolution.Found(new FacetId(OTHER, "activity")));
    }

    @Test
    void aStatedNameNoFacetHasIsUnknown() {
        FacetCatalog catalog =
                FacetCatalog.compose(Map.of(FOUNDATION, declares("activity", "analysis")), closure(Map.of()));

        assertThat(catalog.resolveStated(FacetReference.parse("medium"))).isEqualTo(new Resolution.Unknown());
        assertThat(catalog.resolveStated(FacetReference.parse("book::activity")))
                .isEqualTo(new Resolution.Unknown());
    }

    @Test
    void inContentABareNameIsThePacksOwnFacetAndAnotherPacksFacetMustBeQualified() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(FOUNDATION, declares("activity", "analysis"), BOOK, FacetsDocument.EMPTY),
                closure(Map.of(BOOK, Set.of(FOUNDATION))));

        assertThat(catalog.resolveInContent(FOUNDATION, FacetReference.parse("activity")))
                .isEqualTo(new Resolution.Found(new FacetId(FOUNDATION, "activity")));
        assertThat(catalog.resolveInContent(BOOK, FacetReference.parse("activity")))
                .isEqualTo(new Resolution.Unqualified(List.of(new FacetId(FOUNDATION, "activity"))));
        assertThat(catalog.resolveInContent(BOOK, FacetReference.parse("foundation::activity")))
                .isEqualTo(new Resolution.Found(new FacetId(FOUNDATION, "activity")));
        assertThat(catalog.resolveInContent(FOUNDATION, FacetReference.parse("book::activity")))
                .isEqualTo(new Resolution.PackMissing(BOOK));
    }

    @Test
    void anExtensionAddsItsValuesAfterTheDeclaredOnes() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(
                        FOUNDATION,
                        declares("activity", "analysis"),
                        COBOL,
                        extends_("foundation::activity", "porting")),
                closure(Map.of(COBOL, Set.of(FOUNDATION))));

        assertThat(catalog.faults()).isEmpty();
        FacetCatalog.Facet facet =
                catalog.facet(new FacetId(FOUNDATION, "activity")).orElseThrow();
        assertThat(facet.valueIds()).containsExactly("analysis", "porting");
        assertThat(facet.contributors()).containsEntry("porting", COBOL).containsEntry("analysis", FOUNDATION);
    }

    @Test
    void anExtensionWrittenBareOrOutsideTheClosureOrOfAnUndeclaredFacetIsRefusedWithTheReferenceCodes() {
        Map<PackIdentifier, FacetsDocument> documents = Map.of(
                FOUNDATION, declares("activity", "analysis"),
                BOOK, extends_("activity", "drafting"),
                COBOL, extends_("foundation::medium", "copybook"),
                OTHER, extends_("foundation::activity", "rehearsal"));
        FacetCatalog catalog =
                FacetCatalog.compose(documents, closure(Map.of(BOOK, Set.of(FOUNDATION), COBOL, Set.of(FOUNDATION))));

        assertThat(catalog.faults())
                .extracting(Fault::pack, Fault::code)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(BOOK, Fault.REFERENCE_UNQUALIFIED),
                        org.assertj.core.groups.Tuple.tuple(COBOL, Fault.REFERENCE_MISSING),
                        org.assertj.core.groups.Tuple.tuple(OTHER, Fault.REFERENCE_PACK_MISSING));
        assertThat(catalog.facet(new FacetId(FOUNDATION, "activity"))
                        .orElseThrow()
                        .valueIds())
                .containsExactly("analysis");
    }

    @Test
    void aFacetDeclaredTwiceInOnePackAndAValueWrittenTwiceAreExtensionFaults() {
        FacetsDocument twice = new FacetsDocument(
                List.of(declaration("activity", "analysis", "analysis"), declaration("activity", "drafting")),
                List.of());
        FacetCatalog catalog = FacetCatalog.compose(Map.of(FOUNDATION, twice), closure(Map.of()));

        assertThat(catalog.faults())
                .extracting(Fault::code)
                .containsExactly(Fault.EXTENSION_INVALID, Fault.EXTENSION_INVALID);
        assertThat(catalog.facet(new FacetId(FOUNDATION, "activity"))
                        .orElseThrow()
                        .valueIds())
                .containsExactly("analysis");
    }

    @Test
    void extendingThePacksOwnFacetIsAnExtensionFault() {
        FacetsDocument own = new FacetsDocument(
                List.of(declaration("activity", "analysis")),
                List.of(new FacetExtension(FacetReference.parse("activity"), List.of(value("drafting")))));
        FacetCatalog catalog = FacetCatalog.compose(Map.of(FOUNDATION, own), closure(Map.of()));

        assertThat(catalog.faults()).extracting(Fault::code).containsExactly(Fault.EXTENSION_INVALID);
    }

    @Test
    void reAddingAValueThePackAlreadyInheritsIsAnExtensionFaultOfTheDependentPack() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(
                        FOUNDATION,
                        declares("activity", "analysis"),
                        COBOL,
                        extends_("foundation::activity", "analysis")),
                closure(Map.of(COBOL, Set.of(FOUNDATION))));

        assertThat(catalog.faults())
                .extracting(Fault::pack, Fault::code)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(COBOL, Fault.EXTENSION_INVALID));
    }

    @Test
    void twoUnrelatedPacksAddingOneValueConflictNamingBoth() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(
                        FOUNDATION, declares("activity", "analysis"),
                        BOOK, extends_("foundation::activity", "porting"),
                        COBOL, extends_("foundation::activity", "porting")),
                closure(Map.of(BOOK, Set.of(FOUNDATION), COBOL, Set.of(FOUNDATION))));

        assertThat(catalog.faults()).singleElement().satisfies(fault -> {
            assertThat(fault.code()).isEqualTo(Fault.VALUE_CONFLICT);
            assertThat(List.of(fault.pack(), fault.others().getFirst())).containsExactlyInAnyOrder(BOOK, COBOL);
        });
    }

    @Test
    void aDependentPackAddingAValueAnotherExtensionAddsIsTheDependentPacksFault() {
        FacetCatalog catalog = FacetCatalog.compose(
                Map.of(
                        FOUNDATION, declares("activity", "analysis"),
                        BOOK, extends_("foundation::activity", "porting"),
                        COBOL, extends_("foundation::activity", "porting")),
                closure(Map.of(BOOK, Set.of(FOUNDATION), COBOL, Set.of(FOUNDATION, BOOK))));

        assertThat(catalog.faults())
                .extracting(Fault::pack, Fault::code)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(COBOL, Fault.EXTENSION_INVALID));
    }

    @Test
    void compositionDoesNotDependOnTheOrderThePacksAreGivenIn() {
        Map<PackIdentifier, FacetsDocument> documents = new HashMap<>();
        documents.put(FOUNDATION, declares("activity", "analysis", "drafting"));
        documents.put(BOOK, extends_("foundation::activity", "revision"));
        documents.put(COBOL, extends_("foundation::activity", "porting"));
        documents.put(OTHER, extends_("foundation::activity", "porting"));
        Function<PackIdentifier, Set<PackIdentifier>> closure =
                closure(Map.of(BOOK, Set.of(FOUNDATION), COBOL, Set.of(FOUNDATION), OTHER, Set.of(FOUNDATION)));
        FacetCatalog reference = FacetCatalog.compose(documents, closure);
        Random random = new Random(20261212L);
        List<PackIdentifier> packs = new ArrayList<>(documents.keySet());
        for (int round = 0; round < 50; round++) {
            Collections.shuffle(packs, random);
            Map<PackIdentifier, FacetsDocument> shuffled = new LinkedHashMap<>();
            packs.forEach(pack -> shuffled.put(pack, documents.get(pack)));

            FacetCatalog catalog = FacetCatalog.compose(shuffled, closure);

            assertThat(catalog.facets()).isEqualTo(reference.facets());
            assertThat(catalog.faults()).isEqualTo(reference.faults());
        }
        assertThat(reference
                        .facet(new FacetId(FOUNDATION, "activity"))
                        .orElseThrow()
                        .valueIds())
                .containsExactly("analysis", "drafting", "revision", "porting");
    }

    private static Function<PackIdentifier, Set<PackIdentifier>> closure(
            Map<PackIdentifier, Set<PackIdentifier>> deps) {
        return pack -> {
            Set<PackIdentifier> reach = new java.util.HashSet<>(deps.getOrDefault(pack, Set.of()));
            reach.add(pack);
            return Set.copyOf(reach);
        };
    }

    private static FacetsDocument declares(String facet, String... values) {
        return new FacetsDocument(List.of(declaration(facet, values)), List.of());
    }

    private static FacetsDocument extends_(String facet, String... values) {
        return new FacetsDocument(
                List.of(),
                List.of(new FacetExtension(
                        FacetReference.parse(facet),
                        List.of(values).stream().map(FacetCatalogTest::value).toList())));
    }

    private static FacetDeclaration declaration(String id, String... values) {
        return new FacetDeclaration(
                id,
                "Facet " + id,
                "The facet " + id + ".",
                FacetUse.APPLICABILITY,
                FacetCardinality.ONE,
                List.of(values).stream().map(FacetCatalogTest::value).toList(),
                false);
    }

    private static FacetValue value(String id) {
        return new FacetValue(id, "Value " + id, Optional.empty());
    }
}
