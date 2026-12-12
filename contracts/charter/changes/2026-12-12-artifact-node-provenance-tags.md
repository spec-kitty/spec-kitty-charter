### Added

- The item reads, in a pack and under an activation, and the references reads carry an optional `node`
  (`ArtifactNode`): the `provenance` and `tags` that the graph shard of the pack holding the artifact (under an
  activation, the winning pack) declares for its node (ADR-0045 decision 3). It is absent when the node declares
  neither.
  - **Item reads:** `getPackArtifact`, `getEffectiveArtifact`, and the effective skill and glossary reads, which
    copy `EffectiveArtifactRead`.
  - **References reads:** `listArtifactReferences` and `listEffectiveArtifactReferences`.

  A client can attribute an artifact, for example a statement to the interview it came from, without reading the
  pack's files. No shape changes.
