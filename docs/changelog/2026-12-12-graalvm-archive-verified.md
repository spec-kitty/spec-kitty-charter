---
okf_version: "0.2"
title: The GraalVM archive of the native build is verified against a pinned SHA-256
description: The native build checks each GraalVM CE archive against its pinned SHA-256 before use, from the Actions cache or a fresh download, and fails closed on a mismatch.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if the native build fails on a GraalVM checksum, or when you move to another GraalVM release.
---

# 2026-12-12 — The GraalVM archive is verified

**The compiler of the native executables is verified before use** ([#701](https://github.com/spec-kitty/spec-kitty-charter/issues/701)).
`service-native.yml` used to let `graalvm/setup-graalvm` download GraalVM CE 25.0.2 on every run, with no check beyond
TLS. It builds the released executables.

- **Pinned.** `scripts/ci/graalvm-ce.sha256` holds the SHA-256 of each of the four archives. Each was taken from the
  publisher's `.sha256` file and matched against a fresh download.
- **Verified on every run.** `scripts/ci/install_graalvm.sh` checks the archive, cached or downloaded, and installs it
  only on a match. A mismatch fails the job and installs nothing.
- **Cached.** A verified archive is saved in the Actions cache, keyed on the archive name and the pins. A release runs
  with the cache off and downloads fresh.
- **Proved used.** After `setup-graalvm`, a step checks that `GRAALVM_HOME` is the verified install.
