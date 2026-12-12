---
okf_version: "0.2"
title: "Applicable environments (E1): capability and design"
description: What Charter and Open-Packs carry today for applicability and judgement support, the candidate designs, and the migration cost of the recommended one.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
audience:
  - profile: charter-service-contributor
    guidance_text: Read the assessment for the code paths, then the recommended design and the migration table.
  - profile: governance-lead
    guidance_text: Read the candidate comparison for why one design is recommended over the others.
---

<!-- cspell:ignore COBOL PPP Kleene Behaviour artefacts serialised specialisation -->

# Applicable environments (E1): capability and design

## 1. Existing capability

### 1.1 Carriers in Charter

| Carrier | Where | Evaluated? | Notes |
| --- | --- | --- | --- |
| `applies_to_languages` | Tactic, styleguide, toolguide, procedure and agent-profile schemas [observed, `contracts/packs/schemas/*.schema.json` at `914d0e6`] | **Yes**, in in-force resolution: `InForceRequest.admits` (`InForceRequest.java:58-71`) and reason `language_filtered` [observed, E2 §3.6] | The languages come from the activation's `languages`. No request can state one [observed, E2 X4]. Locked and floor items bypass the filter (`InForceResolution.java:166-180, 350-362`) [observed, E2]. An absent filter admits everything [observed, E2]. Directives and paradigms have no such field [observed] |
| Profile fit: `language`, `framework` | Profile-selection query parameters; `ProfileSelection.fitsContext` (`:104-118`) [observed, E2] | **Yes, per request**, but only for a specialisation whose parent is in force [observed, E2 X3, X7] | `SpecializationContext` also declares `filePatterns`, `domainKeywords`, `writingStyle` and `complexityPreference`, which nothing reads [observed, E2] |
| Edge `when`, `reason` | `graph-shard.schema.json`, `org-fragment.schema.json`: free strings, outside edge identity [observed] | **No**. Copied and serialised only [observed, E2 §3.3] | Served on suggestion candidates, governance entries and tensions. Not on the action context, references or graph edges, except tensions [observed, E2 X5] |
| Directive `scope`, `explicit_allowances`, `intent` | `directive.schema.json` [observed] | No; served as text | `scope` is prose. `lenient-adherence` requires one allowance or more [observed] |
| Tactic `purpose`, `failure_modes`, `notes` | `tactic.schema.json` [observed] | No; served as text | `failure_modes` describes misapplication [interpretation, open-packs review §CA.3] |
| Glossary `applies_to` (paths, languages, stacks) | `glossary.schema.json` [observed] | No; advisory [observed, E2] | — |
| Node `tags` | Graph shards [observed, E2] | No; round trip only, and refused in fragments | — |
| `directive.enforcement`; preset `required`; `policy` (open, extendable, locked) | Schemas and resolution [observed] | `required` and `locked` take part in in-force resolution; `enforcement` does not [observed, triage D.9] | This is normative force, not applicability |
| Values: `impacts`, `tension` | ADR-0014, ADR-0028 [documented] | `tension` is built and served; `impacts` is not built, and the schemas refuse it [observed, triage C.6] | E4's strand |

All artefact and node schemas are closed (`additionalProperties: false`) [observed], so every new field is a schema
change.

### 1.2 Resolution and reads

[observed, E2 §3.6, §3.8 and X0 to X7]:

- In-force resolution is a pure fixed point over the stored, post-cascade activation document. Its candidates are:
  selected, not denied and admitted by the language filter, **plus every locked artefact**. The requirement floor is
  added with no language check.
- An activity-level read (`…/mission-types/{mt}/actions/{a}/context`) needs an authored recipe:
  - `software-dev/analyze-cobol` answers `404 action_not_found`;
  - `book/draft-chapter` answers `404 mission_type_not_found`.
- The context item envelope carries `kind`, `artifactId`, `packId`, `level`, `state`, `required`, `policy`, `reason`
  and `appliesThrough`. It carries no edge words, no `relation`, `via` or `hops`, and no applicability record.
- Reads are deterministic. Two identical reads give the same `ETag` (X6).

### 1.3 Content in Open-Packs

[observed, open-packs review §CA at `f3349a7`; E3 at `470b825`]:

- Applicability is written as prose:
  - in scope lines, for example DIRECTIVE_052, which excludes greenfield work with no defect under repair;
  - in allowances;
  - in purpose text: 13 files use "Apply when", "Not applicable" or "Do not use when".
