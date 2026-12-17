---
okf_version: "0.2"
title: "E4: values, creeds and organizational principles, recovered and designed"
description: The recovered values and creed design, its intended semantics, the deterministic calculations Charter may serve, and candidate requirements and designs.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0028-impacts-is-a-value-list-and-tension-is-a-relationship
  - adr/0045-tension-beside-the-relationships-and-nodes-keep-every-declared-field
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values
  - context/conceptual-model
  - architecture/logical-model
audience:
  - profile: governance-lead
    guidance_text: Read the summary and the semantics (section 3). Section 9's decisions are superseded for referral; see the book-project consolidated referral and the revised assessment. Every statement carries a label that says whether it is recorded, historical, interpreted or recommended.
  - profile: charter-service-contributor
    guidance_text: Read the reusable mechanisms (section 4), the calculations (section 5), the requirements (section 7) and the candidate designs (section 8) before modelling values, creeds or evaluative relationships.
  - profile: pack-author
    guidance_text: Read section 3 for what a profile creed, a value impact and a supports, tension or excludes relationship would mean for content you write.
---

# E4: values, creeds and organizational principles, recovered and designed

<!-- cspell:ignore Pareto authorise trialled optimisation pathfinding authorisation authorised deprioritisation travelling generalises Generalise realisation realises realised realise organisational organisation organisations behaviour behaviours favour favouring artefact artefacts recognised -->

**Status: investigation and candidate design, not a decision.** This is strand E4 of Operation Enlightened Kitty. It
is commissioned by the Architect through K4 and coordinated by the dispatching session. Nothing here is ratified.
Section 9 records the original decisions; their referral is superseded by the book-project consolidated referral and the revised assessment, and V-B and V-D are since ruled.

## About this note

**Objective (commission §6).** Recover the semi-designed capabilities for values, creeds and organizational
principles, and establish their intended semantics for:

- organizational and project creeds;
- profile-specific creeds;
- organizational and repository values;
- contextually expressed value preferences;
- artifact impacts on values;
- supporting, competing and exclusive relationships;
- deterministic calculations and decision-support information.

Then produce scenarios, requirements, candidate designs and dependencies.

**Binding boundary (Architect, 2026-12-12, part 2 §2).** "Charter shall remain a purely deterministic service. It
shall not contain an AI or reasoning component responsible for interpreting environmental forces, determining
practical suitability or exercising judgment." Charter may provide "structured information supporting assessment"
and "deterministic calculations and constraint evaluation". Actors judge.

**Not blocking E1.** Nothing in E1 (applicable environments) has to wait for this note. Where this design needs a
condition ("under these circumstances"), it reuses E1's carrier (section 10): a conjunction of
`{facet, any_of | none_of: [value]}` over pack-declared facets, evaluated against stated facts with three outcomes,
*pertains*, *does not pertain* and *undetermined* (charter `claude/e1-applicable-environments` @ `e3e562e`, design
§4.2 and §4.3, FR-4 to FR-9). This note uses E1's word "undetermined".

**Baselines.**

