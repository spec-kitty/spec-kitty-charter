package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ActivationRepository;
import ai.speckitty.charter.activations.infra.storage.ActivationDirectoryName;
import ai.speckitty.charter.activations.infra.storage.FileActivationRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A fault of the activation store is the service's, not the client's: a stored document that cannot be read back is
 * answered {@code 500 internal_error} on read, with the generic detail and nothing of the failure (no exception name,
 * no stack frame, no path). A write recovers it (#738): one without a precondition, or with {@code If-Match: *},
 * replaces it, and one naming a revision is {@code 412}, since none names it.
 */
@SpringBootTest(
        classes = CharterServiceApplication.class,
        properties = "charter.worktree-token=" + ActivationTestWiring.TOKEN)
@AutoConfigureMockMvc
@Import({ConfigRootTestConfiguration.class, ActivationStorageFaultTest.BrokenStore.class})
class ActivationStorageFaultTest {

    private static final String BROKEN = "broken";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String NOT_AN_ACTIVATION = "{ this is not an activation";

    /** The broken document's file; each test starts from it as written. */
    private static Path brokenFile;

    /** A file register holding one document that is not JSON, over the fixture packs. */
    @TestConfiguration(proxyBeanMethods = false)
    static class BrokenStore {
        @Bean
        @Primary
        ActivationTestWiring.FixturePacks fixturePacks() {
            return new ActivationTestWiring.FixturePacks();
        }

        @Bean
        @Primary
        ActivationRepository brokenActivationRepository() {
            try {
                Path root = Files.createTempDirectory("charter-broken-activations");
                brokenFile = root.resolve(ActivationDirectoryName.encode(new ActivationId(BROKEN)))
                        .resolve("activation.json");
                return new FileActivationRepository(root);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void storeTheBrokenDocument() throws IOException {
        Files.createDirectories(brokenFile.getParent());
        Files.writeString(brokenFile, NOT_AN_ACTIVATION, StandardCharsets.UTF_8);
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + ActivationTestWiring.TOKEN))
                .andReturn()
                .getResponse();
    }

    private static void isAnInternalErrorThatLeaksNothing(MockHttpServletResponse answer) throws Exception {
        String text = answer.getContentAsString();
        assertThat(answer.getStatus()).as(text).isEqualTo(500);
        assertThat(answer.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        JsonNode body = JSON.readTree(text);
        assertThat(body.path("code").asString()).isEqualTo("internal_error");
        assertThat(body.path("detail").asString())
                .isEqualTo("The charter service failed unexpectedly; the failure is logged.");
        assertThat(text)
                .doesNotContain("Exception")
                .doesNotContain("at ai.")
                .doesNotContain(BROKEN)
                .doesNotContain("activation.json");
    }

    @Test
    void anUnreadableStoredDocumentIsAnInternalErrorOnRead() throws Exception {
        isAnInternalErrorThatLeaksNothing(send(get("/api/v1/activations/" + BROKEN)));
        isAnInternalErrorThatLeaksNothing(send(get("/api/v1/activations/" + BROKEN + "/packs")));
    }

    @Test
    void aWriteNamingARevisionOverAnUnreadableStoredDocumentIs412AndWritesNothing() throws Exception {
        String someRevision = "\"sha256:" + "0".repeat(64) + "\"";

        MockHttpServletResponse answer = send(put("/api/v1/activations/" + BROKEN)
                .header(HttpHeaders.IF_MATCH, someRevision)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"schemaVersion\": 2}"));

        assertThat(answer.getStatus()).as(answer.getContentAsString()).isEqualTo(412);
        assertThat(Files.readString(brokenFile, StandardCharsets.UTF_8)).isEqualTo(NOT_AN_ACTIVATION);
    }

    @Test
    void aWriteWithIfMatchStarReplacesAnUnreadableStoredDocument() throws Exception {
        MockHttpServletResponse answer = send(put("/api/v1/activations/" + BROKEN)
                .header(HttpHeaders.IF_MATCH, "*")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"schemaVersion\": 2}"));

        assertThat(answer.getStatus()).as(answer.getContentAsString()).isEqualTo(200);
        assertThat(send(get("/api/v1/activations/" + BROKEN)).getStatus()).isEqualTo(200);
    }

    @Test
    void aDeleteWithoutIfMatchRemovesAnUnreadableStoredDocument() throws Exception {
        assertThat(send(delete("/api/v1/activations/" + BROKEN)).getStatus()).isEqualTo(204);
        assertThat(brokenFile).doesNotExist();
    }
}
