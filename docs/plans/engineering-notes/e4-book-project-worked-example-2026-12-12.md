---
okf_version: "0.2"
title: "E4: values and creeds worked through the book project"
description: How values and creeds inform establishment and consultation for the COBOL-to-Java book, shown by a deterministic reference calculator over real artifacts.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-values-and-creeds-2026-12-12
  - plans/engineering-notes/e4-decision-scenarios-2026-12-12
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0028-impacts-is-a-value-list-and-tension-is-a-relationship
audience:
  - profile: governance-lead
    guidance_text: Read "What works" and the walk-through. The last section is the one consolidated referral for values and creeds.
  - profile: charter-service-contributor
    guidance_text: The calculator in scripts/analysis/values is a reference for the semantics, not the service. Its tests pin each rule.
---

# E4: values and creeds worked through the book project

<!-- cspell:ignore realises judgements organisation organisational artefact artefacts behaviour behavioural realised realising consultancy idiomatic Pareto parameterised authorised -->

**Status: candidate design with a working reference, not a decision.** This page answers K4's request of 2026-12-12
(wayfinder dispatch branch @ `c9e2bda`): "substantive domain design and worked examples: how values and Creeds inform
selection and establishment, worked through the book project". It is separate from I-1 and changes nothing in I-1.

It builds on the [E4 note](/plans/engineering-notes/e4-values-and-creeds-2026-12-12/) and the
[decision scenarios](/plans/engineering-notes/e4-decision-scenarios-2026-12-12/). The semantics come from the E4 note:
C1 to C9 are its calculations, and FR-V are its requirements.

## What works, with its evidence

| Capability | Evidence |
|---|---|
| Values and creeds, written at three holders, load and are validated: a value set with a project extension, organization and project creeds with tenets and preferences, profile creeds, and impact statements by author and by assessor | `scripts/analysis/values/book_project.yaml` loads. Six tests refuse malformed statements: no rationale, a strength outside −2..+2, a preference outside [-1, 1], a value-scoping facet used for applicability. |
| **Establishment.** For "which approach should the code chapters adopt?", Charter-side calculations narrow the candidates and show the trade-off without choosing | C7 drops the candidate that holds an exclusion. C8 declines to rank the remaining three: each holds an artifact with no statement on some preferred value that another does not hold, so they are incomparable (unknown is not neutral). C5 shows two creed tenets that nothing in the selection realizes. C9 orders only on request, with the actor's weights, and shows a tie. |
| **Consultation.** One activation serves five activities. What the values say changes with the stated facts, and adoption never changes | R2 against R3: the same artifacts, but the organization's conditional assessment ("deters Maintainable when long-lived") counts only in R3. In R4 it is **undetermined**, because no lifespan is stated. R5's request-scoped preference overrides the project's, shown as overridden. |
| Unknown is not neutral; assessors are not averaged; profile numbers are withheld (DR-2) | Tests `UnknownIsNotNeutral`, `test_assessors_are_kept_apart_never_averaged` and `test_profile_numbers_are_withheld_from_every_calculation`. The output lists unknown counts everywhere. |
| An obligation is read from force, not adoption, and allowances keep their three states (E1, D10) | C4 marks `DIRECTIVE_050` as binding with allowances "none-declared", and never says "no exception possible". (At the pinned source only: as merged on open-packs main `7bb23fb`, 050 writes no allowances, so it reads "unspecified".) The locked `plain-language` styleguide is advisory, so it is not an obligation. Test: `test_bound_reads_force_not_adoption`. |
| The calculations are deterministic | `test_report_matches_the_committed_output` regenerates `book_project.out.md` byte for byte. 22 tests pass (PyYAML needed): `python3 -m unittest discover -s scripts/analysis/values -p 'test_*.py'`. |

**What the evidence is.**

- [observed] The calculator ran on 2026-12-12 against the dataset in this branch.
- [interpretation] It is a reference for the semantics. The service would implement them against its own model, and
  nothing here is wired into the service.

**What is real and what is illustrative.**