| Short name | Repository and revision |
|---|---|
| `charter` | spec-kitty-charter `main` @ `914d0e6` |
| `triage` | spec-kitty-charter `claude/charter-service-triage` @ `a20d425` (the transfer section) |
| `wf` | wayfinder `main` @ `5722e8f` |
| `wf#30` | wayfinder pull request #30 head @ `e49024e` (sense-making page, Charter domain, glossary) |
| `wf-dispatch` | wayfinder `claude/confident-sagan-5q30br` @ `76fb46f` (the commission, the consolidated transfer, Rosetta R8) |
| `wf-e5` | wayfinder `claude/wayfinder-charter-domain-evolution` @ `710d6fc` (E5's draft, referenced only) |
| `packs` | spec-kitty-open-packs @ `88c38e6b`, **through First Light A3 only**. It was not re-inspected for this note. |

**Labels.** Each statement carries one of these:

- **[observed]**: checked in this session on the baseline;
- **[documented]**: stated in an accepted record or a current design document of the named repository;
- **[historical]**: stated in superseded, core-origin or upstream material;
- **[interpretation]**: this note's reading of the sources;
- **[recommendation]**: this note's proposal;
- **[approved direction]**: the Architect's direction, quoted or cited.

**Reuse.** This note builds on First Light A3 (`charter:docs/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values.md`),
Operation Rosetta R8 (`wf-dispatch:docs/research/operation-rosetta/r8-creeds-values-judgement.md`) and the
transfer section (`triage:docs/plans/engineering-notes/charter-transfer-section-2026-12-12.md`, C.6 and D.3). It does
not repeat their evidence. Where they already verified something, this note cites them.

## Summary

1. **[documented] Half of the value design is built, the tension half.** `tension`, `reconciles_tension`, the three
   tension reads and the `unreconciled_tension` finding are implemented and served (ADR-0045; A3 executed them).
   The value set, the per-artifact `impacts` list, the creed and the profile ethos are not built. The closed
   schemas refuse them, and 0 of 729 open-packs artifacts carry them (A3).
2. **[approved direction] The scope is wider than the Charter records.** The 8 December direction
   (`wf#30:docs/context/architect-direction-2026-12-08-charter-cartography.md`, work package D, "Values and
   Creeds") adds four things the Charter ADRs do not have:
   - profile-specific creeds as creeds;
   - signed contextual value preferences on [-1, 1];
   - "supporting, competing and exclusive" relationships;
   - the distinctions neutral against unknown, soft tension against hard incompatibility, scope, provenance and
     uncertainty.

   It keeps four things apart: value preferences, artifact-to-value impacts, value-to-value interactions and
   artifact-to-artifact relationships.
3. **[interpretation] Each of the four has a home in the Sense-making model.**
   - Values are held, and are "mutable, learned, contextual".
   - Creeds are formal statements that values *and* axioms are "reflected in".
   - Behaviors are what guidance offers to shape.
   - Effects are what an impact claims about.

   The model's split between values and axioms (immutable, discovered) is missing from every Charter record. This
   note keeps it (section 3.1).
4. **[recommendation] One concept of creed, with three holders and two homes.**
   - A profile creed is offering content. It travels with the profile, and its built-in identifier is "ethos".
   - An organization or project creed is establishment content. It lives with what is established.
   - Neither binds. What must bind is authored as an obligation.
5. **[recommendation] Reuse tension's pair class for all three evaluative relationships.**
   - *Competing* is the existing `tension`.
   - *Supporting* (`supports`) and *exclusive* (`excludes`) are new relations in the same class.
   - None of them reaches or cascades. Only `excludes` has a deterministic consequence, an exclusion finding
     that warns. A refusal needs an established binding constraint (V-B, ruled 2026-12-12).
6. **[recommendation] A four-part test for the calculations Charter may serve** (section 5). Charter may serve
   aggregations, alignments, findings, constraint satisfaction and dominance. It may not serve, by default, a single
   weighted score that orders candidates. That stays research-grade until the I8 probe (#21) says go, and even then
   only on an actor's request and with the actor's own stated weights.
7. **[documented, interpretation] Two recorded rulings conflict with the 8 December direction and need a referral.**
   - ADR-0014 D-4 elicits a creed as a 100-point budget, against signed preferences on [-1, 1].
   - ADR-0014 D-1 gives profiles a numeric "bias", against the conceptual model's "ethos is not a list of weights".
8. **[recommendation] Sequence.**
   - Prose first: the value set and creed tenets, both as text, with provenance.
   - Then the evaluative relations and value preferences.
   - Then structured impacts, trialed on a small content slice with E3.
   - Then the decision-support read.
   - Numeric ranking stays research.

   Following AR-4, all of it is an optional layer. Composition never requires it.

---

## 1. What was recovered

### 1.1 The lineage

| When | Record | Status | What it says on values and creeds |
|---|---|---|---|
| 2026-07-26 | Core design `foundational-values-and-creed.md`; core ADR `3.x/2026-07-26-3` | **[historical]** | A value set (AMMERSE), a signed `impacts` edge, a weighted creed, a value-to-value matrix and ranking. "It must never auto-decide … Numbers are conversation prompts, not verdicts" (core design `:88-90`, cited by R8 F1). A prose layer that "ships first, gates on nothing" (A3 §1.2). |
| 2026-10-19 → 27 | ADR-0014 D-1 to D-5, d6, d7 | **[documented]** accepted, superseded in part | D-1: value-bearing kinds; `toolguide` none; profile, paradigm and creed carry a *bias*. D-3: arithmetic is research-grade; production reads the creed as prose. D-4: a 100-point budget with a rationale and provenance per weight. D-5: a rationale is required. d7: an additive contract set after the cutover. |
| 2026-10-26 | ADR-0028 | **[documented]** accepted | `impacts` is an artifact's per-value list `{value, strength, rationale}`. `tension` is an authored relationship, never derived from impacts. It may sit beside one structural relationship. |
| 2026-10-26 | Conceptual model, "Values and creeds", "Ethos" | **[documented]** | The values are a half-open set. The creed is "prose … plus value weights with rationales". Ethos is a profile's self-story, "not a list of weights". "Never auto-decide." |
| 2026-11-10 | ADR-0067 | **[documented]** | Paradigm and styleguide principles are ordered `{name, description}` with no weight. A weight is refused (`paradigms.feature:131-148`, R8 F7). |
| 2026-11-12 | Triage re-scope of epic #16 (#17 to #23, #82, #152) | **[documented]** | The ordered steps: plan page, prose layer, AMMERSE unification, value-set kind, probe, creed section, frozen projection, matrix and ranking. Operator ruling: an anti-pattern authors its own `impacts` list, and nothing is derived (#82). |
| 2026-11-13 | ADR-0077 d6 | **[documented]** | The `impacts` relation and its edge strength are retired outright. |
| 2026-11-18 | ADR-0045 | **[documented]** | Tension is `RelationType.TENSION`: bidirectional, guidance to guidance, with `when` and `reason`, in a pair class of its own. Findings warn and never refuse. The resolutions are `[reconcile, deactivate_one_side]`, and the second is withheld for a required or locked side. |
| 2026-12-03 | Preference-driven composition proposal | **[approved direction]** for the direction only | "The human expresses intent and preferences. The system proposes coherent governance. The human retains authority over its adoption." Supported values are a candidate metadata dimension of packs. It separates constraint, obligation, preference, value and contextual fact. |
| 2026-12-07 | First Light A3; synthesis AR-4 | **[interpretation]** (A3's) | Values explain and never select. Values work is a separate, optional layer outside composition. Tension is the wrong tool for "one rule instead of another". |
| 2026-12-08 | Architect direction, work package D "Values and Creeds" | **[approved direction]** for elaboration | The seven items of this strand, the four distinctions, neutral against unknown, soft against hard. "Values inform contextual judgement. They do not automatically prohibit techniques." "Lightweight optimisation or pathfinding where useful." "Recommendations must remain intelligible and must not constitute automatic authorisation." |
| 2026-12-12 | Architect direction, parts 1 and 2 | **[approved direction]** | The Sense-making model as foundation. Charter is deterministic. "Values and preferences" is one of the nine distinguished terms. D-C ("normative force, contextual preferences and requester discretion") is left open. |

### 1.2 The issue tracker

**[observed]** These issues were read live on 2026-12-12.

| Issue | State | Note for this strand |
|---|---|---|
| #16, epic | open, P2 | "Done when a project can declare a validated creed against a value set, and either the ranking function ships on a passing stability probe or the probe's stop result is recorded." |
| #17, plan page | open | This note can serve as its input. It does not replace it: #17 asks for a page in `docs/plans/` that maps the increments to issues. |
| #18, prose layer | open | The deprioritization statement (human-authored; "an agent must not draft it"), the polarity lint and the rendering floor. |
| #19, AMMERSE unification and accreditation | open | One definition, a parity test, NOTICE. |
| #20, value-set kind | open | It also has to fix the `impacts` shape that ADR-0028 d5 left open. |
| #21, I8 probe | open | The pass and stop rule must be written before the probe runs. Transfer G.5 classes it "obsolete or disproportionate today". |
| #22, creed on the charter | open | Three-state loader (`absent`, `partial`, `complete`); `absent` is a consistency finding. |
| #23, matrix and ranking | open | Transfer G.5 classes it "obsolete or disproportionate today". |
| #82, frozen projection | open | The carrying kinds include `anti_pattern`. P1 (value to value) is computed and never stored. |
| #152, tension experiment | open, Backlog | The research input: is silent resolution of tension the failure mode? |
| #77 | closed | The vocabulary epic, done under its new names. |

**[interpretation]** The transfer section classes #16 to #20, #22, #82 and #152 as "requires architectural
clarification". This note supplies that clarification as candidates, for the decisions in section 9.

### 1.3 Organizational principles

**[documented, transfer C.6]** "No separate design was found." The nearest carriers are:

- `paradigm.principles` and `styleguide.principles` (ADR-0067);
- pack levels (built-in, org, project);
- required presets and locks.

**[documented, R8 F6]** The nearest thing to a creed in use is core's own project charter. It restates, in prose, how
the project weighs the change-scope tension. It is not labelled a creed and carries no weights.

---

## 2. Foundations

### 2.1 Sense-making, read for this strand

**[approved direction]** The Sense-making meta model is a conceptual foundation, "not a prescribed software
component model" (`wf#30:docs/context/sense-making-meta-model.md`). **[interpretation]** The correspondences below
are analogies, not types.

| Sense-making element | Qualities | In this strand |
|---|---|---|
| **Values** (societal · organizational · personal) | mutable, learned, contextual | Held values, and value preferences in a scope. The facets are the levels of holder. |
| **Axioms & Fundamental Laws** (principles · forces) | immutable, discovered, universal | Not preferences. A creed tenet may *reflect* one. Nobody weights a law. |
| **Creeds** (concepts · tenets) | mutable, learned, contextual | The creed of an organization, a project or a profile: tenets that reflect values and axioms. |
| **Current Context** (personal situation · internal · external) | actual | E1's environment and environmental forces. They scope preferences and condition impacts. |
| **Behaviors** (guidelines · practices · procedures) | actual | The guidance an offering holds is what may shape behavior, not behavior itself. |
| **Effects** | actual | What an impact claims. "Behaviours *influence* effects", so an impact is a claim with a rationale, never a certainty. |

Consequences **[recommendation]**:

- **An impact is a claim about effects under circumstances.** Hence an author or assessor, a rationale, an optional
  condition and an optional uncertainty. The rationale wins over the number (ADR-0028).
- **Values and creeds both drive behavior.** So a creed is not reducible to weights, and a preference is not
  reducible to a creed. Keep both, as ADR-0014 D-3 already does by reading the creed as prose.
- **An axiom constrains and is not traded.** A tenet that reflects an axiom is never a preference on [-1, 1]. If it
  must bind, it is authored as an obligation.

### 2.2 AMMERSE

**[documented]** AMMERSE is the preferred starting vocabulary, "not a mandatory closed taxonomy" (8 December
direction). The values are Agile, Minimal, Maintainable, Environmental, Reachable, Solvable and Extensible.

**[documented, A3]** In open-packs it ships only as a technique, the tactic `ammerse-impact-analysis`, which scores
each value from −1 to +1 with a rationale.

**[documented, ADR-0014 Requests]** The value-to-value matrix (D-6, asymmetric pair) is open. Core's design finds the
published second-order matrix to be "independently authored judgement" (A3 §2.2).

**[recommendation]**

- AMMERSE is the default value set, shipped as data (#20).
- An organization or project may extend it with its own values ("half-open", conceptual model). A non-AMMERSE set
  must load and pass the same checks (#20 acceptance).
- The value-to-value matrix is an *assessment* (an authored statement with provenance), never a built-in fact, and it
  feeds no default calculation.

### 2.3 Four things kept apart, plus one

```mermaid
classDiagram
    direction LR
    class ValueSet {
      id, version
      values: Value[]
    }
    class Value {
      id, name, description, rationale
      kind?: lever | goal
    }
    class Creed {
      holder: organisation | project | profile
      tenets: Tenet[]
      preferences: ValuePreference[]
      provenance
    }
    class Tenet {
      statement (prose)
      basis: value | axiom
      reflects: Value[]
      realisedBy?: artefact refs
    }
    class ValuePreference {
      holder, scope, condition?
      value, preference in [-1, 1]
      rationale, provenance
    }
    class ImpactStatement {
      artefact, value
      strength: ordinal -2..+2
      rationale, condition?
      assessor, uncertainty?
    }
    class ValueInteraction {
      from value, to value
      strength, rationale, assessor
    }
    class EvaluativeRelation {
      supports | tension | excludes
      when?, reason
    }
    ValueSet "1" *-- "N" Value
    Creed "1" *-- "N" Tenet
    Creed "1" *-- "N" ValuePreference
    ValuePreference --> Value
    ImpactStatement --> Value
    ValueInteraction --> Value
    Tenet ..> Value : reflects
    EvaluativeRelation ..> "2" Artefact : between
    ImpactStatement ..> Artefact : about
```

*[recommendation] The candidate concept model. These are concepts, not storage types (section 8 gives the carriers).
`ValueInteraction` is drawn for completeness. It stays research-grade and feeds no default calculation.*

| Thing | Joins | Who states it | Built? |
|---|---|---|---|
| Value preference | holder × value, in a scope | the holder with authority over that scope | no |
| Impact statement | artifact × value | the author, or an assessor | no (refused by the closed schemas) |
| Value interaction | value × value | an assessor | no; D-6 open; research |
| Evaluative relation | artifact × artifact | a pack author (any pack, ADR-0045 d1) | `tension` yes; `supports` and `excludes` no |
| (Obligation) | establishment × artifact | those with authority | yes: the required floor, locks, guards |

---

## 3. Intended semantics

Each subsection follows the same order: what the records say, then this note's reading, then its proposal.

### 3.1 Organizational and project creeds

- **[documented]** "The project's own voice: prose telling agents the intent, plus value weights with rationales for
  heuristics. Stored through the register API with the project's active charter. Distinct from a profile's ethos"
  (`charter:docs/glossary/governance/README.md:74`).
  - ADR-0014 D-4 and D-5: weights with a rationale and a provenance (`operator`, `model-suggested-operator-confirmed`,
    `default`).
  - #22: a `creed:` section with `value_set` and N weights, and a three-state loader.
- **[approved direction]** "Organisational and project Creeds" (8 December).
- **[interpretation]** The records give only the project creed. An organization creed has no carrier. The natural
  home is the org pack level that already holds org presets and locks.
- **[recommendation]** Semantics:
  1. **A creed is a holder's formal statement of what it believes and adheres to.** It has *tenets* (prose, each with
     a basis, value or axiom, and the values it reflects) and, optionally, *value preferences* (3.4).
  2. **A creed informs and never binds.** No creed statement puts an artifact in force, refuses a write or lifts an
     obligation. When an organization means "must", it authors an obligation: a required preset item, a lock or a
     guard. A tenet may point at the artifacts that realize it (`realisedBy`).
  3. **Creeds compose by layering, not by merging.** An organization creed and a project creed are both served, each
     with its holder.
     - A project creed cannot delete an organization tenet. It can state a differing preference, and that difference
       is shown (5.2, calculation C6), not resolved.
     - Whether an "effective preference" is computed by scope precedence is decision DR-5.
  4. **Absent, partial, complete** (#22) is kept. An absent creed is a finding of the *information* kind. It never
     blocks composition (AR-4).
  5. **Provenance is first-class**: who stated it, whether a human expressed it or a model inferred it and a human
     confirmed it (D-4's three values), and when. This is the seed of Wayfinder's CG-1, human-expressed against
     inferred (A3 §3.2).
  6. **Repository against project.** A creed attaches to the scope that holds the establishment (the activation,
     ADR-0033). "Repository values" in the 8 December direction are the values of that scope. No separate
     repository concept is needed.

### 3.2 Profile-specific creeds

- **[documented]** "Ethos": "A profile's self-story: prose about what the profile is about and what it values, not a
  list of weights" (governance glossary `:84`). It feeds the computed opening statement.
  - **[documented]** ADR-0014 D-1: `agent_profile` carries a *bias*. Its numeric list (about 126 cells) is held until
    I8 says go.
  - **[documented, R8 F3]** The two records do not read alike, and both are in force.
- **[approved direction]** "Profile-specific Creeds" (8 December). **[documented, wf#30 glossary :494]** "Not
  settled as one concept."
- **[recommendation]**
  1. **A profile creed is a creed whose holder is a profile.** It has the same shape (tenets, optional preferences)
     and a different home: it is *offering* content, written by the pack author and traveling with the profile.
     "Ethos" stays as the historical and built-in identifier. No API is renamed (Architect 12 December, part 1:
     "Do not mechanically rename existing APIs").
  2. **A profile creed describes the performer, not the project.** When a profile creed and the project creed differ,
     Charter shows both, each with its holder. The actor reconciles them.
     - The opening statement may include the profile's tenets.
     - It must not blend them with the project's into one voice.
  3. **The numeric profile bias (D-1)** becomes a profile's value preferences. They stay unshipped until I8 says go
     (unchanged). Decision DR-2 settles the D-1 against "not weights" conflict.
  4. **Paradigms.** A paradigm's `principles` are its tenets in all but name (ordered, unweighted, ADR-0067). No
     separate paradigm creed is proposed. The D-1 paradigm bias is subsumed under the same DR-2.

### 3.3 Organizational and repository values

- **[documented]** "Values are a defined set. A base set ships (AMMERSE by default), and packs may extend it in a
  half-open way" (conceptual model). #20: `FoundationalValues` value-set kind; layering built-in → org → project in
  #77's model **[historical]**.
- **[recommendation]**
  1. **A value set is offering data.** Each value has an id, a name, a description and a rationale (D-5). AMMERSE ships
     as the default set.
  2. **An organization or project may extend the set**, adding values and never redefining a value it does not own.
     It may *select* which values it uses. That selection is part of the creed: the values it states a preference on.
  3. **A value id is stable and scoped by its set** (`ammerse:maintainable`), so impacts and preferences from
     different sets never silently merge. Mapping a value of one set to a value of another is an *assessment*, not an
     identity.

### 3.4 Contextually expressed value preferences

- **[approved direction]** "Signed contextual value preferences on a scale of [-1, 1]", with contextual scope,
  provenance and uncertainty (8 December). **[documented, wf#30 glossary :209]** "How much a value is wanted in a
  context … Distinct from an artifact's impact on the value."
- **[documented]** ADR-0014 D-4 instead elicits weights as a 100-point budget. **[interpretation]** A budget is a
  *distribution* of importance, always non-negative and summing to 100. A preference is a *signed* stance, where a
  negative means "we actively do not want more of this here". The deprioritization statement of #18 is the prose form
  of a negative preference. The two scales are not interchangeable. This is decision DR-1.
- **[recommendation]** Semantics:
  1. **A preference statement** is `{holder, scope, condition?, value, preference ∈ [-1, 1], rationale, provenance}`.
     - **Scope**: organization, project, activation context (a mission type or step), or one request.
     - **Condition**: E1's carrier, for example `{facet: safety-critical, any_of: [yes]}`.
  2. **Absent is unknown, not zero.** Zero states indifference. An absent statement states nothing, and no calculation
     may fill it.
  3. **A preference never displaces an obligation.** It acts only inside the discretion an adopter left (E5's point
     3; R8 F5 finds no path by which a value overrides the floor). The decision-support read says so on every answer
     that touches an artifact whose **force** is binding. With E1, force is a per-item field derived from
     `enforcement`: binding, binding with allowances, or advisory. It is not the same as adoption: `required` and
     `locked` keep an artifact in force, but a locked advisory tactic is not an obligation. Under "binding with
     allowances", a preference may act within the stated allowances only. Under D10 (Architect, 2026-12-12), allowances
     have three states, *unspecified*, *explicitly none* and *specified*. An absence of author-declared allowances
     never means that no governing authority can authorize an exception. An exception is a governance act; a
     preference is never one.
  4. **A request-scoped preference is ephemeral.** It rides on the action-context request (5.3) and is never stored
     as establishment unless its holder registers it.
  5. **Requester strictness is adjacent, not the same.** The lost 0–4 leniency dial (`wf-dispatch` transfer §E.1:
     "Requester Duty: State the leniency level (0–4)") expresses how closely to follow a form, not what is
     worthwhile. It belongs to D-C (requester discretion over normative force). It may share the statement carrier
     (holder, scope, provenance, rationale), but its subject is the adherence expectation, its scale is ordinal, and
     it is bounded by the floor ("safety wins"). This note does not design it. It flags it for D-C and E1.

### 3.5 Artifact impacts on values

- **[documented]** ADR-0028 d1: `{value, strength, rationale}`, and the rationale wins. D-5: the rationale is
  required. #82: the carrying kinds are directive, tactic, styleguide, procedure and `anti_pattern` (operator
  2026-11-12), plus profile and paradigm "for their bias". `toolguide` carries none. #18: the polarity lint, and never
  a number without its rationale.
- **[approved direction]** "Artifact impact assessments ranging from strongly deterring to strongly enabling a
  value." Neutral against unknown.
- **[observed via A3]** Refused today: `artifact_schema_error: unknown key 'impacts'`. 0 of 729 artifacts carry it.
- **[recommendation]** Semantics:
  1. **An impact is a claim**: under this condition (or always), adopting this artifact tends to enable or deter this
     value, because of this rationale. It says nothing about whether the artifact applies (E1) or suits (the actor).
  2. **Strength is ordinal, five steps**: strongly deters (−2), deters (−1), neutral (0), enables (+1), strongly
     enables (+2), matching the direction's wording.
     - Absent means unknown. 0 means assessed as neutral.
     - Calculations that need [-1, 1] map the steps linearly. The ordinal keeps authors from false precision (DR-3).
  3. **Who states it.** The author, in the artifact's own pack, or an assessor, in another pack or in an
     establishment, about an artifact it does not hold, like a tension between two artifacts a pack holds neither of
     (ADR-0045 d1).
     - Every statement carries its assessor.
     - Statements from different assessors are never averaged. They are shown side by side.
  4. **Conditional impacts.** An impact may hold only under an E1 condition, for example "Minimal: +2 in a short-lived
     undertaking, −1 in a long-lived one" for avoid-gold-plating (E1 scenario 1). Charter evaluates the condition with E1's
     grammar. When it is undetermined, Charter serves the condition as words.
     - **Value-scoping facets.** A facet such as undertaking lifespan may be declared to scope impacts and
       preferences. It **must not** condition artifact applicability: under E1's FR-5 a condition expresses
       pertinence only, and lifespan is served as a force there. A value-scoping facet that conditioned
       applicability would bring back the suitability-as-applicability slip E1 removed.
     - **Facet identity (D5).** A value-scoping facet follows the same identity, reuse and composition rules as any
       pack-declared facet, so two packs that name `lifespan` cannot silently mean different things. Value ids
       follow the same rule: they are scoped by their set (3.3).
  5. **Uncertainty** is optional and ordinal (`low`, `medium`, `high`), and is shown with the claim.
  6. **Never derived.** No impact is computed from another artifact's (operator, #82), from a tension (ADR-0028), or
     by a model inside Charter (the boundary).

### 3.6 Supporting, competing and exclusive relationships

- **[documented]** *Competing* is `tension`: "two co-valid, co-activatable rules pull against each other, and neither
  is deprecated by the other" (`charter:contracts/packs/schemas/graph-shard.schema.json:434`). It is not a reach
  relation; its findings warn and offer `[reconcile, deactivate_one_side]` (ADR-0045 d10 to d12).
- **[documented, transfer D.3]** None of the 14 relations means *supports* or *excludes*.
  - `suggests` and `requires` are reach relations, and `suggests` becomes binding in the cascade.
  - `enhances` field-merges.
  - `overrides` replaces.
  - `rejects` targets an anti-pattern, not a co-valid rule.
- **[interpretation, A3 §3.2]** Tension is the wrong carrier for "one or the other": it presupposes both are
  co-activatable. Wayfinder's DIRECTIVE_032 against "state your reading and carry on" is a decline, a variant or an
  override, not a tension.
- **[approved direction]** "Supporting, competing and exclusive relationships"; "soft tension and hard
  incompatibility"; "an offering containing conflicting, mutually supporting or contextually exclusive practices"
  (scenario 12).
- **[recommendation]** Semantics. These are three relations in one **evaluative pair class**: tension's class,
  widened.

  | Relation | Meaning | Directionality | Deterministic consequence |
  |---|---|---|---|
  | `supports` | Adopting both tends to strengthen each one's intended benefit (complementarity). | bidirectional | None on selection. A *gap* finding (informational) when one side is in force and the other is not. Never pulls the other in. |
  | `tension` (built) | Co-valid, co-activatable, pulling against each other; soft. | bidirectional | The existing finding, unchanged. |
  | `excludes` | Not meaningfully composable together, under the stated `when` or always; hard. | bidirectional | An **exclusion finding** when both are in force. A write is refused only by a legitimately established binding constraint, never by the stated relation itself (V-B, ruled). |

  - **One per pair, within the class.** At most one evaluative relation per unordered pair, beside at most one
    structural one, extending ADR-0045's pair classes. A pair cannot both support and exclude.
  - **None of them reaches.** None of them is followed by a walk, a cascade or closure reach (ADR-0045 d10, d13,
    extended).
  - **"Contextually exclusive"** is `excludes` with a `when`. The finding fires when E1's condition pertains. It
    does not fire when it does not pertain. When it is undetermined, the finding carries the words, is marked
    undetermined, and the actor judges.
  - **Exclusion is not a value judgment.** It states composability. It is never derived from impacts, as tension is
    not (ADR-0028).
  - **Who may author `excludes`.**
    - Any pack, by symmetry with tension.
    - An `excludes` touching a required or locked artifact makes the other side impossible to keep. The finding then
      offers only excluding the non-required side, mirroring ADR-0045 d12.

### 3.7 Deterministic calculations and decision-support information

Section 5 covers this. The rule: **Charter computes consequences of what was stated and shows its working; actors
weigh.**

---

## 4. Existing mechanisms to reuse

| Mechanism | Where | Reuse |
|---|---|---|
| Pair classes: one structural plus one tension per pair | ADR-0045 d1; `Relationship.sameSlot`, `RelationshipMerge` [documented] | Widen "tension class" to the evaluative class (`supports`, `tension`, `excludes`). |
| Non-reach relations | ADR-0045 d10, d13; `EffectiveSet.HARD_RELATIONS` [documented, transfer D.3] | `supports` and `excludes` join `tension` outside every reach set. The ADR-0082 convergence (#636, #614) makes it one list to change. |
| Edge words `when`, `reason` | `GovernanceEdgeWords`; kept on tension edges only (A3: 0 non-tension edges keep `reason`) | Same words on the new relations. Fixing L3/P9 (words dropped on other edges) benefits every relation. |
| Findings with a closed resolution vocabulary and links | `TensionFinding.yaml`, `getActivationTensions` [documented] | The exclusion finding and the support-gap finding use the same shape; the read generalizes to evaluative findings. |
| Withholding a resolution on a required or locked side | ADR-0045 d12 | The same rule for `excludes`. |
| `reconciles_tension` | ADR-0045 d8 | Unchanged. A reconciler is how a pack resolves a soft tension in prose, as with `RECONCILE_CHANGE_SCOPE_TENSIONS` (R8 F6). |
| Advisory arithmetic precedent | ADR-0080 d4, d10, d11, routing weights: "advisory only", "Ties are not broken" [documented, R8 F8] | The pattern for any value calculation: advisory, ties shown, no enforcement mode. |
| Ordered, unweighted principles | ADR-0067; weight refused [documented] | Tenets follow the same shape: ordered prose, no weight on the tenet itself. |
| Provenance values | ADR-0014 D-4 | Reused for preferences, impacts and tenets. |
| Required rationale and the polarity lint | ADR-0014 D-5; #18 | Unchanged, extended to impacts and preferences. |
| Three-state loader | #22 | Creeds at each level. |
| Scratch activation to inspect a candidate | A3 run 2 [documented] | The decision-support read works on a candidate activation without adopting it (N6). |
| Org pack level, presets, locks | ADR-0020, ADR-0031, ADR-0059 | Home of the organization creed and value extensions. Obligations stay there, apart from creeds. |
| Applicability carriers | `applies_to_languages`; E1's coming condition carrier | The `condition` of impacts, preferences and `excludes`. **E4 depends on E1 here, never the other way.** |

---

## 5. Calculations: what Charter may serve

### 5.1 The test

**[recommendation]** A calculation is *decision support*, and therefore allowed by default, when all four hold:

1. **Declared inputs only.** It is a pure function of stated facts: preferences, impacts, relations, obligations and
   E1 conditions. The formula is published in the contract.
2. **Shows its working.** Every output carries the inputs it used, with their rationales, holders and provenance, and
   lists the unknowns it met.
3. **Adds no judgment.**
   - It fills no unknown.
   - It derives no relationship or impact.
   - It breaks no tie.
   - It applies no threshold the actor did not state.
4. **Confers nothing.** Nothing is activated, deactivated, refused or ordered by default from its result. The only
   exception is a stated hard constraint, where the consequence is the constraint's, not the calculation's.

A calculation that fails test 3 or test 4 is a **recommendation**. It needs an actor's explicit request with the
actor's stated parameters, and its output says so.

### 5.2 Catalogue

| # | Calculation | Inputs | Output | Class |
|---|---|---|---|---|
| C1 | **Value profile of a selection**: per value, the impacts of the artifacts in force | impacts (by assessor), in-force set, E1 conditions | per value: lists of enabling, deterring, neutral and unknown artifacts, with rationales. No sum by default. | allowed |
| C2 | **Alignment against preferences**: where an in-force artifact's impact sign opposes a stated preference sign | C1 and preferences in scope | "misalignment" items with both rationales | allowed (signs only, no magnitude product) |
| C3 | **Evaluative findings**: tension (built), exclusion, support gap | relations, in-force set, conditions | findings with resolutions and links | allowed |
| C4 | **Obligation check**: whether a preference or a candidate change touches an artifact whose force is binding (E1's per-item `force`, from `enforcement`), or a guard | force, guards; adoption (`required`, `locked`) only for which artifacts are in force | "bound: preference does not apply" notes, with the allowance state as stated (unspecified, explicitly none, specified; D10). Never "no exception possible". | allowed |
| C5 | **Tenet coverage**: the tenets with no `realisedBy` artifact in force | creed, in-force set | uncovered tenets | allowed |
| C6 | **Cross-holder differences**: organization, project and profile preferences that differ in sign on a value | creeds in scope | differences, each with both holders | allowed |
| C7 | **Constraint satisfaction**: which candidate compositions satisfy the hard constraints: legitimately established binding constraints (floor, locks, an established exclusion; V-B, ruled) and the actor's own stated constraints ("no exclusion finding", "must not deter value V"). A stated `excludes` alone is not one. | candidates, constraints | the satisfying set, **unordered** | allowed (the 8 December "pathfinding") |
| C8 | **Dominance**: candidates that no other candidate beats on every stated preferred value. Published formula: per value, the alignment total is the sum over pertaining statements of sign(preference) × strength, each statement counted once with its assessor. Two candidates are incomparable on a value when an unknown or undetermined artifact is held by only one of them. | C7 set, preferences, impacts, conditions | the non-dominated set, unordered, with the dominance witnesses and the incomparable pairs | allowed (no cross-value weighting; unknowns never read as 0) |
| C9 | **Weighted score and ranking** (I10): Σ over the actor's weighted values of weight × C8 alignment total. The actor's weights stand in for preference magnitudes, and unknowns add nothing. | preferences, impacts | an ordered list | **recommendation**: only on request, with the actor's weights and formula echoed, ties shown, and research-grade until I8 says go (ADR-0014 D-3). The reference calculator implements it on explicit request for illustration; serving it from Charter stays gated by the #21 and #23 research (DR-9) |
| C10 | **Value-interaction ripple** (second-order matrix) | interactions | adjusted profile | **research only** (D-6 open; core finds the matrix unreliable) |
| — | Inferring an impact, deriving a tension, judging suitability, filling an unknown with a default | — | — | **never** |

**[interpretation]** C7 and C8 give the 8 December "lightweight optimisation or pathfinding" without a verdict.

- They narrow the candidates to those that violate nothing stated and are beaten by nobody on stated values.
- They leave the choice among the rest to the actor.

C9 is where a number starts to stand in for the actor's judgment. That is the line E5 asked for.

### 5.3 The flow

```mermaid
sequenceDiagram
    autonumber
    actor A as Actor (human or agent)
    participant C as Charter (deterministic)
    A->>C: candidate selection, scope, optional request-scoped preferences
    C->>C: resolve in force (existing), evaluate explicit conditions (E1)
    C->>C: C1–C8 over stated facts only
    C-->>A: value profile, misalignments, findings, floor notes,<br/>unknowns, satisfying and non-dominated sets (unordered)
    Note over A: assesses suitability, weighs, decides within authority
    opt actor asks for a ranking
        A->>C: weights and formula (C9)
        C-->>A: ordering, marked "recommendation, actor-parameterised", ties shown
    end
    A->>C: adoption write (existing activation API), by an authorised holder
```

---

## 6. Functional scenarios

Each scenario lists the steps, then the outcome, then the reason. Where a scenario comes from a commission, its
source is named.

**S1. Empirical and simple over speculative extensibility** (8 December scenario 1).

1. A project creed states two preferences: `ammerse:minimal +0.8` and `ammerse:extensible −0.4`, each with a
   rationale and provenance `operator`.
2. A candidate selection includes a tactic that strongly enables Extensible, by its author.

Charter serves:

- C1, listing the tactic under Extensible "enables (+2)";
- C2, a misalignment carrying both rationales.

Charter neither removes nor demotes the tactic. The actor decides.

**S2. Trunk-based integration with controlled release authorization** (8 December scenario 2).

1. The offering holds `supports` between `trunk-based` practices and a release-gate procedure.
2. It holds `tension` between "integrate continuously" and "hold until authorised", reconciled by a release-toggle
   tactic.

At establishment, C3 shows the tension as reconciled and the support relation as satisfied. No finding blocks.

**S3. A binding restriction overrides a desirable approach** (8 December scenario 9, E1 scenario 5).

1. The organization requires and locks the directive "customer data never leaves the region", whose force is
   binding.
2. The project prefers Agile (+0.9), and a fast-path tactic enables Agile.
3. The tactic `excludes` the locked directive under `when: handles customer data`.

Charter serves:

- C4: "bound: preference does not apply";
- C3: an exclusion finding whose only resolution is excluding the tactic.

The preference is shown and has no effect on the floor.

**S4. Contextually exclusive practices** (8 December scenario 12).

1. "Exploratory spike without tests" `excludes` "test-first" under `when: production code path`.
2. In a spike step whose E1 context marks it non-production, no finding fires.
3. In an implement step, the exclusion finding fires.

If E1's condition is undetermined for the step, the finding is served with its words, marked undetermined, and the
actor judges.

**S5. Unknown is not neutral.**

1. Three directives in force have no impact on Maintainable.
2. One is assessed as neutral (0).

C1 lists two as unknown and one as neutral. No total treats unknown as zero.

**S6. Two assessors disagree.**

1. The pack author states that `avoid-gold-plating` enables Minimal (+2).
2. An organization assessor states that it deters Maintainable (−1) `when: long-lived undertaking`, with a rationale.

Both are served, attributed. In a long-lived undertaking, C2 shows the deterrent against the project's Maintainable
preference (E1 scenario 1).

**S7. Profile creed against project creed.**

1. The `implementer` profile's creed favors Agile.
2. The project creed favors Solvable over speed in this repository.

The opening statement carries the profile's tenets, and the action context carries the project's. C6 shows the
difference. Nothing blends them.

**S8. Request-scoped preference.**

1. A requester asks for one piece of work with `ammerse:minimal +1` for this request only.
2. The action-context read takes it as a request parameter.

Charter returns C1 and C2 for that request. Nothing is stored. A later read without the parameter shows the
project's standing preferences only.

**S9. A competing alternative policy.**

1. Open-packs ships a second term-alignment policy beside DIRECTIVE_032 and authors an `excludes` between them.
2. Wayfinder activates its preferred one.

No finding, because only one is in force. If a project activates both, an exclusion finding names the pair (A3
§3.2, "rival policies").

**S10. Non-software editorial work** (E1 scenario 4; the COBOL-to-Java book, 12 December part 3).

1. A book project's creed states the tenets "accuracy over speed" (basis: value) and "a source is cited where it is
   used" (basis: value, intellectual honesty; the publisher's rule itself is authored separately as a required
   directive with binding force, and the tenet points at it with `realisedBy`).
2. C5 reports the citation tenet as covered by the in-force directive.
3. C4 reports any preference touching that directive as bound.

**S11. No creed at all** (AR-4).

A project registers an activation with no creed and no preferences. Composition, resolution and every existing read
behave exactly as today. The decision-support read answers with an `absent` creed state and C1 alone.

**S12. Suitability Charter cannot decide** (E1 scenario 6).

An artifact has impacts but no condition bearing on the current circumstances. Charter serves the impacts and states
that suitability is the actor's assessment. It returns no suitability field.

---

## 7. Requirements

**[recommendation]** These are candidate functional requirements. The acceptance criteria are written to be testable
at the contract.

| Id | Requirement | Acceptance criteria |
|---|---|---|
| FR-V-01 | A value set is offering data: values with id, name, description and rationale. AMMERSE is the default set. | AMMERSE and a non-AMMERSE set with N ≠ 7 both load and pass the same checks (#20). A value without a rationale is refused. |
| FR-V-02 | An organization or project may extend the value set and may not redefine a value it does not own. | Redefining `ammerse:minimal` in a project pack is refused with a named code. Adding `acme:auditability` loads. |
| FR-V-03 | A creed may be stated by an organization, a project or a profile, with tenets (prose, basis, reflected values, optional `realisedBy`) and optional value preferences. | Each holder's creed round-trips with equality of meaning (ADR-0036). A tenet without a statement is refused. |
| FR-V-04 | Every preference, impact, tenet and value-interaction statement carries its holder or assessor, provenance and rationale. | A statement missing any of these is refused (D-5). Provenance takes only the defined values. |
| FR-V-05 | A preference is signed on [-1, 1] with a scope and an optional condition. Absent is unknown. | 1.2 is refused. A read never reports an unstated preference as 0. |
| FR-V-06 | An impact is ordinal from −2 to +2 with an optional condition and uncertainty. Absent is unknown. It may be stated by the author or by an assessor about an artifact it does not hold. | An impact on an unknown value id is refused. An assessor's impact is served attributed and separately from the author's. |
| FR-V-07 | No creed, preference or impact changes what is in force, refuses a write or lifts an obligation. | Property test: adding or removing any value data leaves every existing read's in-force set unchanged. |
| FR-V-08 | `supports` and `excludes` join `tension` in the evaluative pair class. None of the three is a reach relation. | A pair with `requires` and `excludes` loads. A pair with `supports` and `excludes` is refused. The cascade over `supports` and `excludes` adds nothing. |
| FR-V-09 | An exclusion between two artifacts in force yields a finding. Its resolutions withhold excluding a required or locked side. | A scenario mirrors `tensions.feature` cases 1 to 3 for `excludes`. |
| FR-V-10 | A conditional relation, preference or impact is evaluated with E1's condition grammar. An undetermined condition is served with its words and marked undetermined. A facet declared for value scoping never conditions artifact applicability. | Scenarios for pertains, does not pertain and undetermined. A value-scoping facet used in an applicability condition is refused. |
| FR-V-11 | A decision-support read serves C1 to C8 for an activation or a candidate, with every input and unknown listed. | Each output item links to its inputs. Unknown counts are present. The result carries no order field. |
| FR-V-12 | A ranking (C9) is served only on an explicit request carrying the actor's weights and formula, is marked as a recommendation and shows ties. | A request without weights is refused. Equal scores are returned as a tie group. |
| FR-V-13 | A request may carry request-scoped preferences that are not stored. | After the request, the activation's stored creed is unchanged. |
| FR-V-14 | Value data is read through one frozen projection stamped with the value-set id and version. Value-to-value interactions are never persisted as built-in facts. | #82's acceptance criteria. |
| FR-V-15 | With no value data, composition and every existing read are unchanged. | The existing contract scenarios pass untouched with value data absent. |

**Non-functional requirements.**

- **NFR-V-1.** Every calculation is reproducible from the served inputs.
- **NFR-V-2.** No calculation needs a solver dependency for C7 and C8 at the expected sizes; a brute-force pass over
  candidates is acceptable. **[interpretation]** The 8 December direction states "computationally simpler initial
  realization is acceptable".
- **NFR-V-3.** Value operations evolve the contract in place when built. The development posture of 2026-12-12
  accepts breaking changes before integration, which supersedes ADR-0014 d7's additive contract set in practice.

---

## 8. Candidate designs

### 8.1 Where impacts live

| Option | Shape | For | Against |
|---|---|---|---|
| **A. A field on the artifact** (ADR-0028 d1's wording) | `impacts: [{value, strength, rationale, when?}]` on directive, tactic, styleguide, procedure and anti-pattern schemas | Matches the ADR text; travels with the artifact; simple for authors. | Only the author can state it. Assessors would need `overrides` or `enhances` of the artifact to add a view, which conflates assessment with content. Many closed schemas change. |
| **B. Assessment documents in the pack** | a pack-level `*.values.yaml`: statements `{artefact URN, value, strength, rationale, when?, uncertainty?}`, the assessor being the pack | Any pack can assess any artifact, as with tension (ADR-0045 d1). One schema, not seven. Author and assessor are the same mechanism. Value-to-value interactions fit the same document. | A new pack-level file kind (ADR-0042's derived manifest, ADR-0039 companions). Impacts no longer sit inside the artifact, so readers need the projection. |
| **C. Prose considerations** (#18 and core's prose layer; now D7's considerations) | the D7 consideration categories (benefits, disadvantages, enabling and resisting forces, rationale, qualifications, alternatives), optional per artifact | Approved by D7 (2026-12-12) and built by E1 to E3 anyway; "gates on nothing". | Not value-specific; does not serve C1 to C8. |

**[recommendation]** Use **B, with C alongside**. Since D7, C is not a separate values field: the prose `costs:`
sentence of #18 and core's prose layer *is* D7's "disadvantages" consideration, so E4 adds no prose field of its own.
An impact statement's rationale may point at a consideration of the same artifact. B is a deliberate reading of
ADR-0028 d1 and needs a ruling (DR-6): "an artefact's per-value list" would become "the per-value statements about an artefact", with the
author's own statements kept as the author's.

### 8.2 Where creeds and preferences live

- **Profile creed.** An optional `creed` member on the agent-profile schema: `{tenets: [...], preferences?: [...]}`.
  The built-in term "ethos" names it in prose. Profile preferences stay unshipped until I8 (DR-2).
- **Organization creed.** An org-pack-level `creed.yaml` (the same shape), served with the org level.
- **Project creed.** With the activation (ADR-0033: the local activation is the source of truth), as #22 planned on
  the charter. The three-state loader is kept.
- **Request-scoped preferences.** An optional parameter of the action-context read.

### 8.3 Evaluative relations

- Add `SUPPORTS` and `EXCLUDES` to `RelationType`. Both are bidirectional, `G ↔ G`, carry `when` and `reason`, have
  no strength, and sit in the evaluative class. Today's tension class is renamed in code only, so no wire name
  changes.
- Generalize `TensionsInForce` to evaluative relations in force. Keep `getActivationTensions` as-is, and add one read
  for evaluative findings, or extend the findings enum (V-B ruled that a stated exclusion only warns).

### 8.4 The decision-support read

- `GET /activations/{id}/value-profile`, plus `POST …/value-profile:preview` for a candidate.
  - It answers C1 to C8.
  - `POST …/value-ranking` answers C9 on request.
- It is all in a new additive contract set. The resource names are placeholders.

```mermaid
flowchart LR
    subgraph Offering["Offering (packs)"]
      VS[Value set<br/>AMMERSE default]
      PC[Profile creed<br/>'ethos']
      AS[Assessment documents<br/>impact statements]
      ER[Evaluative relations<br/>supports · tension · excludes]
    end
    subgraph Establishment["Establishment (org level, activation)"]
      OC[Organisation creed]
      PJ[Project creed<br/>+ preferences]
      OB[Obligations<br/>floor · locks · guards]
    end
    RQ[Request-scoped<br/>preferences]
    E1C[E1 conditions and force<br/>pertains, does not pertain, undetermined]
    PRJ[[Frozen value projection<br/>stamped set id + version]]
    DS[[Decision-support read<br/>C1–C8; C9 on request]]
    VS --> PRJ
    PC --> PRJ
    AS --> PRJ
    OC --> PRJ
    PJ --> PRJ
    ER --> DS
    OB --> DS
    PRJ --> DS
    RQ --> DS
    E1C --> DS
    DS -->|information, no verdict| Actor((Actor))
    Actor -->|authorised adoption| Establishment
```

---

## 9. Decisions to refer

> **Superseded for referral (2026-12-12).** These nine items are consolidated into four reserved decisions, V-A to V-D,
> and five dispositions, in the
> [book-project worked example](/plans/engineering-notes/e4-book-project-worked-example-2026-12-12/#consolidated-referral-values-and-creeds).
> The table below stays as the record of the original options.
>
> **Ruled 2026-12-12** (wayfinder `a5a8a42`, part C):
>
> - **DR-4 / V-B:** a refusal needs a legitimately established binding constraint, not an attributed statement, so
>   option (c) is withdrawn.
> - **DR-5 / V-D:** ruled for the display and calculation policy only.
>
> Both rulings are pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)).
>
> The current state is in the
> [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/).

For the dispatching session to route to the Architect. Each comes with this note's recommendation. One worked scenario per
decision, each comparing the recommended option with its main alternative, is on
[E4: worked scenarios for decisions DR-1 to DR-9](/plans/engineering-notes/e4-decision-scenarios-2026-12-12/).

| # | Question | Options | Recommendation |
|---|---|---|---|
| DR-1 | Creed elicitation: ADR-0014 D-4's 100-point budget, or the 8 December signed preferences on [-1, 1]? | (a) budget; (b) signed preferences; (c) both, the budget only as an optional elicitation aid that produces preferences | **(b)**. The budget cannot say "we want less of this", it invites a ranking reading (CQ-3), and the 8 December direction is later and explicit. Keep D-4's provenance and rationale. Amend ADR-0014. |
| DR-2 | Profile "bias" (D-1, numeric) against "ethos is not weights" | (a) a profile creed = tenets only; (b) tenets plus preferences, numbers gated by I8 | **(b)**, with no profile numbers shipped before I8. It settles R8 F3 and the open "one concept?" in the Wayfinder glossary. |
| DR-3 | Impact strength scale | (a) ordinal −2..+2; (b) continuous [-1, 1] | **(a)**, mapped linearly where arithmetic needs it. It matches "strongly deterring to strongly enabling" and avoids false precision. |
| DR-4 | Consequence of `excludes` when both sides are in force | (a) a finding only, warning like tension; (b) the activation write is refused; (c) (a) by default, (b) when the `excludes` is stated by the organization level | ~~(c)~~ **Ruled (V-B): withdrawn.** A stated `excludes` warns, whoever states it. Only a legitimately established binding constraint applicable to the composition refuses. |
| DR-5 | Effective preference across organization, project and request | (a) serve all, compute nothing; (b) a published "most specific scope wins" rule, showing the overridden ones | **Ruled (V-D):** for the display and calculation policy only (C2, C8 and, on request, C9). Provenance stays shown, and obligations are never overridden. |
| DR-6 | Where impacts live (8.1) | A, B, C | **B with C**, C being D7's considerations; reinterpret ADR-0028 d1. |
| DR-7 | AR-4 against 8 December "Charter supports selection with values" | — | Read them together. Values are an optional layer that informs establishment and resolution, never a prerequisite of composition (FR-V-15). Ask for confirmation. |
| DR-8 | Requester strictness (the 0–4 dial) | (a) a value preference; (b) part of D-C, sharing the statement carrier | **(b)**. It is out of E4's scope and handed to D-C and E1. |
| DR-9 | #21 and #23: transfer G.5 classes them obsolete; epic #16 still gates on them | (a) close; (b) keep as research behind C9 | **(b)**, re-labelled research, gating only C9 and C10. |

---

## 10. Dependencies

```mermaid
flowchart TB
    E1[E1: applicable environments<br/>condition carrier] -->|condition of impacts,<br/>preferences, excludes| V3
    E2[E2: relation matrix,<br/>ADR-0082 walk convergence] -->|one reach list| V2
    V1[V1 prose layer:<br/>value set as data, tenets,<br/>deprioritisation, #18 #19 #20]
    V2[V2 evaluative class:<br/>supports · excludes · findings]
    V3[V3 preferences + creeds<br/>org · project · profile, #22]
    V4[V4 assessment documents:<br/>impacts, trial slice with E3, #82]
    V5[V5 decision-support read<br/>C1–C8, additive contract set]
    V6[V6 research: I8 probe, C9 ranking,<br/>C10 interactions, #21 #23 #152]
    V1 --> V3 --> V5
    V2 --> V5
    V1 --> V4 --> V5
    V5 -.->|only if I8 go| V6
    E3[E3: Open-Packs content<br/>AMMERSE set, trial impacts,<br/>rival-policy excludes] --> V4
    E5[E5: Wayfinder exchanges<br/>X-80 declare preferences/creed,<br/>X-81 request decision support] --> V5
    E7[E7: generated client<br/>adopts the additive set] --> V5
```

- **E1 to E4 is one-way.** E4 uses E1's condition grammar, its "undetermined" outcome and its per-item force
  (`claude/e1-applicable-environments` @ `e3e562e`), and asks nothing else of it. Until E1 lands, conditions are served
  as words (FR-V-10), so E4 can proceed without waiting. Aligned with E1 on 2026-12-12: obligation checks read force,
  not adoption, and value-scoping facets never condition applicability.
- **E2.** Adding two non-reach relations is cheap once the "hard relations" set is defined once (transfer D.3,
  ADR-0082).
- **E3.**
  - The AMMERSE value set as data.
  - A trial slice of impact statements on the two change-scope tension clusters (A3 §2.2, where the reasons are the
    best "explain the trade-off" content).
  - The one-line correction to the AMMERSE tactic's second-order step (A3 C-3).
  - Pack content goes to open-packs (AGENTS.md).
- **E5.** Candidate exchanges were sent to E5 on 2026-12-12:
  - X-80, declare value preferences or a creed for a scope;
  - X-81, request decision support for a candidate selection.
- **Tracker.**
  - #17 can take sections 1 and 10 as its map.
  - #18, #19, #20, #22 and #82 are refined by sections 3, 7 and 8, subject to DR-1 to DR-6.
  - No issue is filed or changed by this note.

---

## Not done

- **Open-packs was not re-inspected.** Content counts are A3's, at `88c38e6b`.
- **Wayfinder access.** The Wayfinder documents were read from a fresh clone, at the revisions above.
- **Documentation drift.** The drift found by A3 §4.4 is still present at `914d0e6`: ADR-0028's status text still
  calls ADR-0045 "proposed". It was not fixed here, because it is outside this strand's deliverable.
- **No issue was filed and no pull request was opened.** That will be done on request.

## Sources

- `charter@914d0e6`:
  - `docs/adr/0014`, `0028`, `0045`;
  - `docs/context/conceptual-model.md` ("Paradigms", "Ethos", "Values and creeds");
  - `docs/architecture/logical-model.md` ("Values and value impacts");
  - `docs/glossary/governance/README.md:70-84`;
  - `docs/glossary/charter/README.md:950-1036`;
  - `contracts/charter/schemas/Relation.yaml`;
  - `contracts/packs/schemas/graph-shard.schema.json:434`;
  - `docs/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values.md`, `synthesis.md`
    (AR-4).
- `charter` issues #16 to #23, #77, #82 and #152, read 2026-12-12.
- `triage@a20d425`: `docs/plans/engineering-notes/charter-transfer-section-2026-12-12.md`, sections C.6, D.3,
  "Part 1 question" and G.5.
- `wf#30@e49024e`:
  - `docs/context/sense-making-meta-model.md`;
  - `docs/context/architect-direction-2026-12-08-charter-cartography.md` (work package D);
  - `docs/context/architect-direction-2026-12-12-sense-making-and-charter-boundary.md`;
  - `docs/context/charter-composition-proposal.md`;
  - `docs/architecture/domain/charter-domain.md` ("Values and creeds", "A deterministic service");
  - `docs/context/glossary.md` ("Values and creeds").
- `wf-dispatch@76fb46f`:
  - `dispatch/2026-12-12-operation-enlightened-kitty.md` (sections 3, 6, 11 and 13);
  - `dispatch/2026-12-12-consolidated-research-transfer-kira.md` (§E.1, lenient adherence);
  - `docs/research/operation-rosetta/r8-creeds-values-judgement.md` (F1 to F8).
- `wf-e5@710d6fc`: E5's framing, received by message, not read in full here.
