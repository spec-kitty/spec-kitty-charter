package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * A toolguide of a {@link Pack}: how to use one tool under the pack's governance, a child entity identified by its
 * {@link ToolguideIdentifier}. Two toolguides are equal when they have the same identity, whatever their other fields
 * hold; the fidelity of a round trip is asserted on the storage representation, not here.
 *
 * <p>A toolguide carries no relationship fields: its relationships are authored in the pack's graph documents
 * (ADR-0064), and a link in its guide's prose is text. List order and duplicates are significant. Build one with
 * {@link #builder()}.
 *
 * <p>Its {@link Guide} (#194) is stored as a Markdown companion beside the toolguide's file, at {@code guidePath}, which
 * is always {@code <id>.guide.md}: relative to the toolguide's file, never repo- or pack-rooted. The guide's H1 is the
 * toolguide's {@code title}, written from it and never held twice.
 */
public final class Toolguide implements CharterArtifact {

    private static final Pattern SCHEMA_VERSION = Pattern.compile("^1\\.0$");
    /** The suffix of a guide file name: {@code <id>.guide.md}. */
    public static final String GUIDE_SUFFIX = ".guide.md";

    private static final ModularRuleset<Toolguide> RULES = ModularRuleset.<Toolguide>emptyRules()
            .must(Constraints.of(
                    "A toolguide needs a schema version of 1.0.",
                    toolguide -> SCHEMA_VERSION.matcher(toolguide.schemaVersion).matches()))
            .must(Constraints.notBlank()
                    .described("A toolguide needs a tool that is not blank.")
                    .on(toolguide -> toolguide.tool))
            .must(Constraints.notBlank()
                    .described("A toolguide needs a title that is not blank.")
                    .on(toolguide -> toolguide.title))
            .must(Constraints.notBlank()
                    .described("A toolguide needs a summary that is not blank.")
                    .on(toolguide -> toolguide.summary))
            .must(Constraints.of(
                    "A toolguide's guide path is <id>.guide.md, beside the toolguide's file.",
                    toolguide -> toolguide.guidePath.equals(guideFileOf(toolguide.id))));

    private final ToolguideIdentifier id;
    private final PackIdentifier packId;
    private final String schemaVersion;
    private final String tool;
    private final String title;
    private final String guidePath;
    private final String summary;
    private final Guide guide;
    private final List<String> commands;
    private final Guidance guidance;
    private final Optional<String> lastUpdated;

    /**
     * Reconstructs a toolguide from its parts; reachable only inside the domain package.
     *
     * @param id the toolguide's identity
     * @param packId the pack that owns the toolguide
     * @param schemaVersion the schema version text
     * @param tool the tool the guide is about
     * @param title the title
     * @param guidePath the guide file's path relative to the toolguide's file, {@code <id>.guide.md}
     * @param summary the summary
     * @param guide the guide
     * @param commands the commands, in authored order
     * @param guidance where it pertains and how to weigh it (I-1)
     * @param lastUpdated the last-updated text, possibly empty
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when an invariant is breached
     */
    Toolguide(
            ToolguideIdentifier id,
            PackIdentifier packId,
            String schemaVersion,
            String tool,
            String title,
            String guidePath,
            String summary,
            Guide guide,
            List<String> commands,
            Guidance guidance,
            Optional<String> lastUpdated) {
        this.id = Objects.requireNonNull(id, "id");
        this.packId = Objects.requireNonNull(packId, "packId");
        this.schemaVersion = Objects.requireNonNull(schemaVersion, "schemaVersion");
        this.tool = Objects.requireNonNull(tool, "tool");
        this.title = Objects.requireNonNull(title, "title");
        this.guidePath = Objects.requireNonNull(guidePath, "guidePath");
        this.summary = Objects.requireNonNull(summary, "summary");
        this.guide = Objects.requireNonNull(guide, "guide");
        this.commands = List.copyOf(commands);
        this.guidance = Objects.requireNonNull(guidance, "guidance");
        this.lastUpdated = Objects.requireNonNull(lastUpdated, "lastUpdated");
        RULES.guard(this);
    }

    /**
     * Starts a builder.
     *
     * @return an empty builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * The toolguide's identity.
     *
     * @return the identifier
     */
    public ToolguideIdentifier id() {
        return id;
    }

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.TOOLGUIDE;
    }

    @Override
    public PackIdentifier packId() {
        return packId;
    }

    @Override
    public String localId() {
        return id.value();
    }

    @Override
    public Optional<String> schemaVersion() {
        return Optional.of(schemaVersion);
    }

    @Override
    public String label() {
        return title;
    }

    @Override
    public Optional<String> description() {
        return Optional.of(summary);
    }

    /**
     * The tool the guide is about.
     *
     * @return the tool
     */
    public String tool() {
        return tool;
    }

    /**
     * The {@code title}.
     *
     * @return the title
     */
    public String title() {
        return title;
    }

    /**
     * The guide file's path relative to the toolguide's file: always {@code <id>.guide.md}.
     *
     * @return the guide path
     */
    public String guidePath() {
        return guidePath;
    }

    /**
     * The guide, stored at {@link #guidePath()} with its H1 written from {@link #title()}.
     *
     * @return the guide
     */
    public Guide guide() {
        return guide;
    }

    /**
     * The guide file name of a toolguide.
     *
     * @param id the toolguide's identity
     * @return {@code <id>.guide.md}
     */
    public static String guideFileOf(ToolguideIdentifier id) {
        return id.value() + GUIDE_SUFFIX;
    }

    /**
     * The {@code summary}.
     *
     * @return the summary
     */
    public String summary() {
        return summary;
    }

    /**
     * The commands, in authored order.
     *
     * @return an immutable list
     */
    public List<String> commands() {
        return commands;
    }

    /**
     * Where the toolguide pertains and how to weigh it (I-1): its applicability conditions and its considerations.
     *
     * @return its guidance; {@link Guidance#NONE} when it writes neither
     */
    public Guidance guidance() {
        return guidance;
    }

    @Override
    public Optional<Guidance> writtenGuidance() {
        return Optional.of(guidance);
    }

    /**
     * The last-updated text.
     *
     * @return the last-updated text, empty when absent
     */
    public Optional<String> lastUpdated() {
        return lastUpdated;
    }

    /** Entity identity: equal when the identifier is equal, whatever the other fields hold. */
    @Override
    public boolean equals(@Nullable Object other) {
        return this == other || (other instanceof Toolguide that && id.equals(that.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Toolguide[" + id.value() + " of pack " + packId.value() + "]";
    }

    /** Fluent builder for a {@link Toolguide}; {@link #build()} validates. */
    public static final class Builder {
        private @Nullable ToolguideIdentifier id;
        private @Nullable PackIdentifier packId;
        private @Nullable String schemaVersion;
        private @Nullable String tool;
        private @Nullable String title;
        private @Nullable String guidePath;
        private @Nullable String summary;
        private @Nullable Guide guide;
        private final List<String> commands = new ArrayList<>();
        private Guidance guidance = Guidance.NONE;
        private Optional<String> lastUpdated = Optional.empty();

        private Builder() {}

        /**
         * Sets the identity.
         *
         * @param value the identity
         * @return this builder
         */
        public Builder id(ToolguideIdentifier value) {
            this.id = value;
            return this;
        }

        /**
         * Sets the owning pack.
         *
         * @param value the owning pack
         * @return this builder
         */
        public Builder packId(PackIdentifier value) {
            this.packId = value;
            return this;
        }

        /**
         * Sets the schema version text.
         *
         * @param value the schema version text
         * @return this builder
         */
        public Builder schemaVersion(String value) {
            this.schemaVersion = value;
            return this;
        }

        /**
         * Sets the tool.
         *
         * @param value the tool
         * @return this builder
         */
        public Builder tool(String value) {
            this.tool = value;
            return this;
        }

        /**
         * Sets the title.
         *
         * @param value the title
         * @return this builder
         */
        public Builder title(String value) {
            this.title = value;
            return this;
        }

        /**
         * Sets the guide path as stored; when never set, it is {@code <id>.guide.md}, the only path the toolguide
         * admits.
         *
         * @param value the guide path
         * @return this builder
         */
        public Builder guidePath(String value) {
            this.guidePath = value;
            return this;
        }

        /**
         * Sets the summary.
         *
         * @param value the summary
         * @return this builder
         */
        public Builder summary(String value) {
            this.summary = value;
            return this;
        }

        /**
         * Sets the guide.
         *
         * @param value the guide
         * @return this builder
         */
        public Builder guide(Guide value) {
            this.guide = value;
            return this;
        }

        /**
         * Appends a command.
         *
         * @param value the command
         * @return this builder
         */
        public Builder command(String value) {
            this.commands.add(value);
            return this;
        }

        /**
         * Sets where the toolguide pertains and how to weigh it (I-1).
         *
         * @param value the guidance
         * @return this builder
         */
        public Builder guidance(Guidance value) {
            this.guidance = Objects.requireNonNull(value, "guidance");
            return this;
        }

        /**
         * Sets the last-updated text.
         *
         * @param value the last-updated text, or null for none
         * @return this builder
         */
        public Builder lastUpdated(@Nullable String value) {
            this.lastUpdated = Optional.ofNullable(value);
            return this;
        }

        /**
         * Builds the toolguide.
         *
         * @return the validated toolguide
         * @throws NullPointerException when identity, pack, schema version, tool, title, summary or guide was never
         *     set
         * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when an invariant is breached
         */
        public Toolguide build() {
            ToolguideIdentifier identity = Objects.requireNonNull(id, "id");
            return new Toolguide(
                    identity,
                    Objects.requireNonNull(packId, "packId"),
                    Objects.requireNonNull(schemaVersion, "schemaVersion"),
                    Objects.requireNonNull(tool, "tool"),
                    Objects.requireNonNull(title, "title"),
                    Objects.requireNonNullElse(guidePath, guideFileOf(identity)),
                    Objects.requireNonNull(summary, "summary"),
                    Objects.requireNonNull(guide, "guide"),
                    commands,
                    guidance,
                    lastUpdated);
        }
    }
}
