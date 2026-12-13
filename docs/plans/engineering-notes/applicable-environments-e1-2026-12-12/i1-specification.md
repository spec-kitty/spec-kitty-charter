---
okf_version: "0.2"
title: "Applicable environments (E1): the I-1 specification"
description: The specification E2's Charter Mission and E3's Open-Packs updates build I-1 from, with the shapes, rules, acceptance criteria, demonstration and the reconciled plan.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/applicable-environments-e1-2026-12-12
audience:
  - profile: charter-service-contributor
    guidance_text: Build I-1 from this page. Refer any change to its shapes or rules to E1 before coding it.
  - profile: governance-lead
    guidance_text: Read the status column and the plan; the rest is the build specification.
---

<!-- cspell:ignore COBOL Kira Unauthorised artefacts authorisation authorise authorised behaviour stabilisation unwired goldens licence characterisation specialisation specialisation's specialisations -->

# Applicable environments (E1): the I-1 specification

## Authority and status

The Architect authorised construction of I-1 [approved direction, 2026-12-12; wayfinder
`claude/confident-sagan-5q30br`, `dispatch/2026-12-12-architect-authorisation-i1.md` at `2bbe557`]. It builds on the
rulings for D1 to D4 (`e661fe3`) and D5 to D10 (`c1767dd`).

The Architect's afternoon rulings revise it (`dispatch/2026-12-12-architect-rulings-afternoon-sheet-and-e7-journeys.md`
at `1cec262`, §1 and §2):

- **A1.** Converge language with the general facet mechanism within this undertaking, before qualifying the resulting
  capability. Staging B is superseded, and the temporary language mechanism is not kept for hypothetical backwards
  compatibility.
- **A2.** Distinguish profile availability, adoption, operational applicability, suitability and actor allocation.
  Operational candidate selection must respect the meaning of the requested operation.
- **L22.** The inapplicable-override limitation is to be investigated and reconciled against the intended distinction
  between replacement and conditional applicability, not accepted indefinitely.

Development posture [approved direction, `1cec262` §1 and `c9e2bda`]:

- Charter is unwired and pre-stabilisation, and there is no rc.4 deadline.
- Effort alone does not justify deferral, and known conceptual inconsistencies are not retained to narrow an
  increment.
- Breaking contract changes are routine, recorded in a changelog entry.

Ordinary implementation and sequencing decisions are delegated.

Every rule on this page carries one of three statuses:

| Status | Meaning |
| --- | --- |
| **Approved** | The Architect's ruled semantics |
| **Specified** | E1's specification decision, delegated as an ordinary implementation decision within the approved semantics. A change goes back to E1, not to the Architect, unless it touches the approved semantics |
| **Deferred** | Outside this undertaking, with a reason |

I-1 delivers the convergence tracked by **#712**, and closes it.

## Scope

I-1 delivers:

- pack-declared facets with identity;
- `applicability` on tactic, directive, styleguide, toolguide, procedure and agent profile;
- **language as an ordinary facet**, replacing `applies_to_languages` and the activation's `languages` outright;
- the request environment and the activation's established facts;
- three-valued marking after adoption;
- profile selection that respects applicability (A2);
- conditional overrides (L22);
- `considerations` on tactic, directive and styleguide;
- three-state `explicit_allowances` on directives;
- edge words on the action context;
- the validation rules in the service and in `pack-doctor`;
- Charter's example packs, including a book-project pack;
- `@contract` scenarios;
- a runnable consumer demonstration.

Open-Packs (E3) delivers:

- the foundation facets, including `language`;
- the lift of `applies_to_languages` across its packs;
- six artefacts in the new shape.

**Deferred**, each with its reason:

- structured edge conditions: they come after the single walk policy, E2-b;
- a protection mechanism for established facts: not approved (D2);
- force derivation and indicators (D8);
- conditional steps and forms (D9);
- D-C and the values work: under the Architect's consideration;
- considerations on more kinds, and distribution-pack settlement of facet conflicts: no need identified yet.

## 1. Pack shapes

### 1.1 Facet declarations

