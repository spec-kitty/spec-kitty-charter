---
okf_version: "0.2"
title: A docs-only pull request meets the retired-name surface scan before the merge
description: Docs cleanliness runs pack-doctor's surface scan on pull requests and weekly, so a live page that names the retired pack checker fails before it reaches main.
doc_status: active
updated: 2026-12-11T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if the surface scan failed on a docs-only pull request.
---

# 2026-12-11 — The docs gate runs the surface scan

**A docs-only pull request now meets the surface scan before the merge.** pack-doctor's surface scan
(`NoPackCheckSurfaceTest`) refuses the retired pack checker's name on any live page. It ran only in the
service build, which a docs-only pull request skips, so a page naming the old tool first failed on `main`
([#694](https://github.com/spec-kitty/spec-kitty-charter/issues/694)).

- **New job.** `docs-cleanliness.yml` runs `./gradlew :pack-doctor:surfaceTest` as
  "Live pages name no retired tool (surface scan)", on pull requests and weekly. The weekly run notices a
  change outside every concern group of the CI gate.
- **Run it locally** with the command above (Java 25); `docs/guides/docsite.md` lists it with the other checks.
- **The delivery plan** describes [#549](https://github.com/spec-kitty/spec-kitty-charter/issues/549) by its
  title, under the new name.
