---
okf_version: "0.2"
title: The docsite names its open-kitty address
description: The docsite named the former spec-kitty Pages domain, which serves nothing, as its address; its canonical and edit links now name open-kitty.
doc_status: active
updated: 2026-12-17T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/docsite
  - guides/generate-a-client
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you link to the docsite or fetch the OpenAPI snapshot from it; the address changed.
---

# 2026-12-17 — The docsite names its open-kitty address

**The docsite is served at `https://open-kitty.github.io/spec-kitty-charter/`, but it named
`https://spec-kitty.github.io/spec-kitty-charter/` as its canonical address.** That domain belonged to the former
`spec-kitty` organization and answers 404, so the canonical links, the sitemap, the feeds and the exported
knowledge-format bundle sent readers and crawlers to nothing.

## What changed

- **The site origin.** `site/astro.config.mjs` defaults `SITE` to `https://open-kitty.github.io`, and the
  `check:built-links` and `check:okf` scripts in `site/package.json` check against the same origin.
- **The edit links.** "Edit this page" opens `open-kitty/spec-kitty-charter` instead of relying on GitHub's
  rename redirect; `lychee.toml` excludes that repository's own blob and tree links as before.
- **The links in the docs.** The README, the docsite guide, the changelog hub and the
  [client generation guide](/guides/generate-a-client/) name the `open-kitty.github.io` address. The guide's
  `curl` commands for the OpenAPI snapshot failed until now.

## What to do

Fetch the OpenAPI snapshot from `https://open-kitty.github.io/spec-kitty-charter/reference/api/main/`. Nothing else
changes for a local build.
