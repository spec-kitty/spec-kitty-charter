package ai.speckitty.charter.profiles.domain;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.ModelBearer;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.domain.RoleBearer;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * An agent profile of a pack: an agent's identity, specialization, collaboration and the charter artifacts it applies,
 * identified by its {@link AgentProfileIdentifier}. Two profiles are equal when they have the same identity, whatever
 * their other fields hold.
 *
 * <p>It holds every field the schema declares. A field with a schema default is optional and empty when the profile
 * does not declare it, so a profile is written back as it was authored and no default is invented; the default it
 * stands for is named on each accessor. Lists keep their authored order and duplicates. Lineage is not a field: it is a
 * {@code specializes_from} edge of the pack's graph, and resolving {@code enhances}, {@code overrides} or
 * {@link #excluding()} is not done here (ADR-0032). Build one with {@link #builder()}.
 */
public final class AgentProfile implements CharterArtifact, RoleBearer, ModelBearer {

    private static final Pattern SCHEMA_VERSION = Pattern.compile("^(1\\.0|2)$");

    /** The rule text of an alt-role that repeats the role or an earlier alt-role (ADR-0069 decision 1). */
    public static final String ALT_ROLES_DISTINCT =
            "An agent profile's alt-roles must be distinct and must not repeat its role.";

    /** The rule text of an alt-role that is the reserved role {@value RoleBearer#GENERIC} (ADR-0068 decision 4). */
    public static final String ALT_ROLES_NOT_GENERIC =
            "An agent profile's alt-roles must not contain the reserved role generic.";

    /** The rule text of a profile that takes the reserved role {@value #OPERATOR_ROLE} and is not human-performed. */
    public static final String OPERATOR_ROLE_HUMAN_ONLY =
            "An agent profile that takes the role operator must be performed by a human.";

    /**
     * The rule text of a profile whose selection reference is no reference (#673): a pack it names is no pack id (the
     * schema's qualifier pattern does not cap its length), or it writes another kind than its list's (a stored or
     * API-built profile, or an {@code excluding} value, which the schema does not pattern).
     */
    public static final String REFERENCES_WELL_FORMED =
            "Each reference of an agent profile's directive, tactic, toolguide and styleguide references, operating"
                    + " procedures and excluding values of those lists names its pack, when it names one, by a pack id of at most "
                    + PackIdentifier.MAX_LENGTH
                    + " characters, and writes no kind but its list's.";

    /**
     * The kind each tactic-like reference list's entries name, by the list's schema name (#673): the key an {@code
     * excluding} declaration removes values of such a list under.
     */
    public static final Map<String, NodeKind> REFERENCE_LISTS = Map.of(
            "directive-references", NodeKind.DIRECTIVE,
            "tactic-references", NodeKind.TACTIC,
            "toolguide-references", NodeKind.TOOLGUIDE,
            "styleguide-references", NodeKind.STYLEGUIDE);

    /** The reserved role of a fallback profile (ADR-0068 decision 4); it never earns a role fit. */
    public static final String GENERIC_ROLE = RoleBearer.GENERIC;

    /** The role reserved for human-performed profiles: a profile takes it only when its performer is a human. */
    public static final String OPERATOR_ROLE = "operator";

    private static final ModularRuleset<AgentProfile> RULES = ModularRuleset.<AgentProfile>emptyRules()
            .must(Constraints.of(
                    "An agent profile's schema version must be 1.0 or 2.",
                    profile -> profile.schemaVersion
                            .map(version -> SCHEMA_VERSION.matcher(version).matches())
                            .orElse(true)))
            .must(Constraints.of(
                    "An agent profile's role and alt-roles must be letter-first kebab slugs: lowercase letters and digits in"
                            + " hyphen-separated runs, starting with a letter, at most " + RoleBearer.ROLE_MAX_LENGTH
                            + " characters.",
                    profile -> java.util.stream.Stream.concat(
                                    java.util.stream.Stream.of(profile.role), profile.altRoles.stream())
                            .allMatch(RoleBearer::isRole)))
            .must(Constraints.of(ALT_ROLES_NOT_GENERIC, profile -> !profile.altRoles.contains(GENERIC_ROLE)))
            .must(Constraints.of(
                    OPERATOR_ROLE_HUMAN_ONLY,
                    profile -> profile.humanPerformed()
                            || (!OPERATOR_ROLE.equals(profile.role) && !profile.altRoles.contains(OPERATOR_ROLE))))
            .must(Constraints.of(
                    ALT_ROLES_DISTINCT,
                    profile ->
                            firstRepeatedAltRole(profile.role, profile.altRoles).isEmpty()))
            .must(Constraints.of(
                    "An agent profile's routing priority must be between 0 and 100.",
                    profile -> profile.routingPriority
                            .map(priority -> priority >= 0 && priority <= 100)
                            .orElse(true)))
            .must(Constraints.of(
                    "An agent profile's maximum of concurrent tasks must be above 0.",
                    profile -> profile.maxConcurrentTasks.map(max -> max > 0).orElse(true)))
            .must(Constraints.of(REFERENCES_WELL_FORMED, AgentProfile::referencesWellFormed));

    private final AgentProfileIdentifier id;
    private final PackIdentifier packId;
    private final Optional<String> schemaVersion;
    private final String name;
    private final Optional<String> description;
    private final String role;
    private final List<String> altRoles;
    private final Optional<String> avatarImage;
    private final List<String> capabilities;
    private final Optional<Integer> routingPriority;
    private final Optional<Integer> maxConcurrentTasks;
    private final Optional<String> model;
    private final Optional<String> effort;
    private final String purpose;
    private final Specialization specialization;
    private final Collaboration collaboration;
    private final List<ModeDefault> modeDefaults;
    private final Optional<String> initializationDeclaration;
    private final Optional<Performer> performer;
    private final SpecializationContext specializationContext;
    private final List<ApplicabilityCondition> applicability;
    private final List<DirectiveReference> directiveReferences;
    private final List<ArtifactReference> tacticReferences;
    private final List<ArtifactReference> toolguideReferences;
    private final List<ArtifactReference> styleguideReferences;
    private final List<SelfReviewStep> selfReviewSteps;
    private final Optional<Exclusion> excluding;

    private AgentProfile(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.packId = Objects.requireNonNull(builder.packId, "packId");
        this.schemaVersion = builder.schemaVersion;
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description;
        this.role = Objects.requireNonNull(builder.role, "role");
        this.altRoles = List.copyOf(builder.altRoles);
        this.avatarImage = builder.avatarImage;
        this.capabilities = List.copyOf(builder.capabilities);
        this.routingPriority = builder.routingPriority;
        this.maxConcurrentTasks = builder.maxConcurrentTasks;
        this.model = builder.model;
        this.effort = builder.effort;
        this.purpose = Objects.requireNonNull(builder.purpose, "purpose");
        this.specialization = Objects.requireNonNull(builder.specialization, "specialization");
        this.collaboration = builder.collaboration;
        this.modeDefaults = List.copyOf(builder.modeDefaults);
        this.initializationDeclaration = builder.initializationDeclaration;
        this.performer = builder.performer;
        this.specializationContext = builder.specializationContext;
        this.applicability = List.copyOf(builder.applicability);
        this.directiveReferences = List.copyOf(builder.directiveReferences);
        this.tacticReferences = List.copyOf(builder.tacticReferences);
        this.toolguideReferences = List.copyOf(builder.toolguideReferences);
        this.styleguideReferences = List.copyOf(builder.styleguideReferences);
        this.selfReviewSteps = List.copyOf(builder.selfReviewSteps);
        this.excluding = builder.excluding;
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
     * The profile's identity.
     *
     * @return the identifier
     */
    public AgentProfileIdentifier id() {
        return id;
    }

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.AGENT_PROFILE;
    }

    @Override
    public PackIdentifier packId() {
        return packId;
    }

    @Override
    public String localId() {
        return id.value();
    }

    /**
     * The profile's {@code schema-version}, as text, when declared; the schema reads an absent one as {@code 1.0}.
     *
     * @return the declared schema version, or empty
     */
    @Override
    public Optional<String> schemaVersion() {
        return schemaVersion;
    }

    /**
     * The profile's {@code name}.
     *
     * @return the name
     */
    public String name() {
        return name;
    }

    @Override
    public String label() {
        return name;
    }

    /**
     * The profile's {@code description}, when declared; the schema reads an absent one as the empty text.
     *
     * @return the declared description, or empty
     */
    @Override
    public Optional<String> description() {
        return description;
    }

    /**
     * The profile's primary role, its {@code role} (ADR-0069).
     *
     * @return the primary role
     */
    @Override
    public String role() {
        return role;
    }

    /**
     * The profile's {@code alt-roles}, in authored order (ADR-0069).
     *
     * @return an immutable list, empty when it has none
     */
    @Override
    public List<String> altRoles() {
        return altRoles;
    }

    /**
     * How the profile fits a role a step asks for (ADR-0069 decision 4): {@link RoleFit#PRIMARY} for its role,
     * {@link RoleFit#ALT} for one of its alt-roles, otherwise {@link RoleFit#NONE}. A profile whose role is the reserved
     * {@value #GENERIC_ROLE} fits no role, and no profile fits the role {@value #GENERIC_ROLE}: it is served only as a
     * fallback (ADR-0068 decision 4).
     *
     * @param asked the role asked for
     * @return the fit
     */
    public RoleFit roleFit(String asked) {
        Objects.requireNonNull(asked, "asked");
        if (GENERIC_ROLE.equals(role) || GENERIC_ROLE.equals(asked)) {
            return RoleFit.NONE;
        }
        if (role.equals(asked)) {
            return RoleFit.PRIMARY;
        }
        return altRoles.contains(asked) ? RoleFit.ALT : RoleFit.NONE;
    }

    /**
     * The index of the first alt-role that repeats the role or an earlier alt-role (ADR-0069 decision 3): the one rule
     * of the role fields a schema cannot state, shared by the entity and the pack reader.
     *
     * @param role the role
     * @param altRoles the alt-roles, in order
     * @return the index of the first repeat, or empty
     */
    public static java.util.OptionalInt firstRepeatedAltRole(String role, List<String> altRoles) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        seen.add(role);
        for (int i = 0; i < altRoles.size(); i++) {
            if (!seen.add(altRoles.get(i))) {
                return java.util.OptionalInt.of(i);
            }
        }
        return java.util.OptionalInt.empty();
    }

    /**
     * The {@code avatar-image}, when declared.
     *
     * @return the image reference, or empty
     */
    public Optional<String> avatarImage() {
        return avatarImage;
    }

    /**
     * The {@code capabilities}, in authored order.
     *
     * @return an immutable list
     */
    public List<String> capabilities() {
        return capabilities;
    }

    /**
     * The {@code routing-priority}, when declared; the schema reads an absent one as 50.
     *
     * @return the declared priority, 0 to 100, or empty
     */
    public Optional<Integer> routingPriority() {
        return routingPriority;
    }

    /**
     * The {@code max-concurrent-tasks}, when declared; the schema reads an absent one as 5.
     *
     * @return the declared maximum, above 0, or empty
     */
    public Optional<Integer> maxConcurrentTasks() {
        return maxConcurrentTasks;
    }

    /**
     * The {@code model}, when declared.
     *
     * @return the model, or empty
     */
    @Override
    public Optional<String> model() {
        return model;
    }

    /**
     * The {@code effort}, when declared.
     *
     * @return the effort, or empty
     */
    @Override
    public Optional<String> effort() {
        return effort;
    }

    /**
     * The profile's {@code purpose}.
     *
     * @return the purpose
     */
    public String purpose() {
        return purpose;
    }

    /**
     * The profile's {@code specialization}.
     *
     * @return the specialization
     */
    public Specialization specialization() {
        return specialization;
    }

    /**
     * The profile's {@code collaboration}; {@link Collaboration#NONE} when it declares none.
     *
     * @return the collaboration
     */
    public Collaboration collaboration() {
        return collaboration;
    }

    /**
     * The {@code mode-defaults}, in authored order.
     *
     * @return an immutable list
     */
    public List<ModeDefault> modeDefaults() {
        return modeDefaults;
    }

    /**
     * The {@code initialization-declaration}, when declared; the schema reads an absent one as the empty text.
     *
     * @return the declaration, or empty
     */
    public Optional<String> initializationDeclaration() {
        return initializationDeclaration;
    }

    /**
     * The {@code performer}, when declared. No default is invented: selection reads an absent one as
     * {@link Performer#AGENT}.
     *
     * @return the declared performer, or empty
     */
    public Optional<Performer> performer() {
        return performer;
    }

    /**
     * Whether a human carries out the profile: only when it declares {@code performer: human}.
     *
     * @return {@code true} when the declared performer is {@link Performer#HUMAN}
     */
    @Override
    public boolean humanPerformed() {
        return performer.filter(Performer.HUMAN::equals).isPresent();
    }

    /**
     * The {@code specialization-context}; {@link SpecializationContext#NONE} when it declares none.
     *
     * @return the context
     */
    public SpecializationContext specializationContext() {
        return specializationContext;
    }

    /**
     * Where the profile pertains (I-1, A1, A2): its own {@code applicability} conditions, in authored order, never merged
     * by an enhancer and never inherited (C18). A language is a facet like any other.
     *
     * @return an immutable list; empty when it pertains everywhere
     */
    public List<ApplicabilityCondition> applicability() {
        return applicability;
    }

    @Override
    public List<ApplicabilityCondition> writtenApplicability() {
        return applicability();
    }

    /**
     * The {@code directive-references}, in authored order.
     *
     * @return an immutable list
     */
    public List<DirectiveReference> directiveReferences() {
        return directiveReferences;
    }

    /**
     * The {@code tactic-references}, in authored order.
     *
     * @return an immutable list
     */
    public List<ArtifactReference> tacticReferences() {
        return tacticReferences;
    }

    /**
     * The {@code toolguide-references}, in authored order.
     *
     * @return an immutable list
     */
    public List<ArtifactReference> toolguideReferences() {
        return toolguideReferences;
    }

    /**
     * The {@code styleguide-references}, in authored order.
     *
     * @return an immutable list
     */
    public List<ArtifactReference> styleguideReferences() {
        return styleguideReferences;
    }

    /**
     * The steps of the {@code self-review-protocol}, in authored order.
     *
     * @return an immutable list; empty when the profile declares no protocol
     */
    public List<SelfReviewStep> selfReviewSteps() {
        return selfReviewSteps;
    }

    /**
     * The {@code excluding} declaration, as authored, when declared.
     *
     * @return the exclusion, or empty
     */
    public Optional<Exclusion> excluding() {
        return excluding;
    }

    /**
     * The references the profile writes in its selection data (ADR-0064 decision 11; #673): each {@code
     * directive-references} code, each {@code tactic-references}, {@code toolguide-references} and {@code
     * styleguide-references} id, each {@code collaboration.operating-procedures} entry, and each {@code excluding} value
     * under one of those lists' keys, in that order. Each names
     * an artifact of the kind its list implies, by its id: bare inside the profile's own pack, {@code <pack>::<id>}
     * across packs, or with the kind written out ({@code <pack>::directive:DIRECTIVE_001}). They are judged as every
     * other reference is, and mint no edge: {@link #derivedRelationships()} stays empty.
     *
     * <p>A profile holds no entry that is not such a reference: the pack schema refuses one in a list, and {@link
     * #REFERENCES_WELL_FORMED} refuses the rest: a pack name over the pack-id cap, an {@code excluding} value that is
     * none, and one that writes another kind than its list's (a stored or API-built profile).
     *
     * @return the references, duplicates removed, in the order written
     */
    @Override
    public List<PackQualifiedReference> writtenReferences() {
        return selectionEntries().stream()
                .flatMap(entry -> PackQualifiedReference.ofKind(entry.kind(), entry.written()).stream())
                .distinct()
                .toList();
    }

    /**
     * The entries of the profile's selection data, each with the kind its list names (#673), in the order {@link
     * #writtenReferences()} gives, then each {@code excluding} value under a reference list's key ({@link
     * #REFERENCE_LISTS}): the one place a reference list is mapped to its kind.
     *
     * @return the entries as written, duplicates kept
     */
    public List<SelectionEntry> selectionEntries() {
        List<SelectionEntry> entries = new ArrayList<>();
        directiveReferences.forEach(reference -> entries.add(new SelectionEntry(NodeKind.DIRECTIVE, reference.code())));
        tacticReferences.forEach(reference -> entries.add(new SelectionEntry(NodeKind.TACTIC, reference.id())));
        toolguideReferences.forEach(reference -> entries.add(new SelectionEntry(NodeKind.TOOLGUIDE, reference.id())));
        styleguideReferences.forEach(reference -> entries.add(new SelectionEntry(NodeKind.STYLEGUIDE, reference.id())));
        collaboration
                .operatingProcedures()
                .forEach(procedure -> entries.add(new SelectionEntry(NodeKind.PROCEDURE, procedure)));
        if (excluding.orElse(null) instanceof Exclusion.FieldValues values) {
            values.values().forEach((field, removed) -> {
                NodeKind kind = REFERENCE_LISTS.get(field);
                if (kind != null) {
                    removed.forEach(value -> entries.add(new SelectionEntry(kind, value)));
                }
            });
        }
        return List.copyOf(entries);
    }

    /**
     * One entry of a profile's selection data (#673).
     *
     * @param kind the kind the entry's list names
     * @param written the entry as written, for example {@code built-in::DIRECTIVE_001}
     */
    public record SelectionEntry(NodeKind kind, String written) {

        /** Checks the parts are present. */
        public SelectionEntry {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(written, "written");
        }
    }

    /**
     * What a selection reference of this profile names, whichever way it is written (#673): {@code
     * <pack>::<kind>:<id>}, with a bare reference qualified by the profile's own pack. Two entries that name the same
     * artifact give the same text, so a profile of another pack that writes {@code built-in::DIRECTIVE_001} keeps the
     * {@code DIRECTIVE_001} a built-in profile writes bare.
     *
     * @param kind the kind the entry's list names
     * @param written the entry as written
     * @return what it names; the entry itself when it is no reference
     */
    public String named(NodeKind kind, String written) {
        return PackQualifiedReference.ofKind(kind, written)
                .map(reference -> reference.packName().orElse(packId.value()) + "::" + reference.urn())
                .orElse(written);
    }

    /**
     * A selection reference of this profile as a profile of {@code reader}'s pack writes it (#673), so it names the same
     * artifact there and a reference inside one pack stays bare (ADR-0053 decision 7): a bare reference, which names an
     * artifact of this profile's own pack, is qualified with that pack; one qualified with {@code reader}'s pack is
     * written bare; any other is kept as written, as is every reference when {@code reader} is this profile's pack.
     *
     * <p>A pack is named by its pack id ({@link #packId()}), which is the name its references qualify it by (ADR-0075
     * decision 2, #582): registration refuses a pack whose descriptor {@code name} is not its id.
     *
     * @param reader the pack the reference is to be read in
     * @param kind the kind the entry's list names
     * @param written the entry as written
     * @return the entry as {@code reader} writes it
     */
    public String writtenFor(PackIdentifier reader, NodeKind kind, String written) {
        Objects.requireNonNull(reader, "reader");
        if (reader.equals(packId)) {
            return written;
        }
        Optional<PackQualifiedReference> reference = PackQualifiedReference.ofKind(kind, written);
        if (reference.isEmpty()) {
            return written;
        }
        Optional<String> pack = reference.get().packName();
        if (pack.isEmpty()) {
            return packId.value() + "::" + written;
        }
        return pack.get().equals(reader.value())
                ? PackQualifiedReference.parse(written).urn()
                : written;
    }

    private boolean referencesWellFormed() {
        return selectionEntries().stream()
                .allMatch(entry -> PackQualifiedReference.ofKind(entry.kind(), entry.written())
                        .isPresent());
    }

    /** Entity identity: equal when the identifier is equal, whatever the other fields hold. */
    @Override
    public boolean equals(@Nullable Object other) {
        return this == other || (other instanceof AgentProfile that && id.equals(that.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "AgentProfile[" + id.value() + " of pack " + packId.value() + "]";
    }

    /** Fluent builder for an {@link AgentProfile}; {@link #build()} validates. */
    public static final class Builder {
        private @Nullable AgentProfileIdentifier id;
        private @Nullable PackIdentifier packId;
        private Optional<String> schemaVersion = Optional.empty();
        private @Nullable String name;
        private Optional<String> description = Optional.empty();
        private @Nullable String role;
        private final List<String> altRoles = new ArrayList<>();
        private Optional<String> avatarImage = Optional.empty();
        private final List<String> capabilities = new ArrayList<>();
        private Optional<Integer> routingPriority = Optional.empty();
        private Optional<Integer> maxConcurrentTasks = Optional.empty();
        private Optional<String> model = Optional.empty();
        private Optional<String> effort = Optional.empty();
        private @Nullable String purpose;
        private @Nullable Specialization specialization;
        private Collaboration collaboration = Collaboration.NONE;
        private final List<ModeDefault> modeDefaults = new ArrayList<>();
        private Optional<String> initializationDeclaration = Optional.empty();
        private Optional<Performer> performer = Optional.empty();
        private SpecializationContext specializationContext = SpecializationContext.NONE;
        private final List<ApplicabilityCondition> applicability = new ArrayList<>();
        private final List<DirectiveReference> directiveReferences = new ArrayList<>();
        private final List<ArtifactReference> tacticReferences = new ArrayList<>();
        private final List<ArtifactReference> toolguideReferences = new ArrayList<>();
        private final List<ArtifactReference> styleguideReferences = new ArrayList<>();
        private final List<SelfReviewStep> selfReviewSteps = new ArrayList<>();
        private Optional<Exclusion> excluding = Optional.empty();

        private Builder() {}

        /**
         * Sets the profile's identity.
         *
         * @param value the identifier
         * @return this builder
         */
        public Builder id(AgentProfileIdentifier value) {
            this.id = value;
            return this;
        }

        /**
         * Sets the owning pack.
         *
         * @param value the pack's identifier
         * @return this builder
         */
        public Builder packId(PackIdentifier value) {
            this.packId = value;
            return this;
        }

        /**
         * Sets the declared schema version.
         *
         * @param value the schema version, or empty when not declared
         * @return this builder
         */
        public Builder schemaVersion(Optional<String> value) {
            this.schemaVersion = Objects.requireNonNull(value, "schemaVersion");
            return this;
        }

        /**
         * Sets the name.
         *
         * @param value the name
         * @return this builder
         */
        public Builder name(String value) {
            this.name = value;
            return this;
        }

        /**
         * Sets the declared description.
         *
         * @param value the description, or empty when not declared
         * @return this builder
         */
        public Builder description(Optional<String> value) {
            this.description = Objects.requireNonNull(value, "description");
            return this;
        }

        /**
         * Sets the primary {@code role} (ADR-0069).
         *
         * @param value the role
         * @return this builder
         */
        public Builder role(String value) {
            this.role = Objects.requireNonNull(value, "role");
            return this;
        }

        /**
         * Appends one {@code alt-roles} entry (ADR-0069).
         *
         * @param value the alt-role
         * @return this builder
         */
        public Builder altRole(String value) {
            this.altRoles.add(Objects.requireNonNull(value, "altRole"));
            return this;
        }

        /**
         * Sets the declared avatar image.
         *
         * @param value the image reference, or empty
         * @return this builder
         */
        public Builder avatarImage(Optional<String> value) {
            this.avatarImage = Objects.requireNonNull(value, "avatarImage");
            return this;
        }

        /**
         * Appends a capability.
         *
         * @param value the capability
         * @return this builder
         */
        public Builder capability(String value) {
            this.capabilities.add(Objects.requireNonNull(value, "capability"));
            return this;
        }

        /**
         * Sets the declared routing priority.
         *
         * @param value the priority, or empty when not declared
         * @return this builder
         */
        public Builder routingPriority(Optional<Integer> value) {
            this.routingPriority = Objects.requireNonNull(value, "routingPriority");
            return this;
        }

        /**
         * Sets the declared maximum of concurrent tasks.
         *
         * @param value the maximum, or empty when not declared
         * @return this builder
         */
        public Builder maxConcurrentTasks(Optional<Integer> value) {
            this.maxConcurrentTasks = Objects.requireNonNull(value, "maxConcurrentTasks");
            return this;
        }

        /**
         * Sets the declared model.
         *
         * @param value the model, or empty
         * @return this builder
         */
        public Builder model(Optional<String> value) {
            this.model = Objects.requireNonNull(value, "model");
            return this;
        }

        /**
         * Sets the declared effort.
         *
         * @param value the effort, or empty
         * @return this builder
         */
        public Builder effort(Optional<String> value) {
            this.effort = Objects.requireNonNull(value, "effort");
            return this;
        }

        /**
         * Sets the purpose.
         *
         * @param value the purpose
         * @return this builder
         */
        public Builder purpose(String value) {
            this.purpose = value;
            return this;
        }

        /**
         * Sets the specialization.
         *
         * @param value the specialization
         * @return this builder
         */
        public Builder specialization(Specialization value) {
            this.specialization = value;
            return this;
        }

        /**
         * Sets the collaboration.
         *
         * @param value the collaboration; {@link Collaboration#NONE} when none is declared
         * @return this builder
         */
        public Builder collaboration(Collaboration value) {
            this.collaboration = Objects.requireNonNull(value, "collaboration");
            return this;
        }

        /**
         * Appends a mode default.
         *
         * @param value the mode default
         * @return this builder
         */
        public Builder modeDefault(ModeDefault value) {
            this.modeDefaults.add(Objects.requireNonNull(value, "modeDefault"));
            return this;
        }

        /**
         * Sets the declared initialization declaration.
         *
         * @param value the declaration, or empty when not declared
         * @return this builder
         */
        public Builder initializationDeclaration(Optional<String> value) {
            this.initializationDeclaration = Objects.requireNonNull(value, "initializationDeclaration");
            return this;
        }

        /**
         * Sets the declared performer.
         *
         * @param value the performer, or empty when not declared
         * @return this builder
         */
        public Builder performer(Optional<Performer> value) {
            this.performer = Objects.requireNonNull(value, "performer");
            return this;
        }

        /**
         * Sets the specialization context.
         *
         * @param value the context; {@link SpecializationContext#NONE} when none is declared
         * @return this builder
         */
        public Builder specializationContext(SpecializationContext value) {
            this.specializationContext = Objects.requireNonNull(value, "specializationContext");
            return this;
        }

        /**
         * Appends an {@code applicability} condition.
         *
         * @param value the condition
         * @return this builder
         */
        public Builder applicability(ApplicabilityCondition value) {
            this.applicability.add(Objects.requireNonNull(value, "applicability"));
            return this;
        }

        /**
         * Appends a directive reference.
         *
         * @param value the reference
         * @return this builder
         */
        public Builder directiveReference(DirectiveReference value) {
            this.directiveReferences.add(Objects.requireNonNull(value, "directiveReference"));
            return this;
        }

        /**
         * Appends a tactic reference.
         *
         * @param value the reference
         * @return this builder
         */
        public Builder tacticReference(ArtifactReference value) {
            this.tacticReferences.add(Objects.requireNonNull(value, "tacticReference"));
            return this;
        }

        /**
         * Appends a toolguide reference.
         *
         * @param value the reference
         * @return this builder
         */
        public Builder toolguideReference(ArtifactReference value) {
            this.toolguideReferences.add(Objects.requireNonNull(value, "toolguideReference"));
            return this;
        }

        /**
         * Appends a styleguide reference.
         *
         * @param value the reference
         * @return this builder
         */
        public Builder styleguideReference(ArtifactReference value) {
            this.styleguideReferences.add(Objects.requireNonNull(value, "styleguideReference"));
            return this;
        }

        /**
         * Appends a self-review step.
         *
         * @param value the step
         * @return this builder
         */
        public Builder selfReviewStep(SelfReviewStep value) {
            this.selfReviewSteps.add(Objects.requireNonNull(value, "selfReviewStep"));
            return this;
        }

        /**
         * Sets the declared exclusion.
         *
         * @param value the exclusion, or empty when not declared
         * @return this builder
         */
        public Builder excluding(Optional<Exclusion> value) {
            this.excluding = Objects.requireNonNull(value, "excluding");
            return this;
        }

        /**
         * Builds the profile.
         *
         * @return the validated profile
         * @throws NullPointerException when identity, pack, name, purpose or specialization was never set
         * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when an invariant is breached
         */
        public AgentProfile build() {
            return new AgentProfile(this);
        }
    }
}
