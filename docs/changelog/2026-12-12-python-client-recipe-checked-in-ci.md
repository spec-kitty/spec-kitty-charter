---
okf_version: "0.2"
title: The Python client recipe is checked in CI
description: The service workflow now generates the Python client of the generate-a-client guide and runs it against the jar it built, so the guide's Python steps stay true.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/generate-a-client
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this if you follow the Python steps of Generate your own client.
  - profile: charter-service-contributor
    guidance_text: Read this if you change the contract, the service or the client build.
---

# 2026-12-12 — The Python recipe is checked on every change

**The Python steps of [Generate your own client](/guides/generate-a-client/) are now proven by CI, so they cannot drift from the
contract or the service unnoticed** ([#716](https://github.com/spec-kitty/spec-kitty-charter/pull/716)).

- **The build generates the guide's client.** `:client-java:generatePythonClient` uses the pinned generator, the guide's
  options and package name, and the guide's enum-template change (`PythonEnumTemplate`).
- **The service workflow runs it.** Its `jar` job installs the client with hash-pinned dependencies and runs the probes of
  `scripts/ci/generated-client/exercise.py` against the jar it built, over the example packs: the documented 304 and YAML
  gaps, the unknown enum value and member, and the error answers included.
- **The guide cannot fall behind the build.** `HowToTest` holds the page's Python options, package name and enum-template
  change to the build's.

Nothing Python is published, and the contract and the service are unchanged. See
[Building the service](/guides/service-build/#the-java-client) for the checks.
