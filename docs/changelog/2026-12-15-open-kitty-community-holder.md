---
okf_version: "0.2"
title: Open Kitty Community holds the copyright; the client's group is org.open-kitty
description: LICENSE and README name Open Kitty Community (MIT stays), the Java client's group is org.open-kitty, and CI points at the open-kitty repositories and SonarCloud.
doc_status: active
updated: 2026-12-15T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this if you build the Java client from this repository; its group is now org.open-kitty.
  - profile: charter-service-contributor
    guidance_text: Read this for the new copyright holder and the client's coordinates.
---

# 2026-12-15 — Open Kitty Community holds the copyright; the client's group is org.open-kitty

**Spec Kitty, Inc. is shutting down, and the Open Kitty community takes the project over** (operator decision,
2026-12-15).

- **Copyright holder.** `LICENSE` and the README's license line name Open Kitty Community. The license stays MIT,
  and contributors keep the copyright in their own contributions.
- **Java client coordinates.** The `charter-client` group is `org.open-kitty` (was `ai.speckitty.charter`). The
  client is not published yet (#220), so nothing resolves the old coordinates. Its package,
  `ai.speckitty.charter.client`, and every other `ai.speckitty.charter` package are unchanged for now; the move to
  `org.openkitty` is a separate change.
- **Repositories under open-kitty.** The workflows that check out the packs, and `syncPacks`' clone hint, name
  `open-kitty/open-packs`; the docs link check treats `open-kitty/spec-kitty-charter` as this repository.
- **SonarCloud.** The nightly analysis runs only on `open-kitty/spec-kitty-charter`'s `main`, in the `open-kitty`
  organization; the project kept its key. Each analysis carries a project version: the `service-v*` tag on the
  scanned commit, else `gradle.properties`' version.
