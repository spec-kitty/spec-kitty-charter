---
title: "First Light A1: service API adequacy"
description: Whether the charter service API at 80f820fa serves the nine consumer needs for four consumer types, with executed evidence and the gaps typed.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - adr/0020-offering-and-activations
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - development/contract-consumers
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the current behavior at 80f820fa, the evidence behind each finding and which findings need a decision.
  - profile: governance-lead
    guidance_text: Read the summary and the decision requests; the evidence labels say what is observed and what is only intended or hypothesized.
---

# First Light A1: service API adequacy

**Status: investigation note, not a decision.** Part of the [First Light reconnaissance](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/).
Scope, baseline and evidence labels: [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Consolidated reading:
[synthesis](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/).

<!-- cspell:ignore REPR CHAL MISUND UNREC -- classification and row codes used only on these pages -->

Operation First Light, assessment A1. Assessment only: nothing here is designed, built or commissioned. Candidate
shapes in section 7 are hypotheses that name a gap's minimum, not proposals.

## Summary

- **The API is complete as declared and broad for reading.** All 79 operations on the 71 paths are built; none is
  reserved, and two are held at the switch gate for an unasserted `500` only. Discovery, effective state, provenance,
  change signals and the error model are solid for a conventional tool and adequate for an agent. [CURRENT-IMPLEMENTATION]
- **It is narrow where the undertaking needs it most.** Two needs have no carrier in the API at all: external
  authoritative homes (N4) and structured applicability (N5). Two more lack their key part: the reason for a decline
  (N3) and non-normative resources other than assets (N9). A fifth, inspection before adoption (N6), is partial: the API cannot show an unmet `requires`,
  cannot tell a cascaded selection from a deliberate one, and has no preview of an activation write. [CURRENT-IMPLEMENTATION, observed]
- **The selection grain is the whole artifact, and the cascade is wide.** Selecting one directive with a cascade
  into `procedure` selected 28 procedures; selecting one mission type with `depth: 0` selected 94 artifacts. Each is
  stored as an ordinary selection. A narrowing `refines` pulled in, in full, the very artifact it narrowed and the
  provision it meant to drop. (E19, E20, E27b, E55) [CURRENT-IMPLEMENTATION, observed]
- **Edge `reason` and `when` never reach a reader.** They are accepted at registration and dropped from every read
  (pack references, effective references, effective graph). (E25, E28) [CURRENT-IMPLEMENTATION, observed]
- **Reading guidance with its text costs one call per artifact.** An action context of 71 artifacts carries no text;
  fetching it took 71 more reads and about 20 s on loopback. There is no batch or embed. (E56, E57) [CURRENT-IMPLEMENTATION, observed]
- **Change signals exist but are coarse.** `ETag`, `governanceFingerprint` and `Charter-Source-Fingerprint` move when
  an overridden upstream artifact changes, but nothing says which artifact, and the registration listed no affected
  activation. A pin to a version not held is dropped at write (`droppedPins`) or refused, never held. (E37 to E49) [CURRENT-IMPLEMENTATION, observed]
- **Gaps split roughly evenly** between missing capability (CAP) and representation (REPR) in the API, with several
  that are really service semantics (hand-off to A2, section 8).

## 1. Scope, baseline and method

**Question.** Does the Charter API serve the consumer needs N1 to N9 of the delivery mapping (v2, section 1) for the
four consumer types: a human contributor, an AI collaborator, a conventional tool and an organization administrator?

**Baseline (pinned).**

| Item | Pin |
|---|---|
| Contract | `contracts/charter/openapi.yaml@80f820fa`, `info.version: 0.2.0-SNAPSHOT` (line 4), 71 paths (lines 148 to 288) |
| Service | main 80f820fa build, jar sha256 `42c11744…a26f57` (byte-reproducible; the run recipe is in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/)) |
| Content | spec-kitty-open-packs 88c38e6b: built-in, foundation, writing, testing, refactoring, architecture, planning-analysis configured |
| Consumer evidence | [Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/) (N1 to N9, L1 to L9, D1 to D7), taken as given |

**Method.**

- Inventory from the contract and the controllers.
- 78 executed requests (E1 to E78) against a private instance on port 18093 with a scratch config root.
- Four tiny probe packs, registered through the API, to test what open-packs content alone could not show: a narrowing
  `refines` with an edge reason, an external reference, and an org pack overridden by a project pack.
