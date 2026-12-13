package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.guidance.Allowances;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Consideration;
import ai.speckitty.charter.kernel.domain.guidance.Considerations;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.fixtures.LanguageApplicability;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The fidelity bar of the doctrine kinds is DSO-record equality: {@code read(write(dso))} equals {@code dso}. The
 * styleguide fixture carries the hard cases: mixed scalar types, a nested seq/map, a present-empty map and an
 * explicit null, none of which may be coerced or dropped.
 */
class DoctrineRoundTripTest {

    private static final String FILE = "x.yaml";
    private final SerializationStrategy yaml = new YamlSerializationStrategy();

    private static <T> T read(FileRead<T> result) {
        return switch (result) {
            case FileRead.Read<T> ok -> ok.value();
            default -> throw new AssertionError("expected a clean read but got " + result);
        };
    }

    @Test
    void aDirectiveSurvivesTheRoundTrip() {
        DirectiveDso dso = new DirectiveDso(
                "DIRECTIVE_001",
                "1.0",
                "Title",
                "Intent",
                "lenient-adherence",
                Optional.of("global"),
                List.of("rule", "other", "rule"),
                List.of("criterion"),
                new Allowances.Specified(List.of("allowance")),
                Guidance.NONE);

        assertThat(read(yaml.read(DirectiveBinding.INSTANCE, yaml.write(DirectiveBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    /** Guidance carrying every shape: a qualified and a bare facet, both modes, sections and every entry field. */
    private static Guidance fullGuidance() {
        Map<Considerations.Section, List<Consideration>> sections = new LinkedHashMap<>();
        sections.put(
                Considerations.Section.RESISTING_FORCES,
                List.of(new Consideration(
                        "Legacy readers resist the change",
                        Optional.of(Consideration.Basis.SOURCE_STATED),
                        Optional.of("book p. 12"),
                        Optional.of("legacy-readers"),
                        List.of(),
                        Optional.empty())));
        sections.put(
                Considerations.Section.CONTRAINDICATIONS,
                List.of(new Consideration(
                        "Adapt the gate in a regulated domain",
                        Optional.of(Consideration.Basis.DERIVED),
                        Optional.empty(),
                        Optional.of("ci-regulated"),
                        List.of(),
                        Optional.empty())));
        sections.put(
                Considerations.Section.MITIGATIONS,
                List.of(new Consideration(
                        "Stage the reader swap",
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of("legacy-readers"),
                        Optional.of("tactic:staged-swap"))));
        return new Guidance(
                List.of(
                        new ApplicabilityCondition(
                                FacetReference.parse("facets::activity"),
                                ApplicabilityCondition.Mode.ANY_OF,
                                List.of("implementation", "review")),
                        new ApplicabilityCondition(
                                FacetReference.parse("medium"),
                                ApplicabilityCondition.Mode.NONE_OF,
                                List.of("slides"))),
                new Considerations(sections));
    }

    @Test
    void aDirectiveKeepsItsGuidanceAndItsDeclarationOfNoAllowance() {
        DirectiveDso dso = new DirectiveDso(
                "D",
                "1.0",
                "T",
                "I",
                "required",
                Optional.empty(),
                List.of(),
                List.of(),
                new Allowances.NoneDeclared(Optional.of("No case known that warrants one"), Optional.empty()),
                fullGuidance());

        assertThat(read(yaml.read(DirectiveBinding.INSTANCE, yaml.write(DirectiveBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    @Test
    void anEmptyDeclarationOfNoAllowanceStaysApartFromOmitted() {
        DirectiveDso dso = new DirectiveDso(
                "D",
                "1.0",
                "T",
                "I",
                "required",
                Optional.empty(),
                List.of(),
                List.of(),
                new Allowances.NoneDeclared(Optional.empty(), Optional.empty()),
                Guidance.NONE);

        assertThat(read(yaml.read(DirectiveBinding.INSTANCE, yaml.write(DirectiveBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    @Test
    void aTacticAndAStyleguideKeepTheirGuidance() {
        TacticDso tactic = new TacticDso(
                "t",
                "1.0",
                "Tactic",
                List.of(new TacticDso.Step("Step", Optional.empty(), List.of())),
                Optional.empty(),
                Optional.empty(),
                List.of(),
                fullGuidance());
        StyleguideDso styleguide = new StyleguideDso(
                "s",
                "1.0",
                "Styleguide",
                "code",
                List.of(new PrincipleDso("p", "A principle.")),
                List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                fullGuidance());

        assertThat(read(yaml.read(TacticBinding.INSTANCE, yaml.write(TacticBinding.INSTANCE, tactic), FILE)))
                .isEqualTo(tactic);
        assertThat(read(yaml.read(
                        StyleguideBinding.INSTANCE, yaml.write(StyleguideBinding.INSTANCE, styleguide), FILE)))
                .isEqualTo(styleguide);
    }

    @Test
    void aMinimalDirectiveNormalizesAbsentListsToEmpty() {
        DirectiveDso dso = new DirectiveDso(
                "D",
                "1.0",
                "T",
                "I",
                "advisory",
                Optional.empty(),
                List.of(),
                List.of(),
                Allowances.UNSPECIFIED,
                Guidance.NONE);

        assertThat(read(yaml.read(DirectiveBinding.INSTANCE, yaml.write(DirectiveBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    @Test
    void aStyleguideKeepsToolingOrderAndEveryConfigValueType() {
        Map<String, ConfigValue> lint = new LinkedHashMap<>();
        lint.put("limit", ConfigValue.of(42));
        lint.put("ratio", ConfigValue.of(new java.math.BigDecimal("1.5")));
        lint.put("required", ConfigValue.of(true));
        lint.put("quotedNumber", ConfigValue.of("42"));
        lint.put("nothing", ConfigValue.of(null));
        lint.put("emptyMap", ConfigValue.of(new LinkedHashMap<String, Object>()));
        lint.put("list", ConfigValue.of(List.of("a", 2, Map.of("k", "v"), List.of("nested"))));
        Map<String, String> tooling = new LinkedHashMap<>();
        tooling.put("zeta", "z");
        tooling.put("alpha", "a");
        StyleguideDso dso = new StyleguideDso(
                "sg-1",
                "1.0",
                "Title",
                "code",
                List.of(new PrincipleDso("p1", "First."), new PrincipleDso("p2", "Second.")),
                List.of(
                        new StyleguideDso.Pattern("n", "d", Optional.of("bad"), Optional.of("good")),
                        new StyleguideDso.Pattern("m", "e", Optional.empty(), Optional.empty())),
                Optional.of(tooling),
                Optional.of("quality"),
                Optional.of(new ConfigValue.Mapping(new LinkedHashMap<>(lint))),
                LanguageApplicability.guidance("java"));

        StyleguideDso back =
                read(yaml.read(StyleguideBinding.INSTANCE, yaml.write(StyleguideBinding.INSTANCE, dso), FILE));

        assertThat(back).isEqualTo(dso);
        assertThat(back.tooling().orElseThrow().keySet()).containsExactly("zeta", "alpha");
        // DSO record equality uses Map.equals for the nested mapping, which is order-insensitive, so the
        // isEqualTo above would not catch a reader/writer that reordered structural_lint_config keys. Pin the
        // authored key sequence explicitly, as tooling already does.
        assertThat(((ConfigValue.Mapping) back.structuralLintConfig().orElseThrow())
                        .entries()
                        .keySet())
                .containsExactly("limit", "ratio", "required", "quotedNumber", "nothing", "emptyMap", "list");
    }

    @Test
    void presentEmptyAndAbsentOptionalsStayDistinct() {
        StyleguideDso present = styleguide(Optional.of(Map.of()), Optional.of(ConfigValue.of(new LinkedHashMap<>())));
        StyleguideDso absent = styleguide(Optional.empty(), Optional.empty());

        assertThat(read(yaml.read(StyleguideBinding.INSTANCE, yaml.write(StyleguideBinding.INSTANCE, present), FILE)))
                .isEqualTo(present);
        assertThat(read(yaml.read(StyleguideBinding.INSTANCE, yaml.write(StyleguideBinding.INSTANCE, absent), FILE)))
                .isEqualTo(absent);
        assertThat(present).isNotEqualTo(absent);
    }

    @Test
    void aParadigmSurvivesTheRoundTrip() {
        ParadigmDso dso = new ParadigmDso("para-1", "1.0", "Name", "Summary");

        assertThat(read(yaml.read(ParadigmBinding.INSTANCE, yaml.write(ParadigmBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    @Test
    void aParadigmWithPrinciplesSurvivesTheRoundTripInOrder() {
        ParadigmDso dso = new ParadigmDso(
                "para-1",
                "1.0",
                "Name",
                "Summary",
                List.of(new PrincipleDso("Isolated", "One test."), new PrincipleDso("Fast", "Quick.")));

        assertThat(read(yaml.read(ParadigmBinding.INSTANCE, yaml.write(ParadigmBinding.INSTANCE, dso), FILE)))
                .isEqualTo(dso);
    }

    /** ADR-0067: the principles item is closed, the list has at least one item and no cap, and the caps are schema caps. */
    @Test
    void paradigmPrinciplesFollowTheSchemaWhileTheWellFormedControlReadsClean() {
        String pa = "id: p\nschema_version: '1.0'\nname: N\nsummary: S\n";
        String good = pa + "principles:\n- name: Fast\n  description: Tests run quickly.\n";

        assertThat(yaml.read(ParadigmBinding.INSTANCE, good, FILE)).isInstanceOf(FileRead.Read.class);
        for (String bad : List.of(
                pa + "principles: []\n",
                good + "  surprise: 1\n",
                pa + "principles:\n- name: Fast\n",
                pa + "principles:\n- name: ''\n  description: d\n",
                pa + "principles:\n- name: " + "n".repeat(65) + "\n  description: d\n",
                pa + "principles:\n- name: n\n  description: " + "d".repeat(256) + "\n")) {
            assertThat(yaml.read(ParadigmBinding.INSTANCE, bad, FILE)).as(bad).isInstanceOf(FileRead.Unreadable.class);
        }
        StringBuilder forty = new StringBuilder(pa + "principles:\n");
        for (int i = 1; i <= 40; i++) {
            forty.append("- name: P").append(i).append("\n  description: d\n");
        }
        assertThat(yaml.read(ParadigmBinding.INSTANCE, forty.toString(), FILE))
                .as("no count cap (ADR-0067 decision 4)")
                .isInstanceOf(FileRead.Read.class);
    }

    /** ADR-0067 decision 5: a repeated name is a uniqueItems violation at the repeated item, for both kinds. */
    @Test
    void aRepeatedPrincipleNameIsUnreadableWithAPointerWhileDistinctNamesReadClean() {
        String pa = "id: p\nschema_version: '1.0'\nname: N\nsummary: S\n";
        String sg = "id: s\nschema_version: '1.0'\ntitle: T\nscope: code\n";
        String distinct = "principles:\n- name: Fast\n  description: d\n- name: Isolated\n  description: d\n";
        String repeated = "principles:\n- name: Fast\n  description: d\n- name: ' fast '\n  description: d\n";

        assertThat(yaml.read(ParadigmBinding.INSTANCE, pa + distinct, FILE)).isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(StyleguideBinding.INSTANCE, sg + distinct, FILE)).isInstanceOf(FileRead.Read.class);
        for (FileRead<?> read : List.of(
                yaml.read(ParadigmBinding.INSTANCE, pa + repeated, FILE),
                yaml.read(StyleguideBinding.INSTANCE, sg + repeated, FILE))) {
            assertThat(read).isInstanceOf(FileRead.Unreadable.class);
            var violation = ((FileRead.Unreadable<?>) read).violations().getFirst();
            assertThat(violation.keyword()).isEqualTo("uniqueItems");
            assertThat(violation.pointer()).containsExactly("principles", "1", "name");
        }
    }

    /** ADR-0067 decision 2: a styleguide principle is the named element; a plain string is invalid content. */
    @Test
    void aPlainStringStyleguidePrincipleIsUnreadable() {
        String sg = "id: s\nschema_version: '1.0'\ntitle: T\nscope: code\n";

        assertThat(yaml.read(StyleguideBinding.INSTANCE, sg + "principles: [{name: p, description: d}]\n", FILE))
                .isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(StyleguideBinding.INSTANCE, sg + "principles: [p]\n", FILE))
                .isInstanceOf(FileRead.Unreadable.class);
    }

    /** ADR-0069: a profile declares role and optional alt-roles; anything else is invalid content. */
    @Test
    void profileRolesFollowTheSchemaWhileTheCanonicalShapeReadsClean() {
        String head = "profile-id: p\nname: P\npurpose: Do.\nspecialization:\n  primary-focus: F\n";
        for (String good : List.of(head + "role: implementer\n", head + "role: implementer\nalt-roles: [reviewer]\n")) {
            assertThat(yaml.read(AgentProfileBinding.INSTANCE, good, FILE))
                    .as(good)
                    .isInstanceOf(FileRead.Read.class);
        }
        for (String bad : List.of(
                head,
                head + "roles: [implementer]\n",
                head + "role: implementer\nroles: [implementer]\n",
                head + "alt-roles: [reviewer]\n",
                head + "role: implementer\nalt-roles: []\n",
                head + "role: implementer\nalt-roles: [reviewer, reviewer]\n",
                head + "role: " + "r".repeat(65) + "\n",
                head + "role: qa_lead\n",
                head + "role: Implementer\n")) {
            assertThat(yaml.read(AgentProfileBinding.INSTANCE, bad, FILE))
                    .as(bad)
                    .isInstanceOf(FileRead.Unreadable.class);
        }
    }

    /** ADR-0069 decision 3: an alt-role repeating the role is a uniqueItems violation at the alt-role. */
    @Test
    void anAltRoleRepeatingTheRoleIsUnreadableWithAPointer() {
        String head = "profile-id: p\nname: P\npurpose: Do.\nspecialization:\n  primary-focus: F\nrole: implementer\n";

        assertThat(yaml.read(AgentProfileBinding.INSTANCE, head + "alt-roles: [reviewer]\n", FILE))
                .isInstanceOf(FileRead.Read.class);
        FileRead<AgentProfileDso> read =
                yaml.read(AgentProfileBinding.INSTANCE, head + "alt-roles: [reviewer, implementer]\n", FILE);
        assertThat(read).isInstanceOf(FileRead.Unreadable.class);
        var violation =
                ((FileRead.Unreadable<AgentProfileDso>) read).violations().getFirst();
        assertThat(violation.keyword()).isEqualTo("uniqueItems");
        assertThat(violation.pointer()).containsExactly("alt-roles", "1");
    }

    @Test
    void aMitigationAddressingAnUnknownIdIsUnreadableAtTheAddress() {
        String head = """
                id: D
                schema_version: '1.0'
                title: T
                intent: I
                enforcement: advisory
                considerations:
                  disadvantages:
                    - {text: Slow, id: slow}
                  mitigations:
                """;

        assertThat(yaml.read(DirectiveBinding.INSTANCE, head + "    - {text: Cache, addresses: [slow]}\n", FILE))
                .isInstanceOf(FileRead.Read.class);
        FileRead<DirectiveDso> read =
                yaml.read(DirectiveBinding.INSTANCE, head + "    - {text: Cache, addresses: [slow, fast]}\n", FILE);
        assertThat(read).isInstanceOf(FileRead.Unreadable.class);
        var violation = ((FileRead.Unreadable<DirectiveDso>) read).violations().getFirst();
        assertThat(violation.pointer()).containsExactly("considerations", "mitigations", "0", "addresses", "1");
        assertThat(violation.args().get(Wording.REASON)).asString().startsWith("considerations_reference_unknown");
    }

    @Test
    void aConsiderationWithNoTextIsUnreadableNotAnException() {
        String head = """
                id: D
                schema_version: '1.0'
                title: T
                intent: I
                enforcement: advisory
                considerations:
                  rationale:
                """;

        assertThat(yaml.read(DirectiveBinding.INSTANCE, head + "    - {text: Because}\n", FILE))
                .isInstanceOf(FileRead.Read.class);
        // a blank text, and one of Unicode spaces that the schema's \S lets through and the model refuses
        for (String text : List.of("'  '", "'\u2003'")) {
            assertThat(yaml.read(DirectiveBinding.INSTANCE, head + "    - {text: " + text + "}\n", FILE))
                    .isInstanceOf(FileRead.Unreadable.class);
        }
    }

    @Test
    void allowancesAreAListOrADeclarationOfNoneNeverBoth() {
        String head = """
                id: D
                schema_version: '1.0'
                title: T
                intent: I
                enforcement: advisory
                """;

        assertThat(yaml.read(
                        DirectiveBinding.INSTANCE, head + "explicit_allowances: {none_declared: {note: n}}\n", FILE))
                .isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(DirectiveBinding.INSTANCE, head + "explicit_allowances: []\n", FILE))
                .as("an empty list is no spelling of unspecified: leave the member out")
                .isInstanceOf(FileRead.Unreadable.class);
        assertThat(yaml.read(
                        DirectiveBinding.INSTANCE,
                        head + "explicit_allowances: {none_declared: {}, extra: [waive]}\n",
                        FILE))
                .isInstanceOf(FileRead.Unreadable.class);
        assertThat(yaml.read(
                        DirectiveBinding.INSTANCE,
                        head.replace("advisory", "lenient-adherence") + "explicit_allowances: {none_declared: {}}\n",
                        FILE))
                .as("lenient adherence needs listed allowances")
                .isInstanceOf(FileRead.Unreadable.class);
    }

    /** FR-016: the schemas are closed-world; the control proves the same fixture reads clean without the stray key. */
    @Test
    void anUnknownTopLevelKeyIsUnreadableWhileTheKnownKeyControlReadsClean() {
        String clean = "id: D\nschema_version: '1.0'\ntitle: T\nintent: I\nenforcement: advisory\n";

        assertThat(yaml.read(DirectiveBinding.INSTANCE, clean, FILE)).isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(DirectiveBinding.INSTANCE, clean + "surprise: 1\n", FILE))
                .isInstanceOf(FileRead.Unreadable.class);
        String sg = "id: s\nschema_version: '1.0'\ntitle: T\nscope: code\nprinciples: [{name: p, description: p.}]\n";
        assertThat(yaml.read(StyleguideBinding.INSTANCE, sg, FILE)).isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(StyleguideBinding.INSTANCE, sg + "surprise: 1\n", FILE))
                .isInstanceOf(FileRead.Unreadable.class);
        String pa = "id: p\nschema_version: '1.0'\nname: N\nsummary: S\n";
        assertThat(yaml.read(ParadigmBinding.INSTANCE, pa, FILE)).isInstanceOf(FileRead.Read.class);
        assertThat(yaml.read(ParadigmBinding.INSTANCE, pa + "surprise: 1\n", FILE))
                .isInstanceOf(FileRead.Unreadable.class);
    }

    private static StyleguideDso styleguide(Optional<Map<String, String>> tooling, Optional<ConfigValue> lint) {
        return new StyleguideDso(
                "sg",
                "1.0",
                "T",
                "code",
                List.of(new PrincipleDso("p", "A principle.")),
                List.of(),
                tooling,
                Optional.empty(),
                lint,
                Guidance.NONE);
    }
}
