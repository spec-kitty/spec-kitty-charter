---
okf_version: "0.2"
title: Purpose before proxy
description: The operator adopted the "Purpose before proxy" directive; review is proportionate, findings are handled by severity and delegated review states its actual independence.
doc_status: active
updated: 2026-12-08T00:00:00Z
type: Changelog
kind: Changelog
related:
  - development/issue-tracker
  - development/cloud-session-setup
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you plan a review, handle a finding or write a review comment.
---

# 2026-12-08: Purpose before proxy

The operator adopted the "Purpose before proxy" directive as binding on this repository (#699).
`charter.md` quotes it until it lands in the `spec-kitty-open-packs` foundation pack, and then
points to the pack. Text that conflicted with it changed in the same pull request:

- **Review is proportionate.** Contract, architecture and domain changes still get adversarial
  review at the plan point and before merge, plus operator approval. The runner sizes the review
  to the change's risk.
- **Findings are handled by severity.** HIGH is fixed before the merge. MEDIUM is fixed or filed
  as a follow-up. LOW and NIT are folded, or recorded under "Not done" with a reason. Only the
  operator accepts a deviation ([Keep the issue tracker small](/development/issue-tracker/)).
- **Delegated review states its independence.** The review comment is now headed "Adversarial
  review (in-session subagents)" and says what that independence is
  ([Set up a Claude Code cloud session](/development/cloud-session-setup/)).
- **Test first where it helps.** Use it for feedback, design discovery or defect reproduction,
  and report the actual sequence.
- **Retired-name scans.** Existing scans stay. Add a new one only when a retired name could
  really return, not because an earlier Mission had one.

Integrity protections, PROJECT_002, the required CI gate and release requirements are unchanged.
