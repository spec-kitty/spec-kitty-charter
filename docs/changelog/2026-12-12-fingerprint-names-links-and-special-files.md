---
okf_version: "0.2"
title: The source fingerprint names links and special files
description: A link or special file that appears in a pack now moves the source fingerprint, so a read verified before it is never answered again after it.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - architecture/service-lifecycle
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you change what the source fingerprint digests or a cache keyed on it.
  - profile: contract-consumer
    guidance_text: Read this if you compare Charter-Source-Fingerprint values across service versions.
---

# 2026-12-12 — The source fingerprint names links and special files

**A link or a special file (a FIFO, a socket, a device) in a pack now moves the source fingerprint**
([#734](https://github.com/spec-kitty/spec-kitty-charter/issues/734)).

- **Why.** The composing read refuses a pack that holds one (D6, R-ad). The fingerprint digested regular files
  alone, so a link added after a verified read left it unchanged, and a cache keyed on it, such as the composition
  facts cache, could answer the earlier compose.
- **What changed.** After a pack's files, the fingerprint names each of its links and special files by its
  pack-relative path. It never reads through a link or opens a special file. The pack's one tree walk lists them.
- **What stays.** A pack that holds neither digests exactly as before. Only the value of
  `Charter-Source-Fingerprint` changes, and only where a configured pack holds a link or a special file; its shape
  does not.
