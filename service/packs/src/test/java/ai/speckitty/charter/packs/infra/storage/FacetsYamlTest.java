package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetUse;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
    void anEmptyDocumentWritesOnlyItsVersion() {
        assertThat(FacetsYaml.read(FacetsYaml.write(FacetsDocument.EMPTY))).isEqualTo(FacetsDocument.EMPTY);
    }

    @Test
    void aFileThatBreaksTheSchemaIsUnreadable() {
        assertThatThrownBy(() -> FacetsYaml.read("schema_version: '1.0'\nfacets:\n- id: activity\n"))
                .isInstanceOf(FacetsYaml.Unreadable.class);
        assertThatThrownBy(() -> FacetsYaml.read("schema_version: '1.0'\nregime: regulated\n"))
                .isInstanceOf(FacetsYaml.Unreadable.class);
        String facet = "schema_version: '1.0'\nfacets:\n- {id: a, title: %s, description: d, use: applicability, "
                + "cardinality: one, values: [{id: v, title: V}]}\n";
        String extension = "schema_version: '1.0'\nextends:\n- {facet: '%s', values: [{id: v, title: V}]}\n";
        String sixtyFour = "x".repeat(64);
        for (String broken : List.of(
                facet.formatted("'  '"),
                // a title of Unicode spaces the schema's \S lets through, which the model refuses
                facet.formatted("'\u2003'"),
                extension.formatted("built-in::" + sixtyFour + "x"),
                extension.formatted("x".repeat(64) + "::f"))) {
            assertThatThrownBy(() -> FacetsYaml.read(broken)).isInstanceOf(FacetsYaml.Unreadable.class);
        }
        assertThat(FacetsYaml.read(extension.formatted("x".repeat(63) + "::" + sixtyFour))
                        .extensions())
                .as("the longest ids the model accepts are the longest the schema accepts")
                .hasSize(1);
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
