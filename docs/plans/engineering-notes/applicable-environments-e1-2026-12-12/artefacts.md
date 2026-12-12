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

<!-- cspell:ignore COBOL PPP ACAS Unfavourable artefacts organisation's organisational prioritises -->

# Applicable environments (E1): representative artefacts

## About these artefacts

The artefacts are in the **candidate shape** from the
[design page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/design/) §4. They are a
**[recommendation]**: no schema accepts them yet.

Where the content comes from:

- E3's drafts (`spec-kitty-open-packs` `claude/e3-intellectual-recovery` at `470b825`), which quote PPP at `fbffe04`.
- Scenario 3 draws on `charter-cobol-migrations` at `2c4ce2a`.
- Items are abridged, and `…` marks an elision.
- `basis` carries E3's markers:
  - `source-stated` = [S];
  - `current` = [C];
  - `derived` = [D], which needs the author's confirmation.
- **All `applicability` conditions are this strand's derivations.** No source states them as conditions, so the pack
  authors must confirm them.

The facets are declared by the foundation pack:

- `activity` (one value);
- `language` (many);
- `medium` (one): `human-facing-text`, `source-code`, `machine-output`;
- `regime` (many): `commercial`, `regulated`, `safety-critical`.

The vocabulary has no lifespan facet. A lifespan makes avoid-gold-plating more or less suitable, but never decides
whether it pertains (requirements FR-5).

In each answer table, the columns are kept apart:

- **Applicability**: Charter, deterministic;
- **Force**: the adopting authority;
- **Served for judgement**: what Charter serves;
- **Actor**: what the actor weighs.

The actor column names the question, never an answer.

## Scenario 1: avoid-gold-plating, short-lived and long-lived undertakings

```yaml
id: avoid-gold-plating
kind: tactic
purpose: >-
  Challenge a proposed design or implementation for complexity that no current, observed need demands,
  so refinement stays proportional to the problem's scope and expected lifespan.
applicability:
  - { facet: activity, any_of: [design, implementation, review] }      # derived
considerations:
  importance:
    - { text: "The evidence checklist is a prompt to pause and reassess the problem framing, not a permission gate",
        basis: source-stated, ref: "quickstart_agent-augmented-development@141d273 doctrine/approaches/locality-of-change.md" }
  enabling_forces:
    - { text: "Clear immediate requirements, unlikely to change drastically in the short term", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Enablers" }
    - { text: "Limited lifespan: expected to be decommissioned in the short to mid term", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Enablers" }
  resisting_forces:
    - { id: rf-long-term, text: "Long-term projects where scalability and extensibility are major concerns", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Deterrents" }
    - { text: "Unclear requirements, likely to change significantly", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Deterrents" }
    - { id: rf-regulated, text: "Safety-critical or highly regulated domains may need more upfront investment", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Criticism" }
    - { text: "Changes that calcify quickly (public API, schema, wire format) may justify a small upfront investment", basis: current, ref: "open-packs@4f61fe7 reversibility step" }
  drawbacks:
    - { id: dr-debt, text: "Consistent under-design accumulates technical debt when new requirements emerge", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Consequences" }
    - { text: "Team demotivation when better design ideas are repeatedly postponed", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Consequences" }
  mitigations:
    - { text: "Regular reviews and refactoring", basis: source-stated, ref: "PPP@fbffe04", addresses: [dr-debt] }
    - { text: "Future-proofing guidelines for when to anticipate needs; adapt the heuristic to compliance or risk thresholds",
        basis: source-stated, ref: "PPP@fbffe04", addresses: [rf-long-term, rf-regulated] }
  rationale:
    - { text: "Present simplicity against future flexibility; reversibility decides it", basis: current }
failure_modes:
  - "Treating the checklist as a licence to ignore architecture"   # misapplication, kept apart from drawbacks
```

| Stated environment | Applicability | Force | Served for judgement | Actor |
| --- | --- | --- | --- | --- |
| `activity: implementation` | pertains | advisory | Every force, drawback and mitigation; the importance statement | How the undertaking's expected lifespan and domain bear on the served forces |
| `activity: analysis` | does not pertain (`activity`) | — | — | — |

The answer is the same for a short-lived and a long-lived undertaking, because nothing about lifespan is a condition.
The difference lies in the actor's reading of the served forces.

## Scenario 2: safe-to-fail under safety-critical or regulatory constraints

