# Implementation Plan: Skill kind reconciliation (#807)

**Branch**: `kitty/mission-skill-kind-reconciliation-01MA6EVB` → `mission/skill-kind-reconciliation` | **Date**: 2026-12-19 | **Spec**: [spec.md](./spec.md)
**Input**: Mission specification from `kitty-specs/skill-kind-reconciliation-01MA6EVB/spec.md`

## Summary

Give "skill" a glossary entry. Bring the kind's wording into line with the Architect's S2: an invocable entry point that may carry substance, refer to it, or both. Replace the wrapper's prefixed-string `target` with a structured description of an invocation (Operator Q2). It names either a built-in command of the consuming instrument (Q1) or any program with its fixed arguments. Charter describes the invocation; it does not execute it, and it does not judge whether it can be executed (S3, C-001). The contract change is breaking on the 0.x line (ADR-0022).

## Technical Context

**Language/Version**: Java 25 (service), YAML/JSON Schema (contracts), Markdown (docs)
**Primary Dependencies**: the existing `packs` and `artifacts-edge` modules; the generated API model (`ai.speckitty.charter.api.model.SkillExpansion`)
**Storage**: pack files (`skills/<id>.skill.yaml`), round-tripped (ADR-0070)
**Testing**: the module unit tests named below; contract scenarios (`contracts/charter/scenarios/skills.feature`); the schema and corpus tests. No PIT (ADR-0062).
**Project Type**: single (multi-module Gradle)
**Scale/Scope**:
- 2 schemas: `SkillExpansion.yaml` and `skill.schema.json`;
- about 6 main classes;
- about 9 test classes;
- 2 example packs;
- 1 contract example and 4 wrapper scenarios in 2 files (`skills.feature`, `artifacts.feature`);
- 3 docs and 1 ADR.

## Design

### D1. The new shape (revised after the plan-point review)

Pack file (`skills/<id>.skill.yaml`). Exactly one of `consumer_command` or `program`, and an optional `arguments` list:

```yaml
# a command of the instrument that consumes the skill (Operator Q1)
expands_to:
  consumer_command: merge
  instrument: spec-kitty          # optional: the instrument the command is for
  arguments: [--strategy, squash, $ARGUMENTS]

# any program (S3)
expands_to:
  program: gh
  arguments: [pr, view, "{pr}"]
```

The API contract (`SkillExpansion`) has `consumerCommand` (string), `instrument` (string, optional, allowed only beside `consumerCommand`), `program` (string) and `arguments` (array of strings, optional). It uses the repository's one workable exactly-one-of form: the properties are declared on the closed holder, and each `oneOf` branch is a bare `required`. The precedent is `ToolguideRegistration.yaml:26`, which the closure checker accepts and the generated clients strip. The service enforces exactly-one itself, as `ToolguideRegistration` does. `target` and `args` are removed.

Validation is structural only:
- exactly one form;
- the chosen name is not blank;
- `instrument`, when written, is not blank, and appears only with `consumer_command`. Charter keeps no list of instruments;
- argument items are strings.

There is no rule about whitespace, paths, programs or placeholders.

*Reasons, with the review findings they answer:*
- **One list, opaque items.** In the first plan a fixed argv list sat beside a free string tail (`args`). Consumers would have had to split that tail with a grammar Charter never stated. Each item of `arguments` is now one opaque, possibly templated token. The contract says that substituting placeholders and executing the invocation belong to the consumer. It names no placeholder syntax: `{param}` and `$ARGUMENTS` are a consumer's conventions, not Charter's. This answers the contract lens's M3 and the opposed lens's F1 and F2.
- **`consumer_command`, not `builtin`.** In Charter, `builtin` already names a closed list of guards that the client implements (`guard.schema.json`; ADR-0054), and "built-in" is a pack tier. Q1's meaning is "a command of the consuming instrument", so the field is named for it. Where the product matters, the name carries it (`spec-kitty.merge`), and the ADR records that this is a naming convention, not a contract. The opposed lens's F3 asked whether the instrument should be named explicitly in the data. **The Operator decided** at the plan point (2026-12-19) to add an optional `instrument` beside `consumer_command`. When it is written, the description no longer depends on its reader. When it is left out, the command is the consuming instrument's own, as in Q1. This answers the contract lens's L7 and the opposed lens's F3.
- **`program`/`arguments`, not `command`.** Elsewhere `command` is a single string (`MissionSubstep.yaml:25`, `mission-type.schema.json:110`, `AgentProfileSelfReviewStep.yaml:16`). This answers the contract lens's M2.
- **No whitespace rule.** It would judge executability, which C-001 rules out. This answers the contract lens's L6 and the opposed lens's F6.

