---
title: "ADR-0021: Core adopts the generated client now, behind a proxy that routes each operation"
description: Decides that the published contract is core's seam, with a generated client; D3 to D5 retired as the target architecture on 2026-12-12; D1, D2 and D6 stand.
doc_status: active
updated: 2026-12-17T00:00:00Z
decision_status: Accepted; the D5 switch gate answered by ADR-0059 (2026-11-04); D3 to D5 retired as the target architecture (2026-12-12)
decision_date: '2026-10-24'
type: ADR
kind: ADR
related:
  - adr/0001-java-service-with-openapi-contract
  - adr/0009-contract-1-0-reservations-and-additive-contract-sets
  - adr/0010-cutover-scope-and-seam-boundary
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0015-charter-repository-is-canonical-for-charter-structure
  - adr/0016-conformance-corpus-harness-over-core-cli
  - adr/0019-packs-resource-model-and-hypermedia
  - adr/0020-offering-and-activations
  - adr/0022-contract-versions-start-at-0-x
  - architecture/strangler-transition
  - api/service-contract
  - adr/0055-cutover-sequencing-the-java-service-first
audience:
  - profile: core-maintainer
    guidance_text: Read this for what core adopts now, how the proxy routes each operation, and what switching one operation takes.
  - profile: charter-service-contributor
    guidance_text: Read this for why publishing the contract is on core's critical path.
  - profile: contract-consumer
    guidance_text: Read this for how the published contract becomes the compatibility contract between core and the charter.
---

# ADR-0021: Core adopts the generated client now, behind a proxy that routes each operation

## Status

**Accepted** — 2026-10-27 (provisional since 2026-10-24), proposed 2026-10-20 and merged with #123. Decider: Stijn Dejongh (operator). Decisions marked **(ruled)** are
the operator's; **(default)** decisions stand as decided until revisited. It is ratified as of 2026-10-27.

This record amends:

- [ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/) decision 4 ("stages 3 and 4 ship
  together", one switch-over): the switch-over happens one operation at a time, each one fail
  closed (D5).
- [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/) decision 2: the service has
  to run only once an operation is routed to it (D5).
- Issue [#13](https://github.com/open-kitty/spec-kitty-charter/issues/13) ("core ingests the
  contract and returns generated DTOs from the seam") grows from DTOs to the whole generated client
  and the proxy (D2, D3).

### Amendment 2026-11-03

The operator ruled on 2026-11-03 that the Java service is built first and core's integration changes after
([ADR-0055](/adr/0055-cutover-sequencing-the-java-service-first/) D1 to D3). Three points of this record change, and each is annotated where it stands:

- **D2** and **D6:** core vendors the client when the service is built, not as soon as 0.1.0 is published, and its
  adoption no longer waits on the first release alone (ADR-0055 D1).
- **D5:** the conformance corpus no longer gates a switch. The design is the acceptance oracle (ADR-0055 D3). What
  gates each switch in phase 2 is an open question in ADR-0055. *Answered 2026-11-04: the design's BDD scenarios and
  contract tests ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) decision 1).*

D1, D3, D4 and the rest of D5 (per-operation switching, fail closed) are unchanged. They now apply in phase 2, when
core integrates. The original text stands.

### Amendment 2026-12-12: the proxy and the shadow are retired as the target architecture

The Architect ruled on 2026-12-12, on the afternoon decision sheet (ruling E7-D4, listed as E-D4 on the sheet; recorded verbatim in the
Wayfinder repository, `dispatch/2026-12-12-architect-rulings-afternoon-decision-sheet.md`, branch
`claude/confident-sagan-5q30br` at `a5a8a42`):

> Retire the proxy/shadow approach as the intended target architecture. This does not prohibit justified temporary
> transition mechanisms.