- The service was stopped afterwards.
- Commands and trimmed answers are in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/). The run recipe and
  the probe packs are in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/).
- No observation was made on rc.3. Where rc.3 is mentioned, it is historical evidence.

**Tags.**

| Tag | Meaning |
|---|---|
| HISTORICAL-EVIDENCE | From the reconnaissance or the mapping, not re-run here |
| CURRENT-IMPLEMENTATION | Observed on the instance (E-number) or read in source at 80f820fa |
| INTENDED-ARCHITECTURE | Stated by an ADR, the contract's prose or a development doc |
| HYPOTHESIS | An inference or a candidate shape not tested |
| PROPOSED-CHANGE | A change suggested for a document or a decision. None of these is an API design |

## 2. Resource model and operation inventory

### 2.1 The resource model

[INTENDED-ARCHITECTURE, ADR-0020 D1, D7; CURRENT-IMPLEMENTATION, E1]

- **Three top-level resources.**
  - The *offering*: the configured packs and the kind taxonomy.
  - *Packs*: each pack's artifacts, presets and registrations.
  - *Activations*: a stored document per active charter, with its effective reads as sub-resources.
- **Pack-scoped reads** answer what a pack *holds*. **Effective reads** answer what is *in force* under one activation,
  with state, reason, provenance and fingerprints.
- **Text lives only on pack-scoped reads.** An effective item links to its pack read through `artifact` (E13).
- **Entry point.** The client starts at `GET /api/v1/` and follows `_links` (E1). The root links `activations` with
  `method: POST` only: there is no collection read.

### 2.2 Operations, grouped

All 79 operations are built. No controller method carries `@ReservedOperation`; the controller says so at
`service/activations/src/main/java/ai/speckitty/charter/activations/infra/api/ActivationController.java:62@80f820fa`.
All 26 contract tags have a controller that implements the generated interface. Two operations are **held** at the
switch gate (`contracts/charter/scenarios/switch-gate.yaml:23,67@80f820fa`): `deleteActivation` and
`getPackRegistration`. Both are held only because no scenario can make their storage fail with a `500`; both work
(E23). "Held" restricts Core's switch, not other consumers. [CURRENT-IMPLEMENTATION]

| Group | Paths | Operations | Exercised here |
|---|---|---|---|
| Service and contract | `/`, `/info`, `/openapi.yaml` | `getApiRoot`, `getServiceInfo`, `getOpenApiDocument` | E1, E76, startup |
| Offering and taxonomy | `/offering`, `/offering/kinds` | `getOffering`, `getKindTaxonomy` | E2, E4 |
| Pack registration and removal (writes) | `/packs`, `/packs/{packId}`, `/pack-registrations/{id}`, `/packs/{packId}/relationships`, `/packs/{packId}/artifacts/{kind}/{id}` (DELETE) | `registerPackFromSource`, `registerPackFromArchive`, `deletePack`, `getPackRegistration` (held), `putPackRelationship`, `deletePackRelationship`, `deletePackArtifact` | E22 to E24, E29, E34, E37 |
| Per-artifact authoring (writes) | `/packs/{packId}/artifacts/{directive,styleguide,paradigm,toolguide}[/{id}]` | 8 register/put operations | not exercised |
| Pack reads | `/packs/{packId}`, `/doc`, `/presets[/{id}]`, `/artifacts`, typed reads for agent_profile, asset (+payload), skill, routing_catalog, glossary (context, term), mission_type (type, step, skeleton), generic `/{kind}/{id}`, `/references` | 21 GET operations | E5 to E7, E15, E25, E54, E66 to E70, E74, E75 |
| Activation document (writes and reads) | `/activations`, `/activations/{id}`, `/packs`, `/selections/…`, `/exclusions/…`, `/presets/{presetId}` | `createActivation`, `getActivation`, `replaceActivation`, `deleteActivation` (held), `listActivationPacks`, select, unselect, deactivate, reactivate, `applyActivationPreset` | E8, E18 to E21, E30, E31, E41 to E49, E63 to E65, E77 |
| Effective reads | `/activations/{id}/artifacts` and the typed effective reads, `/references`, `/vocabulary/{terms,contextive,taboos}`, `/skipped`, `/tensions`, `/graph` | 21 GET operations | E9 to E17, E28, E32, E33, E35 to E39, E60, E72, E73 |
| Task-oriented reads | `…/mission-types/{mt}/actions/{a}/{context,prompt,profile-selection}`, `/roles/{role}/profile-selection`, `/task-types/{t}/model-recommendation` | 5 GET operations | E56, E59, E61, E71 |