| Rule | Status |
| --- | --- |
| A pack declares facets in one document, `facets.yaml`, at the pack root | Specified |
| A facet's identity is `<declaring-pack>::<id>`. Its meaning is its `title` and `description` | Approved (D5: identity); Specified (form) |
| A facet has a cardinality (`one` or `many`), a use (`applicability` or `value-scoping`) and a closed list of values. Each value has an `id`, a `title` and an optional `description` | Specified |
| A pack may extend a facet declared in its `depends_on` closure. An extension adds values, and never removes one or changes the cardinality or the use | Approved (D5: composition); Specified (form) |
| The same facet id declared by two different packs gives two distinct facets (`a::activity`, `b::activity`); that is allowed. Only a facet id declared twice within one pack is refused (`facet_extension_invalid`) | Approved (D5); Specified (the code) |
| A value id is unique within its facet **per compose**, as for artifacts (ADR-0048 d10). A conflict exists only between two packs in the closure being judged (an activation's closure, or a pack's own closure) that add the same value id to the same facet, where neither depends on the other. It is refused for that closure, naming both packs. A registration is refused only when it would break the closure of a stored activation. An offering-wide or all-packs read never fails because two unrelated packs add the same value id | Approved (C-1, Architect's rc.4 rulings: "Do not prohibit the coexistence of independently valid offerings"); Specified (aligned with E8's #704 analysis) |
| Settling such a conflict through a distribution pack, the facet equivalent of a sibling contest's `overrides`, is not in I-1 | Deferred |
| Charter's code names no facet and no value. A new domain is pack content only | Approved (D5) |

```yaml
# <pack-root>/facets.yaml
schema_version: "1.0"
facets:
  - id: activity
    title: Kind of activity
    description: The kind of work being done at the moment guidance is asked for.
    use: applicability          # applicability | value-scoping
    cardinality: one            # one | many
    values:
      - { id: analysis,       title: Analysing an existing system or text }
      - { id: implementation, title: Implementing a change }
      - { id: drafting,       title: Drafting human-facing text }
      # …
extends:                        # optional
  - facet: foundation::activity
    values:
      - { id: porting, title: Porting a system to another language }
```

### 1.2 References to facets

This matches Charter's existing reference rule (`PackQualifiedReference`; the references phase in `PackRulesets`,
shared with `pack-doctor` under ADR-0075) [observed, E2]. All rows are **Specified**.

| Where | Rule |
| --- | --- |
| In pack content | A bare facet name means the pack's own facet. A facet of another pack is written `<pack>::<id>`, and that pack must be in the `depends_on` closure. A bare name that only another pack holds is refused (`pack_reference_unqualified`), and a missing pack is refused (`pack_reference_pack_missing`) |
| In a request or in established facts | A bare name is accepted when exactly one facet of that name is in the closure, and a qualified name always. An ambiguous bare name is refused with `422 environment_facet_ambiguous`, naming the candidates |

### 1.3 Applicability

| Rule | Status |
| --- | --- |
| Conditions may scope any guidance, obligations included | Approved (D1) |
| `applicability` is an optional list, read as a conjunction. Each entry is `{facet, any_of: [...]}` or `{facet, none_of: [...]}` | Specified |
| For a `many` facet, `any_of` holds when the stated set intersects the values, and `none_of` holds when it does not | Specified |
| It is carried on tactic, directive, styleguide, toolguide, procedure and agent profile | Specified |
| A condition on a facet with `use: value-scoping` is refused | Specified (aligned with E4) |
| **Language is an ordinary facet.** `applies_to_languages` is removed from the five kinds that carried it, with no dual reader and no alias. A language condition is written `{facet: <pack>::language, any_of: [...]}` against a language facet that a pack declares (Open-Packs: `foundation::language`, cardinality `many`). Charter's code names no language | Approved (A1, D5, D6); Specified (the form) |
| A pack whose conditions need a language facet declares it, or depends on a pack that does. Charter's example packs carry their own | Specified |

### 1.4 Considerations

