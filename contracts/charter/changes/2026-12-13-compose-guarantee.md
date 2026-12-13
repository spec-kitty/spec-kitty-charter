### Breaking

- **The compose guarantee: modification adds, and undoing an established choice needs `activation:compose`** (B2-3,
  ADR-0087 amendment of 2026-12-13, approved by the Architect). `unselectActivationArtifact`,
  `deactivateActivationArtifact` and `reactivateActivationArtifact` now declare `activation:compose` in place of
  `activation:modify`: a token without it is refused **403** `scope_missing` naming `activation:compose` by the guard,
  before the 428, the 404 and the 412. `selectActivationArtifact` and `applyActivationPreset` keep `activation:modify`,
  but a token that does not also hold `activation:compose` is judged by the write's effect: a write that would clear an
  exclusion (a select of a denied artifact, `includeDeactivated`, a preset's `force`), leave an artifact in force before
  it overridden or out of force (an `overrides` edge from what it adds), or put an artifact in force in a tension that
  nothing in force reconciles with one in force before it, is refused **403** `scope_missing` naming
  `activation:compose`, with a detail naming each such choice, and nothing is stored. A write that only adds, a no-op
  and the drop of a stale id or an unheld pin stay allowed. The scope matrix is six operations under
  `activation:compose` and two under `activation:modify`. The descriptions of `charterToken`, of the three operations,
  of `selectActivationArtifact`, of `applyActivationPreset` and of the `Forbidden` response say so.
  What a consumer has to change: a client that unselects, excludes or re-activates holds `activation:compose`; a
  client that holds `activation:modify` alone reads a 403 `scope_missing` on a select or a preset as "this would undo or
  undermine an established choice" and asks a holder of `activation:compose` to make it. What core's seam must change
  when it integrates: the token it asks a deployer for, when it unselects or excludes, holds `activation:compose` beside
  `activation:modify`.
- The contract scenarios follow. `scopes.feature`: a modifier is refused each direct route before any lookup, and a
  curator takes it; a modifier's select that brings an overrider of an established choice, one that conflicts with it,
  an additive preset that substitutes its overriding revision, and a select that clears an exclusion are each refused
  naming `activation:compose`, and a curator's is applied; a modifier's additive select that drops an unheld pin stays
  allowed; a composer excludes but cannot select. `every-operation.feature` asks a modifier for `activation:compose` on
  the three direct routes.