### 2.3 Operations the needs call for that do not exist

[CURRENT-IMPLEMENTATION: absent from the contract and answered 405 or 404]

| Absent operation | Evidence | Consequence |
|---|---|---|
| List the stored activations | `GET /activations` is 405 (E64); no path in the contract | An administrator cannot enumerate what is governed (HISTORICAL-EVIDENCE: recon §4) |
| Read a pack's relationships | `GET /packs/{id}/relationships` is 405 (E26) | Edges can be written but not read back as authored (with their `reason`) |
| Read an anti-pattern | `kind_not_found`, 404 (E52); `rejects` references carry empty `_links` (E54) | A consumer told "this styleguide rejects X" cannot read X |
| Read a template | `kind_not_found`, 404 (E53); `?kind=template` is 400 (E50) | Authoring resources other than assets are invisible (L8) |
| Preview an activation write | No dry-run on the eight activation writes; dry-run exists only for pack registration and removal (E22, E23) | See N6 |
| Read an activation's history | No path | Adoption evidence (N7) is only the current revision |

## 3. Need × API matrix

Adequacy: **Full**, **Partial** or **None**, for the need as the mapping states it.

| Need | Operations that serve it | Adequacy | Executed evidence | Gaps (section 5) |
|---|---|---|---|---|
| **N1** Select practices without importing unrelated obligations | `createActivation` / `replaceActivation` (`selected.<kind>`); `selectActivationArtifact` with `cascade` and `depth`; `listEffectiveArtifacts` | **Partial**. Whole-artifact selection without cascade imports nothing (E8, E11: the two directives and the locked fallback profile in force, nothing else). Any cascade reaches far (E19: 28 procedures from one directive; E55: 94 artifacts from one mission type at `depth: 0`). No sub-artifact grain | E8, E9, E19, E21, E55 | G1, G2, G4 |
| **N2** Adapt locally, keep the authoritative home, know when it changes | Same-id layer replacement, seen in `graph.layerOverrides` (E33); `refines` / `overrides` edges via registration; `ETag`, `governanceFingerprint` | **Partial**. Replacement works and is visible (E32, E33). A narrowing `refines` cannot narrow: selecting the refiner cascaded the whole refined artifact and its other `requires` (E27b). After the overridden upstream text changed, the overriding activation's tags moved but no read named the change, and `activationsAffected` was empty (E37 to E40) | E27b, E28, E32 to E40 | G1, G3, G5, G6 |
| **N3** Decline with a recorded reason | `deactivateActivationArtifact`; `deactivated.<kind>`; `skipped.skippedDeactivated` | **Partial**: the decline works and is reported (E17). **None** for the reason: a `reason` member is refused on the document (E30) and on the exclusion write (E31), and the skipped entry has no such field | E17, E30, E31 | G7 |
| **N4** Refer to an authoritative home outside Charter | None | **None**. Edge endpoints must be URNs of the closure; an `https://` target was refused `drg_schema_error` (E29). The taxonomy lists no reference kind (E4). `implemented_by` appears in the taxonomy but is refused as "unknown relation" in an authored graph (E4, E29) | E4, E29 | G8 |
| **N5** Applicability and proportionality as part of meaning | Directive `scope` (prose), `enforcement` (three values), edge `when` (accepted, dropped) | **None** structurally. `scope` is served as prose (E7); `when` is dropped from every read (E25, E28); no read filters or explains by applicability. `appliesThrough` says *how* an item reached a context (`action`/`project`, E57), not *whether* it applies | E7, E25, E28, E57 | G3, G9 |
| **N6** Inspect the effective composition and its transitive obligations before adoption | `listEffectiveArtifacts`, `getEffectiveArtifact`, `getActivationSkippedReport`, `getEffectiveGraph`, `listEffectiveArtifactReferences`, `getActivationTensions`; registration `dryRun` for packs | **Partial**. Strong after the fact: state, reason, required, policy, provenance, a 14-bucket skipped report (15 with `depth`), tensions, graph, fingerprints. Weak before and on transitivity: an unmet `requires` is silent (E14 to E17: DIRECTIVE_045 requires two procedures, none in force, no bucket reports it; the effective graph shows no edge); a cascaded selection is stored as `selected` and later reads say `reason: selected` (E20); no activation dry-run. The workaround is a throwaway activation (E21) | E9 to E17, E20, E21, E22, E23, E72 | G2, G4, G10 |
| **N7** Keep composing, approving, activating and consuming apart, with adoption evidence | Pack registration (compose); activation document (activate); effective reads (consume); `revision` and `ETag` | **Partial**. Composing and activating are separate resources, and writes need `If-Match` (E18, E63). There is no approve state, no actor or reason on a write, no history read; the document excludes per-entry provenance and applied presets by ruling (`contracts/charter/schemas/ActivationConfig.yaml:29@80f820fa`). Mapping holds N7 provisionally in Wayfinder's records | E18, E20, E63 | G11 (A2) |
| **N8** Consume text without Core or the CLI, reproducibly, with revision identity | Pack reads with text (E6, E7); `getEffectiveStepPrompt` (E59); asset payloads (E75); `revision`, `governanceFingerprint`, `Charter-Source-Fingerprint`, `Charter-Contract-Version` | **Partial**. Consumable without Core (every call here used only `curl`). Revision identity on every answer. But text costs N+1 (E57), the shipped step prompt instructs Legacy CLI commands (E59), built-in pack documents answer 404 (E66 to E68), and a fingerprint cannot be resolved back to the text it named (ADR-0085 d5). Reproducibility by pin is not available (E41 to E49) | E6, E7, E57 to E59, E66 to E68 | G5, G12, G13, G14, G15 |
| **N9** Keep authoring resources available without making them normative | Asset list, descriptor and payload, pack and effective (E74, E75); assets are not activatable | **Partial**. Assets are served, with their own media type, and an asset is in force when its pack is in the closure, without a selection. Templates are not served at all (E50, E53); there is no informative or reference-only state for anything else | E50, E53, E74, E75 | G16 |

