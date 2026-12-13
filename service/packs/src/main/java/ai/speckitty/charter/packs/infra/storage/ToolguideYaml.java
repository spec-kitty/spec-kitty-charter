package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.packs.domain.PackContents;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The YAML form of the toolguide. The guide is not a YAML field: it is the companion {@code guide_path} names, read and
 * written by the store ({@link ToolguideBinding}).
 */
enum ToolguideYaml implements YamlFormat<ToolguideDso> {
    /** The format. */
    INSTANCE;

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.TOOLGUIDE;
    }

    @Override
    public Class<ToolguideDso> dsoType() {
        return ToolguideDso.class;
    }

    @Override
    public ToolguideDso read(Map<?, ?> root) {
        return new ToolguideDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "tool"),
                required(root, "title"),
                required(root, "guide_path"),
                required(root, "summary"),
                strings(root, "commands"),
                GuidanceYaml.read(root),
                optional(root, "last_updated"),
                Optional.empty());
    }

    @Override
    public List<PackContents.SchemaViolation> rules(Map<?, ?> root, String file) {
        return GuidanceYaml.rules(root, file);
    }

    @Override
    public String write(ToolguideDso toolguide) {
        YamlDumpEmitter emitter = new YamlDumpEmitter()
                .scalar("id", toolguide.id())
                .scalar("schema_version", toolguide.schemaVersion())
                .scalar("tool", toolguide.tool())
                .scalar("title", toolguide.title())
                .scalar("guide_path", toolguide.guidePath())
                .scalar("summary", toolguide.summary())
                .strings("commands", toolguide.commands())
                .scalar("last_updated", toolguide.lastUpdated());
        return GuidanceYaml.write(emitter, toolguide.guidance()).dump();
    }
}
