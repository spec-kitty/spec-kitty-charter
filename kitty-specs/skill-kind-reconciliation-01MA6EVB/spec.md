# Mission Specification: Skill kind reconciliation (#807)

**Mission Branch**: `kitty/mission-skill-kind-reconciliation-01MA6EVB` (target `mission/skill-kind-reconciliation`)
**Created**: 2026-12-19
**Status**: Draft
**Input**: The Operator's direction of 19 December 2026, relayed by the Cloud Kitty Root Dispatcher: "Establish the broader conceptual distinctions in Wayfinder, then reconcile Charter's glossary and artefact-kind semantics accordingly." The Wayfinder distinctions are the Architect's answers S1 to S3 of the same day (Wayfinder `docs/context/architect-answers-2026-12-19-senses-of-skill.md`, on open-kitty/wayfinder#88).

## Intent Summary

Charter has a `skill` artefact kind but no glossary entry for it (#807). Its wording calls a pack skill "thin", and its contract restricts a wrapper skill to Spec Kitty's command line. The Architect has since decided:

- **S1.** Three semantic concerns: content, governed record and native form. They "may coexist in the same authored artefact". Provenance is orthogonal, and actor competence is outside the classification.
- **S2.** "Charter's skill kind is an invocable entry point. It may contain substantive intellectual material, refer to existing material, or combine both approaches."
- **S3.** "Charter's general contract must not be restricted to Spec Kitty's command line … Distinguish describing an invocation from executing it. Charter does not thereby acquire execution responsibility."

This mission brings Charter's glossary, kind semantics and contract into line with these answers. It introduces no execution framework.

## Grounding (main 64aed44)

*Observed:*

- There is no glossary entry. "Skill" appears only in:
  - "Rules and resources" (`docs/glossary/charter/README.md`);
  - `docs/context/conceptual-model.md:167`;
  - `contracts/charter/schemas/Skill*.yaml`.
- `docs/architecture/logical-model.md:723` reads: "A **pack skill** is a thin, parameterized entry point".
- The wrapper restriction has two homes:
  - the API contract `contracts/charter/schemas/SkillExpansion.yaml`, whose `target` pattern is `^(builtin:.+|cli:spec-kitty( .*)?)$`;
  - the pack file schema `contracts/packs/schemas/skill.schema.json`.
- The domain `SkillExpansion` checks only that the target is not blank. Its Javadoc names the two forms.
- Example packs carry wrapper skills: `service/packs/src/testFixtures/resources/example-packs/{org-base,project}/skills/*.skill.yaml`.
- The restriction originates in Core's ADR `docs/adr/3.x/2026-09-27-1-pack-skills-share-commands-through-charter-packs.md` (Core `a3422883`). #248 imported it unchanged ("core's `skill.schema.yaml` imported as JSON").
  - The stated mechanics belong to the executor: "the `specify_cli` adapter validates them against its command set … `cli:` targets are limited to `spec-kitty` argv".
  - A neighbouring driver is "Trust: a shared prompt runs with the tool's repository permissions".
  - No record says why `cli:` names only `spec-kitty`. *Interpretation:* closed validation and a deferred trust gate, both of which belong to whoever executes.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - A reader learns what a skill is in Charter (Priority: P1)

A pack author or consumer looks up "skill" in Charter's glossary. They find one entry. It says that a skill is an invocable entry point that may carry its substance, refer to it, or both. It tells the kind apart from its native projection, from its provenance and from competence.

**Acceptance Scenarios**:

1. **Given** the glossary, **When** a reader looks for "skill", **Then** there is an entry with that meaning, a status, and a link to Wayfinder's distinction.
2. **Given** "Rules and resources", **When** it lists skill, **Then** it says a skill is used by being invoked, and that it relates to the material it draws on through edges.
3. **Given** the logical model, **When** it describes a pack skill, **Then** it does not call it "thin". It states the S2 latitude, and gives "avoid unnecessary duplication" as authorial guidance, not a validation rule.

### User Story 2 - An author describes an invocation of any instrument (Priority: P1)

A pack author writes a wrapper skill that expands to another program's command line, such as `gh pr view $ARGUMENTS`. The pack registers, reads and round-trips. Charter describes the invocation; it does not execute it or judge whether it can be executed.

**Acceptance Scenarios**:

1. **Given** a wrapper whose expansion names a program other than `spec-kitty`, with its arguments, **When** the pack is registered and read, **Then** it is valid and the target is answered exactly as written.
2. **Given** the example packs' existing wrappers, **When** they are migrated to the new shape, **Then** they keep their meaning: a built-in command of the consuming instrument, or `spec-kitty` with its arguments.
3. **Given** a malformed expansion (neither form, both forms, an instrument beside a program, or a blank name), or the old `target` shape, **When** it is registered, **Then** it is refused, naming `expands_to` and the schema keyword it breaks.
4. **Given** the contract, **When** a consumer reads `expandsTo`, **Then** its description says Charter describes the invocation, and that whether and how it runs, and under what trust gate, is the consumer's.

### Edge Cases

- **Program names.** Names with paths or spaces are settled in the plan as a grammar, not as a list of allowed programs.
- **Consumers of the old shape.** Core vendors the contract. Its alignment follows through the generated client once the service is incorporated, and is referred, not ordered first (C-002).

## Requirements *(mandatory)*

### Functional Requirements

| ID | Requirement | Status |
|----|-------------|--------|
| FR-001 | The Charter glossary has an entry "Skill" stating S2's meaning and S1's distinctions, with status and provenance (the Architect's answers of 19 December 2026, via Wayfinder). | Draft |
| FR-002 | "Rules and resources" and `conceptual-model.md` state that a skill is used by being invoked, without reshaping the families. | Draft |
| FR-003 | `logical-model.md`, and any other wording that makes thinness a rule, are amended to S2. | Draft |
| FR-004 | A wrapper skill's expansion, in the API contract, the pack schema and the domain, is a structured description of an invocation. It is either a built-in command of the consuming instrument, or a named program of any instrument with its arguments. The old prefixed-string shape is replaced outright (Q2). | Draft |
| FR-005 | The contract and domain descriptions state that Charter describes an invocation and does not execute it. | Draft |
| FR-006 | Example packs, contract examples and tests carry the canonical shape. At least one example wrapper targets a program other than `spec-kitty`. | Draft |
| FR-007 | A Charter ADR records the reconciliation: S2 and S3 for the kind, the recovered origin of the restriction, and the chosen grammar with its reasons. | Draft |

### Non-Functional Requirements

| ID | Requirement | Status |
|----|-------------|--------|
| NFR-001 | Contract versioning follows ADR-0022. The change is breaking on the 0.x line and gets a `### Breaking` CHANGELOG entry. | Draft |
| NFR-002 | Pack YAML still round-trips without loss of meaning on Charter's example packs (ADR-0070). | Draft |

### Constraints

| ID | Requirement | Status |
|----|-------------|--------|
| C-001 | No execution framework: Charter gains no execution, no executability validation, no trust gate and no instrument registry. | Draft |
| C-002 | Designed against Charter's own model, with no "Core first" ordering ("Designing during the rewrite"). Core's schema copy and its "no substance of its own" rule are referred to Core's owners through the Root Dispatcher, not changed here. | Draft |
| C-003 | Pack content belongs in `spec-kitty-open-packs`. Any pack change is drafted as an issue in this mission's research directory. | Draft |
| C-004 | Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`, and no model is named. | Draft |

## Success Criteria *(mandatory)*

- **SC-001** A reader can answer "what is a skill in Charter, and may it carry substance?" from the glossary alone.
- **SC-002** A wrapper skill targeting a program other than Spec Kitty round-trips through register, read and write unchanged. The migrated example wrappers keep their meaning.
- **SC-003** No Charter text states that a skill must be thin or must target Spec Kitty.

## Decisions (Operator, 2026-12-19, in the mission session)

- **Q1: `builtin:` means the consuming instrument.** A built-in target names "a command of the instrument that consumes the skill". Where the product matters, the name carries it, as in `spec-kitty.merge`.
- **Instrument (plan point).** A `consumer_command` may name the instrument it is for in an optional `instrument` field ("Approve, add instrument").
- **Q2: a structured target.** `expandsTo.target` stops being a prefixed string and becomes a structured description of the invocation. It is a breaking contract change under ADR-0022 (`### Breaking` CHANGELOG entry). Following "Designing during the rewrite", the old string shape is replaced outright, with no reader for it beside the new one. The shape is set in the plan (D1): `consumer_command` or `program`, with an `arguments` list of opaque items.

## Out of scope

- Core's schema copy and Core's rule (referred).
- Open Packs' glossary entry "skill" and its stale `spec-kitty.<command>` form (referred).
- Projecting skills into harnesses.
- The relationships investigation's findings on `requires` edges, unless routed in.
