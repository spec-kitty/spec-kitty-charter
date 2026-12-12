---
okf_version: "0.2"
title: "Applicable environments (E1): the rc.4 increment estimate"
description: The smallest coherent applicable-environment increment for Charter rc.4, with its effort, dependencies, qualification implications and the decisions it assumes.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read the summary, the scope table and the decisions the increment assumes; the rest supports them.
  - profile: charter-service-contributor
    guidance_text: Read the scope and the critical path before planning the Mission.
---

<!-- cspell:ignore COBOL Kira Generalised artefacts authorisation behaviour judgements licence -->

# Applicable environments (E1): the rc.4 increment estimate

## Why this page

The Architect "wishes to include the new applicable-environment capability in the next release candidate if
reasonably achievable", as "a preferred inclusion for rc.4, not an unconditional release blocker". The Architect asked
for "the expected implementation effort, dependencies and qualification implications before establishing the final
rc.4 scope" [approved direction, Architect's rulings of 2026-12-12, §2; wayfinder `claude/confident-sagan-5q30br` at
`8fa30fd`].

This page is that estimate. E1 led it with:

- **E2**, for the machinery: charter `claude/e2-charter-machinery` at `366cdc8`, §14;
- **E3**, for the content: its sizing message of 2026-12-12, with drafts at open-packs
  `claude/e3-intellectual-recovery` at `470b825`.

Nothing is built. Effort is in agent-days or implementer-days. These are **[interpretation]**: judgements, not
measurements.

## Summary

- **The increment (I-1) is achievable for rc.4 at about 11 to 15 agent-days of work**, much of it parallel. The
  critical path runs: Charter schemas, then a `pack-doctor` build, then Open-Packs content, then the pairing
  validation.
  - Charter side: 5 to 8 agent-days (E2) plus about 1 day of E1 specification.
  - Open-Packs side: about 5 implementer-days (E3).
- **It meets all six elements of the steer**, with consumption, not only schema. A consumer scenario reads guidance
  for a book undertaking across activities, on one activation.
- **It keeps the semantic options open.**
  - Binding items are never removed. A failed condition is marked (D1-a).
  - An unstated fact is marked undetermined, not assumed (D3-a, for the new facets).
  - Today's language answers are unchanged.
- **Three schema decisions must be ruled before production work:**
  - the staging of the language field (A or B);
  - the facet vocabulary's home (D5);
  - the shape of `considerations` and of considered absence (D7, D10).
  - Also, one hour of the Architect's time to confirm the derived conditions on the Open-Packs artefacts, of which the
    Architect is the upstream author.

## The increment (I-1)

### Scope against the steer

| Element of the steer | What I-1 delivers | Where |
| --- | --- | --- |
| Representation of applicable environments and relevant environmental forces | `applicability` (a conjunction of `{facet, any_of / none_of}`) on tactic, directive and styleguide. A pack-level facet-declaration document; foundation declares `activity`. `considerations` with enabling and resisting forces | Charter pack schemas; Open-Packs foundation |
| Deterministic evaluation of explicitly evaluable conditions | `?env=facet:value` on the effective list and the action context. Three outcomes, every condition evaluated, and an `applicability` record per item. `applies_to_languages` is evaluated as the `language` facet (staging B) | Charter `InForceRequest.admits` (E2 P1 and P2) |
| Actor-interpretable considerations | `considerations` (importance, forces, benefits, drawbacks, linked mitigations, rationale, alternatives; `basis` per item; considered absence), served verbatim on the artefact read and the action context. Edge `when` and `reason` on the context | Charter reads (E2 M-e) |
| Preservation of normative character and legitimate discretion | `force` served per item, taking `enforcement` through unchanged (its source stays with D-C). Binding items are never removed by a condition: a failed condition is marked `unmet` (D1-a). The considered-absent form of `explicit_allowances` (D10-a) | Charter reads; directive schema |
| Representative updated Open-Packs artefacts | Released, add-only, with no change of obligation: avoid-gold-plating, safe-to-fail-experiment, easy-to-change, DIRECTIVE_050, DIRECTIVE_047 (forces only). Optional: a Java conventions styleguide. Kept as examples only: quadruple-a and DIRECTIVE_032 | Open-Packs (E3) |
| Demonstration through an independently useful consumer scenario | A book-undertaking pack in Charter's example packs, with labelled copies. One activation, read across `activity: drafting`, `revision` and `implementation`: the writing guidance pertains to the chapter, not to the Java work. A runnable read script beside M2's, plus an `@contract` journey scenario | Charter example packs, scenarios (E2 M-h) |

