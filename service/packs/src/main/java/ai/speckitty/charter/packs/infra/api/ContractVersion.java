package ai.speckitty.charter.packs.infra.api;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.Properties;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The versions of the two contracts this service was built against: the {@code info.version} of the charter contract,
 * which names the operations it serves, and the version of the packs contract, which names the pack shapes it reads.
 * The build writes them from {@code contracts/charter/openapi.yaml} and the released packs contract the commit bundles
 * (the top heading of {@code contracts/packs/CHANGELOG.md}, or while it is a {@code -SNAPSHOT} the newest packs release
 * whose files are unchanged, as the service release gate names it) into the resource
 * {@code contract-version.properties} beside this class.
 */
final class ContractVersion {

    private static final Properties PROPERTIES = load();
    private static final String VALUE = read("version");
    private static final String PACKS = read("packs");
    private static final String SCHEMA_PREFIX = "schema.";
    private static final SortedMap<String, String> PACK_SCHEMAS = packSchemasOf(PROPERTIES);

    private ContractVersion() {}

    /**
     * The contract version.
     *
     * @return the contract's {@code info.version}, for example {@code 0.1.0}
     */
    static String value() {
        return VALUE;
    }

    /**
     * The packs contract version.
     *
     * @return the released packs contract the build resolved, for example {@code 0.1.0}; a {@code -SNAPSHOT} only for a
     *     development build whose packs contract changed since its last release
     */
    static String packs() {
        return PACKS;
    }

    /**
     * The {@code schema_version} each pack schema of the bundled packs contract pins, by schema name.
     *
     * @return the schema names (the file names under {@code contracts/packs/schemas} without {@code .schema.json}) and
     *     the version each pins, sorted by name; a schema that pins none is absent
     */
    static SortedMap<String, String> packSchemas() {
        return PACK_SCHEMAS;
    }

    private static SortedMap<String, String> packSchemasOf(Properties properties) {
        SortedMap<String, String> schemas = new TreeMap<>();
        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith(SCHEMA_PREFIX)) {
                schemas.put(key.substring(SCHEMA_PREFIX.length()), properties.getProperty(key));
            }
        }
        if (schemas.isEmpty()) {
            throw new IllegalStateException("contract-version.properties names no pack schema version");
        }
        return Collections.unmodifiableSortedMap(schemas);
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = ContractVersion.class.getResourceAsStream("contract-version.properties")) {
            if (in == null) {
                throw new IllegalStateException("contract-version.properties is missing from the build");
            }
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }

    private static String read(String key) {
        String value = PROPERTIES.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("contract-version.properties has no " + key);
        }
        return value;
    }
}
