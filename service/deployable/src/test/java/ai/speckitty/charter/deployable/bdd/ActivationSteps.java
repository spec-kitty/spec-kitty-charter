package ai.speckitty.charter.deployable.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ActivationRepository;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The step vocabulary of the activation register, its closure read and its per-artifact writes
 * (activation-register.feature, activation-selections.feature, ADR-0020 D3-D6, ADR-0059 D4-D5): storing an activation as
 * a precondition, the conditional requests a register answers, a write conditional on the stored {@code ETag}, and the
 * assertions on a list's size or ids, on a missing member and on an {@code ETag}. The stored-file steps of
 * activation-kind-model.feature reach the register's bytes past the API: a document is seeded as the store keeps it (a
 * {@code schemaVersion: 1} one included), and the bytes are remembered and compared, so a read is seen to write nothing
 * and a write to store version 2. Every scenario shares one Spring context, so the in-memory register is emptied before
 * each one.
 */
public class ActivationSteps {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String JSON_TYPE = "application/json";
    private static final String PROJECT = "/activations/project";

    private final ScenarioHttp http;
    private final ActivationRepository repository;
    private @Nullable String storedETag;
    private byte @Nullable [] rememberedFile;

    /**
     * The steps over the scenario's HTTP seam and the service's activation register.
     *
     * @param http the scenario's HTTP seam
     * @param repository the register the service stores activations in
     */
    public ActivationSteps(ScenarioHttp http, ActivationRepository repository) {
        this.http = http;
        this.repository = repository;
    }

    /**
     * No activation leaks from one scenario into the next: the suite's register is the in-memory one
     * {@code CucumberSpringConfiguration} makes primary.
     */
    @Before
    public void emptyRegister() {
        if (repository instanceof InMemoryActivationRepository inMemory) {
            inMemory.clear();
        }
    }

    /**
     * The {@code ETag} the last stored activation was stored with, which is its revision, quoted.
     *
     * @return the quoted tag
     */
    public String storedETag() {
        return stored();
    }

    @Given("the project activates the pack(s) {string}")
    public void projectActivates(String packIds) throws Exception {
        String packs = Arrays.stream(packIds.split(","))
                .map(String::strip)
                .map(id -> "{\"packId\":\"" + id + "\"}")
                .collect(Collectors.joining(","));
        store(PROJECT, "{\"schemaVersion\":2,\"packs\":[" + packs + "]}");
    }

    @Given("the activation {string} holds:")
    public void activationHolds(String activationId, String body) throws Exception {
        store("/activations/" + activationId, body);
    }

    /** Holds the bytes as the store keeps them, bypassing the API, so a version 1 document can be seeded. */
    @Given("the stored file of the activation {string} holds:")
    public void storedFileHolds(String activationId, String bytes) {
        register().putStoredBytes(new ActivationId(activationId), bytes.getBytes(StandardCharsets.UTF_8));
    }

    @When("I remember the stored file of the activation {string}")
    public void rememberStoredFile(String activationId) {
        rememberedFile = storedFile(activationId);
    }

    @Then("the stored file of the activation {string} is the remembered one")
    public void storedFileIsRemembered(String activationId) {
        assertThat(new String(storedFile(activationId), StandardCharsets.UTF_8))
                .isEqualTo(new String(remembered(), StandardCharsets.UTF_8));
    }

    @Then("the stored file of the activation {string} differs from the remembered one")
    public void storedFileDiffers(String activationId) {
        assertThat(new String(storedFile(activationId), StandardCharsets.UTF_8))
                .isNotEqualTo(new String(remembered(), StandardCharsets.UTF_8));
    }

    @Then("the stored file of the activation {string} has the field {string} equal to {int}")
    public void storedFileField(String activationId, String pointer, int value) {
        JsonNode field = JSON.readTree(storedFile(activationId)).at(pointer);
        assertThat(field.isInt()).as("%s is an integer", pointer).isTrue();
        assertThat(field.asInt()).isEqualTo(value);
    }

    /** A substring of a string field, such as the replacement a violation's detail names. */
    @Then("the field at {string} contains {string}")
    public void fieldContains(String pointer, String text) throws Exception {
        JsonNode field = JSON.readTree(http.body()).at(pointer);
        assertThat(field.isString())
                .as("%s is a string: %s", pointer, http.body())
                .isTrue();
        assertThat(field.asString()).contains(text);
    }

    @When("I GET {string} with If-None-Match the stored ETag")
    public void getIfNoneMatchStored(String path) throws Exception {
        if (storedETag == null) {
            throw new IllegalStateException("no activation has been stored yet");
        }
        http.perform("GET", path, Map.of(HttpHeaders.IF_NONE_MATCH, storedETag), null);
    }

    @When("I PUT {string} with the header {string}: {string} and the body:")
    public void putWithHeader(String path, String name, String value, String body) throws Exception {
        http.perform("PUT", path, Map.of(HttpHeaders.CONTENT_TYPE, JSON_TYPE, name, value), body);
    }

    @When("I PUT {string} with the headers {string}: {string} and {string}: {string} and the body:")
    public void putWithHeaders(
            String path, String first, String firstValue, String second, String secondValue, String body)
            throws Exception {
        http.perform(
                "PUT", path, Map.of(HttpHeaders.CONTENT_TYPE, JSON_TYPE, first, firstValue, second, secondValue), body);
    }