| Rule | Status |
| --- | --- |
| Optional and actor-interpretable. Every category is optional, and Charter never interprets them | Approved (D7) |
| Sections: `importance`, `enabling_forces`, `resisting_forces`, `contraindications`, `benefits`, `disadvantages`, `mitigations`, `rationale`, `qualifications`, `alternatives`. Each is a list | Specified |
| `contraindications` holds the circumstances in which the author advises avoiding or adapting the practice. It is a reason to avoid, where a resisting force only reduces suitability. It is the author's position, not an adopter's prohibition, and Charter never turns it into one (K4 design transfer, §5, endorsed by the Architect; wayfinder `2ae3c03`) | Specified (within D7) |
| An entry is `{text, basis?, ref?, id?, addresses?, artefact?}`. `basis` is one of `source-stated`, `current` or `derived` (unconfirmed by the author). `addresses` (on a mitigation) lists the ids of disadvantages or resisting forces. `artefact` (on an alternative) is an artifact reference | Specified |
| An omitted section means "unspecified". There is no explicit "none" form for considerations | Specified (C-3: smallest shape) |
| `applicability` conditions carry no `basis`. A condition derived by a curator ships only after its author confirms it, and its derivation is recorded in the pull request, not in the schema | Specified |
| `qualifications` holds what the practice does or does not claim. `failure_modes`, which stays where it is, holds what someone does wrong. A point is not stated twice (E3's authoring rule) | Specified |
| On tactic, directive and styleguide | Specified; more kinds deferred |

### 1.5 Allowances

| Rule | Status |
| --- | --- |
| Three states: unspecified, explicitly none declared, and specified. No declaration is required. "None declared" does not establish that no governing authority can authorise an exception, and it attests nothing | Approved (D10) |
| `explicit_allowances` is either omitted (unspecified), `{none_declared: {note?, ref?}}`, or a list of strings as today | Specified |
| The round trip keeps "omitted" and `none_declared` apart (ADR-0036) | Specified |
| The contract's description of `none_declared` says only "the author declared no allowance" | Specified |

## 2. Environment

| Rule | Status |
| --- | --- |
| Established facts (the activation) and operational facts (the request) are combined | Approved (D2) |
| The activation gains an optional `environment: {facts: {<facet>: [values]}}` for any facet, language included. The activation's `languages` member is **removed** | Approved (A1); Specified (the form) |
| A write that carries `languages` is refused (`422`, `removed_member`, naming `environment.facts`), as the activation document already does for its other retired members. A stored document that carries `languages` is not upgraded automatically: only First Light and test data hold one. Every read and write of such an activation answers `422 activation_invalid`, with the violation `removed_member` at `/languages` naming `environment.facts`, instead of today's storage `500`. A `PUT` rewrites it | Specified (no migration infrastructure without an identifiable need) |
| Profile selection's `language` and `framework` query parameters are removed. Their facts arrive through `env` like any other | Approved (A1); Specified |
| The effective list, the effective item and the action context take `env=<facet>:<value>[,<value>]`, repeatable | Specified |
| Each request fact is classified against the established ones: **supplement** (no established value), **refinement** (a subset of the established set, or equal for `one`) or **contradiction** (otherwise). The answer echoes every fact with its origin and class | Approved (D2: the distinctions); Specified (the classes) |
| A contradiction is reported, with both values. For evaluation, the contradicted facet counts as **undetermined**: neither value is chosen. That leaves resolution to the actor, without inferring intent | Approved (D2, authorisation §5: no intent inferred); Specified (the treatment) |
| **Unauthorised alteration** is not produced in I-1, because no protection mechanism is approved. **Deliberate circumvention** is never inferred | Approved |
| No input expresses a preference | Approved (D1) |

## 3. Evaluation and answers

| Rule | Status |
| --- | --- |
| Adoption never reads the environment. The language filter (`InForceRequest.admits`, rule E2) and its bypass for locked and floor items leave in-force resolution. `language_filtered` and `skipped.languageFiltered` are retired | Approved (D4, A1) |
| A pure step marks each in-force item that has conditions as `applicable`, `inapplicable` or `undetermined`. Every condition is evaluated, and the results are sorted by facet id | Approved (D1, D3, D4); Specified (the algorithm, design §4.3) |
| An item without conditions carries no mark, and is applicable | Specified |
| `applicable` means only that the material pertains to the stated circumstances. It is not a statement of suitability, permissibility or competence, and its presence is no licence to act. Charter emits no permission and no suitability (K4 design transfer, §7) | Approved |
| `enforcement` is passed through as authored. Charter does not tell an outcome obligation from a procedural one; that distinction belongs to D-C | Deferred (D-C) |
| The wire shape is `applicability: {outcome, failed: [{facet, expected, stated, origin}], open: [{facet, reason: unstated \| contradicted, values: [declared values]}]}`. The open entries list the declared values so that an actor can state or refer (D3) | Specified |
| The answer adds `environment: [{facet, values, origin, class}]` and an `inapplicable: [{kind, artifactId}]` index. The item list keeps every adopted item | Specified |
| `enforcement` is passed through unchanged on each directive item. Its interpretation as force stays with D-C | Specified |
| An inapplicable obligation is shown as inapplicable, never as exempt. Its allowances are served, so an authorised exception stays distinct | Approved (D1, D10) |
| Marker (d): a context item reached only through inapplicable roots says so. Markers (a) and (c) are superseded by conditional overrides (§3.2). Marker (b) is not reachable (§8) | Specified |
| `considerations` and `explicit_allowances` are served on the artifact read, and on the effective item and the context item when `include=considerations` is asked | Specified |
| Edge `when` and `reason` are served on context items that were reached through an edge | Specified |
| The `ETag` and the list cursor digest the request environment. The in-force set does not depend on it | Specified; Approved (D4) |
| A language-conditioned item with no language stated is undetermined, as for every facet (D3). Today it is silently admitted; that changes deliberately | Approved (D3, A1) |
| The contract change is a **breaking 0.x minor** with `### Breaking` entries (ADR-0022). Charter is unwired and pre-stabilisation, so no compatibility with earlier RCs is required. There are no aliases, dual mechanisms or migration infrastructure without an identifiable need | Approved (the Architect's clarification, 2026-12-12 14:22 CET; wayfinder `c9e2bda`) |

### 3.1 Profile selection (A2)

The Architect distinguishes availability, adoption, operational applicability, suitability and allocation (A2). Each
read answers one of them:

| Concept | Where Charter answers it |
| --- | --- |
| Availability | The offering: which profiles packs offer |
| Adoption | The effective list: which profiles are in force, each marked for the stated environment |
| Operational applicability | The mark: whether a profile's conditions hold for the stated environment |
| Suitability | Not answered. It is the actor's judgement |
| Allocation | Profile selection: which profile Charter proposes to act for a role in this activity |

| Rule | Status |
| --- | --- |
| A profile may carry `applicability`, language included (`applies_to_languages` is gone). Its mark is computed like any item's | Approved (A1, A2) |
| The effective list keeps every adopted profile, applicable or not. An adopted profile may be inapplicable to an activity and remain adopted | Approved (A2, D4) |
| **Profile selection answers "who should act for this role, in this activity".** So its candidates are the adopted profiles for the role, judged against the stated environment: an **inapplicable** profile is never selected; an **applicable** profile is preferred to an **undetermined** one; within each group, today's order applies (role fit, then specialisation and `routing-priority`, then the declared fallback) | Approved (A2: "Operational candidate selection must respect the meaning of the requested operation"); Specified (the rule) |
| Applicability is judged for every candidate on its own conditions. It no longer depends on whether a specialisation's parent is in force: the surprise E2 found in X7 goes | Specified |
| When the selected profile is undetermined, the answer says so and lists its open facets. When no candidate is applicable or undetermined, the declared fallback is returned, marked as a fallback, carrying its own mark. An inapplicable fallback is never returned, and the answer is then not found | Specified |
| **A pinned profile** (`role_pins`) is the adopter's established allocation, not an operational candidate. Applicability never removes it: the answer returns the pinned profile, marked with its outcome, and never falls through to a fallback or another candidate because the pin is inapplicable or undetermined. A pin to a human performer stays `PINNED_TO_HUMAN`. That preserves the human-performer guarantee (the Architect's rulings, `1cec262` §3, B1) | Specified (reported for visibility) |
| Through a pin, the pinned profile and its in-force specialisations are ranked by mark first (applicable, then undetermined), then by today's order. The pinned profile is answered as a last resort, marked, only when every specialisation is inapplicable. The rule is monotonic and never drops the pin (E8's option iii) | Specified |
| "Never falls through" applies to a pin whose profile is in force. A pin to a profile that is not in force behaves as before A2, and the contract says so | Specified |
| Selection takes each candidate's mark from the marking pass, so a profile that a conditional overrider replaces is inapplicable, with `replacedBy`, where the overrider applies (L22 with A2). A **pinned** profile so replaced is still answered, marked, as the last resort: a pin is the adopter's allocation and an overrider the publisher's, so an overrider never enters a pinned role (the dispatcher's ruling, 2026-12-13, on the Architect's distinction between publisher and adopter authority). A replaced fallback is not answered | Approved (dispatcher, within the Architect's rulings); Specified |
| A profile's condition states where it pertains, not what it knows (FR-5). A generalist (for example implementer-ivan) carries no language condition. A specialist carries only the language it is confined to. Framework and library lists are knowledge, so they go to the profile's prose | Specified |
| A `framework` fit works only once a pack declares a framework facet. No pack does today, so I-1 promises no framework routing | Specified |
| `specialization-context.languages` and `.frameworks` are removed from agent profiles. A profile states them as its `applicability` (`<pack>::language`, `<pack>::framework`), so there is one mechanism (A1). Its other members (`filePatterns`, `domainKeywords`, `writingStyle`, `complexityPreference`), which nothing reads, stay as they are; if nothing is left, `specialization-context` goes. Selection's specialisation step becomes the A2 rule | Approved (A1); Specified |
| The answer lists every candidate it considered, with its outcome. An inapplicable candidate is shown, not hidden | Specified (D3: nothing dropped silently) |
| The selection is a deterministic proposal. It carries no suitability judgement and no permission, and the consumer or actor may allocate otherwise within its authority | Approved (K4 design transfer §7; D1) |

