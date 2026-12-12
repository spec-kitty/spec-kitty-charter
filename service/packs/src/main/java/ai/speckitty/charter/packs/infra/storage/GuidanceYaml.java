package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.list;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import ai.speckitty.charter.packs.domain.facets.FacetReference;
import ai.speckitty.charter.packs.domain.guidance.Allowances;
import ai.speckitty.charter.packs.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.packs.domain.guidance.Consideration;
import ai.speckitty.charter.packs.domain.guidance.Considerations;
import ai.speckitty.charter.packs.domain.guidance.Guidance;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The YAML form of what a tactic, directive or styleguide says about where it pertains and how to weigh it (I-1 spec
 * §1.3 to §1.5): {@code applicability}, {@code considerations}, and a directive's {@code explicit_allowances} with its
 * {@code explicit_allowances_none_declared} sibling. The kinds' schemas have validated the fields before these readers
 * run, so a reader maps and never refuses.
 */
final class GuidanceYaml {

    /** The conditions' key. */
    static final String APPLICABILITY = "applicability";

    /** The considerations' key. */
    static final String CONSIDERATIONS = "considerations";

    /** The specified allowances' key. */
    static final String ALLOWANCES = "explicit_allowances";

    /** The none-declared allowances' key (the sibling form, chosen to keep one list field, I-1 spec §1.5). */
    static final String NONE_DECLARED = "explicit_allowances_none_declared";

    private GuidanceYaml() {}

    /**
     * Reads the conditions and considerations an artifact writes.
     *
     * @param root the artifact's mapping
     * @return its guidance; {@link Guidance#NONE} when it writes neither
     */
    static Guidance read(Map<?, ?> root) {
        List<ApplicabilityCondition> conditions = new ArrayList<>();
        for (Object raw : list(root, APPLICABILITY)) {
            if (raw instanceof Map<?, ?> condition) {
                ApplicabilityCondition.Mode mode = condition.containsKey(ApplicabilityCondition.Mode.NONE_OF.token())
                        ? ApplicabilityCondition.Mode.NONE_OF
                        : ApplicabilityCondition.Mode.ANY_OF;
                conditions.add(new ApplicabilityCondition(
                        FacetReference.parse(required(condition, "facet")), mode, strings(condition, mode.token())));
            }
        }
        Map<Considerations.Section, List<Consideration>> sections = new EnumMap<>(Considerations.Section.class);
        if (root.get(CONSIDERATIONS) instanceof Map<?, ?> block) {
            for (Considerations.Section section : Considerations.Section.values()) {
                List<Consideration> entries = new ArrayList<>();
                for (Object raw : list(block, section.token())) {
                    if (raw instanceof Map<?, ?> entry) {
                        entries.add(consideration(entry));
                    }
                }
                sections.put(section, entries);
            }
        }
        return new Guidance(conditions, new Considerations(sections));
    }

    private static Consideration consideration(Map<?, ?> entry) {
        return new Consideration(
                required(entry, "text"),
                optional(entry, "basis").flatMap(Consideration.Basis::fromToken),
                optional(entry, "ref"),
                optional(entry, "id"),
                strings(entry, "addresses"),
                optional(entry, "artefact"));
    }

