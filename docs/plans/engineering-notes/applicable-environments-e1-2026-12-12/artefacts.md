---
okf_version: "0.2"
title: "Applicable environments (E1): representative artefacts"
description: The six scenarios in the candidate shape, each with its artefacts, the stated environment and the answer Charter would give.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
audience:
  - profile: governance-lead
    guidance_text: Read a scenario's answer table to see what Charter decides and what it leaves to the actor.
  - profile: charter-service-contributor
    guidance_text: Use these as the seed for example packs and contract scenarios once the decisions are ruled.
---

<!-- cspell:ignore COBOL PPP ACAS Unfavourable artefacts organisation's organisational -->

# Applicable environments (E1): representative artefacts

## About these artefacts

The artefacts are in the **candidate shape** from the [design page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/design/) §4. They are a
**[recommendation]**: no schema accepts them yet.

**Content provenance.**

- The content is drawn from E3's drafts (`spec-kitty-open-packs` `claude/e3-intellectual-recovery` at `470b825`), which
  quote PPP at `fbffe04`.
- Scenario 3 draws on `charter-cobol-migrations` at `2c4ce2a`.
- The drafts' markers are kept as `source` values:
  - `[S]` source-stated;
  - `[C]` current artefact;
  - `[D]` derived by E3, needs the author's confirmation.
- Abridged items are marked `…`.
- The `applicability` conditions are this strand's derivations **[D]**. No source states them as conditions, so the
  pack authors must confirm them.

The facets used are declared by the foundation pack:

- `activity` (one value);
- `language` (many);
- `medium` (one): `human-facing-text`, `source-code`, `machine-output`;
- `undertaking.lifespan` (one): `short-lived`, `long-lived`;
- `regime` (many): `commercial`, `regulated`, `safety-critical`.

In each answer table, the columns are separate:

- **Applicability**: Charter, deterministic;
- **Force**: the adopting authority;
- **Served for judgement**: Charter serves it;
- **Left to the actor**: suitability.

## Scenario 1: avoid-gold-plating, short-lived and long-lived undertakings

```yaml
id: avoid-gold-plating
kind: tactic
purpose: >-
  Challenge a proposed design or implementation for complexity that no current, observed need demands,
  so refinement stays proportional to the problem's scope and expected lifespan.
applicability:
  - { facet: activity, any_of: [design, implementation, review] }      # [D]
considerations:
  enabling_forces:
    - { text: "Clear immediate requirements, unlikely to change drastically in the short term", source: "[S] PPP Enablers" }
    - { text: "Cost-sensitive work where development time is expensive", source: "[S] PPP Enablers" }
    - { text: "Limited lifespan: expected to be decommissioned in the short to mid term", source: "[S] PPP Enablers",
        indicators: ["undertaking.lifespan:short-lived"] }
  resisting_forces:
    - { text: "Long-term projects where scalability and extensibility are major concerns", source: "[S] PPP Deterrents",
        indicators: ["undertaking.lifespan:long-lived"] }
    - { text: "Unclear requirements, likely to change significantly", source: "[S] PPP Deterrents" }
    - { text: "Safety-critical or highly regulated domains may need more upfront investment", source: "[S] PPP Criticism & Clarifications",
        indicators: ["regime:safety-critical", "regime:regulated"] }
    - { text: "Changes that calcify quickly (public API, schema, wire format) may justify a small upfront investment", source: "[C] reversibility step" }
  drawbacks:
    - { text: "Consistent under-design accumulates technical debt when new requirements emerge", source: "[S] PPP Consequences" }
    - { text: "Team demotivation when better design ideas are repeatedly postponed", source: "[S] PPP Consequences" }
  mitigations:
    - { text: "Regular reviews and refactoring; guidelines for when to anticipate needs", source: "[S] PPP" }
  rationale:
    - { text: "Present simplicity against future flexibility; reversibility decides it", source: "[C], [S] PPP Rationale" }
```

The E3 draft also recommends restoring the checklist's original register as a prompt to reflect, "pause and reassess
the problem framing", in place of the "5+ of 7" gate. That is content, for Open-Packs.

| Stated environment | Applicability | Force | Served for judgement | Left to the actor |
| --- | --- | --- | --- | --- |
| `activity: implementation, undertaking.lifespan: short-lived` | pertains | advisory (tactic) | All forces, including "Limited lifespan" | Whether it fits: here the enablers dominate |
| `activity: implementation, undertaking.lifespan: long-lived` | **pertains** (same answer) | advisory | The same forces | Whether long-term concerns move the threshold for upfront investment. Unfavourable circumstances are not a prohibition |
| `activity: analysis` | does not pertain (`activity`) | — | — | — |

