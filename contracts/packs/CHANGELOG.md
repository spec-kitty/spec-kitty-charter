# Changelog

All notable changes to the packs contract are recorded here, newest first. The packs contract is
everything under `contracts/packs/` that a reader of packs depends on: `file-kinds.yaml`, the JSON
Schemas under `schemas/` (the pack-document structure schema among them) and the classifier
conformance cases under `conformance/`. It is versioned on its own changes, apart from the charter
contract (`../charter/CHANGELOG.md`), and the top heading below is its version: there is no other
version carrier. A change to any of those files adds a line to the top section in the same pull
request.

The rules are those of the charter contract (ADR-0022): an unreleased version carries `-SNAPSHOT`;
while the major is 0 a minor may break and a patch may not, and a minor bump over a release holds a
`### Breaking` subsection that lists each break. A release is tagged `contract-packs-v<version>`;
`contracts/packs/README.md` ("Releasing the packs contract") has the procedure, and
`docs/guides/pin-the-packs-contract.md` how a consumer pins and checks a release.

## 0.1.0-SNAPSHOT

The work toward the next candidate (`0.1.0-rc.4`) or the final `0.1.0`, after the release candidate
`0.1.0-rc.3`.

### Breaking

- `skill.schema.json`: a wrapper skill's `expands_to` holds exactly one of `consumer_command` (a command of the
  instrument that consumes the skill, with an optional `instrument` naming it) or `program` (any program), and an
  optional `arguments` list of opaque items. `target` (`builtin:<name>` or `cli:spec-kitty <args>`) and `args` are
  removed, with no reader of the old shape: a pack that writes them is refused. The charter describes the invocation
  and does not execute it (#807; the Architect's answers S2 and S3 of 2026-12-19, recorded in Wayfinder). The
  schema's description no longer calls a skill thin or the schema unchanged from core's.

## 0.1.0-rc.3

The third release candidate, cut together with the charter contract release candidate `0.2.0-rc.4` and the
service release candidate `0.1.0-rc.4`. It collects the changes made since `0.1.0-rc.2`. The `### Breaking`
below lists what breaks against `0.1.0-rc.2`; a consumer that moves its pin from that candidate (doc-kitty's
vendored snapshot among them) applies them in the same change.

### Breaking

- Schema `$id`s move to `urn:org.open-kitty:schema:` (operator decision, 2026-12-15: the spec-kitty.ai domain is
  gone). Every bundled schema's `$id` was `https://schemas.spec-kitty.ai/charter/packs/<kind>.schema.json` and is
  now `urn:org.open-kitty:schema:charter/packs/<kind>.schema.json`; a `$ref` that names another schema by its `$id`
  uses the URN. The service maps the new prefix onto its bundled copies, so nothing is fetched. A consumer that
  resolves or compares schemas by `$id` (doc-kitty's vendored snapshot among them) moves with this release.
- Applicable environments (I-1, mission i1-applicable-environments-01M9N4TN; Architect ruling A1
  (revised), 2026-12-12).
  - **Facets:** a pack may hold `facets.yaml` (`facets.schema.json`, file kind `facets`): facets with an id, a
    required `use` (`applicability` or `value-scoping`), cardinality `one` or `many` and declared values, or `extends`
    of another pack's facet, written `<pack>::<id>`, adding values. A registration that writes a condition on a
    `value-scoping` facet is refused 422 `validation_failed` with violation `applicability_facet_not_applicable_use`.
  - **Language is a facet:** `applies_to_languages` is removed from the tactic, styleguide, toolguide, procedure and
    agent-profile schemas, and a file that carries it no longer validates. All six doctrine kinds take `applicability`,
    a list of at most 64 conditions `{facet, any_of | none_of}` over declared facets, bare or `<pack>::`-qualified,
    each naming one to 256 values.
    A facet's and a value's `title` and a consideration's `text` hold a non-space character, and a facet name
    is at most 129 characters (a 63-character pack, `::`, a 64-character id).
  - **Guidance:** tactics, directives, styleguides, toolguides and procedures take `considerations` (ten optional
    sections, `contraindications` among them); a directive's `explicit_allowances` is a list or
    `{none_declared: {note, ref}}`; an empty `explicit_allowances` list is refused, the member being left out
    for an unspecified state.

- An agent profile's `specialization-context` loses `languages` and `frameworks` (I-1 A2, #712), in
  `agent-profile.schema.json`, and a profile that writes either no longer validates: the languages and frameworks a
  profile pertains to are its `applicability`, on the `language` and `framework` facets, and nothing selected on the
  rest of the context. The other members (`file-patterns`, `domain-keywords`, `writing-style`,
  `complexity-preference`) stay.

- An agent profile's references are patterned (#673; operator rulings of 2026-11-26), in `agent-profile.schema.json`.
  - **Directive codes:** a `directive-references` `code` is the directive's id, written
    `^([a-z0-9]+(-[a-z0-9]+)*::)?(directive:)?[A-Z][A-Z0-9_-]*$`. A short code such as `001` no longer validates.
  - **The other lists:** a `tactic-references`, `toolguide-references` or `styleguide-references` `id`, and a
    `collaboration.operating-procedures` entry, is its kind's id, bare or `<pack>::`-qualified, with the kind optionally
    written out (`<pack>::tactic:<id>`). Another kind written out no longer validates.
  - **The shared definition:** `$defs/ArtifactRef` is replaced by `TacticRef`, `ToolguideRef` and `StyleguideRef`, one
    per list.
  - **Packs stored before:** the service reads a stored pack without the schema. A stored bare short code names no
    artifact and is no fault, so a profile that writes a bare `001` keeps being served as it is, until the pack is
    registered again and the schema refuses the code; a stored qualified one (`foundation::003`) is refused
    `pack_reference_artifact_missing` by the reads that compose its closure, until the pack is registered again
    with the directive's id.
    A stored profile whose entry writes another kind, or names a pack past the pack-id cap, breaks the profile's
    invariant: the reads that build the stored pack's artifacts leave it out, recording an `artifact_schema_error` at
    its file, until the pack is registered again.
  - **Consumer impact:** a pack author, or a tool that writes or validates agent profiles against this schema, rewrites
    each short directive code as the directive's id (`"010"` becomes `DIRECTIVE_010`, `foundation::003` becomes
    `foundation::DIRECTIVE_003`) and stops naming `$defs/ArtifactRef`. spec-kitty-open-packs migrates its content in
    [spec-kitty-open-packs#356](https://github.com/spec-kitty/spec-kitty-open-packs/issues/356).
- The classifier judges a letter-case variant of a file in lower case (#661, operator rulings 2026-11-25 and
  2026-11-26; the cases of #645). Rule globs still match as written, but the rules are also run with the path and
  the globs in lower case, precedence included, and that run decides where it reaches another rule: an
  `exclusions` rule excludes the file whatever takes it as written, unless a `files` rule maps it; a `retired` rule
  refuses its family wherever it stands; and a `files` rule judges its kind over a `payloads`, `exclusions` or other
  `files` rule that takes it as written, so every spelling has its lower-case spelling's kind. Verdicts that change:
  - `core/missions/plan/templates/sub/ReadMe.md`, `core/assets/logos/ReadMe.md`,
    `core/templates/Plan-Field-Declaration.yaml` and `core/missions/plan/templates/Plan-Field-Declaration.yaml` were
    `template` or `asset-payload` payloads, held as bytes; they are excluded under their exclusion, not held.
  - `core/Assets/.DS_Store` was unmodelled (warned `file_not_held`); it is excluded under `*/assets/**/.*`.
    `core/Missions/Mission-Steps/README.md`, `core/Assets/logos/README.md` and
    `core/missions/plan/Templates/README.md` stay excluded, now under their exclusion's glob, no longer under the
    `ignored` rule `**/*.md`.
  - `core/assets/a.Step-Contract.yaml` was an asset payload; it is refused as retired under
    `**/*.step-contract.yaml`. `core/assets/a.Directive.yaml` was an asset payload; it is judged as a directive,
    against its schema.
  - `core/missions/mission-steps/ReadMe.md` and `core/mission-steps/templates/Plan-Field-Declaration.yaml` were
    refused as retired; they are excluded under their exclusion, as their lower-case spellings are.
  - `core/assets/.X.Asset.yaml`, `core/templates/.A.Tactic.yaml`, `core/missions/plan/.A.Tactic.yaml` and
    `core/missions/plan/steps/.X.Prompt.md` were excluded as hidden files; they are judged as their kind.
  - `core/presets/a.Directive.yaml` was a preset; it is a directive. `core/PRESETS/a.guard.yaml` was a guard; it is a
    preset.
  - A file a `files` rule maps under a retired directory spelled in another letter case was read as its kind; it is
    refused as retired, and the pack with it (`core/Mission-Steps/a.tactic.yaml`, `core/Mission_Types/a.directive.yaml`,
    `core/Missions/mission-steps/a.skill.yaml`).
  - `core/Mission_Step_Contract.graph.yaml` was read as a graph shard; it is refused as retired under
    `**/mission_step_contract.graph.yaml`. `core/a.Step-Contract.yaml`, `core/glossaries/x.Glossary-Pack.yaml` and
    `core/Mission-Steps/plan/specify.md` were unmodelled; they are refused as retired under their family's rule.

  Unchanged: a file no rule takes as written that only a `files` or `payloads` rule takes in lower case stays
  unmodelled (`core/toolguides/a.guide.MD`, `core/Missions/plan/steps/.x.prompt.md`, `core/Templates/spec-template.md`),
  and a root case variant keeps the code `case_variant`. Steps 3, 5 and 6 of the header of `conformance/classifier-cases.yaml` and the "Letter case" section
  of `file-kinds.yaml` state the rule. A consumer's classifier must follow (doc-kitty's port, open-packs'
  pack-doctor). The spec-kitty-open-packs content at the pinned `1692a3b` and the charter's example packs hold no
  file whose verdict changes.
- The pack-name part of a reference is a pack id (#582, ADR-0075 decision 2): a kebab slug, lower-case letters and
  digits in hyphen-separated runs, at most 63 characters, the id a pack is registered under.
  - The `<pack>::` qualifier of `graph-shard.schema.json` and `org-fragment.schema.json` (edge `source`, `target` and
    the term-target branch), of `glossary.schema.json` `see_also` and of `mission-type.schema.json` substep
    `candidates` is written `[a-z0-9]+(-[a-z0-9]+)*`. A qualifier with `_`, a leading, trailing or doubled hyphen no
    longer validates. The qualifiers of `guard.schema.json` `implemented_by` and `lifecycle.schema.json` guard `ref`
    were already written so.
  - The charter contract writes no lookahead, and the packs contract follows the same rule for the qualifier, so no
    schema caps it (a decision, though `glossary.schema.json` uses lookahead for its term parts): a
    pack name of more than 63 characters passes the schema, and the service refuses the pack at load.
  - The descriptor `name` (`pack-descriptor.schema.json`) is a pack id: `^[a-z0-9]+(-[a-z0-9]+)*$`, 1 to 63
    characters, where it was `^[a-z0-9][a-z0-9_-]*$` with at most 64. The service already required a source pack's
    `name` to equal its registered pack id (the kebab slug, not the descriptor `pack_id` ULID).
  - The lifecycle guard `ref` (`<pack>::guard:<id>`) is at most 135 characters, where it was 136: a pack id of 63, the
    separator and a guard id of 64.
  - A pack the service stored before this change with such a qualifier, or with a descriptor `name` that is no pack
    id, is refused by the reads that judge it until it is registered again.
  - A consumer rewrites a pack name that is not a pack id. The spec-kitty-open-packs census at `3bedeef` found none:
    24 pack names and 607 qualified references, all pack ids.
- `procedure.schema.json` and `styleguide.schema.json` drop `anti_patterns` and their `$defs` (`AntiPatternEntry`,
  `AntiPattern`) (ADR-0052 decision 16; #154): an anti-pattern is its own file, named by a `rejects` edge. Both roots
  stay closed, so a file that still carries the key is refused `artifact_schema_error`, unknown key `anti_patterns`.
  spec-kitty-open-packs' 60 styleguide and procedure files with inline blocks are refused at its repin until they are
  curated into anti-pattern files (ADR-0052 decision 15).

### Added

- The anti-pattern file (ADR-0052 decision 8, as amended by ADR-0053 decision 30; #154):
  `schemas/anti-pattern.schema.json`, closed, with `schema_version`, `id` (the file stem), `title`, `description`,
  `severity` (`smell`, `severe` or `breaking`, no default) and `bad_example` required and `good_example` optional, and
  the `files` rule `**/*.anti-pattern.yaml` that maps `anti_patterns/<id>.anti-pattern.yaml` to it, with its classifier
  case. No list of kinds changes: `anti_pattern` was already a node, artifact and fragment kind. A file such a rule
  maps was `unmodelled` (warned `file_not_held`) before, and is now judged.

### Changed

- The README and the comments of `file-kinds.yaml` and `conformance/classifier-cases.yaml` say that a root case
  variant (`Pack.yaml`, `Readme.md`, `PROVENANCE.MD`) is refused under the violation code `case_variant`, no longer
  `retired` (#624). The code is the charter contract's (`CharterRefusalCode`), and its change is breaking there. This
  contract's classification is unchanged: a case variant is still refused by name under the root rule whose file it
  differs from (ADR-0073 decision 3), and no conformance case asserts a code.

## 0.1.0-rc.2

The second release candidate, cut together with the charter contract `0.2.0-rc.3` and the service
`0.1.0-rc.2` (operator ruling, 2026-11-20). The changes below break `0.1.0-rc.1`: a consumer pinned to
`contract-packs-v0.1.0-rc.1` breaks when it moves its pin to this release, and must apply the
`### Breaking` entries below in the same change.

### Breaking

- A tension is spelled `tension` (#602, ADR-0045 decision 2): the `Relation` enum of `graph-shard.schema.json` and
  `org-fragment.schema.json` replaces `in_tension_with` with `tension`, so a pack file that writes `in_tension_with`
  no longer validates and the service refuses it at load. Each tension is written once, from the side the pack holds,
  or from the smaller bare URN when it holds both sides or neither; a pack that writes one twice, the other way round
  or from an artifact to itself is refused (`tension_duplicated`, `tension_orientation`, `tension_self`). A consumer
  rewrites every `in_tension_with` edge as `tension` (spec-kitty-open-packs #316).
- The file kinds say what the service holds (#554, open case 6): the `graph-shard` rule narrows from
  `**/*.graph.yaml` to `*/*.graph.yaml`, a shard at the pack root, and the `**/charter.yaml` rule is removed, so no
  pack file kind maps a `charter.yaml`. A shard below the root (`drg/<kind>.graph.yaml`, `graph/a.graph.yaml`) and a
  `charter.yaml` anywhere in a pack are `unmodelled`: warned as `file_not_held`, not held and not judged, where they
  were validated against `graph-shard` and `charter`. A `*.graph.yaml` under `assets/` or `templates/` is now that
  place's payload. The classifier cases `core/graph/a.graph.yaml` and `project/charter.yaml` move from `mapped` to
  `unmodelled`, and `core/a.graph.yaml` is the `graph-shard` case. `schemas/charter.schema.json` stays the schema of a
  project's `charter.yaml`, outside any pack.
- The `routing_catalog` kind (ADR-0080, #108) joins the closed lists of kinds: `file-kinds.yaml` `node_kinds` and
  `artifact_kinds`, the `pack-manifest` constituent kind enum, `policy.schema.json` (`kind_defaults` and the
  per-artifact key pattern) and `preset.schema.json` (`activated_routing_catalogs`). A reader with a closed list of
  kinds must add it. It is no graph kind: `fragment_kinds` and the graph and fragment URN patterns do not list it.

### Added

- The routing catalog (ADR-0080 decision 5): `schemas/routing-catalog.schema.json`, closed at every level, and the
  `files` rule `**/*.routing-catalog.yaml` that maps a catalog to it, with its classifier case.

### Changed

- A file no rule takes (#554, operator ruling Q1): the "Matching" header of `file-kinds.yaml`, `README.md` and the
  classifier cases' `unmodelled` outcome say it is warned as `file_not_held` and not held, as an excluded file is; they
  said it is refused as `unmodelled`. The outcome stays `unmodelled`, a classification and not a verdict, and no case
  changes.
- A mission step may advise a model tier (ADR-0080 decision 12, #108): `mission-type.schema.json`'s step gains an
  optional `model_tier`, one of `low`, `medium`, `high` and `premium`. A step without it is valid as before.

## 0.1.0-rc.1

The first packs contract version, a release candidate (operator ruling R1, 2026-11-16; #559).

### Added

- Role pins (slice G, #42; ADR-0030, ADR-0078 decision 3): `policy.schema.json` gains `role_pins`, a map from a
  role token (`^[a-z][a-z0-9]*(-[a-z0-9]+)*$`, never `generic`, at most 64 characters) to a profile id
  (`^[a-z0-9][a-z0-9_-]*$`, 1 to 64 characters), in authored order. A pin is tighten-only along the closure; a roles
  key (role locks) stays reserved and is refused as undeclared.
- The packs contract as a versioned line of its own, published as a release
  (`contract-packs-v<version>`) with a checksum for every file.
- Classifier conformance cases (`conformance/classifier-cases.yaml`): a pack file path and the
  outcome an implementation of `file-kinds.yaml` must give it (`mapped` with its kind, schema and
  content form, `excluded`, `retired` or `unmodelled`), one case for every rule at least. The
  charter service runs them against its own classifier in CI.
- `packs-contract/RELEASE.json` in the release archive: the version, the tag and the charter commit.

### Changed

- Identifiers on the shared grammar (ADR-0075 decision 2, #552): a role (`agent-profile.schema.json` `role` and
  `alt-roles`, `mission-type.schema.json` step `role`, `procedure.schema.json` step `role`, now also at most 64
  characters, and the `role_pins` keys of `policy.schema.json`), a paradigm `id`, a styleguide `id`, a tactic `id` and each part of a
  step enhancement's `slot` (now `maxLength: 129`; the 64-character cap of each part is the service's) are letter-first kebab slugs, `^[a-z][a-z0-9]*(-[a-z0-9]+)*$`, so a doubled, leading or
  trailing hyphen is invalid where `^[a-z][a-z0-9-]*$` accepted it. No spec-kitty-open-packs id breaks (138 tactic ids among them) (census at
  `openPacksRef` and at open-packs `main`).
- The agent profile's performer (slice G, #512; ADR-0078 decision 4): `agent-profile.schema.json` replaces
  `sentinel` (boolean) with `performer` (`agent` or `human`, optional, no default). The role `operator` is reserved for
  a human-performed profile: a profile whose `role` or `alt-roles` take it and that is not `performer: human` is
  invalid, reported at `/role` or `/alt-roles/<n>`. There is no reader of `sentinel`: a profile that carries it is
  refused as any undeclared key is.
- A mission step's role (slice G, #446; ADR-0068 decision 4, ADR-0078): in `mission-type.schema.json` a step's
  `role` is at most 64 characters and never the reserved `generic`, reported at `/steps/<n>/role`.
- The artifact kind `glossary_pack` is replaced by `glossary` (#106; ADR-0049, ADR-0053): `glossary.schema.json`
  replaces `glossary-pack.schema.json`, and a glossary context lives at `glossaries/<id>.glossary.yaml`. A
  `*.glossary-pack.yaml` file is refused by name as retired. `file-kinds.yaml` gains the node kinds
  `glossary_context` and `term`, the artifact kind `glossary` and the fragment plural `glossaries`; the graph-shard,
  org-fragment, preset (`activated_glossaries`), charter (`selected_glossaries`, `activated_glossaries`),
  pack-manifest, policy and mission-step-contract schemas follow. A term is an edge endpoint only as the target of a
  `vocabulary` edge: the graph-shard and org-fragment edge schemas refuse it as a source and as the target of any
  other relation. The classifier cases map
  `core/glossaries/a.glossary.yaml` and refuse `core/glossary/a.glossary-pack.yaml` as retired. There is no reader
  of the old shape.
- The "Matching" header of `file-kinds.yaml` states the order the sections are consulted in, and
  that a file no rule takes is refused as `unmodelled`; it said such a file was left unclassified.
- Precedence (slice F, #537; ADR-0077): a `retired` rule beats a `files` rule that also matches, unless an
  `exclusions` rule matches too. Step 1 of the classifier cases says so, and the case
  `core/mission_step_contract.graph.yaml` is `retired`, not a graph shard.
- The schemas slice F changes (#537; ADR-0064 decision 13, ADR-0077): `mission-type.schema.json` carries each step's
  `substeps` (`id`, `description`, optional `command`, `inputs`, `delegates_to` and `guidance`), the structure the
  step contract held; `graph-shard.schema.json` and `org-fragment.schema.json` drop the node kind
  `mission_step_contract`, the fragment plural `mission_step_contracts`, the edge field `impacts` and the relations
  `impacts`, `replaces` and `delegates_to`; `charter.schema.json` drops `selected_mission_step_contracts`,
  `activated_mission_step_contracts` and `template_set`; `preset.schema.json` drops
  `activated_mission_step_contracts`; `pack-manifest.schema.json` and `policy.schema.json` drop the kind
  `mission_step_contract`. `file-kinds.yaml` drops the node and artifact kind `mission_step_contract` and its
  `files` rule. There is no reader of the old shapes.

### Removed

- `mission-step-contract.schema.json` (slice F, #514, #537; ADR-0077): a step's substeps are authored in the mission
  type. A `*.step-contract.yaml` file and a `mission_step_contract.graph.yaml` fragment are refused by name as
  retired, wherever they stand; the classifier case `core/step-contracts/a.step-contract.yaml` is `retired`.
