package ai.speckitty.charter.deployable.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackLevel;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.util.UriUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The step vocabulary of contracts/charter/scenarios/README.md. After every scenario that called an operation,
 * the response is checked against the schema the contract declares for it.
 */
public class CharterSteps {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final ContractConformance CONTRACT = new ContractConformance();
    private static final LinkChecks LINK_CHECKS = new LinkChecks(CONTRACT, RelationTable.keys());
    private static final int MAX_PAGES = 100;
    private static final String FINGERPRINT = "Charter-Source-Fingerprint";

    /**
     * The list of activations, the activation document read and its closure read carry no fingerprint, and the hook
     * checks that they carry none: the list and the document read depend only on the stored documents (ADR-0059 D5,
     * #723), and the closure read reports a change
     * through its {@code ETag}, over the revision and the closure's digest. The registration status is read from the
     * registration jobs, not from a pack file, so it carries none (decision DM-01M6TV6VDNHNCVWRHHC74WATV0).
     */
    private static final Pattern UNFINGERPRINTED =
            Pattern.compile("/activations(/[^/]+(/packs)?)?|/pack-registrations/[^/]+|/offering/kinds");

    private static final MediaType MARKDOWN = new MediaType("text", "markdown");
    /**
     * An asset's payload read, in a pack or under an activation: a verified read whatever its media type, which carries
     * the source fingerprint as the pack's payload does.
     */
    private static final Pattern PAYLOAD = Pattern.compile("/(packs|activations)/[^/]+/artifacts/asset/[^/]+/payload");
    /**
     * The Contextive read of an activation (ADR-0076 decision 6): a verified read whose body is YAML, which carries the
     * source fingerprint as the JSON vocabulary reads do. {@code /openapi.yaml}, the other YAML answer, reads no pack.
     */
    private static final Pattern CONTEXTIVE = Pattern.compile("/activations/[^/]+/vocabulary/contextive");

    private static final String BODY = "#body";
    private static final String ITEMS_WITHOUT_LINKS = "#items-without-links";
    private static final String HEADER = "#header:";
    private static final String SHA256 = "sha256:[0-9a-f]{64}";
    private static final String BASE = "/api/v1";
    private static final String LINKS = "_links";
    private static final Pattern EXPRESSION = Pattern.compile("\\{(\\??)([^}]*)}");

    private final ScenarioHttp http;
    private final ScenarioPacks packs;
    private final Map<String, String> remembered = new HashMap<>();
    private @Nullable String expandedHref;
    private String expandedMethod = "GET";

    public CharterSteps(ScenarioHttp http, ScenarioPacks packs) {
        this.http = http;
        this.packs = packs;
    }

    /**
     * A value an earlier step remembered ({@code I remember the field ... of the response body}), for the steps of other
     * glue classes that compare against it.
     *
     * @param key the field name that was remembered
     * @return the remembered text; {@code null} when nothing was
     */
    public @Nullable String remembered(String key) {
        return remembered.get(key);
    }

    /**
     * The header an earlier step remembered ({@code I remember the header ...}), for the steps of other glue classes that
     * send it back.
     *
     * @param name the header's name
     * @return the remembered value; {@code null} when nothing was remembered
     */
    public @Nullable String rememberedHeader(String name) {
        return remembered.get(HEADER + name);
    }

    @Before
    public void freshPacks() {
        packs.reset();
    }

    @Given("the {word} pack {string} with the file {string}:")
    public void packFile(String level, String pack, String path, String content) {
        packs.addFile(PackLevel.fromToken(level).orElseThrow(), pack, path, content);
    }

    /**
     * Configures one of charter's example packs (ADR-0070) under its own name and at its own level, every file as it is
     * held (effective-step-prompt.feature, SC-001).
     *
     * @param name {@code built-in}, {@code org-base} or {@code project}
     */
    @Given("the example pack {string} of the charter")
    public void examplePack(String name) {
        packs.addExamplePack(name);
    }

    @After
    public void deletePacks() {
        packs.delete();
    }

