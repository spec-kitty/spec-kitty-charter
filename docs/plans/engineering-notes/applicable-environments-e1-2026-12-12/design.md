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

<!-- cspell:ignore COBOL PPP Kleene Behaviour artefacts serialised specialisation Authorised unfavourable authorise behavioural -->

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
- Normative force is concentrated: 50 of 63 directives are `required` (32 of 41 in the built-in members), mostly without `explicit_allowances` [observed, corrected by the open-packs review at `f6ed0b7`;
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
| FR-1 to FR-3 Stated environment | Activation `languages`; profile `language` and `framework` per request | No request statement on artefact reads; no classification of request facts against established ones; no fact origin |
| FR-4, FR-5 Declared vocabulary; pertinence only | Language values are free strings | No declaration, no extension, no validation; no authoring rule |
| FR-6, FR-7 Conditions | Language only, on five kinds; none on the adopter's selection | Most facets, and directives and paradigms, have nothing |
| FR-8 Three outcomes | Two-valued; absent admits | Undetermined is missing. No third state is representable: the reason enum and the 14 skipped buckets are closed [observed, E2 probe P-c, `ec7394e`] |
| FR-9 Explanation | `skipped.languageFiltered` on the effective list and the context read | No deciding fact; the item's declared languages are shown nowhere [observed, E2 P-a] |
| FR-10 Adoption separate from applicability | Merged | The language filter sits in in-force resolution |
| FR-11, FR-12 Binding items; coverage | Locked and floor items bypass the filter, silently: no flag or bucket says they fail it [observed, E2 P-b] | No explicit rule; no protection against misstatement |
| FR-13 to FR-16 Judgement support | Scattered prose; `failure_modes` | No carrier for importance, forces, benefits, disadvantages, mitigations, qualifications or alternatives; no way to tell unspecified from none declared |
| FR-17, FR-18 Edges | Prose `when` and `reason`, served on suggestion candidates, governance entries and tensions only | Not on the context, references or graph edges; not structured |

## 3. Candidate representations

### 3.1 Applicability

| Option | Shape | For | Against |
| --- | --- | --- | --- |
| **R1. A condition block on the artefact**, over declared facets (recommended) | `applicability: [{facet, any_of / none_of}]` on each guidance kind; the adopter's conditions on a selection; facets declared by packs | One grammar for author and adopter. The existing `applies_to_languages` maps onto it mechanically. Evaluation is a sibling of today's filter (E2 P1). Readable YAML | A schema change on every guidance kind |
| R2. Applicability as graph edges to facet-value nodes (`applies_in`) | `tactic:x applies_in env:activity/analysis` in graph documents | Fits ADR-0064, under which relations are authored only in graph documents | Conjunction and `none_of` are awkward as edges. It mixes "pertains to" with the relation semantics matrix, which already has 14 relations and known losses. Authors must edit two files |
| R3. Tags plus prose (status quo, extended) | Node `tags`, prose scope | No schema change | Not evaluable. It cannot meet FR-8 to FR-12 |

[recommendation] R1. R2 confuses a property of the artefact with a relation between artefacts. ADR-0064 governs
relations, not properties.

### 3.2 Judgement support

| Option | Shape | For | Against |
| --- | --- | --- | --- |
| **J1. An optional `considerations` block** of lists of statements (recommended) | Sections as in FR-13; each item `{text, basis, ref?, id?, addresses?, artefact?}`; a section may be `{none_stated: {note?}}` | Matches PPP's form and E3's drafts. Lets Charter serve it on any read. Supports the three states of FR-15 | A new schema surface. Risk of form-filling, mitigated by making everything optional |
| J2. A companion pack document | A Markdown pack document with fixed headings, referenced from the artefact | Good for long PPP articles; no new structured fields | Not addressable section by section; the three states of FR-15 are only conventions |
| J3. Prose in existing fields (`purpose`, `notes`, `failure_modes`) | E3's "today-schema variant" | Works now (E3 tier 1) | Mixes misapplication with consequences, and forces with method. Nothing to serve selectively |

[recommendation] J1, with J2 allowed for long-form sources, linked from the block. J3 stays the interim form, and it
lifts mechanically into J1 [interpretation, E3 index].

### 3.3 Where evaluation runs

| Option | Where | Consequence |
| --- | --- | --- |
| Q1. Inside in-force resolution (today's language filter, extended) | `InForceRequest.admits` | The in-force set depends on the environment. Binding bypasses stay implicit. The request cannot take part without changing what "in force" means |
| **Q2. After in-force, as a separate evaluation over the in-force set** (recommended) | A pure `Applicability.evaluate(item, stated facts)` in the domain, called by the effective, context and profile reads | Adoption is stable. Applicability is per read. Binding is explicit. The `ETag` digests the statement |
| Q3. In the walkers only | Context walk and cascade | Misses the effective list. Duplicates logic across two walk engines (E2 §3.3) |

[recommendation] Q2. In-force resolution loses the language input and its rule E2 (the `InForceRequest.admits` Javadoc names it so), and it gains nothing (D4).

## 4. The recommended design

### 4.1 Facet declaration, identity and composition

D5 approves pack-declared facets with "intelligible facet identity, reuse and composition semantics" [approved
direction]. The mechanism below is a **candidate**.

**Carrier.** One pack-level declaration document, not a new artefact kind. E2 sized a new kind at 3 to 4 days and an
amendment to the kind taxonomy. A document is one schema and one reader into `MergedClosure` [E2 sizing].

**Identity.** A facet is `<declaring-pack>::<name>`, the qualified form Charter already uses for artifact references
(graph-shard endpoint pattern `([a-z0-9-]+::)?kind:id`). Its meaning is its title and description. So:

- two independent packs that each declare `activity` declare `foundation::activity` and `acme::activity`, two facets;
- a bare name is accepted only where it is unambiguous in the closure;
- no name ever silently means two things.

```yaml
# packs/foundation/environment-facets.yaml  (declaring pack: foundation)
schema_version: "1.0"
facets:
  - id: activity                       # identity: foundation::activity
    title: Kind of activity
    description: The kind of work being done at the moment guidance is asked for.
    use: applicability                 # applicability | value-scoping
    cardinality: one                   # one | many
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

**Reuse.** A pack refers to `foundation::activity` (or the bare `activity`, if unambiguous) only when `foundation`
is in its `depends_on` closure. That is the same closure check every other reference gets.

**Composition.** A dependent pack may extend a facet:

```yaml
# a specialist pack that depends on foundation
schema_version: "1.0"
extends:
  - facet: foundation::activity
    values: [ { id: porting, title: Porting a system to another language } ]
```

- An extension adds values. It never removes one, or changes the cardinality or the use. This follows ADR-0048,
  under which specialist packs only add.
- A value id is unique within its facet across the closure. Two unrelated packs that add the same value id produce a
  composition conflict, refused with both packs named (FR-4).

**Domain independence.** Evaluation is generic over facet ids and value ids. No facet, value or domain appears in
Charter's code, and an architecture test pins this (AC-X.7).

**Reuse later** (D9). The condition grammar and the evaluation take no artefact-specific input. They can later be
attached to a step or a form without change.

A pack that conditions on a facet must declare the facet or `depends_on` a pack that does. That includes Charter's
example packs: they need a small facet pack of their own (ADR-0070), because they cannot depend on Open-Packs.

Profile selection's `language` and `framework` become facts in the statement (FR-1). When no pack in the closure
declares them, a request stating them is refused like any undeclared facet. A profile that wants to match on them
needs the declaration [recommendation].

### 4.2 Conditions

```yaml
applicability:                       # a conjunction; omitted = no condition
  - facet: activity
    any_of: [implementation, review]
  - facet: language
    any_of: [java]
```

For a `many` facet, `any_of` holds when the stated set intersects the values, and `none_of` holds when it does not
intersect them. A condition states pertinence only, never a force (FR-5).

The adopter's scope sits on a selection in the activation document, and standing facts replace `languages`:

```yaml
selected:
  - kind: styleguide
    id: java-naming
    applicability:
      - { facet: language, any_of: [java] }
environment:
  facts: { regime: [regulated] }        # established facts
  # How the adopter marks which established facts a request may change is the open D2 mechanism.
  # Protected and releasable facets are one candidate (requirements FR-3).
```

### 4.3 Evaluation

The evaluation is a three-valued conjunction, in the strong Kleene sense. It looks at every condition, so the
explanation is complete and does not depend on the order:

```text
classify(request, established):             # D2: per request fact
  for f in request:
    if f.facet not in established:          class = SUPPLEMENT
    elif consistent(f, established[f.facet]): class = REFINEMENT       # subset (many) or equal (one)
    elif alteration_forbidden(f.facet):     class = UNAUTHORISED_ALTERATION
    else:                                   class = CONTRADICTION
  stated = established, overlaid by SUPPLEMENT and REFINEMENT facts
  contradictions and alterations are reported, and evaluated per the open mechanism
  (recommended default: the established value stands)

evaluate(item, stated):                     # stated: facet -> (values, origin, class)
  conditions = item.author_conditions ++ item.adopter_conditions
  failed, open = [], []
  for c in conditions:
    if c.facet not in stated: open += c; continue
    if not holds(c, stated[c.facet].values): failed += c
  sort failed, open by (facet id, condition origin)
  if failed: return INAPPLICABLE(failed, open)
  if open:   return UNDETERMINED(open)
  return APPLICABLE
```

Force plays no part in evaluation. Binding and advisory items follow the same rule (D1, approved), and force is
reported beside the outcome.

Evaluation reads only its arguments.

```mermaid
sequenceDiagram
  participant A as Asker
  participant R as Read (effective / context / profile)
  participant D as Domain
  A->>R: GET ...?env=activity:analysis&env=language:cobol
  R->>D: stated = classify(request, activation.environment) (contradictions reported)
  R->>D: inForce = InForceResolution.resolve(...) (adoption, without the environment)
  loop each in-force item
    R->>D: Applicability.evaluate(item, stated)
  end
  D-->>R: items with applicability {outcome, failed, open}
  R-->>A: 200 items grouped applicable / undetermined / inapplicable, facts with origin and class, ETag (digests the statement)
```

**Placement** [approved direction for the principle, D4; recommendation for the mechanism]. E2 first threaded the
conditions *inside* `InForceRequest.admits` (E2 §13, `ec7394e`). It then showed that moving a filter out of
`candidate()` would change three things: an overrider's hiding, an enhancer's grounding and floor satisfaction (E2
§14). A marking step that never changes the in-force set avoids all three, and it is what D4 asks for. Today's
language filter stays inside `admits` until the language field is replaced (staging B).

### 4.4 The answer envelope

```yaml
kind: styleguide
artifactId: java-naming
state: active              # adoption, unchanged
required: false            # adoption floor, unchanged
policy: open               # mutability, unchanged
reason: selected
force: advisory            # binding | binding_with_allowances | advisory (new); its source is D-C, an input here
applicability:
  outcome: inapplicable              # applicable | inapplicable | undetermined
  failed:
    - { facet: activity, expected: { any_of: [implementation, review] }, stated: [analysis], factOrigin: request, conditionOrigin: author }
    - { facet: language, expected: { any_of: [java] }, stated: [cobol], factOrigin: request, conditionOrigin: author }
  open: []
```

An item with `force: binding` and `applicability.outcome: undetermined` reads "binding if applicable".
`inapplicable` with `force: binding` is an inapplicable obligation, never an exemption (D1). An item without
conditions carries no `applicability` record: it is applicable. The contract
text defines that combination. `required` and `locked` stay adoption fields, and they say nothing about force.

### 4.5 The considerations block

```yaml
considerations:
  importance:                # illustrative; depends on E3 referral R-E3-1, not in the rc.4 artefact
    - { text: "A prompt to pause and reassess the problem framing, not a permission gate", basis: source-stated,
        ref: "quickstart_agent-augmented-development@141d273 doctrine/approaches/locality-of-change.md" }
  enabling_forces:
    - { id: ef-lifespan, text: "Limited lifespan: expected to be decommissioned in the short to mid term",
        basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Enablers" }
  resisting_forces:
    - { id: rf-long-term, text: "Long-term projects, where scalability and extensibility are major concerns",
        basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Deterrents" }
  mitigations:
    - { text: "Future-proofing guidelines for when to anticipate needs", basis: source-stated,
        ref: "PPP@fbffe04 avoid_gold_plating", addresses: [rf-long-term] }
  qualifications:
    - { text: "Teams in safety-critical or highly regulated domains may need more upfront investment", basis: source-stated,
        ref: "PPP@fbffe04 avoid_gold_plating#Criticism" }
  alternatives:
    none_stated: { note: "The source names no alternative" }
```

The block has no `indicators` and no field that links a force to a facet. Charter has nothing to act on, and the
author has nothing to fill for the machine's sake (D8, C-3).

Allowances stay in the force model, in three states (D10, approved direction; the shape is a candidate):

```yaml
# unspecified: the field is omitted
# explicitly none declared:
explicit_allowances:
  none_declared:
    note: "Never write a working credential into a durable artifact … even temporarily 'to debug and remove later'"
    ref: "DIRECTIVE_050 integrity_rules"
# specified: a list, as today
```

`none_declared` states what the author declared. It does not establish that no governing authority can authorise an
exception, and it attests nothing about the author's diligence (D10). Charter serves it unchanged.

## 5. Compatibility and migration

Charter's model is canonical, and core is not a consumer until incorporation [approved direction, charter.md,
"Designing during the rewrite"]. So compatibility is judged against Charter's own contract and packs.

| Change | Kind | Surfaces affected [observed at `914d0e6`] | Migration |
| --- | --- | --- | --- |
| `applies_to_languages` → `applicability` (language facet), on 5 kinds | Breaking pack-schema and contract change | Pack schemas `tactic`, `styleguide`, `toolguide`, `procedure`, `agent-profile`. HTTP schemas `Tactic.yaml`, `Styleguide.yaml`, `StyleguideRegistration.yaml`, `Toolguide.yaml`, `ToolguideRegistration.yaml`, `Procedure.yaml`, `AgentProfile.yaml`. Charter example packs. Open-Packs: 9 styleguides and any other carriers [observed, open-packs review §CA.2] | Mechanical: `applies_to_languages: [a, b]` → `applicability: [{facet: language, any_of: [a, b]}]`. The foundation pack declares `language` with the values in use. Open-Packs applies it with a pin bump |
| Activation `languages` → `environment` (established facts; the protection mechanism is open, D2) | Breaking contract change (0.x minor, `### Breaking`) | `ActivationConfig.yaml`; the offering contract `contracts/offering/schemas/ActivationConfig.schema.json` and its corpus (`valid/09-languages-empty.json`, `10-languages-symbols.json`, `02-every-member.json`); stored activation documents | Absent `languages` → no `language` fact (unstated). `languages: []` → the stated fact `language: []`, so `any_of` fails and the item is inapplicable, preserving today's "no language". `[a, b]` → `language: [a, b]`. See the note on on-read upgrades below |
| `language_filtered` and `skipped.languageFiltered` retired; `force`, the `applicability` record and the inapplicable listing added | Breaking for clients that read the closed enums (#133 is open); additive otherwise | `EffectiveArtifactReason.yaml`, `SkippedReport.yaml`, the effective and context item schemas | Release note. No released consumer exists in core [observed, triage D.11] |
| Profile selection `language`, `framework` parameters → statement facts | Breaking contract change | `ProfileSelectionContext.yaml`; the profile-selection operations | `?language=java` → `?env=language:java` |
| In-force set no longer depends on language; locked and floor items lose the bypass | Behaviour change (D1, D4) | Anyone comparing in-force counts (E2 X4: 17 against 18 by language [observed]) | Counts become stable, and applicability carries the difference. Before S2 lands, audit Open-Packs for binding items with language conditions. E2's probe P-b shows today's bypass is silent [observed, E2 `ec7394e`] |
| Language-conditioned items with no language stated: silently in → listed as undetermined | Behaviour change (D3) | Agents that read only the item list | Contract text and an example |
| `considerations`, the facet declaration document (with `extends`), `force`, edge `condition` | Additive | — | — |
| `explicit_allowances` gains the `none_declared` form (D10) | Additive: the list form keeps its meaning | `directive.schema.json`, `Directive.yaml` | Existing lists unchanged |
| Round trip and `pack-doctor` | Extended | Charter example packs, Open-Packs CI | New rules and codes (FR-19, FR-20) |
| Core | None now | — | Core aligns through the generated client at incorporation [approved direction] |

**On-read upgrades and C-4** [observed; interpretation]. The service already upgrades a stored activation document on
read: `ActivationConfig.yaml` answers a `schemaVersion: 1` document as its version 2 upgrade, and stores the upgrade
on the next write (tested by `ActivationDocumentUpgradeTest`). Adding a `schemaVersion: 3` upgrade follows that
precedent. It is, however, a reader of the old shape, which C-4 forbids for pack and contract shapes. Whether stored
documents may be upgraded on read, or must be refused until rewritten, is part of D6.

### 5.1 D6 evidence: behaviour changes kept apart from representation migration

D6 approves replacing the language mechanism as direction, and asks for compatibility and migration evidence that
"distinguish[es] intentional behavioural changes from representation migration" [approved direction]. The evidence
below is from E2's code reading and probes, and from E3's content census.

**Representation migration**: the same meaning in a new shape.

| Change | Evidence | Who must act |
| --- | --- | --- |
| `applies_to_languages: [a, b]` → `applicability: [{facet: language, any_of: [a, b]}]` | 5 pack kinds; about 35 main classes [E2]; 27 Open-Packs artefacts and 6 graph fragments [E3] | Charter (schemas, bindings); Open-Packs (a scripted lift; 7 stack packs bump major under DIRECTIVE_018) |
| Activation `languages` → established facts `language` | `ActivationConfig.yaml`, the offering contract and its corpus [observed] | Stored activations (on-read upgrade or rewrite, see below) |
| `language` values declared in a facet declaration | E3's census: java, python, javascript, typescript, kotlin, go, rust, php, twig, css, html (and cobol). css, html and twig may need a separate facet (open-packs #202 keeps runtime families out) | Open-Packs |

**Intentional behaviour changes**: different answers. Each follows from an approved ruling:

| Change | Today [observed] | After | Ruling |
| --- | --- | --- | --- |
| A language-mismatched advisory item | Not adopted (`language_filtered`) | Adopted, marked inapplicable | D4 |
| A locked or floor item that fails a language condition | Silently in force (E2 P-b) | Adopted, marked inapplicable, as an inapplicable obligation | D1, D4 |
| A language-conditioned item when no language is stated | Silently in (an absent filter admits) | Marked undetermined | D3 |
| A Java-only overrider in a COBOL activity | Not adopted, so it hides nothing | Adopted, so it hides its target. Reported with a marker | D4 (E2 §15) |
| In-force counts across languages | 18 against 17 on the example packs (E2 X4) | Equal; applicability carries the difference | D4 |
| Language as a request fact | Not possible | Possible; contradiction with the activation's fact is reported | D2 (the mechanism is open) |

The two tables can ship separately: first the representation, with today's behaviour, then the behaviour. Or they
can ship together. That is the staging decision (A or B), which the
[rc.4 estimate](/plans/engineering-notes/applicable-environments-e1-2026-12-12/rc4-increment/) works out.

**On-read upgrades and C-4** [observed; interpretation]. The service already upgrades a stored activation document on
read: `ActivationConfig.yaml` answers a `schemaVersion: 1` document as its version 2 upgrade, and stores the upgrade on
the next write (tested by `ActivationDocumentUpgradeTest`). A `schemaVersion: 3` upgrade would follow that precedent.
It is, however, a reader of the old shape, which C-4 forbids for pack and contract shapes. Whether stored documents
may be upgraded on read, or must be refused until rewritten, belongs with the staging decision.

Ordering [approved direction, charter.md]: Charter's model changes first. Open-Packs follows to stay valid against a
pinned Charter, and no "core first" ordering applies.

## 6. Risks

All entries are [interpretation].

- **Form-filling.** Authors fill `considerations` to complete a template. Mitigation: no section is required, and the
  not-recorded state is legitimate (C-5).
- **Facet sprawl.** Mitigation: facets are declared and reviewed as content, a condition on an undeclared value is
  refused, and the foundation declares only facets that some condition needs.
- **Suitability smuggled into conditions.** An author writes a resisting force as a condition, for example `none_of:
  [long-lived]`, and Charter then reports an unfavourable circumstance as non-pertinence. Machines cannot detect
  this. Mitigations: the authoring rule FR-5, content review in Open-Packs, and a vocabulary without force-shaped
  facets.
- **Escape by omission.** An asker leaves a fact unstated. Mitigation: an undetermined obligation stays "binding if
  applicable", and is never dropped (D3).
- **Escape by misstatement.** An asker states a false fact so that an obligation becomes inapplicable. The Architect
  ruled that stating accurate facts is not in itself relaxing governance, and imposed no tighten-only rule (D1, D2).
  Mitigations:
  - a request can never silently replace an established fact; a contradiction is reported (FR-3);
  - every inapplicable outcome records the deciding facts and who stated them, so circumvention is auditable by
    enforcement, outside Charter;
  - the notice of FR-12 tells the adopter which obligations rest on facts it has not established.
- **Misstatement for advisory items.** An asker who states a false fact loses advisory guidance. That is the asker's
  own loss, and it does not affect obligations. Accepted [recommendation].
- **Highlighting as nudging.** Any mechanism that singles out forces against stated facts would steer suitability. For
  that reason the design carries no indicators (D8).
