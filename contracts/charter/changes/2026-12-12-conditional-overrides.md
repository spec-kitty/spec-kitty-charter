### Breaking

- Conditional overrides (I-1 spec §3.2, L22; mission i1-applicable-environments-01M9N4TN). An overrider that writes
  applicability conditions no longer hides its target at adoption: it is a conditional specialisation, and the read
  decides in its environment whether it replaces the target there. An overrider without conditions is a replacement
  and hides its target as before. Adoption still never reads the environment, so the in-force set does not depend on
  `env`.
  - **New reason:** `EffectiveArtifactReason` gains `conditionally_overridden`, the reason of an active artifact that
    an active overrider with conditions names (after `locked`, before `required` and `selected`). The reason names its
    overriders: every effective item schema that carries `reason` (`EffectiveArtifact`, `EffectiveArtifactRead`,
    `EffectiveContextArtifact`, `EffectiveGovernanceEntry`, `EffectiveAgentProfileRead`, `EffectiveSkillRead`,
    `EffectiveRoutingCatalogRead`, `EffectiveGlossaryContextRead`, `EffectiveGlossaryTermRead`) gains the optional
    `conditionallyOverriddenBy`, a list of `{kind, artifactId}` by level then URN (#439), present exactly with that
    reason. Such a target is no
    longer `overridden`, no longer listed in `SkippedReport.overridden`, and stays in force: a selection that was out
    of force under an overrider with conditions is now in force, and a floor item such an overrider overrides is no
    longer satisfied by it. On the write side, a stored deny entry of a floor item satisfied only by an overrider with
    conditions is now listed in `SkippedReport.denyNotApplied` (reason `required`) and the item stays in force, and a
    write that adds such a deny entry is refused `409 artifact_required`.
  - **Chains:** an overrider replaces its target by its own conditions, not by its final mark: in `T ← O ← P`, all
    conditional, `T` is `replacedBy` `O` wherever `O`'s own conditions hold, so the chain leaves only `P` applicable (a
    provisional resolution that conforms to the I-1 rulings; replacement versus conditional specialisation stays open
    for the Architect's relationship-semantics discussion, E8 R1). A replacement of an overrider takes over its edges
    with its own conditionality: in `T ← O ← R`, with `O` conditional and `R` a replacement, `R` hides `O` and `T` at
    adoption, as before L22.
  - **Marks:** `EffectiveApplicability` gains the optional `replacedBy` `{kind, artifactId}` (an applicable overrider
    replaces the item: outcome `inapplicable`) and `replacementUndetermined` `{kind, artifactId, open}` (an
    undetermined overrider: outcome `undetermined`, unless the item's own conditions make it inapplicable). `failed`
    and `open` still describe the item's own conditions. Reads mark more items: a conditionally overridden item is
    marked whenever an overrider decides its mark, even when it writes no condition, and appears in `inapplicable`
    when it is replaced.
  - **Tags:** rides the unreleased v5 domain of `2026-12-12-applicable-environments.md`; no tag moves again.
  - **Core's seam:** core regenerates its client; accepts `conditionally_overridden` wherever it reads a reason and
    treats it as in force, reading its overriders from `conditionallyOverriddenBy`; stops assuming an overrider hides its target, so it reads the target's `applicability`
    (`replacedBy`, `replacementUndetermined`) instead of the skipped report to learn whether it is replaced in the
    environment it asks in; and states the facets an overrider's `replacementUndetermined.open` names when it needs a
    determined answer (scenarios: `applicable-environments.feature`).
