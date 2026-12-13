package ai.speckitty.charter.deployable.bdd;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

/**
 * The HTTP seam of one scenario. Every glue class sends its requests and reads its responses through the one instance
 * the scenario owns, so a {@code Then} step in one class sees the request a {@code When} step in another sent. It
 * records every exchange of the scenario, in order, which the checks after the scenario read; the steps see the last
 * one.
 *
 * <p>After a 200 answer of any read but {@code /info}, it also asks {@code /info} once, off the record, and keeps the
 * fingerprint that answer gives. The inputs have not changed in between, so it is the digest the read should have
 * verified: the check after the scenario compares it with the read's {@code Charter-Source-Fingerprint}.
 */
public class ScenarioHttp {

    /** The token the suite configures the service with, {@code charter.token}: 40 characters, every scope. */
    public static final String TOKEN = "scenario-charter-token-0123456789-abcdefg";

    private static final String BASE = "/api/v1";

    private static final String INFO = "/info";
    private static final ObjectMapper JSON = new ObjectMapper();

    /**
     * One request and its response.
     *
     * @param method the lower-case method, as the contract names it
     * @param path the path below the base path, without its query
     * @param query the raw query of the request, without its {@code ?}; {@code null} when it has none
     * @param result the response
     * @param infoFingerprint after a 200 answer of a read other than {@code /info}: the {@code sourceFingerprint} that
     *     {@code /info} answered right after, with the inputs unchanged; otherwise {@code null}
     */
    public record Exchange(
            String method,
            String path,
            @Nullable String query,
            MvcResult result,
            @Nullable String infoFingerprint) {}

    private final MockMvc mvc;
    private final String suiteToken;
    private String bearer;
    private final List<Exchange> exchanges = new ArrayList<>();
    private final Set<Integer> asserted = new HashSet<>();

    /**
     * The seam of one scenario, which sends {@code token} as its bearer token until a step says otherwise.
     *
     * @param mvc the MockMvc the service answers through
     * @param token the token the suite configures the service with, which holds every scope
     */
    ScenarioHttp(MockMvc mvc, String token) {
        this.mvc = mvc;
        this.suiteToken = token;
        this.bearer = token;
    }

    /**
     * Sends {@code token} as the bearer token of every later request of the scenario.
     *
     * @param token the token, one of the suite's ({@link ScenarioTokens})
     */
    public void useToken(String token) {
        this.bearer = token;
    }

    /**
     * Sends a request below the API base path and records the exchange.
     *
     * @param method the HTTP method, for example {@code GET}
     * @param path the path below the base path, with its query if any
     * @param headers the request headers; an {@code Authorization} header here replaces the bearer token
     * @param body the request body, or {@code null} for none
     * @return the response
     * @throws Exception when the request cannot be performed
     */
    public MvcResult perform(String method, String path, Map<String, String> headers, @Nullable String body)
            throws Exception {
        return perform(method, path, headers, body, bearer);
    }

    /**
     * Sends a request below the API base path with an explicit bearer token and records the exchange.
     *
     * @param method the HTTP method, for example {@code GET}
     * @param path the path below the base path, with its query if any
     * @param headers the request headers; an {@code Authorization} header here replaces the bearer token
     * @param body the request body, or {@code null} for none
     * @param token the token to send as {@code Authorization: Bearer <token>}, or {@code null} to send none
     * @return the response
     * @throws Exception when the request cannot be performed
     */
    public MvcResult perform(
            String method, String path, Map<String, String> headers, @Nullable String body, @Nullable String token)
            throws Exception {
        return exchange(
                method,
                path,
                headers,
                body == null ? null : () -> body.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                token);
    }

    /**
     * Sends a request with a binary body, as an archive upload is, and records the exchange.
     *
     * @param method the HTTP method, for example {@code PUT}
     * @param path the path below the base path, with its query if any
     * @param headers the request headers; an {@code Authorization} header here replaces the bearer token
     * @param body the request body bytes
     * @param token the token to send as {@code Authorization: Bearer <token>}, or {@code null} to send none
     * @return the response
     * @throws Exception when the request cannot be performed
     */
    public MvcResult performBytes(
            String method, String path, Map<String, String> headers, byte[] body, @Nullable String token)
            throws Exception {
        return exchange(method, path, headers, () -> body, token);
    }

