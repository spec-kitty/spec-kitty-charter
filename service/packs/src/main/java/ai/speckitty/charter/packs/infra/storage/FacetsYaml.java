package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import ai.speckitty.charter.packs.domain.PackElementViolation;
import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetDeclaration;
import ai.speckitty.charter.packs.domain.facets.FacetExtension;
import ai.speckitty.charter.packs.domain.facets.FacetReference;
import ai.speckitty.charter.packs.domain.facets.FacetUse;
import ai.speckitty.charter.packs.domain.facets.FacetValue;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The YAML form of a pack's facet declarations, {@code facets.yaml} at the pack root (I-1, D5): read through the
 * bundled {@code facets} schema into the domain's {@link FacetsDocument}, and written back from it ({@link #write}),
 * which the whole-pack gate's test seam calls; the production store copies the file as it was read. Not a
 * {@link YamlFormat}: the declarations are a pack-level file, not a kind.
 */
final class FacetsYaml {

    /** The schema that validates the file, as {@code contracts/packs/file-kinds.yaml} names it. */
    static final String SCHEMA = "facets";

    /** The file's pack-relative path. */
    static final String FILE = "facets.yaml";

    /** The one {@code reserved_by} value: the facet {@code applies_to_languages} already carries (#712). */
    private static final String RESERVED_FOR_LANGUAGES = "applies_to_languages";

    /** The one {@code schema_version} the {@code facets} schema admits. */
    private static final String SCHEMA_VERSION = "1.0";

    /** A facets file that is not YAML or breaks its schema; the message is the reason for the first breach. */
    static final class Unreadable extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Unreadable(String reason) {
            super(reason);
        }
    }

    /**
     * A pack's facets file, read and checked.
     *
     * @param text the file's text, as read
     * @param document the declarations and extensions it holds
     */
    record Read(String text, FacetsDocument document) {}

    private FacetsYaml() {}

    /**
     * Reads a pack's facets file, when the pack holds one: the one read the compose and the whole-pack load share.
     *
     * @param directory the pack directory
     * @return the file's text and document, or empty when the pack holds no {@code facets.yaml}
     * @throws Unreadable when the file is not UTF-8 text, is not YAML or breaks the {@code facets} schema; the message
     *     completes "the file ..."
     */
    static Optional<Read> readHeld(Path directory) {
        if (!PackFileSet.unlinkedFile(directory, FILE)) {
            return Optional.empty();
        }
        String text = FilesystemPackStore.readText(directory.resolve(FILE))
                .orElseThrow(() -> new Unreadable("is not UTF-8 text"));
        try {
            return Optional.of(new Read(text, read(text)));
        } catch (Unreadable invalid) {
            throw new Unreadable("cannot be read: " + invalid.getMessage());
        }
    }

    /**
     * Reads a facets file's text.
     *
     * @param text the file's text
     * @return the declarations and extensions it holds
     * @throws Unreadable when the text is not YAML or breaks the {@code facets} schema
     */
    static FacetsDocument read(String text) {
        ParsedYaml parsed = ParsedYaml.parse(text, FILE);
        if (parsed.failure() != null) {
            throw unreadable(new FileRead.Unreadable<>(FILE, parsed.failure(), List.of()));
        }
        Object document = parsed.document();
        List<SchemaViolation> violations = PackSchemas.bundled().validate(SCHEMA, FILE, document);
        if (!violations.isEmpty()) {
            throw unreadable(new FileRead.Unreadable<>(FILE, null, violations));
        }
        if (!(document instanceof Map<?, ?> root)) {
            throw new IllegalStateException("a facets file passed the schema but is no mapping");
        }
        List<FacetDeclaration> facets = new ArrayList<>();
        for (Map<?, ?> facet : maps(root.get("facets"))) {
            facets.add(new FacetDeclaration(
                    string(facet, "id"),
                    string(facet, "title"),
                    string(facet, "description"),
                    FacetUse.fromToken(string(facet, "use")).orElseThrow(),
                    FacetCardinality.fromToken(string(facet, "cardinality")).orElseThrow(),
                    values(facet),
                    RESERVED_FOR_LANGUAGES.equals(facet.get("reserved_by"))));
        }
        List<FacetExtension> extensions = new ArrayList<>();
        for (Map<?, ?> extension : maps(root.get("extends"))) {
            extensions.add(new FacetExtension(FacetReference.parse(string(extension, "facet")), values(extension)));
        }
        return new FacetsDocument(facets, extensions);
    }

    /**
     * The text of a facets file that holds {@code document}: {@code schema_version}, then {@code facets} and
     * {@code extends} in authored order, each omitted when empty. {@link #read} of the text is the document again.
     *
     * @param document the declarations and extensions
     * @return the file's text
     */
    static String write(FacetsDocument document) {
        YamlDumpEmitter out = new YamlDumpEmitter().scalar("schema_version", SCHEMA_VERSION);
        out.mappings("facets", document.facets().stream().map(FacetsYaml::facet).toList());
        out.mappings(
                "extends",
                document.extensions().stream().map(FacetsYaml::extension).toList());
        return out.dump();
    }

    private static Map<String, Object> facet(FacetDeclaration facet) {
        Map<String, Object> out = YamlDumpEmitter.mapping();
        out.put("id", facet.id());
        out.put("title", facet.title());
        out.put("description", facet.description());
        out.put("use", facet.use().token());
        out.put("cardinality", facet.cardinality().token());
        if (facet.reservedForLanguages()) {
            out.put("reserved_by", RESERVED_FOR_LANGUAGES);
        }
        out.put("values", facet.values().stream().map(FacetsYaml::value).toList());
        return out;
    }

    private static Map<String, Object> extension(FacetExtension extension) {
        Map<String, Object> out = YamlDumpEmitter.mapping();
        out.put("facet", extension.facet().written());
        out.put("values", extension.values().stream().map(FacetsYaml::value).toList());
        return out;
    }

    private static Map<String, Object> value(FacetValue value) {
        Map<String, Object> out = YamlDumpEmitter.mapping();
        out.put("id", value.id());
        out.put("title", value.title());
        YamlDumpEmitter.scalarInto(out, "description", value.description());
        return out;
    }

    private static List<FacetValue> values(Map<?, ?> owner) {
        return maps(owner.get("values")).stream()
                .map(value -> new FacetValue(
                        string(value, "id"),
                        string(value, "title"),
                        Optional.ofNullable(value.get("description")).map(String::valueOf)))
                .toList();
    }

    private static List<Map<?, ?>> maps(@Nullable Object raw) {
        List<Map<?, ?>> out = new ArrayList<>();
        if (raw instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> map) {
                    out.add(map);
                }
            }
        }
        return out;
    }

    private static String string(Map<?, ?> owner, String key) {
        return String.valueOf(owner.get(key));
    }

    private static Unreadable unreadable(FileRead.Unreadable<?> bad) {
        return new Unreadable(FilesystemPackStore.violationsOf(bad).stream()
                .map(PackElementViolation::reason)
                .collect(Collectors.joining("; ")));
    }
}
