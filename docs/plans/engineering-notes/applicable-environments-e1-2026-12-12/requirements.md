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

<!-- cspell:ignore COBOL PPP Authorised Favourable Unfavourable artefacts organisational unfavourable validatable releasable Unauthorised unauthorised authorise behavioural behaviour -->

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
- **C-6** [approved direction, Architect's rulings on applicable-environment semantics, 2026-12-12; wayfinder
  `claude/confident-sagan-5q30br` at `e661fe3`]:
  - **D1**: "Applicability conditions may define the scope of binding obligations". The ruling distinguishes "an
    applicable obligation", "an inapplicable obligation", "an obligation whose applicability remains undetermined",
    "an authorised exception to an applicable obligation" and "unauthorised circumvention". "Inapplicability is not an
    exemption."
  - **D2**: "Combine established and operational environmental information". It distinguishes "refinement of
    established information", "contradiction" and "unauthorised alteration of established facts or constraints". "Do
    not impose a universal rule that requester-supplied information may only tighten applicability." Protected and
    releasable facets "are candidate mechanisms, not approved architectural requirements".
  - **D3**: "Preserve uncertainty explicitly", "do not silently discard potentially applicable obligations", and "do
    not automatically treat undetermined applicability as established applicability".
  - **D4**: "Separate established adoption from operational applicability … Changing activities need not change the
    activation."
  - No schema, facet grammar, migration mechanism or API change is approved. The requirements below that name one are
    still **[recommendation]**.
