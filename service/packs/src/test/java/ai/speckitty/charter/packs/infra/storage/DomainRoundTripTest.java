package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.DoctrineGraph;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.AssetFile;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.Payload;
import ai.speckitty.charter.packs.infra.storage.WholePackRoundTrip.Outcome;
import ai.speckitty.charter.packs.infra.storage.WholePackRoundTrip.Refused;
import ai.speckitty.charter.packs.infra.storage.WholePackRoundTrip.Written;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The domain adapter of the whole-pack gate over a small pack: one file of each modelled kind (small real examples
 * from the built-in pack), a descriptor and a graph shard. The adapter reports what it read, wrote and read back; the
 * comparison of meaning is the gate's, so these tests assert on outcomes and on the written files themselves.
 */
class DomainRoundTripTest {

    private static final String PACK_YAML = """
            pack_id: 01ARWG13C000000000000000FG
            pack_version: 1.0.0
            parent_pack: null
            name: built-in
            pack_level: built-in
            """;
    private static final String TACTIC = """
            schema_version: "1.0"
            id: refactoring-inline-temp
            name: Refactoring Inline Temp
            purpose: Remove temporary variables that only alias simple expressions.
            steps:
              - title: Identify trivial temporary aliases
                description: Find temp variables that store pure expressions.
              - title: Inline the expression
                description: Replace the temp usage with the underlying expression.
            """;
    private static final String DIRECTIVE = """
            schema_version: "1.0"
            id: DIRECTIVE_018
            title: Doctrine Versioning Requirement
            intent: Doctrine artifacts must be versioned with traceable change rationale.
            enforcement: required
            """;
    private static final String STYLEGUIDE = """
            schema_version: "1.0"
            id: reasons-canvas-writing
            title: REASONS Canvas Writing Styleguide
            scope: docs
            principles:
              - name: Lead with a summary
                description: Lead each section with a one-sentence summary, then bullet specifics.
            """;
    private static final String TOOLGUIDE = """
            schema_version: "1.0"
            id: powershell-syntax
            tool: powershell
            title: PowerShell Syntax Guide
            guide_path: powershell-syntax.guide.md
            summary: PowerShell-specific command, parameter, and path conventions for agents.
            commands:
              - spec-kitty
              - git
            """;
    private static final String PARADIGM = """
            schema_version: "1.0"
            id: atomic-design
            name: Atomic Design
            summary: Compose interfaces from a five-level hierarchy.
            """;
    private static final String SHARD = """
            schema_version: '1.0'
            generated_at: STATIC
            generated_by: drg-migration-v1
            nodes:
            - urn: tactic:refactoring-inline-temp
              kind: tactic
              label: Refactoring Inline Temp
            - urn: directive:DIRECTIVE_018
              kind: directive
              label: Doctrine Versioning Requirement
            edges:
            - source: directive:DIRECTIVE_018
              target: tactic:refactoring-inline-temp
              relation: requires
            """;

    private static final String PROCEDURE = """
            schema_version: "1.0"
            id: x
            title: X
            description: A procedure.
            entry_condition: E
            exit_condition: X
            steps:
              - title: S
            """;

    private static final String PROFILE = """
            profile-id: java-jenny
            name: Java Jenny
            role: implementer
            purpose: Writes Java.
            specialization:
              primary-focus: Java.
            directive-references:
              - code: DIRECTIVE_003
                name: Decision Documentation
                rationale: Record decisions.
            """;

    /** The id the fixture pack is configured under, also the name of its directory. */
    private static final String BUILT_IN = "built-in";

    @TempDir
    Path temp;

    private Path source;
    private Map<String, String> kinds;

