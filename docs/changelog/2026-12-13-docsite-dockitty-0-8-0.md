---
okf_version: "0.2"
title: The docsite moves to DocKitty 0.8.0
description: The documentation site upgrades to DocKitty 0.8.0, folds the changelog and decision-record hubs in the sidebar, and prints pages without the screen chrome.
doc_status: active
updated: 2026-12-13T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for what the toolkit upgrade changes in the sidebar, on paper and in the agent index.
---

# 2026-12-13 — The docsite moves to DocKitty 0.8.0

**The sidebar no longer lists every changelog entry and decision record on every page, and pages print cleanly.**
The site is built with `@spec-kitty/doc-toolkit` `0.8.0` instead of `0.7.0`. Astro 7, Starlight 0.42, Node 22.22,
Playwright 1.62.1 and the PlantUML render service stay as they were.

## What changed

- **Large hubs fold in the sidebar.** DocKitty 0.8.0 caps a hub at 50 pages by default. The changelog (nearly 200
  entries) and the decision records (over 80) each show one "N pages" entry, marked current on every page below the
  hub, and previous/next follow the hub's order. Their hub pages already list every entry, so every page's sidebar
  sheds close to 280 links. The cap is kept as is.
- **Pages print cleanly.** The site sets `print: true`: a printed page keeps its title, status and metadata and drops
  the header, sidebar and buttons, prints on white in dark mode, and prints the address of external links. There is
  no print button and no section PDF; a browser's own *Print* or *Save as PDF* is enough today.
- **Every diagram is checked.** The site build runs `dockitty-assert-diagrams` (since DocKitty 0.7.1, skipped by the
  last upgrade) over the built site: a diagram left as a code block, drawn in the browser or failed by PlantUML
  fails the build on any page, not only on the schema pages.
- **The MCP line tells the truth.** `llms.txt` and `api/index.json` say the `doc-kitty-mcp` server is not published
  yet and link the steps to build it from source.

## Not adopted

- `dockitty-plantuml-guard`: the build uses a pinned PlantUML service, and `dockitty-assert-diagrams` already fails on
  a `plantuml.com` URL.
- `dockitty-adr-index`: this repository fills its changelog and ADR indexes with `scripts/docs/generate_indexes.py`
  at build time ([ADR-0047](/adr/0047-generated-indexes-and-merge-queue/)), and `check_docs.py adr` already rejects a
  reused ADR number.
- The pack reader (`dockitty-read-pack`) reads the repository's fixture packs without a warning, but DocKitty has no
  pack pages yet, so the site has nothing to show with it.
- Status-dependent required fields: the docs rules live in `docs/_meta/doc-rules.yaml` and `check_docs.py`, not in a
  DocKitty charter.

Local setup and build commands are unchanged; see [Building the docsite](/guides/docsite/).