    /** Every exchange of the scenario, not only the last, is checked against the schema the contract declares. */
    @After
    public void conformsToTheContract() throws Exception {
        for (ScenarioHttp.Exchange exchange : http.exchanges()) {
            MockHttpServletResponse response = exchange.result().getResponse();
            String body = response.getContentAsString();
            assertThat(CONTRACT.violations(
                            exchange.method(),
                            exchange.path(),
                            response.getStatus(),
                            response.getContentType(),
                            json(body)))
                    .as(
                            "contract conformance of %s %s: %s",
                            exchange.method().toUpperCase(Locale.ROOT), exchange.path(), body)
                    .isEmpty();
        }
    }

    /**
     * Every exchange of the scenario, success or not, is recorded with the scenario for the switch gate that runs after
     * the last scenario ({@link SwitchGate}, ADR-0059 D1), with whether a step asserted its status. It runs apart from
     * the checks of the exchanges, so a failing check never leaves an exchange unrecorded.
     *
     * @param scenario the scenario that made the exchanges
     */
    @After
    public void everyExchangeIsRecordedForTheSwitchGate(Scenario scenario) {
        List<ScenarioHttp.Exchange> exchanges = http.exchanges();
        for (int index = 0; index < exchanges.size(); index++) {
            ScenarioHttp.Exchange exchange = exchanges.get(index);
            SwitchGate.record(
                    CONTRACT,
                    new SwitchGate.Exchange(
                            exchange.method(),
                            exchange.path(),
                            exchange.result().getResponse().getStatus()),
                    http.statusAsserted(index),
                    scenario.getUri().toString(),
                    scenario.getLine());
        }
    }

    /**
     * Every success answer with a JSON body is linked as {@link LinkChecks} requires: its {@code self}, every link
     * resolving to an operation of the contract, a 201's {@code Location} and every relation key (R-20).
     */
    @After
    public void everySuccessAnswerIsLinked() throws Exception {
        for (ScenarioHttp.Exchange exchange : http.exchanges()) {
            MockHttpServletResponse response = exchange.result().getResponse();
            JsonNode body = json(response.getContentAsString());
            if (!isSuccess(response) || body == null || !isJson(response.getContentType())) {
                continue;
            }
            LinkChecks.Answer answer = new LinkChecks.Answer(
                    exchange.method(),
                    exchange.path(),
                    exchange.query(),
                    response.getStatus(),
                    response.getHeader(HttpHeaders.LOCATION),
                    body);
            assertThat(LINK_CHECKS.violations(answer))
                    .as("the links of %s %s", exchange.method().toUpperCase(Locale.ROOT), exchange.path())
                    .isEmpty();
        }
    }

    private static boolean isSuccess(MockHttpServletResponse response) {
        return HttpStatus.valueOf(response.getStatus()).is2xxSuccessful();
    }

