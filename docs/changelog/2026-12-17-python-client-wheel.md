---
okf_version: "0.2"
title: The contract release publishes the Python client as a wheel
description: Each charter contract release attaches openkitty_charter_client as a reproducible wheel with its sha256, generated and checked as the Java client is.
doc_status: active
updated: 2026-12-17T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/generate-a-client
  - guides/service-build
  - development/contract-consumers
audience:
  - profile: contract-consumer
    guidance_text: Read this to pin the published Python client by release tag and sha256 instead of generating your own.
  - profile: charter-service-contributor
    guidance_text: Read this for the wheel the contract release builds and the check that runs it against the jar.
---

# 2026-12-17 — The contract release publishes the Python client as a wheel

**Charter publishes a Python client next to the Java one** (operator decision of 2026-12-17, recorded as an amendment to [ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/)). Both
are generated from the contract by this repository's own pipeline and attached to each `contract-charter-v*` release
with a `.sha256`, versioned with the contract, so a consumer pins a tag and a checksum and runs no generator.

- **The wheel.** `openkitty_charter_client-<version>-py3-none-any.whl`: distribution `openkitty-charter-client`,
  import package `openkitty_charter_client`, Python 3.10 or later. Its version is the contract's in PEP 440 form
  (`0.2.0-rc.5` is `0.2.0rc5`; the unpublished `0.2.0-SNAPSHOT` is `0.2.0.dev0`). It is generated with the
  generator, options, normalizer rule and enum template of the guide's Python recipe
  ([Generate your own client](/guides/generate-a-client/)).
- **Built with the standard library only.** `scripts/release/python-client-wheel.py` packs it without a build
  backend, so nothing unpinned enters a release, and the same commit gives the same bytes.
- **Checked as it is published.** The service job installs the wheel offline over the hashed, pinned dependencies and
  runs the client probes against the jar it built; the release rehearsal checks the wheel's name, checksum, package and
  metadata version; the publish job refuses a release without it.
- **A contract pre-release is `rc.N`, `alpha.N` or `beta.N`.** The contract release gates refuse any other
  pre-release before it is tagged, because the wheel's PEP 440 version has no form for it
  ([ADR-0022](/adr/0022-contract-versions-start-at-0-x/), amended 2026-12-17).
