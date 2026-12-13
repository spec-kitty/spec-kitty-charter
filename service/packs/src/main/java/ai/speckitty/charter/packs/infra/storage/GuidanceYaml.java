package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.list;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.kernel.domain.guidance.Allowances;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Consideration;
import ai.speckitty.charter.kernel.domain.guidance.Considerations;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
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
 * §1.3 to §1.5): {@code applicability}, {@code considerations}, and a directive's three-state
 * {@code explicit_allowances}. The kinds' schemas have validated the fields before these readers run, so a reader maps
 * and never refuses.
 */
final class GuidanceYaml {

    /** The conditions' key. */
    static final String APPLICABILITY = "applicability";

    /** The considerations' key. */
    static final String CONSIDERATIONS = "considerations";

    /** A directive's allowances' key: a list, or the none-declared mapping (I-1 spec §1.5). */
    static final String ALLOWANCES = "explicit_allowances";

    /** The key of the mapping by which an author declares no allowance. */
    static final String NONE_DECLARED = "none_declared";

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

    /**
     * Reads the conditions alone, for a kind that carries applicability and no considerations (agent profile).
     *
     * @param root the artifact's mapping
     * @return its conditions, in authored order
     */
    static List<ApplicabilityCondition> applicability(Map<?, ?> root) {
        return read(root).applicability();
    }

    /**
     * Writes the conditions alone.
     *
     * @param emitter the artifact's emitter
     * @param conditions its conditions
     * @return the emitter
     */
    static YamlDumpEmitter writeApplicability(YamlDumpEmitter emitter, List<ApplicabilityCondition> conditions) {
        return write(emitter, new Guidance(conditions, Considerations.NONE));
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
     * Reads a directive's allowances in their three states (D10): a list specifies them, {@code {none_declared: {note?,
     * ref?}}} declares none, and an omitted member leaves them unspecified (the schema refuses an empty list).
     *
     * @param root the directive's mapping
     * @return its allowances
     */
    static Allowances allowances(Map<?, ?> root) {
        if (root.get(ALLOWANCES) instanceof Map<?, ?> declared
                && declared.get(NONE_DECLARED) instanceof Map<?, ?> none) {
            return new Allowances.NoneDeclared(optional(none, "note"), optional(none, "ref"));
        }
        List<String> listed = strings(root, ALLOWANCES);
        return listed.isEmpty() ? Allowances.UNSPECIFIED : new Allowances.Specified(listed);
    }

    /**
     * Writes a directive's allowances in their state: the list when specified, {@code {none_declared: …}} when none
     * declared, nothing when unspecified, so the round trip keeps omitted and none declared apart (ADR-0036).
     *
     * @param emitter the directive's emitter
     * @param allowances its allowances
     * @return the emitter
     */
    static YamlDumpEmitter writeAllowances(YamlDumpEmitter emitter, Allowances allowances) {
        switch (allowances) {
            case Allowances.Specified specified -> emitter.strings(ALLOWANCES, specified.allowances());
            case Allowances.NoneDeclared none -> {
                Map<String, Object> declaration = YamlDumpEmitter.mapping();
                YamlDumpEmitter.scalarInto(declaration, "note", none.note());
                YamlDumpEmitter.scalarInto(declaration, "ref", none.ref());
                Map<String, Object> value = YamlDumpEmitter.mapping();
                value.put(NONE_DECLARED, declaration);
                emitter.present(ALLOWANCES, value);
            }
            case Allowances.Unspecified unspecified -> {}
        }
        return emitter;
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

    /**
     * The guidance rules the schema cannot state (ADR-0067 decision 5), each a violation at its pointer whose reason
     * leads with its code: an {@code addresses} id no entry of the block declares ({@value #REFERENCE_UNKNOWN}).
     *
     * @param root the schema-valid root mapping
     * @param file the pack-relative file
     * @return the violations, by section then position
     */
    static List<SchemaViolation> rules(Map<?, ?> root, String file) {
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