```yaml
id: safe-to-fail-experiment
kind: tactic
applicability:
  - { facet: activity, any_of: [exploration] }                          # derived
considerations:
  enabling_forces:
    - { text: "An environment where failure is not punished", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Enablers" }
  resisting_forces:
    - { id: rf-domain, text: "Some domains (safety-critical, regulatory) cannot absorb repeated failures", basis: source-stated,
        ref: "PPP@fbffe04 safe_to_fail#Criticism; spec-kitty@623057f9 safe-to-fail-experiment.import.yaml" }
    - { text: "The environment prioritises optics over results, punishing failure", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Deterrents" }
    - { text: "An expert in the subject is present", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Deterrents" }
  mitigations:
    - { text: "Adapt the experiment with simulations or sandboxes instead of the real system", basis: source-stated,
        ref: "PPP@fbffe04 safe_to_fail#Criticism", addresses: [rf-domain] }
  drawbacks:
    - { text: "No immediate results; increased resource consumption", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Consequences" }
  alternatives:
    - { text: "Consult an expert", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail" }
```

The organisation's obligation is a **separate** artefact, with its own force:

```yaml
id: NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS        # illustrative org directive, not existing content
kind: directive
enforcement: required                          # force: binding
intent: Experiments never run against a certified production system; use a certified simulator.
applicability:
  - { facet: regime, any_of: [safety-critical] }
```

`regime` is not releasable in these activations.

| Standing facts (activation) | Request | `safe-to-fail-experiment` | `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS` | Actor |
| --- | --- | --- | --- | --- |
| `regime: [safety-critical]` | `activity: exploration` | pertains, advisory; serves `rf-domain` and its sandbox mitigation | **pertains, binding** | How to run the experiment within the obligation, and whether it is worth running |
| `regime: [commercial]` | `activity: exploration` | pertains | in `notPertaining`: `regime`, stated `commercial`, origin `standing` | Weighing the served forces |
| (none) | `activity: exploration, regime: [commercial]` | pertains | **binding if it pertains**, `unreleased: regime`: an asker's statement does not release an obligation | Whether the system is certified, and so whether the obligation binds |
| (none) | `activity: exploration` | pertains | **binding if it pertains**, `open: regime` | The same |

The two (none) rows also show in the activation's obligation-coverage notice (requirements FR-12).

## Scenario 3: language guidance during COBOL analysis and Java implementation

The COBOL-to-Java book undertaking keeps one activation throughout, and the activation states no `language`.

```yaml
id: golden-master-characterization          # from charter-cobol-migrations common-core (2c4ce2a); shape illustrative
kind: tactic
purpose: Capture executable outputs of the source system as byte-exact fixtures before porting.
applicability:
  - { facet: activity, any_of: [analysis, implementation] }
  - { facet: language, any_of: [cobol] }
---
id: java-two-layer-rule                     # from charter-packs/java README, "The two-layer rule"
kind: styleguide
applicability:
  - { facet: activity, any_of: [implementation, review] }
  - { facet: language, any_of: [java] }
considerations:
  rationale:
    - { text: "Prevents domain objects whose field order silently depends on a record layout", basis: source-stated,
        ref: "charter-cobol-migrations@2c4ce2a charter-packs/java/README.md" }
---
id: L2R-002                                 # "The source system is the executable spec."
kind: directive
enforcement: required                       # force: binding
applicability:
  - { facet: activity, any_of: [analysis, implementation, review] }
```

The adopter made `activity` releasable, so an asker's statement of the activity decides whether `L2R-002` pertains.

| Request | `golden-master-characterization` | `java-two-layer-rule` | `L2R-002` |
| --- | --- | --- | --- |
| `activity: analysis, language: [cobol]` | pertains | does not pertain: `failed` = `activity`, `language` | pertains, binding |
| `activity: implementation, language: [cobol, java]` | pertains | pertains | pertains, binding |
| `activity: implementation` | undetermined, `open: language` | undetermined, `open: language` | pertains, binding |
| `activity: drafting, language: [cobol]` | does not pertain (`activity`) | does not pertain (`activity`, `language`) | does not pertain (`activity`, a releasable request fact) |

The in-force set is the same on every row. Today this takes two activations, or giving up the filtering [observed,
E2 X4].

In a variant, the org activation states the protected fact `language: [java]`. A request stating `cobol` is then
refused with `422 environment_fact_protected`. That is how an adopter locks a single-language undertaking.

## Scenario 4: editorial guidance, writing and revising a book chapter

