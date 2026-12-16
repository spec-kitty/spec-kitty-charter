---
okf_version: "0.2"
title: "Governance"
description: "Glossary terms for the Governance context."
kind: Glossary
glossary_context: "Governance"
doc_status: active
generated:
  by: "doc-kitty-glossary/0.7.0"
  at: "2026-12-13T11:16:23Z"
  content_hash: "sha256:3d32a48aa0cf"
---

# Governance

Rule ownership, precedence and policy controls: the charter interview and compiler, pack levels, and agent-profile activation.

{#abstract-base-profile}

## Abstract Base Profile

An agent profile that is referenced via a `specializes_from` lineage edge but is not itself activated in the project charter. It acts as a shared-element store that concrete profiles inherit from; it is not directly selectable as a runtime persona. Resolving a profile whose lineage traverses an abstract base (an ancestor not in the activated set) yields a lineage warning rather than an error.

{#activated-vs-available-profile}

## Activated vs Available Profile

An available profile is any agent profile present in a layer of the charter offering (built-in, org pack, or project layer). An activated profile is an available profile that the project charter has explicitly turned on via `activated_agent_profiles`. Three-state semantics: when the key is absent, every available profile is activated; an explicit empty set activates none; an explicit set activates only the listed IDs. Only activated profiles are directly selectable by default surfaces; available-but-not-activated profiles surface only under `--all`/`--show-available`.

{#activation-chokepoint}

## Activation Chokepoint

The single activation filter applied by `charter.activation.resolver.ActiveCharterService` (the activation-aware wrapper). It enforces the project charter's per-kind activation state on a charter service's `paradigms`, `procedures`, and `agent_profiles` surfaces, so every profile-resolving path passes through one consistent filter rather than re-implementing activation logic. The factory `charter.activation.active_charter_service_builder.build_active_charter_service` is the single construction seam that routes callers through this chokepoint.

{#adr-architectural-decision-record}

## ADR (Architectural Decision Record)

Immutable record of a significant technical/domain decision, with context and consequences.

{#alt-role}

## Alt-role

A further role a profile can fill besides its primary role; for example a Python implementer that can also review.

**Meta:**

- **status:** `canonical`

{#charter-compiler}

## Charter Compiler

The processor that takes the HiC's interview answers and their selected charter artifacts, and combines them into a finalized charter document and supporting governance files.

{#charter-interview}

## Charter Interview

A guided question-and-answer process that walks the HiC through their project's preferences, constraints, and artifact selections. Answers are saved to `answers.yaml` and used to compile the charter.

{#clarification-burst-policy}

## Clarification Burst Policy

Rule that limits clarification interruption by prioritizing highest-impact conflicts first and capping prompt count per burst.

{#creed-project}

## Creed (project)

The project's own voice: prose telling agents the intent, plus value weights with rationales for heuristics. Stored through the register API with the project's active charter. Distinct from a profile's ethos.

**Meta:**

- **status:** `canonical`

{#ethos}

## Ethos

A profile's self-story: prose about what the profile is about and what it values, not a list of weights. Distinct from the project creed. A profile's opening statement is derived from its purpose, specialization, context and ethos, not stored.

**Meta:**

- **status:** `canonical`

{#fallback-profile}

## Fallback profile

The profile the service returns, marked as a fallback, when no profile fits the role a step asks for. A pack declares it; built-in ships a role-neutral, locked one, and a derived pack may declare a more specific one but cannot remove built-in's. The service hard-codes only the rule. With no fallback available it refuses with a clear not-found message.

**Meta:**

- **status:** `canonical`

{#glossary-strictness-policy}

## Glossary Strictness Policy

Governance rule for how semantic conflicts are treated (`warn` vs `block`) under each strictness mode.

{#governance-resolution}

## Governance Resolution

The service resolves the project's active charter against an activation context and returns the artifacts that apply to the work stated (directives, profile, prompts and the rest). A mission step is one statement among others; none is required (Effective consultation context, ADR-0088).

{#hosted-deployment}

## Hosted deployment

The charter service run centrally; the CLI is configured with its endpoint and a standard login token and fails closed with a clear error when the host is unreachable. Self-hosting for one team is open-core; managed, multi-tenant hosting with cross-project reporting is commercial (part of the Brain Kitty line).

**Meta:**

- **status:** `canonical`

{#local-deployment}

## Local deployment

The charter service spawned by the CLI on the developer's machine; the CLI connects to it and keeps working offline. Part of open-core.

**Meta:**

- **status:** `canonical`

{#opening-statement}

## Opening statement

How a profile introduces itself to an agent at the start of work. Derived from the profile's purpose, specialization, applicable context and ethos, and computed for clients, not stored.

**Meta:**

- **status:** `canonical`

{#operator-role}

## Operator (role)

The role a human fills, the Human in Charge. Only a profile whose performer is `human` may take it, as its role or an alt-role, and a step that asks for it never gets the fallback profile: with no human-performed candidate the service answers that no profile matched (ADR-0078). In a procedure it marks where to ask the human for input or action; a step (for mission steps: sensible, not yet needed) or a role pin to a human-performed profile can route work, such as every review, to a human.

**Meta:**

- **status:** `canonical`

{#pack-level}

## Pack Level

The tier a Charter Pack occupies, declared by the `pack_level` field in the pack's `pack.yaml` — one of `built-in`, `org` or `project`, in ascending precedence (ADR 2026-10-11-2). The level is no longer inferred from where a pack is wired in; a pack states its own level. The three level names have one authority, `kernel.pack_tiers`, and the tier token and the provenance/layer value share a single spelling, `built-in` (the former no-hyphen `builtin` provenance spelling is folded away). Loading refuses a pack whose declared level disagrees with where it is configured (`PACK_LEVEL_MISMATCH`), and a `pack.yaml` that omits the field (`PACK_LEVEL_MISSING`); for one release an org pack with no `pack.yaml` loads with a deprecation warning that names the file to add, before the refusal takes effect. ADR-0048's composition is built: a pack may take a `parent_pack`, or `depends_on` a pack, only at its own level or one nearer built-in, and the resolver refuses a violation (`pack_level_violation`); `pack_level` is required when `depends_on` is non-empty.

{#performer}

## Performer

Who carries out an agent profile: `agent` or `human`, declared as `performer` on the profile. It is optional, and selection reads an absent performer as `agent`. Only a human-performed profile may take the operator role; a human-performed profile serves another role only through a role pin, as the pinned profile or a specialization of it; a role pinned to a human-performed profile is served only by human-performed profiles; and a fallback profile is always agent-performed. It replaces core's `sentinel` flag (ADR-0078).

**Meta:**

- **status:** `canonical`

{#precedence-rule}

## Precedence Rule

Ordering used when policy settings conflict.

{#primary-role}

## Primary role

The one role a profile is chiefly for. In profile selection a profile whose primary role matches the step's role beats one that fills it as an alt-role.

**Meta:**

- **status:** `canonical`

{#profile}

## Profile

An agent profile: a named specialist who fills one primary role and optionally alt-roles, declares the context it fits, carries an ethos, and may specialize another profile. Steps never name a profile; the service selects one for the role a step asks for.

**Meta:**

- **status:** `canonical`

{#profile-selection}

## Profile selection

How the service picks the profile in force for a role, or for the role a step names, under an activation (ADR-0032, ADR-0069, ADR-0078). Filters run first: a role pin narrows the candidates to the pinned profile and its specializations, a human-performed profile serves only the operator role or a role through a pin (as the pinned profile or a specialization of it), a role pinned to a human-performed profile keeps human-performed profiles only, the profile must fit the role (primary role or alt-role), and a specialization that declares a language or framework must fit the asked context. Then the best role fit wins (primary before alt-role), then the longest `specializes_from` chain, then the highest `routing-priority`. A tie returns every equal candidate; with no candidate, the declared fallback profile, never for the operator role or a role pinned to a human; else a not-found refusal. Each answer is marked primary, alt or fallback.

**Meta:**

- **status:** `canonical`

{#profile-tie}

## Profile tie

Two or more equally fitting profiles after profile selection. There is no hidden tie-break: the service returns every equal candidate, marks the answer as a tie, and the client picks (ADR-0032 decision 8). A pinned profile is never in a tie, since its surviving specializations are never tied with it (ADR-0078).

**Meta:**

- **status:** `canonical`

{#proportionate-review-and-corroboration}

## Proportionate review and corroboration

How review is arranged here (charter, "How work lands"; operator, 2026-12-13). Review exists to improve confidence in the correctness, suitability and consequences of a contribution, and its arrangement is selected in proportion to the consequences, uncertainty and nature of the work. Independence is a characteristic of an assessment and its relationship to the work assessed, not of the reviewer: separate actors, sessions, profiles, models, organizations and evidence sources may reduce correlated errors, anchoring and conflicts of interest, but none establishes independence merely by being different. Where more assurance is warranted, a review may draw on deriving conclusions directly from the relevant evidence, reproducing reported behavior or experimental findings (a separately reproduced behavioral result is useful corroboration even when the same model family performed both executions), challenging assumptions and competing interpretations, applying complementary disciplinary perspectives, and separating production, assessment and acceptance. It describes the review actually performed and discloses the limitations that materially affect confidence in its conclusions. Different models, profiles or sessions are not required merely to meet a nominal independence criterion, and complete independence is not a prerequisite for useful assurance.

**Meta:**

- **status:** `canonical`

{#role}

## Role

What a mission step asks for and a profile fills, such as implementer, reviewer or planner. Roles are the only link between mission types and profiles. They are extensible by packs and become known when their pack is registered; a derived pack can remove or lock a role like an artifact. A profile has one primary role and optional alt-roles.

**Meta:**

- **status:** `canonical`

{#role-pin}

## Role pin

A pack's setting, `role_pins` in its `policy.yaml`, that narrows the profiles filling a role to the pinned profile and the profiles that specialize it, before the selection order runs. Every step asking for that role is served from that narrowed set, whatever the mission type. The pinned profile must be held in the pack's closure and fit the role. Pins only tighten: two packs of one closure that pin one role to different profiles conflict (ADR-0030, ADR-0078). Role locks and other integrity settings live in the same policy file.

**Meta:**

- **status:** `canonical`

{#upgrade-pack-version}

## Upgrade (pack version)

Moving a project to a newer version of an offering pack. Live by default (ADR-0085): an active charter that names the pack without a version is governed by the new version from the next answer, with no acknowledgement. An active charter that pins a version stays on it until the pin is changed, and changing the pin is the acknowledgement; the service as built holds one version of each pack, so it does not honor such a pin yet and reports it in `pinNotHeld`. A new version reaches the service through its API, verified against the `sha256` of an archive or the expected `commit` of a git source when the registration gives one. An upgrade never writes the active charter; newly required or locked items apply on the next read, vanished items are reported as skipped, deactivations persist. A registration lists the activations it changes (`notices.activationsAffected`). A pinned project is to get a notice with every activation answer that a newer version exists; that notice is not built.

**Meta:**

- **status:** `canonical`

{#write-through-active-charter}

## Write-through active charter

A client mechanism: a change to the client's local copy of its active charter is sent to the service. The write carries the authority of the operation that sends it and no more; the service's stored document stays the authoritative active charter, and the copy never competes with it (ADR-0084). Whether a write-through answers a discrepancy is the operator's decision. No client is required to keep a local copy. ADR-0033 had made the local `activation.yaml` the source of truth and let local win a cold-start divergence; ADR-0084 superseded both. The hosted side never changes a project's charter on its own.

**Meta:**

- **status:** `canonical`
