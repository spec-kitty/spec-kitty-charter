---
title: "Pack schema: Facets"
description: "The Facets pack schema: the dimensions of the environment a pack declares or extends, with their values, for authors of pack files."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Architecture
kind: Schematic
schematic_path: schemas/facets.schema.json
audience:
  - profile: pack-author
    guidance_text: Read this when your pack declares a facet, or extends another pack's facet with values.
---

# Pack schema: Facets

This page describes the optional `facets.yaml` at a pack's root (I-1, applicable environments). A facet is a dimension
of the environment, such as `language` or `activity`, with its declared values; an artifact's `applicability`
conditions name a facet of its own pack or of a pack in its `depends_on` closure, and an activation states the facts of
its environment against the same facets. A pack may also extend another pack's facet with values, writing the facet as
`<pack>::<id>`. Read it when your pack declares or extends a facet; the diagram, the property list and the link to the
schema file are generated from the schema itself.
