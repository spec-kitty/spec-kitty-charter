---
okf_version: "0.2"
title: The Gradle distribution and the docs lint tools are verified by checksum
description: The wrapper checks the Gradle distribution's SHA-256, and cspell and markdownlint-cli2 install from a lockfile with integrity hashes instead of an unpinned npx download.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you change the Gradle version or bump a docs lint tool.
---

# 2026-12-12 — Build tools verified by checksum

**Two tools that entered the build unverified are now checked** ([#701](https://github.com/spec-kitty/spec-kitty-charter/issues/701)).

- **Gradle wrapper.** `gradle-wrapper.properties` carries `distributionSha256Sum` for Gradle 9.8.1. The sum was
  taken from `services.gradle.org`, matched against `gradle.org/release-checksums/`, and matched again against a
  fresh download.
- **Docs lint tools.** cspell 9.2.0 and markdownlint-cli2 install with `npm ci` from
  `tools/docs-lint/package-lock.json`, not `npx --yes`. markdownlint-cli2 moved from 0.18.1 to 0.24.2 the same day,
  which clears the high and moderate npm advisories of 0.18.1's dependencies (js-yaml, markdown-it). One low `katex`
  advisory (`GHSA-238p-pmpm-9mq7`, reported through its three dependents) remains: no markdownlint-cli2 release drops
  it yet, and the linter does not render math, so it is accepted. Its new rule MD060 (table column style) is off, so
  the lint result is unchanged.
- **How to bump either:** [Change a dependency](/guides/service-build/#change-a-dependency).

Artifact signatures (`verify-signatures=false`) stay as they were; #701 keeps them open. The GraalVM JDK of the native
build is pinned and verified since [the GraalVM archive entry](/changelog/2026-12-12-graalvm-archive-verified/).
