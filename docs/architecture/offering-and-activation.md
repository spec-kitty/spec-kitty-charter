---
title: Offering and activation
description: "The /offering tree, the activation document, its closure read, the per-artifact writes and their cascade, the two ways core builds one, and how each maps onto the service."
doc_status: draft
updated: 2026-12-15T00:00:00Z
type: Architecture
kind: Explanation
related:
  - adr/0088-mission-independent-consultation
  - adr/0020-offering-and-activations
  - adr/0019-packs-resource-model-and-hypermedia
  - adr/0013-persistent-deactivation
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - architecture/packs-resource-model
  - architecture/resolution-model
  - api/service-contract
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the offering tree, the activation document and how each resource maps onto the service.
  - profile: core-maintainer
    guidance_text: Read this for the two ways the seam registers or builds an activation and what it stores locally.
  - profile: contract-consumer
    guidance_text: Read this for the request sequences, the conditional headers and the answers to expect.
---

# Offering and activation

The design behind [ADR-0020](/adr/0020-offering-and-activations/). The API has three top-level
resources, one for each concept in the glossary:

- **`/packs`** — the Charter Packs this service knows
  ([Packs resource model](/architecture/packs-resource-model/)).
- **`/offering`** — the Charter offering, the offer side: what can be used, merged from the packs
  in force.
- **`/activations`** — Active charters, the activation side: which of the offering is in force for
  one activation, and the effective charter that follows.

An activation is a document the service stores. Its key, `activationId`, is opaque: the service
knows nothing of projects.