    /**
     * Writes an artifact's guidance after its other fields: {@code applicability}, then {@code considerations} with its
     * sections in section order, each omitted when empty.
     *
     * @param emitter the artifact's emitter
     * @param guidance its guidance
     * @return the emitter
     */
    static YamlDumpEmitter write(YamlDumpEmitter emitter, Guidance guidance) {
        List<Map<String, Object>> conditions = new ArrayList<>();
        for (ApplicabilityCondition condition : guidance.applicability()) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("facet", condition.facet().written());
            out.put(condition.mode().token(), new ArrayList<Object>(condition.values()));
            conditions.add(out);
        }
        emitter.mappings(APPLICABILITY, conditions);
        if (!guidance.considerations().isEmpty()) {
            Map<String, Object> block = YamlDumpEmitter.mapping();
            guidance.considerations()
                    .sections()
                    .forEach((section, entries) -> block.put(
                            section.token(),
                            entries.stream().map(GuidanceYaml::entry).toList()));
            emitter.present(CONSIDERATIONS, block);
        }
        return emitter;
    }

    private static Map<String, Object> entry(Consideration consideration) {
        Map<String, Object> out = YamlDumpEmitter.mapping();
        YamlDumpEmitter.scalarInto(out, "id", consideration.id());
        out.put("text", consideration.text());
        YamlDumpEmitter.scalarInto(out, "basis", consideration.basis().map(Consideration.Basis::token));
        YamlDumpEmitter.scalarInto(out, "ref", consideration.ref());
        YamlDumpEmitter.stringsInto(out, "addresses", consideration.addresses());
        YamlDumpEmitter.scalarInto(out, "artefact", consideration.artefact());
        return out;
    }

    /**
     * Reads a directive's none-declared allowances marker (D10), as written. The directive's allowances state derives
     * from it and the list ({@code Directive.allowances()}); a non-empty list beside the marker is
     * {@code allowances_state_conflict}, judged by the content rules.
     *
     * @param root the directive's mapping
     * @return the marker, or empty when not written
     */
    static Optional<Allowances.NoneDeclared> noneDeclared(Map<?, ?> root) {
        if (root.get(NONE_DECLARED) instanceof Map<?, ?> marker) {
            return Optional.of(new Allowances.NoneDeclared(optional(marker, "note"), optional(marker, "ref")));
        }
        return Optional.empty();
    }

    /**
     * Writes a directive's none-declared marker, when it has one.
     *
     * @param emitter the directive's emitter
     * @param noneDeclared the marker
     * @return the emitter
     */
    static YamlDumpEmitter writeNoneDeclared(YamlDumpEmitter emitter, Optional<Allowances.NoneDeclared> noneDeclared) {
        noneDeclared.ifPresent(none -> {
            Map<String, Object> marker = YamlDumpEmitter.mapping();
            YamlDumpEmitter.scalarInto(marker, "note", none.note());
            YamlDumpEmitter.scalarInto(marker, "ref", none.ref());
            emitter.present(NONE_DECLARED, marker);
        });
        return emitter;
    }

    /**
     * Whether a directive writes a non-empty list beside the none-declared marker ({@code allowances_state_conflict}).
     *
     * @param root the directive's mapping
     * @return {@code true} when both states are written
     */
    static boolean allowancesConflict(Map<?, ?> root) {
        return !strings(root, ALLOWANCES).isEmpty() && root.get(NONE_DECLARED) instanceof Map<?, ?>;
    }

    /**
     * The considerations of an artifact, or none.
     *
     * @param guidance the artifact's guidance, when it has one
     * @return its considerations
     */
    static Considerations considerationsOf(Optional<Guidance> guidance) {
        return guidance.map(Guidance::considerations).orElse(Considerations.NONE);
    }
    /** The code of a mitigation's {@code addresses} id that no entry of the same considerations block declares. */
    static final String REFERENCE_UNKNOWN = "considerations_reference_unknown";

    /** The code of a directive that lists allowances and also writes the none-declared marker (D10). */
    static final String STATE_CONFLICT = "allowances_state_conflict";

    /**
     * The guidance rules the schema cannot state (ADR-0067 decision 5), each a violation at its pointer whose reason
     * leads with its code: an {@code addresses} id no entry of the block declares
     * ({@value #REFERENCE_UNKNOWN}) and, on a directive, a listed allowance beside the none-declared marker
     * ({@value #STATE_CONFLICT}).
     *
     * @param root the schema-valid root mapping
     * @param file the pack-relative file
     * @param directive whether the artifact is a directive, the one kind with allowances
     * @return the violations, by section then position
     */
    static List<SchemaViolation> rules(Map<?, ?> root, String file, boolean directive) {
        List<SchemaViolation> violations = new ArrayList<>();
        if (root.get(CONSIDERATIONS) instanceof Map<?, ?> block) {
            Set<String> ids = new HashSet<>();
            block.values()
                    .forEach(entries -> entries(entries).forEach(entry -> {
                        if (entry.get("id") instanceof String id) {
                            ids.add(id);
                        }
                    }));
            for (Considerations.Section section : Considerations.Section.values()) {
                List<Map<?, ?>> entries = entries(block.get(section.token()));
                for (int i = 0; i < entries.size(); i++) {
                    List<String> addresses = strings(entries.get(i), "addresses");
                    for (int j = 0; j < addresses.size(); j++) {
                        if (!ids.contains(addresses.get(j))) {
                            violations.add(rule(
                                    file,
                                    List.of(
                                            CONSIDERATIONS,
                                            section.token(),
                                            String.valueOf(i),
                                            "addresses",
                                            String.valueOf(j)),
                                    addresses.get(j),
                                    REFERENCE_UNKNOWN + ": no entry of this artifact's considerations has the id '"
                                            + addresses.get(j) + "'"));
                        }
                    }
                }
            }
        }
        if (directive && allowancesConflict(root)) {
            violations.add(rule(
                    file,
                    List.of(NONE_DECLARED),
                    NONE_DECLARED,
                    STATE_CONFLICT + ": the directive lists explicit_allowances and also declares none"));
        }
        return List.copyOf(violations);
    }

    private static List<Map<?, ?>> entries(@Nullable Object section) {
        List<Map<?, ?>> out = new ArrayList<>();
        if (section instanceof List<?> items) {
            items.forEach(item -> {
                if (item instanceof Map<?, ?> entry) {
                    out.add(entry);
                }
            });
        }
        return out;
    }

    private static SchemaViolation rule(String file, List<String> pointer, String value, String reason) {
        return new SchemaViolation(
                file, pointer, "const", Optional.empty(), Optional.of(value), Map.of(Wording.REASON, reason));
    }
}
