---
title: First Light
description: First Light, a standalone operational experiment where each person runs their own charter service built from main, with its increments, its R5 points and exact baseline.
doc_status: draft
updated: 2026-12-01T00:00:00Z
type: Plan
kind: Planning
related:
  - architecture/service-lifecycle
  - architecture/offering-and-activation
  - plans/roadmap
  - plans/milestones
  - plans/open-questions
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for what First Light needs from the service, what it does not depend on, and the baseline it runs on.
  - profile: individual-developer
    guidance_text: Read this for what is planned before you run your own charter service, and the live-governance behavior and the limitation to expect once it runs.
---

# First Light

First Light is a standalone operational experiment: each person runs their own charter service, built
from charter `main`, and uses it with their agents for real work. It is planned, not running yet.

The operator ruled on its scope on 2026-12-01. This page cites those rulings as R1 and R3 to R6. R2, the
compatibility study, is recorded in the [First Light S1 plan](/plans/first-light-2026-12-01/), not on
this page. The [Core reference](#core-reference) is a further operator ruling of the same date. Everything
else comes from the assessment behind the rulings and is planned, not ruled. That assessment ran a service
built from charter `acb4b140` with spec-kitty-open-packs `f608be11`, with no Spec Kitty core. The baseline
keeps that charter commit and takes spec-kitty-open-packs `main` at the merge of #361, whose pack directories
equal `f608be11` with the I0 rewrite; see [Baseline](#baseline-r6).

## What it is (R1)

- **One service per person**, not per worktree. It is kept running across projects and sessions.
- **Built from charter `main`.** It runs an internal build, not a release.
- **Standalone.** It needs no core, no launcher and no cutover.
- **Local.** It binds to loopback, packs are read from the local disk, and a start script reads the
  token from a private file into the environment.

It does not change the target design. The [Service lifecycle](/architecture/service-lifecycle/) still
describes one service per worktree, started by core; First Light is an operating mode beside it, for
the experiment only.

## Increments

| Increment | What | Where |
| --- | --- | --- |
| **I0. Make the content readable** (R3) | Only the content part of [spec-kitty-open-packs#358](https://github.com/spec-kitty/spec-kitty-open-packs/issues/358): the directive-code rewrite and the manifest restamp. Then current spec-kitty-open-packs content loads in current charter `main` | spec-kitty-open-packs |
| **I1. A personal start** (R4) | A start script, a one-page quickstart and an internal build of charter `main`, paired with the I0 spec-kitty-open-packs commit | This repository |
| **I2. Agent access** (R4) | A minimal, read-only agent script over a few calls: what is in force, the context for a task, an artifact with its text, a role's profile, and why an artifact applies | This repository |
| **I3. Fix what usage finds** (not ruled) | A usage log, reviewed after two weeks of use | Either |

- **R3.** The rest of spec-kitty-open-packs#358, the transfer of validation responsibility to the
  charter (the gate, the pin and the retirement of the Python rules), stays separate from I0. It
  continues under [#549](https://github.com/spec-kitty/spec-kitty-charter/issues/549) and
  [#632](https://github.com/spec-kitty/spec-kitty-charter/issues/632).
- **R4.** The I1 and I2 scopes are proportionate. A minimal interface and real usage come before an
  MCP adapter ([open question 7](/plans/open-questions/)).

## Known limitations (R5)

R5 asked First Light to record two limitations. After the Architect's direction of the same day, the first
is recorded as intended behavior, not a limitation; the second is a limitation, stated rather than fixed:

1. **A pack update applies at once to every
   [active charter](/glossary/charter/#active-charter) that names the pack without a version, with no
   explicit adoption. The Architect's direction makes this live governance the intended behavior.** The
   direction, ["Wayfinder and Charter"][direction] of 2026-12-01, states: "Live governance remains the
   intended direction." and "Historical reproducibility and live governance are complementary capabilities, not mutually exclusive
   alternatives."
   - **How the service does it.** The service today holds one version of each pack. Re-registering a pack
     changes, at once, every activation whose
     [closure](/architecture/offering-and-activation/#the-closure-read) holds it and that names it without
     a version. An activation that pins the old version does not stay on it either: its next per-artifact,
     preset or `replaceActivation` write drops the pin, lists it in `droppedPins` and builds on the version
     held. Only `createActivation` refuses such a pin, `422 activation_invalid` (`version_not_held`). The
     direction does not speak to pins; this pin behavior is recorded as the service has it, not as intended.
   - **What remains open: the provenance of what applied at the time.** The direction says: "We should be able to
     reconstruct the relevant governance that applied to historical work without requiring that governance
     remain frozen throughout an undertaking." It adds: "A fingerprint alone does not provide
     reproducibility unless the referenced information remains retrievable." It also says: "Do not
     prematurely select mechanisms for historical reconstruction." First Light therefore selects none.
   - **This differs from an accepted record.**
     [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/) decision 7 says "Upgrades are opt-in
     per project" (its side-by-side pack versions are not built), and the ADR rejects the alternative
     "Upgrades apply automatically". The direction asks the Charter team to examine such differences and
     to "Propose explicit supersession where necessary" (its section 4). That examination is separate work;
     until it concludes, this page records the difference and does not settle it.
2. **Malformed pack content can block unrelated offering reads.**
   - One file in any configured pack that does not load makes `GET /offering` answer 500 `pack_unreadable`
     for every pack, because the offering composes every pack whole. A read scoped to one pack judges only the
     artifact it names, and an activation's reads judge only its closure, except for an activation with no
     `packs`, which builds on every configured pack (`offering.feature`, "One unreadable file of a configured
     pack refuses the offering, while the pack-scoped read still answers"; `activation-register.feature`, "A
     broken pack outside the closure is never judged").
   - Wider: a file the fingerprint covers that cannot be read (the project `config.yaml` included), or a pack
     directory that cannot be listed, refuses every read with 500 `pack_unreadable`, a read of a healthy pack
     included
     ([Service lifecycle, Freshness](/architecture/service-lifecycle/#freshness); `tactics.feature`, "A
     missing sibling pack directory refuses a tactic read of a healthy pack").

The `governanceFingerprint` of an activation, the digest of the packs of its closure
([Offering and activation, Tags](/architecture/offering-and-activation/#tags)), is an **experimental**
signal for point 1: a user or an agent can see that the governance in force changed. A registration also
lists the activations it changes, in `notices.activationsAffected`. Both detect a change; neither records
what applied before it, and neither lets anyone refuse or defer one. The fingerprint is not the final
semantics of update or adoption ([#73](https://github.com/spec-kitty/spec-kitty-charter/issues/73)).
The provenance of what applied at the time (point 1) and limitation 2 are open questions, decided after use
([open questions, rows 35 and 36](/plans/open-questions/)).

[direction]: https://github.com/spec-kitty/wayfinder/blob/9f8068812ba77cae79479d5ff0be515f91ad0e52/docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md

## Operating risks

These come from the assessment. The operator named #349, and the port handling is the R6 baseline.

- **Hand edits while registration is on.** A hand edit to a pack directory under the configuration
  root while a registration commits that pack can be lost, and nothing refuses a second writer
  ([#349](https://github.com/spec-kitty/spec-kitty-charter/issues/349);
  [One writer per pack](/architecture/service-lifecycle/#one-writer-per-pack)). Edit a pack in its
  source directory and register it again.
- **A long-running service widens the port-squatter risk.** Under the launcher, a service lives for
  one worktree session. A service kept running across projects gives a process that squats its port
  longer to receive the token. The service keeps port 0, so the operating system picks a free port at
  each start; the start script reads it from the service's log into a file, and clients read the port
  from there. The residual risk is local processes that run as the same user.
- **Content and service move together.** A schema change in charter can break published content,
  and limitation 2 then takes the whole offering down. Each First Light baseline pairs one charter
  build with one spec-kitty-open-packs commit.

## Baseline (R6)

First Light runs on an exact baseline, rebuildable from its commits. The operator relayed it on
2026-12-01 from the First Light planning session. A change of any value below is a new baseline, recorded here with its date.

The I0 split, [spec-kitty-open-packs#361](https://github.com/spec-kitty/spec-kitty-open-packs/pull/361),
merged by rebase on 2026-12-01 at 19:50Z, so the spec-kitty-open-packs row names `main` at that merge.

| Item | Value |
| --- | --- |
| Charter commit | `main` at `acb4b140b0a69172556ad168fe66f54be82297d5` |
| Build | `./gradlew :deployable:bootJar :pack-doctor:packDoctorJar` on Java 25, with strict dependency verification |
| JDK | Temurin 25.0.5+8 LTS |
| Service jar | `service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar` (Spring Boot 4.1.1), sha256 `42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57` |
| `pack-doctor` jar | `service/pack-doctor/build/pack-doctor/pack-doctor-0.1.0-SNAPSHOT.jar`, sha256 `1a9aea274d21cdd2782106577307caa7c248998b3ef48213df401c909ebf4060` |
| spec-kitty-open-packs | `main` at `1c8959f246a8a20998f1fab3a13f8a95aac24d47`, where [spec-kitty-open-packs#361](https://github.com/spec-kitty/spec-kitty-open-packs/pull/361) merged: the directive-code rewrite `a4292038` plus 7 landing commits. Its pack directories equal `e64ab36b`, #361's head when this baseline was first set: `f608be11` plus the I0 rewrite |
| Configuration root | The packs `built-in`, `foundation`, `writing`, `testing`, `refactoring`, `architecture` and `planning-analysis`, copied into `<root>/packs/` |

The jars are byte-reproducible: the Gradle 9.8.1 wrapper builds reproducible archives by default (fixed
entry timestamps and order), and nothing in `build-logic` adds build info or dates. On 2026-12-01 a build at
`acb4b140` on Temurin 25.0.5+8, in a fresh checkout with `--no-build-cache`, gave both sha256 values above,
and a second build after `rm -rf service/*/build` gave them again. A rebuild is therefore checked by its
sha256.

**Checking the open-packs row.** In a checkout of `1c8959f2`,
`pack-doctor validate --config-root . --round-trip --full`, from the jar above, exits 0 with 0 violations
over 19 packs and 19 `file_not_held` warnings, all five checks run and nothing skipped (2026-12-01).
Before #361 merged, the row was reproduced from `f608be11`: the 101 short directive codes in 24 agent
profiles rewritten from `[q::]NNN` to `[q::]DIRECTIVE_NNN` (FR-001), then `pack-doctor remediate` over the
11 packs it changed. That gave the pack directories of #361; the
[S1 plan](/plans/first-light-2026-12-01/#i0-on-the-charter-side) records it.

Run `pack-doctor` under `LC_ALL=C.UTF-8`.

**Service settings.**

- `CHARTER_WORKTREE_TOKEN` in the environment, read from a mode-600 file made with `openssl rand -hex 32`.
- Launched under `env -i` with only `HOME`, `PATH`, `LANG=C.UTF-8`, `TZ=UTC` and the token, so a user's
  `SERVER_*`, `SPRING_*` or `CHARTER_*` variables (`SPRING_PROFILES_ACTIVE=container` would bind
  `0.0.0.0:8080`) cannot override the flags.
- `--configRootLocation=<root>`
- `--server.address=127.0.0.1`
- `--server.port=0`
- `--spring.config.location=classpath:/application.yaml`
- `--charter.registration.enabled=true`
- `--charter.registration.staging-dir=<staging>`
- `--charter.pack-sources.filesystem.enabled=true`
- `--charter.pack-sources.filesystem.root=<packs-src>`
- Every other default is left as it is, the `/api/v1` base path included. The port the service takes is
  read from its `Tomcat started on port N` log line into a file.

**Smoke test.** `/api/v1/info` answers 200, `/api/v1/offering` answers 200, and a request without the token answers 401.
As a control, one agent profile with a short directive code makes `/api/v1/offering` answer 500 `pack_unreadable`
(limitation 2).

## Core reference

Legacy rc9 compatibility is not a concern for charter or spec-kitty-open-packs; core adjusts to them
(operator ruling, 2026-12-01; [Core adapts to the contract](/plans/roadmap/#core-adapts-to-the-contract)).
For integration research only, the core reference is core `main` at
`538f41cfcfec932069fdd65816f4958124aeda9b` (version string `4.0.0rc9`, untagged).

## Issue dispositions (operator, 2026-12-01)

Each issue keeps its milestone, and a comment on each records its disposition.

| Issue | Disposition for First Light |
| --- | --- |
| [#69](https://github.com/spec-kitty/spec-kitty-charter/issues/69), [#70](https://github.com/spec-kitty/spec-kitty-charter/issues/70) | Not needed: First Light runs a per-person standalone service and does not depend on the launcher or the cutover |
| [#45](https://github.com/spec-kitty/spec-kitty-charter/issues/45), [#196](https://github.com/spec-kitty/spec-kitty-charter/issues/196), [#468](https://github.com/spec-kitty/spec-kitty-charter/issues/468) | Not needed: First Light uses an internal build; the release slice (slice D) stays as it is |
| [#234](https://github.com/spec-kitty/spec-kitty-charter/issues/234), [#452](https://github.com/spec-kitty/spec-kitty-charter/issues/452) | Not needed for First Light |
| [#207](https://github.com/spec-kitty/spec-kitty-charter/issues/207), [#211](https://github.com/spec-kitty/spec-kitty-charter/issues/211), [#212](https://github.com/spec-kitty/spec-kitty-charter/issues/212), [#214](https://github.com/spec-kitty/spec-kitty-charter/issues/214) | Overlap the I1 quickstart: folded into it or pointed at from it |
| [#217](https://github.com/spec-kitty/spec-kitty-charter/issues/217), [#223](https://github.com/spec-kitty/spec-kitty-charter/issues/223) | Deferred behind the I2 minimal interface (R4) |
| [#549](https://github.com/spec-kitty/spec-kitty-charter/issues/549), [#632](https://github.com/spec-kitty/spec-kitty-charter/issues/632) | The spec-kitty-open-packs#358 transfer stays separate from I0 (R3) |
| [#73](https://github.com/spec-kitty/spec-kitty-charter/issues/73) | The fingerprint is First Light's experimental change signal for R5 point 1, not final semantics |
| [#349](https://github.com/spec-kitty/spec-kitty-charter/issues/349) | A First Light operating risk: hand edits while registration is on |
| [#685](https://github.com/spec-kitty/spec-kitty-charter/issues/685) | First Light usage decides |
