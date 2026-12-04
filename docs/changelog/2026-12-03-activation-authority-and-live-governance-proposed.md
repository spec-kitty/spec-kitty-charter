---
okf_version: "0.2"
title: The service holds the active charter, and governance is live, as Proposed records
description: ADR-0084 and ADR-0085 propose the service's store as the record and live governance; the direction applies now, and ADR-0033 notes it.
doc_status: active
updated: 2026-12-03T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you build anything that reads or writes a project's active charter.
---

# 2026-12-03 — The service holds the active charter, and governance is live, as Proposed records

**Two Proposed records supersede ADR-0033 in part, and their direction applies now** (PR #693).

- **[ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/).** The charter service's
  store is the record of a project's active charter. The operator decides each discrepancy with a local copy. It
  supersedes in part ADR-0033 decisions 1 to 3, where the local file is the source of truth.
- **[ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/).**
  An unpinned active charter follows a pack update at once, and a pin is a deliberate operator choice. It supersedes
  in part ADR-0033 decision 7, where upgrades are opt-in.
- **The direction applies now.** The Architect's direction of 2026-12-01 applies before the records are accepted.
  [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/) carries an interim note to that effect; its decision
  text changes only when the operator accepts the two records.
- **Findings.** The engineering note on activation authority and live governance classifies where the code, the
  contract and the docs still follow ADR-0033.
