# Tasks: Skill kind reconciliation (#807)

Two work packages, one per implementation concern of the plan. WP01 has no dependency; WP02 follows WP01 so that its ADR and descriptors describe the shape as built.

## WP01 - Structured wrapper expansion (IC-02)

- [ ] T001 Contract: `SkillExpansion.yaml` gets `consumerCommand`, `instrument`, `program`, `arguments` (closed holder, bare-`required` `oneOf`, as `ToolguideRegistration.yaml`); `target` and `args` removed; description per plan D2; `Skill.yaml` description updated
- [ ] T002 Packs schema: `skill.schema.json` `expands_to` to the same shape; its top description drops "thin" and "Imported unchanged in meaning from core"
- [ ] T003 Domain and storage: `SkillExpansion`, `Skill`, `SkillDso`, `SkillYaml`, `SkillBinding` (exactly one form, `instrument` only with `consumer_command`, names not blank, argument order kept)
- [ ] T004 Edge: `ArtifactJson` mixin, `SkillView`, `SkillBodies` (generated constructor), `PacksSkills`
- [ ] T005 Refusal wording: the existing fallback names `expands_to` and the keyword; test it (AS-3 reworded)
- [ ] T006 Example packs (`org-base`, `project`) migrated, at least one wrapper on a program other than `spec-kitty`, one `consumer_command` with `instrument`; contract example and the four wrapper scenarios in `skills.feature` and `artifacts.feature`
- [ ] T007 Tests: SkillTest, SkillYamlTest, GlossaryAndSkillSchemaTest, GlossaryAndSkillCorpusTest, WholePackStoreTest, GeneratedPackTree, SkillsControllerTest, SkillBodiesTest, PacksSkillsTest, XSourceCitationsTest; whole-pack round-trip on the example packs
- [ ] T008 Changelogs: charter fragment `changes/2026-12-19-skill-expansion-structured.md` (`### Breaking`); packs `### Breaking` under `0.1.0-SNAPSHOT`

## WP02 - Meaning: glossary, kind wording, ADR (IC-01)

Depends on WP01.

- [ ] T009 Glossary entry "Skill" (plan D3), linking to Wayfinder's distinctions; told apart from a guard's `builtin:`
- [ ] T010 "Rules and resources" and `conceptual-model.md`: a skill is used by being invoked
- [ ] T011 `logical-model.md:723`, `descriptors.md:372-382`, `descriptor-schemas.md:127` with its diagram, generated `pack-schemas/skill.md`, `site/.contextive/definitions.yaml` if generated
- [ ] T012 ADR (next free number): S2, S3, origin of the restriction, D1/D2, alternatives, `tools` out of scope, ADR-0054 precedent
- [ ] T013 Draft issue for Open Packs' glossary entry "skill" in `research/` (C-003)
