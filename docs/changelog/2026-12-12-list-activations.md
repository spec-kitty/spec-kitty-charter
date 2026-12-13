---
okf_version: "0.2"
title: The service lists the activations it holds
description: GET /activations lists every stored activation in id order with its revision and self link, and the ids of any stored document that cannot be read.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - api/service-contract
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if a client needs to find an activation whose id it does not hold.
---

# 2026-12-12 — A list of activations

**`GET /activations` now lists the activations the service holds** (`listActivations`,
[#723](https://github.com/spec-kitty/spec-kitty-charter/issues/723)). Before, the path answered only the create, so a
client that had lost an activation's id could not find it again.

- **What it answers.**
  - Each readable activation, in id order, with its revision (the token its writes answer as their `ETag`) and a
    `self` link to its read.
  - The ids of the stored documents that cannot be read, under `unreadable`. Each one's own read answers its fault.
- **What it does not do.**
  - It composes nothing and judges no pack, so a broken pack never refuses it.
  - It is unpaged, as the preset list is; paging later would be additive.
  - It carries no `ETag`.
- **Store parity.** The in-memory activation store now reports unreadable documents as the file store does.