## Scenario 2: safe-to-fail under safety-critical or regulatory constraints

```yaml
id: safe-to-fail-experiment
kind: tactic
applicability:
  - { facet: activity, any_of: [exploration] }                          # [D]
considerations:
  enabling_forces:
    - { text: "An environment where failure is not punished", source: "[S] PPP Enablers" }
    - { text: "Goals can be broken into small, achievable steps", source: "[S] PPP Enablers" }
  resisting_forces:
    - { text: "Some domains (safety-critical, regulatory) cannot absorb repeated failures", source: "[S] PPP Criticism; ledger 623057f9",
        indicators: ["regime:safety-critical", "regime:regulated"] }
    - { text: "The environment prioritises optics over results, punishing failure", source: "[S] PPP Deterrents" }
    - { text: "An expert in the subject is present", source: "[S] PPP Deterrents" }
  mitigations:
    - { text: "Adapt the experiment with simulations or sandboxes instead of the real system", source: "[S] PPP; ledger 623057f9" }
  drawbacks:
    - { text: "No immediate results; increased resource consumption", source: "[S] PPP Consequences" }
  alternatives:
    - { text: "Consult an expert", source: "[S] PPP" }
```

The organisation's obligation is a **separate** artefact, with its own force:

```yaml
id: NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS        # illustrative org directive, not existing content
kind: directive
enforcement: required
intent: Experiments never run against a certified production system; use a certified simulator.
applicability:
  - { facet: regime, any_of: [safety-critical] }
```

| Stated environment | `safe-to-fail-experiment` | `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS` | Left to the actor |
| --- | --- | --- | --- |
| `activity: exploration, regime: [safety-critical]` | pertains, advisory; serves the domain force and the sandbox mitigation | **pertains, binding** | How to run the experiment in a sandbox, and whether it is still worth it |
| `activity: exploration, regime: [commercial]` | pertains | in `notPertaining`: `regime` expected `safety-critical`, stated `commercial` | Suitability under the remaining forces |
| `activity: exploration` (regime unstated) | pertains | **binding if it pertains**, open: `regime` | Whether the system is safety-critical, and so whether the obligation binds |

## Scenario 3: language guidance during COBOL analysis and Java implementation

The COBOL-to-Java book undertaking keeps one activation throughout.

```yaml
id: golden-master-characterization          # from charter-cobol-migrations common-core (2c4ce2a), shape illustrative
kind: tactic
purpose: Capture executable outputs of the source system as byte-exact fixtures before porting.
applicability:
  - { facet: language, any_of: [cobol] }
  - { facet: activity, any_of: [analysis, implementation] }
---
id: java-two-layer-rule                     # from charter-packs/java README, "The two-layer rule"
kind: styleguide
applicability:
  - { facet: language, any_of: [java] }
  - { facet: activity, any_of: [implementation, review] }
considerations:
  rationale:
    - { text: "Prevents domain objects whose field order silently depends on a record layout", source: "[S] java pack README" }
---
id: L2R-002                                 # "The source system is the executable spec."
kind: directive
enforcement: required
applicability:
  - { facet: activity, any_of: [analysis, implementation, review] }
```

The activation holds no `language`. The asker states it at each moment.

| Stated environment | `golden-master-characterization` | `java-two-layer-rule` | `L2R-002` |
| --- | --- | --- | --- |
| `activity: analysis, language: [cobol]` | pertains | does not pertain (`language`) | pertains, binding |
| `activity: implementation, language: [cobol, java]` | pertains | pertains | pertains, binding |
| `activity: implementation` | undetermined (`language`) | undetermined (`language`) | pertains, binding |
| `activity: drafting, language: [cobol]` | does not pertain (`activity`) | does not pertain | does not pertain |

The in-force set is the same on every row. Today this needs two activations, or none of the filtering [observed, E2
X4]. A variant where the org activation fixes `language: [java]` makes a request stating `cobol` refuse with `422`,
which is how an adopter would lock a single-language undertaking.

## Scenario 4: editorial guidance, writing and revising a book chapter

