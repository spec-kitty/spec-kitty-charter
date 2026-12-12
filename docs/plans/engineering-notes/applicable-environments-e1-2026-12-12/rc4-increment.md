---
okf_version: "0.2"
title: "Applicable environments (E1): the rc.4 increment estimate"
description: The smallest coherent applicable-environment increment for Charter rc.4, under two stagings, with effort, dependencies, qualification implications and the decisions each assumes.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read the summary and the A-against-B table; the rest supports them.
  - profile: charter-service-contributor
    guidance_text: Read the scope, the critical path and the known limitations before planning the Mission.
---

<!-- cspell:ignore COBOL Kira artefacts authorisation authorised stabilisation -->

# Applicable environments (E1): the rc.4 increment estimate

> **Superseded in part (2026-12-12, later the same day).** The Architect authorised I-1 under staging B, and then
> clarified that Charter is pre-stabilisation, so breaking contract changes are acceptable (wayfinder `2bbe557` and
> `c9e2bda`). This page's "additive only" claims no longer hold. The reconciled estimate and the critical path are in
> the [I-1 specification](/plans/engineering-notes/applicable-environments-e1-2026-12-12/i1-specification/), §7. This
> page is kept as the record of the estimate given before the scope decision.

## Why this page

The Architect wants the applicable-environment capability in rc.4 "if reasonably achievable", as "a preferred
inclusion for rc.4, not an unconditional release blocker". The Architect asked for "the expected implementation effort,
dependencies and qualification implications before establishing the final rc.4 scope". The Architect then ruled D1 to
D4 and approved their semantics, but no schema, grammar, migration mechanism or API change [approved direction,
2026-12-12; wayfinder `claude/confident-sagan-5q30br` at `8fa30fd` and `e661fe3`].

E1 led this estimate with:

- **E2**, for the machinery: charter `claude/e2-charter-machinery` at `366cdc8` (§14) and `1de53a1` (§15), with its
  sizing messages;
- **E3**, for the content: open-packs `claude/e3-intellectual-recovery` at `e185651`, with its sizing messages.

Nothing is built. Effort is in agent-days and implementer-days, and every figure is **[interpretation]**: a judgement,
not a measurement.

## Summary

- **Staging B is achievable for rc.4 at about 10.5 to 13.5 days of work.**
  - Charter: 6 to 8 days, plus 0.5 to 1 day for the reporting markers.
  - The E1 specification: about 1 day.
  - Open-Packs: 3 to 3.5 days.

  Its contract change is **additive only**. It changes no existing answer, and it needs no ruling on the D2 mechanism.
- **Staging A costs about 18 to 24 days.** Its contract change is breaking, and it puts the Open-Packs migration on
  the rc.4 critical path. It also **cannot be finished until the D2 protection mechanism is ruled**, because language
  facts would then come from both the activation and the request.
- **Recommendation: B for rc.4, A as the next increment** once the D2 mechanism is ruled [recommendation].
- Both stagings meet all six elements of the steer, and both demonstrate D4 with the COBOL, Java and book scenario on
  one unchanged activation.

## The increment under staging B (recommended)

### What it is

`applies_to_languages` stays the only carrier of language, and it is evaluated as today. The new `applicability`
carries the new facets, `activity` first. A `language` condition in it is refused until A.

| Element of the steer | What B delivers |
| --- | --- |
| Representation of applicable environments and environmental forces | `applicability` (a conjunction of `{facet, any_of / none_of}`) on tactic, directive and styleguide. A pack-level facet-declaration document, in which foundation declares `activity`. `considerations` with enabling and resisting forces, benefits, drawbacks, linked mitigations, rationale and alternatives |
| Deterministic evaluation of explicitly evaluable conditions | `?env=activity:…` on the effective list and the action context. A pure step marks each adopted item **applicable**, **inapplicable** or **undetermined**, with all failed and open conditions. It never changes the in-force set (D4). A property test pins that the request facts never change the in-force set or its `ETag` |
| Actor-interpretable considerations | `considerations` served verbatim on the artefact read and the action context, with each item's `basis` and source. Edge `when` and `reason` on the context. For every open facet, its declared values (D3) |
| Preservation of normative character and legitimate discretion | `force` is passed through, and its source stays with D-C. An inapplicable obligation is marked as such, never as exempt (D1). Allowances are served, including the considered-absent form (D10-a), so an authorised exception stays distinct from inapplicability |
| Representative updated Open-Packs artefacts | Released and add-only, with no change of obligation: avoid-gold-plating, safe-to-fail-experiment, easy-to-change, DIRECTIVE_050 (unconditional, with considered-absent allowances: E3 conditions an obligation only where readers will state the facet and showing it elsewhere would mislead), and DIRECTIVE_047 (forces only) |
| Demonstration through an independently useful consumer scenario | A book-undertaking pack in Charter's example packs, with labelled copies. One activation is read for COBOL analysis, Java implementation and chapter writing. The writing guidance applies to the chapter and not to the Java work. The activation is never written between the reads. A runnable read script beside M2's, plus an `@contract` journey scenario |

