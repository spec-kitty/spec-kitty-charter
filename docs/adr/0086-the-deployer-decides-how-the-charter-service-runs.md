---
title: "ADR-0086: The deployer decides how the charter service runs; a CLI-started service is one supported arrangement"
description: "Accepted, 2026-12-12, by the operator. Independent deployment: the deployer decides the lifecycle; core-managed start-up is supported, not a prerequisite."
doc_status: active
updated: 2026-12-12T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-12'
type: ADR
kind: ADR
related:
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0020-offering-and-activations
  - adr/0034-local-and-hosted-deployment-options
  - adr/0041-containerized-configuration-model
  - adr/0061-one-replica-per-deployment
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - architecture/service-lifecycle
  - plans/first-light
  - plans/open-questions
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read this to accept, amend or reject independent deployment as a supported mode, and what it leaves open.
  - profile: individual-developer
    guidance_text: Read this for the ways you may run the charter service yourself, and which guarantees hold in each.
  - profile: core-maintainer
    guidance_text: Read this for why core's launcher becomes one supported way to start the service, not the only one.
  - profile: charter-service-contributor
    guidance_text: Read this before you build anything that assumes a particular starter, scope or lifetime of the service.
---

<!-- cspell:ignore Wayfinder -->

# ADR-0086: The deployer decides how the charter service runs; a CLI-started service is one supported arrangement

## Status

**Accepted**, 2026-12-12, by the operator. It records a direction already given. The
direction applies from the day it was given (the Architect, 2026-12-12, below). Decision O6 of the
[delivery plan](/plans/charter-delivery-2026-12-01/) asked for this record.

**It adds no decision of its own.** The Architect's clarification of 2026-12-12 asks to "reconcile [the] ADR with
[the] already established independent deployment direction; no new decision unless it materially departs". Read
against that, the decisions below depart from nothing:

- decisions 1 and 2 restate the direction quoted below;
- decision 3 restates guarantees that existing records already give: ADR-0011 decision 1, the local guard, the
  container rules of ADR-0041, and the one replica of ADR-0061;
- decision 4 points to the delivery plan's slice M1 and fixes nothing.

**Source.** The Architect's direction, "Architectural direction", item 2 of the operator instructions of 2026-12-12,
given through K4 and the dispatcher and recorded in Wayfinder (`dispatch/2026-12-12-operator-instructions-batch-2.md`,
Part 3 section 2), verbatim:

> Independent Charter deployment is endorsed. The deployer should determine the service lifecycle.
>
> Core-managed startup may remain a supported deployment arrangement, but must not be an architectural prerequisite.

The Architect's rulings of the same day on the release runway repeat it: "Record independent deployment as the
established architectural direction."

**This record amends:**

- [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/) **decision 2**: "One daemon per worktree serves
  every read, CI included. The launcher in core starts it on first use and stops it after an idle period or when the
  worktree goes away." This becomes one supported arrangement (decision 2 below). The rest of decision 2 stands: the
  seam receives only an endpoint and a credential, and the trust model's scope moves to the local profile (decision 3).
  Decision 1 (fail closed) and the other decisions are untouched.
- [ADR-0034](/adr/0034-local-and-hosted-deployment-options/) **decision 1**, its first bullet: "**Local**: the CLI
  spawns a local service and connects to it." The local option becomes "a service on the user's machine, started by
  whoever the deployer chooses" (decision 1 below). The hosted bullet and decisions 2 to 5 stand.
- [Open question 34](/plans/open-questions/) ("Can the service run outside core's launcher, one per person?"), decided
  for First Light only on 2026-12-01: it is decided in general.

