package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetUse;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The facets file read through its schema, and written back to the same document (I-1 spec §1.1; ADR-0036). */
class FacetsYamlTest {

    private static final String TEXT = """
            schema_version: '1.0'
            facets:
            - id: activity
              title: Kind of activity
              description: The kind of work being done at the moment guidance is asked for.
              use: applicability
              cardinality: one
              values:
              - id: analysis
                title: Analysing an existing system or text
              - id: drafting
                title: Drafting human-facing text
                description: Writing text that people will read.
            extends:
            - facet: foundation::medium
              values:
              - id: copybook
                title: A COBOL copybook
            """;

    @Test
    void readsDeclarationsAndExtensionsInAuthoredOrder() {
        FacetsDocument document = FacetsYaml.read(TEXT);

        assertThat(document.facets()).singleElement().satisfies(facet -> {
            assertThat(facet.id()).isEqualTo("activity");
            assertThat(facet.use()).isEqualTo(FacetUse.APPLICABILITY);
            assertThat(facet.cardinality()).isEqualTo(FacetCardinality.ONE);
            assertThat(facet.values()).extracting(value -> value.id()).containsExactly("analysis", "drafting");
            assertThat(facet.values().get(1).description()).contains("Writing text that people will read.");
        });
        assertThat(document.extensions()).singleElement().satisfies(extension -> {
            assertThat(extension.facet().written()).isEqualTo("foundation::medium");
            assertThat(extension.values()).extracting(value -> value.id()).containsExactly("copybook");
        });
    }

    @Test
    void writeThenReadGivesTheSameDocument() {
        FacetsDocument document = FacetsYaml.read(TEXT);

        assertThat(FacetsYaml.read(FacetsYaml.write(document))).isEqualTo(document);
    }

    @Test
    void theLanguageReservationRoundTrips() {
        FacetsDocument document = FacetsYaml.read("""
                schema_version: '1.0'
                facets:
                - id: language
                  title: Programming language
                  description: The language of the code at hand.
                  use: applicability
                  cardinality: many
                  reserved_by: applies_to_languages
                  values:
                  - id: java
                    title: Java
                """);

        assertThat(document.facets())
                .singleElement()
                .satisfies(facet -> assertThat(facet.reservedForLanguages()).isTrue());
        assertThat(FacetsYaml.read(FacetsYaml.write(document))).isEqualTo(document);
        assertThat(FacetsYaml.read(TEXT).facets().getFirst().reservedForLanguages())
                .isFalse();
    }

    @Test
    void anEmptyDocumentWritesOnlyItsVersion() {
        assertThat(FacetsYaml.write(FacetsDocument.EMPTY)).isEqualTo("schema_version: '1.0'\n");
    }

    @Test
    void aFileThatBreaksTheSchemaIsUnreadable() {
        assertThatThrownBy(() -> FacetsYaml.read("schema_version: '1.0'\nfacets:\n- id: activity\n"))
                .isInstanceOf(FacetsYaml.Unreadable.class);
        assertThatThrownBy(() -> FacetsYaml.read("schema_version: '1.0'\nregime: regulated\n"))
                .isInstanceOf(FacetsYaml.Unreadable.class);
    }

    @Test
    void aPackWithoutTheFileHasNone(@TempDir Path pack) throws Exception {
        assertThat(FacetsYaml.readHeld(pack)).isEmpty();

        Files.writeString(pack.resolve(FacetsYaml.FILE), TEXT);

        assertThat(FacetsYaml.readHeld(pack))
                .get()
                .satisfies(read -> assertThat(read.text()).isEqualTo(TEXT));
    }
}
