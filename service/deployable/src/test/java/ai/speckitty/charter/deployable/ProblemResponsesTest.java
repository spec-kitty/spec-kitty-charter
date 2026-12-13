package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ai.speckitty.charter.kernel.transport.ReservedOperation;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The failures the contract scenarios cannot provoke: a method the path does not have, the container's error page
 * reached by a forward and by a direct request, a server error Spring resolves itself (logged once, never
 * shown), a registration body that bean validation refuses before the handler runs, and one that sends a list as an
 * explicit {@code null}. The 404 and 406 problems and the unexpected-exception {@code internal_error} body are pinned by
 * {@code errors.feature}; what the container answers before Spring sees the request is {@code ConnectorErrorsTest}.
 */
@SpringBootTest(
        classes = {CharterServiceApplication.class, ProblemResponsesTest.Unwritable.class},
        properties = "charter.worktree-token=" + ProblemResponsesTest.TOKEN)
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ProblemResponsesTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class Unwritable {
        @Bean
        UnwritableController unwritableController() {
            return new UnwritableController();
        }

        @Bean
        ReservedController reservedController() {
            return new ReservedController();
        }
    }

    /** A handler whose response Spring cannot write: a failure {@code ResponseEntityExceptionHandler} resolves. */
    @RestController
    static class UnwritableController {
        @GetMapping("/test/unwritable")
        String unwritable() {
            throw new HttpMessageNotWritableException("a secret the body must not show");
        }
    }

    /** A handler reserved as the contract reserves an operation: the interceptor answers it {@code 501}. */
    @RestController
    @ReservedOperation
    static class ReservedController {
        @GetMapping("/test/reserved")
        String reserved() {
            return "never served";
        }
    }

    static final String TOKEN = "0123456789abcdef0123456789abcdef0123";
    private static final String BEARER = "Bearer " + TOKEN;
    private static final String IF_MATCH = "\"sha256:" + "1f".repeat(32) + "\"";

    private static final String INTERNAL_ERROR = "{\"title\":\"Internal error\",\"status\":500,"
            + "\"code\":\"internal_error\",\"detail\":\"The charter service failed unexpectedly; the failure is logged.\"}";

    @Autowired
    private MockMvc mvc;

    @Test
    void aMethodThePathDoesNotHaveIsAMethodNotAllowedProblemThatKeepsTheAllowHeader() throws Exception {
        mvc.perform(post("/api/v1/info").header("Authorization", BEARER))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("{\"title\":\"Method Not Allowed\",\"status\":405}", JsonCompareMode.STRICT));
    }

    /**
     * A registration body without a field the contract requires is a client error. With bean validation on the
     * classpath (ADR-0041 decision 2), Spring refuses it as the contract's {@code default} problem before the
     * controller runs; before that, the missing field surfaced as an {@code internal_error} 500 (#228). The problem
     * names the missing member at its pointer (J11).
     */
    @Test
    void aRegistrationBodyWithoutARequiredFieldIsABadRequestProblemNotAServerError() throws Exception {
        mvc.perform(
                        post("/api/v1/packs/qa/artifacts/directive")
                                .header("Authorization", BEARER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"id\": \"X\", \"schemaVersion\": \"1.0\", \"intent\": \"i\", \"enforcement\": \"required\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(result ->
                        assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content()
                        .json(
                                "{\"title\":\"Bad Request\",\"status\":400,"
                                        + "\"detail\":\"The request body breaks its schema in 1 place(s).\","
                                        + "\"violations\":[{\"pointer\":\"/title\",\"code\":\"missing_member\","
                                        + "\"detail\":\"The member '/title' is missing or null; it is required.\"}]}",
                                JsonCompareMode.STRICT));
    }

    /**
     * A registration that sends a list as an explicit {@code null} is a {@code 422 validation_failed}, for each kind,
     * in the assembled application: the body advices that refuse it are picked up beside the controllers (#292). A
     * {@code null} for the required {@code principles} is refused the same way, before bean validation, which answers
     * a {@code principles} left out with the 400 above. The per-list matrices are the controller tests'.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource(
            delimiter = '|',
            value = {
                "directive | {\"id\":\"X\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"intent\":\"i\","
                        + "\"enforcement\":\"required\",\"integrityRules\":null}",
                "styleguide | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"scope\":\"code\","
                        + "\"principles\":[{\"name\":\"p\",\"description\":\"p.\"}],\"patterns\":null}",
                "styleguide | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"scope\":\"code\","
                        + "\"principles\":null}",
                "toolguide | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"tool\":\"x\",\"title\":\"t\","
                        + "\"summary\":\"s\",\"guide\":\"## Overview\",\"commands\":null}"
            })
    void aRegistrationWithAnExplicitNullListIsAValidationFailedRefusal(String kind, String body) throws Exception {
        mvc.perform(post("/api/v1/packs/qa/artifacts/" + kind)
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("list is null")));
    }

    /**
     * A registration that sends a {@code null} item in a list is a {@code 422 validation_failed} naming the list, for
     * each kind, in the assembled application: neither the converter nor bean validation refuses a {@code null} item,
     * and the controller's mapping answered it {@code 500} (#309). The per-list matrices are the controller tests'.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource(
            delimiter = '|',
            value = {
                "directive | integrityRules | 0 | {\"id\":\"X\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"intent\":\"i\","
                        + "\"enforcement\":\"required\",\"integrityRules\":[null]}",
                "styleguide | principles | 1 | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"title\":\"t\","
                        + "\"scope\":\"code\",\"principles\":[\"p\",null]}",
                "toolguide | commands | 0 | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"tool\":\"x\",\"title\":\"t\","
                        + "\"summary\":\"s\",\"guide\":\"## Overview\",\"commands\":[null]}"
            })
    void aRegistrationWithANullListItemIsAValidationFailedRefusalNotAServerError(
            String kind, String list, int item, String body) throws Exception {
        mvc.perform(post("/api/v1/packs/qa/artifacts/" + kind)
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("Item ")))
                .andExpect(
                        jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(" of the " + list + " list")));
    }

    /**
     * A {@code null} required field inside an object item is bean validation's {@code 400}, not the item check's and
     * not a server error: the item check refuses only a {@code null} item (#309).
     */
    @Test
    void aNullRequiredFieldInsideAListItemIsABadRequestProblemNotAServerError() throws Exception {
        mvc.perform(
                        post("/api/v1/packs/qa/artifacts/styleguide")
                                .header("Authorization", BEARER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"id\":\"x\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"scope\":\"code\","
                                                + "\"principles\":[{\"name\":\"p\",\"description\":\"p.\"}],\"patterns\":[{\"name\":null,\"description\":\"d\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(result ->
                        assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /**
     * A registration that still sends a member its schema does not declare, a relationship field ADR-0064 removed among
     * them, is a {@code 422 validation_failed} naming the member, for each kind, in the assembled application: the
     * converter as Spring Boot configures it would skip the member and answer a success, so the body advice refuses it
     * before the body is read. The per-member matrices are the controller tests'.
     */
    @ParameterizedTest(name = "{0} {1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "directive | relationships | {\"id\":\"X\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"intent\":\"i\","
                        + "\"enforcement\":\"required\",\"relationships\":[]}",
                "directive | references | {\"id\":\"X\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"intent\":\"i\","
                        + "\"enforcement\":\"required\",\"references\":[]}",
                "paradigm | directiveRefs | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"name\":\"n\",\"summary\":\"s\","
                        + "\"directiveRefs\":[\"D\"]}",
                "styleguide | references | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"title\":\"t\",\"scope\":\"code\","
                        + "\"principles\":[{\"name\":\"p\",\"description\":\"p.\"}],\"references\":[\"r\"]}",
                "toolguide | references | {\"id\":\"x\",\"schemaVersion\":\"1.0\",\"tool\":\"x\",\"title\":\"t\","
                        + "\"summary\":\"s\",\"guide\":\"## Overview\",\"references\":[\"r\"]}"
            })
    void aRegistrationStillSendingARemovedMemberIsAValidationFailedRefusal(String kind, String member, String body)
            throws Exception {
        mvc.perform(post("/api/v1/packs/qa/artifacts/" + kind)
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail")
                        .value("A " + kind + " registration has no member " + member
                                + "; a relationship is registered through PUT /packs/{packId}/relationships."));
    }

    /**
     * A directive, paradigm or styleguide registration body over 1 MiB is a {@code 422 validation_failed}, in the
     * assembled application (#310). The bound's edges are {@code RegistrationBodyAdviceTest}'s.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"directive", "paradigm", "styleguide"})
    void aRegistrationBodyOverTheLimitIsAValidationFailedRefusal(String kind) throws Exception {
        mvc.perform(post("/api/v1/packs/qa/artifacts/" + kind)
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversized()))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(
                        jsonPath("$.detail").value("The " + kind + " registration body is larger than 1048576 bytes."));
    }

    /**
     * A relationship registration body over 1 MiB is a {@code 422 validation_failed}, in the assembled application
     * (#323). The bound's edges are {@code RegistrationBodyAdviceTest}'s.
     */
    @Test
    void aRelationshipRegistrationBodyOverTheLimitIsAValidationFailedRefusal() throws Exception {
        mvc.perform(put("/api/v1/packs/qa/relationships")
                        .header("Authorization", BEARER)
                        .header("If-Match", IF_MATCH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversized()))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(
                        jsonPath("$.detail").value("The relationship registration body is larger than 1048576 bytes."));
    }

    /**
     * A relationship registration has no list, so the body guard leaves its members alone: a {@code null} required
     * member stays bean validation's {@code 400}, not a server error. This pins the behaviour the guard keeps (#323).
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource(
            delimiter = '|',
            value = {
                "from | {\"from\":null,\"to\":\"procedure:p\",\"type\":\"requires\"}",
                "to | {\"from\":\"directive:DIR_A\",\"to\":null,\"type\":\"requires\"}",
                "type | {\"from\":\"directive:DIR_A\",\"to\":\"procedure:p\",\"type\":null}"
            })
    void aRelationshipRegistrationWithANullRequiredMemberIsABadRequestProblemNotAServerError(String member, String body)
            throws Exception {
        mvc.perform(put("/api/v1/packs/qa/relationships")
                        .header("Authorization", BEARER)
                        .header("If-Match", IF_MATCH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(result ->
                        assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /** A JSON object one byte over 1 MiB. */
    private static byte[] oversized() {
        byte[] body = new byte[1024 * 1024 + 1];
        java.util.Arrays.fill(body, (byte) ' ');
        body[0] = '{';
        body[body.length - 1] = '}';
        return body;
    }

    @Test
    void theContainerErrorPageAnswersWithTheProblemOfTheForwardedStatus() throws Exception {
        mvc.perform(get("/error").header("Authorization", BEARER).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 400))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("{\"title\":\"Bad Request\",\"status\":400}", JsonCompareMode.STRICT));
    }

    @Test
    void theContainerErrorPageForwardedANonErrorStatusAnswersWithAnInternalErrorRefusal() throws Exception {
        mvc.perform(get("/error").header("Authorization", BEARER).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 200))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json(INTERNAL_ERROR, JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/info", "/api", "/api/v2/"})
    void aPathOutsideTheApiThatMatchesNothingIsA404ThatPointsToTheApiRoot(String path) throws Exception {
        mvc.perform(get(path).header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content()
                        .json(
                                "{\"title\":\"Not Found\",\"status\":404,\"detail\":\"This service answers under"
                                        + " /api/v1/; start at GET /api/v1/.\"}",
                                JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "HEAD", "POST"})
    void theServerPrefixWithoutItsSlashRedirectsToTheRootKeepingTheMethod(String method) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), "/api/v1").header("Authorization", BEARER))
                .andExpect(status().isPermanentRedirect())
                .andExpect(header().string("Location", "/api/v1/"))
                .andExpect(content().string(""));
    }

    @Test
    void theServerPrefixWithoutItsSlashNeedsTheToken() throws Exception {
        mvc.perform(get("/api/v1")).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("Location"));
    }

    @Test
    void aPathInsideTheApiThatMatchesNothingStaysTheBare404() throws Exception {
        mvc.perform(get("/api/v1/pack").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(content().json("{\"title\":\"Not Found\",\"status\":404}", JsonCompareMode.STRICT));
    }

    @Test
    void theRootWithoutTheTokenIsStillTheBare401() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").doesNotExist());
    }

    @Test
    void aDirectRequestForTheContainerErrorPageIsAPathTheServiceDoesNotHave() throws Exception {
        mvc.perform(get("/error").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("{\"title\":\"Not Found\",\"status\":404}", JsonCompareMode.STRICT));
    }

    @Test
    void aServerErrorSpringResolvesIsLoggedOnceWithItsExceptionAndNeverShownInTheBody(CapturedOutput output)
            throws Exception {
        String body = mvc.perform(get("/test/unwritable").header("Authorization", BEARER))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json(INTERNAL_ERROR, JsonCompareMode.STRICT))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).doesNotContain("secret").doesNotContain("HttpMessageNotWritable");
        assertThat(output.getAll())
                .containsOnlyOnce("ERROR")
                .containsOnlyOnce("HttpMessageNotWritableException: a secret the body must not show");
    }

    /**
     * A reserved operation answers {@code 501} by design (ADR-0020 D8): the client gets the problem, and the log gets
     * no {@code ERROR} and no stack trace, so an operator is not alerted for a call the contract reserves (#406).
     */
    @Test
    void aReservedOperationIsANotImplementedProblemThatIsNotLoggedAsAnError(CapturedOutput output) throws Exception {
        mvc.perform(get("/test/reserved").header("Authorization", BEARER))
                .andExpect(status().isNotImplemented())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("{\"title\":\"Not Implemented\",\"status\":501}", JsonCompareMode.STRICT));

        assertThat(output.getAll()).doesNotContain("Server error 501").doesNotContain("ResponseStatusException");
    }

    @Test
    void aDirectRequestForTheContainerErrorPageNeedsTheTokenToo() throws Exception {
        mvc.perform(get("/error"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("{\"title\":\"Unauthorized\",\"status\":401}", JsonCompareMode.STRICT));
        mvc.perform(get("/error").header("Authorization", BEARER).header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aPathOutsideTheApiIsGuardedToo() throws Exception {
        mvc.perform(get("/test/unwritable")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/info")).andExpect(status().isUnauthorized());
    }
}