### D2. Describing, not executing

The `SkillExpansion` description in the contract, the domain Javadoc and the glossary say:

> Charter describes the invocation a wrapper skill stands for. Tokenising, substituting placeholders, executing, choosing the executing instrument and any trust gate are the consumer's. Declared `side_effects` are the author's statement; Charter does not verify them against the invocation.

ADR-0054 is the precedent: "the charter declares it and the client runs it".

### D3. Glossary and kind wording

- **New entry "Skill"** in `docs/glossary/charter/README.md`. It says what a skill is in Charter and what it is not, and links to Wayfinder's glossary row for the three concerns (content, governed record, native form) instead of defining native projection, provenance or competence itself (opposed F4). It also separates the skill's `consumer_command` from a guard's `builtin:` (contract L7).
  - An invocable entry point: triggers, parameters, invocation, side effects.
  - In the `prompt` form it carries a body. In the `wrapper` form it describes an invocation.
  - It may carry substantive material, refer to existing material through edges (`requires`, `suggests`, `enhances`), or both. Avoid unnecessary duplication; that is authorial guidance, not a rule.
  - It is told apart from:
    - its native projection (a harness's `SKILL.md`, a consumer's derived representation);
    - its provenance (orthogonal);
    - an actor's competence (outside).
  - Provenance: the Architect's answers of 19 December 2026 (Wayfinder link, pinned once #88 lands).
- **"Rules and resources" and `conceptual-model.md:167`** gain one sentence: a skill is used by being invoked.
- **`logical-model.md:723`.** "thin, parameterized entry point" becomes "parameterized, invocable entry point". The S2 latitude is added.
- **`descriptors.md:372-382`.** It already says "shared, parameterized entry point". Its `expands_to` line changes to the new shape. Its rendering line ("Rendered as `<skill_namespace>-<id>/SKILL.md`") is reworded as a consumer's projection, not Charter's.

### D4. ADR

