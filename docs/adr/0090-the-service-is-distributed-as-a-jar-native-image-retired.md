---
title: "ADR-0090: The service is distributed as a jar; GraalVM native-image is retired"
description: "Operator decision of 2026-12-18: the service ships as its JVM jar only, qualified on four platforms, three gating a release; native-image goes; NFR-001 is retired."
doc_status: active
updated: 2026-12-18T00:00:00Z
decision_status: Accepted; supersedes ADR-0060, the native parts of ADR-0046 decisions 4, 5 and 7, and ADR-0079 decision 7 and its native amendments
decision_date: '2026-12-18'
type: ADR
kind: ADR
related:
  - adr/0046-service-release-line-and-native-packaging
  - adr/0060-native-build-runs-nightly-and-per-release
  - adr/0079-dependencies-resolve-through-a-maven-central-mirror
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0041-containerized-configuration-model
  - guides/service-build
  - guides/run-the-service
audience:
  - profile: core-maintainer
    guidance_text: Read this for what a service release carries now (the jar), what stays stable for your pin, and the Java prerequisite.
  - profile: charter-service-contributor
    guidance_text: Read this before you change how the service is built, released or qualified, or add a packaging format.
  - profile: governance-lead
    guidance_text: Read this for what a user needs to run the service and on which platforms it is qualified.
---

<!-- cspell:ignore jlink optimisations -->

# ADR-0090: The service is distributed as a jar; GraalVM native-image is retired

## Status

