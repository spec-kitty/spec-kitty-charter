### Breaking

- A wrapper skill's `expandsTo` (`SkillExpansion`) is a structured description of an invocation (#807; the
  Architect's answers S2 and S3 of 2026-12-19, recorded in Wayfinder; mission
  skill-kind-reconciliation-01MA6EVB). `target` (a `builtin:<name>` or `cli:spec-kitty <args>` string) and
  `args` are removed. `expandsTo` now holds exactly one of `consumerCommand`, a command of the instrument that
  consumes the skill, with an optional `instrument` naming that instrument, or `program`, any program; and
  `arguments`, a list of opaque items, left out when the file writes none. Charter describes the invocation and does
  not execute it; it states no placeholder syntax and keeps no list of instruments, commands or programs. A consumer
  reads `consumerCommand` (and `instrument`) or `program`, with `arguments`, in place of `target` and `args`. The
  scenarios in `skills.feature` and `artifacts.feature` and the example `Artifact.skill-wrapper.yaml` carry the new
  shape.