The next free number, chosen when written, against `main` and the open PRs. It records:
- S2 and S3 for the kind;
- the recovered origin of the restriction (Core ADR `3.x/2026-09-27-1`, #248);
- that `tools` values (such as `Bash`) are a consumer's names and out of scope here (opposed F2);
- D1 and D2, and the alternatives:
  - a widened string;
  - a structured `{instrument, argv}`;
  - keeping `builtin:` as Spec Kitty's;
  - an opaque prose or URI description of the invocation, the reading most faithful to S3, which was rejected because the Operator chose a structured target (Q2) (opposed F7).

### D5. Versioning and referrals

- A charter contract fragment `contracts/charter/changes/2026-12-19-skill-expansion-structured.md` under `### Breaking`. It says what a consumer changes: read `consumerCommand` (with `instrument` when given) or `program`, with `arguments`, in place of `target` and `args`.
- The packs contract has no fragments mechanism: a `### Breaking` subsection is added under `## 0.1.0-SNAPSHOT` in `contracts/packs/CHANGELOG.md`, since rc.3 has shipped (contract L8).
- Core vendors the contract; it aligns later through the generated client (C-002).
- Open Packs has no wrapper skills today (all five are `prompt`, observed at `89c5503`), so it has no pack migration. A draft issue for Open Packs' glossary entry "skill" goes in `research/` (C-003).

## Charter Check

| Gate | Status |
|---|---|
| Charter's model is canonical; replace the old shape outright | Pass: `target` is removed, with no reader beside the new shape |
| Contract versioning (ADR-0022) | Pass: `### Breaking` fragment |
| Pack YAML round-trips (ADR-0070) | Covered by IC-02 tests on both example packs |
| Adversarial review at the plan point and before merge, then operator approval | Plan review below; pre-merge review in the closeout |
| No PIT in mission work | Respected |
| Purpose before proxy (DIRECTIVE_056) | No checklist or attestation added; the guarantee is the round-trip and the contract scenarios |

## Project Structure

### Documentation (this mission)

`spec.md`, `plan.md`, `research/` (the recovered rationale and the Open Packs draft issue) and `tasks/`.

### Source Code (repository root)

```text
contracts/charter/schemas/SkillExpansion.yaml, Skill.yaml (description)
contracts/charter/examples/Artifact.skill-wrapper.yaml
contracts/charter/scenarios/skills.feature, artifacts.feature
contracts/charter/changes/2026-12-19-skill-expansion-structured.md
contracts/packs/schemas/skill.schema.json, contracts/packs/CHANGELOG.md
service/packs/.../domain/SkillExpansion.java, Skill.java
service/packs/.../infra/storage/SkillDso.java, SkillYaml.java, SkillBinding.java
service/packs/.../infra/api/ArtifactJson.java
service/artifacts-edge/.../application/SkillView.java, infra/api/SkillBodies.java, infra/packs/PacksSkills.java
service/packs/src/testFixtures/resources/example-packs/{org-base,project}/skills/*.skill.yaml
tests: SkillTest, SkillYamlTest, GlossaryAndSkillSchemaTest, GlossaryAndSkillCorpusTest, WholePackStoreTest, GeneratedPackTree, SkillsControllerTest, SkillBodiesTest, PacksSkillsTest
contracts/packs/schemas/skill.schema.json description ("A thin, parameterised …", "Imported unchanged in meaning from core")
docs/architecture/pack-schemas/skill.md (generated; "a thin skill"), docs/architecture/descriptor-schemas.md:127 and its diagram
site/.contextive/definitions.yaml (if generated from the glossary)
contracts/src/test/java/.../lint/XSourceCitationsTest.java (new x-source symbols)
Javadoc in SkillView.java and Skill.java; SkillBodies.java:130 (generated constructor)
docs/glossary/charter/README.md, docs/context/conceptual-model.md, docs/architecture/logical-model.md, docs/architecture/descriptors.md (+ the descriptor diagram), docs/adr/00NN-*.md
```

## Complexity Tracking

None.

## Implementation Concern Map

### IC-01 — Meaning: glossary, kind wording, ADR

- **Purpose**: say what a skill is in Charter, per S1 to S3.
- **Relevant requirements**: FR-001, FR-002, FR-003, FR-007.
- **Affected surfaces**: the glossary, `conceptual-model.md`, `logical-model.md`, `descriptors.md` with its diagram, the new ADR.
- **Sequencing/depends-on**: none. The ADR's design section follows IC-02's final shape.
- **Risks**: the Wayfinder link should be pinned only once #88 has landed; until then, link the PR.

### IC-02 — Shape: structured expansion through contract, schema, domain and storage

- **Purpose**: replace `target` and `args` with `consumer_command` or `program`, plus `arguments`, everywhere it is read, written or answered.
- **Relevant requirements**: FR-004, FR-005, FR-006, NFR-001, NFR-002.
- **Affected surfaces**: the schemas, the generated model, the domain, the DSO and YAML, the JSON mixin, the edge views, the example packs, the contract example and scenarios, the fragments, the tests.
- **Sequencing/depends-on**: none.
- **Risks**:
  - The generated API model changes name or shape. Check `ArtifactJson`'s mixin, the omit-absent behaviour and the constructor at `SkillBodies.java:130`.
  - A refusal of neither or both forms reads "`/expands_to` breaks schema keyword 'oneOf'" (`Wording.java:127`). That names the field and the rule, so AS-3 was reworded to match and no Wording row is added: a row would cost more than it adds (contract L5).
  - **Premortem** (opposed F5):
    - Core's vendored schema and client still read `target`. A Core follow-up (through the Root Dispatcher) is filed with this change. Under C-002 it is not a prerequisite.
    - `side_effects: []` beside an arbitrary `program` invites misplaced trust. D2's wording says Charter does not verify side effects.
    - A consumer may read an unqualified `consumer_command` as its own namesake. Authors can now name the instrument (`instrument`); the example packs do so.
  - The round-trip of an argv list must keep its order.
  - Run the whole-pack round-trip gate on the example packs.

## Coordination notes

- **Relationships investigation** (routed through the Root Dispatcher, 2026-12-19). A skill → procedure `requires` takes the pair's one structural slot (ADR-0027 D1). Its proposed R3 option (2) is not yet ruled. Until it is, this mission authors or documents S2's "refer to existing material" only as skill → procedure `requires`. It adds no reverse edge and no procedure → skill `requires`, in examples, docs or the ADR. The glossary entry names edges generically and does not describe reverse edges.
- **Core.** The referral on Core's "no substance of its own" rule is filed as open-kitty/spec-kitty#8359. A Core follow-up on the wrapper shape goes through the Root Dispatcher once this plan is decided.

## Plan-point adversarial review

**Arrangement.** Two in-session subagents read the plan, spec and code at `7885520`, read-only. Two lenses:
- `architect-alphonso`: the contract, generators and touchpoints;
- `reviewer-renata`: opposed, on S2 and S3, C-001 and a premortem.

They were chosen in proportion: a breaking contract change, with modest code. The runner checked their key claims first-hand: `SkillExpansion.yaml:15-17`, `MissionSubstep.yaml:25`, `ToolguideRegistration.yaml` `oneOf`, `skill.schema.json:5`, `pack-schemas/skill.md:16`, `GuardImplementation.java` `builtin:` and `contracts/packs/CHANGELOG.md`.

**Limits.** The reviewers are delegates of the runner and share its model family. Nothing was built or run.

| Finding | Severity | Handling |
|---|---|---|
| Opposed F1: half argv, half shell string | HIGH | Fixed: one `arguments` list of opaque items (D1) |
| Opposed F2: placeholder syntax becomes contract | HIGH | Fixed: no placeholder syntax in the contract; `tools` noted in the ADR |
| Opposed F3 / contract L7: `builtin` meaning | MEDIUM / LOW | Field renamed `consumer_command`; the Operator added an optional `instrument` |
| Opposed F4: glossary defines terms Charter does not own | MEDIUM | Fixed: link to Wayfinder (D3) |
| Opposed F5: premortem risks unnamed | MEDIUM | Added to IC-02 risks |
| Contract M1: name the `oneOf` form | MEDIUM | Fixed (D1) |
| Contract M2: `command` clash | MEDIUM | Fixed: `program`/`arguments` |
| Contract M3: `args` string | MEDIUM | Fixed with F1 |
| Contract M4: missed touchpoints | MEDIUM | Added to Project Structure |
| Contract L5: refusal wording | LOW | AS-3 reworded to the existing fallback, which names `expands_to` and the keyword |
| Opposed F6 / contract L6: whitespace rule | LOW | Dropped |
| Contract L8: packs CHANGELOG has no fragments | LOW | Fixed (D5) |
| Opposed F7: opaque alternative unrecorded | NIT | Added to the ADR's alternatives |
| Contract N9: scenario count | NIT | Fixed |

**Operator approval at the plan point:** 2026-12-19, in the mission session, "Approve, add instrument".