### Reporting markers

These come from E2's analysis under D4; they need no change to the resolver. Overrides, enhancers and the floor are
adoption-level, so they can be affected by items that are inapplicable in the current activity. Four markers make that
visible:

- (a) a hidden target is marked "overridden by an item that is inapplicable or undetermined here";
- (b) a prompt fragment carries the applicability of the enhancer that contributed it;
- (c) a floor item satisfied by an inapplicable overrider gets the same marker as (a);
- (d) an item reached only through an inapplicable root says so.

Each costs 0.5 to 1 day in all [E2]. [recommendation] Include them: without them an actor cannot tell why nothing
applies to a topic.

### Known limitations under B, to be documented

- **A staged inconsistency for language** [E2 §15]. An advisory item that fails the language filter is *not adopted*
  (`language_filtered`). An item that fails a new-facet condition is *adopted but inapplicable*. The difference shows
  on the wire. Language moves to the operational layer with A.
- **Only `activity` is evaluated per request.** Language stays an activation fact, so the COBOL and Java parts of the
  demonstration vary by activity, with the activation's `languages` set to `[cobol, java]`.
- **No established facts beyond `languages`.** Request facts for the new facets therefore cannot contradict anything,
  so the D2 mechanism is not needed for B.
- The D1 states are shown for the new facets only. A locked or floor item that fails the language filter stays
  silently in force, as today (E2 probe P-b).

### Effort and contract under B

| Part | Owner | Effort |
| --- | --- | --- |
| The Mission's specification: the final shapes, acceptance criteria, scenario texts | E1 | About 1 agent-day |
| `applicability` on 3 kinds, the declaration document and reader, `pack-doctor` rules | Charter Mission | ┐ |
| Marking evaluation (a pure function over conditions and facts) and grouping in the effective and context assemblers | Charter Mission | │ 6 to 8 agent-days in all [E2] |
| `env` on the list and the context; `ETag` and cursor digests | Charter Mission | │ |
| `considerations`, `force` and considered-absent allowances: parsed, round-tripped and served | Charter Mission | │ |
| Example packs, the round-trip expectations, `@contract` scenarios and the book consumer scenario | Charter Mission | ┘ |
| Reporting markers (a) to (d) | Charter Mission | 0.5 to 1 agent-day [E2] |
| In-session adversarial review at the plan point and before merge (charter.md) | Charter Mission | Included |
| Foundation facet declaration, 5 artefacts, validation and pin pairing | Open-Packs | 3.0 implementer-days [E3] |
| Labelled copies for the demonstration | Open-Packs | +0.5 implementer-days [E3] |
| Confirmation of the derived conditions and facet values | The Architect, as upstream author | About 1 hour, batched |

**Contract under B:** additive only [E2]. The outcome sits in a new field with its own schema, nothing leaves the
in-force set, and `language_filtered` is unchanged. No `### Breaking` entry is needed.

## The increment under staging A

A replaces `applies_to_languages` by `applicability` on five kinds, with no dual reader (C-4). It moves language to the
operational layer, retires `language_filtered`, and checks request language against the activation's.

| Part | Effort |
| --- | --- |
| Everything in B | 6 to 8 days, plus markers |
| Language to the operational step, `language_filtered` and its bucket retired, profile-selection fit kept consistent | 2 to 3 days [E2] |
| The D2 contradiction check between the activation's `languages` and a request language | 1 to 2 days, **once a mechanism is ruled** [E2] |
| The lift on 5 kinds in Charter (no dual reader) | 3 to 4 days [E2] |
| Open-Packs: B's work, plus the lift of 27 artefacts and 6 graph fragments, the vocabulary-guard rewrite, 7 stack-pack major bumps with upgrade notes, one PR with the pin bump (restamping all 19 packs), and an adopter note | 4.75 to 5 days [E3] |
| E1 specification | About 1 day |

Total: about 18 to 24 days.