    @When("I PUT {string} with the stored ETag and the body:")
    public void putWithStoredETag(String path, String body) throws Exception {
        http.perform("PUT", path, Map.of(HttpHeaders.CONTENT_TYPE, JSON_TYPE, HttpHeaders.IF_MATCH, stored()), body);
    }

    @When("I DELETE {string} with the stored ETag")
    public void deleteWithStoredETag(String path) throws Exception {
        http.perform("DELETE", path, Map.of(HttpHeaders.IF_MATCH, stored()), null);
    }

    @Then("the response header {string} is the stored ETag")
    public void headerIsStoredETag(String name) {
        assertThat(http.response().getHeader(name)).isEqualTo(stored());
    }

    @Then("the response header {string} differs from the stored ETag")
    public void headerDiffersFromStoredETag(String name) {
        assertThat(http.response().getHeader(name)).isNotNull().isNotEqualTo(stored());
    }

    /**
     * The ids a list holds, in order: a string item as it is, and an {@code ArtifactReference}-shaped item (or one with
     * a {@code kind} and an {@code artifactId}, such as a skipped entry) as {@code kind:artifactId}.
     */
    @Then("the field at {string} holds exactly the ids:")
    public void holdsIds(String pointer, String ids) throws Exception {
        JsonNode list = JSON.readTree(http.body()).at(pointer);
        assertThat(list.isArray())
                .as("%s is an array: %s", pointer, http.body())
                .isTrue();
        List<String> held = new ArrayList<>();
        for (JsonNode item : list) {
            held.add(
                    item.isString()
                            ? item.asString()
                            : item.path("kind").asString() + ":"
                                    + item.path(item.has("id") ? "id" : "artifactId")
                                            .asString());
        }
        assertThat(held)
                .as("the ids of %s", pointer)
                .isEqualTo(ids.lines().map(String::strip).toList());
    }

    /**
     * The entries of an {@code applied} list, in order, each as {@code <change> <kind>:<artifactId>} (J3).
     */
    @Then("the field at {string} holds exactly the changes:")
    public void holdsChanges(String pointer, String changes) throws Exception {
        JsonNode list = JSON.readTree(http.body()).at(pointer);
        assertThat(list.isArray())
                .as("%s is an array: %s", pointer, http.body())
                .isTrue();
        List<String> held = new ArrayList<>();
        for (JsonNode item : list) {
            held.add(item.path("change").asString() + " " + item.path("kind").asString() + ":"
                    + item.path("artifactId").asString());
        }
        assertThat(held)
                .as("the changes of %s", pointer)
                .isEqualTo(changes.lines().map(String::strip).toList());
    }

    @Then("the response body has no field at {string}")
    public void noField(String pointer) throws Exception {
        assertThat(JSON.readTree(http.body()).at(pointer).isMissingNode())
                .as("%s is absent: %s", pointer, http.body())
                .isTrue();
    }

    @Then("the answer holds exactly {int} packs")
    public void holdsPacks(int count) throws Exception {
        itemCount("/packs", count);
    }

    @Then("the field at {string} holds exactly {int} item(s)")
    public void itemCount(String pointer, int count) throws Exception {
        JsonNode list = JSON.readTree(http.body()).at(pointer);
        assertThat(list.isArray())
                .as("%s is an array: %s", pointer, http.body())
                .isTrue();
        assertThat(list.size()).as("the items of %s", pointer).isEqualTo(count);
    }

    @Then("the response header {string} is the quoted field {string}")
    public void headerQuotesField(String name, String pointer) throws Exception {
        JsonNode field = JSON.readTree(http.body()).at(pointer);
        assertThat(field.isString())
                .as("%s is a string: %s", pointer, http.body())
                .isTrue();
        assertThat(http.response().getHeader(name)).isEqualTo("\"" + field.asString() + "\"");
    }

    private InMemoryActivationRepository register() {
        if (repository instanceof InMemoryActivationRepository inMemory) {
            return inMemory;
        }
        throw new IllegalStateException("the scenarios store activations in memory, not in " + repository);
    }

    private byte[] storedFile(String activationId) {
        return register()
                .storedBytes(new ActivationId(activationId))
                .orElseThrow(() -> new AssertionError("no file is stored for the activation " + activationId));
    }

    private byte[] remembered() {
        if (rememberedFile == null) {
            throw new IllegalStateException("no stored file has been remembered yet");
        }
        return rememberedFile;
    }

    private String stored() {
        if (storedETag == null) {
            throw new IllegalStateException("no activation has been stored yet");
        }
        return storedETag;
    }

    /** Stores a document with a plain PUT, which must create it, and keeps the ETag it was stored with. */
    private void store(String path, String body) throws Exception {
        http.perform("PUT", path, Map.of(HttpHeaders.CONTENT_TYPE, JSON_TYPE), body);
        assertThat(http.response().getStatus())
                .as("PUT %s creates the activation: %s", path, http.body())
                .isEqualTo(HttpStatus.CREATED.value());
        storedETag = http.response().getHeader(HttpHeaders.ETAG);
    }
}
