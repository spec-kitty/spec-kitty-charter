---
okf_version: "0.2"
title: Schema $ids move to urn:org.open-kitty:schema
description: "The spec-kitty.ai domain is gone; the packs and offering schemas identify themselves by urn:org.open-kitty:schema: URNs, a breaking contract change."
doc_status: active
updated: 2026-12-15T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
  - guides/pin-the-packs-contract
audience:
  - profile: contract-consumer
    guidance_text: Read this if you resolve or compare the pack or offering schemas by their $id.
  - profile: charter-service-contributor
    guidance_text: Read this if you add a schema or change how the service loads them.
---

# 2026-12-15 — Schema $ids move to urn:org.open-kitty:schema

**The `spec-kitty.ai` domain is gone, so the charter's schemas no longer name it** (operator decision, 2026-12-15).

- **What changes.** Every bundled packs schema's `$id` is `urn:org.open-kitty:schema:charter/packs/<kind>.schema.json`
  (was `https://schemas.spec-kitty.ai/charter/packs/<kind>.schema.json`), and the offering schema's is
  `urn:org.open-kitty:schema:charter/offering/ActivationConfig.schema.json`. The service's schema loader maps the new
  prefix onto its bundled copies (`PackSchemas.ID_PREFIX`), so no schema is fetched, as before.
- **Who moves.** It is a breaking change to the packs contract (`contracts/packs/CHANGELOG.md`) and the charter
  contract (`contracts/charter/changes/`). A consumer that resolves or compares schemas by `$id` moves with the next
  release; doc-kitty refreshes its vendored snapshot from that release.
- **What does not.** The schemas' validation rules, the API and the Java package names.
