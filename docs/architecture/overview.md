---
title: Charter service overview
description: Containers and main flows of the charter service — the Python seam in core, the Java service, its adapters and the pack inputs.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Architecture
kind: Explanation
related:
  - context/system-context
  - architecture/hexagonal-service
  - architecture/contract-and-dtos
  - architecture/pack-registration-distribution
  - adr/0006-onion-vertical-slices-archunit
audience:
  - profile: charter-service-contributor
    guidance_text: Read this first for the containers and the main flows of a governed read.
  - profile: core-maintainer
    guidance_text: Read this to see where the seam and the launcher sit in core.
---

# Overview

The containers of the charter service and the main flows between them: the Python seam in core, the Java service, its adapters and the pack inputs. The diagram shows the local deployment option; a hosted option is in [ADR-0034](/adr/0034-local-and-hosted-deployment-options/). Read this first, then the page for the part you are building. The state of `charter.offering.api` in core today is described in [Problem](/context/problem/).

> **Status:** design only, in the slice shape of [ADR-0006](/adr/0006-onion-vertical-slices-archunit/). A first skeleton exists in the older horizontal module shape: a REST entry point and a file-based read adapter over the domain, serving three read operations ([Hexagonal service](/architecture/hexagonal-service/)); the rest of the diagram is not built. [What the labels mean](/#status).

## Containers

The diagram draws the seam in core; where the Python charter ends up is decided in [open question 2](/plans/open-questions/): it stays in core.

```mermaid
flowchart TB
  subgraph core["spec-kitty core (Python)"]
    direction TB
    cli["CLI commands<br/>and runtime next state machine"]
    seam["charter seam<br/>charter.offering.api"]
    dtos["generated DTOs<br/>from contracts/charter"]
    pyimpl["Python charter<br/>read + write paths<br/><i>exists; retires in stages</i>"]
    life["service launcher<br/>specify_cli"]
    cli --> seam
    seam --- dtos
    seam -->|until cut-over| pyimpl
    life -->|endpoint + credential| seam
  end

  subgraph svc["charter service (Java, this repository) — one module per concern slice"]
    direction TB
    ep["entry-point ring<br/>infra.api.rest (v1)<br/>infra.api.graphql (planned-later)<br/>MCP (deferred)"]
    app["application ring<br/>read / write use cases, per slice"]
    domain["domain ring (pure)<br/>registration · mission-types · profiles · artifacts · kernel"]
    storage["storage ring<br/>file-based (default) · blob · resolver + offline cache"]
    ep --> app
    app --> domain
    storage --> domain
  end

  packs[("Charter Packs and project config<br/>pack.yaml, *.graph.yaml, drg/fragment.yaml,<br/>presets, README.md, .kittify/config.yaml, charter.yaml")]

  seam -->|loopback REST| ep
  life -->|start / stop per worktree| svc
  storage -->|read| packs
  pyimpl -->|read / write| packs
```

The service is organized top-level by **vertical concern slice**, with the onion rings
(entry-point infra → application → domain ← storage infra) as packages within each slice
([ADR-0006](/adr/0006-onion-vertical-slices-archunit/)); [Hexagonal service](/architecture/hexagonal-service/)
has the module list and [Pack registration and distribution](/architecture/pack-registration-distribution/)
is the worked example.

## Main flows

**A governed read (Java authoritative stage).** A CLI command or the `next` state machine
asks the seam for action-scoped context, passing the mission type and the load depth. The
seam holds an endpoint and a credential the launcher gave it, calls `GET /api/v1/...` on the
worktree's service, and receives a response
that deserializes into the generated DTO. The service answers from a warm active graph it
built from source fingerprints. If the service is stale or unreachable, the seam fails
closed with a named error and a remedy; there is no Python fallback
([ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/)). Java becomes
authoritative and the Python reads retire in one switch-over
([ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/)).

**A consultation without a mission.** Any client, a person's tool or an agent working outside a
mission, asks an activation what applies, stating as much as it knows: a mission type and step if
it follows one, the agent profile it acts as, its environment. It may state nothing. The service
answers from the same walk as the action-scoped read, says through which stated part each item
applies, counts the governance in force it leaves out and names the requirements the activation
does not adopt ([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/);
[Consult a Charter without a mission](/guides/consult-a-charter-without-a-mission/)).

**A read shadow.** Before Java is authoritative, Python answers and the Java answer is
compared out of band against the same inputs. Differences are reported, not served.

*Amended 2026-12-12 ([ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture)): the shadow is retired as the target architecture; a justified temporary transition mechanism stays allowed.*

**A write (late stages).** Python holds the single write lock until a write operation
migrates. A migrated operation runs in the Java write application only through a handoff the
seam grants. After any write made outside the service, the service rebuilds its active graph
before it answers again.

## What the seam owns, and what it does not

- The seam is code under `src/charter/` in core (where it sits is
  [open question 2](/plans/open-questions/)). Its only service-facing code is a transport client.
- It does **not** start, stop or locate the service. Launch and lifecycle live in
  `specify_cli`, which hands the seam an endpoint and a credential, so `charter` gains no
  outbound edge to `specify_cli` and core's enforced import chain
  (`kernel <- charter <- {glossary, runtime, mission_runtime} <- specify_cli`) stays intact.
- No caller bypasses it. REST, GraphQL and MCP may never implement charter resolution
  independently; each is an entry-point adapter into the same application use cases. In v1 only
  REST ships; GraphQL is planned-later and MCP is deferred
  ([ADR-0007](/adr/0007-rest-hateoas-contract-of-record/)).
