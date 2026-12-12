---
okf_version: "0.2"
title: "Applicable environments (E1): requirements"
description: Functional and non-functional requirements for representing and resolving the applicable environment of guidance, with acceptance criteria tied to six scenarios.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
audience:
  - profile: charter-service-contributor
    guidance_text: Read the acceptance criteria before designing a change; each names the scenario it proves.
  - profile: governance-lead
    guidance_text: Read the requirements marked with a decision number; they depend on a ruling.
---

<!-- cspell:ignore COBOL PPP Authorised Favourable Unfavourable artefacts organisational unfavourable validatable -->

# Applicable environments (E1): requirements

All requirements here are **[recommendation]**. A requirement that depends on a decision names it (D1 to D9 on the
[overview](/plans/engineering-notes/applicable-environments-e1-2026-12-12/#decisions-for-the-architect)). The scenarios are the commission's six, numbered as in the
commission. Their worked form is on the [artefacts page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/).

## Guiding constraints

These are given, not proposed:

- **C-1** [approved direction, Architect, 2026-12-12]: "Charter shall remain a purely deterministic service. It shall
  not contain an AI or reasoning component responsible for interpreting environmental forces, determining practical
  suitability or exercising judgement."
- **C-2** [approved direction]: applicability is not suitability, suitability is not obligation, and unfavourable
  circumstances are not a prohibition.
- **C-3** [approved direction, commission §3]: "Do not assume that every intellectual concern requires a dedicated
  schema field."
- **C-4** [approved direction, operator 2026-11-10]: the charter's model is canonical. A changed shape replaces the
  old one outright, and tests and examples carry only the canonical shape.
- **C-5** [approved direction, commission guiding principle]: make intellectual knowledge more actionable without
  making its interpretation unnecessarily rigid.

## Functional requirements

### Stating the environment

**FR-1. Facts of the moment on the request.** A read that resolves guidance (the effective list, the action context,
profile selection, and a recipe-free context read if one is added) accepts an *environment statement*: a set of
`facet = value(s)` facts.

- A facet may take several values. "Languages in play" during a port is `{cobol, java}`.
- An empty statement is valid.

**FR-2. Standing facts on the activation.** An activation holds standing facts, which apply to every read under it.
The adopter may also mark a facet:

- *fixed*: its value is set by the activation;
- *reserved*: only the activation may state it.

This replaces the activation's `languages` (D2, D6).

**FR-3. Combining the two.** The stated environment of a read is the standing facts plus the request's facts.

- A request that states a reserved facet, or contradicts a fixed one, is refused with `422` and a stable code.
- A request may add facets and may state values for facets that are neither fixed nor reserved.
- Charter never infers or reads a fact that nobody stated (C-1).

**FR-4. A declared vocabulary.** Facets and their values are declared by packs in the closure (D5).

- A condition or a statement that names an undeclared facet or value is refused: at registration for a condition, at
  read for a statement.
- A facet declaration states whether it takes one value or several, and its closed list of values.

### Applicability

**FR-5. Conditions on artefacts.** Every guidance kind (directive, tactic, styleguide, toolguide, procedure,
paradigm, agent profile, anti-pattern) may carry `applicability`.

- `applicability` is a conjunction of conditions. Each condition names one facet with `any_of` or `none_of` values.
- No disjunction across facets, no negation of a whole condition and no free expressions. The grammar stays
  validatable and readable by an author.

**FR-6. The adopter's scope.** A selection in an activation may carry conditions of its own, in the same grammar. An
example is "this styleguide, adopted for `language: java` only". They are evaluated together with the author's
conditions.

**FR-7. Three outcomes.** Against the stated environment, an item's applicability is:

- **pertains**: every condition holds, or there are none;
- **does not pertain**: some condition fails on a stated fact;
- **undetermined**: no condition fails, and at least one names a facet nobody stated.

"Not stated" never reads as "pertains" or as "does not pertain" (D3).

**FR-8. Explanation, not silence.**

- Every item in an answer carries its outcome.
- Every item that does not pertain, or is undetermined, carries the conditions that decided it: the facet, the
  expected values and the stated values.
- Items that do not pertain are listed in a `notPertaining` part of the answer. They are never dropped without trace.

**FR-9. Adoption is separate from applicability.**

- The in-force set (adoption) does not depend on the stated environment (D4).
- Applicability is evaluated over the in-force set for the stated environment.
- The language filter moves out of in-force resolution.

**FR-10. Binding items** (D1).

- An item in force as `required` or `locked`, or with `enforcement: required`, is subject to the same applicability
  conditions as any other. A binding item that does not pertain is not presented as an obligation in that answer.
- A binding item that is undetermined is presented as **binding if it pertains**, with the open conditions.
- No request input other than a stated fact can change a binding item's outcome. A preference cannot (scenario 5).
- The adopter can protect an obligation from a requester's statement by fixing or reserving the facets it is
  conditioned on (FR-2).

### Judgement support

**FR-11. The author's account.** Every guidance kind may carry an optional `considerations` block with these
sections. Each holds a list of short statements with an optional source.

| Section | What it holds |
| --- | --- |
| `enabling_forces` | Favourable circumstances |
| `resisting_forces` | Unfavourable circumstances |
| `benefits` | What applying it well gains |
| `drawbacks` | Costs and unintended effects of applying it well |
| `mitigations` | How to reduce the drawbacks |
| `rationale` | Why it works, and the trade-off it makes |
| `alternatives` | Each with a reference to an artefact, if one exists, and the circumstances that favour it |
| `discretion` | Authorised exceptions, and who may invoke them |

`failure_modes` stays where it is, for misapplication.

**FR-12. Never evaluated.**

- `considerations` takes no part in adoption, applicability, force, ranking or selection.
- Charter serves it verbatim on artefact reads, and on context reads when asked (C-1).

**FR-13. Missing is not absent.** For each section, the representation distinguishes three states:

- present: it has items;
- **considered absent**: the author states that nothing applies, with a reason;
- **not recorded**: the section is omitted.

Charter serves the distinction unchanged.

**FR-14. No suitability value.**

- Charter emits no suitability verdict, score or ranking for an item.
- The contract states that suitability is the actor's.
- An answer about an item whose suitability turns on unevaluated forces is complete when it carries the outcome, the
  force and the author's account (scenario 6).

### Relations

**FR-15. Edge words are served.** An edge's prose `when` and `reason` are served on every read that shows the edge,
the action context included. Today they are not [observed, E2 X5].

**FR-16. Structured edge conditions.**

- A graph edge may carry a structured `condition` in the FR-5 grammar, beside its prose `when`.
- A walk crosses a conditioned edge only when the condition pertains.
- When it is undetermined, the walk reports the reached item as reached under an undetermined condition.
- This is S5, after the single walk policy (E2-b).

### Validation and integrity

**FR-17. Validation at registration and in `pack-doctor`.** Refused with stable codes:

- a condition on an undeclared facet or value;
- `any_of` and `none_of` on the same facet with overlapping values;
- a condition that can never hold;
- a facet declared twice in a closure with different values.

**FR-18. Round trip.**

- `applicability`, facet declarations and `considerations` round-trip without loss of meaning (ADR-0036) over
  Charter's example packs (ADR-0070).
- Example packs exercise each outcome and the considered-absent state (C-4).

## Non-functional requirements

- **NFR-1. Determinism.**
  - The same packs, activation and statement give the same answer and the same `ETag`.
  - The `ETag` digests the stated environment.
  - Evaluation is a pure function in the domain, with no clock, I/O or model call.
- **NFR-2. Additive where possible.**
  - Only the replacement of `applies_to_languages` and of the activation's `languages`, and the retirement of
    `language_filtered`, break the contract. They are released as a 0.x minor with a `### Breaking` entry (ADR-0022).
- **NFR-3. Cost.** Evaluation is linear in in-force items times conditions. It adds no read per item. The answer
  embeds outcomes and does not link to them.
- **NFR-4. Authoring burden.**
  - No new field is mandatory.
  - A pack that declares no facets and carries no conditions behaves as today, except for D3 on language-conditioned
    items.
- **NFR-5. Legibility.** Conditions and considerations read as plain YAML that an author can write without tooling.

## Acceptance criteria

The criteria are written against the artefacts on the [artefacts page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/). "The answer" means the
effective-list or context read with the stated environment.

### Scenario 1: avoid-gold-plating, short-lived and long-lived undertakings

- **AC-1.1** Given `avoid-gold-plating` with `applicability: [{facet: activity, any_of: [design, implementation,
  review]}]`, and a stated `activity: implementation` with nothing else, the item **pertains**.
- **AC-1.2** With the same tactic, the answer is identical (outcome, envelope and order) for
  `undertaking.lifespan: short-lived` and for `long-lived`. Lifespan is a force, not a condition, so it never changes
  applicability.
- **AC-1.3** The artefact read returns `considerations.enabling_forces` containing "Limited lifespan" and
  `resisting_forces` containing "Long-term projects", verbatim, with source `PPP@fbffe04`.
- **AC-1.4** No field of the answer ranks, scores or marks the tactic as suitable or unsuitable for either lifespan.

### Scenario 2: safe-to-fail under safety-critical or regulatory constraints

- **AC-2.1** With a stated `activity: exploration` and `regime: safety-critical`, `safe-to-fail-experiment` pertains.
  A resisting force is not a prohibition.
- **AC-2.2** The answer serves the resisting force "cannot absorb repeated failures" with its mitigation "adapt with
  simulations or sandboxes".
- **AC-2.3** Given a separate org directive `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS` (`required`, `applicability:
  [{facet: regime, any_of: [safety-critical]}]`), the same statement makes it pertain as binding. With `regime:
  commercial` it is in `notPertaining`, naming `regime` and the stated `commercial`.
- **AC-2.4** With `regime` unstated, that directive is **binding if it pertains**, with `regime` named as open. It is
  neither dropped nor presented as an unconditional obligation.

### Scenario 3: language guidance during COBOL analysis and Java implementation

- **AC-3.1** One activation, no change between reads. A Java styleguide with `language any_of [java]` and `activity
  any_of [implementation, review]`:
  - with `activity: analysis, language: [cobol]`, the styleguide does not pertain and is listed, deciding facet
    `language`;
  - with `activity: implementation, language: [cobol, java]`, it pertains.
- **AC-3.2** In both reads, `golden-master-characterization` (`language any_of [cobol]`, `activity any_of [analysis,
  implementation]`) pertains.
- **AC-3.3** With only `activity: implementation` stated, the Java styleguide is **undetermined**, naming `language`.
- **AC-3.4** An activation that fixes `language: [java]` refuses a request stating `language: [cobol]` with `422
  environment_fact_fixed`.
- **AC-3.5** The in-force set (`GET …/artifacts` without a statement) is the same across AC-3.1 to AC-3.3. Only
  applicability differs (FR-9).

### Scenario 4: editorial guidance, writing and revising a book chapter

- **AC-4.1** `DIRECTIVE_047` with `applicability: [{facet: medium, any_of: [human-facing-text]}, {facet: activity,
  any_of: [drafting, revision]}]` pertains for `activity: drafting` and for `activity: revision` with `medium:
  human-facing-text`. It does not pertain for `activity: implementation, medium: source-code` in the same undertaking.
- **AC-4.2** The answer for `revision` and the answer for `drafting` differ in applicability for any artefact
  conditioned on one of them, and in nothing else.
- **AC-4.3** The resisting force "audience homogeneity" is served. No outcome depends on it.

### Scenario 5: an organisational obligation binding despite an actor's preference

- **AC-5.1** `DIRECTIVE_050` (`required`, no `applicability`) **pertains and binds** for every statement, the empty
  one included. Its scope ("any action that authenticates to an external system") stays prose for the actor. It is
  deliberately not a condition, because an asker who left the fact unstated would make it undetermined.
- **AC-5.2** An org directive `SECOND_REVIEWER_BEFORE_MERGE` (`required`, `applicability: [{facet: regime, any_of:
  [regulated, safety-critical]}]`) sits under an org activation that fixes `regime: regulated` and reserves the facet.
  It pertains and binds on every read. A request stating `regime: commercial` is refused with `422
  environment_fact_reserved`.
- **AC-5.2a** No request field expresses a preference that changes an item's outcome or force. The contract defines
  no such field.
- **AC-5.3** `considerations.discretion` is **considered absent**, with the reason "the integrity rule forecloses the
  debug exception". The read distinguishes it from `DIRECTIVE_001`, whose discretion is **not recorded**.

### Scenario 6: suitability Charter cannot determine

- **AC-6.1** For `easy-to-change`, with `activity: design-review` stated, the outcome is **pertains**. The answer
  carries its force (advisory) and its `considerations` (forces such as how teams are measured).
- **AC-6.2** The answer contains no suitability value. The contract text for the read says that suitability is the
  actor's and that Charter does not assess it.
- **AC-6.3** Stating `regime: regulated`, which the force "high regulatory friction" mentions as an indicator, changes
  nothing in the answer (D8 deferred).

### Cross-cutting

- **AC-X.1** Two identical reads give the same `ETag`. Changing only the statement changes the `ETag` (NFR-1).
- **AC-X.2** Registering a pack whose condition names an undeclared facet is refused with `422
  applicability_facet_unknown`. `pack-doctor` reports the same code offline.
- **AC-X.3** No response for any read carries a field named or documented as a suitability score, rank or verdict
  (C-1). A contract lint rule enforces it.
- **AC-X.4** Every example pack and contract example uses `applicability`. None uses `applies_to_languages` or the
  activation's `languages`, except in a test of the refusal of the old shape (C-4).