- 477 edges carry a prose `when`, and 716 carry a `reason`. The `when` conditions the relation, not the artefact.
- Normative force is concentrated: 47 of 63 directives are `required`, mostly without `explicit_allowances` [observed,
  relayed in triage Part 1].
- None of the ten PPP-derived artefacts carries PPP's enablers, deterrents or consequences.

### 1.4 What was lost, and when

| Loss | When | Evidence |
| --- | --- | --- |
| PPP enablers, deterrents, consequences, mitigations, and "Criticism & Clarifications" (safety-critical and regulated domains) | At adoption, in March 2026; already absent in the first schema-based doctrine | [historical] Ledgers at core `623057f9` asked for some: `avoid-gold-plating.import.yaml`, "Include the deterrents (long-term projects, safety-critical contexts) as step guards"; `safe-to-fail-experiment.import.yaml`, "Safety-critical and regulatory domains require simulation/sandbox adaptations — note in tactic guards". [observed, this strand re-read both ledgers] |
| DIRECTIVE_007, Trade-off Assessment Protocol, with its proportionality clause and "Record project constraints (budget, timeline, team size, regulatory requirements)" | Removed as a side effect in core `db451b8fe` (2026-04-14) | [historical, E3 index §(2)] |
| The UP 020 requester-set leniency dial | Repurposed as the author-set `lenient-adherence` | [historical, open-packs review §E.1] |
| avoid-gold-plating's checklist, turned from a reflection prompt into a permission gate ("Proceed … only if 5+ of these 7 apply … Apply this gate to small additions too") | Core `3e09226fb` | [historical, E3 draft avoid-gold-plating] |

[interpretation] The losses are of two kinds:

- **Applicability that could have been structured but was written as prose**, such as scope lines and "Apply when".
- **Judgement support that was dropped**, such as forces and consequences.

Force was meanwhile *added*, as gates and `required`. This is the reversal the open-packs review names: "suitability
was lost, and obligation was added".

## 2. Requirements against today

| Requirement | Today | Gap |
| --- | --- | --- |
| FR-1, FR-2, FR-3 Stated environment | Activation `languages`; profile `language` and `framework` per request | No request statement on artefact reads; no fixed or reserved facets |
| FR-4 Declared vocabulary | Language values are free strings | No declaration and no validation |
| FR-5, FR-6 Conditions | Language only, on five kinds; none on the adopter's selection | Most facets, and directives and paradigms, have nothing |
| FR-7 Three outcomes | Two-valued; absent admits | Undetermined is missing |
| FR-8 Explanation | `skipped` with `language_filtered` on the effective list | No deciding fact; nothing on the context read |
| FR-9 Adoption separate from applicability | Merged | The language filter sits in in-force resolution |
| FR-10 Binding items | Bypass the filter | No explicit rule |
| FR-11 to FR-14 Judgement support | Scattered prose; `failure_modes` | No carrier for forces, consequences, alternatives or discretion; no considered-absent state |
| FR-15, FR-16 Edges | Prose `when`, not served on the context | Not served; not structured |

## 3. Candidate representations

### 3.1 Applicability

| Option | Shape | For | Against |
| --- | --- | --- | --- |
| **R1. A condition block on the artefact**, over declared facets (recommended) | `applicability: [{facet, any_of / none_of}]` on each guidance kind; the adopter's conditions on a selection; facets declared by packs | One grammar for author and adopter. The existing `applies_to_languages` maps onto it mechanically. Evaluation is a sibling of today's filter (E2 P1). Readable YAML | A schema change on every guidance kind |
| R2. Applicability as graph edges to facet-value nodes (`applies_in`) | `tactic:x applies_in env:activity/analysis` in graph documents | Fits ADR-0064, under which relations are authored only in graph documents | Conjunction and `none_of` are awkward as edges. It mixes "pertains to" with the relation semantics matrix, which already has 14 relations and known losses. Authors must edit two files |
| R3. Tags plus prose (status quo, extended) | Node `tags`, prose scope | No schema change | Not evaluable. It cannot meet FR-7 to FR-10 |

[recommendation] R1. R2 confuses a property of the artefact with a relation between artefacts. ADR-0064 governs
relations, not properties.

### 3.2 Judgement support

