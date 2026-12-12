# Implementation Plan: I-1 applicable environments (staging B)

**Mission**: `i1-applicable-environments-01M9N4TN`
**Branch**: `kitty/mission-i1-applicable-environments-01M9N4TN`, from `main` at `a14e7e5`
**Spec**: [spec.md](spec.md); the rules are in the I-1 spec (E1, Charter `claude/e1-applicable-environments` at
`24ec4c3`; current `f93a2d9`).
**Status**: Approved by E1 against the I-1 spec (`f93a2d9`), with the corrections folded in; plan-point review folded in below.

## Summary

There are five work packages, done in order, with one draft PR into `main`. The pure core (facet catalogue,
condition evaluation, fact classification) lives in `packs.domain` and `kernel`. Registration and reads only call it.

In-force resolution is not touched (D4).

## Technical context

The code facts come from the E2 record (`charter-machinery-e2-2026-12-12.md`, §§3, 13 to 15) at `914d0e6`. They were
re-read at `a14e7e5`.

- **The language field today.** `applies_to_languages` passes through `TacticYaml`, then `TacticDso`, then
  `TacticBinding`, then `Tactic`, and the same for each kind. `CompositionFactsBuilder.languagesOf` (`:284-295`) reads it
  into `PackCompositionFacts`, then `LayerMerge` (the winner's own, C18) puts it into `MergedClosure.languages`. I-1
  copies this path for `conditions`, without touching languages.
- **Pack-level files.** `PackFileSet` lists the held pack-level files: `README.md`, `pack-manifest.yaml`, `policy.yaml`.
  A file it does not hold is dropped at registration. `facets.yaml` joins that list, in a fixed digest order after
  `policy.yaml`.
- **References.** `PackQualifiedReference` parses `<pack>::<id>`. The references phase (`PackRulesets.references`,
  ADR-0075) holds the `pack_reference_*` rules, and `pack-doctor` shares them.
- **Activation document.** It is `ActivationDocument` with `ActivationFileCodec` (its `MEMBERS` set). The canonical
  schema is `contracts/offering/schemas/ActivationConfig.schema.json`.
- **Reads.** These are `EffectiveReadService.list`, `.artifact` and `.actionContext`, with `ClosureViewSession.contextOf`
  (`:403-420`, which drops the walk's via and hops), `EffectiveTag` (`ContextQuery` digests query inputs), and the list
  cursor binding.

## Constitution check (`charter.md`)

- **Canonical model.** No dual reader. `applies_to_languages` is unchanged in I-1, because staging B is approved.
  Tests and examples carry only the canonical shapes.
- **Contract versioning.** The change is additive, a 0.x minor with no `### Breaking` entry (NFR-001). The
  changelog fragments go under `contracts/charter/changes/`.
- **Review.** An in-session adversarial review runs at the plan point and before merge, sized to the risk. The
  risk is a contract and domain change of medium size, so one squad of three lenses at each point:
  - contract and compatibility;
  - domain semantics (D1 to D10, D4 invariance);
  - tests and assurance.
- **Gates.** `verifyAll` on Java 25 with strict verification, the whole-pack round trip, the docs checks. No PIT.
- **Issues.** Findings are handled by severity at landing.
- **Commits.** Every commit carries `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Work packages

### WP01: Facet declarations, identity and composition

- **Contract:** `contracts/packs/schemas/facets.schema.json`, new. It declares `schema_version`, `facets[]` (`id`,
  `title`, `description`, `use`, `cardinality`, `values[]`) and `extends[]` (`facet` as `<pack>::<id>`, `values[]`).
- **Domain** (`packs.domain.facets`, pure): `FacetDeclaration`, `FacetValue`, `FacetExtension`, and `FacetCatalog`.
  `FacetCatalog.compose(closure)` resolves identity, applies extensions in closure order, and detects value
  conflicts between unrelated packs, using the `depends_on` relation `PackGraph` already holds. It exposes
  `resolve(name)`, which answers a unique facet, ambiguous, or unknown.
- **Storage:**
  - `FacetsYaml` reads and writes the file, with round-trip fidelity (ADR-0036).
  - `PackFileSet` holds `facets.yaml`.
  - `FileSystemPackInspector` reads it.
  - `CompositionFactsBuilder` adds the declarations and extensions to `PackCompositionFacts`.
- **Rules**, in the references phase, shared with `pack-doctor`:
  - `pack_reference_unqualified` and `pack_reference_pack_missing` for `extends.facet`;
  - `facet_extension_invalid`;
  - `facet_value_conflict` (held until #704's composition semantics settle, at E1's request);
  - the same facet id declared twice **within one pack**, which is `facet_extension_invalid`.

  Two packs that each declare `activity` declare two facets, `a::activity` and `b::activity`. That is allowed (D5,
  AC-X.5): `FacetCatalog` keys facets by (pack, id), and a bare `activity` in a request is then ambiguous.
- **Refusal codes:** kernel `RefusalCode`, the contract's `CharterRefusalCode` enum (additive), and `pack-doctor`
  `Problems`.
- **Tests:** `FacetCatalogTest`, including property tests that composition is independent of the order of the
  closure; `FacetsYamlRoundTripTest`; rule tests; `pack-doctor` parity.

### WP02: Conditions, considerations and allowances on three kinds

- **Pack schemas** (tactic, directive, styleguide):
  - `applicability` (`[{facet, any_of|none_of}]`);
  - `considerations` (nine optional sections; each entry is `text`, plus optional `basis`, `ref`, `id`, `addresses`
    and `artefact`; `basis` is one of `source-stated`, `current`, `derived`);
  - on directive, `explicit_allowances` becomes a list or `{none_declared: {note?, ref?}}`.
- **Domain:**
  - `Condition`, `Considerations` and `Allowances` (a sealed type: `Unspecified`, `NoneDeclared`, `Specified`) as
    value types in `packs.domain`;
  - `Tactic`, `Directive` and `Styleguide` carry them.
- **Storage:** the Yaml, Dso and Binding of the three kinds, with round-trip fidelity. `CompositionFactsBuilder` adds
  `conditionsOf`, and `LayerMerge` carries the winner's own conditions as `MergedClosure.conditions(urn)` (C18).
- **Rules:**
  - `applicability_facet_unknown`;
  - `applicability_value_unknown`;
  - `applicability_condition_unsatisfiable`;
  - `applicability_facet_not_applicable_use`;
  - `applicability_language_reserved`;
  - `considerations_reference_unknown`.

  Each is checked against the closure's `FacetCatalog`, with bare names meaning the pack's own facet.
- **Contract schemas:** `Tactic`, `Directive` and `Styleguide` (and their registration schemas) gain `applicability`,
  `considerations` and the three-state `explicitAllowances`. These are additive. The list form keeps its present
  wire shape.

  The wire form of `none_declared` is `{noneDeclared: {note, ref}}`, an object alternative to the array (`oneOf`).
  **Pre-decided by E1:** if the breaking-change check flags it, use a sibling field instead:
  - YAML `explicit_allowances_none_declared: {note?, ref?}`; wire `explicitAllowancesNoneDeclared`;
  - the list stays as it is;
  - a non-empty list together with the sibling is refused, `allowances_state_conflict`;
  - the ADR records why.

### WP03: Environment, classification and marking

- **Activation document:**
  - an optional `environment: {facts: {<facet>: [values]}}`, in the codec `MEMBERS`, the canonical
    `ActivationConfig` schema, and the contract;
  - no `schemaVersion` bump (pre-decided by E1): a v2 document without the member stays valid. A service built before
    this one refuses a document that carries it, which the changelog fragment notes;
  - validation at write, with `environment_facet_unknown`, `environment_value_unknown` and
    `environment_facet_ambiguous` (`422`);
  - `languages` is unchanged.
- **Domain** (pure):
  - `StatedEnvironment.classify(established, request, catalog)` gives facts with an origin (`established` or
    `request`) and a class (`supplement`, `refinement` or `contradiction`; an established-only fact has class
    `established`);
  - `Applicability.evaluate(conditions, stated)` gives `{outcome, failed[], open[]}`. It is a strong-Kleene
    conjunction over every condition, sorted by facet id. A `contradiction` makes the facet `open`, with reason
    `contradicted`.
- **Reads:**
  - `env` (repeatable, `facet:value[,value]`) on `listEffectiveArtifacts`, `getEffectiveArtifact` (and the per-kind
    effective reads that share it) and the action context;
  - `include=considerations`;
  - each item gains `applicability` (for conditioned items) and `enforcement` (for directives);
  - the answer gains `environment[]` and an `inapplicable[]` index.
  - In-force resolution is called exactly as today.
- **Tags:** `EffectiveTag` and the list cursor digest the normalized `env` (sorted by facet and then by value). The
  activation revision is unaffected.
- **Tests:**
  - **I1-1**, a property test (jqwik, as `InForceResolutionPropertyTest` does): for generated activations and two
    generated environments, the in-force set and its states and reasons are equal, and the revision is equal;
  - `ApplicabilityTest` (the truth table, including `many` intersection, `none_of`, open and contradicted);
  - `StatedEnvironmentTest`;
  - service tests for the tags.

### WP04: Markers and edge words

- **Edge words.** `ClosureViewSession.contextOf` carries, for an item reached through an edge, `relation`, `via`, and
  the edge's `when` and `reason`. They are additive on `EffectiveContextArtifact`.
- **Marker (a)** on an item hidden by an overrider whose mark is not `applicable`: `overriddenBy` plus the overrider's
  outcome. It goes on the effective item and in the skipped report's `overridden` entry.
- **Marker (b)** on a prompt fragment: the outcome of the enhancer that contributed it, on the step prompt read
  (`EffectivePromptFragment`).
- **Marker (c)** on a floor item whose satisfaction rests only on such an overrider (`satisfiedBy` entries with outcomes).
- **Marker (d)** on a context item reached only through roots that are inapplicable: `reachedThrough` with the roots'
  outcomes.
- All markers are additive and computed after marking, from facts that adoption already holds.

### WP05: Example packs, scenarios, demonstration and records

- **Example packs** (`service/packs/src/testFixtures/resources/example-packs/`):
  - `facets-example`, declaring `activity` and `medium`;
  - `book-project`, holding the labelled copies of E3's five artefacts, one styleguide with
    `applies_to_languages: [java]`, an implementation-conditioned overrider of a general styleguide, and an extension;
  - the round-trip expectations updated (I1-2).
- **Scenarios:**
  - `contracts/charter/scenarios/applicability/*.feature` (`@contract`) for each rule;
  - `journeys/journey-13-one-activation-changing-activities.feature`, the I-1 spec §5 reads 1 to 7. It is a new file,
    to stay clear of PR #709.
- **Demonstration:** `scripts/usability/applicable-environments-demo.sh` with readable output. It takes the jar and the
  example packs, and asserts the claims of §5.
- **Records:**
  - ADR-0087, facets and applicability;
  - ADR-0088, considerations and allowances (numbered against `main` and the open PRs: #711 holds 0086);
  - the contract changelog fragment;
  - the guides (check packs, compose packs, HTTP status codes);
  - glossary terms (facet, applicability, considerations, environment);
  - the staged language inconsistency recorded with #712;
  - a changelog entry.

## Order and sequencing

WP01, then WP02, then WP03, then WP04, then WP05. WP05's example packs grow with each WP, so every WP is testable when
it lands.

**#704 (E8).** It touches `packs` composition and sibling contests. It is not in this plan's files, except that
`CompositionFactsBuilder`, `PackRulesets` and `LayerMerge` may overlap. The default is that #704 lands first and this
branch rebases. E8 has been asked.

## Risks

| Risk | Mitigation |
| --- | --- |
| The breaking-change check (oasdiff) may treat `explicitAllowances` becoming `oneOf` (array or object) as a type change | Probe it in WP02 first. If it flags, use the sibling field `explicitAllowancesNoneDeclared` that E1 pre-decided (WP02) |
| The new refusal codes extend a closed response enum | Adding enum values to a *response* is additive for oasdiff's default rules; confirm in WP01. If it flags, refer to E1 and the dispatcher |
| `facets.yaml` changes the pack digest and fingerprint for packs that add it | Expected. Packs without it keep their digest, because the file sits last in the digest order |
| The scope is about 10 to 14 days of work | Five WPs, each landing green on the branch. If the scope slips disproportionately, the authorised fallback applies: rc.4 ships without I-1 |
| Overlap with #704 | Sequence it with E8; rebase |

## Decisions taken here (ordinary implementation decisions)

- Package `packs.domain.facets` for the facet catalogue and evaluation. They are domain concepts, and `activations`
  reaches them through the existing ports.
- Wire field names in camelCase (`any_of` becomes `anyOf` on the wire, as for other fields). The YAML keeps
  snake_case.
- `env` syntax: repeatable `facet:value[,value]`, as the I-1 spec gives it.
