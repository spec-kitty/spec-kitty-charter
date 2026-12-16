### Added

- `getEffectiveConsultationContext`, `GET /activations/{activationId}/context` (ADR-0088, amended 2026-12-16): what an
  activation's governance says for the context an actor states, every dimension optional. It takes `missionType`,
  `action` (which needs `missionType`, else 400), `agentProfile`, the repeatable `consult=<kind>:<id>`, `env`,
  `include` (`considerations`, `body`, `not_listed`) and `depth`, and needs `activation:read`. The answer,
  `EffectiveConsultationContext`, lists the artifacts in force by the first part of the ownership rule that reaches
  them (`appliesThrough` `action`, `mission_type`, `profile` or `project`) as `EffectiveContextArtifact` items; with a
  mission type in force and an action and no profile, exactly the items of `getEffectiveActionContext`. It counts
  what is in force and not listed in `notListed` (`NotListedSummary`; the items, each an `ArtifactStanding`, with
  `include=not_listed`), names in `unadoptedRequirements` (`UnadoptedRequirement`) what a listed artifact requires and
  the activation does not adopt, answers each asked artifact's standing in `consulted` (`ArtifactStanding`), echoes the
  stated `missionType` and `action`, answers the stated profile's state in `agentProfile` (`ConsultedAgentProfile`),
  and names a stated mission type out of force in `skipped.missionTypeNotInForce`. An unknown mission type, action or
  profile is `404 mission_type_not_found`, `action_not_found` or `artifact_not_found`, judged before any 304.
  - The consultation links `not-listed` (the same request with `include=not_listed`), a new relation.
  - `Activation._links` gains `consultation`, the read as a template (`…/context{?missionType,action,agentProfile,consult*,env*,include*,depth}`), on the
    effective-read tag domain `v5`, which no release has served.
  - New scenarios: `scenarios/consultation-context.feature` and `scenarios/consultation-context-built-in.feature`
    (over the built-in example pack), and the operation's rows in
    `scenarios/every-operation.feature` and `scenarios/unexpected-failure.feature`, and its entry in
    `scenarios/switch-gate.yaml` (`ready`). `scenarios/activation-links.feature` describes the new `consultation`
    link.
  - An enhancer in force that the answer reports in `enhancements` and does not list, asked by name with `consult`,
    answers `in_force_elsewhere` with `scopedBy` when an action or mission type the consultation did not walk scopes it
    (it answered `in_force` with no `scopedBy`); `ArtifactStanding` says so, and
    `scenarios/consultation-context.feature` gains the scenario.
