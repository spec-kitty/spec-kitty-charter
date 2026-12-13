package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.packs.infra.api.AccessScope;
import ai.speckitty.charter.packs.infra.api.OperationScopes;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

/**
 * The guard and the contract agree on every operation's scope (ADR-0087): each operation declares exactly one security
 * requirement, on {@code charterToken}, with no scope or one, and the scope the guard requires for the operation's
 * method and a path of its template is that scope. A new operation without a requirement, or one the guard would judge
 * otherwise, fails here.
 */
class OperationScopesContractTest {

    private static final String CONTRACT = "contract/charter/";
    private static final List<String> METHODS = List.of("get", "put", "post", "delete", "patch");
    private static final String SCHEME = "charterToken";

    private final OperationScopes scopes = new OperationScopes("/api/v1");

    @Test
    void everyOperationDeclaresOneRequirementAndTheGuardRequiresItsScope() {
        Map<?, ?> paths = (Map<?, ?>) load(text(CONTRACT + "openapi.yaml")).get("paths");
        Map<String, String> mismatches = new TreeMap<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (Map.Entry<?, ?> path : paths.entrySet()) {
            String file = String.valueOf(((Map<?, ?>) path.getValue()).get("$ref"));
            Map<?, ?> item = load(text(CONTRACT + file));
            for (String method : METHODS) {
                if (item.get(method) instanceof Map<?, ?> operation) {
                    String declared = declaredScope(operation);
                    String required = guardScope(method, String.valueOf(path.getKey()));
                    counts.merge(declared, 1, Integer::sum);
                    if (!declared.equals(required)) {
                        mismatches.put(
                                String.valueOf(operation.get("operationId")),
                                "declares " + declared + ", the guard requires " + required);
                    }
                }
            }
        }

        assertThat(mismatches).isEmpty();
        assertThat(counts)
                .as("the scope matrix of ADR-0087")
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        "(any valid token)", 3,
                        "offering:read", 23,
                        "offering:publish", 15,
                        "activation:read", 31,
                        "activation:compose", 3,
                        "activation:modify", 5));
    }

    /** The scope of the operation's one requirement; fails the test when it has another shape. */
    private static String declaredScope(Map<?, ?> operation) {
        Object operationId = operation.get("operationId");
        assertThat(operation.get("security"))
                .as(operationId + " declares its security")
                .isInstanceOf(List.class);
        List<?> security = (List<?>) operation.get("security");
        assertThat(security)
                .as(operationId + " declares exactly one requirement")
                .hasSize(1);
        Map<?, ?> requirement = (Map<?, ?>) security.getFirst();
        assertThat(requirement.keySet().stream().map(String::valueOf).toList())
                .as(operationId + " names the one scheme")
                .containsExactly(SCHEME);
        List<?> names = (List<?>) requirement.get(SCHEME);
        assertThat(names).as(operationId + " names at most one scope").hasSizeLessThanOrEqualTo(1);
        return names.isEmpty() ? "(any valid token)" : String.valueOf(names.getFirst());
    }

    /** The scope the guard requires for the method and the template with each parameter filled with a value. */
    private String guardScope(String method, String template) {
        String path = template.replaceAll("\\{[^}]+}", "x");
        Set<AccessScope> required = scopes.required(method.toUpperCase(Locale.ROOT), "/api/v1" + path, "");
        if (required.isEmpty()) {
            return "(any valid token)";
        }
        return required.size() == 1
                ? required.iterator().next().wire()
                : required.stream().map(AccessScope::wire).collect(Collectors.joining(" "));
    }

    private static Map<?, ?> load(String yaml) {
        return (Map<?, ?>) new Load(LoadSettings.builder().build()).loadFromString(yaml);
    }

    private static String text(String resource) {
        try (InputStream in = OperationScopesContractTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new AssertionError(resource + " is not on the test classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The one scope a body adds (ADR-0087 amendment of 2026-12-13): {@code applyActivationPreset} declares
     * {@code activation:modify}, and its description and its body's {@code replace} name the {@code activation:compose} a
     * replacing preset also needs, which the controller judges.
     */
    @Test
    void theReplacingPresetDeclaresTheScopeItsBodyAdds() {
        Map<?, ?> item = load(text(CONTRACT + "paths/activations_activationId_presets_presetId.yaml"));
        Map<?, ?> put = (Map<?, ?>) item.get("put");
        Map<?, ?> body = load(text(CONTRACT + "schemas/PresetApplication.yaml"));
        Map<?, ?> replace = (Map<?, ?>) ((Map<?, ?>) body.get("properties")).get("replace");

        assertThat(declaredScope(put)).isEqualTo("activation:modify");
        assertThat(String.valueOf(put.get("description"))).contains("replace true also needs activation:compose");
        assertThat(String.valueOf(replace.get("description"))).contains("activation:compose");
    }

    @Test
    void theTokenSchemeIsAPlainBearerScheme() {
        Map<?, ?> root = load(text(CONTRACT + "openapi.yaml"));
        Map<?, ?> schemes = (Map<?, ?>) ((Map<?, ?>) root.get("components")).get("securitySchemes");
        assertThat(schemes.keySet().stream().map(String::valueOf).toList()).containsExactly(SCHEME);
        Map<?, ?> scheme = (Map<?, ?>) schemes.get(SCHEME);
        assertThat(scheme.get("type")).isEqualTo("http");
        assertThat(scheme.get("scheme")).isEqualTo("bearer");
        List<Object> rootSecurity = new ArrayList<>((List<?>) root.get("security"));
        assertThat(rootSecurity).containsExactly(Map.of(SCHEME, List.of()));
    }
}
