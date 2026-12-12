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

<!-- cspell:ignore COBOL PPP ACAS Unfavourable artefacts organisation's organisational prioritises authorised unauthorised -->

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

The facets are declared by the foundation pack, so their identities are `foundation::activity` and so on. The
artefacts write the bare names, which are unambiguous in these closures (requirements FR-4):

- `activity` (one value);
- `language` (many);
- `medium` (many): `human-facing-text`, `source-code`, `machine-output`;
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
  importance:                # illustrative only: depends on E3 referral R-E3-1 (the released gate step still reads "Proceed … only if 5+ of these 7 apply"); not in the rc.4 artefact
    - { text: "The evidence checklist is a prompt to pause and reassess the problem framing, not a permission gate",
        basis: source-stated, ref: "quickstart_agent-augmented-development@141d273 doctrine/approaches/locality-of-change.md" }
  enabling_forces:
    - { text: "Clear immediate requirements, unlikely to change drastically in the short term", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Enablers" }
    - { text: "Limited lifespan: expected to be decommissioned in the short to mid term", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Enablers" }
  resisting_forces:
    - { id: rf-long-term, text: "Long-term projects where scalability and extensibility are major concerns", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Deterrents" }
    - { text: "Unclear requirements, likely to change significantly", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Deterrents" }
    - { text: "Changes that calcify quickly (public API, schema, wire format) may justify a small upfront investment", basis: current, ref: "open-packs@4f61fe7 reversibility step" }
  contraindications:          # advice to adapt in a named circumstance; not a prohibition
    - { id: ci-regulated, text: "Teams in safety-critical or highly regulated domains may need more upfront investment: adapt the heuristic to compliance or risk thresholds",
        basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Criticism" }
  disadvantages:
    - { id: dr-debt, text: "Consistent under-design accumulates technical debt when new requirements emerge", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Consequences" }
    - { text: "Team demotivation when better design ideas are repeatedly postponed", basis: source-stated, ref: "PPP@fbffe04 avoid_gold_plating#Consequences" }
  mitigations:
    - { text: "Regular reviews and refactoring", basis: source-stated, ref: "PPP@fbffe04", addresses: [dr-debt] }
    - { text: "Future-proofing guidelines for when to anticipate needs; adapt the heuristic to compliance or risk thresholds",
        basis: source-stated, ref: "PPP@fbffe04", addresses: [rf-long-term] }
  rationale:
    - { text: "Present simplicity against future flexibility; reversibility decides it", basis: current }
failure_modes:
  - "Treating the checklist as a licence to ignore architecture"   # misapplication, kept apart from disadvantages
```

| Stated environment | Applicability | Force | Served for judgement | Actor |
| --- | --- | --- | --- | --- |
| `activity: implementation` | applicable | advisory | Every force, drawback and mitigation; the importance statement | How the undertaking's expected lifespan and domain bear on the served forces |
| `activity: analysis` | inapplicable (`activity`) | — | — | — |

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
  contraindications:          # advice to avoid or adapt; not a prohibition
    - { id: ci-domain, text: "Some domains (safety-critical, regulatory) cannot absorb repeated failures: adapt the pattern with simulations or sandboxes",
        basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Criticism; spec-kitty@623057f9 safe-to-fail-experiment.import.yaml" }
  resisting_forces:
    - { text: "The environment prioritises optics over results, punishing failure", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Deterrents" }
    - { text: "An expert in the subject is present", basis: source-stated, ref: "PPP@fbffe04 safe_to_fail#Deterrents" }
  disadvantages:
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

| Established facts (activation) | Request | `safe-to-fail-experiment` | `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS` | Actor |
| --- | --- | --- | --- | --- |
| `regime: [safety-critical]` | `activity: exploration` | applicable, advisory; serves the contraindication `ci-domain` (adapt with simulations or sandboxes) | **applicable, binding** | How to run the experiment within the obligation, and whether it is worth running |
| `regime: [commercial]` | `activity: exploration` | applicable | **inapplicable obligation** (not an exemption): `regime`, stated `commercial`, origin `established` | Weighing the served forces |
| (none) | `activity: exploration, regime: [commercial]` | applicable | **inapplicable obligation**: `regime`, stated `commercial`, origin `request`, class `supplement`. Auditable if the fact was false | Whether the stated fact is accurate |
| `regime: [safety-critical]` | `activity: exploration, regime: [commercial]` | applicable | **applicable, binding**; the request's `commercial` is reported as a **contradiction** and not used (recommended default, D2 mechanism open) | Resolving the contradiction |
| (none) | `activity: exploration` | applicable | **undetermined: binding if applicable**, `open: regime` with its declared values | Whether the system is certified, and so whether the obligation binds; or refer it |

The activations without an established `regime` also show the directive in the notice of requirements FR-12.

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

An asker's statement of the activity decides whether `L2R-002` applies: stating the activity accurately is not relaxing governance (D1).

| Request | `golden-master-characterization` | `java-two-layer-rule` | `L2R-002` |
| --- | --- | --- | --- |
| `activity: analysis, language: [cobol]` | applicable | inapplicable: `failed` = `activity`, `language` | applicable, binding |
| `activity: implementation, language: [cobol, java]` | applicable | applicable | applicable, binding |
| `activity: implementation` | undetermined, `open: language` | undetermined, `open: language` | applicable, binding |
| `activity: drafting, language: [cobol]` | inapplicable (`activity`) | inapplicable (`activity`, `language`) | inapplicable obligation (`activity`, origin `request`) |

The in-force set is the same on every row. Today this takes two activations, or giving up the filtering [observed,
E2 X4].

In a variant, the org activation establishes `language: [cobol, java]`. A request stating `language: [java]` is then a
refinement. A request stating `language: [python]` is reported as a contradiction (requirements FR-3; the mechanism is
open under D2).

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
| `activity: drafting, medium: human-facing-text` | applicable, advisory | inapplicable (`activity`) | Weighing audience segmentation against the served forces |
| `activity: revision, medium: human-facing-text` | applicable, advisory | applicable, advisory | The same, at revision |
| `activity: implementation, medium: source-code` (the same book undertaking) | inapplicable | inapplicable | — |

## Scenario 5: an organisational obligation binding despite an actor's preference

```yaml
id: DIRECTIVE_050                           # Credential Handling Discipline
kind: directive
enforcement: required                       # force: binding
scope: Any action that authenticates to an external system on the human's behalf.   # prose, deliberately not a condition
# no applicability: applicable to every statement
explicit_allowances:
  none_declared:            # what the author declared; not a claim that no authority could grant an exception (D10)
    note: "Never write a working credential into a durable artifact … even temporarily 'to debug and remove later'"
    ref: "DIRECTIVE_050 integrity_rules"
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

The org activation establishes `environment: {facts: {regime: [regulated]}}`.

| Request | Outcome |
| --- | --- |
| `activity: implementation`, from an actor who would prefer to print a token while debugging | `DIRECTIVE_050` applicable, binding; allowances **none declared** by the author, so no author-declared allowance covers the preference. Whether a governing authority grants an exception is outside the artefact (D10). `SECOND_REVIEWER_BEFORE_MERGE` applicable, binding (the established `regime`). The contract has no input for a preference |
| `activity: implementation, regime: [commercial]` | A **contradiction** of the established regime, reported with both values. The directive stays applicable and binding (recommended default; the D2 mechanism is open). If the adopter forbids changing `regime`, it is an unauthorised alteration |
| The same read, for a project that adopts `DIRECTIVE_001` | `DIRECTIVE_001`'s allowances are **unspecified** (the field is omitted), which the read keeps distinct from `DIRECTIVE_050`'s **none declared** |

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
  disadvantages:
    - { text: "Investment in clean contracts can slow teams that only need throwaway prototypes", basis: source-stated, ref: "PPP@fbffe04 easy_to_change#Consequences" }
  alternatives:
    - { text: "Strangler or facade patterns for legacy systems that cannot be made nimble overnight", basis: source-stated, ref: "PPP@fbffe04 easy_to_change" }
```

| Request | Applicability | Force | Charter's answer about suitability |
| --- | --- | --- | --- |
| `activity: design-review` | applicable | advisory | None. The forces are served. Whether refactoring is budgeted, or how teams are measured, is not stated, and is unlikely ever to be. The actor or the team decides within its authority |
| `activity: design-review, regime: [regulated]` | applicable (unchanged) | advisory | None. No condition names `regime`, and Charter does not cross-reference facts with forces (D8) |

## What the artefacts exercise

| Requirement | Scenarios |
| --- | --- |
| FR-1 to FR-3: established and request facts; supplement, refinement, contradiction | 2, 3, 5 |
| FR-5: conditions express pertinence only | 1 |
| FR-8: three outcomes | 2, 3 |
| FR-9: the inapplicable listing with every deciding fact | 2, 3, 4 |
| FR-10: in-force stable across statements | 3 |
| FR-11, FR-12: the five obligation states; binding if applicable; the adopter's notice | 2, 3, 5 |
| FR-13 to FR-16: importance, forces, qualifications, linked mitigations, the three allowance states, no suitability value | 1, 2, 4, 5, 6 |