| Option | Shape | For | Against |
| --- | --- | --- | --- |
| **J1. An optional `considerations` block** of lists of statements (recommended) | Sections as in FR-11; each item `{text, source?, indicators?}`; a section may be `{absent: <reason>}` | Matches PPP's form and E3's drafts. Lets Charter serve it on any read. Supports the three states of FR-13 | A new schema surface. Risk of form-filling, mitigated by making everything optional |
| J2. A companion pack document | A Markdown pack document with fixed headings, referenced from the artefact | Good for long PPP articles; no new structured fields | Not addressable section by section; the three states of FR-13 are only conventions |
| J3. Prose in existing fields (`purpose`, `notes`, `failure_modes`) | E3's "today-schema variant" | Works now (E3 tier 1) | Mixes misapplication with consequences, and forces with method. Nothing to serve selectively |

[recommendation] J1, with J2 allowed for long-form sources, linked from the block. J3 stays the interim form, and it
lifts mechanically into J1 [interpretation, E3 index].

### 3.3 Where evaluation runs

| Option | Where | Consequence |
| --- | --- | --- |
| Q1. Inside in-force resolution (today's language filter, extended) | `InForceRequest.admits` | The in-force set depends on the environment. Binding bypasses stay implicit. The request cannot take part without changing what "in force" means |
| **Q2. After in-force, as a separate evaluation over the in-force set** (recommended) | A pure `Applicability.evaluate(item conditions, adopter conditions, stated facts)` in the domain, called by the effective, context and profile reads | Adoption is stable. Applicability is per read. Binding is explicit. The `ETag` digests the statement |
| Q3. In the walkers only | Context walk and cascade | Misses the effective list. Duplicates logic across two walk engines (E2 §3.3) |

[recommendation] Q2. In-force resolution loses the language input and gains nothing (D4).

## 4. The recommended design

### 4.1 Facet declaration (in a pack)

A new small artefact kind, `environment_facet`, or one pack document with a list. Either is pack content (D5).
[recommendation] A kind, so that facets compose, merge and appear on the offering like any artefact.

```yaml
# packs/foundation/facets/activity.environment-facet.yaml
schema_version: "1.0"
id: activity
title: Kind of activity
cardinality: one           # one | many
values:
  - { id: analysis,       title: Analysing an existing system or text }
  - { id: design,         title: Designing a change }
  - { id: design-review,  title: Reviewing a design }
  - { id: implementation, title: Implementing a change }
  - { id: review,         title: Reviewing a change }
  - { id: exploration,    title: Exploring options or learning }
  - { id: drafting,       title: Drafting human-facing text }
  - { id: revision,       title: Revising human-facing text }
```

```yaml
# packs/foundation/facets/language.environment-facet.yaml
schema_version: "1.0"
id: language
title: Languages in play
cardinality: many
values: [ {id: java}, {id: python}, {id: cobol}, {id: go}, {id: rust}, {id: typescript} ]
```

A pack may add values to a facet declared by a pack it `depends_on`. It never removes them. This follows ADR-0048,
under which specialist packs only add.

### 4.2 Conditions

```yaml
applicability:                       # a conjunction; omitted = no condition
  - facet: activity
    any_of: [implementation, review]
  - facet: language
    any_of: [java]
```

For a `many` facet, `any_of` holds when the stated set intersects the values, and `none_of` holds when it does not
intersect them.

The adopter's scope sits on a selection in the activation document:

```yaml
selected:
  - kind: styleguide
    id: java-naming
    applicability:
      - { facet: language, any_of: [java] }
environment:                         # standing facts (replaces `languages`)
  facts:  { regime: [regulated] }
  fixed:  [regime]
  reserved: [regime]
```

### 4.3 Evaluation

The evaluation is a three-valued conjunction, in the strong Kleene sense:

```text
evaluate(conditions, stated):
  if conditions is empty: return PERTAINS
  result = PERTAINS
  for c in conditions:
    if c.facet not in stated: result = UNDETERMINED (remember c); continue
    if not holds(c, stated[c.facet]): return DOES_NOT_PERTAIN (with c and stated[c.facet])
  return result
```

The author's and the adopter's conditions are concatenated. Evaluation reads only its arguments.

```mermaid
sequenceDiagram
  participant A as Asker
  participant R as Read (effective / context / profile)
  participant D as Domain
  A->>R: GET ...?env=activity:analysis&env=language:cobol
  R->>D: stated = merge(activation.environment, request) (refuse 422 if a fixed or reserved fact is contradicted)
  R->>D: inForce = InForceResolution.resolve(...) (no language input)
  loop each in-force item
    R->>D: Applicability.evaluate(author + adopter conditions, stated)
  end
  D-->>R: items with applicability {outcome, open, failed}
  R-->>A: 200 items[] (pertains, undetermined), notPertaining[], ETag(digest incl. stated)
```

### 4.4 The answer envelope

```yaml
kind: styleguide
artifactId: java-naming
state: active              # adoption, unchanged
required: false
policy: open
reason: selected
applicability:
  outcome: does_not_pertain          # pertains | does_not_pertain | undetermined
  failed:
    - { facet: language, expected: { any_of: [java] }, stated: [cobol], source: author }
  open: []
```

A binding item that is undetermined carries `required: true` and `applicability.outcome: undetermined`, with `open`
naming the facets. The contract text defines that combination as "binding if it pertains".

### 4.5 The considerations block

```yaml
considerations:
  enabling_forces:
    - text: "Limited lifespan: expected to be decommissioned in the short to mid term"
      source: "PPP@fbffe04 avoid_gold_plating, Enablers"
      indicators: [ "undertaking.lifespan:short-lived" ]   # a cross-reference only; never evaluated (D8)
  resisting_forces:
    - text: "Long-term projects, where scalability and extensibility are major concerns"
      source: "PPP@fbffe04 avoid_gold_plating, Deterrents"
  discretion:
    absent: "Not considered by the source"   # considered absence carries a reason; omit the section if not recorded
```

[recommendation] `indicators` is allowed in the schema from S3, so authors can record the link. Charter does not act
on it until D8 is ruled.

## 5. Compatibility and migration

Charter's model is canonical, and core is not a consumer until incorporation [approved direction, charter.md,
"Designing during the rewrite"]. So compatibility is judged against Charter's own contract and packs.

