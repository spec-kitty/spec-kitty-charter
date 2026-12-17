---
okf_version: "0.2"
title: Sessions install the released Spec Kitty CLI; links name open-kitty
description: Cloud sessions install the released spec-kitty-cli 4.0.0rc9 from the release index, not an editable core checkout; live docs link the open-kitty repositories.
doc_status: active
updated: 2026-12-17T00:00:00Z
type: Changelog
kind: Changelog
related:
  - development/cloud-session-setup
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you set up a cloud session or brief one; the CLI install route changed.
---

# 2026-12-17 — Sessions install the released Spec Kitty CLI; links name open-kitty

**The released CLI is the instrument; a development build of core is a product under change** (operator
ruling). The [cloud session setup page](/development/cloud-session-setup/) recommended
`uv tool install --force -e ../spec-kitty`, an editable core checkout, which sessions' permission
classifiers also refused.

## What changed

- **The CLI install.** Step 3, the setup-script snippet and the orchestrator checklist install
  `spec-kitty-cli==4.0.0rc9` from the release index (`SPEC_KITTY_INDEX`) with prereleases allowed. The
  editable install and the clone of core it needed are gone; testing a change to core runs that
  checkout's own build as the product under test, with the released CLI kept on `PATH`.
- **A known issue, recorded on the page.** The pinned command does not resolve today: rc9 needs
  `spec-kitty-events>=11.5.0,<12`, which is on PyPI, while the index serves only 12.0.0. The page names
  the workaround and leaves accepting its dependency-confusion risk to the operator, and says not to
  add the setup-script snippet until the issue is fixed: a failing setup script stops sessions starting.
- **The links.** The README and the live docs (architecture, context, API, guides, development, the
  roadmap, open questions and the first-light plan) link `github.com/open-kitty/…` instead of relying on the rename redirect
  from `github.com/spec-kitty/…`; `spec-kitty-open-packs` links point to `open-kitty/open-packs`. The
  domain table allows `open-kitty.github.io` for the docsites; `spec-kitty.github.io` serves nothing. Dated
  records (changelog entries, ADRs, Mission artifacts, dated plans and evidence) keep their links.

## What to do

Set `SPEC_KITTY_INDEX` on the cloud environment as Step 3 says, and install the CLI with the command
there. If it fails, report it rather than install core from a checkout.
