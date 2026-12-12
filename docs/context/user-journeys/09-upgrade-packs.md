---
title: "Journey 09: Upgrade a project to a new pack version"
description: A new pack version is registered; an active charter that names the pack without a version takes it at once, and a pinned one stays until its pin changes.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Context
kind: Explanation
related:
  - context/conceptual-model
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0005-service-registers-and-distributes-packs
  - adr/0020-offering-and-activations
  - adr/0026-write-surface-is-functional-registration
  - adr/0064-graph-documents-are-the-only-source-of-relationships
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
audience:
  - profile: core-maintainer
    guidance_text: Read this for what a client sees when a pack it uses is updated, and how a pin holds a version.
  - profile: individual-developer
    guidance_text: Read this for how a pack update reaches your project, and how to hold a version until you choose to move.
---

# Journey 09: Upgrade a project to a new pack version

## Persona and goal

A **core maintainer** registers a new version of a pack with the charter service. An **individual
developer** whose project uses that pack either takes updates as they come, which is the default, or pins a version
and moves when it suits them. Either way they want to see what changes and keep the choices they already made
(ADR [0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/)).

## Concepts used

- [Charter Pack and derived pack](/context/conceptual-model/#packs-and-derivation)
- [The active charter over time](/context/conceptual-model/#the-active-charter-over-time): pack
  versions, live updates and pins, the outdated notice, the service as the record
- [Requirement](/context/conceptual-model/#requirement) and
  [integrity](/context/conceptual-model/#integrity): newly required or locked items apply on the
  upgrade
- [Removal is not deactivation](/context/conceptual-model/#removal-is-not-deactivation):
  deactivations persist across an upgrade

## Steps

1. The maintainer publishes a new version of a pack (for example a tagged open-packs release).
2. The maintainer asks the service to register that version, optionally giving the archive's `sha256` (an
   `https_archive` source) or the expected `commit` (a `git` source). When one is given, the service verifies the
   version against it. A failed check is refused and the old version keeps serving.
3. The registration answer lists the activations whose governance it changes. No project's active charter is
   written.
4. **Live, the default.** A project whose active charter names the pack without a version is governed by the new
   version from the next answer. Its effective reads carry a new `ETag` and `governanceFingerprint`. Newly required or
   locked items apply; items that no longer exist are reported as skipped (`staleIds`), and the next write drops them;
   the developer's deactivations persist.
5. **Pinned, by choice (intended).** A project whose active charter pins the old version is to stay on it, and every
   activation answer is to carry a notice that a newer version is available. Neither is built; see As built below.
6. When it suits them, the developer changes the pin in the active charter the service holds, directly or through
   their client. That update is the acknowledgement, and the service answers from the new version as in step 4. Other
   pinned projects stay on the old version and keep seeing the notice.

The service is the record of the active charter
([ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/)). A client that keeps a local
copy, such as core's `activation.yaml`, may write the change through, but the copy does not decide what applies.

**As built**, the service holds one version of each pack, so step 5 is not honored yet. Registering the new version
replaces the old one; a pin it no longer holds is reported in `pinNotHeld` and dropped into `droppedPins` on the next
write other than a create. The outdated notice of step 5 is not built. Moving the pin (step 6) works, to the version
the service holds.

A pack version whose files still carry a field that minted relationships, such as `references`,
`procedures` or `directive_refs`, is refused: the pack schemas are closed, so the field is an
unknown field. The maintainer moves those relationships into the pack's graph documents before
registering the version
([ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/)).

## Diagram

```mermaid
sequenceDiagram
    actor M as Core maintainer
    actor D as Developer
    participant C as Client
    participant S as Charter service
    participant P as Pack store
    M->>S: register pack version 2
    S->>P: fetch version 2
    S->>S: verify checksum (refuse on failure, v1 keeps serving)
    S-->>M: registered, activations affected listed
    D->>C: run a governed command
    C->>S: read governance for the active charter
    alt names the pack without a version (default)
        S-->>C: answer from v2 (new ETag and fingerprint)
    else pins v1 (intended, not built: the service holds v2 only)
        S-->>C: answer from v1 + notice "v2 available"
        D->>C: move the pin to v2
        C->>S: update the active charter (the acknowledgement)
        S-->>C: newly required/locked applied, missing items reported as skipped
    end
```

## Service operations

| Operation | Status | Source |
| --- | --- | --- |
| Register a pack (version) with the service | exists, off by default (`charter.registration.enabled`) | `PUT /packs/{packId}`, `POST /packs`; ADR-0005, ADR-0065 |
| Verify a pack version against its checksum, refuse on failure | exists, optional per source (`sha256` of an `https_archive`, `commit` of a `git` source) | `PackSource`; ADR-0005 |
| Hold several versions of one pack side by side, so a pin holds | missing | ADR-0033 decision 7, ADR-0085 decision 2 |
| Read a pack's artifacts (tactics, directives, styleguides, paradigms, toolguides, relationships) | exists | `contracts/charter/paths/packs_packId_*.yaml` |
| Register or update a project's active charter, naming pack ids and, where pinned, versions | exists | `PUT /activations/{activationId}`; ADR-0020, ADR-0084 |
| List the activations a registration changes | exists | `notices.activationsAffected`; ADR-0085 |
| Report a pin the service no longer holds | exists | `pinNotHeld`, `droppedPins`; ADR-0085 |
| Report skipped items when an upgraded charter names artifacts that no longer exist | exists | `staleIds` in the skipped report; ADR-0059 D4 |
| Add an "outdated pack" notice to every answer for a pinned activation | missing | ADR-0033 decision 8, ADR-0085 decision 3 |

## Today

- Core takes packs from a pinned open-packs commit, not from a service. The pins are
  `packs/built-in.source.yaml` and `packs/internal.source.yaml`, modelled in
  `src/charter/offering/packs/pack_pin.py` (checked by tree digest and `snapshot_sha256`).
  A maintainer bumps a pin with `spec-kitty charter pack vendor`
  (`src/specify_cli/cli/commands/charter/pack_vendor.py`) and every checkout runs
  `make sync-packs` to fetch it (`src/charter/offering/packs/pack_fetch.py`).
- The active charter lives in `.kittify/charter/activation.yaml`
  (`src/charter/activation/activation_ledger.py`). It does not name pack versions.
- Gaps against the conceptual model:
  - The pin is per checkout of core, not per project: every project on one core version gets the
    same pack version, so no project can hold a version of its own.
  - Only one version of a pack is present at a time.
  - There is no outdated notice and no skipped-item report on an upgrade.
  - Core does not call the service, so nothing is written through.

## Scenarios

[Journey 09 contract scenarios](https://github.com/spec-kitty/spec-kitty-charter/blob/main/contracts/charter/scenarios/journeys/journey-09-upgrade-packs.feature)
