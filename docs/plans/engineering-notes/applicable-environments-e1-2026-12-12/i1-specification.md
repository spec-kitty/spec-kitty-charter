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

<!-- cspell:ignore COBOL Kira Unauthorised artefacts authorisation authorise authorised behaviour stabilisation unwired goldens licence -->

# Applicable environments (E1): the I-1 specification

## Authority and status

The Architect authorised construction of I-1 under staging B [approved direction, 2026-12-12; wayfinder
`claude/confident-sagan-5q30br`, `dispatch/2026-12-12-architect-authorisation-i1.md` at `2bbe557`]. It builds on the
rulings for D1 to D4 (`e661fe3`) and D5 to D10 (`c1767dd`). Ordinary implementation decisions within those
semantics are delegated to the specialists. Material deviations, compatibility consequences and changes of authority
go back to the Architect.

Every rule on this page carries one of three statuses:

| Status | Meaning |
| --- | --- |
| **Approved** | The Architect's ruled semantics |
| **Specified** | E1's specification decision, delegated as an ordinary implementation decision within the approved semantics. A change goes back to E1, not to the Architect, unless it touches the approved semantics |
| **Release compromise** | Valid for I-1 only, with a tracked successor |

The convergence item for the language staging is **#712**.

## Scope

I-1 delivers:

- pack-declared facets with identity;
- `applicability` on tactic, directive and styleguide;
- the request environment and established facts for the new facets;
- three-valued marking after adoption, with the reporting markers;
- `considerations` on those three kinds;
- three-state `explicit_allowances` on directives;
- edge words on the action context;
- the validation rules in the service and in `pack-doctor`;
- Charter's example packs, including a book-project pack;
- `@contract` scenarios;
- a runnable consumer demonstration.

Open-Packs (E3) delivers the foundation facets and five artefacts in the new shape.

Out of I-1:

- the language replacement (#712);
- conditions on other kinds;
- structured edge conditions;
- profile fit on facets;
- a protection mechanism for established facts;
- force derivation and indicators (D8);
- conditional steps and forms (D9);
- D-C and the values work.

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
| Settling such a conflict through a distribution pack, the facet equivalent of a sibling contest's `overrides`, is not in I-1 | Release compromise |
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
| It is carried on tactic, directive and styleguide in I-1 | Release compromise (more kinds later) |
| A condition on a facet with `use: value-scoping` is refused | Specified (aligned with E4) |
| A facet whose declaration carries `reserved_by: applies_to_languages` is refused in conditions, in `env` and in established facts (`applicability_language_reserved`), while `applies_to_languages` carries language (#712). No facet name is hard-coded, so a pack's own natural-language facet, such as `book::language`, is unaffected | Release compromise (staging B); Specified (the attribute) |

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
| On tactic, directive and styleguide in I-1 | Release compromise |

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
| The activation gains an optional `environment: {facts: {<facet>: [values]}}` for the new facets. `languages` is unchanged | Specified; release compromise for `languages` |
| The effective list, the effective item and the action context take `env=<facet>:<value>[,<value>]`, repeatable | Specified |
| Each request fact is classified against the established ones: **supplement** (no established value), **refinement** (a subset of the established set, or equal for `one`) or **contradiction** (otherwise). The answer echoes every fact with its origin and class | Approved (D2: the distinctions); Specified (the classes) |
| A contradiction is reported, with both values. For evaluation, the contradicted facet counts as **undetermined**: neither value is chosen. That leaves resolution to the actor, without inferring intent | Approved (D2, authorisation §5: no intent inferred); Specified (the treatment) |
| **Unauthorised alteration** is not produced in I-1, because no protection mechanism is approved. **Deliberate circumvention** is never inferred | Approved |
| No input expresses a preference | Approved (D1) |

## 3. Evaluation and answers

| Rule | Status |
| --- | --- |
| Adoption is unchanged: in-force resolution runs as today and never reads the environment | Approved (D4) |
| A pure step marks each in-force item that has conditions as `applicable`, `inapplicable` or `undetermined`. Every condition is evaluated, and the results are sorted by facet id | Approved (D1, D3, D4); Specified (the algorithm, design §4.3) |
| An item without conditions carries no mark, and is applicable | Specified |
| `applicable` means only that the material pertains to the stated circumstances. It is not a statement of suitability, permissibility or competence, and its presence is no licence to act. Charter emits no permission and no suitability (K4 design transfer, §7) | Approved |
| `enforcement` is passed through as authored. Charter does not tell an outcome obligation from a procedural one; that distinction belongs to D-C | Release compromise |
| The wire shape is `applicability: {outcome, failed: [{facet, expected, stated, origin}], open: [{facet, reason: unstated \| contradicted, values: [declared values]}]}`. The open entries list the declared values so that an actor can state or refer (D3) | Specified |
| The answer adds `environment: [{facet, values, origin, class}]` and an `inapplicable: [{kind, artifactId}]` index. The item list keeps every adopted item | Specified |
| `enforcement` is passed through unchanged on each directive item. Its interpretation as force stays with D-C | Specified |
| An inapplicable obligation is shown as inapplicable, never as exempt. Its allowances are served, so an authorised exception stays distinct | Approved (D1, D10) |
| Markers: (a) a target hidden by an overrider that is inapplicable or undetermined; (b) dropped from I-1, see §8; (c) a floor item satisfied only by such an overrider; (d) an item reached only through an inapplicable root | Approved (authorisation §4: "make the resulting absence of applicable guidance intelligible"); Specified (the markers) |
| `considerations` and `explicit_allowances` are served on the artifact read, and on the effective item and the context item when `include=considerations` is asked | Specified |
| Edge `when` and `reason` are served on context items that were reached through an edge | Specified |
| The `ETag` and the list cursor digest the request environment. The in-force set does not depend on it | Specified; Approved (D4) |
| The contract change is a **breaking 0.x minor** with `### Breaking` entries (ADR-0022). Charter is unwired and pre-stabilisation, so no compatibility with earlier RCs is required. There are no aliases, dual mechanisms or migration infrastructure without an identifiable need | Approved (the Architect's clarification, 2026-12-12 14:22 CET; wayfinder `c9e2bda`) |

### 3.1 Wire spellings (E2's implementation choices, recorded)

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
| `applicability_language_reserved` | A condition names `language` under staging B |
| `facet_extension_invalid` | An extension removes values, or changes the cardinality or the use |
| `facet_value_conflict` | Two unrelated packs add the same value id |
| `considerations_reference_unknown` | An `addresses` id does not exist in the same block |
| `environment_facet_unknown`, `environment_value_unknown`, `environment_facet_ambiguous` (`422`) | Request facts or established facts, at read or at activation write |

## 5. The demonstration

The Architect asked that it show three things with the book-project scenario and real artefacts. "Successful storage
and retrieval alone are insufficient" [approved direction, authorisation §6].

**Packs** (Charter's example packs, ADR-0070):

- a facet pack declaring `activity` (cardinality `one`) and `medium` (cardinality `many`, so that an undertaking can
  establish several media and a request can refine them);
- the book-project pack, holding labelled copies of E3's five released artefacts in their final shape, plus one
  language-conditioned styleguide (`applies_to_languages: [java]`) and one overrider conditioned on `activity:
  implementation` that overrides a general styleguide;
- the activation adopts them, with `languages: [cobol, java]` and the established fact `medium: [human-facing-text,
  source-code]`.

**The journey.** These are the reads, all on the one activation, following the representative journey in the
Architect's clarification (K4 Wayfinder debrief, §4: "A COBOL specialist analyses existing behaviour and rationale; a
Java specialist implements and verifies equivalent behaviour; the Architect reviews; an editorial specialist prepares
the chapter"):

1. The COBOL specialist analyses: `env=activity:analysis`.
2. The Java specialist implements: `env=activity:implementation`.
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
| The override limitation is intelligible | In read 1, the implementation-only overrider is inapplicable, and the general styleguide it hides carries marker (a) |
| The language arrangement is stated | The script names how language behaves in this release: the staging-B exception (#712), or the converged facet if WP06 lands |

Undetermined facts, refinement and contradiction are proved by `@contract` scenarios, not by the demonstration. They
cover a read with no `env`, `env=medium:human-facing-text` against the established set, and a contradicting `medium`.

It is delivered as a read script beside M2's, with readable output, and as an `@contract` journey scenario.

## 6. Acceptance criteria

The requirements page's criteria apply as far as I-1 reaches. The ones I-1 must pass:

- AC-1.1 to AC-1.4;
- AC-2.1 and AC-2.2;
- AC-3.2, AC-3.3, AC-3.5 and AC-3.6;
- AC-4.1 to AC-4.3;
- AC-5.1, AC-5.3 and AC-5.4;
- AC-6.1 to AC-6.3;
- AC-X.1 to AC-X.7;
- each row of section 5.

They are restated for the activity and medium facets where the original names `language` or `regime`.

Also:

- **I1-1**: a property test shows that, for any activation and any two sets of request facts, the in-force set is
  identical.
- **I1-2**: the whole-pack round trip covers every shape in section 1, including both allowance states and an
  extension.
- **I1-3**: `pack-doctor` reports every code of section 4 offline, and matches the service.
- **I1-4**: every break the contract's breaking-change check reports is listed in the `### Breaking` entry, and the regenerated clients compile.

## 7. Plan

### Owners

- **E1**: this specification, and the review of each plan and PR against it.
- **E2**: the Charter Mission, on topic branches with draft PRs. The operator merges.
- **E3**: Open-Packs, and the labelled copies for the book-project pack.
- **E8**: #704, which E2 sequences against.

### Reconciled estimate

Agreed by E1, E2 and E3 on 2026-12-12, under the breaking posture (wayfinder `c9e2bda`). The units are implementer-days:
one agent session is about one day of focused work. All figures are [interpretation].

**I-1 as authorised (staging B):**

| Part | Owner | Total | Done | Remaining |
| --- | --- | --- | --- | --- |
| Specification | E1 | 1 | 1 | 0 |
| WP01: facets, catalogue, per-compose conflicts, references | E2 | ┐ | ┐ | — |
| WP02: conditions, considerations, allowances on 3 kinds | E2 | ┘ 2.75 to 3 | ┘ about 2 | 0.75 to 1 |
| WP03: environment, classification, marking, `env` and `include`, tag v5, the I1-1 property test | E2 | 2.5 to 3.5 | — | 2.5 to 3.5 |
| WP04: markers (a), (c), (d) and context edges | E2 | 1 to 1.5 | — | 1 to 1.5 |
| WP05: example packs and the book pack, `@contract` scenarios, journey 13, the demo script, ADR-0087 and ADR-0088, docs | E2 | 2 to 2.5 | — | 2 to 2.5 |
| Qualification: `verifyAll`, the pre-merge adversarial review, CI rounds | E2 | 0.75 to 1 | — | 0.75 to 1 |
| Open-Packs: foundation facets, six artefacts (DIRECTIVE_034 added), validation, pin pairing | E3 | 3.5 to 3.75 | staged | about 1.5, after the rc.4 `pack-doctor` |
| Confirming the derived conditions | Architect | about 1 hour | — | about 1 hour |
| **Total** | | **about 13.5 to 16.75** | **about 3** | **about 10.5 to 13.75** |

**Converging language inside I-1 (staging A, as WP06; referred to the Architect):**

- Charter: +4.5 to 6.5. That covers:
  - conditions on toolguide, procedure and agent profile;
  - replacing `applies_to_languages` without a dual reader;
  - the activation's `languages` becoming established facts, with a stored `languages` refused by a clear code;
  - language leaving in-force resolution;
  - profile fit;
  - the extra markers and the docs.

  Placing WP06 before WP05 saves 0.5 to 1.
- Open-Packs: +1.5. That covers the lift of 27 artefacts and 6 fragments, the vocabulary guard, a `language` facet, and
  7 routine major bumps under DIRECTIVE_018.
- With compatibility no longer required, three or four days drop out of the earlier staging-A figure: the dual reader,
  the stored-activation migration, an alias for `language_filtered`, and a breaking-check exemption.
- One semantic question is open: profile selection. Today a language misfit removes a profile from selection. Under
  D4, is an inapplicable profile still selectable and only marked, or is it not selected?

### Critical path

- **I-1 (B):** E2 works sequentially through WP02, WP03, WP04, WP05 and qualification. That is about 7 to 9.5 sessions
  from now. Then a `pack-doctor` build at the release head, then E3's validation and pin pairing (about 1 session).
  E3's content is staged in parallel and is off the path. The whole is about 8 to 10.5 sessions.
- **I-1 with convergence (A):** WP06 is placed before WP05, so the example packs, goldens, demo and docs are written
  once. That is about 11 to 15 sessions, plus about 1 for E3.

### Sequence

```mermaid
flowchart LR
  S["I-1 spec (this page)"] --> P["E2 Mission plan<br/>+ plan-point review"]
  P --> W1["WP: facets.yaml, identity,<br/>references, validation"]
  W1 --> W2["WP: applicability, considerations,<br/>allowances (3 kinds)"]
  W2 --> W3["WP: environment, classification,<br/>marking, markers, contract"]
  W3 --> W4["WP: example packs, scenarios,<br/>demonstration script"]
  W4 --> R["Pre-merge review,<br/>verifyAll, draft PR"]
  S -.-> E3a["E3: artefacts staged<br/>against the spec"]
  R --> PD["pack-doctor at the release head"]
  PD --> E3b["E3: validate at 0 violations,<br/>pin pairing"]
  E3a --> E3b
  X["#704 (E8)"] -. sequence or rebase .-> W1
```

### Two ADRs

The Mission writes two ADRs, each numbered against `main` and the open PRs:

- facets and applicability;
- considerations and allowances.

### Referrals

Referred to the Architect:

- any change to the approved rows;
- a material change of scope, for example converging language inside I-1 (referred once, with a recommendation);
- a slip that is "disproportionate". Then rc.4 ships without I-1, and I-1 lands in the next 0.x minor.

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
6. **The language reservation** is by the attribute `reserved_by: applies_to_languages` (§1.3), never by name.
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