```yaml
id: DIRECTIVE_047                           # Audience-Oriented Writing
kind: directive
enforcement: advisory
applicability:
  - { facet: activity, any_of: [drafting, revision] }
  - { facet: medium, any_of: [human-facing-text] }
considerations:
  enabling_forces:
    - { text: "A diverse audience; long-form content; concepts of varying complexity", basis: source-stated, ref: "PPP@fbffe04 target_audience_personas#Enablers" }
  resisting_forces:
    - { text: "Audience homogeneity: segmentation may not add value", basis: source-stated, ref: "PPP@fbffe04 target_audience_personas#Deterrents" }
    - { text: "Time constraints: crafting personas takes effort", basis: source-stated, ref: "PPP@fbffe04 target_audience_personas#Deterrents" }
  rationale:
    - { text: "Naming the audience survives every deterrent; segmenting into personas does not", basis: derived, ref: "E3 draft directive-047" }
---
id: copy-edit-pass                          # illustrative styleguide, not existing content
kind: styleguide
applicability:
  - { facet: activity, any_of: [revision] }
  - { facet: medium, any_of: [human-facing-text] }
```

| Request | `DIRECTIVE_047` | `copy-edit-pass` | Actor |
| --- | --- | --- | --- |
| `activity: drafting, medium: human-facing-text` | pertains, advisory | does not pertain (`activity`) | Weighing audience segmentation against the served forces |
| `activity: revision, medium: human-facing-text` | pertains, advisory | pertains, advisory | The same, at revision |
| `activity: implementation, medium: source-code` (the same book undertaking) | does not pertain | does not pertain | — |

## Scenario 5: an organisational obligation binding despite an actor's preference

```yaml
id: DIRECTIVE_050                           # Credential Handling Discipline
kind: directive
enforcement: required                       # force: binding
scope: Any action that authenticates to an external system on the human's behalf.   # prose, deliberately not a condition
# no applicability: it pertains to every statement
explicit_allowances:
  absent: { text: "Never write a working credential into a durable artifact … even temporarily 'to debug and remove later'",
            basis: current, ref: "DIRECTIVE_050 integrity_rules" }
considerations:
  rationale:
    - { text: "Prevention-first: a surfaced credential cannot be un-surfaced", basis: current }
---
id: SECOND_REVIEWER_BEFORE_MERGE           # illustrative org directive
kind: directive
enforcement: required
applicability:
  - { facet: regime, any_of: [regulated, safety-critical] }
```

The org activation: `environment: {facts: {regime: [regulated]}, protected: [regime]}`.

| Request | Outcome |
| --- | --- |
| `activity: implementation`, from an actor who would prefer to print a token while debugging | `DIRECTIVE_050` pertains, binding, allowances considered absent. `SECOND_REVIEWER_BEFORE_MERGE` pertains, binding (the standing `regime`). The contract has no input for a preference |
| `activity: implementation, regime: [commercial]` | `422 environment_fact_protected`: the actor cannot restate the org's regime |
| The same read, for a project that adopts `DIRECTIVE_001` | `DIRECTIVE_001`'s allowances are **not recorded** (the field is omitted), which the read keeps distinct from `DIRECTIVE_050`'s considered absence |

## Scenario 6: suitability Charter cannot determine

```yaml
id: easy-to-change
kind: tactic
applicability:
  - { facet: activity, any_of: [design, design-review] }
considerations:
  enabling_forces:
    - { text: "A culture that budgets for refactoring and treats it as … work", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Enablers" }
    - { text: "Strong automated test suites", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Enablers" }
  resisting_forces:
    - { text: "Legacy monoliths with deep coupling between UI, logic and persistence", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Deterrents" }
    - { text: "Teams measured purely on … output rather than sustainable pace", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Deterrents" }
    - { text: "High regulatory friction that slows schema or API changes", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Deterrents" }
  drawbacks:
    - { text: "Investment in clean contracts can slow teams that only need throwaway prototypes", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Consequences" }
  alternatives:
    - { text: "Strangler or facade patterns for legacy systems that cannot be made nimble overnight", basis: source-stated, ref: "PPP@fbffe04 easy_to_change" }
```

| Request | Applicability | Force | Charter's answer about suitability |
| --- | --- | --- | --- |
| `activity: design-review` | pertains | advisory | None. The forces are served. Whether refactoring is budgeted, or how teams are measured, is not stated, and is unlikely ever to be. The actor or the team decides within its authority |
| `activity: design-review, regime: [regulated]` | pertains (unchanged) | advisory | None. No condition names `regime`, and Charter does not cross-reference facts with forces (D8) |

## What the artefacts exercise

| Requirement | Scenarios |
| --- | --- |
| FR-1 to FR-3: standing, protected and releasable facts | 2, 3, 5 |
| FR-5: conditions express pertinence only | 1 |
| FR-8: three outcomes | 2, 3 |
| FR-9: `notPertaining` with every deciding fact | 2, 3, 4 |
| FR-10: in-force stable across statements | 3 |
| FR-11, FR-12: binding if it pertains; asker cannot release; coverage notice | 2, 5 |
| FR-13 to FR-16: importance, forces, linked mitigations, considered absent against not recorded, no suitability value | 1, 2, 4, 5, 6 |