    @BeforeEach
    void writeThePack() throws IOException {
        source = temp.resolve("src/built-in");
        kinds = new TreeMap<>();
        put("pack.yaml", "pack-descriptor", PACK_YAML);
        put("tactics/refactoring/refactoring-inline-temp.tactic.yaml", "tactic", TACTIC);
        put("directives/018-doctrine-versioning-requirement.directive.yaml", "directive", DIRECTIVE);
        put("styleguides/reasons-canvas-writing.styleguide.yaml", "styleguide", STYLEGUIDE);
        put("toolguides/powershell-syntax.toolguide.yaml", "toolguide", TOOLGUIDE);
        put("toolguides/powershell-syntax.guide.md", "toolguide", "# PowerShell Syntax Guide\n\n## Overview\n\nO.\n");
        put("paradigms/atomic-design.paradigm.yaml", "paradigm", PARADIGM);
        put("tactic.graph.yaml", "graph-shard", SHARD);
        put("agent_profiles/a-file-named-otherwise.agent.yaml", "agent-profile", PROFILE);
        put("procedures/x.procedure.yaml", "procedure", PROCEDURE);
    }

    private void put(String path, String kind, String text) throws IOException {
        Path file = source.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
        kinds.put(path, kind);
    }

    private Map<String, Outcome> roundTrip(SerializationStrategy strategy) {
        return new DomainRoundTrip(strategy).roundTrip(BUILT_IN, source, temp.resolve("out/built-in"), kinds);
    }

    private String written(Outcome outcome) throws IOException {
        assertThat(outcome).isInstanceOf(Written.class);
        return Files.readString(temp.resolve("out/built-in").resolve(((Written) outcome).writtenPath()));
    }

    @Test
    void aSourceDirectoryWhoseNameIsNoPackIdRoundTripsUnderTheIdItsCallerNames() throws IOException {
        Path misnamed = temp.resolve("src/Built_In");
        Files.createDirectories(misnamed.getParent());
        Files.move(source, misnamed);
        Path target = temp.resolve("out/Built_In");

        Map<String, Outcome> outcomes =
                new DomainRoundTrip(new YamlSerializationStrategy()).roundTrip(BUILT_IN, misnamed, target, kinds);

        assertThat(outcomes)
                .isNotEmpty()
                .containsOnlyKeys(kinds.entrySet().stream()
                        .filter(entry -> DomainRoundTrip.MODELLED.contains(entry.getValue()))
                        .map(Map.Entry::getKey)
                        .toList());
        assertThat(outcomes.values()).allSatisfy(outcome -> assertThat(outcome).isInstanceOf(Written.class));
    }

    @Test
    void aNameThatIsNoPackIdRefusesEveryModelledFileAndWritesNothing() throws IOException {
        Path misnamed = temp.resolve("src/Built_In");
        Files.createDirectories(misnamed.getParent());
        Files.move(source, misnamed);
        Path target = temp.resolve("out/Built_In");

        Map<String, Outcome> outcomes =
                new DomainRoundTrip(new YamlSerializationStrategy()).roundTrip("Built_In", misnamed, target, kinds);

        assertThat(outcomes)
                .isNotEmpty()
                .containsOnlyKeys(kinds.entrySet().stream()
                        .filter(entry -> DomainRoundTrip.MODELLED.contains(entry.getValue()))
                        .map(Map.Entry::getKey)
                        .toList());
        assertThat(outcomes.values())
                .allSatisfy(outcome -> assertThat(outcome)
                        .isInstanceOfSatisfying(
                                Refused.class,
                                refused -> assertThat(refused.reason())
                                        .startsWith("pack_id_invalid: ")
                                        .contains("Built_In")
                                        .contains(PackIdentifier.GRAMMAR_DETAIL)));
        assertThat(target).doesNotExist();
    }

    /**
     * A source the reader refuses for its shape: an alias bomb past the parser's alias budget, and a document nested
     * far past the depth bound, which an unguarded load overflows the stack on.
     */
    static Stream<Named<String>> unwalkable() {
        StringBuilder bomb = new StringBuilder("profile-id: a\na0: &a0 [x, x, x, x, x, x, x, x, x]\n");
        for (int level = 1; level <= 6; level++) {
            String alias = "*a" + (level - 1);
            bomb.append("a")
                    .append(level)
                    .append(": &a")
                    .append(level)
                    .append(" [")
                    .append(String.join(", ", Collections.nCopies(9, alias)))
                    .append("]\n");
        }
        return Stream.of(
                Named.of("an alias bomb", bomb.toString()),
                Named.of(
                        "nesting 100 000 deep",
                        "profile-id: a\nx: " + "[".repeat(100_000) + "]".repeat(100_000) + "\n"));
    }

