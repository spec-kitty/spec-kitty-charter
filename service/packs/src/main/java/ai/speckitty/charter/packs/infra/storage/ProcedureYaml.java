package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.mappings;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.packs.domain.PackContents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The YAML form of the procedure, in the sanitized shape only. The schema has already refused unknown and retired
 * keys before {@link #read(Map)} runs, so this format reads no retired spelling and has no fallback for one.
 */
enum ProcedureYaml implements YamlFormat<ProcedureDso> {
    /** The format. */
    INSTANCE;

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.PROCEDURE;
    }

    @Override
    public Class<ProcedureDso> dsoType() {
        return ProcedureDso.class;
    }

    @Override
    public ProcedureDso read(Map<?, ?> root) {
        List<ProcedureDso.Step> steps = new ArrayList<>();
        for (Map<?, ?> s : mappings(root, "steps")) {
            steps.add(new ProcedureDso.Step(
                    required(s, "title"),
                    optional(s, "description"),
                    optional(s, "role"),
                    optional(s, "on_success"),
                    optional(s, "on_failure")));
        }
        return new ProcedureDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "title"),
                required(root, "description"),
                required(root, "entry_condition"),
                required(root, "exit_condition"),
                steps,
                optional(root, "notes"),
                GuidanceYaml.read(root));
    }

    @Override
    public List<PackContents.SchemaViolation> rules(Map<?, ?> root, String file) {
        return GuidanceYaml.rules(root, file);
    }

    @Override
    public String write(ProcedureDso procedure) {
        List<Map<String, Object>> steps = new ArrayList<>();
        for (ProcedureDso.Step step : procedure.steps()) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("title", step.title());
            YamlDumpEmitter.scalarInto(out, "description", step.description());
            YamlDumpEmitter.scalarInto(out, "role", step.role());
            YamlDumpEmitter.scalarInto(out, "on_success", step.onSuccess());
            YamlDumpEmitter.scalarInto(out, "on_failure", step.onFailure());
            steps.add(out);
        }
        YamlDumpEmitter emitter = new YamlDumpEmitter()
                .scalar("schema_version", procedure.schemaVersion())
                .scalar("id", procedure.id())
                .scalar("title", procedure.title())
                .scalar("description", procedure.description())
                .scalar("entry_condition", procedure.entryCondition())
                .scalar("exit_condition", procedure.exitCondition())
                .mappings("steps", steps)
                .scalar("notes", procedure.notes());
        return GuidanceYaml.write(emitter, procedure.guidance()).dump();
    }
}