    private MvcResult exchange(
            String method,
            String path,
            Map<String, String> headers,
            java.util.function.@Nullable Supplier<byte[]> body,
            @Nullable String token)
            throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(HttpMethod.valueOf(method), BASE + path);
        boolean ownAuthorization = headers.keySet().stream().anyMatch(HttpHeaders.AUTHORIZATION::equalsIgnoreCase);
        if (token != null && !ownAuthorization) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        headers.forEach(request::header);
        if (body != null) {
            request.content(body.get());
        }
        // The contract check matches the path without its query.
        int mark = path.indexOf('?');
        String bare = mark < 0 ? path : path.substring(0, mark);
        String query = mark < 0 ? null : path.substring(mark + 1);
        MvcResult answered = mvc.perform(request).andReturn();
        exchanges.add(new Exchange(
                method.toLowerCase(Locale.ROOT), bare, query, answered, infoFingerprintAfter(bare, answered)));
        return answered;
    }

    private @Nullable String infoFingerprintAfter(String path, MvcResult answered) throws Exception {
        if (answered.getResponse().getStatus() != HttpStatus.OK.value() || path.equals(INFO)) {
            return null;
        }
        MockHttpServletRequestBuilder probe = MockMvcRequestBuilders.get(BASE + INFO);
        probe.header(HttpHeaders.AUTHORIZATION, "Bearer " + suiteToken);
        MockHttpServletResponse info = mvc.perform(probe).andReturn().getResponse();
        return info.getStatus() == HttpStatus.OK.value()
                ? JSON.readTree(info.getContentAsString())
                        .path("sourceFingerprint")
                        .asString()
                : null;
    }

    /**
     * Sends {@code GET} with no headers and no body.
     *
     * @param path the path below the base path, with its query if any
     * @return the response
     * @throws Exception when the request cannot be performed
     */
    public MvcResult get(String path) throws Exception {
        return perform("GET", path, Map.of(), null);
    }

    /**
     * Whether the scenario has sent a request yet.
     *
     * @return {@code true} once {@link #perform} has run
     */
    public boolean hasResponse() {
        return !exchanges.isEmpty();
    }

    /**
     * Every exchange of the scenario so far, in the order they were sent.
     *
     * @return a copy of the record; empty when the scenario has sent no request
     */
    public List<Exchange> exchanges() {
        return List.copyOf(exchanges);
    }

    /**
     * Marks the last exchange as one whose status a step asserted, for the switch gate (ADR-0059 D1): a refusal counts
     * toward its operation only when a scenario said what it expects.
     *
     * @throws IllegalStateException when the scenario has sent no request
     */
    public void statusAsserted() {
        last();
        asserted.add(exchanges.size() - 1);
    }

    /**
     * Whether a step asserted the status of an exchange.
     *
     * @param index the exchange's index in {@link #exchanges()}
     * @return true when a step asserted its status
     */
    public boolean statusAsserted(int index) {
        return asserted.contains(index);
    }

    /**
     * The scenario's last response.
     *
     * @return the response of the last request
     * @throws IllegalStateException when the scenario has sent no request
     */
    public MockHttpServletResponse response() {
        return last().result().getResponse();
    }

    /**
     * The body of the scenario's last response, decoded as UTF-8: the service writes every body in UTF-8, and a media
     * type that defines no {@code charset} (application/yaml, RFC 9512) is not decoded as the servlet default,
     * ISO-8859-1.
     *
     * @return the body as text
     * @throws Exception when the body cannot be read
     */
    public String body() throws Exception {
        return response().getContentAsString(StandardCharsets.UTF_8);
    }

    /**
     * The method of the last request.
     *
     * @return the lower-case method, as the contract names it
     */
    public String method() {
        return last().method();
    }

    /**
     * The path of the last request, without its query.
     *
     * @return the path below the base path
     */
    public String path() {
        return last().path();
    }

    /**
     * The bearer token the scenario sends: the suite's, unless a step chose another.
     *
     * @return the token
     */
    public String bearer() {
        return bearer;
    }

    private Exchange last() {
        if (exchanges.isEmpty()) {
            throw new IllegalStateException("the scenario has sent no request yet");
        }
        return exchanges.getLast();
    }
}
