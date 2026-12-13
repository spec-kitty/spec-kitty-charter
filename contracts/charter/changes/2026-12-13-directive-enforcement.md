### Added

- A directive's enforcement on every effective read (I-1, D1; #752). `EffectiveArtifact`, `EffectiveArtifactRead`,
  `EffectiveContextArtifact` and `EffectiveGovernanceEntry` gain the optional `enforcement`: for a directive, how
  strictly it binds as its holder authored it (`required`, `lenient-adherence`, `advisory`), served on the list, the
  item, the action context and a profile's governance without `include`, so an inapplicable obligation stays visible
  as one (inapplicable is never exempt). It is absent for any other kind. `EffectiveAgentProfileRead`,
  `EffectiveSkillRead`, `EffectiveGlossaryContextRead` and `EffectiveGlossaryTermRead` declare it too, as copies of
  the item, and never serve it, since they read no directive. The `activationsAffected` notice of a registration
  still compares pack, level and policy only: a change of enforcement, like one of a body, names no activation. The service records it per directive when it assembles a pack, beside the applicability
  conditions, and reads no artifact to serve it; it is pack content, so the closure fingerprint and every tag already
  cover it (scenario: `applicable-environments.feature`, "an inapplicable obligation is served as one").
  - **Core's seam:** core regenerates its client and may read `enforcement` in place of following `artifact` to the
    pack-scoped directive.
