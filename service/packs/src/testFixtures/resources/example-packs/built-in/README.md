# Built-in Charter Pack

The **built-in** pack ships with Spec Kitty itself: the baseline directives,
tactics, styleguides, toolguides, paradigms, procedures, agent profiles, and
mission types every project starts with before any org or project
layer is applied.

It has no `parent_pack` (it is the root of every lineage chain).

## Authored and generated files

This file, and its sibling `pack.yaml`, are **authored** — hand-edited data
that is never regenerated. The pack's constituent inventory, content hashes,
and self-integrity hash live in the **generated** `pack-manifest.yaml` next
to this file; that file is machine-written only and must never be hand-edited
(see `tests/architectural/test_pack_manifest_no_author_edit.py`).

## Provenance

Authored in this repository as the charter's own example pack (ADR-0070). It is a fixture of the
whole-pack round trip, not a copy of the pack that ships with Spec Kitty.

## Facets

`facets.yaml` declares the facets `language` and `activity` on this pack, and `org-base` extends them. The qualifier
`built-in::` in the examples (`built-in::language`) is example-only: real content qualifies a facet by the pack that
declares it, as the open packs do with `foundation::language`. A bare statement such as `env=language:java` works
against either.
