---
okf_version: "0.2"
title: Guides
description: Task-oriented how-tos for contributors to the charter service and, later, for its consumers.
doc_status: draft
updated: 2026-12-13T00:00:00Z
type: Guide
kind: Hub
audience:
  - profile: charter-service-contributor
    guidance_text: Find the how-to for the task in front of you.
  - profile: pack-author
    guidance_text: Find the how-to for writing or reviewing a pack artifact.
---

# Guides

- [Contributing](/guides/contributing/) — how work lands in this repository while it is being
  bootstrapped.
- [Building the docsite](/guides/docsite/) — building and checking the doc-kitty site
  locally, and what CI publishes.
- [Building the service](/guides/service-build/) — building and testing the charter service,
  changing the contract or a dependency.
- [Run the service](/guides/run-the-service/) — from the jar to a running service with packs and an activation, and
  the effective guidance it puts in force; packs placed at the start or registered at run time.
- [Consult a Charter without a mission](/guides/consult-a-charter-without-a-mission/) — ask an activation what applies
  to your work from a profile and your circumstances, with no mission type or step, and read what the answer claims.
- [Run the service in a container](/guides/run-in-a-container/) — the `container` profile under
  docker compose, with its secrets mounted and none committed, and one
  container per configuration root.
- [Author a procedure](/guides/author-a-procedure/) — the checklist for a procedure: what the closed
  schema refuses, and the three refusals of ADR-0052 that review applies.
- [Compose packs](/guides/compose-packs/) — declaring `depends_on`, qualifying references across packs, settling
  a sibling conflict, and the table of the eleven composition refusals.
- [Enforce presets on an organization's projects](/guides/enforce-org-presets/) — a governing preset with must-have
  items and `policy.yaml` levels, and how to convert a pack that still ships `org-charter.yaml`.
- [Check packs](/guides/check-packs/) — download and verify the `pack-doctor` jar, check a set of packs on your machine
  with no service, and read its report, its exit codes and what only the service checks.

- [Generate your own client](/guides/generate-a-client/) — fetch and verify the published contract, and generate a Java
  or Python client with the pinned generator and the options that tolerate additive 0.x changes.
- [Pin the packs contract](/guides/pin-the-packs-contract/) — fetch a packs contract release, check it against its
  SHA-256s, record the pin, and run the classifier conformance cases against your own reader.

More consumer how-tos (depending on a contract release) will be added when there is something to depend on.
