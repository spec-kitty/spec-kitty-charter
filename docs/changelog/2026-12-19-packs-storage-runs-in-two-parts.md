---
okf_version: "0.2"
title: The packs-storage mutation shard splits into two
description: infra.storage runs in two class-name parts, so the packs-storage shard is no longer near its 110 minutes.
doc_status: active
updated: 2026-12-19T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0062-nightly-mutation-floor
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if a weekly mutation shard nears its time, or you split a floor group into parts.
---

# 2026-12-19 — The packs-storage mutation shard splits into two

**The weekly mutation run of 2026-12-14 was green, but its packs-storage shard took 106 of its 110 minutes**
([#657](https://github.com/open-kitty/spec-kitty-charter/issues/657)). `infra.storage` has twice the mutants it had when
first measured, so it now runs in two parts ([ADR-0062](/adr/0062-nightly-mutation-floor/), amendment of 2026-12-19).

- **Nine shards.** `infra.storage` runs as `storage.a-m` (its top-level classes A to M) and `storage` (the rest), on the
  shards packs-storage-a-m and packs-storage. The summary scores the group once on the merged parts.
- **Unchanged:** the floors, the PIT scope, the cron and the budget.
