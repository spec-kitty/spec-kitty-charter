<p align="center"><img src=".github/assets/readme-banner.png" alt="Charter: shared principles, contextual guidance. Four bespectacled cats confer over an open book in an observatory library." width="100%"></p>

# spec-kitty-charter

The **charter** of Spec Kitty: the governance authority of the Brain Kitty product line.
It resolves Charter Packs (built-in, org and project) and a project's active charter into
the guidance that Spec Kitty's runtime acts on at each step of a Mission.

This repository is where the charter becomes a **Java service built against an OpenAPI
contract**, released and versioned on its own.

## Status: pre-release

The service and its contract are built and released as pre-releases. A person can run the service on
their own, register open-packs content and read guidance from it. Core's CLI still runs its own Python charter
([`open-kitty/spec-kitty`](https://github.com/open-kitty/spec-kitty), `src/charter/`) and does not call this
service yet.

| Part | What it is | State |
|---|---|---|
| [`contracts/charter/`](contracts/charter/openapi.yaml) | OpenAPI 3.1 contract, the single source of every charter data transfer object (DTO), and its [contract scenarios](contracts/charter/scenarios/), checked by the charter's own [lint ruleset](contracts/lint/README.md), bundle and breaking-change check | `0.2.0-SNAPSHOT` on `main`, 80 operations on 71 paths; pre-release `contract-charter-v0.2.0-rc.5` |
| [`service/`](service/) | Hexagonal Java 25 / Spring Boot 4 service, loopback and a bearer token by default; Gradle convention plugins in [`build-logic/`](build-logic/) | Offering reads, pack registration (off by default), activations, effective reads and mission-type step context are built; latest pre-release `service-v0.1.0-rc.4`, and the next, `service-v0.1.0-rc.6`, is the first without native executables; the service is distributed as a jar only, which needs Java 25 or later (qualified on Temurin 25), with the pack validator jar ([ADR-0090](docs/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired.md)) |
| [Divergence register](docs/conformance/divergence-register.md) | Where the service answers differently from core's Python charter on purpose | Kept up to date. Until the service is incorporated into core, the service is judged against the charter's own model, contract and packs ([`charter.md`](.kittify/charter/charter.md)) |
| Python charter | Stays in core behind `charter.offering.api` ([ADR-0008](docs/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts.md)) | not moved here |
| [`docs/`](docs/README.md) | Context, architecture, decisions and plans | maintained |

## How it fits

- **Contract first.** The service generates its server interfaces from the contract. The
  core ingests a pinned release of the same contract and generates the DTOs its CLI and its
  `next` state machine use. Neither side imports the other's code.
- **Staged behind one seam.** The Python seam `charter.offering.api` becomes the only entry
  point for CLI callers. Behind it, reads move to the Java service first (shadow, then
  authoritative with a loud fallback), and writes move later, one operation at a time. The
  Java service is a rewrite built against its contract scenarios and the OpenAPI document; the Python charter does
  not move here.
- **Not an event producer.** Events come from the core CLI's one canonical event writer,
  which the runtime calls as Missions move through their lifecycle, and follow the
  [`spec-kitty-events`](https://github.com/open-kitty/spec-kitty-events) contracts. The
  charter service answers questions; it does not write to the ledger.

## Governing decisions

- Core ADR `2026-10-12-2` made the charter an external contract package in its own
  repository. Core marked it superseded on 2026-10-19 by this repository's
  [ADR-0008](docs/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts.md) and
  [ADR-0010](docs/adr/0010-cutover-scope-and-seam-boundary.md): the Python charter stays in
  core until it is retired, and nothing Python moves here. Its precondition, moving core's
  callers onto `charter.offering.api`, is done (spec-kitty#6188, under epic
  [spec-kitty#6099](https://github.com/open-kitty/spec-kitty/issues/6099)).
- Core ADR `2026-10-03-1` (Accepted 2026-10-19, with the amendment that it governs only the
  seam routing): a staged Java service strangler for charter reads and writes.
- [ADR-0001](docs/adr/0001-java-service-with-openapi-contract.md): the charter is a Java
  service built against an OpenAPI contract.
- [ADR-0002](docs/adr/0002-contract-source-of-record.md): this repository is the source of
  record for that contract.
- [ADR-0008](docs/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts.md): the
  Java service is a rewrite that replaces the Python charter; the open-packs content must
  round-trip through its file-based layer.

## Building the service

```bash
./gradlew verifyAll
```

It runs the charter's own contract checks, contract generation, formatting
(palantir-java-format), Checkstyle, Error Prone with NullAway, Javadoc with doclint, unit
tests, the architecture rules, the contract scenarios, the open-packs round-trip, and the
aggregated Javadoc and coverage reports. Mutation testing (PIT) runs in a weekly scheduled run (or a manual dispatch), not here. It
needs Java 25, the full Git history and a `spec-kitty-open-packs` checkout beside this one
(or `-PopenPacksDir=<path>`, absolute or relative to the repository root). `packs/internal` and `packs/qa` are not
committed: run `./gradlew syncPacks` once per worktree to fetch them from the pinned open-packs commit. Details: [Building the service](docs/guides/service-build.md).

### Host requirement: git 2.43.0 or later

Registering a pack from a git repository (`POST /packs` with a git source) runs the system `git` as a host binary. It
must be version 2.43.0 or later, on the `PATH` or at `charter.pack-sources.git.executable`. The service never uses JGit
and never checks out a work tree. Without such a git, the git source answers `503 pack_source_unavailable`, whose
detail says whether git is missing or too old and what to install, and the other sources work. 2.43.0 (Ubuntu 24.04's
git) is the oldest git the source's pins and real-git tests were proven on; why no later release is needed is in
[ADR-0065](docs/adr/0065-pack-registration-replaces-the-whole-pack.md), D10, note of 2026-12-13. A container image must carry git ([Run the service in a container](docs/guides/run-in-a-container.md)).
Registration itself is off by default (`charter.registration.enabled`). Contributors: the `git-host` tests run only with
such a git, in the `git-source` CI job; `check` and `verifyAll` use a shim.

## Documentation

The [`docs/`](docs/README.md) tree follows the
[doc-kitty](https://github.com/open-kitty/doc-kitty) convention and is published from
`main` to <https://open-kitty.github.io/spec-kitty-charter/> (build setup:
[Building the docsite](docs/guides/docsite.md)):

- [Context](docs/context/) — why, what the charter owns, and the systems around it.
- [Architecture](docs/architecture/) — the target design.
- [Decision Records](docs/adr/) — decisions here, and the core ADRs they build on.
- [Plans](docs/plans/) — the roadmap and open questions.
- [API](docs/api/) — the contract surface, built and planned, and the Javadoc.
- [Guides](docs/guides/) — contributing, building the service and building the docsite.
- [Changelog](docs/changelog/) — notable changes.

## License

[MIT](LICENSE) © 2026 Open Kitty Community
