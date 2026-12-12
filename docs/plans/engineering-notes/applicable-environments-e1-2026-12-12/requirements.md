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

<!-- cspell:ignore COBOL PPP Authorised Favourable Unfavourable artefacts organisational unfavourable validatable releasable -->

# Applicable environments (E1): requirements

All requirements here are **[recommendation]**. A requirement that depends on a decision names it (D1 to D10 on the
[overview](/plans/engineering-notes/applicable-environments-e1-2026-12-12/#decisions-for-the-architect)). The scenarios
are the commission's six, numbered as in the commission. Their worked form is on the
[artefacts page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/).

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

## Terms used in the requirements

| Term | Meaning here |
| --- | --- |
| **Adoption** | Whether the activation put an item in force: `selected`, the `required` floor or `locked`. It is today's in-force set. It says nothing about adherence |
| **Force** | The expectation governing adherence to an item *in this activation*: `binding`, `binding with allowances` or `advisory`. These requirements take force as an **input** and do not fix its source. Where force comes from is the open matter "D-C: normative force, contextual preferences and requester discretion" (Architect, batch 2). The candidates are the author's `enforcement`, or the adopter stating force with the author stating importance and designed adherence. Today `enforcement` is a pack default that the charter may override (open-packs ADR 2026-11-18-1), so an implementation before D-C is ruled would read that [documented]. 50 of 63 directives are `required` [observed, open-packs review at `f6ed0b7`], so reading `enforcement` as force makes most directives binding for FR-11 |
| **Binding item** | An item whose force is `binding` or `binding with allowances`. Not an item that is merely `required` or `locked` by adoption |
| **Stated environment** | The facts that the activation (standing facts) and the request (facts of the moment) state |

## Functional requirements

### Stating the environment

**FR-1. Facts of the moment on the request.** A read that resolves guidance accepts an *environment statement*: a set of
`facet = value(s)` facts. Those reads are the effective list, the action context, profile selection, and a recipe-free
context read if one is added.

- A `many` facet takes a set of values. "Languages in play" during a port is `{cobol, java}`.
- An empty statement is valid.
- Profile selection's `language` and `framework` query parameters become facts in this statement.

**FR-2. Standing facts on the activation.** An activation holds standing facts, which apply to every read under it.
For each facet, the adopter may also mark it:

- **protected**: a request may not state a value different from the standing value. For a `many` facet, a different
  value means a different set. Restating the same value is allowed. A protected facet with no standing value means
  the facet may not be stated by a request at all;
- **releasable**: an asker-stated value of this facet may make a binding item not pertain (FR-10).

Standing facts replace the activation's `languages` (D2, D6).

**FR-3. Combining the two.** The stated environment of a read is built from both sources:

- For a facet that is not protected, a request value replaces the standing value. Sets are not merged.
- A request that states a protected facet differently is refused with `422 environment_fact_protected`, which names
  the facet and both values.
- Charter never infers or reads a fact that nobody stated (C-1).
- Each fact carries its origin, `standing` or `request`, so the answer can say who stated what.

**FR-4. A declared vocabulary.** Facets and their values are declared by packs in the closure (D5).

- A facet declaration states its cardinality (`one` or `many`) and its closed list of values.
- A pack may **extend** a facet declared by a pack it `depends_on` with more values. It may never remove a value or
  change the cardinality.
- A condition or a statement that names an undeclared facet or value is refused. A condition is refused at
  registration. A statement is refused at activation write (standing facts) or at read (request facts).

**FR-5. Conditions express pertinence only.** This is an authoring rule, checked in content review rather than by
machine.

- An applicability condition states *whether the material pertains to the work*: the kind of activity, the medium,
  the language at hand, or the regime an obligation is scoped to.
- A condition never encodes a favourable or unfavourable circumstance, a force or a preference. "Long-lived
  undertaking" makes avoid-gold-plating less suitable. It does not make it not pertain, so it is a resisting force,
  not a condition (C-2).
- The foundation vocabulary declares only facets that some pertinence condition needs.
- A facet declaration states its **use**: `applicability`, or `value-scoping`. Value-scoping facets, such as an
  undertaking's lifespan, are declared by the values strand (E4) to scope impacts and preferences only. An artefact
  `applicability` condition on a value-scoping facet is refused (FR-19). E4's FR-V-10 makes the same refusal on its
  side (charter `claude/e4-values-creeds` at `49d47bb`). This makes FR-5 machine-checked for such facets.

### Applicability

**FR-6. Conditions on artefacts.** Every guidance kind (directive, tactic, styleguide, toolguide, procedure,
paradigm, agent profile, anti-pattern) may carry `applicability`.

- `applicability` is a conjunction of conditions. Each condition names one facet with `any_of` or `none_of` values.
- No disjunction across facets, no negation of a whole condition and no free expressions. The grammar stays
  validatable and readable by an author.
- For a `many` facet, `any_of` holds when the stated set intersects the values, and `none_of` holds when it does not.

**FR-7. The adopter's scope.** A selection in an activation may carry conditions of its own, in the same grammar. An
example is "this styleguide, adopted for `language: java` only". They are evaluated together with the author's
conditions, and each condition keeps its origin (`author` or `adopter`).

**FR-8. Three outcomes.** Against the stated environment, an item's applicability is one of these:

- **pertains**: every condition holds, or there are none;
- **does not pertain**: at least one condition fails on a stated fact;
- **undetermined**: no condition fails, and at least one names a facet nobody stated.

"Not stated" never reads as "pertains" or as "does not pertain" (D3). Every condition is evaluated, and evaluation
does not stop at the first failure.

**FR-9. Explanation, not silence.**

- Every item in an answer carries its outcome.
- Every item that does not pertain, or is undetermined, carries **all** its failed and open conditions. Each names
  the facet, the expected values, the stated values, the fact's origin and the condition's origin. They are sorted by
  facet id and then by condition origin, so the authored order of conditions never changes the explanation.
- Items that do not pertain are listed in a `notPertaining` part of the answer. They are never dropped without trace.

**FR-10. Adoption is separate from applicability.**

- The in-force set (adoption) does not depend on the stated environment (D4).
- Applicability is evaluated over the in-force set, per item, on that item's own conditions.
- An item reached in a walk through a not-pertaining item is still evaluated only on its own conditions. The walk
  itself runs over the in-force set as today [recommendation; this answers E5's question about walking through such
  items].
- The language filter moves out of in-force resolution. So does its bypass for locked and floor items, which then
  has no reason to exist.

**FR-11. Binding items** (D1).

- A binding item is subject to the same conditions as any other item.
- For a binding item, a failed condition counts only if its deciding fact is a standing fact, or a request fact on a
  **releasable** facet. A condition that fails only on an asker-stated fact of a facet that is not releasable makes
  the outcome **undetermined**, not "does not pertain". The answer marks that "an asker's statement does not release
  an obligation". This is the "tighten, never loosen" rule of ADR-0012 d3, applied to the environment: an asker can
  make an obligation pertain, but cannot release it.
- A binding item that does not pertain is listed in `notPertaining` with its force and its deciding fact.
- A binding item that is undetermined is presented as **binding if it pertains**, with its open conditions.
- No request input other than a stated fact can change any item's outcome. The contract defines no preference input.

**FR-12. Obligation coverage is visible.** At activation write and on the activation read, Charter lists every in-force
binding item that is conditioned on a facet that is neither a standing fact nor releasable. Such an item can never
resolve beyond "binding if it pertains" without the adopter stating the fact. This is a deterministic notice, not a
refusal.

### Judgement support

**FR-13. The author's account.** Every guidance kind may carry an optional `considerations` block. It has the sections
below. Each section holds a list of items, and each item is `{text, basis, ref?, id?, addresses?, artefact?}`:

- `basis` is `source-stated`, `current` or `derived`. `derived` means unconfirmed by the author.
- `ref` names a source and revision, for example `PPP@fbffe04 avoid_gold_plating#Deterrents`.
- `id` lets another item point at this one.
- `addresses` (on a mitigation) lists the ids of the drawbacks or resisting forces it reduces.
- `artefact` (on an alternative) names the artefact, if one exists.

| Section | What it holds |
| --- | --- |
| `importance` | The author's statement of why the item matters and how it was designed to be used, for example "a prompt to pause and reassess, not a gate". It is meaning, not force (DIRECTIVE_056: "Distinguish the importance of an expectation from the appropriate consequence of deviation") |
| `enabling_forces` | Favourable circumstances |
| `resisting_forces` | Unfavourable circumstances |
| `benefits` | What applying it well gains |
| `drawbacks` | Costs and unintended effects of applying it *well* |
| `mitigations` | How to reduce drawbacks or work under resisting forces, linked by `addresses` |
| `rationale` | Why it works, and the trade-off it makes |
| `alternatives` | Other approaches and the circumstances that favour each |

`failure_modes` stays a separate field, for applying it *wrongly*. Authorised exceptions stay in the force model
(`explicit_allowances`), not here (FR-15).

**FR-14. Never evaluated.**

- `considerations` takes no part in adoption, applicability, force, ordering or selection.
- Charter serves it verbatim on artefact reads, and on context reads when asked (C-1).

**FR-15. Missing is not absent.** For each `considerations` section, and for `explicit_allowances`, the representation
distinguishes three states:

- present: it has items;
- **considered absent**: `{absent: {text, basis, ref?}}`. The author states that nothing applies, with the statement
  or quotation that establishes it;
- **not recorded**: the section is omitted.

Charter serves the distinction unchanged. Extending `explicit_allowances` this way is a change to the force model
(D10).

**FR-16. No suitability value.**

- Charter emits no suitability verdict, score or ranking for a guidance item.
- The contract states that suitability is the actor's.
- An answer about an item whose suitability turns on unevaluated forces is complete when it carries the outcome, the
  force and the author's account (scenario 6).

### Relations

**FR-17. Edge words are served.** An edge's prose `when` and `reason` are served on the action context, on references
and on graph edges. Today they are served only on suggestion candidates, governance entries and tensions [observed,
E2 §3.3 and X5].

**FR-18. Structured edge conditions.**

- A graph edge may carry a structured `condition` in the FR-6 grammar, beside its prose `when`.
- A walk crosses a conditioned edge only when the condition pertains.
- When the condition is undetermined, the walk reports the reached item as reached under an undetermined condition.
- This is S5, after the single walk policy (E2-b).

### Validation and integrity

**FR-19. Validation of packs, at registration and in `pack-doctor`.** These are refused with stable codes:

- a condition on an undeclared facet or value;
- `any_of` and `none_of` on the same facet with overlapping values, or a condition that can never hold;
- a facet declared in two packs where neither extends the other;
- an extension that removes values or changes the cardinality.
- an `applicability` condition on a facet declared for `value-scoping` only.

**FR-20. Validation of activations, at write.** These are refused with stable codes:

- a standing fact or an adopter condition on an undeclared facet or value;
- an adopter condition that, concatenated with the author's conditions, can never hold.

A standing fact whose value becomes undeclared after a pack update is handled like today's stale ids:

- reads treat it as unstated, so items conditioned on it are undetermined, and report it in a notice;
- the next write drops it.

**FR-21. Round trip.**

- `applicability`, facet declarations and extensions, and `considerations` round-trip without loss of meaning
  (ADR-0036) over Charter's example packs (ADR-0070).
- Example packs exercise each outcome, the considered-absent state and a facet extension (C-4).

## Non-functional requirements

- **NFR-1. Determinism.**
  - The same packs, activation and statement give the same answer and the same `ETag`.
  - The `ETag` digests the stated environment.
  - Evaluation is a pure function in the domain, with no clock, I/O or model call.
- **NFR-2. Breaking changes are named.** The contract breaks in these places only, released as a 0.x minor with a
  `### Breaking` entry (ADR-0022):
  - `applies_to_languages` is replaced;
  - the activation's `languages` is replaced;
  - `language_filtered` and `skipped.languageFiltered` are retired;
  - profile selection's `language` and `framework` parameters move into the statement.

  Everything else is additive.
- **NFR-3. Cost.** Evaluation is linear in in-force items times conditions. It adds no read per item. The answer
  embeds outcomes and does not link to them.
- **NFR-4. Authoring burden.**
  - No new field is mandatory.
  - A pack that carries no conditions needs no facet declaration.
  - A pack whose items were language-conditioned must declare `language`, or depend on a pack that does.
- **NFR-5. Legibility.** Conditions and considerations read as plain YAML that an author can write without tooling.

## Acceptance criteria

The criteria are written against the artefacts on the
[artefacts page](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/). "The answer" means the
effective-list or context read with the stated environment. "The resolved items" means the item list, every
envelope, `notPertaining` and the order. It excludes the `ETag` and the echoed statement.

### Scenario 1: avoid-gold-plating, short-lived and long-lived undertakings

- **AC-1.1** Given `avoid-gold-plating` with `applicability: [{facet: activity, any_of: [design, implementation,
  review]}]`, and a stated `activity: implementation` with nothing else, the item **pertains** with force `advisory`.
- **AC-1.2** The foundation vocabulary declares no facet for an undertaking's lifespan. A request stating
  `undertaking.lifespan` is refused with `422 environment_facet_unknown`.
- **AC-1.3** The artefact read returns:
  - `considerations.enabling_forces` with an item whose text begins "Limited lifespan";
  - `resisting_forces` with an item whose text begins "Long-term projects";
  - both with `basis: source-stated` and `ref: PPP@fbffe04 avoid_gold_plating#…`.
  The same content is served whatever the stated environment.
- **AC-1.4** No field of the answer ranks, scores or marks the tactic as suitable or unsuitable.

### Scenario 2: safe-to-fail under safety-critical or regulatory constraints

- **AC-2.1** With a stated `activity: exploration` and `regime: [safety-critical]`, `safe-to-fail-experiment` pertains.
  A resisting force is not a prohibition.
- **AC-2.2** The answer serves the resisting force "cannot absorb repeated failures" and the mitigation "adapt with
  simulations or sandboxes". The mitigation's `addresses` names the force's `id`.
- **AC-2.3** An org directive, `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS`, has force `binding` and `applicability: [{facet:
  regime, any_of: [safety-critical]}]`. `regime` is not releasable.
  - With the standing fact `regime: [safety-critical]`, it pertains and binds.
  - With the standing fact `regime: [commercial]`, it is in `notPertaining`, naming `regime`, the value `commercial`
    and the origin `standing`.
- **AC-2.4** With no standing `regime`, and the request stating `regime: [commercial]`, the directive is
  **undetermined**: binding if it pertains, marked "an asker's statement does not release an obligation". With
  `regime` unstated, it is undetermined with `regime` open. In both cases it is neither dropped nor presented as an
  unconditional obligation.
- **AC-2.5** In the AC-2.4 activation, the activation read's notice lists the directive as conditioned on an
  unprotected facet (FR-12).

### Scenario 3: language guidance during COBOL analysis and Java implementation

- **AC-3.1** One activation, unchanged between reads, with no standing `language`. Take a Java styleguide with
  `language any_of [java]` and `activity any_of [implementation, review]`:
  - with `activity: analysis, language: [cobol]`, the styleguide does not pertain. Its `failed` lists `activity`
    and `language`;
  - with `activity: implementation, language: [cobol, java]`, it pertains.
- **AC-3.2** In both reads, `golden-master-characterization` (`language any_of [cobol]`, `activity any_of [analysis,
  implementation]`) pertains.
- **AC-3.3** With only `activity: implementation` stated, the Java styleguide is **undetermined**, with `language`
  open.
- **AC-3.4** An activation with the standing, protected fact `language: [java]` refuses a request stating
  `language: [cobol]` with `422 environment_fact_protected`. It accepts a request restating `language: [java]`.
- **AC-3.5** The in-force set underlying the reads of AC-3.1 to AC-3.3 is identical: the same items with the same
  states and reasons. Only applicability differs (FR-10).
- **AC-3.6** Reversing the order of the styleguide's two conditions in the pack gives the same answer for AC-3.1
  (FR-9).

### Scenario 4: editorial guidance, writing and revising a book chapter

- **AC-4.1** `DIRECTIVE_047` has `applicability: [{facet: medium, any_of: [human-facing-text]}, {facet: activity,
  any_of: [drafting, revision]}]`.
  - It pertains with `medium: human-facing-text` and `activity: drafting`, and with `activity: revision`.
  - It does not pertain for `activity: implementation, medium: source-code` in the same undertaking.
- **AC-4.2** A copy-edit styleguide with `activity any_of [revision]` pertains for `revision` and does not pertain for
  `drafting`. Between those two reads, the resolved items differ only for artefacts whose conditions are satisfied by
  exactly one of the two activities.
- **AC-4.3** The resisting force "audience homogeneity" is served. No outcome depends on it.

### Scenario 5: an organisational obligation binding despite an actor's preference

- **AC-5.1** `DIRECTIVE_050` (force `binding`, no `applicability`) **pertains and binds** for every statement,
  including the empty one. Its scope ("any action that authenticates to an external system") stays prose for the
  actor. It is deliberately not a condition, because an unstated fact would make it undetermined.
- **AC-5.2** An org directive, `SECOND_REVIEWER_BEFORE_MERGE` (force `binding`, `applicability: [{facet: regime,
  any_of: [regulated, safety-critical]}]`), is in force under an org activation with the standing, protected fact
  `regime: [regulated]`. It pertains and binds on every read. A request stating `regime: [commercial]` is refused with
  `422 environment_fact_protected`.
- **AC-5.3** The request schema of every guidance read accepts only the environment statement and the parameters that
  exist today (paging, depth). No parameter expresses a preference.
- **AC-5.4** `DIRECTIVE_050`'s `explicit_allowances` is **considered absent**, and its statement quotes the integrity
  rule ("even temporarily 'to debug and remove later'"). The read distinguishes it from `DIRECTIVE_001`, whose
  allowances are **not recorded**.

### Scenario 6: suitability Charter cannot determine

- **AC-6.1** For `easy-to-change`, with `activity: design-review` stated, the outcome is **pertains** and the force is
  `advisory`. The answer carries its `considerations`, including the resisting force about how teams are measured.
- **AC-6.2** The answer contains no suitability value. The contract text for the read says that suitability is the
  actor's and that Charter does not assess it.
- **AC-6.3** Adding `regime: [regulated]` to the statement leaves the resolved items unchanged, because no condition
  of the item names `regime`.

### Cross-cutting

- **AC-X.1** Two identical reads give the same `ETag`. Changing only the statement changes the `ETag` (NFR-1).
- **AC-X.2** Registering a pack whose condition names an undeclared facet is refused with `422
  applicability_facet_unknown`. `pack-doctor` reports the same code offline.
- **AC-X.3** On the guidance-resolution reads (the effective list, the action context, the step prompt, and profile
  selection over guidance), no field describes an artefact's suitability as a score, rank or verdict (C-1). A contract
  lint rule scoped to those reads enforces it. The routing catalog's model ranking is out of scope: it is not guidance
  about suitability.
- **AC-X.4** Every example pack, contract example and offering-contract corpus file uses `applicability` and standing
  facts. None uses `applies_to_languages` or the activation's `languages`, except in a test of the refusal of the old
  shape (C-4).
