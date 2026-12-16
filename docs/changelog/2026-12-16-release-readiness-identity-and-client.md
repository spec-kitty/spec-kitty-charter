---
okf_version: "0.2"
title: The service names the packs contract it reads; the Java client is published under org.openkitty
description: GET /info names the packs contract the service reads, the contract release publishes the Java client under org.openkitty, and the run guide grows.
doc_status: active
updated: 2026-12-16T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - guides/generate-a-client
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this for packsContractVersion on GET /info and for the published Java client, whose package is now org.openkitty.charter.client.
  - profile: charter-service-contributor
    guidance_text: Read this for the release assets the contract release now builds and for the run guide's new sections.
---

# 2026-12-16 — The service names the packs contract it reads; the Java client is published under org.openkitty

An integration run against current packs (Operation Bring Down the House) found that the released service could
not read them, that `GET /info` did not say which pack shapes it reads, that the documented token variable did not
match the release, and that the client was unpublished. This change prepares the release that closes those gaps.

- **`GET /info` answers `packsContractVersion`.** This is the version of the packs contract the service reads packs
  with: the top heading of `contracts/packs/CHANGELOG.md`, released as `contract-packs-v<version>`. With
  `contractVersion` and `packSchemaVersions` (the `schema_version` each pack file must declare), one read names
  both contracts. An additive change toward contract `0.2.0-rc.5`.
- **The Java client is published.** Each `contract-charter-v*` release from `0.2.0-rc.5` on carries
  `charter-client-<version>.jar` and `charter-client-<version>-sources.jar`, each with a `.sha256`. The release
  job builds them with the client's own checks and refuses to publish when one is missing or does not match its
  checksum ([#220](https://github.com/open-kitty/spec-kitty-charter/issues/220)). Before its first publication, the
  client's package moves from `ai.speckitty.charter.client` to `org.openkitty.charter.client`, under the community's
  package root; the service's internal packages are unchanged.
- **The run guide** ([Run the service](/guides/run-the-service/)) says which token variable each release reads
  (`CHARTER_TOKEN` from `service-v0.1.0-rc.4`, `CHARTER_WORKTREE_TOKEN` before it) and how to check both contract
  versions. It shows how to start a charter from a preset without adopting everything on offer, and how to add a
  project's own pack in the canonical shape. It also explains the refusal a pack written for another packs contract
  gets.
- **Links name `open-kitty/spec-kitty-charter`.** The docs, the docsite's edit links and the link check name the
  repository under its current owner. Mission records keep the links as they were written.
