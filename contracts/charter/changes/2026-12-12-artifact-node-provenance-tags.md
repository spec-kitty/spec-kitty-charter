### Added

- The item reads, in a pack and under an activation, and the references reads carry an optional `node`
  (`ArtifactNode`): the `provenance` and `tags` that a pack's graph shard declares for an artifact's node (ADR-0045
  decision 3). It is absent when the node declares neither.
  - **Item reads:** `getPackArtifact` serves its pack's node. `getEffectiveArtifact`, `getEffectiveAgentProfile` and
    the effective skill and glossary reads serve the winning pack's node.
  - **References reads:** `listArtifactReferences` and `listEffectiveArtifactReferences` serve the node of the holding
    pack, the one `holdingPack` names.

  A client can attribute an artifact, for example a statement to the interview it came from, without reading the
  pack's files. No existing member changes.