### 3.2 Conditional overrides (L22)

The limitation L22 was this: an override is decided at adoption, so an overrider that does not pertain to the
activity still hid its target, and no applicable guidance remained. The Architect asked that it be reconciled against
the distinction between replacement and conditional applicability [approved direction, `1cec262` §2].

| Rule | Status |
| --- | --- |
| An overrider **without conditions** is a **replacement**. Its target is hidden at adoption and never pertains, as today | Specified (reconciling L22) |
| An overrider **with conditions** is a **conditional specialisation**. At adoption, its target stays in force with reason `conditionally_overridden`, naming the overrider. Adoption still never reads the environment (D4) | Specified (reconciling L22) |
| In the marking step, a conditionally overridden target is judged as follows. Where the overrider is **applicable**, the target is inapplicable, and its mark carries `replacedBy: {kind, artifactId}`. Where the overrider is **inapplicable**, the target is judged on its own conditions. Where the overrider is **undetermined**, the target is undetermined, and its mark carries `replacementUndetermined: {kind, artifactId, open: [...]}`, unless its own conditions make it inapplicable. The facet entries `failed[]` and `open[]` keep their meaning | Specified (reconciling L22; wire by E2) |
| A floor item satisfied only by a conditional overrider stays in force, under the same marking. An enhancer's conditions do not yet scope its prompt fragments (D9) | Specified |
| This replaces markers (a) and (c). In the book scenario, the implementation-only overrider replaces the general styleguide during implementation, and leaves it applicable during analysis | Specified |
| Artefacts that override with a language condition today (`applies_to_languages` on an overrider) become conditional specialisations through the lift. That is the intended behaviour change | Approved (A1, L22) |

