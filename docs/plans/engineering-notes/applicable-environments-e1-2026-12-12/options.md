---
okf_version: "0.2"
title: "Applicable environments (E1): worked options for D1, D3 and D10"
description: Decision support for the next round. The same scenarios are worked under each option for D1, D3 and D10, with what each option gains and costs.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
audience:
  - profile: governance-lead
    guidance_text: Compare the rows under each option; the recommendation is marked but each option is worked on equal terms.
---

<!-- cspell:ignore COBOL Kira analysing artefacts behaviour generalises organisation's unauthorised -->

# Applicable environments (E1): worked options for D1, D3 and D10

## About this page

The Architect and K4::Navigator take applicable-environment semantics and normative character in the next decision
round. They asked for supporting examples and evidence [approved direction, Architect's rulings of 2026-12-12, §6;
wayfinder `claude/confident-sagan-5q30br` at `8fa30fd`].

This page works the same scenarios under each option for the three decisions that most change what an actor sees:

- **D1**: binding items under conditions;
- **D3**: unstated facts;
- **D10**: established absence of discretion.

Each option is worked on equal terms. The **[recommendation]** is marked but not argued in the tables.

The artefacts are those of the
[artefacts page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/). "Force" is an input here,
and its source stays with the open matter D-C. Only the behaviour of applicability is compared.

**Keeping the options open.** The evaluation is one pure function. D1 and D3 enter it as a policy parameter, not as
code paths spread across the reads. Whichever option is ruled is a change of default, not a redesign
[recommendation, design §4.3].

## Rulings received after this page was written

The Architect ruled on D1 to D4 on 2026-12-12 [approved direction; wayfinder `claude/confident-sagan-5q30br` at
`e661fe3`]. The tables below are kept as the decision support that was given:

- **D1, approved.** Conditions may scope binding obligations, and "inapplicability is not an exemption". In the terms
  of this page, that is closest to **D1-d**, combined with the D2 ruling: an accurate fact may make an obligation
  inapplicable, whoever states it. Contradicting or altering an established fact is handled as a contradiction or an
  unauthorised alteration, not as a release. The tighten-only rule of D1-c is excluded ("Do not impose a universal
  rule that requester-supplied information may only tighten applicability"). D1-a and D1-b are not the ruled
  semantics.
- **D3, approved**, as **D3-a**.
- **D10** is not yet ruled.

## D1: can an explicit condition scope a binding obligation?

### The options

| Option | Rule for a binding item whose condition fails |
| --- | --- |
| **D1-a. Obligations ignore conditions** | It always pertains. A failed condition is reported as a mark (`unmet`), and the item stays binding. This generalises today's bypass for locked and floor items, and makes it visible |
| **D1-b. Only protected facts narrow** (E2's variant) | It does not pertain only if the deciding fact is a standing fact the adopter *protected*. Otherwise it pertains, marked `unmet` |
| **D1-c. Standing or releasable facts narrow; an asker only tightens** **[recommendation]** | It does not pertain if the deciding fact is a standing fact, or an asker-stated fact on a facet the adopter made *releasable*. A failure on any other asker-stated fact gives "binding if it pertains", marked `unreleased` |
| **D1-d. Any stated fact narrows** | It does not pertain whenever a condition fails, whoever stated the fact |

### The scenarios

The artefacts:

- `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS`: binding, `regime any_of [safety-critical]`, `regime` not releasable.
- `L2R-002`: binding, `activity any_of [analysis, implementation, review]`, `activity` releasable.

| # | Stated | D1-a | D1-b | D1-c | D1-d |
| --- | --- | --- | --- | --- | --- |
| 1 | standing `regime: [commercial]` (not protected) | binding, `unmet: regime` | binding, `unmet: regime` | **does not pertain** (standing fact) | does not pertain |
| 2 | standing `regime: [commercial]`, protected | binding, `unmet: regime` | **does not pertain** | does not pertain | does not pertain |
| 3 | no standing fact; request `regime: [commercial]` | binding, `unmet: regime` | binding, `unmet: regime` | binding if it pertains, `unreleased: regime` | **does not pertain**: the asker released the obligation |
| 4 | request `activity: drafting`, for `L2R-002` | binding, `unmet: activity` | binding, `unmet: activity` | does not pertain (releasable) | does not pertain |
| 5 | nothing stated | binding, `open: regime` | binding, `open: regime` | binding if it pertains, `open: regime` | binding if it pertains, `open: regime` |

### What each option gains and costs

| Option | Gains | Costs |
| --- | --- | --- |
| D1-a | The simplest rule. No obligation can be lost through a condition. It is today's behaviour, made explicit | An obligation scoped to safety-critical work binds commercial work too. Authors then write the scope as prose to avoid over-binding, which is the prose drift E3 found. Row 4 tells a writer drafting prose that a porting obligation binds them |
| D1-b | Only the adopter can release an obligation, and only deliberately | The adopter must protect every facet an obligation rests on. An unprotected standing fact (row 1) never narrows, even though the adopter stated it |
| D1-c | Obligations follow their own scope. Adopters' facts count. An asker can bring an obligation in, but cannot talk it away (ADR-0012 d3, "tighten, never loosen"). Row 3 is referred to the actor with the reason shown | Two marks to explain (`open`, `unreleased`), and one adopter concept (`releasable`) |
| D1-d | Plain applicability, with no special case | Row 3: an asker's statement releases an organisation's obligation. This is the escape by misstatement found in review (H2) |

## D3: what does an unstated fact mean?

### The options

| Option | Rule for an item whose condition names a facet nobody stated |
| --- | --- |
| **D3-a. Undetermined, listed and marked** **[recommendation]** | The item is in the answer with `outcome: undetermined` and `open: [facet]`. A binding item reads "binding if it pertains" |
| **D3-b. Unstated admits** (today, for language) | The item is in the answer, unmarked, as if it pertains |
| **D3-c. Unstated excludes** | The item goes to `notPertaining`, as if the condition failed |

### The scenarios

The artefacts are `java-two-layer-rule` (advisory, conditioned on `language` and `activity`), `L2R-002` (binding, on
`activity`) and `DIRECTIVE_050` (binding, no condition).

| # | Stated | D3-a | D3-b | D3-c |
| --- | --- | --- | --- | --- |
| 1 | `activity: implementation` | `java-two-layer-rule`: in, **undetermined**, `open: language` | in, as if it pertains | **not pertaining** |
| 2 | nothing stated | `L2R-002`: binding if it pertains, `open: activity` | binding, unmarked | not pertaining: an obligation silently drops out |
| 3 | nothing stated | `DIRECTIVE_050`: pertains, binding | the same | the same |
| 4 | An existing activation without `languages`, Charter's example packs (E2 X4: 18 in force) | 18 in force. Language-conditioned items are marked undetermined | 18 in force, unmarked: **today's answer** | Fewer than 18 in the answer. Language-conditioned items are listed apart |

### What each option gains and costs

| Option | Gains | Costs |
| --- | --- | --- |
| D3-a | The answer says what it does not know. "Not said" stays distinct from "pertains". Nothing is lost silently | A visible change for every activation without `languages`: items gain a mark. Consumers must read one more field |
| D3-b | No change for today's activations | "Not stated" reads as "pertains". An agent analysing COBOL gets Java guidance with no sign that this was assumed |
| D3-c | A strict, small answer | Obligations drop out when a fact is missing (row 2), which contradicts "a failure to produce the answer is reported" |

**For rc.4** [recommendation]: implement D3-a's marks. It is the least committal choice. A consumer that ignores the
mark sees today's D3-b answer, and the reverse switch is a default change.

## D10: can an author state that an obligation admits no exception?

### The options

| Option | Representation |
| --- | --- |
| **D10-a. A considered-absent form on `explicit_allowances`** **[recommendation]** | `explicit_allowances: {absent: {text, basis, ref}}` beside the list form. "Omitted" means not recorded |
| **D10-b. Status quo** | A list, or nothing. "Nothing" means both "none" and "not considered" |
| **D10-c. Exceptions as judgement support** | `considerations.discretion` (the first draft of this note; rejected by review H3, because exceptions are force) |
| **D10-d. A flag** | `allowances_foreclosed: true`, with the reason in prose elsewhere |

### The scenarios

The artefacts are `DIRECTIVE_050` (the author forecloses the debug exception), `DIRECTIVE_001` (no allowances, never
considered [observed, E3 draft `directive-050`]) and a `lenient-adherence` directive with two allowances.

| # | What an actor asks | D10-a | D10-b | D10-c | D10-d |
| --- | --- | --- | --- | --- | --- |
| 1 | "May I print the token while debugging a 401?" (`DIRECTIVE_050`) | No exception, **with the author's quoted rule as evidence** | No allowances listed. The actor cannot tell whether the author excluded it or never thought about it | "Discretion: absent" is served as judgement support, so it reads as advice | Foreclosed; the reason must be found in prose |
| 2 | The same question for `DIRECTIVE_001` | Not recorded: the actor knows the author never said | No allowances listed: indistinguishable from row 1 | Not recorded | No flag: indistinguishable from "not considered" |
| 3 | The `lenient-adherence` directive | Its two allowances | The same | The same | The same |

### What each option gains and costs

| Option | Gains | Costs |
| --- | --- | --- |
| D10-a | Established absence is distinct from missing knowledge, with the evidence attached. One carrier for exceptions | A schema change to the force model (part of D-C) |
| D10-b | No change | Rows 1 and 2 cannot be told apart. Authors compensate with `required` plus prose (E3 §E.2) |
| D10-c | No change to the force model | Exceptions to an obligation are served as judgement support, which conflates force with suitability |
| D10-d | Small | The evidence lives apart from the flag, and there are two carriers for one concept |

## How the options combine in the rc.4 increment

The increment proposed for rc.4 keeps the semantic options open:

| Decision | rc.4 default [recommendation] | Why it is the least committal choice |
| --- | --- | --- |
| D1 | Superseded by the ruling: an inapplicable obligation is marked inapplicable, and stays adopted (D4) | — |
| D3 | D3-a marks, with items kept in the list | It matches D3-b for consumers that ignore the mark |
| D10 | D10-a, if E3 needs it for the representative artefacts; otherwise deferred | It is additive, and the omitted form keeps today's meaning |