| Change | Kind | Who is affected | Migration |
| --- | --- | --- | --- |
| `applies_to_languages` → `applicability` (language facet), on 5 kinds | Breaking pack-schema change | Charter example packs; Open-Packs (9 styleguides and any tactics, toolguides, procedures and profiles that carry it [observed, open-packs review §CA.2]) | Mechanical: `applies_to_languages: [a, b]` → `applicability: [{facet: language, any_of: [a, b]}]`; the foundation pack declares `language` with the values in use. E3 or open-packs maintainers apply it with a pin bump |
| Activation `languages` → `environment.facts.language` | Breaking contract change (0.x minor, `### Breaking`) | Stored activation documents in a service's configuration root | Rewritten once at startup by a versioned migration of the stored document, or refused until re-registered. **D-level:** the service has no stored-document migration today [interpretation]; rc.3 users are First Light runs only |
| `language_filtered` reason retired; `notPertaining` and the `applicability` record added | Breaking for clients that read the reason enum; additive otherwise | Contract clients (no released consumer in core [observed, triage D.11]) | Release note |
| In-force set no longer depends on language | Behaviour change | Anyone comparing in-force counts: E2's X4 shows 17 vs 18 by language [observed] | Counts become stable. Applicability carries the difference |
| Language-conditioned items with no language stated: silently in → listed as undetermined | Behaviour change (D3) | Agents that read only the item list | Contract text and an example |
| Locked and floor items subject to applicability conditions | Behaviour change (D1) | Org packs with locked or required items that carry `applies_to_languages` | An audit of Open-Packs for binding items with language conditions before S2 lands (expected few [interpretation]) |
| `considerations`, `environment_facet`, edge `condition` | Additive | — | — |
| Round trip and `pack-doctor` | Extended | Charter example packs, Open-Packs CI | New rules and codes (FR-17) |
| Core | None now | — | Core aligns through the generated client at incorporation [approved direction] |

Ordering [approved direction, charter.md]: Charter's model changes first. Open-Packs follows to stay valid against a
pinned Charter, and no "core first" ordering applies.

[interpretation] The cost is concentrated in S2's activation-document change. Everything else is mechanical or
additive.

## 6. Risks

- **Form-filling.** Authors fill `considerations` to complete a template. Mitigation: no section is required, and the
  not-recorded state is legitimate (C-5).
- **Facet sprawl.** Mitigation: facets are declared and reviewed as content, and a condition on an undeclared value
  is refused.
- **Escape by omission.** An asker leaves a fact unstated to dodge an obligation. Mitigation: undetermined binding
  items stay "binding if it pertains". Adopters fix or reserve the facets they rely on. Authors leave scope as prose
  where a condition could be dodged (scenario 5, AC-5.1).
- **Reading indicators as verdicts.** Mitigation: D8 is deferred, and the contract lint forbids suitability fields
  (AC-X.3).