### 3.1 By consumer type

| Consumer | What the API serves well | Where it fails them |
|---|---|---|
| **Human contributor** | Nothing human-shaped beyond a registered pack's README (`getPackDocument`). JSON and YAML only | Built-in pack documents and `getPack` answer `404 pack_not_found` for a configured pack (E66 to E68); text needs `jq` and two calls; the M2 "readable mode" is a script concern |
| **AI collaborator** | The action context with `appliesThrough`, state and reason (E56); the step prompt as text (E59); profile selection (E71); vocabulary and taboos (E73); conditional reads (E60, E61) | N+1 for text (E57); the prompt is CLI-bound (E59); edge reasons and `when` are lost (E28), so caveats never reach the agent; profile selection answered only the fallback (E71) |
| **Conventional tool** | OpenAPI 3.1 served with `ETag` (E76); problem+json with stable `code`; keyset paging with `next` (E12); `ETag`/304 on most reads; `If-Match`/412/428 on writes | The contract version is a SNAPSHOT label on `main` (honest there; on rc.3 it was a defect, D2, HISTORICAL-EVIDENCE); no published client (a generated Java client builds but is not released); undeclared 304 on pack reads (E62) |
| **Org administrator** | Registration with `dryRun`, diagnostics and `notices` (E22, E23, E37); version rule (E34); pack-level `If-Match` | No activation list (E64); one all-powerful bearer token, no scopes (section 4); `activationsAffected` empty for a content-only change (E37); no history of activation writes |

## 4. Cross-cutting qualities

