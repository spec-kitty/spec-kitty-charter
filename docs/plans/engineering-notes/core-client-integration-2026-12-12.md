---
okf_version: "0.2"
title: "Core integration through the generated client: preparation, 2026-12-12"
description: How Core would integrate the Charter service through a generated client, with contract and client facts, Core's boundaries and bypasses, a run without Core, and the alternatives.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0021-contract-first-seam-generated-client-and-routing-proxy
  - adr/0022-contract-versions-start-at-0-x
  - adr/0020-offering-and-activations
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0034-local-and-hosted-deployment-options
  - adr/0055-cutover-sequencing-the-java-service-first
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - guides/generate-a-client
  - development/contract-consumers
  - api/compatibility
  - architecture/service-lifecycle
audience:
  - profile: governance-lead
    guidance_text: Read the summary, section 10 for the five responsibilities, section 11 for the alternatives and section 12 for the decisions referred.
  - profile: core-maintainer
    guidance_text: Read section 8 for Core's boundaries and remaining bypasses at main and v4.0.0rc8, and section 11 for what an integration would ask of Core.
  - profile: contract-consumer
    guidance_text: Read sections 2 to 7 for where the contract comes from, how a client is generated, versioned and authenticated, and how failures arrive.
---

# Core integration through the generated client: preparation, 2026-12-12