- *Real* (spec-kitty-open-packs @ `8cdc2ea`; E3's staged copies on `claude/e3-intellectual-recovery` @ `2ac521f`):
  - the artifacts and their enforcement;
  - the considerations of the five E3 artifacts;
  - the tension `DIRECTIVE_024` ↔ `DIRECTIVE_025` and its reconciler;
  - the AMMERSE definitions.
- *Illustrative*:
  - every impact number. No open-packs artifact carries value data, and each illustrative impact quotes the
    artifact's own words as its rationale;
  - the creeds;
  - the `book` value extension and its two value-scoping facets;
  - two book tactics, `literal-translation` and `idiomatic-redesign`;
  - their `excludes`, two `supports` and one `tension`.

## The walk-through: the library, with values

K4's library example has four acts: packs are books, Charter is the library, a client establishes which books to live
by, then consults them as its work changes. The table shows where values and creeds act at each step.

| Library act | What is stated (and by whom) | What Charter computes | What the actor decides |
|---|---|---|---|
| **Publish** | Authors state artifacts, considerations and impact statements; the book author states evaluative relations (`supports`, `tension`, `excludes`). | Nothing: the statements are validated and served. | — |
| **Assess** (optional) | An assessor states its own view of an artifact it does not hold. Here the organization says `avoid-gold-plating` deters Maintainable when the code is long-lived, citing the author's own disadvantage `dis-debt`. | Kept attributed, beside the author's view, never merged. | — |
| **Establish** | The organization and the project state creeds: tenets with their basis, and preferences with scope, rationale and provenance. | C7, C8, C5, C3, and C9 if asked. | Which approach to adopt, within its authority. |
| **Consult** | A request states its activity and any request-scoped facts or preferences. | Applicability (E1), then C1, C2, C3, C4 and C6 over what pertains. | How to proceed, using the information and its discretion. |

```mermaid
sequenceDiagram
    autonumber
    participant Au as Authors and assessors
    participant Ch as Charter (deterministic)
    participant Pr as Book project (holder)
    participant Ac as Actor (specialist)
    Au->>Ch: artifacts, considerations, impact statements, supports · tension · excludes
    Pr->>Ch: creed: tenets + preferences (operator, with rationale)
    Pr->>Ch: "which approach for the code chapters?" + constraints
    Ch-->>Pr: C7 satisfying set, C8 dominance or incomparability, with reasons, C5 unrealised tenets (no order)
    Note over Pr: decides, and adoption is the project's act
    Ac->>Ch: consult: activity, request facts, request preferences
    Ch-->>Ac: what pertains, value profile, misalignments, findings, bound obligations, holder differences
    Note over Ac: assesses suitability, acts within discretion
```

### Establishment: which approach should the code chapters adopt?

The project prefers:

- behavioral fidelity +0.9;
- reader comprehension +0.8;
- Minimal +0.6;
- Extensible −0.3;
- Maintainable +0.2, overriding the organization's +0.5.

The question is asked for chapter listings (`book::lifespan: short-lived`). The base selection holds `DIRECTIVE_010`,
`DIRECTIVE_036`, `DIRECTIVE_050`, `DIRECTIVE_047`, `plain-language` and `java-conventions`. The actor states two
constraints: `DIRECTIVE_036` must be included, and no exclusion may stand.

**C7.** `literal`, `idiomatic` and `idiomatic-lean` satisfy the constraints. `both-translations` fails, because
`literal-translation` excludes `idiomatic-redesign` "for the same chapter listing". The exclusion comes from the
offering, so it only warns (V-B, ruled: a refusal needs an established binding constraint). It removes the candidate here only because the actor made "no exclusion"
a constraint.

**C8.** The published formula:

- C8 counts only the artifacts that pertain to the question's facts, so `DIRECTIVE_047`, which pertains to drafting,
  is left out.
- The alignment total per preferred value is the sum, over pertaining statements, of sign(preference) × strength.
  Each statement is counted once, with its assessor kept in C1.
- Two candidates are **incomparable** on a value when an unknown or undetermined artifact is held by only one of them.
  Shared unknowns cancel.

The candidates are listed alphabetically, which is not a ranking.

| Candidate | Extensible (−) | Maintainable | Minimal | Behavioral fidelity | Reader comprehension | Status |
|---|---|---|---|---|---|---|
| `idiomatic` | 0 | **+4** | 0 | +3 | +3 | incomparable with both |
| `idiomatic-lean` | +1 | **+4** | +2 | +3 | +3 | incomparable with both |
| `literal` | +1 | 0 | +2 | **+5** | **+4** | incomparable with both |

[interpretation] This is the honest result. On the totals alone, `idiomatic-lean` would appear to beat `idiomatic`.
But `idiomatic-redesign`'s effect on Minimal and Extensible is unknown in one candidate and absent from the other. Read
as 0, it would decide the comparison, and that would be filling an unknown. So C8 declines to rank.

Charter still shows the trade-off value by value: `literal` serves fidelity and COBOL readers, and the idiomatic
candidates serve maintainability. Every cell traces back to statements with rationales in C1. The unknown counts of 3
to 6 per value show how thin the evidence is. The adversarial review of this example found the earlier version of C8
reading unknowns as 0, and that defect is fixed here.

**C5.** Two tenets have nothing in the base selection that realizes them:

- the organization's "We teach with working, honest examples";
- the project's "We explain why a migration choice was made".

[interpretation] That is useful establishment information, not a defect. Nothing in the offering carries the second
tenet. `DIRECTIVE_003` (decision documentation) might, if the project chooses to adopt it.

**C9, only because the actor asked**, with weights fidelity 3, comprehension 2, maintainability 1:

- `literal` +23;
- `idiomatic` and `idiomatic-lean` +19, **a tie**, shown as such.

The score is the sum of weight × C8 alignment total, and unknowns add nothing to it. That is why it is only a
recommendation the actor asked for, never a default.

It is labelled a research-grade recommendation, parameterised by the actor. With other weights the order changes,
which is why it is never the default.

### Consultation: one activation, five activities

| Request | Facts | What values add (excerpt from `book_project.out.md`) |
|---|---|---|
| R1, COBOL specialist analyses existing behavior | `activity: analysis` | Fidelity is served by `DIRECTIVE_010` (+2) and `DIRECTIVE_036` (+2). No misalignment. There is no COBOL profile or COBOL pack in open-packs; that is a content gap for E3. |
| R2, Java specialist writes a chapter listing | `implementation`, `lifespan: short-lived` | One misalignment: `literal-translation` deters Maintainable (−2) against the project's +0.2, with both rationales. The organization's long-lived assessment does not pertain. Jenny's profile preference (Maintainable +0.7) is withheld (DR-2). |
| R3, Java specialist works on the companion repository | `implementation`, `lifespan: long-lived` | A second misalignment appears: `avoid-gold-plating` deters Maintainable, by the organization's assessment, citing `dis-debt`. **Same adoption, different information.** |
| R4, the Architect reviews | `activity: review` | `easy-to-change` is now applicable. Its tension with `avoid-gold-plating` is unreconciled, and it is misaligned with the project's Minimal and Extensible preferences. The organization's assessment is **undetermined**, because no lifespan was stated, so it is listed and not counted. |
| R5, editorial specialist drafts the chapter | `activity: drafting`, request `minimal −0.4` | The request preference overrides the project's +0.6 and is shown as overridden. C6 shows the sign difference. `DIRECTIVE_047` serves reader comprehension (+2). |

**Two things the example shows that belong to other strands.**

- *For E1 and E3* [observed in the example]: unconditioned foundation directives pertain to every activity. Examples
  are `DIRECTIVE_034` (test-first) during COBOL analysis, and `DIRECTIVE_024` (locality of change) during editorial
  drafting, where R5's C2 flags it. Today's real artifacts carry no conditions on these directives. This is
  applicability content, not a values question.
- *For the reference* [interpretation]: C2 is only as good as the impact statements. With 0 of 729 artifacts carrying (A3's count at open-packs `88c38e6b`; not recounted at `8cdc2ea`)
  them today, the first real value of this layer depends on E3-style recovery of considerations, which the impact
  rationales here quote.

## How values and creeds inform selection and establishment

This states the design that the example exercises. It refines E4 note §3 and changes none of its recommendations.

1. **Values inform; obligations bind; actors decide.**
   - A creed and its preferences never change what is adopted or what binds.
   - They change what Charter can show: alignment, trade-offs, gaps and differences between holders.
2. **Establishment uses all of C3, C5, C7 and C8.** The project asks a question about candidate selections and gets a
   narrowed, unordered set with reasons.
   - Hard constraints come from the actor's stated constraints, or from a legitimately established binding constraint
     that applies to the composition (V-B, ruled). A stated `excludes`, even an organization's, only warns.
   - Everything else is information.
3. **Consultation uses C1, C2, C4 and C6** over what pertains to the request. The same activation gives different
   information as facts change, and adoption never changes.
4. **Creeds act twice.**
   - Their *preferences* (complementary to tenets, neither replacing the other; see the [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/), CR-1) feed
     C2, C8 and, on request, C9.
   - Their *tenets* feed C5 (are they realized?) and the opening statement (profile tenets).
   - A tenet whose basis is an axiom ("observable behaviour is fixed by inputs and outputs") is never weighted. It can
     only be realized (here, by `DIRECTIVE_036`).
5. **Assessors make the layer useful before authors adopt it.** An organization can state its view of any artifact
   without touching it. That is how value data can exist before open-packs carries any (DR-6).

## Separation from I-1

- Nothing here changes I-1's scope, schema, artifacts or demonstration.
- The example reuses E1's condition grammar and facet form. Its two facets declare `use: value-scoping`, as E1
  specifies (E1 @ `3863442`, FR-5, FR-19).
- It reads E3's considerations and does not edit them.
- The calculator lives under `scripts/analysis/values/`. It is not part of the service, the contract or CI: it is run by hand and needs PyYAML.

## Consolidated referral: values and creeds

> **Ruled 2026-12-12** (Architect's afternoon decision sheet, wayfinder `a5a8a42`, part C).
>
> - **V-B:** refusal needs a legitimately established binding constraint, not an attributed statement, so this page's
>   option (c) is withdrawn.
> - **V-D:** ruled for the narrow display and calculation policy only.
> - **V-A and V-C:** pending, reframed as invariants in the [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/), which
>   records the rulings and carries this referral forward.
>
> V-B and V-D are pending ADR capture ([#725](https://github.com/spec-kitty/spec-kitty-charter/issues/725)).

**[recommendation]** This is one referral, replacing the nine separate items DR-1 to DR-9.

Following K4's operating guidance, each remaining item says why it is reserved, its consequence, the alternatives and
the recommendation. Items that are not reserved are disposed of below. The decision scenarios give a worked example
for each.

### Reserved, for the Architect

| # | Decision (former DR) | Why reserved | Consequence | Alternatives | Recommendation |
|---|---|---|---|---|---|
| V-A | **The shape of a creed** (DR-1, DR-2) | Amends ADR-0014 D-1 and D-4, which are accepted operator rulings, and sets what a holder can express | Decides whether a project can say "less of this", and whether profiles carry numbers | (a) D-4's 100-point budget, with a profile bias list; (b) signed preferences on [-1, 1] plus prose tenets with a basis, and profile numbers withheld until I8 | **(b)**. The budget cannot express R5's "explain fully" or the project's Extensible −0.3, and both drive C2 above. |
| V-B | **What `excludes` does** (DR-4) | Authority: can an offering author's statement refuse a project's adoption? | `both-translations` is a finding, or a refused write | (a) always a finding; (b) always a refusal; (c) a finding unless an organization states it | ~~(c)~~ **Ruled:** a refusal needs a legitimately established binding constraint, not an attributed statement. (c) is withdrawn. In the example the actor's own constraint excluded it. |
| V-C | **Where value judgments live** (DR-6) | Reinterprets ADR-0028 d1 | Whether the organization's assessment of `avoid-gold-plating` (R3) can exist without altering the open-packs artifact | (a) a field on the artifact; (b) attributed assessment statements in any pack, with D7 considerations as their prose (lettering of this page; the revised assessment relabels the open carriers) | Now held as invariants VA-1 to VA-6, with the carrier left open: see the revised assessment. R3's information exists only because an assessor could state it. |
| V-D | **Effective preference across holders** (DR-5) | A semantic of discretion (D-C) | Whether R5's −0.4 is applied as the effective preference, or every client works out precedence itself | (a) never compute; (b) most specific scope wins, with overridden statements shown | **Ruled:** specificity decides the effective preference for the display and calculation policy only (applied to C2, C8 and, on request, C9). Provenance stays shown, and obligations are never overridden. |

### Not referred: decided or disposed of within delegated authority

| Former | Disposition |
|---|---|
| DR-3, impact scale | **Recommendation, held with V-C**: ordinal −2..+2, as in the example. It is a representation detail, and the Architect asked not to settle representation prematurely, so it waits with V-C. |
| DR-7, values as an optional layer | **Settled** by K4's debrief of 12 December: "Values and Creeds should inform selection and establishment; their concrete design remains open". The example has the layer optional throughout. |
| DR-8, requester strictness | **Handed to D-C**, the Architect's open item. It is not a values question; E1 records the same. |
| DR-9, issues #21 and #23 | **Routine**: re-label as research gating C9 and C10 only, at the next tracker pass. No referral. |
| ADR-0014 d7, "a new contract set of additional operations" after the cutover | **Superseded in practice** by the development posture of 12 December (breaking changes are acceptable before integration). Value operations would evolve the contract in place when built. This is recorded, not referred. |