- **C-7** [approved direction, Architect's rulings on intellectual representation, 2026-12-12; wayfinder `c1767dd`]:
  - **D5**: "pack-declared facets and a domain-independent Charter grammar", with "intelligible facet identity, reuse
    and composition semantics". Independently authored packs must be able to refer to shared facets "without
    inadvertently assigning incompatible meanings to identical names". No domain-specific Charter change per domain.
  - **D6**: language applicability is "a particular application of the broader applicability capability". The
    replacement needs "compatibility and migration evidence", distinguishing "intentional behavioural changes from
    representation migration". Its staging is a separate decision.
  - **D7**: optional considerations, preserving "enabling and resisting environmental forces, benefits,
    disadvantages, rationale, qualifications and alternatives". Not every category is required, and Charter does not
    interpret them. To be exercised "through actual Open-Packs material".
  - **D8, D9**: deferred. No force derivation, inference or suitability judgement, and no conditional steps or forms.
    Nothing may needlessly restrict later reuse of the applicability mechanism.
  - **D10**: distinguish "unspecified allowances", "explicitly no declared allowances" and "specified allowances".
    No declaration is required. Absence of author-declared allowances does not establish "that no governing authority
    can authorise an exception", and the representation must not become "an unverifiable attestation of intellectual
    diligence".

Each requirement below is one of three things: **approved direction**, the semantics ruled in C-6 and C-7; a
**candidate mechanism**, a [recommendation] awaiting approval as schema or API; or a **release-specific compromise**,
marked as such where it applies to rc.4 only (see the
[rc.4 estimate](/plans/engineering-notes/applicable-environments-e1-2026-12-12/rc4-increment/)).

## Terms used in the requirements

| Term | Meaning here |
| --- | --- |
| **Adoption** | Whether the activation put an item in force: `selected`, the `required` floor or `locked`. It is today's in-force set. It says nothing about adherence |
| **Force** | The expectation governing adherence to an item *in this activation*: `binding`, `binding with allowances` or `advisory`. These requirements take force as an **input** and do not fix its source. Where force comes from is the open matter "D-C: normative force, contextual preferences and requester discretion" (Architect, batch 2). The candidates are the author's `enforcement`, or the adopter stating force with the author stating importance and designed adherence. Today `enforcement` is a pack default that the charter may override (open-packs ADR 2026-11-18-1), so an implementation before D-C is ruled would read that [documented]. 50 of 63 directives are `required` [observed, open-packs review at `f6ed0b7`], so reading `enforcement` as force makes most directives binding for FR-11 |
| **Binding item** | An item whose force is `binding` or `binding with allowances`. Not an item that is merely `required` or `locked` by adoption |
| **Stated environment** | The facts that the activation (established, standing facts) and the request (operational facts of the moment) state |
| **Applicable, inapplicable, undetermined** | The three outcomes of evaluating an item's conditions against the stated environment (FR-8). "Pertains" is used as the verb |
| **Authorised exception** | A departure from an *applicable* obligation that the obligation itself allows (`explicit_allowances`), invoked by an actor. Charter serves the allowances. It never records an invocation |
| **Unauthorised circumvention** | A departure from an applicable obligation that no allowance covers, including a misstated fact. Detecting it is enforcement, outside Charter. Charter makes it detectable by recording, on every inapplicable outcome, the deciding facts and who stated them |

## Functional requirements

### Stating the environment

**FR-1. Facts of the moment on the request.** A read that resolves guidance accepts an *environment statement*: a set of
`facet = value(s)` facts. Those reads are the effective list, the action context, profile selection, and a recipe-free
context read if one is added.

- A `many` facet takes a set of values. "Languages in play" during a port is `{cobol, java}`.
- An empty statement is valid.
- Profile selection's `language` and `framework` query parameters become facts in this statement.

**FR-2. Established facts on the activation.** An activation holds standing facts, which apply to every read under it
(D2: "established … information"). They replace the activation's `languages` (D6).

**FR-3. Combining established and operational facts** (D2). The stated environment of a read is built from both
sources, and Charter classifies every request fact against the established ones:

| Class | When | What Charter does |
| --- | --- | --- |
| **Supplement** | The facet has no established value | The request fact is used |
| **Refinement** | It is consistent with the established value: for a `many` facet, a non-empty subset; for a `one` facet, equal | The request fact is used, and reported as a refinement |
| **Contradiction** | It is inconsistent with the established value | Reported, with both values. Never silently replaced. How it is evaluated is a mechanism decision (below) |
| **Unauthorised alteration** | A contradiction of an established fact or constraint that the adopter has not allowed a request to change | Reported, with both values. Never evaluated on the request's value |

- Charter never infers or reads a fact that nobody stated (C-1).
- Each fact carries its origin, `established` or `request`, and its class, so the answer says who stated what.
- **Open mechanism** (D2 leaves it open). The mechanism decides two things: how the adopter marks which established
  facts a request may change, and how a contradiction that is not an alteration is evaluated. The candidates are:
  - protected and releasable facets;
  - refusing contradictions (`422`);
  - evaluating on the established value and reporting the request's;
  - evaluating on both, and taking the less determinate outcome.

  [recommendation] Evaluate on the established value and report the contradiction. That never silently relaxes or
  tightens, and it needs no new adopter concept. Refusal stays available for facets the adopter marks.

**FR-4. Facet identity, reuse and composition** (D5: approved direction; the mechanism below is a candidate).

- **Identity.** A facet's identity is its declaring pack plus its name, written `<pack>::<facet>`, for example
  `foundation::activity`. This is the qualified form Charter already uses for artifact references. Its meaning is
  the declaration's title and description. Two packs that each declare `activity` declare two different facets.
- **Declaration.** It states the cardinality (`one` or `many`), its use (`applicability` or `value-scoping`) and a
  closed list of values, each with an id and a title.
- **Reference.** A condition or a fact may use the bare name only when exactly one facet of that name is in the
  closure. Otherwise it must qualify it. An ambiguous bare name is refused: at registration for a condition, and
  with `422` naming the candidates for a request fact.
- **Reuse.** A pack may reference a facet only if the declaring pack is in its `depends_on` closure. A reference to a
  facet whose declaring pack is missing is refused, like any unresolved reference.
- **Composition.** A pack may **extend** a facet declared by a pack it depends on, adding values. It never removes a
  value or changes the cardinality. A value id is unique within a facet across the closure. The same value id added
  by two packs, neither of which depends on the other, is a composition conflict. It is refused, naming both packs.
- **Domain independence.** Charter holds no facet, value or domain rule in code. A new domain is new pack content
  only.
- A condition or a fact that names an undeclared facet or value is refused. A condition is refused at registration.
  A fact is refused at activation write (established facts) or at read (request facts).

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

- **applicable**: every condition holds, or there are none;
- **inapplicable**: at least one condition fails on a stated fact;
- **undetermined**: no condition fails, and at least one names a facet nobody stated.

"Not stated" never reads as applicable or as inapplicable (D3, approved). Every condition is evaluated, and evaluation
does not stop at the first failure.

**FR-9. Explanation, not silence.**

- Every item in an answer carries its outcome.
- Every inapplicable or undetermined item carries **all** its failed and open conditions. Each names
  the facet, the expected values, the stated values, the fact's origin and the condition's origin. They are sorted by
  facet id and then by condition origin, so the authored order of conditions never changes the explanation.
- Inapplicable items are listed in their own part of the answer. They are never dropped without trace.
- For every open condition, the answer names the facet and its declared values, so that an actor can state the fact
  or refer the decision (D3: "Provide sufficient information for actors to resolve uncertainty or refer decisions").

**FR-10. Adoption is separate from applicability** (D4, approved).

- The in-force set (adoption) does not depend on the stated environment. An adopted item that is inapplicable to the
  current activity stays adopted.
- Applicability is a marking step over the in-force set, per item, on that item's own conditions. It never adds an
  item to, or removes one from, the in-force set. Overrides, enhancers and the required floor keep today's
  semantics, because they are computed before applicability and without the environment.
- An item reached in a walk through an inapplicable item is still judged only on its own conditions. The walk itself
  runs over the in-force set as today. This answers E5's question about walking through such items.
- Changing the activity changes the stated environment, never the activation (demonstrated in scenario 3).
- The language filter leaves in-force resolution, and so does its bypass for locked and floor items. Under the rc.4
  staging B, this part waits for the language field's replacement.

**FR-11. Obligations under conditions** (D1, approved). Conditions scope binding obligations like any other item. The
answer keeps five states apart:

| State | How the answer shows it |
| --- | --- |
| An applicable obligation | Outcome `applicable`, force binding. Its `explicit_allowances` are served |
| An inapplicable obligation | Outcome `inapplicable`, force binding, listed with the inapplicable items. It shows the deciding facts, their origin and their class (FR-3). It is never labelled exempt: inapplicability is not an exemption |
| An undetermined obligation | Outcome `undetermined`, force binding. It is presented as "binding if applicable", with the open facets and their declared values |
| An authorised exception to an applicable obligation | Not an outcome. The obligation stays applicable, and the answer serves its allowances, so an actor can invoke one. Charter has no field for an exemption |
| Unauthorised circumvention | Not an outcome, and outside Charter. The deciding facts and their origin, recorded on every inapplicable outcome, make it auditable by enforcement |

- No request input other than a stated fact can change any item's outcome. The contract defines no preference input.
- Stating accurate facts is not, in itself, an attempt to relax governance (D1). So a request fact that refines or
  supplements the established ones may make an obligation inapplicable. A contradiction or an unauthorised alteration
  is handled by FR-3.

**FR-12. Undetermined obligations are visible to the adopter.** At activation write and on the activation read,
Charter lists every in-force binding item that is conditioned on a facet with no established value. This is a
deterministic notice, not a refusal. It helps the adopter resolve uncertainty before it reaches an actor (D3).

### Judgement support

**FR-13. The author's account** (D7: approved direction; the shape is a candidate). Every guidance kind may carry an
optional `considerations` block. It has the sections below, each a list of items. An item is `{text, basis, ref?, id?,
addresses?, artefact?}`:

- `basis` is `source-stated`, `current` or `derived`. `derived` means unconfirmed by the author.
- `ref` names a source and revision, for example `PPP@fbffe04 avoid_gold_plating#Deterrents`.
- `id` lets another item point at this one.
- `addresses` (on a mitigation) lists the ids of the disadvantages or resisting forces it reduces.
- `artefact` (on an alternative) names the artefact, if one exists.

| Section | What it holds |
| --- | --- |
| `importance` | The author's statement of why the item matters and how it was designed to be used, for example "a prompt to pause and reassess, not a gate". It is meaning, not force (DIRECTIVE_056: "Distinguish the importance of an expectation from the appropriate consequence of deviation") |
| `enabling_forces` | Favourable circumstances |
| `resisting_forces` | Unfavourable circumstances |
| `contraindications` | The author's advice to avoid or adapt the practice in a named circumstance: a reason to avoid, not a prohibition (added after the K4 design transfer, wayfinder `2ae3c03`) |
| `benefits` | What applying it well gains |
| `disadvantages` | Costs and unintended effects of applying it *well* |
| `mitigations` | How to reduce disadvantages or work under resisting forces, linked by `addresses` |
| `rationale` | Why it works, and the trade-off it makes |
| `qualifications` | Corrections of what the practice claims or permits: where it is often misread. PPP's "Criticism & Clarifications" splits four ways (E3): corrections of meaning are qualifications, preconditions are enabling forces, advice to avoid or adapt is a contraindication, and wrong behaviour is a failure mode |
| `alternatives` | Other approaches and the circumstances that favour each |

`failure_modes` stays a separate field, for applying it *wrongly*. Exceptions stay in the force model
(`explicit_allowances`), not here (FR-15).

**FR-14. Never evaluated.**

- `considerations` takes no part in adoption, applicability, force, ordering or selection.
- Charter serves it verbatim on artefact reads, and on context reads when asked (C-1).

**FR-15. Unspecified is not "none declared"** (D10: approved direction; the shape is a candidate).

For **`explicit_allowances`**, three states:

| State | Shape | Meaning |
| --- | --- | --- |
| Unspecified | The field is omitted | The author has said nothing about allowances |
| Explicitly none declared | `explicit_allowances: {none_declared: {note?, ref?}}` | The author declares no allowance. The optional note may quote the author's own rule. It does **not** establish that no governing authority can authorise an exception, and it attests nothing about the author's diligence |
| Specified | A list of allowances | The author's allowances |

- No author is required to declare anything.
- Charter serves the state unchanged and never derives "no exception is possible" from it. Authorship and governance
  authority are distinct: an exception a governing authority grants is outside the artefact.

For each **`considerations`** section, the same three states apply, with no diligence claim either:

- omitted: unspecified;
- `{none_stated: {note?}}`: the author states nothing for it;
- a list.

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
- A walk crosses a conditioned edge only when the condition is applicable.
- When the condition is undetermined, the walk reports the reached item as reached under an undetermined condition.
- This is S5, after the single walk policy (E2-b).

### Validation and integrity

**FR-19. Validation of packs, at registration and in `pack-doctor`.** These are refused with stable codes:

- a condition on an undeclared facet or value;
- `any_of` and `none_of` on the same facet with overlapping values, or a condition that can never hold;
- a facet id declared twice in the same pack (the same id in two different packs is allowed: they are two facets, D5);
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
- Example packs exercise each outcome, the three allowance states, a qualified facet reference, a facet extension and an ambiguous-name refusal (C-4).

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
envelope, the inapplicable listing and the order. It excludes the `ETag` and the echoed statement.

### Scenario 1: avoid-gold-plating, short-lived and long-lived undertakings

- **AC-1.1** Given `avoid-gold-plating` with `applicability: [{facet: activity, any_of: [design, implementation,
  review]}]`, and a stated `activity: implementation` with nothing else, the item is **applicable** with force `advisory`.
- **AC-1.2** The foundation vocabulary declares no facet for an undertaking's lifespan. A request stating
  `undertaking.lifespan` is refused with `422 environment_facet_unknown`.
- **AC-1.3** The artefact read returns:
  - `considerations.enabling_forces` with an item whose text begins "Limited lifespan";
  - `resisting_forces` with an item whose text begins "Long-term projects";
  - both with `basis: source-stated` and `ref: PPP@fbffe04 avoid_gold_plating#…`.
  The same content is served whatever the stated environment.
- **AC-1.4** No field of the answer ranks, scores or marks the tactic as suitable or unsuitable.

### Scenario 2: safe-to-fail under safety-critical or regulatory constraints

- **AC-2.1** With a stated `activity: exploration` and `regime: [safety-critical]`, `safe-to-fail-experiment` is applicable.
  A resisting force is not a prohibition.
- **AC-2.2** The answer serves the contraindication "cannot absorb repeated failures: adapt the pattern with
  simulations or sandboxes", as the author's advice to adapt, not as a prohibition. A mitigation elsewhere names
  what it reduces by `addresses`.
- **AC-2.3** An org directive, `NO_EXPERIMENTS_ON_CERTIFIED_SYSTEMS`, has force `binding` and `applicability: [{facet:
  regime, any_of: [safety-critical]}]`.
  - With the established fact `regime: [safety-critical]`, it is applicable and binding.
  - With the established fact `regime: [commercial]`, it is **inapplicable**. It is listed with the inapplicable items,
    naming `regime`, the value `commercial` and the origin `established`. No field of the answer calls it exempt.
- **AC-2.4** With no established `regime`:
  - a request stating `regime: [commercial]` (a supplement) makes the directive inapplicable, with origin `request`
    and class `supplement` recorded;
  - with `regime` unstated, it is **undetermined**: binding if applicable, with `regime` and its declared values open.
  It is never dropped, and never presented as applicable.
- **AC-2.5** In the AC-2.4 activation, the activation read's notice lists the directive as an obligation conditioned
  on a facet with no established value (FR-12).
- **AC-2.6** With the established fact `regime: [safety-critical]` and a request stating `regime: [commercial]`, the
  answer reports a **contradiction** with both values. The directive is not inapplicable on the strength of the
  request's value.

### Scenario 3: language guidance during COBOL analysis and Java implementation

- **AC-3.1** One activation, unchanged between reads, with no established `language`. Take a Java styleguide with
  `language any_of [java]` and `activity any_of [implementation, review]`:
  - with `activity: analysis, language: [cobol]`, the styleguide is inapplicable. Its `failed` lists `activity`
    and `language`;
  - with `activity: implementation, language: [cobol, java]`, it is applicable.
- **AC-3.2** In both reads, `golden-master-characterization` (`language any_of [cobol]`, `activity any_of [analysis,
  implementation]`) is applicable.
- **AC-3.3** With only `activity: implementation` stated, the Java styleguide is **undetermined**, with `language`
  open.
- **AC-3.4** An activation with the established fact `language: [cobol, java]` takes a request stating `language:
  [java]` as a **refinement**. It reports a request stating `language: [python]` as a **contradiction**, with both
  values, and evaluates per the mechanism D2 leaves open.
- **AC-3.5** The in-force set underlying the reads of AC-3.1 to AC-3.3 is identical: the same items with the same
  states and reasons. Only applicability differs. The activation is not written between the reads (FR-10, D4).
- **AC-3.6** Reversing the order of the styleguide's two conditions in the pack gives the same answer for AC-3.1
  (FR-9).

### Scenario 4: editorial guidance, writing and revising a book chapter

- **AC-4.1** `DIRECTIVE_047` has `applicability: [{facet: medium, any_of: [human-facing-text]}, {facet: activity,
  any_of: [drafting, revision]}]`.
  - It is applicable with `medium: human-facing-text` and `activity: drafting`, and with `activity: revision`.
  - It is inapplicable for `activity: implementation, medium: source-code` in the same undertaking.
- **AC-4.2** A copy-edit styleguide with `activity any_of [revision]` is applicable for `revision` and inapplicable
  for `drafting`. Between those two reads, the resolved items differ only for artefacts whose conditions are satisfied by
  exactly one of the two activities.
- **AC-4.3** The resisting force "audience homogeneity" is served. No outcome depends on it.

### Scenario 5: an organisational obligation binding despite an actor's preference

- **AC-5.1** `DIRECTIVE_050` (force `binding`, no `applicability`) is **applicable and binding** for every statement,
  including the empty one. Its scope ("any action that authenticates to an external system") stays prose for the
  actor. It is deliberately not a condition, because an unstated fact would make it undetermined.
- **AC-5.2** An org directive, `SECOND_REVIEWER_BEFORE_MERGE` (force `binding`, `applicability: [{facet: regime,
  any_of: [regulated, safety-critical]}]`), is in force under an org activation with the established fact `regime:
  [regulated]`. It is applicable and binding on every read. A request stating `regime: [commercial]` is reported as a
  contradiction, and the directive does not become inapplicable on the strength of it.
- **AC-5.3** The request schema of every guidance read accepts only the environment statement and the parameters that
  exist today (paging, depth). No parameter expresses a preference.
- **AC-5.4** `DIRECTIVE_050`'s `explicit_allowances` is **none declared**, with a note quoting the integrity rule
  ("even temporarily 'to debug and remove later'"). `DIRECTIVE_001`'s allowances are **unspecified**. The read keeps
  the two apart, and neither answer states or implies that no governing authority could authorise an exception.

### Scenario 6: suitability Charter cannot determine

- **AC-6.1** For `easy-to-change`, with `activity: design-review` stated, the outcome is **applicable** and the force is
  `advisory`. The answer carries its `considerations`, including the resisting force about how teams are measured.
- **AC-6.2** The answer contains no suitability value. The contract text for the read says that suitability is the
  actor's and that Charter does not assess it.
- **AC-6.3** Adding `regime: [regulated]` to the statement leaves the resolved items unchanged, because no condition
  of the item names `regime`.

### Cross-cutting

- **AC-X.1** Two identical reads give the same `ETag`. Changing only the statement changes the `ETag` (NFR-1).
- **AC-X.2** Registering a pack whose condition names an undeclared facet is refused with `422
  applicability_facet_unknown`. `pack-doctor` reports the same code offline.
- **AC-X.5** Two independently authored packs each declare `activity` with different values (D5).
  - With both in a closure, a bare `activity` in a condition is refused as ambiguous at registration, and in a request
    with `422`, naming `foundation::activity` and `acme::activity`.
  - Qualified references to either facet evaluate independently.
  - Neither facet's values are visible through the other.
- **AC-X.6** A pack that extends `foundation::activity` with the value `porting`, beside another independent pack that
  adds `porting` to the same facet, is refused as a composition conflict naming both packs.
- **AC-X.7** A new domain (for example a `medium` facet for book writing) needs only pack content. No Charter source
  file names a facet or value (D5); an architecture test enforces it.
- **AC-X.3** On the guidance-resolution reads (the effective list, the action context, the step prompt, and profile
  selection over guidance), no field describes an artefact's suitability as a score, rank or verdict (C-1). A contract
  lint rule scoped to those reads enforces it. The routing catalog's model ranking is out of scope: it is not guidance
  about suitability.
- **AC-X.4** Every example pack, contract example and offering-contract corpus file uses `applicability` and standing
  facts. None uses `applies_to_languages` or the activation's `languages`, except in a test of the refusal of the old
  shape (C-4).
