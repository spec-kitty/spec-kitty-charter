---
okf_version: "0.2"
title: A second charter service on one configuration root refuses to start
description: The service locks its configuration root while it runs, so a second process on the same root is refused at startup instead of silently losing an acknowledged write.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - architecture/service-lifecycle
  - adr/0061-one-replica-per-deployment
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you start the service yourself, or run tests that start two services.
---

# 2026-12-12 — One writer per configuration root, enforced

**A second charter service on one configuration root now refuses to start**
([#349](https://github.com/open-kitty/spec-kitty-charter/issues/349)).

- **Before.** Two processes over one root could each copy a pack before either swapped it in. The later swap
  discarded the earlier commit, which had already been acknowledged. Only the documentation said not to do it.
- **Now.** A service takes an exclusive lock on `.charter-service.lock` in its configuration root and holds it until
  it stops. A second service on the same root stops at startup with "charter.config-root is in use by another charter
  service". The application contexts of one process share the lock.
- **What it does not do.** It does not support several writers, and it does not detect a hand edit. A root the service
  cannot write to takes no lock. (A root that does not exist when the service starts is created and locked since
  [#729](https://github.com/open-kitty/spec-kitty-charter/issues/729).)
- **When it refuses besides.** A writable root whose lock file cannot be opened (left by another user), or a file
  system that refuses the lock, refuses the start rather than running unguarded.
- **Tests.** The deployable module's tests run with a `user.home` of their own, so a test that boots the service
  without a root never reads or locks a developer's real `~/.spec-kitty/charter`.

The reassessment of limitation L12 decided "refuse to start" over "refuse writes": a reading service can repair an
interrupted commit, so it writes too.