The ruling follows the integration direction of the same day, recorded by K4 (the Wayfinder debrief
`dispatch/2026-12-12-k4-wayfinder-capability-before-integration.md`, "Capability before integration"): a later integration undertaking
"transfer[s] governance responsibilities out of Core", adapts the consumer and removes the redundant legacy
mechanisms, "rather than adding another layer", and does "not permanently run duplicate governance authorities". The
reasoning is in section 11.6 ("What the clarification overtook") of the E7 integration preparation note. That note is
not in this repository; it is on the branch `claude/e7-client-integration` at `5dd88c89`
([core-client-integration-2026-12-12.md](https://github.com/open-kitty/spec-kitty-charter/blob/claude/e7-client-integration/docs/plans/engineering-notes/core-client-integration-2026-12-12.md)).
It reads: "ADR-0021's anti-corruption proxy (D3), shadow route (D4) and per-operation switch (D5) are overtaken for
the same reason: an in-process backend that answers in contract terms is 'another layer'", a premature Core change
and a dual mechanism, where the direction asks for transfer and removal. Switching per operation also leaves one
project with two authorities, which the direction does not permit.

Annotated where they stand, the original text unchanged:

- **D3** (a proxy in core routes each operation, ruled) is retired as the target architecture.
- **D4** (the proxy is where the shadow runs) is retired with it.
- **D5** (each operation switches on its own) is retired as the target architecture. Its fail-closed rule is not
  retired: a consumer still never falls back to a second answer.

A temporary transition mechanism stays allowed where it is justified. It is a means of one integration undertaking,
not a standing layer. D1 (the published contract is the seam) and D2 (core generates its client from the released
contract) stand. D6 stands as amended on 2026-11-03.

## Context

The strangler plan ([Strangler transition](/architecture/strangler-transition/), ADR-0010) keeps
core's Python behind the seam `charter.offering.api` until one switch-over, after a read shadow.
Until then, the seam returns core's own shapes, and the contract is something core only meets at
the switch. Every shape the two sides disagree on is found late, at the most expensive moment.

The operator set a different approach on 2026-10-20:

> This repository mints the new API as an OpenAPI contract and publishes it as 1.0. We use the
> OpenAPI generator to create a client. Core uses this client and adds it today. We ensure this
> becomes the canonical seam, the compatibility contract. An ACL proxy in core routes the behavior
> to the as-is code now, but can be switched to the service when we are ready. That would
> significantly simplify the future cutover.
>
> I am aware the minting of the API contract will be blocking for the core side progress. That is
> acceptable: it enables long-term orthogonal compatibility at the cost of a temporary slowdown.

## Decision

### D1. The published contract is the seam (ruled)

The published contract is the compatibility contract between core and the charter. It is
published as 0.x while it iterates, and 1.0.0 follows once it is stable
([ADR-0022](/adr/0022-contract-versions-start-at-0-x/)). Core's seam
exposes the generated client's operations and DTOs, and code above the seam uses only those. A
shape the seam needs that the contract lacks is requested here as an issue, because this
repository owns the contract (ADR-0015); core does not add it locally.

### D2. Core vendors a client generated from the released bundle, now (ruled)

*Amended 2026-11-03 ([ADR-0055](/adr/0055-cutover-sequencing-the-java-service-first/) D1): "now" no longer holds. Core vendors the client in phase 2, once the service
answers the cutover reads, not as soon as 0.1.0 is published.*

*Amended 2026-12-17 (operator decision, Operation Saving Grace): core no longer generates the client itself. This
repository generates both clients from the contract, Java (`org.openkitty.charter.client`) and Python (distribution
`openkitty-charter-client`, import package `openkitty_charter_client`, the contract's version in PEP 440 form), and
attaches each, with its `.sha256`, to every `contract-charter-v*` release from `0.2.0-rc.5` on. Core pins the Python
wheel by release tag, commit and SHA-256, with no build step of its own, and consumes it through a narrow boundary. The
release asset is the distribution: no package index lists it. The generator, its options and the enum-template change
stay those of [Generate your own client](/guides/generate-a-client/), so the rest of this decision holds.*

Core vendors the released, checksummed bundle (#45) and generates a Python client from it. It does
so as soon as 0.1.0 is published, before any operation is served by the service, and
regenerates on every 0.x minor it adopts (ADR-0022 D3).

- **Generator (default):** `openapi-generator` with its `python` generator, at a pinned version. It
  is the generator this repository already uses for the server interfaces, so both sides resolve
  `$ref`s and closed schemas the same way. The duplicate-DTO defect
  ([#119](https://github.com/open-kitty/spec-kitty-charter/issues/119)) must be fixed in the
  bundle first, or both sides inherit it. Rejected: `openapi-python-client` and
  `datamodel-code-generator`, which would add a second interpretation of the same contract.
- **Regeneration:** a new minor contract version is regenerated and vendored by core; a client
  generated from 1.x keeps working against any 1.y service (ADR-0009).

### D3. A proxy in core routes each operation (ruled)

*Retired as the target architecture, 2026-12-12 (see [Amendment 2026-12-12](#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture)).*

An anti-corruption layer in core sits between the seam and two backends:

- **in-process:** the as-is Python, adapted to the generated client's interface. It answers in
  contract terms: generated DTOs, `CharterRefusalCode` values as typed errors, and, for
  activations, the same `revision` the service computes (ADR-0020 D4);
- **remote:** the generated client calling the service.

A route table maps each `operationId` to a backend. Every operation starts on in-process. Reserved
operations (ADR-0020 D8) are served in-process from day one, so core never sees their `501`.

### D4. The proxy is where the shadow runs (default)

*Retired as the target architecture, 2026-12-12 (see [Amendment 2026-12-12](#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture)).*

A third route, **shadow**, answers from in-process and calls the service in the background, then
records any difference against the contract. This is stage 2 (#14) moved into the proxy: one
mechanism for comparing, per operation, instead of a separate harness. The conformance corpus
(ADR-0016) still gates every switch. Rejected: a shadow outside the proxy, which duplicates the
routing.

### D5. Each operation switches on its own, fail closed (default)

*Per-operation switching retired as the target architecture, 2026-12-12; fail closed stands (see [Amendment 2026-12-12](#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture)).*

*Amended 2026-11-03 ([ADR-0055](/adr/0055-cutover-sequencing-the-java-service-first/) D3): "the corpus passes for it" no longer gates a switch, because the design, not
core's Python answers, is the acceptance oracle. What gates a switch in phase 2 is an open question in ADR-0055.
Per-operation switching and fail closed are unchanged. Answered 2026-11-04: the design's BDD scenarios and contract
tests gate a switch ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) decision 1).*

An operation moves from in-process (or shadow) to remote when the service implements it and the
corpus passes for it. After it moves:

- it fails closed: there is no fallback to Python for that operation (ADR-0011 D1 holds per
  operation);
- the service must be running for any command that calls it, so the lifecycle work (#70) is needed
  by the first switch, not before.

The 4.x cutover milestone is reached when every read operation is remote and the Python read paths
are removed (#76). This replaces ADR-0010 D4's single switch-over with a sequence of small,
reversible ones; the point of no return is still the removal of the Python reads. Rejected: one
switch for every operation, which keeps the risk the proxy exists to remove.

### D6. Publishing the contract is on core's critical path, and that is accepted (ruled)

*Amended 2026-11-03 ([ADR-0055](/adr/0055-cutover-sequencing-the-java-service-first/) D1): core's adoption no longer waits on the first release alone. It waits for the
service to answer the cutover reads (phase 1).*

Core's adoption waits on the first release. The slowdown is the price of a contract both sides
code against from the start. Under ADR-0022 the first release is 0.1.0, published from today's
contract once [#119](https://github.com/open-kitty/spec-kitty-charter/issues/119) is fixed, so the
wait is short: the reshape of ADR-0019 and ADR-0020 follows in 0.x minors, with core regenerating
on each one. The first route switched to the service needs 1.0.0 (ADR-0022 D6).

## Consequences

*Amended 2026-12-12: the proxy, the shadow and the per-operation switch are no longer the target architecture, so the
consequences below that rest on them (a route change per operation, the proxy's costs and risks) describe the retired
plan; see [Amendment 2026-12-12](#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture). The text stands as written.*

### Positive

- Core codes against the final surface today. Shape mismatches are found when core adopts the
  client, not at the switch-over.
- The switch-over becomes a route change per operation, which can be reverted until the Python
  path is deleted.
- Core's own deny-list and activation work lands behind the same interface the service will
  serve, so none of it is thrown away at the switch.
- The shadow, the switch and the rollback are one mechanism.

### Negative

- Core waits for 0.1.0, and every breaking 0.x minor costs it a regeneration and an adapter
  change.
- The in-process backend must translate core's Python into contract shapes, including refusal codes
  and revisions. That adapter is work core would not otherwise do.
- Between the first and the last switch, two backends answer different operations. A command that
  uses both needs the service running and the Python loaded.

### Risks

- **The in-process adapter hides a divergence.** If it maps a Python answer onto a contract shape
  loosely, the shadow compares the adapter, not the behavior. Mitigation: the corpus runs against
  the CLI (ADR-0016), not the adapter, and the in-process backend uses the contract's JSON Schemas
  to validate what it returns.
- **1.0.0 freezes a shape that proves wrong.** Mitigation: the shapes are used by core through
  0.x first (ADR-0022), and after 1.0.0 additive contract sets apply (ADR-0009). A wrong
  reserved operation is replaced by a new one in an additive set; while it is reserved, only the
  in-process backend serves it, so no client depends on the service's behavior for it.

## Alternatives considered

### B: keep core's own seam shapes until the switch-over

ADR-0010 as it stands. Rejected by the operator: it finds every mismatch at the switch.

### C: hand-written Python models that mirror the contract

Rejected: ADR-0001 says no response shape is hand-written on either side.

## Revisit when

- The generator cannot represent a contract shape (closed schemas, `oneOf`, the open `_links` map).
- A switched operation needs a fallback to stay usable, which would contradict D5.

## Requests to core

*Amended 2026-12-12: the requests to build the proxy and the in-process backend, and to amend core ADR `2026-10-03-1` for the
per-operation switch, are retired with D3 to D5; see [Amendment 2026-12-12](#amendment-2026-12-12-the-proxy-and-the-shadow-are-retired-as-the-target-architecture). Vendoring the bundle and generating the client stand.*

- Vendor the released bundle and generate the client with the pinned generator.
- Build the proxy with the route table, and the in-process backend over today's Python.
- Route the deny-list and activation work (branch `core-align-3-persistent-deactivation`) through
  the in-process backend, in contract shapes.
- Amend core ADR `2026-10-03-1` (staged ownership) for the per-operation switch.

**Core's response, 2026-10-20** (activation ledger mission `persistent-deactivation-ledger-01M59YAA`):

- The approach is accepted, and the mission's work becomes the in-process backend.
- The seam module is `charter.activation.activation_contract`, exported through
  `charter.activation.api`. It maps core's files to the contract, computes the revision,
  translates refusals and builds the skipped report.
- The proxy and the generated client live in `specify_cli`.
- Switching activation to the charter surface is a core 4.0 GA deliverable: epic
  spec-kitty/spec-kitty#6518, on core milestone #11.
- Core's blocking dependencies are this repository's #119 (before 0.1.0) and #125 (the
  activation minor).

## References

- [ADR-0020](/adr/0020-offering-and-activations/), [ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/),
  [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/),
  [ADR-0016](/adr/0016-conformance-corpus-harness-over-core-cli/).
- [Strangler transition](/architecture/strangler-transition/).
- Issues: [#13](https://github.com/open-kitty/spec-kitty-charter/issues/13),
  [#14](https://github.com/open-kitty/spec-kitty-charter/issues/14),
  [#45](https://github.com/open-kitty/spec-kitty-charter/issues/45),
  [#70](https://github.com/open-kitty/spec-kitty-charter/issues/70),
  [#76](https://github.com/open-kitty/spec-kitty-charter/issues/76).
