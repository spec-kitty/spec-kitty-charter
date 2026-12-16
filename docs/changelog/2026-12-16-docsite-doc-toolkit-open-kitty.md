---
okf_version: "0.2"
title: The docsite builds on doc-kitty 0.8.2, now @open-kitty/doc-toolkit
description: doc-kitty moved to the open-kitty organization, so the docsite installs its toolkit as @open-kitty/doc-toolkit 0.8.2, which also brings the paged hub listings of 0.8.1.
doc_status: active
updated: 2026-12-16T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you build the docsite locally; the toolkit's package name and npm scope changed.
---

# 2026-12-16 — The docsite builds on doc-kitty 0.8.2, now @open-kitty/doc-toolkit

**doc-kitty moved to the `open-kitty` organization, and GitHub Packages ties an npm scope to the organization that
owns it, so the toolkit is now `@open-kitty/doc-toolkit`.** The site is built with `@open-kitty/doc-toolkit`
`0.8.2` instead of `@spec-kitty/doc-toolkit` `0.8.0`. Astro 7, Starlight 0.42, Node 22.22, Playwright 1.62.1 and
the PlantUML render service stay as they were.

## What changed

- **The package name and scope.** `site/package.json`, the site's imports, `site/.npmrc` and the docs-site
  workflow's `setup-node` scope use `@open-kitty`. `site/package-lock.json` is regenerated. The diagram render
  cache key moves to `dk-diagram-0.8.2-`, so the first build after this change renders every diagram again.
- **Large hubs list their pages across listing pages.** doc-kitty 0.8.1, which 0.8.2 renames, pages a hub with
  more than 50 pages: its hub page lists the first 50 as cards and links `/<hub>/page/2/` onwards. The changelog
  and the decision records are such hubs. The sidebar cap of 0.8.0 is unchanged.

## What to do

Run `npm ci` in `site/` again. The token line in your `~/.npmrc` (`//npm.pkg.github.com/:_authToken=…`) names no
scope, so it stays as it is.
