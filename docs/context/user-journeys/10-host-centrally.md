---
title: "Journey 10: Host the charter service centrally for a team"
description: A team lead runs one charter service for the team; the command line uses it with a login token and fails closed when it is down, and the service holds each active charter.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Context
kind: Explanation
related:
  - context/conceptual-model
  - adr/0034-local-and-hosted-deployment-options
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0020-offering-and-activations
audience:
  - profile: governance-lead
    guidance_text: Read this for how a team hosts one charter service, how members connect, and what happens when it is down.
---

# Journey 10: Host the charter service centrally for a team

## Persona and goal

A **team lead** (governance lead) wants one charter service for the whole team, with one set of
pack versions, instead of each member running a local service. Members must keep control of their
own project's active charter.

## Concepts used

- [Local and hosted deployment](/context/conceptual-model/#the-active-charter-over-time)
- [The service holds the record; a local copy is optional](/context/conceptual-model/#the-active-charter-over-time)
- [The open-core boundary](/context/conceptual-model/#the-open-core-boundary)
- [The charter: offering and active charter](/context/conceptual-model/#the-charter-offering-and-active-charter)

## Steps

1. The team lead chooses between the two options. **Local**: the command line starts a service on
   each developer's machine and works offline. **Hosted**: one service runs on a server the team
   controls. The team lead picks hosted.
2. The team lead deploys the open-source service and connects it to the team's standard login
   provider.
3. The team lead registers the packs the team uses with the hosted service.
4. Each member configures the command line with the service's address and signs in, which gives
   the command line a standard login token.
5. Each project's active charter is the document the hosted service stores
   ([ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/)). The command line registers it there, or uses the one already stored. Governed commands read their answers from it.
6. The command line may keep a local copy, such as `activation.yaml`, and may compare it with the service's document
   on a cold start. Neither the copy nor the check is required, and who keeps copies and who detects a discrepancy is
   not yet allocated. When a copy differs, the service's document is still the record. How to respond is the
   operator's decision: in a multi-user environment such as this one the service wins by default, and the
   operator may decide otherwise. The hosted side
   never changes a project's charter on its own; an admin may propose a change, and the project's update is the
   acknowledgement.
7. A change the member makes is written to the service, directly or as a write-through of the local copy. The write
   carries the authority of that operation and no more.
8. When the service is unreachable, the command line fails closed with a clear error. It does not
   fall back to a cached or local answer.

Open-core boundary: self-hosting for one team is open-core; managed hosting, multiple tenants, the
cross-project out-of-date view and org reporting are commercial ([Brain Kitty](/glossary/product-lines/#brain-kitty)).

## Diagram

```mermaid
sequenceDiagram
    actor L as Team lead
    actor D as Team member
    participant CLI as Core CLI
    participant S as Hosted charter service
    participant P as Pack store
    L->>S: deploy, connect login provider
    L->>S: register team packs
    S->>P: fetch and verify packs
    D->>CLI: configure address, sign in
    CLI->>S: register or read the project's active charter (the service holds the record)
    opt the client keeps a local copy and it differs
        CLI-->>D: show the difference, the operator decides the response
    end
    D->>CLI: run a governed command
    CLI->>S: read governance (login token)
    alt service unreachable
        CLI-->>D: fail closed with a clear error
    else
        S-->>CLI: answer
    end
```

## Service operations

| Operation | Status | Source |
| --- | --- | --- |
| Report service identity and contract version | exists | `contracts/charter/paths/info.yaml` |
| Read pack artifacts | exists | `contracts/charter/paths/packs_packId_*.yaml` |
| Accept a standard login (bearer) token with read and write scopes | envisioned | ADR-0020 D12, ADR-0034 |
| Answer an activation the token may not see as not found | envisioned | ADR-0020 D12 |
| Register packs with the hosted service | exists, off by default (`charter.registration.enabled`) | `PUT /packs/{packId}`, `POST /packs`; ADR-0065 |
| Register an active charter, or read the one the service holds | exists | `POST /activations`, `PUT /activations/{activationId}`, `GET /activations/{activationId}`; ADR-0020, ADR-0084 |
| Change an active charter, directly or as a write-through | exists | `PUT /activations/{activationId}` and the per-artifact writes; ADR-0020, ADR-0084 |
| Admin proposes a change to a project's charter | missing | ADR-0033 (behavior only) |
| Local deployment profile (CLI-started service, loopback) | envisioned | ADR-0011, ADR-0020 D12, ADR-0034 |

## Today

- Core does not call a charter service yet. Governance is read in process from the Python offering
  (`src/charter/offering/`, fronted by `src/charter/offering/api.py`) and the active charter in
  `.kittify/charter/activation.yaml` (`src/charter/activation/activation_ledger.py`).
- Core's seam ADR, `docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md`, still
  describes only a CLI-started, loopback, per-worktree daemon. ADR-0034 records the amendment core
  owes; until core makes it, the two disagree.
- Core removed its own hosted surfaces in spec-kitty#6164. A core client for a self-hosted charter
  service is a generic client for an open-source service, not a return of those (ADR-0034).
- Gaps against the conceptual model: no remote address setting and no login exist in core, and core
  does not register its active charter with a service.

## Scenarios

[Journey 10 contract scenarios](https://github.com/spec-kitty/spec-kitty-charter/blob/main/contracts/charter/scenarios/journeys/journey-10-host-centrally.feature)