```yaml
id: DIRECTIVE_047                           # Audience-Oriented Writing
kind: directive
enforcement: advisory
applicability:
  - { facet: medium, any_of: [human-facing-text] }
  - { facet: activity, any_of: [drafting, revision] }
considerations:
  enabling_forces:
    - { text: "A diverse audience; long-form content; concepts of varying complexity", source: "[S] PPP target_audience_personas" }
  resisting_forces:
    - { text: "Audience homogeneity: segmentation may not add value", source: "[S] PPP" }
    - { text: "Time constraints: crafting personas takes effort", source: "[S] PPP" }
  rationale:
    - { text: "Naming the audience survives every deterrent; segmenting into personas does not", source: "[D] E3" }
  mitigations:
    - { text: "2 to 4 core personas, tested against real readers", source: "[S] PPP" }
```

| Stated environment | Applicability | Force | Left to the actor |
| --- | --- | --- | --- |
| `activity: drafting, medium: human-facing-text` | pertains | advisory | Whether to segment the chapter's audience |
| `activity: revision, medium: human-facing-text` | pertains | advisory | Check alignment; don't re-segment under homogeneity and time pressure |
| `activity: implementation, medium: source-code` (the same book undertaking) | does not pertain | — | — |

Drafting and revision differ in applicability only for artefacts conditioned on one of the two, for example a
copy-edit styleguide conditioned on `revision`.

## Scenario 5: an organisational obligation binding despite an actor's preference

```yaml
id: DIRECTIVE_050                           # Credential Handling Discipline
kind: directive
enforcement: required
scope: Any action that authenticates to an external system on the human's behalf.   # prose, deliberately not a condition
# no applicability: it pertains to every statement
considerations:
  rationale:
    - { text: "Prevention-first: a surfaced credential cannot be un-surfaced", source: "[C]" }
  discretion:
    absent: "The integrity rule forecloses the obvious exception ('even temporarily to debug and remove later')"
---
id: SECOND_REVIEWER_BEFORE_MERGE           # illustrative org directive
kind: directive
enforcement: required
applicability:
  - { facet: regime, any_of: [regulated, safety-critical] }
```

The org activation: `environment: {facts: {regime: [regulated]}, fixed: [regime], reserved: [regime]}`.

| Request | Outcome |
| --- | --- |
| `activity: implementation` (and the actor would prefer to print a token while debugging) | `DIRECTIVE_050` pertains, binding, discretion considered absent. `SECOND_REVIEWER_BEFORE_MERGE` pertains, binding (`regime` is fixed). The contract has no field for a preference |
| `activity: implementation, regime: [commercial]` | `422 environment_fact_reserved`: the actor cannot restate the org's regime |
| The same read for a project adopting `DIRECTIVE_001` | Its discretion is **not recorded** (section omitted). That is distinct from `DIRECTIVE_050`'s considered absence |

## Scenario 6: suitability Charter cannot determine

```yaml
id: easy-to-change
kind: tactic
applicability:
  - { facet: activity, any_of: [design, design-review] }
considerations:
  enabling_forces:
    - { text: "A culture that budgets for refactoring and treats it as feature work", source: "[S] PPP" }
    - { text: "Strong automated test suites", source: "[S] PPP" }
  resisting_forces:
    - { text: "Legacy monoliths with deep coupling between UI, logic and persistence", source: "[S] PPP" }
    - { text: "Teams measured purely on feature output rather than sustainable pace", source: "[S] PPP" }
    - { text: "High regulatory friction that slows schema or API changes", source: "[S] PPP", indicators: ["regime:regulated"] }
  drawbacks:
    - { text: "Investment in clean contracts can slow teams that only need throwaway prototypes", source: "[S] PPP" }
  alternatives:
    - { text: "Strangler or facade patterns for legacy systems that cannot be made nimble overnight", source: "[S] PPP" }
```

| Stated environment | Applicability | Force | Charter's answer about suitability |
| --- | --- | --- | --- |
| `activity: design-review` | pertains | advisory | None. The forces are served. Whether refactoring is budgeted, or how teams are measured, is not stated and is unlikely ever to be. The actor or the team decides within its authority |
| `activity: design-review, regime: [regulated]` | pertains (unchanged) | advisory | None (D8 deferred). The indicator link is visible to the reader in the served force |

## What the artefacts exercise

| Requirement | Scenarios |
| --- | --- |
| FR-1 to FR-3: stated, fixed and reserved facts | 3, 5 |
| FR-7: three outcomes | 2, 3 |
| FR-8: `notPertaining` with the deciding fact | 2, 3, 4 |
| FR-9: in-force stable across statements | 3 |
| FR-10: binding if it pertains; preference has no carrier | 2, 5 |
| FR-11 to FR-14: considerations; considered absent versus not recorded; no suitability value | 1, 2, 4, 5, 6 |
