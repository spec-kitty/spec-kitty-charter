### Added

- `getPackArtifact` (the templated pack item read), the effective item reads and the references reads carry an
  optional `node` (`ArtifactNode`): the `provenance` and `tags` that a pack's graph shard declares for an artifact's
  node (ADR-0045 decision 3). It is absent when the node declares neither.
  - **Pack item read:** `getPackArtifact` serves its pack's node, for the kinds it answers. The literal reads of a
    kind (`getPackSkill`, `getPackGlossary`, `getPackAgentProfile` and the others) and the write answers do not serve
    it.
  - **Effective item reads:** `getEffectiveArtifact`, `getEffectiveAgentProfile`, `getEffectiveSkill` and the
    effective glossary reads serve the winning pack's node. A glossary term is no graph node: `getEffectiveGlossaryTerm`
    serves the node of the term's context.
  - **References reads:** `listArtifactReferences` and `listEffectiveArtifactReferences` serve the node of the holding
    pack, the one `holdingPack` names.
  - **List reads:** no list item carries a `node`. The one place a list serves it is the inline `body` an effective
    read serves with `include=body` (`2026-12-13-include-body.md`): that body is what `getPackArtifact` answers, so it
    carries the node the holding pack declares for the item, read with the item in the same verified read.
  - **Which declaration:** the first declaration of the artifact's URN in the pack's root graph shards, by file name,
    is the only one that counts, also when it declares neither field. A blank provenance or tag counts as none.
  - **An unreadable graph document:** `getPackArtifact` judges only the artifact it names (operator ruling,
    2026-11-04), so a graph document of the pack that cannot be read does not refuse it; it then serves no `node`,
    whatever the shards that can be read declare, because the document that cannot be read may hold the first
    declaration. The `node` is served only when every graph document of the pack reads; otherwise the read says why
    it serves none, in a `node_attribution_indeterminate` diagnostic (`2026-12-13-node-attribution-indeterminate.md`).
    The references reads and the effective reads refuse such a pack with `pack_unreadable`, as before.

  A client can attribute an artifact, for example a statement to the interview it came from, without reading the
  pack's files. No existing member changes.

The effective item reads' bodies now differ for the same inputs, so they ride the effective-read tag domain v5
(unreleased, shared with the changes listed in `2026-12-12-applicable-environments.md`); the release hold stands, so
no tag of v5 names two bodies.
