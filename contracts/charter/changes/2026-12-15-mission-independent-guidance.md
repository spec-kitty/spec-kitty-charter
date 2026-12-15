### Breaking

- Mission-independent consultation (Operation Open Door, ADR-0088). An actor consults an activation for any stated
  context, with no mission required.
  - **New read:** `GET /activations/{activationId}/guidance` (`getEffectiveGuidance`, scope `activation:read`) takes
    `missionType`, `action` (which needs `missionType`, else 400), `profile`, the repeatable `consult=<kind>:<id>`,
    `env`, `include` and `depth`, all optional, and answers `EffectiveGuidance`: the ownership rule of the action
    context with each part run only for a stated dimension, a `profile` part (the profile and its in-force ancestors,
    and what their governance walk reaches), and the `project` part always. Beside the listing it reports
    `scopedElsewhere` (in-force directives, tactics and paradigms scoped only to unstated actions or mission types, with
    their owners), `notInForce` (a stated mission type or profile held out of force), `unadoptedRequirements` (what a
    listed artifact requires that the activation holds and does not put in force) and `consulted` (each asked
    artifact's standing: `listed`, `suggested`, `scoped_elsewhere`, `in_force_unreached`, `not_in_force`, `not_held`).
    Unknown names are 404 `mission_type_not_found`, `action_not_found` or `artifact_not_found`; the answer carries an
    `ETag` and answers 304, judging the names before the tag. New schemas: `EffectiveGuidance`, `GuidanceStatement`,
    `GuidanceScopedElsewhere`, `GuidanceUnadoptedRequirement`, `GuidanceConsultation`; new parameters `GuidanceMissionTypeQuery`, `GuidanceActionQuery`, `GuidanceProfileQuery`,
    `ConsultQuery`.
  - **`appliesThrough` gains `profile`:** `EffectiveContextArtifact.appliesThrough` is `action`, `mission_type`,
    `profile` or `project`. The action context never answers `profile`; a client with a closed enum regenerates.
  - **The activation links it:** `Activation._links` gains the templated `guidance`
    (`…/guidance{?missionType,action,profile,depth}`), and the relation table gains `guidance`.
  - **Scenarios:** `effective-guidance.feature`; `activation-links.feature` follows the new link.
  - **Core's seam:** nothing to change until core consumes the read; a consumer regenerates its client for the new
    enum value and may consult without a mission.
