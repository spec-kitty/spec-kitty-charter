package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What the compose needs to know about one pack, read from one assembly of it: the artifacts its graph documents say it
 * changes, the artifacts it holds, the references it writes, the mutability policy it declares, the activation presets
 * it holds, the typed edges it writes, the slots its step prompts declare and its step enhancements fill, and the terms
 * its glossary contexts hold.
 *
 * @param changed the distinct targets of its {@code overrides} relations, in first-seen order (an {@code enhances}
 *     relation changes nothing, A14)
 * @param held the artifacts it holds as artifact files, as bare URNs ({@code <kind>:<id>}), in a stable order: what a
 *     preset's {@code must_have} item needs a pack of the declaring pack's own closure to hold (ruling R-l)
 * @param declared every URN its graph documents declare as a node, plus {@code held}, in a stable order: what a preset
 *     item needs a pack of the own closure to declare as its kind, and what a reference can name in the pack (a
 *     mission type step {@code action:<M>/<step>} is a graph node of its type's file, declared and never held)
 * @param references the references it writes, as written (bare or pack-qualified), in first-seen order
 * @param policy the mutability policy its descriptor names (ADR-0063); {@link MutabilityPolicySource#empty()} when it
 *     names none
 * @param presets the activation presets the pack holds ({@link Pack#presets()}), from the same assembly; empty when it
 *     holds none
 * @param edges every typed edge the pack writes, as written: the kernel {@link Relationship} with its relation type and
 *     any {@code <pack>::} qualifier of either endpoint, from its graph documents, its components' derived relationships and its
 *     registered relationship shard, each (from, relation, to, qualifiers) once, in first-seen order; empty when it
 *     writes none
 * @param prompts the slots each held step prompt declares and the fills each held step enhancement writes, from the
 *     same read (research R9); {@link PromptFacts#NONE} when it holds neither
 * @param terms the terms its glossary contexts hold, as bare URNs ({@code term:<context-id>/<term-id>}), from the same
 *     assembly, in authored order. A term is an item of its context, never an artifact, so it is not among
 *     {@code held} or {@code declared} (ADR-0049 decision 3); empty when the pack holds no glossary context
 * @param delegations the substep delegation candidates its mission types write with another pack's name, which the
 *     compose resolves in the closure (FR-005, {@link SubstepDelegationRule#qualifiedCandidates}); empty when none is
 * @param facets the facets its {@code facets.yaml} declares and extends (I-1, D5); {@link FacetsDocument#EMPTY} when it
 *     holds no such file
 * @param conditions the applicability conditions each artifact it holds writes, by bare URN, in authored order (I-1);
 *     an artifact that writes none has no entry
 * @param enforcement the enforcement token each directive it holds declares, by bare URN, as authored (I-1, D1): an
 *     inapplicable obligation is served as one, so the effective reads carry it; every other kind has no entry
 */
public record PackCompositionFacts(
        List<String> changed,
        List<String> held,
        List<String> declared,
        List<String> references,
        MutabilityPolicySource policy,
        List<Preset> presets,
        List<Relationship> edges,
        PromptFacts prompts,
        List<String> terms,
        List<SubstepDelegationRule.QualifiedCandidate> delegations,
        FacetsDocument facets,
        Map<String, List<ApplicabilityCondition>> conditions,
        Map<String, String> enforcement) {

    /** A pack that changes, holds and writes nothing, declares no policy and holds no preset, prompt or enhancement. */
    public static final PackCompositionFacts NONE = new PackCompositionFacts(
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            MutabilityPolicySource.empty(),
            List.of(),
            List.of(),
            PromptFacts.NONE,
            List.of(),
            List.of(),
            FacetsDocument.EMPTY,
            Map.of(),
            Map.of());

    /**
     * Checks the fields and copies the lists.
     *
     * @param changed the artifacts it changes
     * @param held the artifacts it holds as artifact files
     * @param declared the graph-node URNs it declares, {@code held} added to them
     * @param references the references it writes
     * @param policy the mutability policy it declares
     * @param presets the presets it holds
     * @param edges the typed edges it writes
     * @param prompts the slots its step prompts declare and its step enhancements fill
     * @param terms the terms its glossary contexts hold, as bare URNs
     * @param delegations the qualified substep delegation candidates it writes
     * @param facets the facets it declares and extends
     * @param conditions the applicability conditions each held artifact writes, by bare URN text (I-1)
     * @param enforcement the enforcement token each held directive declares, by bare URN text (I-1, D1)
     */
    public PackCompositionFacts {
        Objects.requireNonNull(facets, "facets");
        Objects.requireNonNull(conditions, "conditions");
        Objects.requireNonNull(enforcement, "enforcement");
        Objects.requireNonNull(changed, "changed");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(declared, "declared");
        Objects.requireNonNull(references, "references");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(presets, "presets");
        Objects.requireNonNull(edges, "edges");
        Objects.requireNonNull(prompts, "prompts");
        Objects.requireNonNull(terms, "terms");
        Objects.requireNonNull(delegations, "delegations");
        changed = List.copyOf(changed);
        delegations = List.copyOf(delegations);
        held = List.copyOf(held);
        Set<String> declaredOrHeld = new LinkedHashSet<>(declared);
        declaredOrHeld.addAll(held);
        declared = List.copyOf(declaredOrHeld);
        references = List.copyOf(references);
        presets = List.copyOf(presets);
        edges = List.copyOf(edges);
        terms = List.copyOf(terms);
        Map<String, List<ApplicabilityCondition>> written = new LinkedHashMap<>();
        conditions.forEach((urn, list) -> written.put(urn, List.copyOf(list)));
        conditions = Collections.unmodifiableMap(written);
        enforcement = Collections.unmodifiableMap(new LinkedHashMap<>(enforcement));
    }

    /**
     * Facts that record no directive's enforcement: those of a pack that holds no directive, or of a test that does not
     * read it.
     *
     * @param changed the artifacts it changes
     * @param held the artifacts it holds as artifact files
     * @param declared the graph-node URNs it declares
     * @param references the references it writes
     * @param policy the mutability policy it declares
     * @param presets the presets it holds
     * @param edges the typed edges it writes
     * @param prompts the slots its step prompts declare and its step enhancements fill
     * @param terms the terms its glossary contexts hold
     * @param delegations the qualified substep delegation candidates it writes
     * @param facets the facets it declares and extends
     * @param conditions the applicability conditions each held artifact writes
     */
    public PackCompositionFacts(
            List<String> changed,
            List<String> held,
            List<String> declared,
            List<String> references,
            MutabilityPolicySource policy,
            List<Preset> presets,
            List<Relationship> edges,
            PromptFacts prompts,
            List<String> terms,
            List<SubstepDelegationRule.QualifiedCandidate> delegations,
            FacetsDocument facets,
            Map<String, List<ApplicabilityCondition>> conditions) {
        this(
                changed,
                held,
                declared,
                references,
                policy,
                presets,
                edges,
                prompts,
                terms,
                delegations,
                facets,
                conditions,
                Map.of());
    }

    /**
     * The enforcement a directive declares, as its authored token (I-1, D1).
     *
     * @param artifact the artifact
     * @return its token for a directive; empty for any other kind
     */
    public static Optional<String> enforcementOf(CharterArtifact artifact) {
        return artifact instanceof Directive directive
                ? Optional.of(directive.enforcement().token())
                : Optional.empty();
    }

    /**
     * The applicability conditions an artifact writes ({@link CharterArtifact#writtenApplicability}): those of a tactic,
     * directive, styleguide, toolguide, procedure or agent profile; every other kind writes none.
     *
     * @param artifact the artifact
     * @return its conditions, in authored order
     */
    public static List<ApplicabilityCondition> conditionsOf(CharterArtifact artifact) {
        return artifact.writtenApplicability();
    }

    /**
     * The guidance an artifact writes (I-1): that of a tactic, directive, styleguide, toolguide or procedure.
     *
     * @param artifact the artifact
     * @return its guidance; empty for any other kind
     */
    public static Optional<Guidance> guidanceOf(CharterArtifact artifact) {
        return artifact.writtenGuidance();
    }

    /**
     * What a reference can name in the pack, as bare URNs (operator ruling R-v): every artifact file it holds
     * ({@code held}), then every step ({@code action:<M>/<step>}) of a mission type it holds that its graph documents
     * declare, a step being a value of its type's file and never a file of its own (A7 Q1). A node of any other kind is no holding without its file (ruling R-l: an
     * {@code anti_pattern} too is held only by its file), so a reference to it does not resolve. It is derived from
     * {@code held} and {@code declared}, and is what the compose reads of the pack
     * ({@link PackCompositionResolver.PackUnderResolution#referableArtifacts}).
     *
     * @return the URNs, {@code held} first, in a stable order
     */
    public List<String> referable() {
        Set<String> referable = new LinkedHashSet<>(held);
        declared.stream()
                .filter(urn -> Urn.parse(urn)
                        .filter(parsed -> parsed.kind() == NodeKind.ACTION)
                        .flatMap(StepHolding::missionTypeOf)
                        .filter(type -> held.contains(type.toString()))
                        .isPresent())
                .forEach(referable::add);
        return List.copyOf(referable);
    }

    /**
     * Whether the pack holds what a bare URN names: the one answer the compose and the inbound scan share, over
     * {@link #referable()}. A term ({@code term:<context-id>/<term-id>}) is an item of its glossary context, not an
     * artifact (ADR-0049 decision 3), so the pack holds it when it holds the context and the context holds the term.
     *
     * @param urn the bare URN
     * @return {@code true} when {@link #referable()}, or for a term {@code terms} and its held context, name it
     */
    public boolean holds(Urn urn) {
        return holds(referable(), terms, urn);
    }

    /**
     * The rule of {@link #holds(Urn)} over what a reference can name in a pack and its terms, for a reader that holds
     * the two lists apart from the facts ({@link PackCompositionResolver.PackUnderResolution#holds}).
     *
     * @param referable what a reference can name in the pack ({@link #referable()}), as bare URN texts
     * @param terms the terms its glossary contexts hold, as bare URN texts
     * @param urn the bare URN
     * @return {@code true} when the pack holds it
     */
    public static boolean holds(Collection<String> referable, Collection<String> terms, Urn urn) {
        Objects.requireNonNull(urn, "urn");
        if (urn.kind() == NodeKind.TERM) {
            return terms.contains(urn.toString())
                    && GlossaryTerm.contextOf(urn)
                            .filter(context -> referable.contains(context.toString()))
                            .isPresent();
        }
        return referable.contains(urn.toString());
    }
}