**Accepted**, 2026-12-18. This is an Operator decision. The Operator gave it in the Custodian Lab dispatcher's session,
and the dispatcher relayed it to the session that wrote this record. The Operator's words are quoted from Wayfinder's
source record of them, [Native distribution of the Java services: direction of 18 December 2026, as relayed](https://github.com/open-kitty/wayfinder/blob/42373c18446ea9996f296edfcadd7d353876a19e/docs/context/architect-direction-2026-12-18-native-distribution.md)
(draft, at `42373c1`), which records each text verbatim with its approximate time; they are not confirmed in a public
record. The ecosystem-level statement this record implements for Charter is Wayfinder's **proposed**
[ADR-0010](https://github.com/open-kitty/wayfinder/blob/42373c18446ea9996f296edfcadd7d353876a19e/docs/adr/0010-a-qualified-jvm-journey-on-every-supported-os-native-distribution-optional.md), "A qualified JVM journey on every supported OS; native distribution optional" (draft, Wayfinder pull
request 86, at `42373c1`). It is proposed, not accepted. If it is accepted in a form that differs from this record,
this record is revisited.

- **The direction**, at about 09:10 UTC (source record, section 5):

  > For Charter, retire the GraalVM native-image distribution machinery altogether. Qualify the JVM distribution
  > instead, and coordinate the consequences with Saving Grace.
  >
  > Preserve the research, retire the machinery.
  >
  > Revise the distribution direction for Charter.
  >
  > Retire the GraalVM native-image build and associated native release machinery across all platforms, rather than
  > merely excluding macOS.
  >
  > The JVM distribution is sufficient for our current intended consumer journeys. Qualify those journeys and document
  > the Java prerequisite.
  >
  > Investigate the affected build, publication, documentation and consumer-resolution paths. Prefer coherent removal
  > over disabling machinery that we would then continue maintaining.
  >
  > Preserve meaningful functional guarantees, not tests or configuration that exist solely to support native
  > compilation.
  >
  > Retain the native distribution research in Wayfinder as architectural knowledge. We may revisit native compilation
  > when demonstrated consumer needs or deployment constraints justify the investment.
  >
  > Do not introduce alternative packaging machinery using jlink, AOT caches, bundled runtimes or compatibility layers.
  >
  > Coordinate with SG-3 to establish whether its Charter consumption and provisioning work requires adjustment.
  >
  > The objective is a useful, reliable, releasable Charter service. Native compilation is not an objective in itself.

- **The release**, at about 09:15 UTC (section 6): "After the removal, jar-only rc.5 ." And: "Release Charter after
  the coherent removal of the GraalVM native distribution machinery. Do not retry the incumbent native release." The
  tag `service-v0.1.0-rc.5` already named the commit of the failed native attempt (`8a4e635`), and no release was
  published from it. At about 10:10 UTC (section 7): "Cut it as rc.6, don't move the tag". So `service-v0.1.0-rc.5`
  stays an unpublished native attempt, and the first jar-only release is `service-v0.1.0-rc.6`, which the Operator
  cuts.

- **NFR-001**, at about 09:15 UTC (section 6):

  > In addition, revisit the rationale and applicability of NFR-001, the five-second startup requirement.
  >
  > Core no longer installs, launches or manages Charter. It consumes an available service endpoint.
  >
  > Distinguish cold startup, operational readiness and request-response latency. Establish which guarantees are
  > actually desirable in the intended architecture.
  >
  > Do not introduce optimisations or compensatory machinery merely to satisfy a requirement inherited from a previous
  > deployment model.
  >
  > Preserve meaningful requirements. Reconcile or retire those whose underlying premises no longer hold.
  >
  > Then qualify and release the JVM distribution.

- **This record's choices**, at about 10:25 UTC (section 8), quoted under decision 4 below.

The direction replaces an earlier decision of the same morning, which dropped only the macOS native executable
("Option C for now"). The native-distribution research it rests on is proposed for retention in Wayfinder, as the
Operator directed: draft [#81](https://github.com/open-kitty/wayfinder/pull/81)
(`docs/research/native-distribution-2026-12/`), with the release-build questions in draft
[#80](https://github.com/open-kitty/wayfinder/pull/80) and [#82](https://github.com/open-kitty/wayfinder/issues/82).
Their landing is the Architect's.

This record supersedes [ADR-0060](/adr/0060-native-build-runs-nightly-and-per-release/) as a whole. It also supersedes
the native parts of [ADR-0046](/adr/0046-service-release-line-and-native-packaging/) decisions 4, 5 and 7, and
[ADR-0079](/adr/0079-dependencies-resolve-through-a-maven-central-mirror/) decision 7 with its amendments of
2026-12-12 and 2026-12-18. Each is annotated where it stands. ADR-0046 decision 4 says that removing an asset needs a
new record, so this is one.

## Context

- **The native build cost more than it gave.** Each release built four GraalVM native executables on four runners.
  The macOS one timed out on the `service-v0.1.0-rc.5` tag, and still took 35 to 40 minutes after #800 fixed its
  memory competition. Each native executable also needed reachability hints in code, hint tests, a nightly build and a
  verified GraalVM install.
- **Its premise is gone.** ADR-0046 chose native for a per-worktree daemon that Core would start on first use
  ([ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/)). That is where native's fast start and "no
  Java on the user's machine" counted. Core now consumes an available endpoint and never launches Charter:
  - SG-3 reported this for Core #8334 (`SPEC_KITTY_CHARTER_URL`);
  - Saving Grace reported it for its pointer (`.kittify/charter/charter-service.json`);
  - it fits Wayfinder ADR-0007, under which Core executes work and consumes established governance.
- **No consumer depends on a native asset.** Read at Core `8ddce869`:
  - Core holds no Charter pin (`pins/README.md`).
  - Its vendoring accepts a release that carries only the jar. Missing native targets are reported as absent, not as
    failures (`services/vendor.py`, `map_assets`).
  - Its launcher runs `java -jar` with Java 25 or later when no native build is pinned (`kernel/service_hosts.py`,
    `specify_cli/services/host.py`, `DEFAULT_JAVA_MAJOR = 25`).
  - SG-3 (for Core #8334) and the Saving Grace Mission's session answered on 18 December 2026 that nothing in their
    work needs adjusting. Their answers were relayed between sessions, not recorded in a repository.
- **NFR-001's origin.** NFR-001 was set by mission `service-release-native-01M693YF` (`spec.md`, status Proposed):
  "Each native executable starts and answers the info operation quickly enough to serve as a per-worktree daemon",
  with the threshold "First info answer within 5 s of process start on every target in CI, measured and reported per
  target (a later answer is a CI warning; the check fails past 30 s; the JVM jar gets 60 s)". So 5 s was a target with
  a warning, and the failing bounds were 30 s for a native executable and 60 s for the jar. It bound native executables
  for the daemon above.

## Decision

1. **The service is distributed as its jar, `spec-kitty-charter-service-<ver>.jar`, and nothing else.**
   - Every GraalVM and native-image part is removed: the `service-native.yml` workflow, `charter.native-image` with
     `nativeCompileInputs`, the native build plugin and its verification entries, `-PcontractBundle` (used only by the
     Windows native job), the GraalVM install, verification and pin scripts, the runtime-hint registrars and their
     tests, and the native release job.
   - The functional guarantees those parts also guarded are kept and run against the jar: the smoke checks, the
     container profile read at run time (ADR-0041), and the Jackson mix-ins that keep the wire shape closed.
2. **The prerequisite is Java 25 or later,** on `JAVA_HOME` or `PATH`. CI qualifies the jar on Eclipse Temurin 25;
   another vendor's Java 25 or later is expected to work but is not tested. The Operator chose this wording when this
   session asked, at about 15:00 UTC on 2026-12-18. An older Java fails at once with `UnsupportedClassVersionError`;
   the guides name that symptom.
   - No launcher, wrapper, bundled runtime, jlink image or AOT cache compensates for a missing Java. The Operator
     excluded them.
3. **A release carries 5 files:** the service jar and `pack-doctor-<ver>.jar`, one `.sha256` each, and `SHA256SUMS`
   with their 2 lines.
   - These stay as consumers resolve them, as SG-3 asked: the tag line `service-v<semver>`, the jar's name, the
     `SHA256SUMS` line format (`<64 lowercase hex>  <bare name>`, sorted with `LC_ALL=C`), and a build-provenance
     attestation of every asset by `.github/workflows/service-release.yml` (Core verifies that signer).
4. **The jar journey is qualified on every supported platform; a release requires it on three of them.**
   - **The platforms:** linux-x64, linux-arm64, macOS arm64 and Windows x64, the four ADR-0046 named, now on the JVM.
     The Operator, clarifying the morning's option C at about 08:19–08:20 UTC (source record, section 4): "Do not
     confuse the absence of a particular distribution format with the absence of platform support." At about 10:25 UTC
     he agreed the set (source record, section 8): "JVM distribution across the four supported platforms is agreed."
     Another host with Java 25 or later is expected to work, but is not qualified.
   - **macOS is reported, not gating.** Asked at about 15:00 UTC whether a release should wait for every platform,
     the Operator answered this session: "we just decided to skip the Mac one as it is too troublesome". Asked which
     macOS piece he meant (the native build, already removed, or the jar journey), he chose to keep the macOS jar
     journey without gating. It runs on `main`, on demand and per release, and its result is reported. A release
     requires the journey on linux-x64, linux-arm64 and Windows x64. macOS stays a supported platform; its hosted
     runner proved troublesome, and a flaky macOS job must not hold a release.
   - **The check.** `service.yml`'s `jar-journey` jobs run the very jar the release attaches, with stock Temurin 25,
     through `scripts/release/smoke-service.sh`. On each platform the journey covers:
     - launch;
     - readiness (`GET /api/v1/info` with the token, timed in milliseconds);
     - the smoke checks (auth, pack reads, refusals, pack registration, the DNS-rebinding guard, the container
       profile);
     - a governed read: an activation's context lists the smoke pack's tactic in force;
     - termination and cleanup, below.
   - **Termination and cleanup.** The Operator, at about 10:25 UTC (source record, section 8): "Restate the proposed
     shutdown criterion and its rationale. The desired guarantee is reliable process termination and appropriate
     resource cleanup, not compliance with an arbitrary stopwatch." After a stop, the journey checks four things, each
     for what a consumer or operator relies on next:
     - **The process has ended.** A stop that leaves the service running would leave a second writer on the root.
     - **Its port is released**, so a new service, or another tool, can bind it.
     - **Its lock on the configuration root is released.** The service holds an exclusive lock file on its root
       (#349), and a second process on a locked root refuses to start. So the accepted restart on the same root proves
       the old process let go. The restarted service also writes to the root (it creates an activation), which proves
       its handles and locks are its own.
     - **The state is intact.** The restart serves the same governed read and the registered pack, so nothing written
       before the stop was lost.

     A polite stop is forced only if the process is still there after 30 s. The port must be released within 30 s of
     the process ending. These bounds tell a hung process from a slow one; no stop is timed against a target. On
     Windows every stop is a hard one, the platform's normal stop: Git Bash and Core both end the process with
     TerminateProcess, so no shutdown hook runs, and the checks above still hold.
   - **The gate.** Each passed journey writes a marker naming its platform and the jar's SHA-256.
     `scripts/release/check-jar-journeys.sh` requires the markers of linux-x64, linux-arm64 and Windows x64 for the jar
     being released, so a failed, skipped or stale journey there refuses the release. It reports macOS's either way.
   - The journeys run on `main`, on demand and per release. A pull request runs the same journey on linux-x64, in the
     `jar` job. The Operator confirmed this trade-off when asked (about 15:00 UTC): a platform-only break surfaces on
     `main`, before any tag, not in review.
   - **Nothing platform-specific is distributed.** The Operator, at about 10:25 UTC (source record, section 8): "Avoid
     platform-specific distribution machinery unless actual platform requirements necessitate it." The release is one
     jar for every platform. Only the qualification adapts to each platform, and only where the platform requires it:
     - **Windows.** The checkout keeps LF line endings (Git's CRLF conversion breaks bash scripts). Paths given to
       java.exe are converted with `cygpath`. A stop that bash's `kill` cannot finish uses `taskkill` on the Windows
       process id.
     - **macOS.** The jar's checksum uses `shasum -a 256` (no `sha256sum` on macOS). Times come from `perl`, because
       macOS's own bash 3.2 has no millisecond clock.
5. **NFR-001 is retired, and its three concerns are separated.**
   - **Cold startup: no requirement.** Its premise, a daemon started on demand for each command, no longer holds. No
     consumer starts the service on the request path. Startup is measured in milliseconds on every platform and
     reported. It is failed only past a 60 s liveness limit, which catches a service that never comes up and is not a
     performance target. It is not tuned to meet any figure.
   - **Operational readiness: kept, and now qualified.** A consumer needs to know when the service is ready. The
     signals are `GET /api/v1/info` answering 200 with the token, and, under the container profile, an unauthenticated
     `GET /actuator/health` answering `{"status":"UP"}` (ADR-0041). The jar journey checks both.
   - **Request-response latency: no requirement is set here.** None existed, and none is invented. A consumer's bound is
     its own. The Saving Grace Mission, for instance, reported (relayed, 18 December 2026) that its NFR-002 reports or
     refuses within 3 s when a provider cannot be reached, and SG-3's client has its own timeouts. A latency requirement
     on the service would come from a consumer that needs it.
6. **Native compilation may be revisited** "when demonstrated consumer needs or deployment constraints justify the
   investment". That needs a new record. The removed machinery is in the history of #800 and this record's pull
   request, and the research is proposed for retention in Wayfinder (#81, draft).

## Consequences

### Positive

- **A release needs no native build.** No release depends on a 7 GB macOS runner's variance, and no GraalVM is
  installed or verified anywhere.
- **One artifact for every platform**, built once on Linux and qualified on four.
- **Less code to keep.** No reachability hints to keep in step with the code, and no nightly native build.
- **Better qualification than before.** The journey adds a governed read and a restart, which no check had before, on
  every platform.

### Negative

- **Every user needs Java 25 or later.** The common installs are 17 and 21.
- **A slower start and more memory than native.**
  - First answers in the four-platform jar journey (run 50279641771, this record's pull request, the start after a
    cold checkout): linux-x64 6.2 s, linux-arm64 4.2 s, macOS arm64 5.7 s, Windows x64 11.5 s; restarts 3.9 to 7.7 s.
    Earlier: 4.1 to 4.6 s on linux-x64 in #81's measurements, and 8.5 s on macOS in #803's journey (run 50263077261).
    NFR-001's 5 s target would have warned on three of the four; its failing bounds were 30 s native and 60 s for the
    jar. Core's own start budget, where it starts a service, is 15 s (`launcher.py`).
  - Idle memory is 300 to 345 MB, against about 150 MB native.
  - Neither matters to a consumer that reaches a running endpoint.
- **macOS and Windows have no native executable,** which a user may expect from a CLI-adjacent tool.

### Risks

- **Java detection is the user's.** Run directly, the jar does not check its Java version. It fails with the JVM's own
  error, which the guides name. Core refuses with its own remedy when it runs the jar.
- **A macOS-only defect can reach a release.** macOS does not gate a release. A red macOS journey is visible in the
  release's run and on `main`, and it is the Operator's to act on.
- **A platform-only defect between releases.** The four-platform journey does not run on a pull request. A change that
  breaks only on Windows or macOS is found on `main` or at the release.
- **Core's own documents describe native distribution:** the companion wheel's README, `service-pins.md`, and core ADR
  2026-10-29-1 D-4 and D-5. Core's remedy for a jar-only pin also reads "or run on one of: none". These are Core's to
  change, and SG-3 has them.

## Alternatives considered

### Keep native executables for Linux and Windows only

That was the morning's interim option C, applied to every platform but macOS. It keeps the hint machinery, a GraalVM
install and three native builds for a guarantee no consumer uses. The Operator chose coherent removal.

### A jlink image, a bundled runtime or an AOT cache

They would cut the Java prerequisite or the start time, but they are new packaging machinery. The Operator excluded
them.

### Keep NFR-001 and tune the JVM start

It would keep a requirement whose premise is gone and invest in meeting it. The Operator: "Do not introduce
optimisations or compensatory machinery merely to satisfy a requirement inherited from a previous deployment model."

## Revisit when

- A consumer needs the service without a Java install, or needs a start bound: for example, a deployment that starts
  the service per command again.
- A platform beyond the four is to be qualified.

## References

- [ADR-0046](/adr/0046-service-release-line-and-native-packaging/), [ADR-0060](/adr/0060-native-build-runs-nightly-and-per-release/),
  [ADR-0079](/adr/0079-dependencies-resolve-through-a-maven-central-mirror/),
  [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/),
  [ADR-0041](/adr/0041-containerized-configuration-model/).
- Mission `service-release-native-01M693YF`, `spec.md`: NFR-001 as set.
- #800 (the native memory fix), #801 and #802 (follow-ups), #803 (the superseded macOS-only removal).
- Wayfinder, proposed [ADR-0010](https://github.com/open-kitty/wayfinder/blob/42373c18446ea9996f296edfcadd7d353876a19e/docs/adr/0010-a-qualified-jvm-journey-on-every-supported-os-native-distribution-optional.md)
  and the source record of the Operator's words,
  [`architect-direction-2026-12-18-native-distribution`](https://github.com/open-kitty/wayfinder/blob/42373c18446ea9996f296edfcadd7d353876a19e/docs/context/architect-direction-2026-12-18-native-distribution.md)
  (pull request 86, draft, at `42373c1`).
- Wayfinder [#81](https://github.com/open-kitty/wayfinder/pull/81), [#80](https://github.com/open-kitty/wayfinder/pull/80)
  and [#82](https://github.com/open-kitty/wayfinder/issues/82).
