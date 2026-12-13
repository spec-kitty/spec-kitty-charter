package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class OperationScopesTest {

    private final OperationScopes scopes = new OperationScopes("/api/v1");

    @ParameterizedTest
    @CsvSource({
        "GET, /api/v1/",
        "GET, /api/v1/info",
        "GET, /api/v1/openapi.yaml",
        "HEAD, /api/v1/info",
        "OPTIONS, /api/v1/"
    })
    void theOperationsThatSayWhatTheServiceIsNeedNoScope(String method, String uri) {
        assertThat(scopes.required(method, uri, "")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /api/v1/offering, offering:read",
        "GET, /api/v1/offering/kinds, offering:read",
        "GET, /api/v1/packs/qa/artifacts/directive/D1/references, offering:read",
        "OPTIONS, /api/v1/packs/qa, offering:read",
        "POST, /api/v1/packs, offering:publish",
        "PUT, /api/v1/packs/qa, offering:publish",
        "DELETE, /api/v1/packs/qa, offering:publish",
        "PUT, /api/v1/packs/qa/relationships, offering:publish",
        "POST, /api/v1/packs/qa/artifacts/directive, offering:publish",
        "GET, /api/v1/pack-registrations/01ARWG13C000000000000000RG, offering:publish",
        "GET, /api/v1/activations/a1, activation:read",
        "GET, /api/v1/activations/a1/presets/strict, activation:read",
        "POST, /api/v1/activations, activation:compose",
        "PUT, /api/v1/activations/a1, activation:compose",
        "DELETE, /api/v1/activations/a1, activation:compose",
        "PUT, /api/v1/activations/a1/selections/directive/D1, activation:modify",
        "DELETE, /api/v1/activations/a1/selections/directive/D1, activation:compose",
        "PUT, /api/v1/activations/a1/exclusions/directive/D1, activation:compose",
        "DELETE, /api/v1/activations/a1/exclusions/directive/D1, activation:compose",
        "POST, /api/v1/activations/a1/selections/directive/D1, activation:compose",
        "PUT, /api/v1/activations/a1/presets/strict, activation:modify",
        "PATCH, /api/v1/activations/a1/packs, activation:compose"
    })
    void eachFamilyOfOperationsNeedsItsScope(String method, String uri, String scope) {
        assertThat(scopes.required(method, uri, ""))
                .containsExactly(AccessScope.named(scope).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({
        "PUT, /api/v1/%70acks/qa, offering:publish",
        "PUT, /api/v1/packs;x=1/qa, offering:publish",
        "PUT, /api/v1/activations/a1/%73elections/directive/D1, activation:modify",
        "DELETE, /api/v1/activations/a1/%73elections/directive/D1, activation:compose",
        "PUT, /api/v1/activations/a1/presets;v=1/strict, activation:modify",
        "GET, /api/v1/%61ctivations/a1, activation:read"
    })
    void anEncodedSpellingOfASegmentIsTheSegment(String method, String uri, String scope) {
        assertThat(scopes.required(method, uri, ""))
                .containsExactly(AccessScope.named(scope).orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/no-such-path",
                "/api/v1/packs/../activations/a1",
                "/api/v1/./packs",
                "/api/v1//packs",
                "/api/v1/packs/",
                "/api/v1/%zzpacks",
                "/api/v1/%\u06670acks/qa",
                "/api/v1/PACKS/qa",
                "/actuator/health",
                "/error",
                "/api/v10/packs"
            })
    void anythingThatIsNoOperationOfTheContractNeedsEveryScope(String uri) {
        assertThat(scopes.required("GET", uri, "")).isEqualTo(EnumSet.allOf(AccessScope.class));
    }

    @ParameterizedTest
    @CsvSource({"GET", "HEAD", "OPTIONS"})
    void theBasePathWithoutItsSlashIsAsOpenAsTheRootSoTheRedirectIsAnswered(String method) {
        assertThat(scopes.required(method, "/api/v1", "")).isEmpty();
        assertThat(scopes.required(method, "/ctx/api/v1", "/ctx")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void aWriteToTheBasePathWithoutItsSlashNeedsEveryScope(String method) {
        assertThat(scopes.required(method, "/api/v1", "")).isEqualTo(EnumSet.allOf(AccessScope.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void aWriteOfAnOperationThatOnlyReadsNeedsEveryScope(String method) {
        assertThat(scopes.required(method, "/api/v1/info", "")).isEqualTo(EnumSet.allOf(AccessScope.class));
    }

    @ParameterizedTest
    @CsvSource({"/ctx/api/v1/packs/qa, /ctx", "/api/v1/packs/qa, ''"})
    void theContextPathIsNotPartOfThePath(String uri, String contextPath) {
        Set<AccessScope> required = scopes.required("PUT", uri, contextPath);
        assertThat(required).containsExactly(AccessScope.OFFERING_PUBLISH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/", "/api/v1"})
    void aBasePathWithATrailingSlashIsTheSameBasePath(String basePath) {
        assertThat(new OperationScopes(basePath).required("GET", "/api/v1/offering", ""))
                .containsExactly(AccessScope.OFFERING_READ);
    }
}