| Quality | Observed | Adequacy | Tag |
|---|---|---|---|
| **Read granularity** | The effective list and context answer references with state, not text (E9, E56). The effective item has no text either (E13). Text is on the pack read, one call per artifact: 71 extra calls, 208 KB, about 20 s for one context (E57). Single reads take 0.1 to 0.37 s on loopback (E58). There is no batch read, embed or `?include=text` | Inadequate for the agent read path; M2's five reads multiply it | CURRENT-IMPLEMENTATION |
| **Inspection before adoption** | `dryRun=true` on pack registration and removal returns the outcome and `notices` without writing (E22, E23). The eight activation writes have none. A selection's answer lists `applied` and `skipped` only *after* the write (E19). A throwaway activation works as a preview (E21) but leaves a stored document, and there is no list to find it again | Partial | CURRENT-IMPLEMENTATION |
| **Change signalling** | `ETag` on effective reads covers revision and closure packs; `governanceFingerprint` ties an answer to document and packs; `Charter-Source-Fingerprint` changes with the configured source (E2, E25, E38). `staleIds`, `pinNotHeld`, `droppedPins` exist (E17, E49). After an upstream change to an overridden artifact, item `ETag` and fingerprint moved but no field named the artifact, `overridden` and `staleIds` were empty, and `activationsAffected` was empty (E37 to E39). Pack-scoped `ETag` appears to be pack-wide: an asset list and that asset's payload carried the same tag (E74, E75) | A change can be detected, not explained | CURRENT-IMPLEMENTATION; pack-wide tag is HYPOTHESIS |
| **Contract and version identity** | `Charter-Contract-Version` on every answer including 401 and 304 (E3, E60); `/info` gives contract, service version, worktree and source fingerprint; `/openapi.yaml` is served with an `ETag` (E76). On `main` the label is `0.2.0-SNAPSHOT`, which is correct for an unreleased build; ADR-0022 starts versions at 0.x | Adequate on `main`; distribution gap on releases (D2) | CURRENT-IMPLEMENTATION; HISTORICAL-EVIDENCE for rc.3 |
| **Error model** | Every non-2xx is `application/problem+json`; refusals carry a stable `code`; transport failures carry none (E3, E18, E63, E65). The status page documents retry classes (`docs/development/http-status-codes.md:33-46@80f820fa`). Misleading: `getPack` and `getPackDocument` of a configured built-in pack answer `404 pack_not_found` "is a built-in pack: it is read-only and has no registration summary" (E66 to E68): the pack exists. An unreadable artifact reads as 404 (D3, HISTORICAL-EVIDENCE) | Good model, two misleading answers | CURRENT-IMPLEMENTATION |
| **Auth** | One bearer token per worktree on every request; no token is 401 with `WWW-Authenticate: Bearer` (E3); a browser or foreign host is 403 before the token (`http-status-codes.md`, 403 row). No scopes: the token that reads also registers, deletes packs and rewrites activations. Scoped tokens and hosted login are intended (ADR-0020 D12, ADR-0034, open question 7) | Adequate for one person on loopback; inadequate for read-only agents and for separating an administrator | CURRENT-IMPLEMENTATION; INTENDED-ARCHITECTURE |
| **Pagination** | Keyset cursor bound to the set's tag, `first`/`next` links, `summary` counts for the whole set, `pageSize` 1 to 200 (E10 to E12; `contracts/_shared/parameters/PageSize.yaml`). The body's `page` member was `null` while a `next` link was present (E12) | Adequate; follow links, not `page` | CURRENT-IMPLEMENTATION |
| **Hypermedia** | Root, activation and item links lead everywhere a client needs (E1, E8, E13, E16), including the `artifact` link from an effective item to its text. Dead ends: `rejects` targets have empty `_links` (E54); no `artifact` link from a `layerOverrides` loser; no link from an effective item to what it overrides. Write links carry `method` | Useful; a few dead ends where the needs sit | CURRENT-IMPLEMENTATION |
| **Idempotency and concurrency** | Sub-resource writes require `If-Match` (428 without, E18); a stale tag is 412 with "read it again" (E63); `If-None-Match: *` makes `PUT` create-only (E42: 412 on an existing id). A write that changes nothing answers the same revision (contract, `selections` path). The pack version rule refuses same-version different-content (E34) | Good | CURRENT-IMPLEMENTATION |
| **Persistence** | Activations survived a restart with the same config root (E78) | Adequate | CURRENT-IMPLEMENTATION |
| **Offline / no-service** | Validation, schemas and digests work offline through pack-doctor; resolution needs the service (HISTORICAL-EVIDENCE, recon §4). No offline resolver or exported effective snapshot exists in the API | Partial | HISTORICAL-EVIDENCE |

## 5. Gap register