The notes these amendments call for landed with the acceptance ([Landing](#landing-done-on-acceptance)).

## Context

ADR-0011 (2026-10-19) bound the service to one daemon per worktree, started by core's launcher. ADR-0034 (2026-10-26)
added a hosted option, but kept the local option as "the CLI spawns a local service". The operator ruled on
2026-10-20 that the service is "stand-alone, and hosted-first" (ADR-0020), and ADR-0041 gave it a container model.
None of these records lets a person or a non-core client start and keep a local service as a supported mode.

Meanwhile:

- **First Light** ran exactly that, one service per person, started by hand and kept across projects. It was ruled for
  the experiment only, on 2026-12-01.
- **Core** does not start the service. Its policy for the charter service is recorded "for shape only", with
  `launchable=False` (core `main` `b957e6d1`, `src/specify_cli/services/policies.py`). Core plans its integration for
  its 5.0 line.
- **The service** depends on no particular starter. It needs a configuration root, a port, and a token from the
  environment, and it stores its own activations (ADR-0084). Nothing in it reads a worktree.

So the records describe a lifecycle the code does not require and that no current consumer provides. The Architect's
direction resolves that in favor of the deployer.

## Decision

1. **The charter service is deployed independently; the deployer decides its lifecycle.** Who starts and stops it,
   what it serves (a person, a project, a worktree, a team) and how long it runs are the deployer's choice. The
   supported arrangements include:
   - **per person**: a person starts it, by hand or with a script, and keeps it across projects (First Light's
     arrangement);
   - **per project or per worktree**: a client starts it for one project or worktree, and stops it when done;
   - **started by a client tool**, core's launcher among them (ADR-0011's arrangement);
   - **self-hosted or in a container** for a team (ADR-0034's hosted option, ADR-0041).

   No arrangement is a prerequisite of another, or of the service's correctness.
2. **A CLI-started service stays supported, and is not a prerequisite.** Core's launcher, or any client's, may start
   the service per worktree as ADR-0011 described. Nothing in the service or its contract may assume that it was
   started that way.
3. **The guarantees belong to the service, not to the arrangement.** These hold in every arrangement:
   - **fail closed**: ADR-0011 decision 1;
   - **a bearer credential on every request**, taken from the environment or a secrets file, never from the command
     line;
   - **loopback and the browser guard** in a local deployment, and the container profile's rules in a container
     (ADR-0041);
   - **one writer per configuration root**, which holds for one replica (ADR-0061). A deployment that lets two
     processes write the same root is outside it (#349).

   The trust model's narrow scope in ADR-0011 decision 2 ("one worktree, loopback, a token readable only by the user")
   becomes the local profile's default, not a condition of every deployment. A service kept across projects holds
   more than one project's activations. Each activation is its own document (ADR-0084), so this changes no answer,
   but anyone the deployer gives the token to can read all of them (#127 is where scoped access is designed).
4. **What a deployment needs from the service is a stable start interface.** That interface is the configuration
   root, the port, the token, and where to find the running service. The start script and its interface are
   delivery slice M1. This record does not fix them.

## Consequences

### Positive

- Charter can be qualified as an independently useful service. The deployment a person can run today is a supported
  one, not an experiment.
- Core's integration becomes one application of the service, not a condition of using it. Core can choose its own
  arrangement when it integrates.
- The records stop requiring a launcher (#70) for the service to be usable.

### Negative

- More arrangements to document and to support. Each needs its guarantees stated (decision 3), and the
  [service lifecycle](/architecture/service-lifecycle/) page must describe them all, not only the per-worktree daemon.
- A long-running per-person service holds a token longer, so a port squatter has longer to receive it. The residual
  risk, local processes that run as the same user, is the one First Light already states.

### Risks

- A deployment that shares one configuration root between two processes breaks the one-writer rule. Mitigation:
  decision 3 states the rule for every arrangement; #349 is the fail-fast guard.

## Not decided here

- The hosted login flow and token format: ADR-0034 decision 5.
- Scoped tokens, and the reshape of worktree identity on the wire: #127.
- The start interface and script: delivery slice M1.
- Which consumer integrates first: decision A1, Wayfinder D-14.

## Landing, done on acceptance

The pull request that accepted this record also:

- added a dated note pointing here to ADR-0011 decision 2 and ADR-0034 decision 1, and to their status lines, leaving
  their text unchanged;
- marked open question 34 decided;
- rewrote the [service lifecycle](/architecture/service-lifecycle/) page: "First Light: one service per person"
  became the supported arrangement "One service per person", and "One service per worktree" became one arrangement
  among those of decision 1, under a new "Deployment arrangements" section.