    private static boolean isJson(@Nullable String type) {
        return type != null && MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(type));
    }

    /**
     * The hook's own fingerprint rule, independent of the contract's declarations (R-08 revised): a verified read, a
     * {@code GET} answered 200 with a JSON body on any path but the root {@code /}, carries exactly one
     * {@code Charter-Source-Fingerprint}, the digest that read verified: for {@code /info} the {@code sourceFingerprint}
     * of its own body, for another read the one {@code /info} gave right after it (the inputs had not changed). Every
     * other {@code GET} answer carries none: a refusal, the root, which reads no pack file, {@code /openapi.yaml},
     * whose body is YAML, and the list of activations, the activation document and closure reads and the kind taxonomy,
     * which read no pack file
     * ({@link #UNFINGERPRINTED}). A write (a POST or PUT) is exempt: it reports the pack's post-write revision as an
     * {@code ETag}, not a read's source fingerprint (ADR-0026), so the fingerprint header is simply not part of a
     * write's answer and is neither required nor forbidden on it.
     */
    @After
    public void fingerprintHeaderIsTheVerifiedDigest() throws Exception {
        for (ScenarioHttp.Exchange exchange : http.exchanges()) {
            if (!exchange.method().equalsIgnoreCase("GET")) {
                continue;
            }
            MockHttpServletResponse response = exchange.result().getResponse();
            List<String> values = response.getHeaders(FINGERPRINT);
            String what = exchange.method().toUpperCase(Locale.ROOT) + " " + exchange.path();
            if (!isVerifiedRead(exchange.path(), response)) {
                assertThat(values)
                        .as(
                                "%s answered %d, not a verified read, and must carry no fingerprint",
                                what, response.getStatus())
                        .isEmpty();
                continue;
            }
            assertThat(values)
                    .as("%s must carry exactly one %s", what, FINGERPRINT)
                    .hasSize(1);
            String expected = exchange.path().equals("/info")
                    ? JSON.readTree(response.getContentAsString())
                            .path("sourceFingerprint")
                            .asString()
                    : exchange.infoFingerprint();
            assertThat(values.getFirst())
                    .as("the fingerprint header of %s", what)
                    .matches(SHA256)
                    .isEqualTo(expected);
        }
    }

    /**
     * A {@code GET} answer of a verified read: 200, a JSON body (or the Markdown form of the document read, an asset's
     * payload, whatever its type, or the Contextive YAML), and any path but the root and the three activation reads that
     * send no fingerprint ({@link #UNFINGERPRINTED}).
     */
    private static boolean isVerifiedRead(String path, MockHttpServletResponse response) {
        String type = response.getContentType();
        return response.getStatus() == HttpStatus.OK.value()
                && !path.equals("/")
                && !UNFINGERPRINTED.matcher(path).matches()
                && type != null
                && (MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(type))
                        || MARKDOWN.isCompatibleWith(MediaType.parseMediaType(type))
                        || PAYLOAD.matcher(path).matches()
                        || CONTEXTIVE.matcher(path).matches());
    }

    @When("the file {string} of the pack {string} is deleted")
    public void deletePackFile(String path, String pack) {
        packs.deleteFile(pack, path);
    }

    @Then("the pack {string} holds no file {string}")
    public void packHoldsNoFile(String pack, String path) {
        assertThat(packs.holds(pack, path))
                .as("the pack %s holds %s", pack, path)
                .isFalse();
    }

    @Then("the file {string} of the pack {string} contains {string}")
    public void packFileContains(String path, String pack, String text) {
        assertThat(new String(packs.bytesOf(pack, path), StandardCharsets.UTF_8))
                .as("the file %s of the pack %s", path, pack)
                .contains(text);
    }

    @Then("the file {string} of the pack {string} does not contain {string}")
    public void packFileDoesNotContain(String path, String pack, String text) {
        assertThat(new String(packs.bytesOf(pack, path), StandardCharsets.UTF_8))
                .as("the file %s of the pack %s", path, pack)
                .doesNotContain(text);
    }

    @Given("the service fails unexpectedly while it reads the packs")
    public void failUnexpectedly() {
        packs.failUnexpectedly();
    }

    @When("I GET {string}")
    public void get(String path) throws Exception {
        http.get(path);
    }

    @When("I send {word} {string}")
    public void send(String method, String path) throws Exception {
        http.perform(method, path, Map.of(), null);
    }

    @When("I POST {string}")
    public void post(String path) throws Exception {
        http.perform("POST", path, Map.of(), null);
    }

    @When("I POST {string} with the body:")
    public void postWithBody(String path, String body) throws Exception {
        http.perform("POST", path, Map.of(), body);
    }

    @When("I GET {string} accepting {string}")
    public void getAccepting(String path, String accept) throws Exception {
        http.perform("GET", path, Map.of(HttpHeaders.ACCEPT, accept), null);
    }

    /** The same, with the {@code If-None-Match} a remembered header gave (the {@code ETag} of an earlier answer). */
    @When("I GET {string} accepting {string} with If-None-Match the remembered header {string}")
    public void getAcceptingIfNoneMatchRemembered(String path, String accept, String header) throws Exception {
        String held = remembered.get(HEADER + header);
        assertThat(held).as("the header %s was remembered", header).isNotNull();
        http.perform("GET", path, Map.of(HttpHeaders.ACCEPT, accept, HttpHeaders.IF_NONE_MATCH, held), null);
    }

    @Then("the response status is {int}")
    public void status(int status) throws Exception {
        assertThat(http.response().getStatus()).as(http.body()).isEqualTo(status);
        http.statusAsserted();
    }

    @Then("the response body is:")
    public void body(String expected) throws Exception {
        JsonNode actual = JSON.readTree(http.body());
        assertThat(actual).isEqualTo(JSON.readTree(expected));
    }

    /**
     * The body as text, not as JSON: a {@code text/markdown} answer. The doc string leaves off the final newline that
     * "the pack ... with the file" step writes after its own, so the body is the doc string and that newline.
     */
    @Then("the response body is the text:")
    public void bodyIsText(String expected) throws Exception {
        assertThat(http.body()).isEqualTo(expected + "\n");
    }

    @Then("the response body is empty")
    public void bodyIsEmpty() throws Exception {
        assertThat(http.body()).isEmpty();
    }

    @Then("the response body, apart from {string}, is:")
    public void bodyApartFrom(String field, String expected) throws Exception {
        JsonNode actual = JSON.readTree(http.body());
        assertThat(actual.has(field)).as("the body has %s", field).isTrue();
        ObjectNode rest = ((ObjectNode) actual).deepCopy();
        rest.remove(field);
        assertThat(rest).isEqualTo(JSON.readTree(expected));
    }

    @Then("the field {string} of the response body is {string}")
    public void field(String field, String value) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).isEqualTo(value);
    }

    @Then("the field {string} of the response body starts with {string}")
    public void fieldStartsWith(String field, String prefix) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).startsWith(prefix);
    }

    @Then("the field {string} of the response body is a sha256 digest")
    public void digestField(String field) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).matches(SHA256);
    }

    /** Remembers a member of the body, named as it is or, when the name starts with {@code /}, by its JSON pointer. */
    @When("I remember the field {string} of the response body")
    public void remember(String field) throws Exception {
        JsonNode body = JSON.readTree(http.body());
        remembered.put(field, (field.startsWith("/") ? body.at(field) : body.path(field)).asString());
    }

    @Then("the field {string} of the response body is the remembered one")
    public void sameAsRemembered(String field) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).isEqualTo(remembered.get(field));
    }

    @Then("the field {string} of the response body differs from the remembered one")
    public void differsFromRemembered(String field) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).isNotEqualTo(remembered.get(field));
    }

    @Then("the response header {string} is {string}")
    public void header(String name, String value) {
        assertThat(http.response().getHeader(name)).isEqualTo(value);
    }

    @Then("the response header {string} is a sha256 digest")
    public void digestHeader(String name) {
        assertThat(http.response().getHeader(name)).isNotNull().matches(SHA256);
    }

    /** The {@code ETag} of a read whose tag is the digest of its body: the SHA-256 of the bytes served, quoted. */
    @Then("the response header {string} is the quoted sha256 digest of the response body")
    public void digestOfBody(String name) throws Exception {
        byte[] body = http.response().getContentAsByteArray();
        String digest = java.util.HexFormat.of()
                .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(body));
        assertThat(http.response().getHeader(name)).isEqualTo("\"sha256:" + digest + "\"");
    }

    /** The values of one field of every element of an array of the answer, in order, one per line. */
    @Then("the field {string} of the elements of {string} is, in order:")
    public void fieldOfEveryElement(String field, String member, String expected) throws Exception {
        JsonNode elements = JSON.readTree(http.body()).path(member);
        assertThat(elements.isArray())
                .as("%s is an array: %s", member, http.body())
                .isTrue();
        assertThat(elements.valueStream()
                        .map(element -> element.path(field).asString())
                        .toList())
                .as("the %s of every element of %s", field, member)
                .isEqualTo(expected.lines().map(String::strip).toList());
    }

    /** Every element of an array of the answer holds a non-empty array under {@code field}. */
    @Then("every element of {string} has a non-empty {string}")
    public void everyElementHasNonEmpty(String member, String field) throws Exception {
        JsonNode elements = JSON.readTree(http.body()).path(member);
        assertThat(elements.isArray() && !elements.isEmpty())
                .as("the answer has elements in %s: %s", member, http.body())
                .isTrue();
        elements.valueStream()
                .forEach(element -> assertThat(element.path(field).isArray()
                                && !element.path(field).isEmpty())
                        .as("%s of %s is a non-empty array", field, element)
                        .isTrue());
    }

    /**
     * Remembers, for every element of an array of the answer, the named fields (comma-separated), so a later read can
     * be compared with it: the same elements, in the same order, with the same values (journey 13).
     */
    @When("I remember the fields {string} of the elements of {string}")
    public void rememberFieldsOfElements(String fields, String member) throws Exception {
        remembered.put(member + "#" + fields, projection(fields, member));
    }

    @Then("the fields {string} of the elements of {string} are the remembered ones")
    public void fieldsOfElementsAreRemembered(String fields, String member) throws Exception {
        assertThat(projection(fields, member))
                .as("the %s of every element of %s, against the remembered read", fields, member)
                .isEqualTo(remembered.get(member + "#" + fields));
    }

    private String projection(String fields, String member) throws Exception {
        JsonNode elements = JSON.readTree(http.body()).path(member);
        assertThat(elements.isArray() && !elements.isEmpty())
                .as("the answer has elements in %s: %s", member, http.body())
                .isTrue();
        List<String> names = List.of(fields.split(","));
        return elements.valueStream()
                .map(element -> names.stream()
                        .map(name -> name + "=" + element.path(name))
                        .collect(Collectors.joining(" ")))
                .collect(Collectors.joining("\n"));
    }

    @When("I remember the response body")
    public void rememberBody() throws Exception {
        remembered.put(BODY, http.body());
    }

    @Then("the response body is the remembered one")
    public void bodyIsRemembered() throws Exception {
        assertThat(JSON.readTree(http.body())).isEqualTo(JSON.readTree(remembered.get(BODY)));
    }

    @Then("the response body differs from the remembered one")
    public void bodyDiffersFromRemembered() throws Exception {
        assertThat(JSON.readTree(http.body())).isNotEqualTo(JSON.readTree(remembered.get(BODY)));
    }

    /**
     * Remembers the {@code items} of the answer, each without its {@code _links}: the side of a parity between two reads
     * whose items must agree member for member while each links into its own tree. A parity of nothing proves nothing,
     * so the answer must hold items.
     */
    @When("I remember the items of the response body without their links")
    public void rememberItemsWithoutLinks() throws Exception {
        remembered.put(ITEMS_WITHOUT_LINKS, itemsWithoutLinks().toString());
    }

    @Then("the items of the response body, without their links, are the remembered ones")
    public void itemsWithoutLinksAreRemembered() throws Exception {
        String held = remembered.get(ITEMS_WITHOUT_LINKS);
        assertThat(held).as("items were remembered").isNotNull();
        assertThat(itemsWithoutLinks()).isEqualTo(JSON.readTree(held));
    }

    private JsonNode itemsWithoutLinks() throws Exception {
        JsonNode items = JSON.readTree(http.body()).path("items");
        assertThat(items.isArray() && !items.isEmpty())
                .as("the answer has items: %s", http.body())
                .isTrue();
        JsonNode copy = items.deepCopy();
        copy.valueStream().forEach(item -> ((ObjectNode) item).remove("_links"));
        return copy;
    }

    @When("I remember the header {string}")
    public void rememberHeader(String name) {
        remembered.put(HEADER + name, String.valueOf(http.response().getHeader(name)));
    }

    @Then("the response header {string} is the remembered header")
    public void headerIsRememberedHeader(String name) {
        assertThat(http.response().getHeader(name)).isEqualTo(remembered.get(HEADER + name));
    }

    @Then("the response header {string} differs from the remembered header")
    public void headerDiffersFromRememberedHeader(String name) {
        assertThat(http.response().getHeader(name)).isNotEqualTo(remembered.get(HEADER + name));
    }

    @Then("the response header {string} is the remembered {string}")
    public void headerIsRemembered(String name, String field) {
        assertThat(http.response().getHeader(name)).isEqualTo(remembered.get(field));
    }

    @Then("the response has no {string} header")
    public void noHeader(String name) {
        assertThat(http.response().getHeader(name)).isNull();
    }

    @Then("the response header {string} is the contract version")
    public void contractVersionHeader(String name) {
        assertThat(http.response().getHeader(name)).isEqualTo(CONTRACT.version());
    }

    @Then("the field {string} of the response body is the packs contract version")
    public void packsContractVersionField(String field) throws Exception {
        // The released packs contract the build resolved (build-logic's PacksContractRelease), which :deployable's test
        // task passes in.
        assertThat(JSON.readTree(http.body()).path(field).asString())
                .isEqualTo(System.getProperty("charter.packsContract"));
    }

    @Then("the field {string} of the response body is the contract version")
    public void contractVersionField(String field) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).isEqualTo(CONTRACT.version());
    }

    @Then("the problem code is {string}")
    public void problemCode(String code) throws Exception {
        assertThat(http.response().getContentType()).startsWith("application/problem+json");
        assertThat(JSON.readTree(http.body()).path("code").asString()).isEqualTo(code);
    }

    @Then("the field at {string} is {string}")
    public void fieldAt(String pointer, String value) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isString()).as("%s is a string: %s", pointer, field).isTrue();
        assertThat(field.asString()).isEqualTo(value);
    }

    /**
     * The string member is the held file of a configured pack, byte for byte as UTF-8 (effective-step-prompt.feature:
     * the prompt in force served as stored).
     *
     * @param pointer the member's JSON pointer
     * @param path the file's path below the pack directory
     * @param pack the configured name of the pack
     * @throws Exception when the answer is no JSON
     */
    @Then("the field at {string} is the file {string} of the pack {string}")
    public void fieldIsFile(String pointer, String path, String pack) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isString()).as("%s is a string: %s", pointer, field).isTrue();
        assertThat(field.asString()).isEqualTo(new String(packs.fileOf(pack, path), StandardCharsets.UTF_8));
    }

    @Then("the field at {string} is absent")
    public void fieldAbsent(String pointer) throws Exception {
        assertThat(JSON.readTree(http.body()).at(pointer).isMissingNode())
                .as("%s is absent: %s", pointer, http.body())
                .isTrue();
    }

    @Then("the field at {string} is {int}")
    public void numberAt(String pointer, int value) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isIntegralNumber())
                .as("%s is an integer: %s", pointer, field)
                .isTrue();
        assertThat(field.asInt()).isEqualTo(value);
    }

    @Then("^the field at \"([^\"]*)\" is (true|false)$")
    public void booleanAt(String pointer, String value) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isBoolean()).as("%s is a boolean: %s", pointer, field).isTrue();
        assertThat(field.asBoolean()).isEqualTo(Boolean.parseBoolean(value));
    }

    @Then("the field at {string} starts with {string}")
    public void fieldAtStartsWith(String pointer, String prefix) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isString()).as("%s is a string: %s", pointer, field).isTrue();
        assertThat(field.asString()).startsWith(prefix);
    }

    @Then("the field at {string} ends with {string}")
    public void fieldAtEndsWith(String pointer, String suffix) throws Exception {
        JsonNode field = at(pointer);
        assertThat(field.isString()).as("%s is a string: %s", pointer, field).isTrue();
        assertThat(field.asString()).endsWith(suffix);
    }

    /**
     * A created resource's {@code Location} names the resource its answer links as {@code relation}: the path of the
     * header (absolute or not) equals that link's {@code href}.
     */
    @Then("the path of the Location header is the href of the link {string}")
    public void locationIsLink(String relation) throws Exception {
        String location = http.response().getHeader(HttpHeaders.LOCATION);
        assertThat(location)
                .as("the response carries a Location: %s", http.body())
                .isNotNull();
        assertThat(URI.create(location).getRawPath()).isEqualTo(linkOf(JSON.readTree(http.body()), relation));
    }

    @Then("the answer has no link {string}")
    public void noLink(String relation) throws Exception {
        JsonNode links = JSON.readTree(http.body()).path(LINKS);
        assertThat(links.isObject())
                .as("the answer has _links: %s", http.body())
                .isTrue();
        assertThat(links.has(relation))
                .as("the answer has the link %s", relation)
                .isFalse();
    }

    @Then("the problem has no code")
    public void problemWithoutCode() throws Exception {
        assertThat(http.response().getContentType()).startsWith("application/problem+json");
        assertThat(JSON.readTree(http.body()).has("code"))
                .as("the problem has a code: %s", http.body())
                .isFalse();
    }

    @When("I follow the link {string}")
    public void follow(String relation) throws Exception {
        http.get(belowBase(linkOf(JSON.readTree(http.body()), relation)));
    }

    /**
     * Expands the RFC 6570 template of a link of the last answer with the table's values and follows it. The link must
     * say it is templated. A simple expression {@code {name}} is replaced by its percent-encoded value; a form-style
     * query expression {@code {?a,b}} writes {@code ?a=..&b=..} for the names the table gives, and nothing when it gives
     * none of them.
     */
    @When("I follow the templated link {string} with:")
    public void followTemplated(String relation, DataTable values) throws Exception {
        JsonNode link = JSON.readTree(http.body()).path(LINKS).path(relation);
        assertThat(link.path("templated").asBoolean(false))
                .as("the link %s is templated: %s", relation, link)
                .isTrue();
        http.get(belowBase(expand(linkOf(JSON.readTree(http.body()), relation), values.asMap())));
    }

    /** Follows the templated link {@code relation} of the element at {@code index} of the array {@code member}. */
    @When("I follow the templated link {string} of the element {int} of {string} with:")
    public void followElementTemplated(String relation, int index, String member, DataTable values) throws Exception {
        JsonNode element = JSON.readTree(http.body()).path(member).path(index);
        assertThat(element.path(LINKS).path(relation).path("templated").asBoolean(false))
                .as("the link %s of element %d of %s is templated: %s", relation, index, member, element)
                .isTrue();
        http.get(belowBase(expand(linkOf(element, relation), values.asMap())));
    }

    /**
     * Follows a link of the last answer with the method the link declares ({@code GET} when it declares none), sending
     * the JSON doc string: a create a client reaches from the root, such as {@code activations}.
     */
    @When("I follow the link {string} with its method and the body:")
    public void followWithMethod(String relation, String body) throws Exception {
        JsonNode answer = JSON.readTree(http.body());
        http.perform(
                methodOf(answer, relation),
                belowBase(linkOf(answer, relation)),
                Map.of(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE),
                body);
    }

    /**
     * Expands the RFC 6570 template of a link of the last answer with the table's values, as {@code I follow the
     * templated link} does, and keeps the expansion and the link's method for {@code I follow the expanded link}, so a
     * write with a body is reached by a link too.
     */
    @When("I expand the templated link {string} with:")
    public void expandTemplated(String relation, DataTable values) throws Exception {
        JsonNode answer = JSON.readTree(http.body());
        assertThat(answer.path(LINKS).path(relation).path("templated").asBoolean(false))
                .as("the link %s is templated: %s", relation, answer)
                .isTrue();
        expandedHref = expand(linkOf(answer, relation), values.asMap());
        expandedMethod = methodOf(answer, relation);
    }

    /** Follows the link {@code I expand the templated link} expanded, with its method, an If-Match and the body. */
    @When("I follow the expanded link with If-Match the remembered header {string} and the body:")
    public void followExpanded(String header, String body) throws Exception {
        assertThat(expandedHref)
                .as("a link was expanded with: I expand the templated link")
                .isNotNull();
        String ifMatch = rememberedHeader(header);
        assertThat(ifMatch).as("the header %s was remembered", header).isNotNull();
        http.perform(
                expandedMethod,
                belowBase(Objects.requireNonNull(expandedHref)),
                Map.of(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE,
                        HttpHeaders.IF_MATCH,
                        Objects.requireNonNull(ifMatch)),
                body);
    }

    /** The method a link of {@code answer} declares; {@code GET} when it declares none. */
    private static String methodOf(JsonNode answer, String relation) {
        return answer.path(LINKS).path(relation).path("method").asString("GET");
    }

    /** Follows the link {@code relation} of every element of the array {@code member} of the last answer. */
    @Then("following the link {string} of every element of {string} answers {int}")
    public void followEveryElementLink(String relation, String member, int status) throws Exception {
        JsonNode elements = JSON.readTree(http.body()).path(member);
        assertThat(elements.isArray() && !elements.isEmpty())
                .as("the answer has elements in %s: %s", member, http.body())
                .isTrue();
        List<String> hrefs =
                elements.valueStream().map(element -> linkOf(element, relation)).toList();
        for (String href : hrefs) {
            http.get(belowBase(href));
            assertThat(http.response().getStatus())
                    .as("%s answers: %s", href, http.body())
                    .isEqualTo(status);
        }
    }

    /**
     * Collects the {@code kind} and {@code id} of every element of {@code member} on this page and on every page its
     * {@code relation} link leads to, following the link until a page has none, and compares them with the table in
     * order: every artifact is served exactly once, none skipped and none repeated. Every page keeps the page size the
     * answer started with and holds at most that many elements, so a {@code next} that drops {@code pageSize} fails.
     * It follows at most {@value #MAX_PAGES} pages, so a {@code next} that loops fails the step instead of hanging it.
     */
    @Then("following {string} links from the answer, the {string} ids are:")
    public void followingLinks(String relation, String member, DataTable expected) throws Exception {
        List<List<String>> seen = new ArrayList<>();
        JsonNode page = JSON.readTree(http.body());
        int pageSize = page.at("/page/pageSize").asInt();
        for (int pages = 1; ; pages++) {
            assertThat(pages)
                    .as("following %s links ends within %d pages", relation, MAX_PAGES)
                    .isLessThanOrEqualTo(MAX_PAGES);
            assertThat(http.response().getStatus())
                    .as("a followed page answers 200: %s", http.body())
                    .isEqualTo(200);
            assertThat(page.at("/page/pageSize").asInt())
                    .as("page %d keeps the page size of the answer it was followed from: %s", pages, page)
                    .isEqualTo(pageSize);
            assertThat(page.path(member).size())
                    .as("page %d holds at most its /page/pageSize %s: %s", pages, member, page)
                    .isLessThanOrEqualTo(pageSize);
            page.path(member)
                    .valueStream()
                    .forEach(item -> seen.add(List.of(
                            item.path("kind").asString(), item.path("id").asString())));
            if (!page.path(LINKS).has(relation)) {
                break;
            }
            http.get(belowBase(linkOf(page, relation)));
            page = JSON.readTree(http.body());
        }
        assertThat(seen).isEqualTo(expected.cells().subList(1, expected.height()));
    }

    private JsonNode at(String pointer) throws Exception {
        JsonNode field = JSON.readTree(http.body()).at(pointer);
        assertThat(field.isMissingNode())
                .as("the body has %s: %s", pointer, http.body())
                .isFalse();
        return field;
    }

    static String linkOf(JsonNode answer, String relation) {
        JsonNode href = answer.path(LINKS).path(relation).path("href");
        assertThat(href.isString())
                .as("the answer has the link %s: %s", relation, answer)
                .isTrue();
        return href.asString();
    }

    /** A link's href with the server prefix taken off, as the request steps expect a path below it. */
    static String belowBase(String href) {
        assertThat(href).as("a link's href starts with the server prefix").startsWith(BASE + "/");
        return href.substring(BASE.length());
    }

    /** The RFC 6570 expansion of the simple and the form-style query expressions of {@code template}. */
    static String expand(String template, Map<String, String> values) {
        Matcher expression = EXPRESSION.matcher(template);
        StringBuilder expanded = new StringBuilder();
        while (expression.find()) {
            boolean query = !expression.group(1).isEmpty();
            // A name may carry the explode modifier (env*): one value expands as the plain form does.
            List<String> named = Arrays.stream(expression.group(2).split(","))
                    .map(name -> name.endsWith("*") ? name.substring(0, name.length() - 1) : name)
                    .filter(values::containsKey)
                    .toList();
            String replacement = query
                    ? named.stream()
                            .map(name -> name + "=" + encode(values.get(name)))
                            .collect(Collectors.joining("&", named.isEmpty() ? "" : "?", ""))
                    : named.stream().map(name -> encode(values.get(name))).collect(Collectors.joining(","));
            expression.appendReplacement(expanded, Matcher.quoteReplacement(replacement));
        }
        expression.appendTail(expanded);
        return expanded.toString();
    }

    private static String encode(@Nullable String value) {
        return UriUtils.encode(String.valueOf(value), StandardCharsets.UTF_8);
    }

    private static @Nullable JsonNode json(String text) {
        try {
            return text.isEmpty() ? null : JSON.readTree(text);
        } catch (JacksonException notJson) {
            return null;
        }
    }
}