> **Status:** partly built. The activation register (create, read, replace, delete), the closure read and the five
> per-artifact writes (select, unselect, deactivate, re-activate, apply a preset) with their cascade are built
> ([#291](https://github.com/spec-kitty/spec-kitty-charter/issues/291),
> [#360](https://github.com/spec-kitty/spec-kitty-charter/issues/360)). Since PR B of the layer-merge mission
> (2026-11-08) the layer merge is built and two of the four effective reads, `artifacts` and `skipped`, answer; since
> PR C (2026-11-09) the effective graph and the effective action context answer too, so no operation of the activation
> set is reserved any more ([The effective reads](#the-effective-reads)).
> The rest of this page is the design decided by ADR-0020 and
> [ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/). [What the labels mean](/#status).

## The resource tree

```text
/                                              API root
├── info
├── packs …                                    Charter Packs: what exists (ADR-0019)
├── offering                                   the offer side: what can be used
│   ├── artifacts{?kind}                       merged artifacts with policy facts        R2
│   │   └── {kind}/{artifactId}                one artifact, with provenance             R2
│   ├── graph                                  the merged graph                          R3
│   ├── presets                                presets the packs in force offer          R4
│   ├── kinds                                  the kind taxonomy                         R18
│   └── mission-types/{missionType}/actions/{action}                                     R5
│       └── context{?depth}                    the walk (built; moved in a 0.x minor)    R1
└── activations                                the activation side; POST: create, service-minted id
    └── {activationId}                         PUT, GET, DELETE (built)                  R9
        ├── packs                              the closure the document builds on (built)
        ├── selections/{kind}/{artifactId}     PUT select (cascade), DELETE unselect (built)
        ├── exclusions/{kind}/{artifactId}     PUT deactivate (cascade), DELETE re-activate (built)
        ├── presets/{presetId}                 PUT apply a preset (built)
        ├── artifacts{?kind,state}             effective: state, policy, reason (built)  R9
        ├── skipped                            the skipped report (built)                R9
        ├── graph                              the activation-filtered graph (built)     R9
        └── mission-types/{missionType}/actions/{action}/context{?depth}   effective (built)   R9
```

Every resource under `activations` is declared in the contract (#125). The built ones are `POST /activations`,
`PUT`, `GET` and `DELETE /activations/{activationId}` and `GET …/packs`, which the behavioral `@contract` scenarios in
`contracts/charter/scenarios/activation-register.feature` pin, and the five per-artifact writes (`selections`,
`exclusions`, `presets`), which `activation-selections.feature` and `activation-presets.feature` pin. Two effective
reads, `artifacts` and `skipped`, are built since PR B; `effective-reads.feature` and `layer-merge.feature` pin them.
The other two, `graph` and the effective context, are built since PR C; `effective-graph-and-context.feature` pins
them. Neither answers `501` any more and neither carries `x-reserved`: no operation of the activation set is
reserved (ADR-0020 D8), and the reservation machinery stays, with a planted-contract control, for a later reservation.
The R-numbers are the read inventory's ([#94](https://github.com/spec-kitty/spec-kitty-charter/issues/94)).

## Two answers for one action

| | The walk | The effective context |
|---|---|---|
| Path | `/offering/mission-types/{mt}/actions/{a}/context` | `/activations/{id}/mission-types/{mt}/actions/{a}/context` |
| Schema | `ActionContext` | `EffectiveActionContext` |
| Answers | What the offering says governs the action | What applies under one activation: filtered, with exclusions and the skipped report |
| Freshness | `governanceFingerprint` | `governanceFingerprint` and the activation's `revision` (built, PR C; the other effective reads carry the same two) |

The two never share a URL or a schema, so a client cannot mistake one for the other (ADR-0018 D1).

## The activation document

```json
{
  "activationId": "4b1f6c1e-6d2a-4bb5-9a1f-1c0f0c8d2e11",
  "revision": "sha256:9c1e…",
  "config": {
    "schemaVersion": 1,
    "packs": [{ "packId": "spec-kitty-internal", "version": "1.2.0" }, { "packId": "event-driven" }],
    "missionTypes": ["software-dev"],
    "selected": {
      "directive": ["EVD_001", "EVD_002", "EVD_003"],
      "tactic": ["domain-event-capture"]
    },
    "deactivated": { "directive": ["EVD_004"] },
    "environment": {
      "facts": [{ "facet": "built-in::language", "values": ["java"] }]
    }
  },
  "_links": {
    "self": { "href": "/api/v1/activations/4b1f6c1e-6d2a-4bb5-9a1f-1c0f0c8d2e11" }
  }
}
```

The values are illustrative; the schemas are in the contract (`Activation`, and `ActivationConfig`, canonical as
JSON Schema 2020-12 in `contracts/offering/schemas/`). Per-entry provenance, context activations and applied presets
are not part of the document (ADR-0020, amendment of 2026-10-31). The answer carries no `summary` and no
`governanceFingerprint`; `summary` moves to the effective artifact list
([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) D5). Since PR B it does carry
`denyNotApplied`, the stored deny entries that the required floor or a lock overrides (present only when there is one,
judged against the packs of the closure), so its strong `ETag` is no longer the quoted `revision`: it covers the
revision and the closure's digest, as an effective read's does ([The effective reads](#the-effective-reads); decision
`01M6Y11E55YP5TG1EJ1MDKCFRP`). `revision` is still in the body and is still what a write's answer sends as its `ETag`.
`GET` honors `If-None-Match` and answers `304` without a body when it matches.
`config` is the `ActivationConfig`: the whole document a client authors. Core keeps its own file
layout and maps it to and from `config` in one seam module. Everything else is the service's: `revision` (also the
`ETag`) and the links. `_links` holds `self`; the answer carries no write links (`edit`, `select`, `exclude`, …).

**Canonical form.** The service stores ids as the offering's artifact ids, sorted and without
duplicates. An empty deny list is refused, never stored. `revision` is the `sha256:` digest of the RFC 8785
serialization of the canonical `config`. A `PUT` of a fetched `config` answers `200` with the same
`revision` (the write's `ETag`), for a document the offering has not made stale (ADR-0059 D4): a stale document is served as stored, and
writing it back is refused until the client removes the ids the offering no longer has (`422`) and the deny entries
on artifacts now required or locked (`409`). A write evaluates its preconditions before it judges the document
(RFC 9110 §13.2.2): a stale `If-Match`, or `If-None-Match: *` on a stored id, answers `412` whatever the document
names, and takes no closure snapshot. The body is read first, though, and the strict reader refuses a body it cannot
bind as it reads it: a create or a replace whose body has an unknown member, a `null`, a duplicate key or more than
1 MiB is `422 activation_invalid` even when its precondition would fail. The document is judged against its closure
only after the precondition holds.

**Absent means none** ([ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) d10). Each list
has three states: absent, `[]` and a list of ids. An absent `selected.<kind>`, `activatedKinds` or `missionTypes`
puts nothing in force, the same as `[]`, `skill` included; the two stay distinct on the wire. `packs` is required: a
create or replace without it is `422 activation_invalid` at `/packs` (ruling B3-4, #704). Core's per-kind default differs ([DIV-203](/conformance/divergence-register/)).

**Storage.** The file adapter keeps each document at `<config-root>/activations/<encoded id>/activation.json`,
holding exactly the canonical bytes. The encoded id is the id in lower case, a `-`, then a hexadecimal bitmap of
its upper-case letters (`aBc` is `abc-2`), so ids that differ only in case never share a directory on a
case-insensitive file system, and the name decodes back to the id. A write goes to a temporary file beside it, forced to the device, and an atomic
move replaces the target; a lock in the process, striped over a fixed number of locks by the encoded id, serializes each id's
read-compare-write. This is safe
for one process; several processes over one root are out of scope
([#349](https://github.com/spec-kitty/spec-kitty-charter/issues/349)).

## The closure read

`GET /activations/{activationId}/packs` (`listActivationPacks`) answers the packs a document builds on: the
`depends_on` and `parent_pack` closure rooted at its `packs`, in dependency order. Each
item has the offering's pack shape, `OfferingPack`, with the facts of each resolved dependency. A pack outside the
closure is never judged, so an unrelated broken pack does not refuse it; a closure that does not compose is refused
with the offering's `500` codes, naming the pack. Its `ETag` covers the revision and the closure's packs, and it
answers `304` when `If-None-Match` matches. Neither this read nor `GET /activations/{activationId}` sends
`Charter-Source-Fingerprint`.

`/offering` stays the catalog of what is available, whatever an activation names: it composes each configured pack's
own closure, serves the packs whose closure composes and lists the others in `refusedClosures` (ruling B3-3).
A write is checked against the closure alone: an id no pack of the closure holds is refused `422 activation_invalid`,
and a deny entry on a must-have item of a governing preset in the closure, or on an artifact a pack of the closure
locks, is refused `409` ([DIV-204](/conformance/divergence-register/),
[DIV-205](/conformance/divergence-register/)). Locks come from each pack's policy file, at the highest level along the
closure ([ADR-0063](/adr/0063-pack-mutability-policy-file/)). Each write and each closure read takes exactly one
verified snapshot of the closure, so one request never mixes two states of the packs.

## Mode 1: register an existing document

Core already has a document, for example after migrating a project's flat keys.

```mermaid
sequenceDiagram
  participant Core as Core seam
  participant Svc as Charter service
  Core->>Svc: PUT /activations/{id} (ActivationConfig)
  alt new id
    Svc-->>Core: 201 Created, Location, ETag, Activation
  else existing id
    Svc-->>Core: 200 OK, ETag, Activation
  end
  Core->>Core: map Activation.config onto its own files
```

Refusals, in the order they are judged: first the preconditions, `400` for malformed validators (an `If-None-Match`
other than `*`, or both headers), and `412` for a stale `If-Match` or `If-None-Match: *` on a stored id; then the
document, `422 activation_invalid` (unknown pack, kind or artifact, with `violations`), and `409 artifact_required`
or `artifact_locked` (the document deactivates what a pack requires or locks; `requiredBy` names each pack with the
`parent_pack` chain it is inherited through). A refused precondition takes no closure snapshot, and nothing is stored
on any refusal. A body that does not parse as `ActivationConfig` at all is refused `422` as it arrives, before the
service sees it. Mode 1 is built.

## Mode 2: build, then fetch

Core runs its interview against the service, one per-artifact write at a time. Mode 2 is built.

```mermaid
sequenceDiagram
  participant Core as Core seam
  participant Svc as Charter service
  Core->>Svc: PUT /activations/{id}, If-None-Match: *, {"schemaVersion": 1}
  Svc-->>Core: 201 Created, ETag r1
  Core->>Svc: PUT …/presets/{presetId}, If-Match: r1
  Svc-->>Core: 200 ActivationChange, ETag r2
  Core->>Svc: PUT …/exclusions/directive/EVD_004, If-Match: r2
  Svc-->>Core: 200 ActivationChange, ETag r3
  Core->>Svc: GET /activations/{id}
  Svc-->>Core: 200 Activation, revision r3, ETag t3 (the closure tag)
  Core->>Core: map Activation.config onto its own files
```

- Instead of the first `PUT`, a client without an id of its own sends `POST /activations`
  and reads the minted id from `Location`.
- Every sub-resource write needs `If-Match`. Without it the answer is `428`; with a stale one,
  `412`, and the client fetches again before it retries.
- A select cascades over the graph and stops at a deactivated artifact, which the `skipped` report
  names. A deactivation records only the artifact named, never the cascade. [The cascade](#the-cascade) has the
  rules.

## The per-artifact writes

Five operations change one part of a stored document (ADR-0020 D6):

| Operation | Request | What it changes |
|---|---|---|
| `selectActivationArtifact` | `PUT …/selections/{kind}/{artifactId}`, body `cascade`, `includeDeactivated` | Adds the artifact to `selected.<kind>` (or the id to `missionTypes` for kind `mission_type`), with what [the cascade](#the-cascade) reaches; clears the target's own deny entry |
| `unselectActivationArtifact` | `DELETE …/selections/{kind}/{artifactId}` | Removes the artifact from `selected.<kind>` (or `missionTypes`); nothing else, no cascade |
| `deactivateActivationArtifact` | `PUT …/exclusions/{kind}/{artifactId}`, body `cascade` | Adds a deny entry for the named artifact alone and unselects it, with what only it kept |
| `reactivateActivationArtifact` | `DELETE …/exclusions/{kind}/{artifactId}` | Removes the artifact's deny entry (a deny list it empties is dropped); nothing else, no cascade |
| `applyActivationPreset` | `PUT …/presets/{presetId}`, body `force` | Replaces each key the preset lists; see [Presets](#presets) |

An `If-Match` that is neither `*` nor one quoted sha256 tag (the revision or the `getActivation` tag) breaks its pattern and is `400`, before anything else is judged. All
five operations declare that `400`. Every other answer comes from one flow (`ActivationWrites`), in this order:

1. The preconditions, before the packs are read: no `If-Match` is `428`, an id nothing is stored under is
   `404 activation_not_found`, and an `If-Match` that names neither the stored revision nor the current
   `getActivation` tag is `412` ([either tag](#either-tag-if-match)).
2. The body, the path's kind and the body's `cascade`, still before the packs are read. A body fault is
   `422 activation_invalid` at its pointer: a member the schema does not declare, a `null`, a value of the wrong
   type, an empty `cascade`, a body that is too large, not JSON or missing. The inbound adapter records the fault while it
   reads the body and the use case refuses it here, so a bad body never comes before `428`, `404` or `412`. A kind the
   operation does not take is `422` with a violation at `/kind` (`mission_type` on the exclusions path included); a
   `cascade` that mixes `all` with kinds is `422` with a violation at `/cascade`, and a token that names no kind a
   document gates is `422` with the violation `unknown_kind` at that item (`/cascade/0`, …). `createActivation` and
   `replaceActivation` are not in this flow: they still refuse a bad document as they read it.
3. One verified view of the closure for the whole request (NFR-007): every walk and the rules check read it.
4. The path id against that closure: an id it does not hold is `404 artifact_not_found`, or
   `404 mission_type_not_found` for a mission type; a preset it does not hold is `404 preset_not_found`. A write
   sees only the closure (FR-010): an artifact or preset held only by a pack outside it is not found. An unselect
   or a re-activate also proceeds for an id the closure no longer holds when the stored list it removes the id from
   still names it (`selected`, or `missionTypes` for a mission type; `deactivated`): step 5 drops it as a stale id.
   An id in neither place is still `404`.
5. The computed document. A document equal to the stored one is a no-op: `200` with the same revision, an empty
   `applied` and `cleared`, and nothing stored. Any other is judged by the document's rules and stored by a
   compare-and-set at the loaded revision (`412` when another writer came in between). Every id is judged
   (FR-017), but the required or locked floor only on the deny entries the write adds. A deny entry stored before a
   pack upgrade put its artifact on the floor is tolerated, not applied
   ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) D4): a write of another id answers as if
   it were not there, and keeps it. Only a deactivate adds a deny entry, so only `deactivateActivationArtifact`
   declares `409`. `createActivation` and `replaceActivation` judge the whole document they are sent.

   A stale id is dropped on write
   ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/#amendment-2026-11-06) A5). Before
   the write computes anything, it removes from the stored document every id the closure no longer holds (a
   pack upgrade removed it), in `selected`, `deactivated` and `missionTypes`, and reports them in `dropped`. A
   dropped id is a change, so such a write is never a no-op and answers a new revision. An unselect or a
   re-activate whose path names a stale id the stored list still holds is such a write: `200`, the id in
   `dropped` only, a new revision. A select or a deactivate of an id the closure no longer holds is still
   `404 artifact_not_found` (step 4), as is an unselect or a re-activate of an id in neither the closure nor the
   stored list, and those writes drop nothing. An unknown pack is not dropped: every per-artifact and preset
   write stays `422 activation_invalid` (`unknown_pack`), and the client recovers with `replaceActivation`. A
   pinned version the closure does not hold is dropped by every write but a create and listed in `droppedPins`
   (B1); `createActivation` refuses it (`version_not_held`). `createActivation` and `replaceActivation` drop
   no artifact id: an unknown id in the body the client sends is `422`.

A per-artifact write has no body list for a pointer to index, so a `422` the document's rules raise on the computed
document points at the whole request (`""`), and keeps the codes and the details.

Each write answers an `ActivationChange` with the new revision as its `ETag` (never a closure tag). `applied` lists every id the write
added to or removed from `selected`, `deactivated` or `missionTypes`; `cleared` lists the deny entries it removed;
`dropped`, present only when there is one, lists the stale ids it dropped first. `applied` and `cleared` are measured
after that drop, against the stored document without the stale ids, so a dropped id appears only in `dropped`, even
when the path of an unselect or a re-activate names it;
`skipped` is the write-time report of the cascade, never what a read leaves out (the effective reads report that).
`warnings` lists each artifact the write puts in (a select, or the additions of a preset) that a read will not put in force
(`enhanced_target_not_in_force`, `overridden`), `[]` when none; a removal (an unselect, a deny) warns of nothing; the write still succeeds (DIV-237). A write's path has no `GET`, so the answer carries no `self`: its `up` link names the
activation.

### Presets

`applyActivationPreset` resolves the preset in the activation's own closure; when two packs of the closure hold one
preset id, the last in merge order wins (rule C29, ADR-0053 d6; a child pack's copy replaces its parent's at one level,
operator decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`, and two unrelated copies at one level are refused, C34). Each key the preset lists replaces that key of the document
([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) D6): each `selected.<kind>` it lists becomes
exactly its members, and `activatedKinds` and `missionTypes` are replaced when it lists them. A key it does not list
is left as it is, and so are `packs` and `environment`, which a preset never names. A preset lists a key when its file
holds at least one member for it, so an empty list counts as not listed: the packs read an absent list and an empty
one alike. A kind a document cannot gate (`template`, `asset`) is left out of `activatedKinds`.

Without `force`, a member the document denies is not selected and its deny entry stays. With `force: true`, the deny
entries of the preset's members are cleared and reported in `cleared`. A preset never adds a deny entry and walks
nothing, so its `skipped` report is empty. A replaced key's dropped ids are in `applied`; a kind is never an entry.

A member the closure no longer holds (a stale preset) is selected as the preset says, and the rules refuse the result
`422 activation_invalid`, with a violation `unknown_artifact` at the whole request whose detail names the artifact,
not the preset. Nothing is stored. A broken preset is a fault of its pack, not a silent skip. The operation's
description documents this refusal, and a scenario of `activation-presets.feature` pins it.

## The cascade

A select or a deactivate with a `cascade` walks the closure's graph from the named artifact
([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) D2, as revised on 2026-11-05;
[ADR-0013](/adr/0013-persistent-deactivation/) D2 to D5). `cascade` is the kinds the write may change, or exactly
`["all"]` for every kind; without it the write touches the named artifact alone. A select of kind `mission_type`
never cascades: its `cascade` is checked for its shape and then ignored, and so is `includeDeactivated`.

**What a walk follows.** The five relations `requires`, `suggests`, `refines`, `scope` and `instantiates`, forward,
with no depth limit, and `<pack>::` targets resolved in the closure. Each node is visited once, so a cycle ends and
each artifact on it is selected once. **`enhances`** is walked the same way, in its declared direction, from the
enhancer to what it enhances ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/#amendment-2026-11-06)
A4, [DIV-207](/conformance/divergence-register/)): selecting an enhancer with a cascade selects its target, and
selecting a target selects no enhancer. It has no rule of its own: no pull, at write or at read. No other relation is
followed (D2.5).

**Lineage** (D2.4, [DIV-206](/conformance/divergence-register/)). For a profile the walk reaches, the walk passes up
the whole `specializes_from` chain and follows only `requires` and `scope` from each ancestor; their targets join the
walk as if the profile wrote them. An ancestor passed through is never put in force and never reported, and the
`cascade` scope does not filter it. A denied ancestor stops the pass-through there and is reported.

**Mission types.** No `cascade` scope admits a mission type, `["all"]` included. A walk that reaches one never puts it
in `missionTypes` and never makes it a deactivate candidate: it is reported in `skippedByScope`, and a selected one
stays selected.

**Select.** The target and every artifact the walk reached of a kind in scope join `selected`. The walk stops at
every deny entry of the document except the target's own, which the select clears. What the walk did not select is reported in `skipped`:

| Bucket | What it holds |
|---|---|
| `skippedByScope` | Artifacts the walk reached of a kind outside `cascade` |
| `skippedDeactivated` | Each denied artifact the walk stopped at, with `viaRequires` (it was reached over `requires`) and `requiredBy` (for each way to it, the artifact that put it in the walk; see below) |
| `unreachedBehindDeactivated` | Artifacts that lie only behind a denied artifact: a walk without the stops would reach them, this one did not; whatever the scope |
| `skippedShared` | Empty for a select; see the deactivate below |

**Who is named.** `requiredBy` and `referencedBy` name only an artifact an `ArtifactReference` can name and the
contract means. The service follows each way back from the reported artifact, one predecessor level at a time, past
a template, an asset, a lineage ancestor (to the descendant it was passed from) and an unselected intermediate.
`requiredBy` names the nearest artifact of a kind a document gates that is not an ancestor passed through;
`referencedBy` names the nearest artifact active after the write. Among the nearest, the first in code-point order
is named, so the choice does not depend on the order the walk recorded its ways in (activation mission finding F3,
re-review R2: the name is a deterministic pointer, not a winner of a contest).

**`includeDeactivated`** (ADR-0013 D4, [ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/#amendment-2026-11-06)
A3). The walk stops only at the deny entries of a kind outside the `cascade` scope. The select clears the deny
entries the walk passes through within the scope: the target, what it reached of a kind in scope, and each ancestor
it passed whose kind is in scope (cleared, never selected). A denied artifact outside the scope keeps its deny entry:
the walk stops there and reports it in `skippedDeactivated`, with what lies only behind it in
`unreachedBehindDeactivated`, as it does without `includeDeactivated`. A denied ancestor of a kind outside the scope
stops the lineage the same way. Nothing the walk does not pass through is cleared.

**Deactivate.** The named artifact gets the only deny entry, and leaves `selected`. A locked artifact is refused
first, `409 artifact_locked`, and so is a required one, `409 artifact_required`, naming the packs, and nothing changes,
unless an active override of the required artifact satisfies the requirement in the document as the write will store
it (rule W26, [DIV-204](/conformance/divergence-register/); an enhancement never satisfies, and no override satisfies a
lock). The refusal comes before the walk; the document the write computes, cascade included, is judged again before
it is stored. With a cascade:

1. The target's own walk follows the cascade's relations and the lineage, as the select walk does, and stops nowhere
   (ADR-0059 amendment of 2026-11-06), so a cascading deactivate undoes a cascading select. The candidates are what
   it reached that is selected and of a kind in scope, less the required or locked floor: a floor artifact is never
   a candidate.
2. A shared walk starts from the other active artifacts (`selected` and the required or locked floor, less the target
   and the candidates), crosses the cascade's relations with the lineage, and stops at the target and the deny
   entries. A candidate it reaches is shared; an active enhancer's target is reached over `enhances` like any other
   edge. The walk goes on through a shared candidate, so what that candidate reaches is shared too, in one walk.
3. Each shared candidate stays selected and is reported in `skippedShared`. Its `referencedBy` is the nearest
   artifact active after the write back along the shared walk's ways. Every other candidate leaves `selected`; none
   gets a deny entry.
4. A selected floor artifact the target's walk reached stays a start of the shared walk, so it and what only it
   reaches stay selected. It is reported in `skippedShared` only when another active artifact reaches it, with
   `referencedBy` the nearest such artifact. One that no other active artifact reaches is not reported: it was never
   a candidate, and no artifact is named as what keeps itself. The shared walk runs whenever the target's walk
   reached a selected artifact in scope, so it runs for a floor artifact even with no candidate.

A deactivate's `skippedByScope` lists only the out-of-scope artifacts the target reached that are selected; one that
is not selected is left alone and not reported.

**`enhances` at read** (ADR-0059 amendment A4, [#103](https://github.com/spec-kitty/spec-kitty-charter/issues/103)).
An enhancement is returned only when it is itself active. There is no automatic read-time pull: an enhancer does not
come into force because its target does, nor a target because its enhancer does. This supersedes the read-time pull
ADR-0059 D2.2 ruled on 2026-11-05. Since PR B the effective list and skipped report apply it, and add the operator's
ruling Q8: an enhancer is in force only while a target of its enhancement is (DIV-224). Reading `E enhances T` from
the side of `T`, "T is enhanced by E", is the effective graph's and the action context's, built since PR C: the graph
holds the edge, and the context's `enhancements` member lists the enhancers in force of each node it names.

**Who owns what.** `packs` owns the traversal: `Reachability` runs every walk on `GraphWalk` over the closure's edges
(`reach`), and `ClosureView` exposes it. `activations` owns the policy:
`CascadeRules` plans each walk (`ReachPlan`) and reads its answer (`Reach`) as pure functions; it walks nothing
itself. One `ClosureQueries.snapshot` per request gives the verified view every walk and the rules check read.

```mermaid
sequenceDiagram
  participant C as ActivationController
  participant S as Selection or exclusion service
  participant P as PacksSession
  participant Q as ClosureQueries
  participant V as ClosureView (Reachability)
  participant R as CascadeRules
  participant DB as ActivationRepository
  C->>S: write (If-Match, kind, id, cascade)
  S->>DB: load, check the revision
  S->>P: open the session
  P->>Q: snapshot(packs), once
  S->>R: plan the walk
  S->>P: reach(plan)
  P->>V: reach
  S->>R: apply the answer: the change
  S->>DB: compare-and-set the new document
  S-->>C: ActivationChange, new revision
```

## The effective reads

Four reads answer what an activation puts in force: the artifact list and the skipped report since PR B (FR-013 to
FR-017, FR-020, FR-021), the graph and the action context since PR C (FR-018, FR-019, FR-020, FR-021). The rules that
decide it are in [Resolution model](/architecture/resolution-model/#what-is-in-force) and
[Composition and activation rules](/architecture/composition-and-activation-rules/) (E1 to E22).

| Read | Request | Answers |
|---|---|---|
| `listEffectiveArtifacts` | `GET /activations/{id}/artifacts{?kind,state,pageSize,pageCursor,env,include}` | Every winning artifact of an activatable kind in the activation's merged closure, with `state`, `reason`, `required`, policy, `packId`, `level`, `satisfiedBy` and `suggestion`; `summary` counts the whole set |
| `getActivationSkippedReport` | `GET /activations/{id}/skipped` | Each artifact not in force once, in the typed bucket of its first deciding rule, with the activation's `revision` |
| `getEffectiveGraph` | `GET /activations/{id}/graph` | The nodes in force, the merged edges among them and the layer overrides of those nodes (PR C) |
| `getEffectiveActionContext` | `GET /activations/{id}/mission-types/{mt}/actions/{a}/context{?depth,env,include}` | What ADR-0018's walk reaches from one action's step over the artifacts in force, its suggestions, its `enhancements` and the skipped report (PR C) |

"In force" is `state=active`; use `state=active` for it. Items are ordered by kind, then id in code-point order, and
paged by a keyset cursor over `(kind, id)`.

**Applicability.** The list, the item and the action context take a repeatable `env=<facet>:<value>[,<value>]` and
`include=considerations`. Each in-force item that writes `applicability` conditions carries `applicability`:
`applicable`, `inapplicable` (with its failed conditions) or `undetermined` (with its open ones). The list also carries
the combined `environment`, with each fact's origin (the activation or the request) and its classification against the
established facts (supplement, refinement or contradiction), and an `inapplicable` index. The marks change nothing
else in the answer: no language or environment takes an item out of force, and an inapplicable item is never exempt
(D1). A fact the closure cannot resolve is `422 validation_failed` (`environment_facet_unknown`,
`environment_value_unknown`, `environment_facet_ambiguous`, `environment_value_cardinality`). The tag digests the `env`
and `include` lens, so one tag never serves two environments
([Resolution model](/architecture/resolution-model/#applicability)).

**Buckets of the skipped report.** `staleIds` (a selected or denied id no pack holds), `denyNotApplied`,
`overridden` (with `overriddenBy`), `missionTypeNotInForce`, `overrideNotApplied`,
`enhancedTargetNotInForce` (with the targets), `pinNotHeld`, `requiredNotHeld` and `requiredNotInForce`, beside
`skippedDeactivated`. A required or locked artifact that the enhancer or binding rule prunes is listed once, in
`requiredNotInForce`, and `summary.skipped` counts it once (decision `01M6YM02EG3X5V8G33T1HT5N0K`). `skippedByScope`, `unreachedBehindDeactivated`, `skippedShared` and `skippedByDepth` are the
cascade's and are empty at read; at read `skippedDeactivated` has `viaRequires` false and `requiredBy` empty
([DIV-228](/conformance/divergence-register/)).

**Suggestions.** `suggestion {when, reason}` is on an artifact that is `not_selected` and reached by a `suggests` edge of
an active artifact, with the edge's `when` and its `rationale` as `reason`. No other out-of-force artifact has one, and
`enhances` is not a hard relation (decisions `01M6Y0X5E9ANR25MC8RPFXYM72`, `01M6Y6VE6VZQ4MXD98N93JB3GJ`, DIV-235).

### The graph and the action context

These two reads, and the consultation beside them, are built in `packs` over the merged closure and the in-force states of the request, resolved once for the set,
the graph and the walk (NFR-007). They answer from one rule for what a node is.

**The node predicate** (rules E15 and E16; decisions `01M702A71YF7WNDTG2AA89K8ZA`, `01M7037ZNKJ6JTRKGD7G695ZV1`). `Eff`,
the artifacts in force, never holds a step (`action:M/s`): a step is no activatable artifact. The graph's nodes are
`Eff` plus each held step whose mission type is in `Eff`, so a step appears as a node, and an edge may start at one (a
step `scope`s its artifacts). The walk starts at the held step the request names, when its mission type is in `Eff`,
and lists and walks `Eff` only. A template, an asset, a guard and a lifecycle are never nodes, entries or layer
overrides, even when a lock puts one in force inside `packs` ([DIV-240](/conformance/divergence-register/)). A step is held
by two forms of one predicate (decision `01M7037V93Y077H8M4W9V8Y6B3`): per pack, a pack that defines `mission_type:M`
and declares `action:M/s` holds the step; on the closure, some pack holds it, so a layer override of a held step
counts (`StepHolding`, [DIV-243](/conformance/divergence-register/)).

**`getEffectiveGraph`.**

- `nodes`: sorted by URN. `edges`: the merged edges whose endpoints are both nodes, resolved through the layer
  overrides (an edge from an overridden version is absent, an edge to one ends at the winner), sorted by source,
  relation and target, each once.
- `layerOverrides`: one record per losing version of a node of the graph, `{artifact, winner, loser}` with each side's
  pack and level, sorted by artifact, then by the loser's level and pack. An override of an artifact out of force, of a
  template or of an asset is not listed.
- The `ETag` covers the revision, the closure digest and the read, and a matching `If-None-Match` answers `304`
  before the merge is built.

**`getEffectiveActionContext`.**

- The walk is ADR-0018's five breadth-first steps from `action:M/a`: the artifacts the step scopes, what they
  require, what they suggest (`depth` counts `suggests` hops, `0` or `1` in the contract; ADR-0018 D4 allows `2`),
  what the suggested artifacts require, and one hop of vocabulary. A node `Eff` does not hold is neither listed nor
  walked through. Entries are sorted by full URN string, whatever step listed them (ADR-0018 D3: the order is the
  URN's, so a client never reads the walk's order, and the order of the closure, the iteration or the writing of an
  edge never shows).
- `artifacts`: the entries in force, and the suggestions. A suggestion is an artifact the listing gives a suggestion
  (`not_selected`, reached through no hard relation by any artifact in force) that a listed entry reaches through a
  `suggests` edge. It carries the nearest edge's `when` and `reason` (ADR-0018 D3: the source with the fewest hops, then the smallest
  source URN, then the smallest edge), is not walked through, and is therefore always a
  subset of the listing's suggestions (decisions `01M7059T4K64TAVKXN3T1FKWYG`, `01M70CTZP7P2EHSCK2G0RET74B`; one
  definition for the list and the context, `01M6Y6VE6VZQ4MXD98N93JB3GJ`, [DIV-244](/conformance/divergence-register/)).
- `enhancements`: `[{target, enhancedBy}]`, one entry per node with an enhancer in force, read from the enhanced
  node's side (rule E12). The target is a `NodeReference`, because the start step is a node no artifact entry names:
  a step enhancer enhances the step (decision `01M70C42KC78KB9H6KB7TK9224`). An enhancer is listed only when it is itself
  in force; nothing is pulled in. The entries are sorted by `target` and each `enhancedBy` by the enhancer, in one order:
  kind token, then id, compared by Unicode code point (the order of the full URNs, as no kind token is a prefix of another).
- `skipped`: the activation's whole skipped report, except that `missionTypeNotInForce` is the mission type itself when
  the activation does not put it in force, and empty otherwise. A mission type not in force answers no `artifacts` and
  no `enhancements`.
- An unknown mission type or action is `404 mission_type_not_found` or `action_not_found`, judged on the merged
  closure whether or not the mission type is in force, and before the `304`: a matching `If-None-Match` never hides a
  `404`. A known name with a matching tag answers `304` without computing the resolution.
- The `ETag` covers the revision, the closure digest, the mission type, the action and the depth. `self` carries
  `?depth=` only when the request named one.

**`getEffectiveGuidance`** (mission-independent consultation, [ADR-0088](/adr/0088-mission-independent-consultation/)).

- Every dimension is optional: `missionType`, `action` (which needs `missionType`, else `400`), `profile`, the repeatable
  `consult=<kind>:<id>`, `env`, `include` and `depth`. The walk is the action context's ownership rule with each part
  run only for a stated dimension, in order over one listing: the stated action's five steps, the stated mission type's
  scoped roots, the stated profile and its in-force `specializes_from` ancestors as roots (then steps 2 to 5 from
  them), and always the project-wide roots. `appliesThrough` is `action`, `mission_type`, `profile` or `project`. A
  mission type in force and an action, with no profile, list exactly the items of their action context.
- A stated mission type or profile that the activation holds and does not put in force runs no part and is named in
  `notInForce`; the project part still answers. An unknown mission type, action or profile is `404`
  `mission_type_not_found`, `action_not_found` or `artifact_not_found`, before the `304`.
- `scopedElsewhere`: the in-force directives, tactics and paradigms that no part lists and that an action or a mission
  type scopes, each with its owners (`scopedBy`). `consulted`: each asked artifact with its standing (`listed`,
  `suggested`, `scoped_elsewhere`, `in_force_unreached`, `not_in_force`, `not_held`).
- Items, enhancements, tensions, the environment, the `inapplicable` index and `include` are answered as on the action
  context. The `ETag` covers the revision, the closure digest, the stated dimensions, the asked artifacts, the depth and
  the lens; the walk runs before the tag, so a `304` pays for it, as the prompt read pays for its composition. `self`
  repeats every parameter named, `up` is the activation, and `effective-context` is the action context of a walked
  action.

`NodeReference {kind, id}` is the one carrier for a node that may not be an activatable artifact (`EnhancerWithoutTarget.targets`,
the context's `enhancements`); `ArtifactReference` stays activatable-only and `Urn` names a graph identity.

**Refusals.** An unknown activation is `404 activation_not_found`. A closure that cannot compose or merge is `500` with
its code (`pack_unreadable` for an override cycle or an unstable answer; `pack_sibling_conflict` for a step contest no
entry settles; and, with the code a registration of the same closure answers, every such fault in one refusal (#639,
operator ruling D2): `override_not_permitted` for an override the level forbids (C21) or an enhancement of a step whose
mission type is locked, `self_override` for an `overrides` edge the merge re-points to its own source, and
`pack_reference_artifact_missing` with the violation `mission_step_unlinked` for another pack's step link that names no
step of the type), and the answer is never partial. The context adds the
`404`s of an unknown mission type or action. `stale_input` and
`internal_error` may be retried. `getActivation` answers the same `500`s, because it too reads the closure, and also for a
document that names a pack no longer configured; it serves a stale document unchanged only while the closure can be read
([DIV-233](/conformance/divergence-register/)). A cursor
that belongs to another set, a malformed one or a `pageSize` out of range is `400`.

### Tags

An effective read's `ETag` is `sha256:` over a domain tag, the read, the activation's revision, the digest of the packs
in the activation's closure and the normalized query: `kind`, `state`, the cursor and the page size. It is therefore
per representation, so a page, a filter or the other read never answers `304` to the tag of another. A pack outside
the closure changes nothing, and a change to a pack of the closure changes it. A matching `If-None-Match` answers
`304` without computing the merge. `getActivation`'s tag is built the same way, with no query. The body's
`governanceFingerprint` is the `charter-closure/v1` digest of the packs of the activation's closure alone, not
`ServiceInfo.sourceFingerprint`, and `Charter-Source-Fingerprint`
still carries the digest of the whole source. A read thus carries three digests: the revision, the closure digest and
the source digest ([DIV-231](/conformance/divergence-register/)). The cursor binds the tag of its set, and the page
links repeat `pageSize` only when the request named it ([DIV-232](/conformance/divergence-register/)).

### Either-tag If-Match

`getActivation` sends the closure tag, and a write answers the revision. A write's `If-Match` takes either: the quoted
revision, or the current `getActivation` tag, so a client may send what it read (operator decision
`01M6Y3GZFRC5WEQQ7G6GT0YMW3`). `*` still matches any stored document. A closure tag that no longer matches, because the
document or a pack of the closure changed, is `412`. The revision is checked first and costs no read. A tag-shaped
header that is not the revision costs one verified read of the closure to compute the current tag, and the write reads
the packs again for its own judgment, so a pack change between the two reads could let a just-stale tag pass
([DIV-234](/conformance/divergence-register/)). A client that compared `getActivation`'s `ETag` with `revision` must stop
doing so.

### Write-time verdicts

A write reports in `warnings` what it puts in that a read will not put in force (additions only), and a registration lists in
`notices.activationsAffected` the stored activations whose in-force set it changes, a change of the version in force of an
artifact (its pack, level or policy) included (an activation whose closure cannot be merged counts as changed). `getActivation` lists `denyNotApplied` (DIV-233, DIV-237).

## Who holds what

| Item | Held by | Notes |
|---|---|---|
| The interview, `answers.yaml`, the charter text and compile | Core | Unchanged |
| The activation document | Core's files until activation routes to the service, then the service | Core keeps its own file layout and maps it to `ActivationConfig` in one seam module. Once a client uses the service, the service's stored document is the authoritative active charter; a local file is an optional copy that never competes, a write-through from it carries only that operation's authority, and the operator decides how to respond to a discrepancy ([ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/), superseding ADR-0033's "local wins") |
| First-load state (`context-state.json`) | Core | Sent as `depth` (ADR-0011 D3) |
| Project-tier content | The service, as a registered pack of level `project` | ADR-0020 D11 |
| `required_*`, `locked`, available artifacts | Derived from the packs | Never stored in the document |

## How each resource maps onto the service

| Resource | Application | Domain or port |
|---|---|---|
| `/offering`, `/offering/artifacts…`, `graph`, `presets`, `kinds`, `mission-types…` | offering queries | `CharterOffering`, `DoctrineGraph` |
| `/offering/…/context` | `ActionContextQuery` (built) | the walk (ADR-0018) |
| `/activations`, `/activations/{id}` and `…/packs` (built) | activation services | the activation document and its write rules; `ActivationRepository` and `AvailablePacks` ports |
| `/activations/{id}/…` writes (built) | `ActivationSelectionService`, `ActivationExclusionService`, `ActivationPresetService` over `ActivationWrites` | `CascadeRules`, `PresetRules`; walks through the `PacksSession` an `AvailablePacks` adapter opens on one `ClosureView` |
| `/activations/{id}/artifacts` and `…/skipped` (built, PR B) | `EffectiveReadService`, `IfMatchTags` | `EffectiveSet`, `EffectiveTag`; the in-force resolution and the layer merge come through `AvailablePacks` from `packs` (`InForceResolution`, `LayerMerge`) |
| `/activations/{id}/graph` and the effective context (built, PR C) | `EffectiveReadService` | `EffectiveSet`, `EffectiveContext`, `EffectiveTag`; the projection and the walk (`GraphProjection`, `ActionContextWalk`) come through `PacksSession` from `packs`, over the same in-force set |
| Every resource's problem and refusal bodies, and the JSON body guard | module `web-transport`, package `ai.speckitty.charter.web` (`RefusalHandler`, `ProblemHandler`, `Problems`, `JsonBodyGuard`, `ProblemJson`) | none: a transport ring shared by `packs.infra.api` and `activations.infra.api`, naming no slice |

`activations` is a top-level slice that depends on `packs`. It owns the activation document, its storage, its write
rules and its HTTP adapter; every question about pack content goes through one port, `AvailablePacks`, whose
adapter calls the public application services of `packs`. Links are built in the REST adapter, as for packs. The
adapter also holds the activation set's request-body advice (`ActivationBodyAdvice`) and its problem mapping
(`ActivationProblems`); both render through the shared `web-transport` module, which both slices' inbound adapters
depend on, so the composition root (`deployable`) holds no activation transport.

```mermaid
flowchart LR
  API[activations.infra.api<br/>ActivationController,<br/>body advice, problem mapping] --> APP[activations.application<br/>services]
  API --> WEB[web-transport<br/>ai.speckitty.charter.web<br/>problems, refusals, body guard]
  PAPI[packs.infra.api<br/>controllers] --> WEB
  APP --> DOM[activations.domain<br/>document, rules]
  APP --> REPO[(ActivationRepository port)]
  APP --> AV[AvailablePacks port]
  REPO -.-> FS[activations.infra.storage<br/>file / in-memory]
  AV -.-> PA[activations.infra.packs<br/>adapter]
  PA --> PK[packs.application<br/>offering read, queries]
```

## Proposed scenarios

These are proposed, not bound. What is bound for the built operations is
`contracts/charter/scenarios/activation-register.feature`, `activation-selections.feature` and
`activation-presets.feature`, `effective-reads.feature` and `layer-merge.feature` for the effective list and report,
`effective-graph-and-context.feature` for the graph and the context, and `activation-deny-satisfied.feature` for a
deny entry satisfied by an override. No operation is reserved, so no 501 pin remains. The scenarios below stay
proposed; the per-artifact writes they use are bound by those files. They describe what a client does, not which endpoint it calls, so
they hold whatever the paths become; the step definitions map each step onto the contract.

```gherkin
Feature: One project can hold a separate active charter per branch
  A mission that changes the charter trials it on its own branch. The other
  missions keep the charter on main until the branch merges. The service
  knows nothing of projects or branches: core picks one activation per branch.

  Background:
    Given the offering holds the built-in pack and the org pack "event-driven"
    And the org pack "event-driven" offers the preset "event-driven"
    And the activation "proj-main" is registered with the built-in directives selected

  Scenario: A governance mission trials a preset without changing main's charter
    Given I retrieve the activation "proj-main"
    When I register its document as the new activation "proj-gov-trial"
    Then the activation "proj-gov-trial" is created
    When I apply the preset "event-driven" to the activation "proj-gov-trial"
    Then the change is accepted
    And the effective active charter of "proj-gov-trial" for implementing a software-dev mission includes the directive "EVD_001"
    And the effective active charter of "proj-main" for implementing a software-dev mission does not include the directive "EVD_001"
    And the activation "proj-main" is unchanged

  Scenario: Merging the branch promotes its charter to main
    Given the activation "proj-gov-trial" has the preset "event-driven" applied
    When I retrieve the activation "proj-gov-trial"
    And I register its document as the activation "proj-main", based on the revision of "proj-main" I hold
    Then the registration is accepted
    And the activation "proj-main" has the same revision as "proj-gov-trial"
    And the effective active charter of "proj-main" for implementing a software-dev mission includes the directive "EVD_001"

  Scenario: Main changed while the branch was open
    Given I hold the revision of "proj-main" from when the branch started
    And another mission deactivated the directive "DIRECTIVE_003" in "proj-main"
    When I register the document of "proj-gov-trial" as the activation "proj-main", based on the revision I hold
    Then the registration is refused because "proj-main" changed since that revision
    And the activation "proj-main" still deactivates the directive "DIRECTIVE_003"

  Scenario: The branch activation is removed after the merge
    When I remove the activation "proj-gov-trial"
    Then the activation "proj-gov-trial" is removed
    When I remove the activation "proj-gov-trial"
    Then the removal is refused because the activation "proj-gov-trial" does not exist
```

```gherkin
Feature: The activation document round-trips, and the pack policy holds

  Scenario: A retrieved document registers unchanged
    Given the activation "a-1" is registered
    When I retrieve the activation "a-1"
    And I register its document as the activation "a-1"
    Then the registration is accepted
    And the revision of "a-1" is unchanged

  Scenario: A required artifact that no active override satisfies cannot be deactivated
    Given the org pack "internal" requires the directive "NO_FULL_HEAVY_SUITES_IN_MISSION"
    And the activation "a-1" is registered
    When I deactivate the directive "NO_FULL_HEAVY_SUITES_IN_MISSION" in the activation "a-1"
    Then the change is refused because the pack "internal" requires the artifact
    And the activation "a-1" is unchanged
```

The scenario that said an unbuilt activation operation answers "not implemented yet" is gone: it named the effective
artifact list until PR B built that read, and the effective graph until PR C built it.