**Status: a dated engineering note, not a decision.** This is strand E7 of Operation Enlightened Kitty, commissioned
by the Architect through K4::Navigator and coordinated by the dispatcher. It prepares Core's later integration through
Charter's client-generation approach. It authorizes no cutover, no Core change, no release and no change to Legacy
branches. Consequential choices are listed in [section 12](#12-decisions-referred) for the Architect.

## Summary

- **A generated client works against a Charter service with no Core involved.** A Python client was generated from
  the released contract `contract-charter-v0.2.0-rc.3` and run against the released `service-v0.1.0-rc.3`. A Java
  client from `client-java` at `main` was run against a service built from `main`. Neither run involved a Core
  checkout, process or project file. Every probe answered as the contract says, except two. Those two hit gaps in the
  generated clients, not in the service. The run is reproducible with
  [`scripts/usability/generated-client/run.sh`](https://github.com/spec-kitty/spec-kitty-charter/blob/claude/e7-client-integration/scripts/usability/generated-client/run.sh)
  ([section 9](#9-experiment-the-generated-client-without-core)). [observed]
- **Charter's side of the approach exists but is not published.** The contract is released as candidates, with
  digests. The Java client builds, is reproducible and is tested. It is not released (#220). There is no Python client:
  the guide shows how to generate one, but nothing checks that recipe. [observed]
- **Core has no path to the service** at `main` (`5db8b1c`) or at `v4.0.0rc8` (`1d1a0c0`): no client, no pin, no
  token, no routing. `CHARTER_SERVICE` is `launchable=False`. [observed]
- **Core's guidance consumption sits behind named, ratcheted boundaries. These boundaries do not form a seam that
  an integration could switch.**
  - **Offering:** `charter.offering.api` is by design not the door that runtime code uses. The `charter.*` facades are,
    and most of them re-export offering internals. 11 lazy (file, module) reaches and 7 `TYPE_CHECKING` imports
    remain outside.
  - **Activation:** `charter.activation.api` is bypassed by 227 (file, module) reaches, frozen in a baseline, on `main`, the
    activation writers among them.
  - **Resolution:** operational resolution has no API module at all.
  - **Ledger:** the activation ledger is defined in `kernel`, and other modules read it from there, past both seams.

  Core's ADR 2026-10-03-1 says that stage 1, "Callers move onto the seam", is reached and that the seam is
  `charter.offering.api`. Its CLAUDE.md says the ledger is read and written "only through" `charter.activation.api`.
  The code does not bear out either statement. [observed]
  ([section 8](#8-cores-boundaries-today-and-the-remaining-bypasses))
- **Recommendation:** integrate by responsibility and by project, not operation by operation:
  1. verify the client outside Core's product path first;
  2. then offer guidance delivery to opt-in projects;
  3. then move activation authority one project at a time.

  This avoids two answers for one piece of work. It needs Architect rulings on the coexistence rule, and on whether
  Charter adds a stateless "resolve this document" read (section 12). [recommendation]

## 1. Baselines, labels and sources

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `914d0e6` (2026-12-11); this note is on `claude/e7-client-integration` |
| Released Charter | `contract-charter-v0.2.0-rc.3`, `service-v0.1.0-rc.3` (tag commit `cb9b154`), both 2026-11-20 |
| Core (spec-kitty) | `main` at `5db8b1c86a08` (2026-12-12 12:07 +0100) and tag `v4.0.0rc8` at `1d1a0c04c030`, read only |
| spec-kitty-open-packs | `main` at `8cdc2ea`, read only (its CI service check) |
| Wayfinder | dispatch `claude/confident-sagan-5q30br` (the commission, §9); `claude/wayfinder-charter-domain-evolution` at `710d6fc` (E5's adoption alternatives AA-1 to AA-6) |
| Reused research | the Charter transfer section on `claude/charter-service-triage` at `a20d425` (D.10, D.11, G.3, G.4); E8's #127 compatibility assessment, shared by message on 2026-12-12 |

| Label | Meaning |
| --- | --- |
| **[observed]** | Seen in code, the contract or a run, by this session on the revisions above |
| **[documented]** | Stated in an accepted record, contract text or guide; not checked against code unless also observed |
| **[historical]** | A past decision or arrangement that later rulings overtook; it explains the code but is not normative |
| **[interpretation]** | This session's reading |
| **[recommendation]** | This session's proposal; not a decision |
| **[approved direction]** | An Architect or operator ruling, quoted or cited |

**Standing rulings** [approved direction]:

- Charter stays deterministic.
- Independent deployment is endorsed: "Core-managed startup may remain a supported deployment arrangement, but must
  not be an architectural prerequisite" (operator instructions, batch 2, section 2, 2026-12-12: Wayfinder
  `claude/confident-sagan-5q30br`, `dispatch/2026-12-12-operator-instructions-batch-2.md`).
- Charter's model is canonical and core adjusts to it (2026-10-28, 2026-11-10, 2026-12-01).
- Core's historical behavior is not the normative Charter specification (the commission, §9; ADR-0055 D3).

## 2. The authoritative contract sources

| Source | Role | Label |
| --- | --- | --- |
| `contracts/charter/openapi.yaml` and its split files | The contract of record: OpenAPI 3.1, 71 paths, one file each. `info.version` `0.2.0-SNAPSHOT` on `main` | [observed] |
| `contracts/charter/scenarios/` | The other half of the contract: Gherkin `@contract` scenarios and the switch gate (ADR-0059 D1), released as `charter-scenarios.tar.gz` | [documented] |
| `contracts/offering/schemas/ActivationConfig.schema.json` | The activation document's schema, versioned with the contract | [documented] |
| The single-file bundle (`:contracts:bundleContract`, `charter-openapi.yaml`) | The only input of any generator. The Java client reads it through a Gradle variant, never the split files | [observed] |
| `contract-charter-v<version>` GitHub releases | **The reference a consumer pins**: `charter-openapi.yaml`, its `.sha256`, the scenarios and the schema. Only candidates exist: `0.2.0-rc.1` to `rc.3`, all GitHub pre-releases | [observed] |
| `GET /api/v1/openapi.yaml` of a running service | Answers the contract the service was built with, with `ETag: "sha256:<digest>"`. This lets a consumer check that a service answers the release it pinned | [observed] |
| The docsite snapshot of `main` | For reading only, never for pinning | [documented] |
| `contracts/packs/` (`contract-packs-v*`) | A second contract, for pack authors and `pack-doctor`. It is not the service API | [documented] |

The contract is canonical in this repository (ADR-0015, ADR-0021 D1). A shape a consumer needs is requested here; a
consumer does not add it locally. [approved direction]

Core's own `charter.offering.api` docstring calls its 12 symbols "transitional", to be replaced by DTOs generated from
this contract (core #6218). [observed]

## 3. Generators and generated artifacts

| Artifact | How it is made | State | Label |
| --- | --- | --- | --- |
| Server interfaces and DTOs (`service/charter-api`) | openapi-generator, Spring, from the bundle; closed objects kept | Built in every `verifyAll` | [observed] |
| **Java client** `ai.speckitty.charter:charter-client` (`client-java/`) | openapi-generator **7.26.0**, `java` / `okhttp-gson`, `--release 21`. `TolerantClientNormalizer` opens closed objects; `enumUnknownDefaultCase`; `containerDefaultToNull`. One hand-written class, `ProblemDetails`. Version = contract `info.version` | Builds, generates byte-identically twice (`checkClientReproducible`), and its tests pass (`:client-java:test`, run here on `914d0e6`). **Not published**: release zip #220, consumer guidance #217 (both open) | [observed] |
| **Python client** | Not built here. [Generate your own client](/guides/generate-a-client/) Step 4 gives the recipe: `-g python` plus a patched enum template | No published artefact. **Nothing in CI exercises the recipe.** This session ran it: [section 9](#9-experiment-the-generated-client-without-core) | [observed] |
| Hand-written consumers | open-packs `scripts/ci/charter_service_check.py`: a urllib client calling `/info`, `/offering` and `PUT /packs/{packId}` with polling. `scripts/usability/*.sh` in this repository | In use | [observed] |

**Generator choice** [documented]. ADR-0021 D2 picks openapi-generator's `python` generator for Core, so that both
sides read `$ref`s and closed schemas the same way. It rejects `openapi-python-client` and
`datamodel-code-generator`. The 3.1 support of openapi-generator is marked beta by its authors. The guide records that
its output was checked against this contract.

## 4. Supported languages and consumer arrangements

| Arrangement | Language | How it reaches the service | Label |
| --- | --- | --- | --- |
| Charter's own Java client | Java 21 or 25 | Generated in this build; consumers would take the release zip once #220 lands | [observed] |
| A consumer's own generated client | Java or Python per the guide; "other languages are the same except the generator name" | Generated from a pinned release, verified by sha256 | [documented] |
| Core (target) | Python | ADR-0021 D2: Core vendors a client generated from the released bundle, regenerates on each minor it adopts, and puts it behind an anti-corruption proxy (D3). Amended by ADR-0055: Core integrates in phase 2, after the service | [documented] / [historical] for the proxy shape (see 11) |
| Core (today) | Python | None. Precedents for consuming a contract: spec-kitty-events and spec-kitty-tracker as pinned PyPI packages with consumer contract tests; the write service through a **hand-written** loopback client against an OpenAPI file from a pinned `contract-bundles` asset; open-packs content pinned by digest | [observed] |
| open-packs CI | Python, hand-written | Starts the jar, `CHARTER_WORKTREE_TOKEN`, `/offering`, `PUT /packs` | [observed] |
| Ruling of 2026-11-25 (#485) | — | "Core will be made to write id's through the canonical client": declared ids, never file slugs | [approved direction] |

## 5. Version compatibility and regeneration

[documented] unless marked:

- **0.x rule (ADR-0022 D2).** A minor may break and a patch may not. Each break is listed under `### Breaking`.
- **Candidates are not baselines (ruling R1, 2026-11-16).** A candidate may break the one before it. Its `### Breaking`
  section is the only notice.
- **Pinning (ADR-0022 D3).** A consumer pins one release. While the contract is 0.x, the handshake accepts the same
  `0.y`. Raising the pin and regenerating happen in the same change. The handshake data is
  `Charter-Contract-Version` on every answer and `contractVersion` in `/info`.
- **Tolerance.** A client is generated to survive additive changes: closed objects opened, unknown enum values mapped
  to `UNKNOWN_DEFAULT_OPEN_API`. [observed] The rc.3 Python client ran against a service built from `main` with the
  same result as against rc.3 ([section 9](#9-experiment-the-generated-client-without-core)).
- **What blocks a pin today.**
  - **[observed]** The released `service-v0.1.0-rc.3` reports `contractVersion: 0.2.0-SNAPSHOT`, a version no contract release carries,
    so a consumer cannot pin from `/info`. The rule of #650 (a service release bundles only released contracts) applies from the next release on.
  - **[observed]** `main` still reports `0.2.0-SNAPSHOT`.
- **The #127 reshape is breaking for every generated client** (E8's assessment). It renames `Charter-Worktree` to
  `Charter-Instance` and `worktree` to `instance`, scopes the bearer, and makes the fingerprints pack-only. Under R1 it
  can ship as `0.2.0-rc.4` with a `### Breaking`, or as `0.3.0`. [documented, E8; decision pending]
- **1.0.0 (ADR-0022 D6, #128)** is minted on the operator's call. ADR-0021 D6 says the first route switched to the
  service needs 1.0.0. [documented]

**Regeneration mechanism.** For Java, the build regenerates from the bundle on every build and proves the output
reproducible. For a consumer, the guide gives the steps: download, `sha256sum -c`, generate with the pinned
generator, rebuild. No tool automates the consumer side yet. [observed]

## 6. Authentication and service discovery

**Today** [observed in the contract and the rc.3 and `main` runs]:

- **Scheme.** One scheme, `charterWorktreeToken`: an HTTP bearer, unscoped, required on every operation including
  `/info`.
- **Token rules.**
  - The service refuses to start without a token of at least 32 characters.
  - It refuses a token given on argv or as a system property.
  - The token comes from `CHARTER_WORKTREE_TOKEN`, or from a mounted secrets file under the `container` profile.
- **Refusals.** A missing or wrong token gets `401` with `WWW-Authenticate: Bearer`. A browser-like request gets `403`:
  one with an `Origin` or `Sec-Fetch-*` header, or whose `Host` is not loopback.
- **Scope.** A read-only consumer holds write power (transfer section, G.3).

**Proposed** (#127; E8's assessment §5, not ruled) [documented, pending]. The decisions sit with the Architect; E8's
§7 lists them.

- **Scheme options.** Either ADR-0020 D12's `oauth2` client credentials with OIDC discovery (A), or one HTTP bearer
  `charterBearer` with per-operation scopes `offering:read`, `activation:read`, `activation:write`, and possibly
  `offering:write` (B, E8's recommendation).
- **Local profile.** One token holding every scope.
- **Missing scope.** Answered `403` with `insufficient_scope`.
- **Hosted login.** The login flow and the token format stay open (ADR-0034 decision 5, clarified 2026-10-28).

**Discovery** [observed]. No discovery mechanism exists. A client is told a base URL and a token.

- **Charter.**
  - From the base URL, it starts at `GET /api/v1/` and follows `_links`: `activations`, `artifacts`, `info`, `kinds`,
    `offering`, `self` and `service-desc`.
  - First Light's plan M1 (a `~/.charter` file with `pid`, `port` and `jar`) is not started.
  - ADR-0034 gives the hosted option "a configured endpoint".
- **Core.** Its service launcher locates the services it starts. Charter is not one of them.

[recommendation] Core should receive an endpoint and a credential from configuration: an environment variable or a
config key. It should never assume it launched the service. This matches the 2026-12-12 ruling, and it is the shape
ADR-0011 already gave its seam ("the seam receives only an endpoint and a credential").

## 7. Error and failure semantics

[observed in both runs] unless marked:

- **Every error is `application/problem+json`** (RFC 9457) with `title` and `status`. A refusal adds a stable `code`
  from `CharterRefusalCode`, which has 74 values and is an open string on `Problem.code`. Seen in the runs:
  - `422 activation_invalid`;
  - `404 activation_not_found`;
  - `404 action_not_found`;
  - `401` with no code.
- **Java:** `ProblemDetails.from(ApiException)` returns `Optional<Problem>`. It is empty when the body is not a Problem,
  such as a proxy page or a cut-off answer.
- **Python:** `Problem.from_json(e.body)`. Unknown members are dropped.
- **Conditional reads.** 30 of the 57 read operations declare a `304` for a matching `If-None-Match`, the effective
  reads and the contract document among them. `getOffering`, `/info`, the API root and the pack item reads do not.
  Writes take `If-Match` and answer `412` or `428`. **Both generated clients raise the 304 as an `ApiException`.**
  That is the generators' design (anything outside 2xx throws), not a contract defect: the contract declares the 304.
- **Content type.** **The Python client cannot decode an `application/yaml` answer.** Two operations answer only in
  it: `getOpenApiDocument` and `getActivationVocabularyContextive`. The client raises status `0`, "Unsupported
  content type". The generator's `*_without_preload_content` variants return the raw response instead. This is
  generator behavior too: the contract declares the type. Both gaps are now caveats in
  [the guide](/guides/generate-a-client/#caveats-for-any-language).
- **Client-side validation.** The Python client validates a request before sending it. `create_activation({})` fails
  locally on the missing `schemaVersion`, so the service's `422` for that case is reachable only by a hand-written
  request.
- **Failure taxonomy** [documented, `service-lifecycle.md`]. Not running, unreachable or too slow is a named error that
  exits non-zero. A wrong identity or contract version is refused by the seam. `stale_input` means rebuild or refuse.
  A 401 or 403 is a transport failure. A refusal is the answer and is passed through. There is no fallback to Python
  for an operation that has moved.
- **Known service-side counterexamples** (transfer section, G.1 and G.4). An empty-body `500` exists. An unmet
  `requires` is not reported as a failure to produce the answer. These are Charter defects. E8 tracks them.

## 8. Core's boundaries today, and the remaining bypasses

Read at Core `main` `5db8b1c` and `v4.0.0rc8` `1d1a0c0`; line numbers are `main`'s and match rc8 unless stated.
Core has no `.importlinter`, and its CI asserts that there is no import-linter job. The boundaries are AST-scan
pytest gates in `tests/architectural/`. The layer chain is `kernel ← charter ← glossary / runtime /
mission_runtime ← specify_cli`. [observed]

### 8.1 Offering consumption

**The seam module.** `src/charter/offering/api.py` exports 12 symbols and is identical at both revisions. Its own
docstring (lines 18–25) says it exists "for the charter facades and the wheel, not as a runtime door". Runtime code
"must NOT" import it. The sanctioned path is `runtime → charter.* facade → charter.offering`. [observed]

**Who imports it.** Only `charter/drg.py`, `assets.py`, `model_routing.py`, `languages.py` and
`activation/drg_activation.py` do. The other facades re-export offering internals directly: `missions.py`,
`mission_steps.py`, `profiles.py`, `packs.py`, `pack_paths.py`, `glossary_packs.py`, `resolution.py`,
`spdd_reasons.py`, `template_catalog.py`, `versioning.py`, `provenance.py` and `primitives.py`. `charter.activation`
makes about 218 offering imports across 68 files, and only one goes through `api`. [observed]

**Reaches from outside `charter`.** The gate `test_runtime_charter_doctrine_boundary.py` freezes 11 lazy reaches into
offering internals in `_LAZY_BASELINE_ALLOWLIST`, and fails on any new one. Dynamic imports are invisible to it.
[observed]

- `specify_cli/cli/commands/charter/pack_asset.py:77`
- `_charter_pack_collect.py`: 6 of the 11 pairs (`service`, `operating_procedures`, `drg.loader`, `artifact_kinds`,
  `pack_paths`, `drg.override_policy`), at 12 import sites
- `pack_tooling.py:141`
- `tool_surface/bundles/codex.py:176`
- `runtime/next/runtime_bridge_composition.py:229`
- `runtime/next/runtime_bridge_io.py:1271` (rc8: 1195)

7 more imports, in 6 files, are `TYPE_CHECKING`-only. [observed]

**Raw reads of pack and graph files outside `charter`:**

- `glossary/entity_pages.py:85`
- `specify_cli/charter_runtime/lint/_drg.py:37`
- `specify_cli/calibration/walker.py:356,401`

### 8.2 Activation establishment and authority

**The seam module.** `charter/activation/api.py` has 80 identity re-exports. [observed]

**Where the ledger lives.** The ledger is defined in **kernel**: `kernel/activation_ledger_store.py:64`
(`.kittify/charter/activation.yaml`), with `read_activation_ledger_raw` (:141) and `resolve_activation_source` (:335).
`charter.activation.activation_ledger` builds on it. [observed]

**Writers bypass the seam** [observed]:

- `charter activate` and `deactivate` use `pack_manager.ActiveCharterManager` directly (`activate.py:69`,
  `deactivate.py:45`).
- `interview.py:204-207` imports `promote_activations`, `effective_set` and `pack_manager`.
- Upgrade paths use `pack_manager` and `charter_yaml_io`.
- Only the rc8 ledger migration uses `api`.

**The baseline.** The shrink-only baseline `charter_activation_boundary_baseline.yaml` holds **227 (file, module)
reaches on `main`** (231 at rc8). A grep finds about 310 non-`api` `charter.activation.*` import lines against 60 through
`api`. [observed]

**Reads of the ledger and charter files past both seams** [observed]:

- `charter/offering/spdd_reasons/activation.py:79-85`, through kernel. This is offering reading activation state.
- `specify_cli/skills/command_renderer.py:404,414-452` reads the ledger through `kernel` and parses `.kittify/config.yaml` with `ruamel`.
- `skills/installer.py:398`
- `cli/commands/charter/status.py:27`
- `charter_runtime/freshness/computer.py:96,376`
- `upgrade/migrations/base.py:15`, `migrate_cmd.py:65` and `state/contract.py:9`

### 8.3 Operational resolution

In-force guidance is resolved in `charter.activation`: `context.build_charter_context` (:161),
`action_governance_bundle.resolve_action_governance_bundle` (:277), `resolver.resolve_project_governance` (:1028) and
`resolve_governance_for_profile` (:1121), and `scope_router.build_with_scope`. **None of them is on
`charter.activation.api`.** [observed]

Their callers import them directly:

- `runtime/next/prompt_builder.py:28-40`
- `invocation/executor.py:32`
- `cli/commands/agent/workflow.py:82`
- `cli/commands/charter/context.py:152`
- `runtime/doctor.py:16`
- `design/context.py:13`

Further sites construct `ActiveCharterService`, the offering filtered by activation, from `charter.activation`
internals. That is a bypass of `api`, though not resolution proper:

- `runtime/resolver.py:281,834`
- `invocation/registry.py:16`
- `analysis_inputs.py:215`
- `org_layer.py:323`
- `pack_asset.py:78`
- `_charter_pack_collect.py`, four sites

### 8.4 Actor-facing guidance delivery

[observed]

- **`spec-kitty charter context`** calls `build_charter_context`.
- **`spec-kitty next`** composes prompts in `runtime/next/prompt_builder.py`.
- **`spec-kitty dispatch`** builds its capsule through `invocation/executor.py:687`
  (`build_charter_context(mark_loaded=False)`).
- **Command skills** render mission-step `prompt.md` files from the pinned open-packs (`a79c363`, the same at both
  revisions). 14 of 30 of those prompts tell the agent to run `spec-kitty charter context --include …`. So delivery
  runs through Core's CLI even when the content is the open packs'.

### 8.5 Service integration

[observed]

- **The service entry.** `specify_cli/services/policies.py:58` defines `CHARTER_SERVICE` with `launchable=False` and
  `start_args=["serve","--worktree",…]`. The launcher refuses a service whose policy says it cannot be launched.
- **Pins.** There is no charter pin. `pins/` holds only `read-service.source.yaml`, for spec-kitty-events.
- **Not found at either revision:** a charter HTTP client, a generated client, a vendored charter contract,
  `CHARTER_WORKTREE_TOKEN`, or a routing proxy, toggle or shadow.
- **Conformance.** `tests/charter/conformance/activation_ledger_cases.yaml` (49 rows) is labelled a "portable corpus"
  for Charter to port. Its runner calls activation internals. Under ADR-0055 D3 it is **[historical]**: Core's
  behavior is not Charter's acceptance oracle.

### 8.6 Documented direction in Core, and its drift

[documented]:

- **Core `main`.** CLAUDE.md :327 and :733, and `docs/plans/4-0-0-milestone-roadmap.md:22` (direction update
  2026-12-10):
  - nothing that integrates the Charter service gates 4.0.0;
  - the frozen seam, the conformance corpus (#6099) and the activation switch (#6518) are 5.0 successor work.
- **The ADRs.** ADR `2026-10-03-1` says "Stage 1 … is reached (#6188)". ADR `2026-10-16-1` says that after the 1.0.0
  remote cutover "the charter service is authoritative for activation … the activation ledger is its mapped local
  copy".
- **`v4.0.0rc8`.** CLAUDE.md :284 and roadmap :238 and :407 still call the frozen seam and green corpus "the 4.0.0 leg".
  This is **[historical]**; `main` supersedes it.
- **Charter's own docs still describe Core as the starter.** `service-lifecycle.md` ("Who starts it") and
  `api/compatibility.md` (rules derived from Core's `charter.offering.api` docstring) are **[historical]** after the
  2026-12-12 endorsement. The amendment of ADR-0011 is not written (transfer section D.10).

### 8.7 Judgement

[interpretation] Core has **named** boundaries, and its ratchets stop the debt from growing. That is their stated
purpose. They are not **coherent seams** for an integration:

1. **Offering.** The offering seam, `charter.offering.api`, is by design not what runtime code calls. A fail-closed swap
   at that module would intercept almost nothing. The effective offering boundary is the set of 16 `charter.*`
   facades.
2. **Activation.** The activation seam is real but thin. The writers and more than 200 reaches sit outside it.
3. **Resolution.** Operational resolution, which is what an integration most needs to replace, has no seam at all.
4. **Authority.** Authority over the ledger is split between `kernel` and `charter.activation`.

**The dated claims are not borne out by the code.**

- Core CLAUDE.md:327 says offering reads "cut over to the `spec-kitty-charter` service through
  `charter.offering.api`", and "(The `specify_cli → charter` import move onto the seam is done, #6188)". ADR
  2026-10-03-1:399 says: "Stage 1 ('Callers move onto the seam') is reached. The seam is `charter.offering.api`".
  The #6188 work moved `specify_cli` from `charter` internals onto the facades. It did not put reads behind
  `charter.offering.api`, which says of itself that it is not a runtime door.
- Core CLAUDE.md:756 says the ledger is read and written "only through that module (`charter.activation.api` from
  `specify_cli`); the kernel resolver `resolve_activation_source` picks the source". The sentence itself admits kernel
  reads. The reads of section 8.2 go past `charter.activation.api` through `kernel`, the writers use `pack_manager`
  directly, and the baseline freezes 227 further reaches into `charter.activation` internals. Main's
  `_baselines.yaml:26` still records `boundary_baseline: 231` against the baseline's 227 rows.

## 9. Experiment: the generated client without Core

**Question.** Can the generated client be exercised independently of Core, before integration, against a locally run
Charter service? **Answer: yes.** [observed, 2026-12-12]

**Setup.**

- No Core checkout, process, `.kittify` or project file was involved.
- The service ran under `env -i`, with `HOME`, `PATH`, `LANG=C.UTF-8` and `TZ=UTC`.
- It listened on `127.0.0.1`. The token came from a mode-600 file and is never shown.
- The content was Charter's own example packs, as of each tag (ADR-0070).
- Temurin 25.0.5 and Python 3.13.

| Run | Client | Service | Result |
| --- | --- | --- | --- |
| A | Python, generated from `contract-charter-v0.2.0-rc.3` (sha256 checked) by openapi-generator 7.26.0 (sha1 checked) exactly as the guide's Step 4 | `service-v0.1.0-rc.3` jar (sha256 checked), example packs of its tag | 12 of 14 answered as the contract says; the 2 others hit the client gaps of section 7 |
| B | `client-java` at `914d0e6` (`charter-client-0.2.0-SNAPSHOT.jar`) | `:deployable:bootJar` at `914d0e6` (sha256 `42c11744…a5a26f57`), example packs of `main` | 9 of 10 answered as the contract says; the other hit the 304 gap. `getOpenApiDocument` decodes in Java (1,174,488 chars) |
| C | Python, generated from the `main` bundle (sha256 `eba00538…761968e`) | as B | 12 of 14; the same two gaps |
| D | Python from rc.3 (run A's client) | as B (`main`) | 12 of 14, the same two gaps: an older client against a newer service on this path |

**What the probes covered:**

- the service's self-description: `getServiceInfo` with the `Charter-Contract-Version`, `Charter-Worktree` and
  `Charter-Source-Fingerprint` headers, and `getApiRoot` with its links;
- the offering: `getOffering` (6 packs) and `getKindTaxonomy` (19 kinds);
- activation: `createActivation` as a `201` with an id and `revision`, and as a `422 activation_invalid`;
  `getActivation`;
- the operational read: `getEffectiveActionContext` for `software-dev/specify` (2 artifacts, with `appliesThrough`,
  the skipped report and an `ETag`), and its 304 with `If-None-Match`;
- refusals: `404 action_not_found`, `404 activation_not_found`, and a `401` with a wrong token;
- actor-facing delivery: `getEffectiveStepPrompt`, a composed prompt of 48,418 characters with its slots and
  diagnostics;
- `getOpenApiDocument`.

**Reproduce.** [`scripts/usability/generated-client/`](https://github.com/spec-kitty/spec-kitty-charter/tree/claude/e7-client-integration/scripts/usability/generated-client)
holds `run.sh`, which runs A end to end, with `exercise.py`, `Probe.java` and a README. The committed probes expect
the two documented gaps, so they report 14 of 14 (Python) and 10 of 10 (Java) and exit 0 when nothing beyond those
gaps goes wrong. This session ran `run.sh` from a fresh work directory and it reproduced run A. [observed]

**Limits.**

- The content was example packs, not open-packs. open-packs proves its content with `pack-doctor`.
- Writes beyond `createActivation` were not exercised: `replaceActivation`, selections, exclusions and pack
  registration.
- macOS and the native binaries were not run.
- The hosted profile and #127 are not built, so the runs used today's unscoped token.

[recommendation] Turn run C into a CI check in this repository: generate the Python client from the bundle and run
`exercise.py` against the `bootJar`. The guide's Python recipe is then tested the way `HowToTest` tests the Java
pins. With that check, Charter owns the evidence that its contract generates a working client in Core's language,
before Core depends on it.

## 10. The five responsibilities, kept apart

| Responsibility | What it is | Charter's offering (contract) | Core today | Who should hold it | Label |
| --- | --- | --- | --- | --- | --- |
| **Offering consumption** | Reading what packs and artifacts exist, their kinds and relations | `getOffering`, `getKindTaxonomy`, `/packs/{packId}/artifacts/…`, references, presets; ETags | Python offering behind the `charter.*` facades; reads open-packs content pinned by digest | Charter answers it; Core reads through the client | [observed] / [approved direction] |
| **Activation establishment and authority** | Deciding and recording what is in force for a project | `createActivation`, `replaceActivation` (a client-chosen id), selections, exclusions, presets; `revision` and `If-Match` | `.kittify/charter/activation.yaml`, written by `charter activate`, `deactivate`, `interview` and upgrade, through `pack_manager` and kernel | ADR-0084: **the service's stored document is the record** once a client uses the service; a local copy is optional and never competes. The interview stays Core's (2026-10-20 ruling) | [approved direction] |
| **Operational resolution** | Computing what applies to one action, deterministically | `getEffectiveActionContext`, `getEffectiveGraph`, the effective reads, `profile-selection`, `model-recommendation` | `build_charter_context`, `resolve_project_governance`, `resolve_action_governance_bundle`, with no seam | Charter (deterministic); Core must not reproduce it (plan M6: "no duplicated resolution logic") | [documented] / [approved direction] |
| **Actor-facing guidance delivery** | Getting the answer to the person or agent doing the work, in their channel | `getEffectiveStepPrompt` (a composed prompt with slots); `_links` to each artifact's text | `charter context`, the `next` prompts, the `dispatch` capsule, rendered skills, and 14 pack prompts that call the CLI | Split. Charter composes content it is able to compose deterministically; the consumer owns the channel, the timing and what the performer sees (K-7: the consumer "keeps the answer's reference with its record of the work") | [interpretation] |
| **Temporary coexistence, then transfer** | Running both while authority moves | — | No routing or toggle | One authority per fact at any time. No duplicate permanent authority (the commission, §13) | [approved direction] |

These five correspond to E5's reference as follows [interpretation, agreed with E5 by message]:

- offering consumption to R3, plus the offering side of R6;
- activation to R5;
- resolution to R6;
- delivery to "delivering guidance to the performer";
- coexistence and transfer to AA-1 to AA-6.

```mermaid
flowchart LR
  subgraph Core["Core (spec-kitty), main 5db8b1c - observed"]
    CLI["CLI: charter context / next / dispatch / skills"]
    F["charter.* facades (16)"]
    OA["charter.offering.api (12 symbols, not a runtime door)"]
    OFF["charter.offering internals"]
    ACTAPI["charter.activation.api (80 re-exports)"]
    ACT["charter.activation internals: context, resolver, pack_manager"]
    K["kernel.activation_ledger_store -> .kittify/charter/activation.yaml"]
    CLI --> F --> OFF
    F -.-> OA --> OFF
    CLI -->|"227 reaches in the baseline"| ACT
    CLI -.-> ACTAPI --> ACT
    CLI -->|"11 lazy reaches"| OFF
    ACT --> K
    OFF -->|"spdd_reasons via kernel"| K
    CLI -->|"command_renderer, freshness, status"| K
  end
  subgraph Charter["Charter service (independent) - observed"]
    API["/api/v1 contract 0.2.0"]
  end
  OP["open-packs CI (hand-written client)"] --> API
  GC["Generated client (this note's experiment)"] --> API
  Core -. "no path today" .- API
```

## 11. Incremental integration alternatives

### 11.1 What the earlier design said, and what changed

[historical] ADR-0021 (2026-10-20) planned:

- Core vendors a generated Python client;
- an anti-corruption proxy in Core routes each `operationId` to the in-process Python or to the service, with a
  shadow route;
- each operation switches on its own, fail closed.

ADR-0055 moved Core's adoption after the service (phase 2), and made the design, not Core's Python, the acceptance
oracle. [approved direction]

[interpretation] Three things make operation-by-operation routing a poor fit now:

1. **Two authorities.** The routing switches **operations**, not **authority**. While the activation reads go to the
   service and the activation writes stay in Python, or the reverse, one project has two authorities. That is E5's
   AA-3 and AA-4 risk, and ADR-0084 forbids it once a client uses the service.
2. **No seam to put the proxy behind.** Core has no seam for the proxy (section 8.7): it would first need the
   facades, the activation writers and the resolution callers routed through one port.
3. **Core's shapes as oracle.** The in-process backend "adapted to the generated client's interface" would make Core's
   Python answer in contract terms. That invites comparing Charter against Core's historical answers, which the
   rulings exclude.

### 11.2 The alternatives

Each step is independent of Legacy, needs no cutover, and keeps one authority per fact.

| Step | What happens | Who | Authority | Precondition | Fits |
| --- | --- | --- | --- | --- | --- |
| **I0. Charter makes the client consumable** | Land #127, the reshape. Release a contract that a service release bundles, so that `/info` names a version that can be pinned. Publish the Java client (#220) and decide on a Python one: publish it, or test the recipe in CI (section 9). Document the two client gaps (done in this branch) | Charter | Unchanged | Architect rulings on #127 (E8, §7) | All alternatives |
| **I1. Verify outside the product path** | Core's CI generates the Python client from the pinned release and runs a consumer test against the pinned service jar, the way Core already pins and tests spec-kitty-events. No user-facing code calls it | Core CI; Charter supplies the harness | Unchanged; the ledger stays Core's | I0 (a release that can be pinned) | AA-1 |
| **I2. Content-first delivery, opt-in** | For a project that opts in, a read-only command or the M2 script fetches `getEffectiveActionContext` and `getEffectiveStepPrompt` from a service the deployer runs, configured by endpoint and credential. Failures are reported, never hidden as "nothing applies" | Core or a standalone script; the deployer runs the service | Per project: the opted-in project's activation lives in the service, so ADR-0084 holds for it; non-opted projects keep the ledger | I1; ruling D1 (per-project authority) | AA-2 |
| **I3. One port in Core** | Core consolidates its consumers behind one port, defined in generated-client terms: the 16 facades, the activation writers and the resolution callers. One adapter is in-process today, one is the client. It is chosen **per project**, not per operation | Core (5.0 successor line) | Per project, as I2 | Core's own planning; no Legacy change | AA-6, with D2 |
| **I4. Activation transfer per project** | `charter interview` and `activate` write through `replaceActivation` under the project's id. `.kittify/charter/activation.yaml` becomes an optional, mapped copy (ADR-0084 D2; Core ADR 2026-10-16-1) | Core | Moves to the service, per project, once | I3 | AA-5 per project, not global |
| **I5. Retire Python resolution** | When every supported project is on the service, remove the Python resolution and offering reads | Core | Service only | I4 for every project; Architect's call | — |

```mermaid
flowchart TD
  I0["I0 Charter: #127, release that can be pinned, publish/verify clients"] --> I1
  I1["I1 Core CI: generated client vs pinned jar, no product path"] --> I2
  I2["I2 Opt-in projects: delivery from a deployer-run service"] --> I3
  I3["I3 Core: one port, adapter chosen per project"] --> I4
  I4["I4 Activation written through the client, ledger = copy"] --> I5
  I5["I5 Retire Python reads when no project needs them"]
  D1{{"D1: per-project authority rule"}} -.-> I2
  D2{{"D2: stateless resolve read?"}} -.-> I3
```

```mermaid
sequenceDiagram
  autonumber
  participant P as Performer (agent/person)
  participant C as Core CLI (opted-in project)
  participant S as Charter service (deployer-run)
  Note over C: endpoint + credential from configuration (never "I started it")
  C->>S: GET /api/v1/info (bearer)
  S-->>C: 200 contractVersion, instance, fingerprint
  C->>C: refuse if 0.y differs from the pinned contract
  C->>S: GET /activations/{projectId}/mission-types/{mt}/actions/{a}/context (If-None-Match)
  alt 200
    S-->>C: EffectiveActionContext + ETag
  else 304 (raised by the generated client)
    C->>C: keep the held answer
  else problem+json refusal
    S-->>C: 4xx/5xx with code
    C->>P: report the refusal; never "nothing applies"
  end
  C->>S: GET …/actions/{a}/prompt
  S-->>C: composed prompt + slots
  C->>P: deliver in Core's channel, record activation id + revision with the work
```

### 11.3 AA-6, resolution against a consumer-supplied document, needs a decision

[observed] The contract has no stateless "resolve this document" read. Every effective read is under a stored
activation.

A consumer can approximate one: `replaceActivation` under its own id, then read. [observed in the contract;
`createActivation` exercised in section 9] But under ADR-0084 decision 1, a stored document becomes the record once a
client uses the service. So resolution against the consumer's document without moving authority needs one of two
things [interpretation]:

- **(a) A ruling.** The Architect rules that a document written only to obtain a resolution does not make the service
  the record for that project. This weakens ADR-0084 and invites two copies.
- **(b) A contract addition.** Charter adds a deterministic read that takes an `ActivationConfig` in the body and
  answers the action context without storing it. Example: `POST /effective/action-context`, scope `offering:read`.

[recommendation] (b). It keeps ADR-0084 whole, uses the deterministic function directly, and makes AA-6 real. It is a
contract addition, and so an Architect decision (D2).

## 12. Decisions referred

To the dispatcher, for the Architect. None is taken here.

| Id | Decision | Options | This note recommends |
| --- | --- | --- | --- |
| D1 | The coexistence rule during transfer | Per operation (ADR-0021 D3 and D5 as written); **per project** (the service is the record for projects that use it, the ledger for the rest); one global transfer | Per project. It is the only one that keeps one authority per fact throughout and matches ADR-0084 D1's "once a client uses the service" |
| D2 | A stateless resolution read for AA-6 | (a) a ruling that a stored document used only for resolution does not move authority; (b) a new contract read with no store; (c) no AA-6 | (b) |
| D3 | The Python client: published by Charter, or verified only | Publish it beside the Java zip (#220); or keep "generate your own" and gate the recipe in CI | Gate the recipe in CI now (small); decide publication with #220 |
| D4 | Amend ADR-0021 | Mark D3 to D5 (proxy, shadow, per-operation switch) as superseded by the per-project path, if D1 is ruled so | Amend with D1 |
| D5 | Amend ADR-0011 and `service-lifecycle.md` | Record independent deployment: the deployer owns the lifecycle; Core-managed startup is one supported arrangement | Already directed on 2026-12-12; the amendment is unwritten (transfer section D.10). Re-scope #70, which still reads "core starts and stops the charter service per worktree" |
| D6 | #127 (E8, §7: scheme, scopes, version, tokens, entitlement, env name, ADR) | — | E8's recommendations; add `offering:write`, since open-packs CI registers packs |

Core-side facts for Core's own planning, not filed here (issue rules: "core work is not filed here until
incorporation"):

- CLAUDE.md overstates the offering and activation seams (section 8.7).
- Resolution has no seam.
- The ledger reads go past both seams through `kernel`.

## 13. What this strand changed, and what it did not

**Changed on this branch:**

- this note;
- `scripts/usability/generated-client/`: `run.sh`, `exercise.py`, `Probe.java` and a README;
- two caveats added to [Generate your own client](/guides/generate-a-client/), for the 304 and for `application/yaml`
  in Python;
- the engineering-notes index.

**Not done:**

- **No Core change.** Core was only read.
- **No Legacy branch touched**, and no RC9 work interrupted.
- **No issue filed.** The two client gaps are documentation findings and are fixed here. The CI check of section 9 is
  a recommendation (D3), awaiting the dispatcher.
- **Not exercised:** writes beyond `createActivation`, pack registration through the client, macOS and the native
  binaries, and the hosted profile.

**Adversarial review (in-session subagents).**

- **Who reviewed.** One reviewer subagent in this session, which also wrote the note. It got the files and the
  sources, not this session's conclusions, and was asked to find what is wrong. It is not independent of this session:
  it shares the model, the session and the prompt author.
- **What it found and how each was handled.** Fixed: three MEDIUM findings:
  - the Core claims were not quoted verbatim (now quoted from CLAUDE.md:327, :756 and ADR 2026-10-03-1:399);
  - the resolution-caller list mixed in `ActiveCharterService` constructors (now split);
  - the `application/yaml` gap also covers `getActivationVocabularyContextive`.

  Folded in: eight LOW findings and two NIT:
  - not every read declares a 304;
  - the pass counts of the runs;
  - the `TYPE_CHECKING` count;
  - the units of the 11 reaches;
  - the `command_renderer` line;
  - `run.sh` failing fast on a startup timeout and on a reused directory;
  - the source of the 2026-12-12 ruling;
  - #70;
  - approximate import counts;
  - "generator behavior" for "generator limitation".
- **What was checked.** Core's counts and lines on the first pass came from a census subagent. This session
  spot-checked them before using them, and the reviewer re-checked a sample.

## References

- The commission: Wayfinder `claude/confident-sagan-5q30br`, `dispatch/2026-12-12-operation-enlightened-kitty.md`, §9.
- [ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/),
  [ADR-0022](/adr/0022-contract-versions-start-at-0-x/),
  [ADR-0020](/adr/0020-offering-and-activations/) D12,
  [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/),
  [ADR-0034](/adr/0034-local-and-hosted-deployment-options/),
  [ADR-0055](/adr/0055-cutover-sequencing-the-java-service-first/),
  [ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/).
- [For contract consumers](/development/contract-consumers/), [Versioning and compatibility](/api/compatibility/),
  [Service lifecycle](/architecture/service-lifecycle/), [Generate your own client](/guides/generate-a-client/).
- Core, read only:
  - `src/charter/offering/api.py`
  - `src/charter/activation/api.py`
  - `src/kernel/activation_ledger_store.py`
  - `src/specify_cli/services/policies.py`
  - `tests/architectural/test_runtime_charter_doctrine_boundary.py`
  - `tests/architectural/charter_activation_boundary_baseline.yaml`
  - `docs/adr/4.x/2026-10-03-1-…`
  - `docs/adr/4.x/2026-10-16-1-…`
  - `docs/plans/4-0-0-milestone-roadmap.md`
- Issues: #127, #128, #217, #220, #70 (open: "core starts and stops the charter service per worktree"; to be re-scoped
  with D5), #485.
