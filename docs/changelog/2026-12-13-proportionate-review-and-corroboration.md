---
okf_version: "0.2"
title: Proportionate review and corroboration
description: Review follows proportionate review and corroboration; a review comment describes what was actually done and its material limitations, not the reviewer's nominal independence.
doc_status: active
updated: 2026-12-13T00:00:00Z
type: Changelog
kind: Changelog
related:
  - development/cloud-session-setup
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you plan a review or write a review comment.
---

# 2026-12-13: Proportionate review and corroboration

The operator defined **proportionate review and corroboration** as the way review is arranged in
this repository. The charter's "How work lands" now carries it, and the glossary defines it.

Independence belongs to an assessment and its relation to the work, not to the reviewer. A
shared session, profile or model no longer counts by itself against a review, and a separate one
no longer counts by itself for it. A separately reproduced result corroborates even when the same
model family ran both executions. Where more assurance is warranted, a review may draw on
evidence, reproduction, challenged assumptions, complementary disciplines and separated
responsibilities; none of them is required by default.

Wording that tied independence to the reviewer was corrected, without adding guidance:

- `charter.md`, "How work lands" and "Orchestrating cloud sessions": the review comment describes
  the review actually performed and the limitations that materially affect confidence in it,
  instead of stating its independence from the runner's session and model.
- `AGENTS.md`, "Orchestration rules for agents": the same.
- [Set up a Claude Code cloud session](/development/cloud-session-setup/), "Running several cloud
  sessions" and the brief checklist: the same.

The "Adversarial review (in-session subagents)" comment heading and the rule of no reviewer
sessions are unchanged.