**Contract under A:** breaking (ADR-0022, a 0.x minor with `### Breaking`). It changes existing answers:
language-filtered items become adopted and marked inapplicable. Under the markers, a Java-only overrider now hides its
target in a COBOL activity, where today it is not even adopted [E2].

**Risk under A** [E3]: the pin-bump PR cannot land partially, and every org adopter of a stack pack must move its pin
and its activation together.

## A against B

| | B (recommended for rc.4) | A |
| --- | --- | --- |
| Effort | About 10.5 to 13.5 days | About 18 to 24 days |
| Contract | Additive | Breaking |
| Existing answers | Unchanged | Changed for language |
| Rulings needed first | D5, D7, D10 (schema); the staging | The same, plus the **D2 protection mechanism**, which is not ruled |
| Open-Packs on the rc.4 critical path | Only the artefacts and the pairing | The whole lift, in one PR with the pin bump |
| D4 for language | Staged inconsistency, documented | Consistent |
| C-4 | Satisfied: one carrier per facet | Satisfied |

## Critical path and dependencies (B)

```mermaid
flowchart LR
  R["Rulings:<br/>staging, D5, D7, D10"] --> SPEC["E1 Mission spec<br/>(~1 day)"]
  SPEC --> CH["Charter Mission<br/>(6-9 days)"]
  CH --> PD["pack-doctor build<br/>from the release head"]
  SPEC -.-> E3S["E3 stages artefacts<br/>against the spec"]
  PD --> E3V["Open-Packs: charter.lock bump,<br/>0 violations"]
  E3S --> E3V
  AC["Architect confirms<br/>derived conditions (~1 h)"] --> E3V
  E3V --> PAIR["rc.4 pairing (M3 / O2)"]
  CH --> Q["rc.4 qualification:<br/>verifyAll on the release head"]
  Q --> PAIR
```

Dependencies:

- **Rulings needed before production:** staging (A or B), D5 (the facet vocabulary's home), D7 (the `considerations`
  shape) and D10 (the considered-absent form of allowances). Under the Architect's rulings, the schema itself still
  needs approval.
- **The O2 release-gate definition**, which the Architect asked for [approved direction]. The pairing depends on it.
- **Other rc.4 work.** #704 (identifier collision) touches the same `packs` modules, so the two need sequencing or a
  rebase. #703, #708, #706 and Sonar S5443 are independent.
- **ADR-0082's single walk** (#614, #636): there is no dependency. Marker (d) touches `ClosureViewSession.contextOf`,
  which is near that work.
- **One or two new ADRs**: applicability with facet declarations, and considerations. Their numbers are chosen against
  `main` and the open PRs.

## Qualification implications for rc.4 (B)

| Gate | Implication |
| --- | --- |
| `verifyAll` on Java 25, strict SHA-256 | Must stay green on the release head. It touches the `packs`, `activations` and contract modules |
| Contract breaking-change check | No break under B. The additions are new fields and parameters |
| Whole-pack round trip (ADR-0070) | It must carry `applicability`, `considerations`, the declaration document and considered absence, over Charter's example packs including the book pack |
| Property tests | The in-force set and its `ETag` are independent of request facts (D4) |
| ArchUnit | The evaluation stays in the domain, with no Spring, I/O or clock |
| Contract scenarios | `@contract` scenarios for the three outcomes, plus the journey scenario: the independent-utility evidence |
| `pack-doctor` in the release | It carries the new rules. Open-Packs must reach 0 violations against it (M3) |
| Documented limitations | The B limitations above, and the provisional D2 handling (not reachable under B) |
| No PIT | No new module, so no first-floor run (charter.md, ADR-0062) |
| Publication | Remains subject to separate Architect authorisation |

**If it slips:** rc.4 ships without it. Because B is additive, it can land as the next 0.x minor without disturbing
the rc.4 qualification.

## Decisions each staging assumes

| Decision | B | A |
| --- | --- | --- |
| D1 to D4 | Ruled: approved. Implemented for the new facets | Ruled: approved. Implemented for all facets |
| D2 protection mechanism | Not needed (no established facts for the new facets) | **Needed** for language |
| D5, the facet vocabulary in packs | Needed | Needed |
| D6, replacing the fields | Deferred | Done |
| D7, considerations | Needed | Needed |
| D8 (no indicators), D9 (not now) | No work | No work |
| D10, considered-absent allowances | Needed for DIRECTIVE_050 | Needed |

The semantics of D1, D3 and D10 are worked option by option on the
[options page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/options/).
