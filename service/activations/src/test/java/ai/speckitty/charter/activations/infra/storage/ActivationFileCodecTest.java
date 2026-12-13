package ai.speckitty.charter.activations.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Jcs;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.Revision;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ActivationFileCodecTest {

    private static final ActivationId ID = new ActivationId("codec-id");

    /** A document with every member: pinned and unpinned packs, both list objects, mission types and an established fact. */
    private static ActivationDocument everyMember() {
        return ActivationDocument.builder()
                .packs(List.of(
                        PackRef.pinned(new PackIdentifier("zeta"), "2.0.0"), PackRef.of(new PackIdentifier("alpha"))))
                .selected(ArtifactKind.TACTIC, List.of("b-tactic", "a-tactic"))
                .selected(ArtifactKind.MISSION_TYPE, List.of("software-dev", "research"))
                .deactivated(ArtifactKind.DIRECTIVE, List.of("DIRECTIVE_001"))
                .deactivated(ArtifactKind.MISSION_TYPE, List.of("documentation"))
                .fact("foundation::medium", List.of("source-code", "human-facing-text"))
                .build()
                .document();
    }

    @Test
    void encodesTheJcsBytesOfTheCanonicalTree() {
        ActivationDocument document = everyMember();

        assertThat(ActivationFileCodec.encode(document)).isEqualTo(Jcs.canonical(document.toCanonicalTree()));
    }

    @Test
    void writesSchemaVersionTwo() {
        assertThat(text(ActivationFileCodec.encode(ActivationDocument.builder()
                        .packs(List.of(PackRef.of(new PackIdentifier("p"))))
                        .build()
                        .document())))
                .isEqualTo("{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}");
        assertThat(text(ActivationFileCodec.encode(everyMember())))
                .isEqualTo("{\"deactivated\":{\"directive\":[\"DIRECTIVE_001\"],\"mission_type\":[\"documentation\"]},"
                        + "\"environment\":{\"facts\":[{\"facet\":\"foundation::medium\",\"values\":[\"human-facing-text\",\"source-code\"]}]},"
                        + "\"packs\":[{\"packId\":\"zeta\",\"version\":\"2.0.0\"},{\"packId\":\"alpha\"}],"
                        + "\"schemaVersion\":2,\"selected\":{\"mission_type\":[\"research\",\"software-dev\"],"
                        + "\"tactic\":[\"a-tactic\",\"b-tactic\"]}}");
    }

    @Test
    void anEmptyAllowListAndAnAbsentOneEncodeToTheSameBytesAndRevision() {
        ActivationDocument absent = ActivationDocument.builder()
                .packs(List.of(PackRef.of(new PackIdentifier("p"))))
                .selected(ArtifactKind.DIRECTIVE, List.of("D1"))
                .build()
                .document();
        ActivationDocument empty = ActivationDocument.builder()
                .packs(List.of(PackRef.of(new PackIdentifier("p"))))
                .selected(ArtifactKind.DIRECTIVE, List.of("D1"))
                .selected(ArtifactKind.SKILL, List.of())
                .selected(ArtifactKind.MISSION_TYPE, List.of())
                .build()
                .document();

        assertThat(ActivationFileCodec.encode(empty)).isEqualTo(ActivationFileCodec.encode(absent));
        assertThat(Revision.of(ActivationFileCodec.encode(empty))).isEqualTo(absent.revision());
    }

    @Test
    void decodesWhatItEncodesToAnEqualDocumentWithTheSameRevision() {
        ActivationDocument document = everyMember();

        ActivationDocument read = ActivationFileCodec.decode(ID, ActivationFileCodec.encode(document));

        assertThat(read).isEqualTo(document);
        assertThat(read.revision()).isEqualTo(document.revision());
        assertThat(ActivationFileCodec.encode(read)).isEqualTo(ActivationFileCodec.encode(document));
    }

    @Test
    void decodesTheMinimalDocument() {
        ActivationDocument minimal = ActivationDocument.builder()
                .packs(List.of(PackRef.of(new PackIdentifier("p"))))
                .build()
                .document();

        assertThat(ActivationFileCodec.decode(ID, utf8("{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}")))
                .isEqualTo(minimal);
    }

    @Test
    void decodesAVersionOneDocumentAsItsVersionTwoUpgrade() {
        ActivationDocument read = ActivationFileCodec.decode(
                ID,
                utf8(
                        "{\"activatedKinds\":[\"directive\"],\"missionTypes\":[\"software-dev\"],"
                                + "\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1,\"selected\":{\"directive\":[\"SD\"],\"tactic\":[\"T1\"]}}"));

        assertThat(read.schemaVersion()).isEqualTo(2);
        assertThat(text(ActivationFileCodec.encode(read)))
                .isEqualTo("{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"selected\":{\"directive\":[\"SD\"],"
                        + "\"mission_type\":[\"software-dev\"],\"tactic\":[\"T1\"]}}");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "not json",
                "[]",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2",
                "{}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":\"2\"}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":0}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":3}",
                "{\"packs\":[],\"schemaVersion\":2}",
                "{\"packs\":[{\"packId\":\"a\",\"packId2\":\"b\"}],\"schemaVersion\":2}",
                "{\"packs\":[{\"packId\":\"Not A Slug\"}],\"schemaVersion\":2}",
                "{\"packs\":[{\"packId\":\"a\"},{\"packId\":\"a\"}],\"schemaVersion\":2}",
                "{\"activatedKinds\":[],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"missionTypes\":[],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"selected\":{\"no_such_kind\":[\"x\"]}}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"selected\":{\"template\":[\"x\"]}}",
                "{\"deactivated\":{\"tactic\":[]},\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"selected\":{\"tactic\":[]}}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"selected\":{}}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2,\"surprise\":true}",
                "{ \"packs\":[{\"packId\":\"p\"}],\"schemaVersion\": 2 }",
                "{\"schemaVersion\":2}",
                "{\"selected\":{\"directive\":[\"D1\"]},\"schemaVersion\":2}"
            })
    void refusesAFileThatIsNotACanonicalVersionTwoDocumentAndNamesTheId(String text) {
        assertThatThrownBy(() -> ActivationFileCodec.decode(ID, utf8(text)))
                .isInstanceOf(ActivationStorageException.class)
                .hasMessageContaining("codec-id");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1,\"surprise\":true}",
                "{\"contextActivations\":[],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"packs\":[],\"schemaVersion\":1}",
                "{\"packs\":[{\"packId\":\"a\"},{\"packId\":\"a\"}],\"schemaVersion\":1}",
                "{\"activatedKinds\":[\"no_such_kind\"],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"activatedKinds\":[\"mission_type\"],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"activatedKinds\":\"tactic\",\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"missionTypes\":\"software-dev\",\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1,\"selected\":{\"mission_type\":[\"x\"]}}",
                "{\"deactivated\":{\"mission_type\":[\"x\"]},\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"deactivated\":{\"tactic\":[]},\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}",
                "{\"schemaVersion\":1}",
                "{\"missionTypes\":[\"software-dev\"],\"schemaVersion\":1}"
            })
    void refusesAVersionOneFileThatBreaksTheVersionOneShape(String text) {
        assertThatThrownBy(() -> ActivationFileCodec.decode(ID, utf8(text)))
                .isInstanceOf(ActivationStorageException.class)
                .hasMessageContaining("codec-id");
    }

    /** I-1, A1: a stored document that still carries {@code languages} is refused, naming its replacement. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"languages\":[\"java\"],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"languages\":[],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"languages\":[1],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":2}",
                "{\"languages\":[\"java\"],\"packs\":[{\"packId\":\"p\"}],\"schemaVersion\":1}"
            })
    void refusesAStoredDocumentThatCarriesLanguagesAsAnInvalidActivationNamingTheReplacement(String text) {
        assertThatThrownBy(() -> ActivationFileCodec.decode(ID, utf8(text)))
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.ACTIVATION_INVALID);
                    assertThat(refusal.getMessage()).contains("codec-id", "environment.facts");
                    assertThat(refusal.violations()).singleElement().satisfies(violation -> {
                        assertThat(violation.pointer()).isEqualTo("/languages");
                        assertThat(violation.code()).isEqualTo("removed_member");
                        assertThat(violation.detail()).contains("environment.facts");
                    });
                });
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
