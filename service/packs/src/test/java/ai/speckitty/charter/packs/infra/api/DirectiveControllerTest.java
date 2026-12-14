package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.packs.application.DirectiveRegistrationService;
import ai.speckitty.charter.packs.application.PackMutabilityPolicy;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.PackWriteStore;
import ai.speckitty.charter.packs.application.PackWriteStore.Change;
import ai.speckitty.charter.packs.domain.Directive;
import ai.speckitty.charter.packs.domain.DirectiveIdentifier;
import ai.speckitty.charter.packs.domain.Enforcement;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.infra.storage.NodelessPacks;
import ai.speckitty.charter.web.RefusalHandler;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * The HTTP contract of the directive registrations: status, headers and the envelope they answer. The reads are
 * {@code ArtifactControllerTest}'s; the rules are the services' own tests.
 */
class DirectiveControllerTest {

    private static final PackIdentifier PACK = new PackIdentifier("pack-a");

    private final FakeStore store = new FakeStore();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new DirectiveController(
                    new DirectiveRegistrationService(store, store, new PackMutabilityPolicy()),
                    new Hypermedia("/api/v1")))
            .setControllerAdvice(new RefusalHandler(), new RegistrationBodyAdvice())
            .build();

    DirectiveControllerTest() {
        store.put(directive("ALPHA", "Alpha"));
    }

    @Test
    void registersANewDirectiveWithLocationAndEtag() throws Exception {
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("GUARD")))
                .andExpect(status().isCreated())
                .andExpect(
                        header().string("Location", "http://localhost/api/v1/packs/pack-a/artifacts/directive/GUARD"))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.kind").value("directive"))
                .andExpect(jsonPath("$.id").value("GUARD"))
                .andExpect(jsonPath("$.packId").value("pack-a"))
                .andExpect(jsonPath("$.directive.id").value("GUARD"))
                .andExpect(jsonPath("$.directive.intent").value("Intent"))
                .andExpect(jsonPath("$._links.self.href").value("/api/v1/packs/pack-a/artifacts/directive/GUARD"))
                .andExpect(jsonPath("$._links.collection.href").value("/api/v1/packs/pack-a/artifacts?kind=directive"))
                .andExpect(jsonPath("$._links.edit").doesNotExist());
    }

    @Test
    void aDuplicateIdPostIsA409() throws Exception {
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ALPHA")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("registration_conflict"));
    }

    @Test
    void aPutReplacesAndAnswers200() throws Exception {
        mvc.perform(put("/api/v1/packs/pack-a/artifacts/directive/ALPHA")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ALPHA")))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.kind").value("directive"))
                .andExpect(jsonPath("$.directive.title").value("Title"))
                .andExpect(jsonPath("$._links.self.href").value("/api/v1/packs/pack-a/artifacts/directive/ALPHA"));
    }

    @Test
    void aStaleIfMatchOnAPutIsA412PlainProblem() throws Exception {
        mvc.perform(put("/api/v1/packs/pack-a/artifacts/directive/ALPHA")
                        .header("If-Match", "sha256:" + "0".repeat(64))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ALPHA")))
                .andExpect(status().isPreconditionFailed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /**
     * If-Match is a strong comparison (RFC 9110 13.1.1): a weak tag never matches, {@code *} matches the existing
     * pack, and a list matches when any strong member names the current revision. {@code CURRENT} stands for the
     * current revision token.
     */
    @ParameterizedTest(name = "If-Match {0} -> {1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "'\"CURRENT\"'                  | 200",
                "'W/\"CURRENT\"'                | 412",
                "'*'                             | 200",
                "'\"sha256:stale\", \"CURRENT\"' | 200"
            })
    void ifMatchIsAStrongComparison(String ifMatch, int expected) throws Exception {
        String current = store.currentRevision(PACK).token();
        mvc.perform(put("/api/v1/packs/pack-a/artifacts/directive/ALPHA")
                        .header("If-Match", ifMatch.replace("CURRENT", current))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ALPHA")))
                .andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"relationships", "references", "procedures"})
    void aBodyStillSendingARemovedRelationshipFieldIsA422AndWritesNothing(String member) throws Exception {
        // ADR-0064: the body is closed, so a client still asserting edges here is refused, never silently dropped.
        String bad = body("GUARD")
                .replace(
                        "}",
                        ",\"" + member
                                + "\":[{\"from\":\"directive:GUARD\",\"to\":\"tactic:x\",\"type\":\"requires\"}]}");
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(member)));
        assertThat(store.commits).as("a refused registration commits nothing").isZero();
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("GUARD")))
                .andExpect(status().isCreated());
    }

    // ---- #292: an explicit null list is refused; an absent one is empty ------------------------------------------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"integrityRules", "validationCriteria", "applicability"})
    void anExplicitNullListIsA422OnPostAndPut(String list) throws Exception {
        String bad = body("GUARD").replace("}", ",\"" + list + "\":null}");
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(list)));
        mvc.perform(put("/api/v1/packs/pack-a/artifacts/directive/GUARD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("validation_failed"));
        assertThat(store.commits).as("a refused registration commits nothing").isZero();
    }

    // ---- #309: a null item inside a list is refused, not a 500 --------------------------------------------------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"integrityRules", "validationCriteria", "applicability"})
    void aNullItemInAListIsA422OnPostAndPut(String list) throws Exception {
        String bad = body("GUARD").replace("}", ",\"" + list + "\":[null]}");
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail")
                        .value("Item 0 of the " + list + " list is null; a list holds no null item."));
        mvc.perform(put("/api/v1/packs/pack-a/artifacts/directive/GUARD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail")
                        .value("Item 0 of the " + list + " list is null; a list holds no null item."));
        assertThat(store.commits).as("a refused registration commits nothing").isZero();
    }

    @ParameterizedTest(name = "{1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "{\"rationale\":[{\"text\":\"  \"}]}|considerations.rationale[0].text",
                "{\"mitigations\":[{\"text\":\"Fix\",\"addresses\":[\"nowhere\"]}]}|considerations.mitigations[0].addresses[0]"
            })
    void aConsiderationThatBreaksTheModelIsA422AtItsFieldAndWritesNothing(String considerations, String field)
            throws Exception {
        String bad = body("GUARD").replace("}", ",\"considerations\":" + considerations + "}");
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(field)));
        assertThat(store.commits).as("a refused registration commits nothing").isZero();
    }

    @Test
    void anAbsentListIsEmptyAndANullScopeIsStillAccepted() throws Exception {
        // The positive controls of the matrix above: every list left out, and the one member typed nullable.
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("GUARD").replace("}", ",\"scope\":null}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.directive.scope").doesNotExist())
                .andExpect(jsonPath("$.directive.integrityRules").isArray())
                .andExpect(jsonPath("$.directive.integrityRules", org.hamcrest.Matchers.hasSize(0)))
                .andExpect(jsonPath("$.directive.relationships").doesNotExist());
    }

    @Test
    void aNullListInABodyOfAnotherCharsetIsStillA422() throws Exception {
        // The converter reads the body in its declared charset, so the check must too, or a Latin-1 byte steps past it.
        byte[] latin1 = body("GUARD")
                .replace("\"title\":\"Title\"", "\"title\":\"Caf\u00e9\"")
                .replace("}", ",\"integrityRules\":null}")
                .getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(
                                new MediaType(MediaType.APPLICATION_JSON, java.nio.charset.StandardCharsets.ISO_8859_1))
                        .content(latin1))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("validation_failed"));
        assertThat(store.commits).isZero();
    }

    @Test
    void aBodyThatIsNotJsonIsStillTheConvertersBadRequest() throws Exception {
        mvc.perform(post("/api/v1/packs/pack-a/artifacts/directive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"GUARD\",\"procedures\":nul"))
                .andExpect(status().isBadRequest());
        assertThat(store.commits).isZero();
    }

    private static String body(String id) {
        return "{\"id\":\"" + id
                + "\",\"schemaVersion\":\"1.0\",\"title\":\"Title\",\"intent\":\"Intent\",\"enforcement\":\"required\"}";
    }

    private static Directive directive(String id, String title) {
        return Directive.builder()
                .id(new DirectiveIdentifier(id))
                .packId(PACK)
                .schemaVersion("1.0")
                .title(title)
                .intent("Intent of " + id)
                .enforcement(Enforcement.REQUIRED)
                .build();
    }

    /** One fake backing the read port, the directive port and the write-path port over a mutable pack. */
    private static final class FakeStore
            implements NodelessPacks, ai.speckitty.charter.packs.domain.DirectiveRepository, PackWriteStore {
        private Pack pack = Pack.builder()
                .id(PACK)
                .descriptor(new PackDescriptor(
                        "pack-a", "1.0.0", Optional.empty(), "pack-a", Optional.empty(), Optional.empty()))
                .build();
        private int commits;

        void put(Directive directive) {
            Pack.Builder builder = Pack.builder().id(pack.id()).descriptor(pack.descriptor());
            pack.directives().stream()
                    .filter(d -> !d.id().equals(directive.id()))
                    .forEach(builder::directive);
            builder.directive(directive);
            pack = builder.build();
        }

        @Override
        public Pack load(PackIdentifier id) {
            if (!PACK.equals(id)) {
                throw new CharterRefusal(RefusalCode.PACK_NOT_FOUND, "Pack " + id.value() + " was not found.");
            }
            return pack;
        }

        @Override
        public void save(Directive directive) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Directive> load(PackIdentifier id, DirectiveIdentifier directive) {
            if (!PACK.equals(id)) {
                throw new CharterRefusal(RefusalCode.PACK_NOT_FOUND, "Pack " + id.value() + " was not found.");
            }
            return pack.directives().stream()
                    .filter(d -> d.id().equals(directive))
                    .findFirst();
        }

        @Override
        public PackRevision currentRevision(PackIdentifier id) {
            return PackRevision.compute(List.of(id.value() + ":" + commits));
        }

        @Override
        public List<Relationship> authoredRelationships(PackIdentifier pack) {

            return List.of();
        }

        @Override
        public List<Relationship> registeredRelationships(PackIdentifier id) {
            return List.of();
        }

        @Override
        public <T> T exclusively(PackIdentifier id, Supplier<T> work) {
            return work.get();
        }

        @Override
        public PackRevision commit(PackIdentifier id, String ifMatch, Change change) {
            this.pack = change.revalidated();
            commits++;
            return currentRevision(id);
        }
    }
}