### Out of I-1

These are deferred, each with a reason:

- **Full replacement of `applies_to_languages`** (staging A; D6). It needs the lift of 27 artefacts and 6 graph
  fragments, and a major version bump of 7 stack packs, in one PR with the pin bump [observed, E3 sizing].
- **Adoption separated from applicability** (D4). The increment uses the existing filter location, as E2 recommends.
- **Generalised standing facts**, the protected and releasable facets, and the obligation-coverage notice (D1-c, D2).
  For rc.4, the activation's `languages` stays the only standing fact.
- **Conditions on other kinds** (R1), **structured edge conditions** (S5), **profile fit on facets**, and D8 and D9.
- **The rewording of DIRECTIVE_047**, and the obligation changes referred by E3 (R-E3-1 to R-E3-5). They go to the K4
  round.

### Staging the language field: a decision before production

| Option | rc.4 | Cost | Fits C-4? |
| --- | --- | --- | --- |
| **A. Replace now** | `applies_to_languages` removed. All language conditions move into `applicability` | Open-Packs lift (about 0.5 implementer-days by script) in one PR with the pin bump. A major bump for 7 stack packs (DIRECTIVE_018). Charter's 5 kinds × 5 layers are touched (E2: "R1 roughly half again") | Yes |
| **B. Stage** **[recommendation for rc.4]** | `applies_to_languages` stays the sole carrier of the `language` facet. `applicability` refuses a `language` condition until A lands | None now. A lands later as one PR | Yes. One carrier per facet, and no old shape read beside a new one |
| C. Deprecated alias (E3's first suggestion) | Both fields accepted for one release | Small | **No**: it reads the old shape beside the new one |

## Effort

| Part | Owner | Effort [interpretation] |
| --- | --- | --- |
| E1: the Mission's specification: the final contract shapes, acceptance criteria from the requirements page, the scenario texts | E1 | About 1 agent-day |
| M-a: conditions as facts, through `LayerMerge` (the winner's conditions, as for languages) | Charter Mission | ┐ |
| M-b: three-valued `admits`, with candidate and reason rows | Charter Mission | │ |
| M-c: `env` on the effective list, the effective item and the context, in the list tag and the cursor | Charter Mission | │ 5 to 8 agent-days in all (E2), |
| M-d: answer states (marks, `not_pertaining`), with a `### Breaking` contract entry | Charter Mission | │ for R2 on 3 kinds plus one |
| M-e: `considerations`, `force` and edge words served | Charter Mission | │ declaration document |
| M-g: `pack-validation` rules for the grammar and the vocabulary, in `pack-doctor` | Charter Mission | │ |
| M-h: `@contract` scenarios, and the book-undertaking consumer scenario and script | Charter Mission | ┘ |
| In-session adversarial review, proportionate to a contract and domain change | Charter Mission | Included in the Mission |
| Facet declarations in foundation | Open-Packs (E3) | 0.5 implementer-days |
| Five or six representative artefacts in the new shape | Open-Packs (E3) | 1.5 implementer-days |
| Confirmation of derived conditions and facet vocabulary | The Architect, as upstream author | About 1 hour, batched |
| `pack-doctor` validation at rc.4, the `charter.lock` bump, the pairing restamp and release preparation | Open-Packs (E3) | 1 implementer-day, plus waiting time for the rc.4 build |
| Ownership and licence check of `charter-cobol-migrations`, only if its content is reused | — | 0.5 implementer-days (avoided: the demo authors its own content) |

Total: about 11 to 15 agent-days. With E2 and E3 working in parallel, the elapsed time is set by the critical path
below, not by the sum.

## Critical path and dependencies

```mermaid
flowchart LR
  R["Rulings:<br/>staging A/B, D5, D7, D10"] --> SPEC["E1 Mission spec<br/>(~1 day)"]
  SPEC --> CH["Charter Mission<br/>M-a..M-h (5-8 days)"]
  CH --> PD["pack-doctor build<br/>from the release head"]
  SPEC -.-> E3S["E3 stages artefacts<br/>against the spec"]
  PD --> E3V["Open-Packs: charter.lock bump,<br/>artefacts validated (0 violations)"]
  E3S --> E3V
  AC["Architect confirms<br/>derived conditions (~1 h)"] --> E3V
  E3V --> PAIR["rc.4 pairing (M3 / O2)"]
  CH --> Q["rc.4 qualification:<br/>verifyAll on the release head"]
  Q --> PAIR
```

Dependencies [observed or documented, as cited]:

- **Rulings** on staging A or B, D5, D7 and D10. The increment assumes the least committal defaults for D1 and D3, so
  those wait for the K4 round without blocking.
- **The O2 release-gate definition**: the Architect asked for it [approved direction, rulings §2]. The Open-Packs
  pairing depends on it.
- **rc.4's other remediation**: #703, #708, #706, Sonar S5443 and #704 run in parallel [approved direction, rulings §2
  and §3]. A Charter Mission for I-1 touches the same `packs` and `activations` modules as #704 (identifier
  collision), so the two need sequencing or a rebase.
