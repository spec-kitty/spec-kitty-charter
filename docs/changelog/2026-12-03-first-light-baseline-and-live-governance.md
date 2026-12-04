---
okf_version: "0.2"
title: First Light's baseline moves to open-packs main, with live governance recorded
description: First Light's baseline is open-packs main 1c8959f2, the R6 jars rebuild byte for byte, and R5 point 1 records live governance as the direction.
doc_status: active
updated: 2026-12-03T00:00:00Z
type: Changelog
kind: Changelog
related:
  - plans/first-light
  - plans/first-light-2026-12-01
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you run First Light, or before you pin the packs it serves.
---

# 2026-12-03 — First Light's baseline moves to open-packs main, with live governance recorded

**First Light now runs against spec-kitty-open-packs `main` at `1c8959f2`** (PR #691).

- **Baseline.** [First Light](/plans/first-light/) and its run of
  [2026-12-01](/plans/first-light-2026-12-01/) name the open-packs commit, the charter commit `acb4b140` the
  jars were built from, and the pack-doctor check at that commit.
- **Reproducible jars.** Two clean rebuilds of the R6 jars at `acb4b140` gave the same bytes. The measurement is
  recorded in the Op's evidence.
- **R5 point 1 is live governance.** A pack update applies to an unpinned active charter at once. Following the
  Architect's direction of 2026-12-01, this is recorded as the intended behavior, not as a limitation; ADR-0085
  (Proposed) writes it down. A deliberate pin is the operator's choice, and what applied at a given time is still an
  open question.
