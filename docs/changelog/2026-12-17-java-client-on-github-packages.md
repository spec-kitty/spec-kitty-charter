---
okf_version: "0.2"
title: The Java client is published to GitHub Packages
description: Each contract release also publishes org.open-kitty:charter-client to the repository's Maven registry, as the release's own files with a POM.
doc_status: active
updated: 2026-12-17T00:00:00Z
type: Changelog
kind: Changelog
related:
  - development/contract-consumers
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this to resolve the Java client from GitHub Packages with Gradle or Maven instead of downloading the jar.
  - profile: charter-service-contributor
    guidance_text: Read this for the client-packages workflow, when it runs and how to run it again.
---

# 2026-12-17 — The Java client is published to GitHub Packages

**The generated Java client is on GitHub Packages** (operator decision of 2026-12-17, "Add Maven publishing"):
`org.open-kitty:charter-client:<contract version>`, its jar and sources jar, with a POM that names its five runtime
dependencies, its license and its source tag, in the Maven registry of this repository. It is listed in the
organization's package inventory.

- **The release's own files.** `.github/workflows/client-packages.yml` downloads the client from the
  `contract-charter-v*` release, checks it against the release's `.sha256`, publishes those files
  (`-PreleasedClientDir`), then downloads them back from the registry and checks them again.
- **After the release, never instead of it.** `contract-release.yml` runs it once the release exists, in the only job
  granted `packages: write`; a rehearsal never runs it. If it fails, the release stays as published, and the workflow
  is run again by hand with the tag. A version the registry already holds is not published again; one it holds only
  in part (an upload that broke off) makes the run fail, naming the fix: delete that version in the package's
  settings, then run it again.
- **0.2.0-rc.5** predates the workflow; the same manual run publishes it. Gradle runs from the workflow's own commit,
  and the run refuses unless the client's runtime dependencies there are the tag's, so the POM names the right ones.
- **Consumers** resolve it with a token that has `read:packages`, even though the package is public
  ([For contract consumers](/development/contract-consumers/)); the GitHub release stays the reference to pin.
