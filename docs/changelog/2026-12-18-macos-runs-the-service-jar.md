---
okf_version: "0.2"
title: macOS runs the service jar; no macos-arm64 native executable for now
description: "ADR-0090, interim operator decision: no macos-arm64 native executable; macOS runs the jar on Java 25, qualified on macOS for every release."
doc_status: active
updated: 2026-12-18T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0090-macos-runs-the-service-jar-no-macos-native-build
  - adr/0046-service-release-line-and-native-packaging
  - adr/0060-native-build-runs-nightly-and-per-release
  - guides/service-build
audience:
  - profile: core-maintainer
    guidance_text: Read this for the asset a Mac takes now and the target your service pin no longer finds.
  - profile: governance-lead
    guidance_text: Read this for what a Mac user needs to run the service.
---

# 2026-12-18 — macOS runs the service jar; no macos-arm64 native executable for now

**The operator decided on 18 December 2026, as an interim decision,** to drop the macOS native build:
[ADR-0090](/adr/0090-macos-runs-the-service-jar-no-macos-native-build/). A native macOS build is to be reconsidered
"once the ecosystem advances".

**Before:** a release carried four native executables: linux-x64, linux-arm64, macos-arm64 and windows-x64. The
macOS one was built nightly and per release on a 7 GB runner, and its timeout blocked `service-v0.1.0-rc.5`.

**Now:**

- A release carries native executables for linux-x64, linux-arm64 and windows-x64, plus the jar and the pack-doctor
  jar. That is five assets and eleven files.
- Every Mac runs `spec-kitty-charter-service-<ver>.jar` on Java 25. On linux-x64 hardware the jar first answers in
  about 4 s, against about 0.2 s for a native executable; no macOS figure was measured.
- `service-native.yml` no longer runs on macOS.
- **The Mac's journey is qualified.** A `jar-journey (macos)` job starts that jar on macOS with stock Java 25. It
  checks the start, the first healthy answer and a shutdown on SIGTERM, on every push to `main` and every release. A
  release does not publish unless it passes, and the job reports the macOS start time against NFR-001's 5 s.

**For Core:** a pin that names `macos-arm64` would no longer find that asset; pin without it. Per the research in
[Wayfinder #81](https://github.com/open-kitty/wayfinder/pull/81), Core sends a host with no pinned native target to
the jar, and no Charter service pin exists yet.
