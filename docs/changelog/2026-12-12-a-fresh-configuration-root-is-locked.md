---
okf_version: "0.2"
title: A configuration root that does not exist yet is created and locked at startup
description: The writer lock now creates a missing configuration root, so two services started on a fresh root no longer both run unguarded.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - architecture/service-lifecycle
  - adr/0038-one-configuration-root-a-directory-per-domain
  - adr/0061-one-replica-per-deployment
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you start the service on a root that does not exist yet, for example a first local run.
---

# 2026-12-12 — A fresh configuration root is locked from the first start

**A service started on a configuration root that does not exist yet creates the root and locks it**
([#729](https://github.com/spec-kitty/spec-kitty-charter/issues/729)).

- **Before.** The writer lock of [#349](https://github.com/spec-kitty/spec-kitty-charter/issues/349) was taken only
  on a root that already existed. The first write created the root, so two services started on a fresh local root
  both ran unguarded for their whole life, and an acknowledged write could be lost.
- **Now.** At startup the lock creates the missing root, as the first write would have, and takes its lock. A second service on the same
  root refuses to start, as for any other root.
- **What is created.** The root and `.charter-service.lock`, nothing else: `packs/` and `activations/` are still
  created by the first write. ADR-0038 decision 4 ("the service creates no directory") is narrowed to say so.
- **A mistyped root is created too.** Outside the container profile, a root that is mistyped is now created, with its
  missing parents, and logged at info, instead of the service starting on nothing; check the info line after a first
  start on a new path.
- **A root that cannot be created** (a parent the service cannot write to) takes no lock and logs a warning, as a root
  it cannot write to does.
- **The container profile is unchanged.** Its root is the mounted volume and must exist, or the start fails; the lock
  never creates it there, so an unmounted volume is still refused.
