---
audience: project
maintainers:
- '@spec-kitty/core'
---
# Book-facets example pack

The facet pack of the book-project example (I-1 specification §5): it declares the facets `activity`, `medium` and
`language`, which the `book-project` example pack conditions its guidance on. It holds no guidance of its own, and its
`drg/fragment.yaml` declares no nodes or edges.

## Provenance

`facets.yaml` is a **labelled copy** of Open-Packs' `packs/foundation/facets.yaml`:

| Source | Commit |
| --- | --- |
| spec-kitty-open-packs pull request #394, head | `95ea90cf` |
| The Architect's ruling on conditions, the commit the head carries | `a0b47b0c` |

The copy is verbatim apart from its header. It is not authoritative and is not kept in sync: the Open-Packs file is.
Example packs cannot depend on Open-Packs (ADR-0070), so the example carries a copy under a pack name of its own, so
that it never stands in for the real `foundation` pack.