The reconciliation is reported to the Architect for visibility. It keeps D4, because the in-force set still never
depends on the environment. It also needs no new relation: `overrides` is unchanged, and the overrider's own conditions
decide which reading applies.

### 3.3 Wire spellings (E2's implementation choices, recorded)

The pack YAML keeps the shapes of §1. The HTTP contract spells them for generated clients
(`kitty/mission-i1-applicable-environments-01M9N4TN` at `f7f8207`):

- **Allowances:** `explicitAllowances: {state: unspecified | none_declared | specified, allowances: [...], note, ref}`.
  An explicit state keeps the three D10 states distinct without inference, and avoids a property-level `oneOf`.
- **Declared conditions:** `applicability: [{facet, mode: any_of | none_of, values: [...]}]`. The *evaluated*
  `applicability {outcome, failed, open}` on effective items is a different schema.
- **Considerations:** ten sections, each nullable. Null means unspecified. Entries are `{text, basis: source_stated |
  current | derived | null, ref, id, addresses, artefact}`.

## 4. Validation codes

These are new stable codes, the same in the service and in `pack-doctor`. The names are **Specified**, and E2 may
align them with existing naming:

| Code | When |
| --- | --- |
| `applicability_facet_unknown` | A condition names an undeclared facet |
| `applicability_value_unknown` | A condition names a value the facet does not declare |
| `applicability_condition_unsatisfiable` | `any_of` and `none_of` overlap on one facet, or the list is empty |
| `applicability_facet_not_applicable_use` | A condition names a `value-scoping` facet |
| `facet_extension_invalid` | An extension removes values, or changes the cardinality or the use |
| `facet_value_conflict` | Two unrelated packs add the same value id |
| `considerations_reference_unknown` | An `addresses` id does not exist in the same block |
| `environment_facet_unknown`, `environment_value_unknown`, `environment_facet_ambiguous`, `environment_value_cardinality` (`422`) | Request facts or established facts, at read or at activation write |
| `removed_member` (existing code) | An activation write that carries `languages`, naming `environment.facts` |