Class: **CAP** missing capability, **REPR** unsuitable representation, **DOC** documentation, **DIST** distribution.
Owner: **API** (the contract's surface) or **A2** (service semantics; noted and handed off, section 8).

| # | Gap | Class | Owner | Needs | Maps to | Evidence | Tag |
|---|---|---|---|---|---|---|---|
| G1 | Selection and narrowing stop at the whole artifact. A narrowing `refines` adds the refined artifact in full and its other obligations | CAP (or REPR of content, AD-1 b) | A2 for `refines` meaning; API only if provision grain is chosen | N1, N2 | L1, P8 | E27b, E28 | CURRENT-IMPLEMENTATION |
| G2 | A cascade's reach is not shown before the write, and `depth` bounds only `suggests` | CAP (preview) | API | N1, N6 | L7, P10 | E19, E21, E55 | CURRENT-IMPLEMENTATION |
| G3 | Edge `reason` and `when` are accepted and never served | REPR | API (and A2 if the merge discards them) | N2, N5, N6 | L3, P9 | E25, E28 | CURRENT-IMPLEMENTATION |
| G4 | A cascaded selection is indistinguishable from a deliberate one; per-entry provenance is excluded from the document by ruling | CAP | A2 (ruling), API (a read could still derive it) | N1, N6, N7 | L7, P10, Q1 | E20; `ActivationConfig.yaml:29@80f820fa` | CURRENT-IMPLEMENTATION; INTENDED-ARCHITECTURE |
| G5 | Change signals say *that*, not *what*: no per-artifact change notice for a replaced upstream; `activationsAffected` empty for a content-only change; a fingerprint cannot be resolved to text | CAP | A2 (what counts as affected), API (representation) | N2, N8 | L2, P9; ADR-0085 d4, d5 | E37 to E40 | CURRENT-IMPLEMENTATION |
| G6 | A pin is never held: create via `POST` refuses `version_not_held` (E77), create via `PUT` and every other write drop it into `droppedPins` (E49). Two create routes behave differently for the same document | CAP (held gap, ADR-0085 d2) + REPR (two create semantics) | A2 | N2, N8 | L9, P13 | E41 to E49, E77; `paths/activations.yaml:18-20`, `paths/activations_activationId.yaml:77-78@80f820fa` | CURRENT-IMPLEMENTATION; INTENDED-ARCHITECTURE |
| G7 | No decline reason anywhere on the activation surface | CAP | API (document and skipped report) | N3 | L4, P7 | E30, E31, E17 | CURRENT-IMPLEMENTATION |
| G8 | No reference to an authoritative home outside Charter | CAP | A2 (model), then API | N4 | L5, P6 | E29, E4 | CURRENT-IMPLEMENTATION |
| G9 | Applicability is prose; no read filters or explains by it | CAP + REPR | A2 (resolution), API (exposure) | N5 | L6, P11 | E7, E25 | CURRENT-IMPLEMENTATION |
| G10 | An unmet `requires` is silent in every read (skipped report, graph, references) | CAP | API (a read bucket), A2 (whether it should refuse) | N6 | L7, P10, Q4 | E14 to E17 | CURRENT-IMPLEMENTATION |
| G11 | No approve state, no actor or reason on activation writes, no history read | CAP | A2 (N7 stays in Wayfinder's records, by the requester's disposition of 2026-12-06; no ADR allocates it) | N7 | — | E20; ADR-0084 | CURRENT-IMPLEMENTATION (observed); the allocation is a provisional disposition, not an ADR |
| G12 | Text costs one call per artifact; no batch or embed on the effective list or context | REPR | API | N8 | D3, P5 | E56 to E58 | CURRENT-IMPLEMENTATION |
| G13 | `getPack` and `getPackDocument` answer `404 pack_not_found` for a configured built-in pack; built-in packs serve no README | REPR (status) + CAP (doc) | API | N8 | D3 | E66 to E68 | CURRENT-IMPLEMENTATION |
| G14 | Shipped step prompts instruct Legacy CLI commands | REPR (content) | Open Packs, not the API | N8 | P14 | E59 | CURRENT-IMPLEMENTATION |
| G15 | No list of activations | CAP | API | N7, N8 | D3 | E64 | CURRENT-IMPLEMENTATION |
| G16 | Templates and anti-patterns are not served; `rejects` targets are dead links | CAP | API (read kinds), A2 (whether anti-patterns are served artifacts, ADR-0052) | N9, N6 | L8, P12 | E50 to E54 | CURRENT-IMPLEMENTATION |
| G17 | One unscoped token; read-only consumers hold write power | CAP | API and deployment (ADR-0020 D12) | all | — | E3; status page 403 row | CURRENT-IMPLEMENTATION (observed); the remedy is INTENDED-ARCHITECTURE |
| G18 | Doc drift: 304 on pack reads (E62) is not declared in the contract or the status page; `implemented_by` is in the taxonomy but refused when authored (E29); http-status-codes row 422 omits that only `POST` refuses an unheld pin | DOC | API docs | — | D5 | E62, E29, E77 | CURRENT-IMPLEMENTATION |
| G19 | No released contract, no published client, explicit config root required | DIST | release (M3) | N8 | D1, D2, D4, P4, P5 | recon §4 | HISTORICAL-EVIDENCE |

**Count.** By primary class: CAP 12 (G1, G2, G4, G5, G7, G8, G9, G10, G11, G15, G16, G17), REPR 5 (G3, G6, G12,
G13, G14), DOC 1 (G18), DIST 1 (G19). G6, G9 and G13 carry both CAP and REPR. Ten gaps are wholly or partly A2's
(G1, G3, G4, G5, G6, G8, G9, G10, G11, G16).

## 6. Responsibility view

What the API carries today, and what it leaves to each consumer. Solid boxes are exposed by the API; dashed boxes
are left to the consumer; red boxes are needs with no carrier on either side, so the consumer works around them in
prose or by restating content.

```mermaid
flowchart LR
  subgraph Consumers
    HC[Human contributor]
    AI[AI collaborator]
    CT[Conventional tool]
    OA[Org administrator]
  end

  subgraph API["Charter API (exposed)"]
    R1[Discover: root, offering, kinds, OpenAPI]
    R2[Register and remove packs; dry-run; notices]
    R3[Store activation: select, deny, preset, cascade]
    R4[Resolve: effective list, item, skipped, tensions, graph]
    R5[Task reads: action context, step prompt, profile, vocabulary]
    R6[Text: pack artifact read, asset payload]
    R7[Signal: ETag, revision, governanceFingerprint, droppedPins]
  end

  subgraph Left["Left to the consumer"]
    C1[Fetch text item by item and assemble it]
    C2[Preview a write: throwaway activation, then compare]
    C3[Remember why: cascade origin, decline reason, approval]
    C4[Explain a change: diff text between fingerprints]
    C5[Find activations: keep their ids]
    C6[Render for people: Markdown, readable mode]
  end

  subgraph NoCarrier["No carrier on either side"]
    X1[Refer to an external authoritative home - N4]
    X2[Narrow or select a provision - N1, N2]
    X3[Structured applicability - N5]
    X4[Edge reason and caveat - lost at read]
    X5[Unmet requires - silent]
    X6[Templates and anti-patterns as non-normative reads - N9]
  end

  HC --> R6 & C6
  AI --> R5 & R6 & C1
  CT --> R1 & R4 & R7 & C4
  OA --> R2 & R3 & C5
  R3 -.-> C2
  R4 -.-> C3
  R7 -.-> C4
  R5 -.-> C1
  C3 -.-> X4
  R4 -.-> X5
  R3 -.-> X2
  R6 -.-> X6
  AI -.-> X1 & X3

  classDef left stroke-dasharray: 5 5
  classDef nocarrier fill:#fde2e2,stroke:#b00020
  class C1,C2,C3,C4,C5,C6 left
  class X1,X2,X3,X4,X5,X6 nocarrier
```

**Reading the view.** [HYPOTHESIS, from the evidence above]

- The API owns *resolution*: what is in force, from where, and why it was skipped.
- It also owns *identity*: revisions and fingerprints.
- Consumers own *assembly* (text, rendering) and *memory* (why something was chosen or declined, who approved it).
- The red group is what the mapping calls forced restatement. It cannot move to the consumer without the consumer
  keeping a parallel guidance library, so it needs either a service capability (A2) or finer content (AD-1 b).

## 7. Minimal candidate shapes (hypotheses only)

Each line names the smallest API-side shape that would close a gap. None is designed, preferred or proposed. Each
depends on an A2 semantics decision first where marked.

| Gap | Candidate shape (HYPOTHESIS) | Depends on |
|---|---|---|
| G12 | An opt-in text embed on the effective list and the action context (a query flag), or one batch read of artifacts by URN | — |
| G2, G10 | A `dryRun` on activation writes answering the would-be `applied`, `skipped` and an `unmetRequires` bucket | A2 on whether unmet `requires` refuses or reports |
| G4 | A derived `reason: cascaded` (with the root) on effective items, computed at read, if the document must stay provenance-free | A2 ruling of 2026-10-31 |
| G3 | `reason` and `when` carried on reference items and graph edges | A2: confirm the merge keeps them |
| G7 | An optional reason on a deny entry and on the skipped entry | A2: document shape (ADR-0020 D4) |
| G8 | A reference kind, or a relation whose target is an external locator, served read-only | A2: model (AD-3) |
| G15 | `GET /activations` scoped to what the token may see | Auth model (G17) |
| G13 | `getPackDocument` for built-in packs, and a status for "exists but not registered" other than 404 | — |

## 8. Hand-offs to A2 (service semantics)

[HYPOTHESIS that these are semantics, not surface]

1. **`refines` meaning.** E27b shows that a narrowing `refines` cascades into the refined artifact. Is that intended? (G1)
2. **Cascade breadth.** `depth` counts only `suggests`; `requires` and hard relations are walked in full, so one
   mission type at `depth: 0` selected 94 artifacts (E55). Is that the intended reach? (G2)
3. **Edge reasons.** Does the layer merge discard `reason` and `when`, or only the read DTOs? (G3)
4. **`activationsAffected`.** E37 shows a content-only change to an artifact in the closure of `probe-override` with
   `activationsAffected: []`. ADR-0085 d4 says a registration "reports the activations it changes". Does "changes"
   exclude content? (G5)
5. **Pins.** `POST` refuses an unheld pin; `PUT` and other writes drop it. Is the asymmetry deliberate, given ADR-0085
   d2 says reads report `pinNotHeld`, while in practice a pin is never stored unheld, so `pinNotHeld` stays empty? (G6)
6. **Anti-patterns.** Authored (ADR-0052) and targets of `rejects`, yet not a served kind. (G16)
7. **N7.** No ADR allocates adoption evidence or approval; the requester's disposition of 2026-12-06 keeps them in Wayfinder's records provisionally. (G11)

## 9. Proposed documentation changes

[PROPOSED-CHANGE: documentation only]

- `docs/development/http-status-codes.md`: add the 304 that pack-scoped reads answer (E62). Make the 422 row say only
  `createActivation` refuses an unheld pin.
- The kind taxonomy, or the CRG authoring docs: state that `implemented_by` is derived, not authored (E29).
- The quickstart (M1, M2): say that text is one extra call per artifact, and that `rejects` targets are not readable.
- M2's acceptance record: note G3 and G10, so that "why an artifact applies" is not read as full inspection (as the
  mapping's section 4 already asks).

## 10. Limits

- One run, one machine, loopback, warm JVM. Latencies (E57, E58) are indicative, not a benchmark.
- Per-artifact authoring writes, preset application, the relationship write and delete, the glossary, skill, routing
  and model-recommendation reads were not exercised. Their inventory status comes from source.
- The probe packs are minimal. Behavior with the full open-packs closure under an override was not tested.
- Nothing was run on rc.3. The rc.3-only observations quoted (the SNAPSHOT contract label on a release, refusal of
  7 of 9 org packs) are historical evidence.
- The pack-wide `ETag` reading (section 4) rests on one pair of answers.

## Appendix A. Evidence index

All requests are in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/), numbered E1 to E78; setup and probe
packs are in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/). Key items:

| E | What it shows |
|---|---|
| E1, E4 | Root links; kind and relation taxonomy (no reference kind) |
| E6, E7 | Pack read carries the directive's full structured text; `scope` is prose |
| E8 to E13 | Activation create; effective list with state, reason, provenance; item without text |
| E14 to E17 | DIRECTIVE_045 `requires` two procedures; neither in force; no read reports it |
| E19 to E21 | Cascade into `procedure`: 28 selected and stored as `selected`; with `depth: 0`, 2 |
| E25, E27b, E28 | Probe `refines` with a reason: reason dropped; refined artifact cascaded in full |
| E29 | External URL target refused at registration |
| E30, E31 | Decline reason refused on document and on exclusion write |
| E32 to E40 | Org artifact overridden by a project pack; upstream text change: tags move, nothing names it |
| E41 to E49, E77 | Pins: dropped (`PUT`) or refused (`POST`), never held |
| E50 to E54 | Templates and anti-patterns not served; dead `rejects` links |
| E55 to E59 | Mission-type cascade (94); action context without text; N+1 cost; CLI-bound prompt |
| E60 to E65 | 304 on reads; 412, 428, 405 and 404 answers |
| E66 to E70 | Built-in packs: `404 pack_not_found` for `getPack` and `getPackDocument` |
| E71 to E76 | Profile fallback; tensions; taboos; assets and payload; OpenAPI served |
| E78 | Activations persist across a restart |
