package ai.speckitty.charter.kernel.domain;

import ai.speckitty.charter.kernel.domain.guidance.Allowances;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import java.util.List;
import java.util.Optional;

/**
 * The thin common spine of every artefact a pack carries: only what all kinds genuinely share. It lives in the kernel
 * so that every slice can implement it (ADR-0035).
 */
public interface CharterArtifact {

    /**
     * The kind of this artefact.
     *
     * @return the kernel kind constant
     */
    ArtifactKind kind();

    /**
     * The pack that owns this artefact.
     *
     * @return the owning pack's identity
     */
    PackIdentifier packId();

    /**
     * The artefact's id within its kind.
     *
     * @return the schema {@code id}
     */
    String localId();

    /**
     * The schema version the artefact was authored against, when its kind has one.
     *
     * @return the {@code schema_version}, or empty for a kind without one
     */
    Optional<String> schemaVersion();

    /**
     * The human-readable name, normalized across kinds.
     *
     * @return the {@code title} of a directive or styleguide, or the {@code name} of a paradigm or tactic
     */
    String label();

    /**
     * The short statement of what the artefact is for, normalized across kinds.
     *
     * @return the {@code intent} of a directive, the {@code summary} of a paradigm, the {@code purpose} of a
     *     tactic; empty for a styleguide
     */
    Optional<String> description();

    /**
     * The relationships this artefact derives from its own runtime data: never authored as edges, and never compared by
     * the round trip. No artifact field authors a relationship: a pack's relationships are authored only in its graph
     * documents (ADR-0064). Two kinds derive one: a guard, {@code implemented_by} its in-pack asset, a relation that is
     * {@linkplain RelationType#derived() only ever derived} and so refused on write; and a glossary context,
     * {@code vocabulary} to each term its terms' {@code see_also} names (operator ruling 2026-11-14).
     *
     * @return the derived relationships; empty for every kind but a guard and a glossary context
     */
    default List<Relationship> derivedRelationships() {
        return List.of();
    }

    /**
     * Every reference this artefact writes outside its pack's graph documents, so the compose's reference check covers
     * it as it covers every graph-document edge: by default the target of each
     * {@linkplain #derivedRelationships() derived relationship}. A kind whose fields name other artifacts without
     * relating to them overrides it: an agent profile's selection data (ADR-0064 decision 11, #673), which is judged as
     * a reference and mints no edge.
     *
     * @return the references, in the artefact's order; empty when it writes none
     */
    default List<PackQualifiedReference> writtenReferences() {
        return derivedRelationships().stream()
                .map(Relationship::toReference)
                .distinct()
                .toList();
    }

    /**
     * The guidance the artefact writes (I-1): where it pertains and how to weigh it. A tactic, directive, styleguide,
     * toolguide or procedure writes it; every other kind writes none.
     *
     * @return its guidance; empty for a kind that writes none
     */
    default Optional<Guidance> writtenGuidance() {
        return Optional.empty();
    }

    /**
     * The applicability conditions the artefact writes (I-1): its guidance's, or, for a kind that writes conditions and
     * no considerations (an agent profile), its own.
     *
     * @return its conditions, in authored order; empty when it writes none
     */
    default List<ApplicabilityCondition> writtenApplicability() {
        return writtenGuidance().map(Guidance::applicability).orElse(List.of());
    }

    /**
     * The explicit allowances the artefact states, in their three states (I-1, D10): a directive's; every other kind
     * states none.
     *
     * @return its allowances; empty for every kind but a directive
     */
    default Optional<Allowances> writtenAllowances() {
        return Optional.empty();
    }

    /**
     * The artefact's DRG node identity.
     *
     * @return {@code <kind>:<localId>}
     */
    default Urn urn() {
        return new Urn(NodeKind.of(kind()), localId());
    }
}