- **ADR-0082's single-walk migration** (#614, #636). The increment adds rows to `admits` and does not depend on it.
- **E3's content** needs the schema shapes fixed (staging is possible against the specification) and a `pack-doctor`
  built from the release head.

## Qualification implications for rc.4

| Gate | Implication |
| --- | --- |
| `verifyAll` on Java 25, strict SHA-256 | Must stay green on the release head. The new code is pure domain logic with property tests, plus additive transport |
| Contract breaking-change check | It flags the enum additions (the `not_pertaining` reason value and the marks; the reason enum and skipped report are closed, #133). That is expected, and it needs a `### Breaking` entry in a 0.x minor (ADR-0022) |
| Whole-pack round trip (ADR-0070) | It must carry `applicability`, `considerations`, the declaration document and considered absence over Charter's example packs, the new undertaking pack included |
| ArchUnit | The evaluation stays in `packs.domain` and `activations.domain`, without Spring, I/O or a clock |
| Contract scenarios | New `@contract` scenarios for the outcomes, plus one journey scenario: the consumer evidence the steer asks for |
| `pack-doctor` in the release | It must carry the new validation rules. Open-Packs must reach 0 violations against it (M3 pairing) |
| Known limitations to document | The language facet keeps today's semantics (staging B). D1 and D3 defaults are provisional. Standing facts are limited to `languages`. `activationsAffected` means "affected under standing facts only" (E2) |
| No PIT | No mutation testing in the Mission (charter.md, ADR-0062) |
| Publication | Remains subject to separate Architect authorisation [approved direction] |

**If I-1 slips** [recommendation]: rc.4 ships without it. The steer makes it preferred, not a blocker. The Charter
Mission lands only when it is green. Its contract change is a 0.x minor of its own, so it can be the first change
after rc.4 without disturbing the rc.4 qualification.

## Decisions the increment assumes

| Decision | What I-1 assumes | Ruling needed before production? |
| --- | --- | --- |
| Staging of the language field | **B**: stage | **Yes** |
| D1, binding items | **D1-a with marks**: never removed; failed conditions shown as `unmet` | No. It is today's behaviour, made visible. The K4 round can move to D1-b, c or d as a policy change |
| D2, where facts come from | Request facts, plus the activation's `languages` as the only standing fact | No |
| D3, unstated facts | **D3-a** for the new facets: in the list, marked undetermined. Language keeps today's answer | No for the new facets |
| D4, separating adoption | Deferred: the existing filter location | No |
| D5, the facet vocabulary | Packs declare facets in one declaration document; foundation declares `activity` | **Yes** |
| D6, replacing fields | Deferred with staging B | — |
| D7, considerations | On tactic, directive and styleguide, as in the requirements (FR-13 to FR-15) | **Yes** |
| D8 | No indicators | No: nothing to build |
| D9 | Not in I-1 | No |
| D10, considered absence on `explicit_allowances` | **D10-a**, needed for DIRECTIVE_050 | **Yes** |

The options for D1, D3 and D10 are worked side by side on the
[options page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/options/).
