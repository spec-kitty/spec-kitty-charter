---
okf_version: "0.2"
title: The service is distributed as a jar; GraalVM native-image is retired
description: "ADR-0090: a release carries the service jar, qualified on four platforms; no native executables; Java 25 or later is the prerequisite; NFR-001 is retired."
doc_status: active
updated: 2026-12-18T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
  - adr/0046-service-release-line-and-native-packaging
  - adr/0060-native-build-runs-nightly-and-per-release
  - guides/run-the-service
  - guides/service-build
audience:
  - profile: core-maintainer
    guidance_text: Read this for what a service release carries now and what stays stable for your pin.
  - profile: governance-lead
    guidance_text: Read this for what you need to run the service.
---

# 2026-12-18 — The service is distributed as a jar; GraalVM native-image is retired

**The Operator decided on 18 December 2026** to retire the GraalVM native-image build and its release machinery on
every platform: [ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/). The next release,
`service-v0.1.0-rc.6`, is the first without native executables. The `service-v0.1.0-rc.5` tag names an unpublished
native attempt and stays as it is.

**Before:**

- A release carried four native executables (linux-x64, linux-arm64, macos-arm64, windows-x64) beside the jar: 13
  files.
- The native executables were built nightly and per release. The macOS build timed out on the rc.5 tag.

**Now:**

- **What a release carries:** `spec-kitty-charter-service-<ver>.jar` and `pack-doctor-<ver>.jar`, one `.sha256` each,
  and `SHA256SUMS`. That is 5 files, every asset attested as before.
- **What you need:** Java 25 or later, any vendor. Run the service with `java -jar spec-kitty-charter-service-<ver>.jar`.
  An older Java fails at once with `UnsupportedClassVersionError`
  ([Run the service](/guides/run-the-service/)).
- **How it is qualified:** on every release, the very jar released is started on linux-x64, linux-arm64, macOS arm64
  and Windows x64. On each it must:
  - get ready;
  - pass the smoke checks;
  - serve a governed read, an activation's context;
  - stop cleanly: the process ends, and its port and root lock are released; a restart then serves the same read.

  A release is refused unless all four pass.
- **NFR-001's 5-second start is retired.** Its premise, a daemon that Core started on demand, is gone: Core consumes a
  running endpoint. Readiness is still checked, and startup is reported in milliseconds.
- **No machinery is left behind:** no GraalVM, no runtime hints and no nightly native build. The native-distribution
  research is proposed for retention in Wayfinder (#81, draft).

**For Core:**

- These are unchanged: the tag line, the jar's name, the `SHA256SUMS` format and the attestation's signer workflow.
- A pin of this release maps the jar. The native targets are reported as absent.
