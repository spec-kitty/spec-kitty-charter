---
okf_version: "0.2"
title: A consumer can run the service from the jar to an activation
description: A quickstart from the jar to an activation, a redirect for /api/v1, named schema breaches, and a git source that says why it is off and runs on git 2.43.0.
doc_status: active
updated: 2026-12-13T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - adr/0065-pack-registration-replaces-the-whole-pack
audience:
  - profile: governance-lead
    guidance_text: Read this for how to run the service with packs and what its refusals now tell you.
---

# 2026-12-13 — Run the service from the jar to an activation (journey J11)

- **[Run the service](/guides/run-the-service/)** takes a consumer from the jar to the effective guidance of an
  activation: where the service finds its packs (`<config-root>/packs/<pack-id>/`, the configuration root
  `~/.spec-kitty/charter` unless `--configRootLocation` names another), how to place them before the start, and how
  to register them while it runs from a directory, an https archive or git. `scripts/usability/quickstart.sh` runs
  both ways and checks every step. The service logs at the start where it reads the packs from.
- **`/api/v1` redirects to the root.** The prefix without its trailing slash answers `308` to `/api/v1/` instead of a
  bare `404`.
- **A body that breaks its schema names each breach.** The `400` of `POST /packs`, and the bean-validation `400` of the
  other writes, lists `violations` at their JSON pointers (`missing_member`, `unknown_member`, `pattern_mismatch` and
  the rest) instead of a bare `400`.
- **The git source says why it is off.** Its `503 pack_source_unavailable` names a missing git, or the version found
  and the floor, and what to set; a switched-off kind or registration names its property and environment variable.
  The floor is git 2.43.0, not 2.50.1: no flaw fixed between them is in a path the source runs (ADR-0065 D10, note of
  2026-12-13).