    @ParameterizedTest
    @MethodSource("unwalkable")
    void aSourceTheReaderRefusesForItsShapeIsRefusedNeverThrown(String text) throws IOException {
        String profile = "agent_profiles/a-file-named-otherwise.agent.yaml";
        put(profile, "agent-profile", text);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get(profile)).isInstanceOf(Refused.class);
        assertThat(((Refused) outcomes.get(profile)).reason()).doesNotContain("unknown field");
    }

    @Test
    void everyModelledFileIsWrittenAndReadBack() {
        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes).containsOnlyKeys(kinds.keySet());
        assertThat(outcomes.values()).allSatisfy(outcome -> assertThat(outcome).isInstanceOf(Written.class));
    }

    @Test
    void anArtefactIsWrittenAtThePackRootNotAtItsSourcePath() {
        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"))
                .isEqualTo(new Written("refactoring-inline-temp.tactic.yaml"));
        assertThat(outcomes.get("pack.yaml")).isEqualTo(new Written("pack.yaml"));
        assertThat(outcomes.get("agent_profiles/a-file-named-otherwise.agent.yaml"))
                .as("paired by profile-id, written under the agent file token")
                .isEqualTo(new Written("java-jenny.agent.yaml"));
        assertThat(outcomes.get("tactic.graph.yaml")).isEqualTo(new Written("tactic.graph.yaml"));
    }

    private static final String ENHANCEMENT_FILE = "missions/software-dev/enhancements/spdd-plan.step-enhancement.yaml";
    private static final String FRAGMENT_REASONS = "missions/software-dev/enhancements/spdd-plan.prompt-fragment.md";
    private static final String FRAGMENT_CANVAS = "missions/software-dev/enhancements/spdd-canvas.prompt-fragment.md";

    /** The enhancing pack of the spdd shape: one enhancement filling two slots, its two fragments and its edge. */
    private void putAnEnhancement() throws IOException {
        put(ENHANCEMENT_FILE, "step-enhancement", """
                schema_version: '1.0'
                id: spdd-plan
                prompt_fragments:
                  - slot: spdd:reasons-block
                    path: spdd-plan.prompt-fragment.md
                  - slot: spdd:canvas
                    path: spdd-canvas.prompt-fragment.md
                """);
        put(FRAGMENT_REASONS, "prompt-fragment", "Fill or update the REASONS canvas while composing the plan.\n");
        put(FRAGMENT_CANVAS, "prompt-fragment", "# Canvas\n\nKeep the canvas beside the plan.\n");
        put("enhancements.graph.yaml", "graph-shard", """
                schema_version: '1.0'
                generated_at: STATIC
                nodes: []
                edges:
                - source: step_enhancement:spdd-plan
                  target: action:software-dev/plan
                  relation: enhances
                """);
    }

    @Test
    void aStepEnhancementIsWrittenWhereItWasReadWithItsFragmentsBesideIt() throws IOException {
        putAnEnhancement();

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes)
                .as("the refused fileName is not the write path of a kind that is not placed by id (A12)")
                .containsEntry(ENHANCEMENT_FILE, new Written(ENHANCEMENT_FILE))
                .containsEntry(FRAGMENT_REASONS, new Written(FRAGMENT_REASONS))
                .containsEntry(FRAGMENT_CANVAS, new Written(FRAGMENT_CANVAS));
        assertThat(outcomes.values()).allSatisfy(outcome -> assertThat(outcome).isInstanceOf(Written.class));
        for (String fragment : List.of(FRAGMENT_REASONS, FRAGMENT_CANVAS)) {
            assertThat(MeaningOfTexts.adr0036()
                            .compareMarkdown(
                                    Files.readString(source.resolve(fragment)), written(outcomes.get(fragment))))
                    .as("the fragment %s is written with its meaning", fragment)
                    .isEmpty();
        }
        assertThat(temp.resolve("out/built-in").resolve(ENHANCEMENT_FILE)).isRegularFile();
        assertThat(temp.resolve("out/built-in").resolve("spdd-plan.step-enhancement.yaml"))
                .as("not at the pack root")
                .doesNotExist();
    }

    @Test
    void aMissingFragmentIsNotWrittenBackAsRead() throws IOException {
        putAnEnhancement();
        Files.delete(source.resolve(FRAGMENT_CANVAS));

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get(ENHANCEMENT_FILE))
                .as("the control: with a fragment gone the enhancement is not written back as read")
                .isInstanceOfSatisfying(
                        Refused.class,
                        refused -> assertThat(refused.reason())
                                .contains("prompt_fragment_invalid")
                                .contains("spdd-canvas.prompt-fragment.md: missing"));
    }

    @Test
    void theKindsNotPlacedByIdAreTheOnesKindBindingsTestSkips() {
        assertThat(DomainRoundTrip.NOT_PLACED_BY_ID).isEqualTo(KindBindingsTest.NOT_PLACED_BY_ID);
    }

    @Test
    void aMissionTypeKeepsItsSubstepsInAuthoredOrderWithEveryField() throws IOException {
        // FR-004: the substeps are a flat list read and written in authored order, every field kept (ADR-0036).
        put("missions/rx/rx.mission-type.yaml", "mission-type", """
                schema_version: '1.0'
                id: rx
                title: Rx
                description: A mission type.
                steps:
                - id: a
                  title: A
                  substeps:
                  - id: zeta
                    description: Load the context
                    command: spec-kitty charter context --action a --json
                    inputs:
                    - flag: --action
                      source: action
                    - flag: --mission
                      source: mission_slug
                      optional: true
                  - id: alpha
                    description: Apply the tactic
                    delegates_to:
                      kind: tactic
                      candidates:
                      - refactoring-inline-temp
                      - base::tdd
                    guidance: Prefer the smallest change.
                """);
        put("mission_type.graph.yaml", "graph-shard", """
                schema_version: '1.0'
                generated_at: STATIC
                generated_by: drg-migration-v1
                nodes: []
                edges:
                - source: mission_type:rx
                  target: action:rx/a
                  relation: requires
                - source: action:rx/a
                  target: tactic:refactoring-inline-temp
                  relation: scope
                - source: action:rx/a
                  target: base::tactic:tdd
                  relation: scope
                """);

        String written = written(roundTrip(new YamlSerializationStrategy()).get("missions/rx/rx.mission-type.yaml"));

        assertThat(written)
                .containsSubsequence(
                        "- id: zeta",
                        "command: spec-kitty charter context --action a --json",
                        "- flag: --action",
                        "optional: true",
                        "- id: alpha",
                        "kind: tactic",
                        "- refactoring-inline-temp",
                        "- base::tdd",
                        "guidance: Prefer the smallest change.");
    }

    @Test
    void theWrittenShardKeepsItsWriterAndItsEdge() throws IOException {
        String shard = written(roundTrip(new YamlSerializationStrategy()).get("tactic.graph.yaml"));

        assertThat(shard).contains("generated_by: drg-migration-v1").contains("relation: requires");
        assertThat(GraphDocumentReader.read(shard, GraphDocumentReader.Shape.SHARD, "tactic.graph.yaml"))
                .isInstanceOf(FileRead.Read.class);
    }

    @Test
    void aShardWithNodeFieldsAndATensionBesideARequiresRoundTripsWithItsMeaning() throws IOException {
        // #235 and #236 on the production path: provenance and a tension's condition appear in no pinned shard.
        String source = """
                schema_version: '1.0'
                generated_at: STATIC
                nodes:
                - urn: directive:a
                  kind: directive
                  label: A
                  provenance: imported
                  tags:
                  - b
                  - a
                - urn: directive:b
                  kind: directive
                edges:
                - source: directive:a
                  target: directive:b
                  relation: tension
                  when: a change grows beyond its goal
                  reason: both stay valid
                - source: directive:b
                  target: directive:a
                  relation: requires
                  reason: b builds on a
                """;
        put("directive.graph.yaml", "graph-shard", source);

        String written = written(roundTrip(new YamlSerializationStrategy()).get("directive.graph.yaml"));

        MeaningOfTexts comparator = MeaningOfTexts.adr0036();
        assertThat(comparator.compareTexts("graph-shard", source, written)).isEmpty();
        // Positive controls on the same fixture: the comparator sees a swapped tag order and a lost tension.
        assertThat(comparator.compareTexts("graph-shard", source, written.replace("  - b\n  - a\n", "  - a\n  - b\n")))
                .isPresent();
        assertThat(comparator.compareTexts(
                        "graph-shard", source, written.replace("relation: tension", "relation: refines")))
                .isPresent();
    }

    @Test
    void theReadBackComparesRelationshipsFieldByFieldWhereRelationshipEqualityIsOnlyTheSlot() {
        Urn a = new Urn(NodeKind.DIRECTIVE, "a");
        Urn b = new Urn(NodeKind.DIRECTIVE, "b");
        DoctrineGraph withReason = new DoctrineGraph(
                List.of(), List.of(Relationship.of(b, a, RelationType.REQUIRES, Optional.empty(), Optional.of("r"))));
        DoctrineGraph withoutReason =
                new DoctrineGraph(List.of(), List.of(Relationship.of(b, a, RelationType.REQUIRES)));
        DoctrineGraph otherType = new DoctrineGraph(
                List.of(), List.of(Relationship.of(b, a, RelationType.SUGGESTS, Optional.empty(), Optional.of("r"))));

        // Relationship equality is the slot, so graph equality cannot see these losses; the read-back does.
        assertThat(withReason).isEqualTo(withoutReason);
        assertThat(DomainRoundTrip.sameGraph(withReason, withoutReason)).isFalse();
        assertThat(DomainRoundTrip.sameGraph(withReason, otherType)).isFalse();
        assertThat(DomainRoundTrip.sameGraph(withReason, withReason)).isTrue();
        assertThat(DomainRoundTrip.sameGraph(
                        withReason,
                        new DoctrineGraph(
                                withReason.nodes(),
                                List.of(
                                        withReason.relationships().getFirst(),
                                        Relationship.of(a, b, RelationType.TENSION)))))
                .isFalse();
        // A lost pack qualifier is a lost field too (ADR-0036): the read-back compares fromPack and toPack.
        DoctrineGraph qualified = new DoctrineGraph(
                List.of(),
                List.of(Relationship.of(
                        b,
                        Optional.empty(),
                        a,
                        Optional.of("base"),
                        RelationType.REQUIRES,
                        Optional.empty(),
                        Optional.of("r"))));
        assertThat(qualified).isEqualTo(withReason);
        assertThat(DomainRoundTrip.sameGraph(withReason, qualified)).isFalse();
    }

    @Test
    void aFieldOutsideTheSchemaIsRefusedAndNamedWhileSiblingsAreWritten() throws IOException {
        put("tactics/refactoring/refactoring-inline-temp.tactic.yaml", "tactic", TACTIC + "x_unknown: 1\n");

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"))
                .isInstanceOfSatisfying(
                        Refused.class, refused -> assertThat(refused.reason()).contains("x_unknown"));
        assertThat(outcomes.get("directives/018-doctrine-versioning-requirement.directive.yaml"))
                .isInstanceOf(Written.class);
    }

    @Test
    void twoFilesDeclaringOneIdAreRefused() throws IOException {
        put("tactics/copy.tactic.yaml", "tactic", TACTIC);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("tactics/copy.tactic.yaml"))
                .isInstanceOfSatisfying(
                        Refused.class, refused -> assertThat(refused.reason()).contains("same id"));
    }

    @Test
    void aBrokenDescriptorRefusesThePackInsteadOfAbortingTheGate() throws IOException {
        put("pack.yaml", "pack-descriptor", "pack_id: [unclosed\n");

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("pack.yaml")).isInstanceOf(Refused.class);
        assertThat(outcomes.get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"))
                .isInstanceOfSatisfying(
                        Refused.class, refused -> assertThat(refused.reason()).contains("does not assemble"));
        assertThat(outcomes.get("tactic.graph.yaml")).isInstanceOf(Written.class);
    }

    /** Positive control: a writer that loses a field still yields a written file, and the loss is in that file. */
    @Test
    void aLossyWriterIsVisibleInTheWrittenFile() throws IOException {
        SerializationStrategy lossy = new LossyTacticWriter(new YamlSerializationStrategy());

        String tactic = written(roundTrip(lossy).get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"));

        assertThat(TACTIC).contains("purpose:");
        assertThat(tactic).doesNotContain("purpose:").contains("id: refactoring-inline-temp");
    }

    // ---- #476: the mutability policy file -----------------------------------------------------------------------

    private static final String POLICY = """
            # Comments and key order are formatting (ADR-0036); the levels are the meaning.
            schema_version: 1
            artifacts:
              directive:DIRECTIVE_018: locked
              agent_profile:generic-agent: locked
            kind_defaults:
              tactic: extendable
            """;

    @Test
    void aPolicyTheDescriptorNamesIsWrittenInPlaceWithItsMeaning() throws IOException {
        put("pack.yaml", "pack-descriptor", PACK_YAML + "mutability_policy: policy.yaml\n");
        put("policy.yaml", "policy", POLICY);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("policy.yaml")).isEqualTo(new Written("policy.yaml"));
        assertThat(PolicyYaml.read(written(outcomes.get("policy.yaml")))).isEqualTo(PolicyYaml.read(POLICY));
        assertThat(outcomes.values()).allSatisfy(outcome -> assertThat(outcome).isInstanceOf(Written.class));
    }

    @Test
    void aSourcePolicyThatCannotBeReadRefusesThePolicyFileAlone() throws IOException {
        put("pack.yaml", "pack-descriptor", PACK_YAML + "mutability_policy: policy.yaml\n");
        put("policy.yaml", "policy", "schema_version: 1\nroles: {implementer: locked}\n");

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("policy.yaml"))
                .isInstanceOfSatisfying(
                        Refused.class,
                        refused -> assertThat(refused.reason())
                                .contains("names mutability_policy policy.yaml")
                                .contains("roles"));
        Map<String, Outcome> others = new TreeMap<>(outcomes);
        others.remove("policy.yaml");
        others.remove("pack.yaml");
        assertThat(others.values())
                .as("every artifact is still written")
                .allSatisfy(outcome -> assertThat(outcome).isInstanceOf(Written.class));
    }

    @Test
    void aPolicyFileTheDescriptorDoesNotNameIsRefusedAsNotWritten() throws IOException {
        put("policy.yaml", "policy", POLICY);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("policy.yaml"))
                .isEqualTo(new Refused("not written: the descriptor names no mutability_policy policy.yaml"));
    }

    @Test
    void theSourcePackIsLeftUnchanged() throws IOException {
        Map<String, String> before = digests(source);

        roundTrip(new YamlSerializationStrategy());

        assertThat(digests(source)).isEqualTo(before);
    }

    @Test
    void theAdapterModelsEveryBoundKindAndThePackLevelFiles() {
        Set<String> expected = new HashSet<>(Set.of(
                "pack-descriptor",
                "graph-shard",
                "org-fragment", // #509
                "asset-payload",
                "template",
                "preset",
                "pack-manifest",
                "pack-document",
                "policy",
                "facets")); // I-1
        KindBindings.all().forEach(binding -> expected.add(binding.schemaName()));
        assertThat(new DomainRoundTrip(new YamlSerializationStrategy()).modelledKinds())
                .isEqualTo(expected);
    }

    // ---- #193: asset sidecars, asset files and templates -------------------------------------------------------

    private static final byte[] LOGO = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, (byte) 0xFF};
    private static final String LOGO_SIDECAR = """
            id: pack-logo
            mime: image/png
            path: logo.png
            title: The pack's logo
            """;

    private void putBytes(String path, String kind, byte[] bytes) throws IOException {
        Path file = source.resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
        kinds.put(path, kind);
    }

    @Test
    void anAssetFileWithAndWithoutASidecarAndATemplateAreWrittenInPlaceByteForByte() throws IOException {
        byte[] lint = "print('lint')\r\nno final newline".getBytes(StandardCharsets.UTF_8);
        byte[] minutes = "---\ntitle: Minutes\n---\n# Minutes\n".getBytes(StandardCharsets.UTF_8);
        putBytes("assets/logo.png", "asset-payload", LOGO);
        put("assets/logo.png.asset.yaml", "asset", LOGO_SIDECAR);
        putBytes("assets/tools/lint.py", "asset-payload", lint);
        putBytes("templates/writing/minutes.md", "template", minutes);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("assets/logo.png")).isEqualTo(new Written("assets/logo.png"));
        assertThat(outcomes.get("assets/tools/lint.py")).isEqualTo(new Written("assets/tools/lint.py"));
        assertThat(outcomes.get("templates/writing/minutes.md")).isEqualTo(new Written("templates/writing/minutes.md"));
        assertThat(outcomes.get("assets/logo.png.asset.yaml")).isEqualTo(new Written("pack-logo.asset.yaml"));
        Path out = temp.resolve("out/built-in");
        assertThat(Files.readAllBytes(out.resolve("assets/logo.png"))).isEqualTo(LOGO);
        assertThat(Files.readAllBytes(out.resolve("assets/tools/lint.py"))).isEqualTo(lint);
        assertThat(Files.readAllBytes(out.resolve("templates/writing/minutes.md")))
                .isEqualTo(minutes);
    }

    @Test
    void aSidecarWhosePayloadIsMissingIsRefusedWithTheStoresExactReason() throws IOException {
        put("assets/logo.png.asset.yaml", "asset", LOGO_SIDECAR.replace("path: logo.png", "path: assets/logo.png"));
        putBytes("assets/logo.png", "asset-payload", LOGO);

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("assets/logo.png.asset.yaml"))
                .isEqualTo(new Refused("payload assets/assets/logo.png does not exist"));
        assertThat(outcomes.get("assets/logo.png")).isEqualTo(new Written("assets/logo.png"));
        assertThat(outcomes.get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"))
                .isInstanceOf(Written.class);
    }

    // ---- presets (#195) ------------------------------------------------------------------------

    private static final String PRESET = """
            schema_version: '1.0'
            id: p
            description: d
            activated_tactics:
              - id: t
                must_have: true
            """;

    @Test
    void aPresetIsWrittenInPlaceAndABrokenOneIsRefusedWithTheStoresExactReasons() throws IOException {
        put("presets/p.yaml", "preset", PRESET);
        put(
                "presets/q.yaml",
                "preset",
                "name: q\nschema_version: '1.0'\nid: q\ndescription: d\nmission_type_activations:\n  - plan\n");

        Map<String, Outcome> outcomes = roundTrip(new YamlSerializationStrategy());

        assertThat(outcomes.get("presets/p.yaml")).isEqualTo(new Written("presets/p.yaml"));
        assertThat(MeaningOfTexts.adr0036().compareTexts("preset", PRESET, written(outcomes.get("presets/p.yaml"))))
                .isEmpty();
        assertThat(outcomes.get("presets/q.yaml"))
                .isEqualTo(new Refused("unknown key 'name'; unknown key 'mission_type_activations'"));
        assertThat(outcomes.get("tactics/refactoring/refactoring-inline-temp.tactic.yaml"))
                .isInstanceOf(Written.class);
    }

    @Test
    void aPresetTheWriterBreaksIsRefusedOnReadBack() throws IOException {
        put("presets/p.yaml", "preset", PRESET);

        Map<String, Outcome> faithful = roundTrip(new YamlSerializationStrategy());
        Map<String, Outcome> broken = new DomainRoundTrip(new PresetBreakingWriter(new YamlSerializationStrategy()))
                .roundTrip(BUILT_IN, source, temp.resolve("broken/built-in"), kinds);

        assertThat(faithful.get("presets/p.yaml")).isEqualTo(new Written("presets/p.yaml"));
        assertThat(broken.get("presets/p.yaml")).isEqualTo(new Refused("read-back: unknown key 'surplus'"));
    }

    /** The save hook of the gate's byte controls: what is written is the hook's pack, not the loaded one. */
    @Test
    void theSaveWritesThePackTheHookReturns() throws IOException {
        putBytes("assets/logo.png", "asset-payload", LOGO);
        DomainRoundTrip emptied = new DomainRoundTrip(
                new YamlSerializationStrategy(),
                pack -> Pack.builder()
                        .id(pack.id())
                        .descriptor(pack.descriptor())
                        .assetFile(new AssetFile("logo.png", Payload.of(new byte[0])))
                        .build());

        Map<String, Outcome> outcomes = emptied.roundTrip(BUILT_IN, source, temp.resolve("out/built-in"), kinds);

        assertThat(outcomes.get("assets/logo.png")).isEqualTo(new Written("assets/logo.png"));
        assertThat(Files.readAllBytes(temp.resolve("out/built-in/assets/logo.png")))
                .isEmpty();
    }

    private static Map<String, String> digests(Path root) throws IOException {
        Map<String, String> digests = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                digests.put(root.relativize(file).toString(), sha256(Files.readAllBytes(file)));
            }
        }
        return digests;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Writes tactics without their {@code purpose} line; everything else is delegated unchanged. */
    private record LossyTacticWriter(SerializationStrategy delegate) implements SerializationStrategy {

        @Override
        public <D> String write(KindBinding<D, ?> kind, D dso) {
            String text = delegate.write(kind, dso);
            if (kind.kind() != ArtifactKind.TACTIC) {
                return text;
            }
            return text.lines()
                    .filter(line -> !line.startsWith("purpose:"))
                    .reduce("", (joined, line) -> joined + line + "\n");
        }

        @Override
        public <D> FileRead<D> read(KindBinding<D, ?> kind, String text, String file) {
            return delegate.read(kind, text, file);
        }

        @Override
        public String writeDescriptor(PackDescriptorDso descriptor) {
            return delegate.writeDescriptor(descriptor);
        }

        @Override
        public FileRead<PackDescriptorDso> readDescriptor(String text) {
            return delegate.readDescriptor(text);
        }

        @Override
        public String writeGraph(GraphDocument document) {
            return delegate.writeGraph(document);
        }

        @Override
        public FileRead<GraphDocument> readGraph(String text, GraphDocumentReader.Shape shape, String file) {
            return delegate.readGraph(text, shape, file);
        }

        @Override
        public String writePreset(PresetDso preset) {
            return delegate.writePreset(preset);
        }

        @Override
        public FileRead<PresetDso> readPreset(String text, String file) {
            return delegate.readPreset(text, file);
        }

        @Override
        public String writeManifest(PackManifestDso manifest) {
            return delegate.writeManifest(manifest);
        }

        @Override
        public FileRead<PackManifestDso> readManifest(String text, String file) {
            return delegate.readManifest(text, file);
        }
    }

    /** A writer that adds a key the preset schema does not declare: the read-back control of the preset branch. */
    private record PresetBreakingWriter(SerializationStrategy delegate) implements SerializationStrategy {

        @Override
        public <D> String write(KindBinding<D, ?> kind, D dso) {
            return delegate.write(kind, dso);
        }

        @Override
        public <D> FileRead<D> read(KindBinding<D, ?> kind, String text, String file) {
            return delegate.read(kind, text, file);
        }

        @Override
        public String writeDescriptor(PackDescriptorDso descriptor) {
            return delegate.writeDescriptor(descriptor);
        }

        @Override
        public FileRead<PackDescriptorDso> readDescriptor(String text) {
            return delegate.readDescriptor(text);
        }

        @Override
        public String writeGraph(GraphDocument document) {
            return delegate.writeGraph(document);
        }

        @Override
        public FileRead<GraphDocument> readGraph(String text, GraphDocumentReader.Shape shape, String file) {
            return delegate.readGraph(text, shape, file);
        }

        @Override
        public String writePreset(PresetDso preset) {
            return delegate.writePreset(preset) + "surplus: 1\n";
        }

        @Override
        public FileRead<PresetDso> readPreset(String text, String file) {
            return delegate.readPreset(text, file);
        }

        @Override
        public String writeManifest(PackManifestDso manifest) {
            return delegate.writeManifest(manifest);
        }

        @Override
        public FileRead<PackManifestDso> readManifest(String text, String file) {
            return delegate.readManifest(text, file);
        }
    }
}
