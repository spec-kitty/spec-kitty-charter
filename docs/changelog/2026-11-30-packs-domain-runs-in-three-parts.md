---
okf_version: "0.2"
title: The packs-domain mutation shard splits into three
description: A mutation part may name class-name patterns, and packs.domain runs in three parts, so the packs-domain shard is no longer near its 110 minutes.
doc_status: active
updated: 2026-11-30T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0062-nightly-mutation-floor
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if a weekly mutation shard nears its time, or you split a floor group into parts.
---

# 2026-11-30 — The packs-domain mutation shard splits into three

**The weekly mutation run of 2026-11-30 was green, but its packs-domain shard took 107 of its 110 minutes** (#686).
`packs.domain` now runs in three parts ([ADR-0062](/adr/0062-nightly-mutation-floor/), amendment of 2026-11-30).

- **Class-name pattern parts.** A part may name `<package>.[X-Y]*`, the top-level classes of a package whose name
  starts with a capital from `X` to `Y`. A class belongs to the part with the most specific entry that holds it, so
  the part that names the package keeps the rest of it, new sub-packages included. The build refuses parts that would
  score one class twice.
- **Eight shards.** `domain+application` runs in five parts: `domain`, `domain.a-o`, `domain.rules`, `application` and
  `storage.rules` (renamed from `rules`, its shard `packs-storage-rules`). The three domain parts carry about 41, 29
  and 30 % of the old shard's test runs. A build-logic test holds the workflow's shards to the declared parts. The
  floors, the PIT scope, the cron and the budget are unchanged.
- **`infra.storage`** can be split the same way when it needs to be
  ([#657](https://github.com/spec-kitty/spec-kitty-charter/issues/657)).
