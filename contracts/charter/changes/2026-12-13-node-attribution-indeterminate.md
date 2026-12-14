### Added

- `getPackArtifact` tells a node it cannot know from one that declares nothing (operator ruling of 2026-12-13). When a
  graph document of the pack cannot be read, the read still answers `200` with no `node` (operator ruling of
  2026-11-04), and now also carries `diagnostics` (an optional member of `Artifact`, an array of `Diagnostic`, never
  sent empty) holding one `node_attribution_indeterminate`, a new `DiagnosticCode` value, whose `detail` names the
  documents that cannot be read by pack-relative path. Without `diagnostics`, an absent `node` means the node declares
  neither field or is not declared. No other read carries the member: the effective reads, their inline `body`
  included, and the references reads refuse such a pack with `pack_unreadable`, as before. The scenarios of
  `artifact-node.feature` assert both cases. Core's seam: the `DiagnosticCode` enum gains
  `node_attribution_indeterminate` and `Artifact` gains the optional `diagnostics`, so a generated client regenerates.
