---
title: "ADR-0090: macOS runs the service jar; no macos-arm64 native build, for now"
description: "Interim operator decision of 2026-12-18: the macos-arm64 native executable leaves the build and the release; macOS runs the jar on Java 25."
doc_status: active
updated: 2026-12-18T00:00:00Z
decision_status: Accepted (interim operator decision); supersedes the macos-arm64 parts of ADR-0046 decisions 4, 5 and 7
decision_date: '2026-12-18'
type: ADR
kind: ADR
related:
  - adr/0046-service-release-line-and-native-packaging
  - adr/0060-native-build-runs-nightly-and-per-release
  - adr/0079-dependencies-resolve-through-a-maven-central-mirror
  - guides/service-build
  - guides/run-the-service
audience:
  - profile: core-maintainer
    guidance_text: Read this for the asset a Mac takes now (the jar) and the target your service pin no longer finds.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a native target back or change the release's asset set.
  - profile: governance-lead
    guidance_text: Read this for what a Mac user needs to run the service, and that the decision is interim.
---

<!-- cspell:ignore jlink -->

# ADR-0090: macOS runs the service jar; no macos-arm64 native build, for now

## Status

**Accepted, interim**, 2026-12-18. This is an operator decision.

- **Source.** The operator gave it at about 08:10 UTC on 18 December 2026, in the Custodian Lab dispatcher's
  session: "Option C for now, we can add it in once the ecosystem advances." It answers the native-distribution
  research in [Wayfinder #81](https://github.com/open-kitty/wayfinder/pull/81). The words were relayed to the
  session that wrote this record by the dispatcher; they are not quoted from a written ruling.
- **Reading.** The dispatcher read the answer as that research's option C, and told the operator so:
  - drop the macOS native release asset;
  - macOS users run the jar on their own Java 25;
  - native macOS is reconsidered later.
- **Interim.** "For now" makes the decision interim. It names no trigger for revisiting beyond "once the ecosystem
  advances".

The decision supersedes the `macos-arm64` parts of [ADR-0046](/adr/0046-service-release-line-and-native-packaging/)
decisions 4, 5 and 7. ADR-0046 decision 4 says that removing an asset needs a new ADR, so this is a new record, not an
amendment. ADR-0046 is otherwise unchanged and annotated where it stands.

## Context

- **The rc.5 timeout.** `service-v0.1.0-rc.5` was blocked when the `macos-arm64` native build passed its 60-minute
  limit. The cause was memory on the 7 GB, 3-CPU macOS runner. #800 removed it, and three cold runs then took 35 to
  40 minutes ([ADR-0079](/adr/0079-dependencies-resolve-through-a-maven-central-mirror/), amendment 2026-12-18).
  native-image still spent about 45 % of its time in GC (#801).
- **The operator on cost.** The operator, relayed the same morning: "The macOS runner was limited in terms of
  resources to save on CI execution costs. That said, I am slowly moving away from the idea of maintaining a
  dedicated macOS check. It is very costly."
- **The research (#81).** These are the findings of the research page at
  [`f663928`](https://github.com/open-kitty/wayfinder/blob/f663928/docs/research/native-distribution-2026-12/README.md),
  which this repository did not re-measure. It is a draft:
  - At Core `09c76ee`, no user runs a native service. The CLI launches none, and the Charter service is not pinned.
  - Core already sends a host that has no pinned native build to the jar. Dropping the asset needs no Core code
    change.
  - On linux-x64 the jar on Java 25 first answered in 4.1 to 4.6 s, against about 0.2 s native. That is inside
    NFR-001's 5 s, but by less than a second. No macOS figure was measured.

## Decision

1. **`macos-arm64` is no longer a native target.** `service-native.yml` builds and starts linux-x64, linux-arm64 and
   windows-x64, nightly, on demand and per release ([ADR-0060](/adr/0060-native-build-runs-nightly-and-per-release/)).
   The GraalVM macOS archive is no longer pinned (`scripts/ci/graalvm-ce.sha256`).
2. **A release carries no `spec-kitty-charter-service-<ver>-macos-arm64`.** The asset set of ADR-0046 decision 4
   loses that row:
   - five assets, eleven files with their `.sha256` files and `SHA256SUMS`;
   - five lines in `SHA256SUMS`.

   `scripts/release/service-release-assets.sh` assembles exactly that set. It does not take a macOS executable even
   when a build leaves one.
3. **macOS runs the jar on Java 25,** Apple Silicon included. That is ADR-0046 decision 5's fallback, which already
   covered Intel Macs.
4. **The release gate covers the targets that remain.** ADR-0046 decision 7's "every target and the jar were built and
   checked" means linux-x64, linux-arm64, windows-x64 and the jar.
5. **Interim.** A native macOS build may be added back by a later record. Under ADR-0046 decision 4, adding a target
   is additive.

## Consequences

### Positive

- **The release is no longer bounded by the macOS runner.** The three remaining targets took 11 to 20 minutes cold
  in #800's runs, against 35 to 40 on macOS. A release no longer depends on swap-driven variance on a 7 GB runner.
- **No macOS runner in routine CI**, which is the cost the operator named.
- **No Core code change**, per #81's research: Core's pin model already sends a host with no pinned target to the
  jar.
- **#801 is moot while this holds:** a macOS heap is no longer tuned. #802 (the contract phase) still helps every
  platform.

### Negative

- **A Mac user needs Java 25,** which most developer Macs do not have (#81, external knowledge, medium confidence).
- **A slower, heavier service on macOS.** The jar starts about 20 times more slowly than the native executable and
  uses about twice the memory: 4.1 to 4.6 s and 300 to 345 MB idle on linux-x64, against about 0.2 s and 150 MB
  native (#81). It was not measured on macOS.
- **An Apple Silicon Mac gets less than a Linux arm64 machine,** which keeps its native executable.
- **No CI run starts the service on macOS any more.** The jar is started in CI on Linux only (`service.yml`, the
  `jar` job).

### Risks

- **NFR-001 on macOS.**
  - The jar is within a second of the 5-second start on the hardware measured. A smaller Mac or a cold disk could
    exceed it, and no macOS figure exists.
  - **Mitigation:** none in this record. A JDK AOT cache or a jlink image (#81's option D) is the candidate if it
    matters.
- **A macOS-only defect goes unseen.**
  - A file-system or process behavior that differs on macOS is no longer exercised by any CI job.
  - **Mitigation:** none in this record. Earlier, macOS was checked only through the native executable.
- **Core's pin expecting the asset.**
  - A Core pin that names `macos-arm64` would not find the asset. What Core then does, fall back to the jar or fail
    the pin, is not verified here.
  - #81 observed two things at Core `09c76ee`: a host whose target is *unpinned* goes to the jar, and no pin of the
    Charter service exists yet. So the case does not arise today.
  - **Mitigation:** pin the Charter service without `macos-arm64`.

## Alternatives considered

These are the options of #81. The operator chose C.

### A. Keep native macOS nightly and per release

Kept the product guarantee (no JVM on a Mac, a 0.2 s start), but at the cost the operator named. The release stayed
exposed to the macOS runner's variance, as on rc.5.

### B. Native macOS at release only

Less CI load. The one cold, high-variance run would then be the tag's, which makes the release less reliable.

### D. A jlink image with an AOT cache for macOS

About 2 s to start and no Java install needed. But it is an archive, not a raw file: it needs a new asset kind in
Core's pin and amendments here.

### F. A larger or self-hosted macOS runner

It would probably remove the swap. It moves the cost to paid or owned capacity, which is the cost the operator is
avoiding.

### G. Publish best-effort without macOS when its leg is red

ADR-0046 decisions 4 and 7 forbid a release that lacks a target. It would also make the asset set depend on chance.

## Revisit when

- The operator decides that "the ecosystem advances" enough to add native macOS back: for example, Core adopts the
  Charter service for users, or a Mac user reports the jar's start or Java requirement as a problem.
- A cheaper macOS runner becomes available, or the native build's memory need on macOS changes.

## References

- [ADR-0046](/adr/0046-service-release-line-and-native-packaging/): the release line, the asset set, the jar
  fallback.
- [ADR-0060](/adr/0060-native-build-runs-nightly-and-per-release/): when the native executables are built.
- [ADR-0079](/adr/0079-dependencies-resolve-through-a-maven-central-mirror/), amendment 2026-12-18: the macOS
  timings after #800.
- Wayfinder [#81](https://github.com/open-kitty/wayfinder/pull/81) (native distribution of the Java services),
  [#80](https://github.com/open-kitty/wayfinder/pull/80) and [#82](https://github.com/open-kitty/wayfinder/issues/82)
  (release-build questions).
- #800 (the memory fix), #801 (the macOS heap, moot while this holds), #802 (the contract phase).
