# Mission Specification: I-1 applicable environments (staging B)

**Mission Branch**: `kitty/mission-i1-applicable-environments-01M9N4TN` (target `main`)
**Created**: 2026-12-12
**Status**: Draft, for the plan-point review.
**Input**: The Architect's authorisation of I-1 (Wayfinder `claude/confident-sagan-5q30br`,
`dispatch/2026-12-12-architect-authorisation-i1.md` at `2bbe557`), the rulings D1 to D4 (`e661fe3`) and D5 to D10
(`c1767dd`), and the build specification by E1: Charter `claude/e1-applicable-environments` at `24ec4c3`,
`docs/plans/engineering-notes/applicable-environments-e1-2026-12-12/i1-specification.md` (below: **the I-1 spec**).

## Amendment (landing, 2026-12-13)

This record is kept as written at the plan point. Where it differs from what PR #741 delivered, the delivered scope
governs. The lines this amendment supersedes carry a "superseded: see Amendment" mark below.

- **Staging B is superseded by Architect ruling A1, revised 2026-12-12.** The language filter did not stay. A language
  is a facet. `applies_to_languages` / `appliesToLanguages`, `ActivationConfig.languages`, the language filter,
  `languageFiltered` and the language reservation are removed outright, with no deprecation window and no second reader
  (the charter's canonical model). A write that sends `languages` is `422 removed_member`, naming `environment.facts`;
  a stored document that carries it is `422 activation_invalid`. In-force resolution takes no language or environment
  input, and a read only marks.
- **The change is breaking.** It is a breaking 0.x minor of both contracts (`### Breaking` in
  `contracts/charter/changes/2026-12-12-applicable-environments.md` and `contracts/packs/CHANGELOG.md`), not additive.
  NFR-001 is superseded, and NFR-003 holds only for answers that do not involve language.
- **Deferred to later increments.** Markers (a) to (d) and L22 conditional overrides: PR #748. The book-project
  demonstration and its example pack: PR #749. A2 profile selection, which closes #712: PR #747. The profile
  `specialization-context` `languages` and `frameworks` stay until then.
- **Delivered here.** Facets (`facets.yaml`); `applicability` on six kinds; `considerations` and the three-state
  `explicit_allowances`; `environment.facts`; `env` and `include=considerations` on the effective reads, with marks and
  the `inapplicable` index; tag domain v5; the `built-in` and `org-base` example content; the demonstration
  `scripts/usability/applicable-environments-demo.sh`.

## Authority

The I-1 spec is the **source of record** for every rule. Each rule carries a status:

- **Approved**: the Architect's ruling. A change goes to the Architect.
- **Specified**: E1's delegated decision. A change goes to E1.
- **Release compromise**: valid for I-1 only, with a tracked successor (#712).

This page restates the rules as requirements. Where the two differ, the I-1 spec wins, and this page is corrected.

## Intent Summary

Guidance must be able to say in which environments it pertains, and to carry actor-interpretable considerations. The
answers must also keep adoption apart from operational applicability:

- **Adoption** is the established Charter: in-force resolution, unchanged.
- **Operational applicability** is whether an adopted item pertains to *this* activity under *these* facts.

Applicability is a pure marking step after adoption. It marks each conditioned item `applicable`, `inapplicable` or
`undetermined`, and it never changes the in-force set or its `ETag` (D4).

Staging B keeps today's language filter (`applies_to_languages`, inside adoption) unchanged, as a documented release
compromise with a convergence item (#712). The new `applicability` carries the new, pack-declared facets.
*Superseded: see Amendment.* Language converged onto facets in this PR.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - One activation, changing activities (Priority: P1)

A book project adopts one Charter. Its actors analyse COBOL, implement Java, draft chapters and revise them. Each asks
Charter what pertains to the activity at hand, stating `env=activity:<value>`, without ever writing the activation.

**Why this priority**: it is the Architect's demonstration (authorisation §6, D4) and the evidence of independent
utility.

**Independent Test**: the read script and the `@contract` journey scenario over the example book-project pack (I-1 spec
§5, reads 1 to 7).

**Acceptance Scenarios**:

1. **Given** the activation of I-1 spec §5, **When** I read with `env=activity:analysis`, then `implementation`, then
   `drafting`, then `revision`, then with no `env`, **Then** the in-force set (ids, states, reasons) and the
   activation's revision are identical across the reads.
2. **Given** the same reads, **Then** each conditioned item is marked `applicable`, `inapplicable` or `undetermined`, as
   its conditions and the stated facts require.
3. **Given** no `env`, **Then** every activity-conditioned item is `undetermined`, and its `open` entry lists the
   declared activities (D3).
4. **Given** the Java-only styleguide (`applies_to_languages: [java]`) and a Python-only item, **Then** the language
   filter behaves exactly as today across all reads, and the output names this as the staging-B exception (#712).
   *Superseded: see Amendment.* Language is a facet: the two items carry `applicability` conditions on a language
   facet and are marked like any other, and no filter exists.

### User Story 2 - Useful information, alternatives and discretion (Priority: P1)

An actor gets the intellectual material to weigh a practice, and keeps the discretion to choose.

**Acceptance Scenarios**:

1. **Given** read 3 (`drafting`), **Then** `DIRECTIVE_047` is applicable, and its forces, disadvantages, mitigations and
   qualifications are served when `include=considerations` is asked.
2. **Given** read 2 (`implementation`), **Then** `easy-to-change` serves its `alternatives`.
3. **Given** `BOOK_FIXTURE_NO_ALLOWANCE`, a charter test fixture, **Then** its allowances read `none_declared` with
   the author's note; **given** `DIRECTIVE_050`, which as Open-Packs publishes it (main `7bb23fb`) says nothing of
   allowances, they read `unspecified`. A directive with specified allowances shows them, and none of the three
   suggests that no exception can be authorised (D10). *Amended 2026-12-13: 050 was `none_declared` in the staged
   copies; the merged Open-Packs artefact declares none.*
4. **Given** an inapplicable binding item, **Then** it is shown as inapplicable with its `enforcement` and allowances,
   never as exempt (D1).

### User Story 3 - Facts that refine or contradict (Priority: P2)

Established facts (on the activation) and operational facts (in the request) are combined (D2).

**Acceptance Scenarios**:

1. **Given** the established `medium: [human-facing-text, source-code]`, **When** I state `env=medium:human-facing-text`,
   **Then** the fact is echoed as `refinement`, and evaluation uses it.
2. **When** I state a contradicting `medium` value, **Then** both values are reported, the fact's class is
   `contradiction`, and every condition on `medium` is `undetermined` (reason `contradicted`). No intent is stated.
3. **When** I state an unknown facet, an unknown value, or a bare name that two facets share, **Then** the read is refused
   `422` with `environment_facet_unknown`, `environment_value_unknown` or `environment_facet_ambiguous` (naming the
   candidates).

### User Story 4 - Why nothing applies (Priority: P2)

The accepted override limitation (authorisation §4) is made intelligible.

**Acceptance Scenarios**:

1. **Given** an overrider conditioned on `activity: implementation` that hides a general styleguide, **When** I read
   with `env=activity:analysis`, **Then** the overrider is `inapplicable`, and the hidden styleguide carries marker (a),
   so an actor sees why no styleguide applies.
2. Markers (b), (c) and (d) appear in the cases of I-1 spec §3.

### User Story 5 - Authors and validation (Priority: P2)

A pack author declares facets, extends another pack's facet, writes conditions and considerations. `pack-doctor`
gives the same verdicts as the service, offline.

**Acceptance Scenarios**:

1. Every code of I-1 spec §4 is produced by registration (or an activation write or read, for the `environment_*`
   codes) and by `pack-doctor`, with the same code.
2. A bare facet name of another pack is refused `pack_reference_unqualified`; a qualified name to a pack outside the
   closure is refused `pack_reference_pack_missing`.

### Edge Cases

- An item without conditions carries no mark and is applicable.
- `any_of` and `none_of` on a `many` facet test intersection.
- An overlap of `any_of` and `none_of`, or an empty list, is unsatisfiable and refused at registration.
- A `language` condition is refused under staging B. *Superseded: see Amendment.* A language condition is an ordinary
  condition on a language facet.
- A condition on a `value-scoping` facet is refused.
- An extension that removes values, or changes the cardinality or the use, is refused.

## Requirements *(mandatory)*

### Functional Requirements

Each points to the I-1 spec section that holds the rule and its status.

- **FR-001** Packs declare facets in a root `facets.yaml` (I-1 spec §1.1).
- **FR-002** A facet's identity is `<pack>::<id>`. Extension within the `depends_on` closure only adds values. Value
  ids are unique per facet across the closure; two unrelated packs adding one id conflict (§1.1).
- **FR-003** Facet references follow Charter's existing reference rule in pack content. Request and established facts
  may use a unique bare name (§1.2).
- **FR-004** `applicability` (a conjunction of `{facet, any_of|none_of}`) on tactic, directive and styleguide, with the
  refusals of §1.3 and §4.
- **FR-005** `considerations` with nine optional sections and the entry shape of §1.4, on the same three kinds.
- **FR-006** `explicit_allowances` in three states: omitted, `{none_declared: {note?, ref?}}`, or a list (§1.5). The
  round trip keeps "omitted" and `none_declared` apart.
- **FR-007** The activation gains an optional `environment: {facts: {...}}` for the new facets; `languages` is unchanged
  (§2). *Superseded: see Amendment.* `languages` is removed.
- **FR-008** `env=<facet>:<value>[,<value>]`, repeatable, on the effective list, the effective item and the action
  context. Each request fact is classified as supplement, refinement or contradiction. A contradicted facet counts as
  undetermined (§2).
- **FR-009** In-force resolution never reads the environment. A pure step marks conditioned in-force items with the wire
  shape of §3, and the answer adds `environment` and an `inapplicable` index (§3).
- **FR-010** `enforcement` is passed through on directive items. `considerations` and `explicit_allowances` are served on
  the artifact read, and on effective and context items when `include=considerations` is asked (§3).
- **FR-011** Markers (a) to (d) (§3).
- **FR-012** Edge `when` and `reason` on context items reached through an edge (§3).
- **FR-013** The `ETag` and the list cursor digest the request environment (§3).
- **FR-014** The validation codes of §4, the same in the service and in `pack-doctor`.
- **FR-015** Example packs: a facet pack and the book-project pack (§5).
- **FR-016** A read script with readable output, and an `@contract` journey scenario (§5).

### Non-Functional Requirements

- **NFR-001** The contract change is additive only. The breaking-change check reports no break (I1-4). *Superseded: see
  Amendment.* The change is a breaking 0.x minor.
- **NFR-002** The marking step lives in the domain: pure, with no Spring, I/O or clock (ArchUnit).
- **NFR-003** No change to any existing answer when no new field is used (staging B). *Superseded in part: see Amendment.*
  The language filter and `languageFiltered` are gone.
- **NFR-004** Charter's code names no facet and no value (D5).
- **NFR-005** `verifyAll` is green on Java 25, with strict dependency verification. No PIT runs in this Mission.

### Key Entities

- **Facet**: a pack-declared dimension of the environment (id, title, description, use, cardinality, values).
- **Condition**: `{facet, any_of|none_of}` on an artifact.
- **Fact**: a facet with stated values, an origin (established or request) and a class.
- **Applicability mark**: `{outcome, failed, open}` on a conditioned in-force item.
- **Considerations**: actor-interpretable statements in nine optional sections.

## Success Criteria *(mandatory)*

- **SC-001 (I1-1)** A property test shows that, for any activation and any two sets of request facts, the in-force set
  and the activation revision are identical.
- **SC-002 (I1-2)** The whole-pack round trip covers every new shape, including both allowance states and an extension.
- **SC-003 (I1-3)** `pack-doctor` reports every new code offline, matching the service.
- **SC-004 (I1-4)** The contract's breaking-change check reports no break.
- **SC-005** Each claim of I-1 spec §5 is shown by the read script and pinned by the journey scenario.
- **SC-006** The acceptance criteria listed in I-1 spec §6 pass.
