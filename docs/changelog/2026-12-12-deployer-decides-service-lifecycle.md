---
okf_version: "0.2"
title: The deployer decides how the charter service runs
description: ADR-0086 is accepted. A per-person, per-worktree, client-started or containerized service are all supported arrangements; core's launcher is one of them, not a prerequisite.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0086-the-deployer-decides-how-the-charter-service-runs
  - architecture/service-lifecycle
audience:
  - profile: individual-developer
    guidance_text: Read this to know that running the service yourself, one per person, is a supported deployment.
  - profile: governance-lead
    guidance_text: Read this for which guarantees hold however the service is run.
---

# 2026-12-12 — The deployer decides how the charter service runs

**[ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) is accepted** (operator, 2026-12-12).

- **Supported arrangements.** A service started by hand and kept per person, one started per project or worktree,
  one started by a client tool such as core's launcher, and a self-hosted or container deployment. None is a
  prerequisite of another, or of the service's correctness.
- **Guarantees in every arrangement.** It fails closed, every request carries a bearer credential from the
  environment or a secrets file, a local service keeps loopback and the browser guard, and one process writes a
  configuration root.
- **Records.** ADR-0011 decision 2 and ADR-0034 decision 1 carry dated notes, open question 34 is decided, and the
  [service lifecycle](/architecture/service-lifecycle/#deployment-arrangements) page describes every arrangement.
- **Not yet fixed.** The start interface and script (delivery slice M1).