## 5. The demonstration

The Architect asked that it show three things with the book-project scenario and real artefacts. "Successful storage
and retrieval alone are insufficient" [approved direction, authorisation §6].

**Packs** (Charter's example packs, ADR-0070):

- a facet pack declaring `activity` (cardinality `one`) and `medium` (cardinality `many`, so that an undertaking can
  establish several media and a request can refine them);
- a facet pack declaring `language` (cardinality `many`: `cobol`, `java`, …);
- the book-project pack, holding labelled copies of E3's six artefacts in their final shape, plus a Charter-authored
  COBOL characterisation tactic (`language any_of [cobol]`), a Java styleguide (`language any_of [java]`), an
  overrider conditioned on `activity: implementation` that overrides a general styleguide, and two profiles for the
  `implementer` role: a COBOL specialist and a Java specialist;
- the activation adopts them, with the established facts `medium: [human-facing-text, source-code]` and `language:
  [cobol, java]`.

**The journey.** These are the reads, all on the one activation, following the representative journey in the
Architect's clarification (K4 Wayfinder debrief, §4: "A COBOL specialist analyses existing behaviour and rationale; a
Java specialist implements and verifies equivalent behaviour; the Architect reviews; an editorial specialist prepares
the chapter"):

1. The COBOL specialist analyses: `env=activity:analysis&env=language:cobol`.
2. The Java specialist implements: `env=activity:implementation&env=language:java`.
3. The Architect reviews: `env=activity:review`. This matches E4's worked example (charter `claude/e4-values-creeds` at `41ed3d2`), so the two demonstrations share one journey.
4. The editorial specialist drafts the chapter: `env=activity:drafting`.
5. The editorial specialist revises it: `env=activity:revision`.

**What the demonstration must show.** It stays focused on these points, as the Architect's clarification asks: "useful
information and legitimate discretion, not merely successful storage and retrieval".

| Claim | Evidence in the script and the journey scenario |
| --- | --- |
| Changing activity never changes adoption | The in-force set (ids, states and reasons) is identical across reads 1 to 5. The activation's revision is unchanged, and the activation is never written |
| The guidance follows the activity | Each read lists what is applicable, and what is inapplicable with its deciding fact: for example, `DIRECTIVE_047` is applicable in reads 4 and 5 only |
| The actor gets useful intellectual information | In read 4, `DIRECTIVE_047`'s forces, disadvantages, mitigations and qualifications are served, so the editorial specialist can weigh segmenting the audience |
| The actor can consider alternatives | In read 3, `easy-to-change` is applicable, and its contraindication `ci-legacy` names other approaches for a legacy system: the strangler and facade patterns. The reviewer can weigh them against the practice. Since E3's four-way split (open-packs `0c67652`), the only artefact with an `alternatives` section is `safe-to-fail-experiment`, which applies to exploration, outside the journey. An `@contract` scenario proves that `alternatives` are served |
| The actor keeps legitimate discretion | `DIRECTIVE_050` shows allowances none declared. A directive with specified allowances shows them. Neither says that no exception can be authorised |
| Language follows the activity | In read 1, the COBOL tactic is applicable and the Java styleguide is inapplicable. In read 2 it is the reverse. The activation is not changed, because language is a refinement of the established `language: [cobol, java]` |
| The right specialist is proposed | Profile selection for `implementer` proposes the COBOL specialist in read 1 and the Java specialist in read 2. Each answer lists the other as considered and inapplicable (A2) |
| A conditional override replaces only where it applies | In read 2, the implementation-only overrider replaces the general styleguide (`replaced_by`). In read 1, the general styleguide is applicable (L22, §3.2) |

Undetermined facts, refinement and contradiction are proved by `@contract` scenarios, not by the demonstration. They
cover a read with no `env`, `env=medium:human-facing-text` against the established set, and a contradicting `medium`.

It is delivered as a read script beside M2's, with readable output, and as an `@contract` journey scenario.

## 6. Acceptance criteria

The requirements page's criteria apply as far as I-1 reaches. The ones I-1 must pass:

- AC-1.1 to AC-1.4;
- AC-2.1 and AC-2.2;
- AC-3.1 to AC-3.6;
- AC-4.1 to AC-4.3;
- AC-5.1, AC-5.3 and AC-5.4;
- AC-6.1 to AC-6.3;
- AC-X.1 to AC-X.7;
- each row of section 5.

Language criteria (AC-3.1, AC-3.4) apply in full, now that language is a facet.

Also:

- **I1-1**: a property test shows that, for any activation and any two sets of request facts, the in-force set is
  identical.
- **I1-2**: the whole-pack round trip covers every shape in section 1, including both allowance states and an
  extension.
- **I1-3**: `pack-doctor` reports every code of section 4 offline, and matches the service.
- **I1-5**: no source file names a language, and `language_filtered` and the activation's `languages` appear only in
  tests of their refusal.
- **I1-6**: profile selection never returns an inapplicable profile, and a property test shows this for generated
  candidates and environments.
- **I1-7**: for any activation, an overrider without conditions hides its target at adoption, and an overrider with
  conditions never changes the in-force set.
- **I1-4**: every break the contract's breaking-change check reports is listed in the `### Breaking` entry, and the regenerated clients compile.

## 7. Plan

### Owners

- **E1**: this specification, and the review of each plan and PR against it.
- **E2**: the Charter Mission, on topic branches with draft PRs. The operator merges.
- **E3**: Open-Packs, and the labelled copies for the book-project pack.
- **E8**: #704, which E2 sequences against.

### Order of delivery

Each step lands on `main` as soon as it works end to end, rather than at one final merge (the Architect's direction,
relayed by the dispatcher, 2026-12-12).

1. **First vertical increment.** One facet, `activity`, works end to end in the service:
   - `facets.yaml`;
   - `applicability` on tactic, directive and styleguide;
   - `env` on the effective list and the context, with marking;
   - a small example pack;
   - one consumer call showing applicable, inapplicable and undetermined on one unchanged activation.
2. The `considerations` section and allowances served, `contraindications` included.
3. Language convergence (A1): language as an ordinary facet; `applies_to_languages`, the activation's `languages` and
   the adoption filter removed.
4. Profile selection (A2).
5. Conditional overrides (L22) and marker (d).
6. The context-read request count (J5).
7. The book-project demonstration, the journey scenario, and the ADRs and docs.
8. Open-Packs: the language lift and seven artefacts, validated against a `pack-doctor` built from the I-1 head.

### Two ADRs

The Mission writes two ADRs, each numbered against `main` and the open PRs:

- facets and applicability;
- considerations and allowances.

### Referrals

Referred to the Architect:

- any change to the approved rows;
- a material change of scope;
- nothing about release numbering, provisional API compatibility, tags or routine sequencing (the Architect's rulings, `1cec262` §8).

Referred to E1: a change to a specified row.

## 8. Plan-point rulings (E1, 2026-12-12)

E2's plan-point review (three lenses: 6 HIGH, 17 MEDIUM, 8 LOW or NIT) raised twelve specified points. E1 ruled on
them as follows. All are **Specified**.

1. **Stale established facts.**
   - Established facts are stored qualified (`<pack>::<id>`) at write.
   - At read, a fact that no longer resolves is reported in `environment[]` with class `unresolved`, and treated as
     unstated (undetermined). The read is never refused, so adoption reads stay available (D4).
   - `activationsAffected` lists such activations.
2. **Marker (b)** is dropped from I-1. Prompt fragments come only from step enhancements, which carry no conditions in
   I-1, and the prompt read takes no `env`. It becomes reachable when step enhancements carry conditions (D9).
3. **Markers (a) and (c)** are set only when *every* in-force overrider listed is inapplicable or undetermined. An
   unconditioned overrider counts as applicable.
   - Each overrider's outcome is carried, and every hidden link of a chain is marked.
   - The hidden target's own conditions are evaluated and shown too, so a marker never claims "nothing applies
     because …" for a target that would not have applied anyway.
4. **Marker (d)** is computed in the pure marking step: "no path from an applicable or unconditioned root" over the
   walk's edges among the listed entries. The root is each pass's hop-1 scoped artifact, and an inapplicable
   intermediate node blocks.
5. **Facet catalogue scope.**
   - `facets.yaml` is never layer-merged; identity is per declaring pack.
   - A value conflict found in an activation's closure is reported in `environment[]` and in diagnostics, and facts
     naming that value are treated as ambiguous.
   - A read is never refused for it. Registration is refused only where §1.1 says so.
6. ~~The language reservation by the attribute `reserved_by`~~. Superseded by A1: language is an ordinary facet, and nothing is reserved.
7. **A `one` facet in a request.**
   - More than one value is refused with `422 environment_value_cardinality`.
   - Repeated `env` entries for one facet are united, then validated.
   - An empty value list is `400`.
8. **Established-only facts** have class `established`. The supplement, refinement and contradiction classes are for
   request facts.
9. **Wire spellings** follow the lint rule `enum-snake-case`:
   - `basis` is `source_stated`, `current` or `derived` on the wire;
   - `use` is `value_scoping`;
   - the member `class` is `classification`.

   YAML keeps hyphens.
10. **Tags and paging.**
    - The `ETag` digests the resolved `env` (sorted, qualified) and `include`.
    - `environment[]` covers the whole read; `inapplicable[]` covers the whole set.
    - A list cursor does not bind `env`, because the set is identical by D4, so a continuation may re-mark under
      another `env`.
11. **NFR wording** is "no change of meaning; existing members and values are unchanged". New members appear, and the
    tag domain moves.
12. **The `env` grammar.** `facet := [pack "::"] id`, split on the last single `:`. Value ids match a pattern with no
    `:` and no `,`.

**ADR-0070 and the book pack.** No waiver is needed. ADR-0070 decision 1 requires charter-owned, hand-crafted example
packs in the canonical shape, changing with the contract. It does not forbid content that started as Open-Packs
doctrine. The book pack's copies are charter-owned, frozen from open-packs `2ac521f`, labelled as copies, and not kept
in sync. Its README says so.
