### Breaking

- **The compose guarantee: modification adds, and undoing an established choice needs `activation:compose`** (B2-3,
  ADR-0087 amendment of 2026-12-13, approved by the Architect). `unselectActivationArtifact`,
  `deactivateActivationArtifact` and `reactivateActivationArtifact` now declare `activation:compose` in place of
  `activation:modify`: a token without it is refused **403** `scope_missing` naming `activation:compose` by the guard,
  before the 428, the 404 and the 412. `selectActivationArtifact` and `applyActivationPreset` keep `activation:modify`,
  but a token that does not also hold `activation:compose` is judged by the write's effect: a write that would clear an
  exclusion (a select of a denied artifact, `includeDeactivated`, a preset's `force`), leave an artifact in force before
  it overridden, under conditions too (L22), or out of force (an `overrides` edge from what it adds or a cascade
  reaches), put an artifact in force
  in a tension that nothing in force reconciles with one in force before it (a conditional one included), or put in
  force an agent profile that can take a role an established agent profile can take (primary or alt-role, whatever
  the conditions of either, so sound for every reader's environment), or deepen the in-force `specializes_from`
  chain of an established agent profile that shares a role with another established one (depth ranks before
  `routing-priority`), is refused **403**
  `scope_missing` naming `activation:compose`, with a detail of its own (this write needs the scope) naming each such
  choice, and nothing is stored. A write that only adds, a no-op
  and the drop of a stale id or an unheld pin stay allowed. The scope matrix is six operations under
  `activation:compose` and two under `activation:modify`. The descriptions of `charterToken`, of the three operations,
  of `selectActivationArtifact`, of `applyActivationPreset` and of the `Forbidden` response say so.
  What a consumer has to change: a client that unselects, excludes or re-activates holds `activation:compose`; a
  client that holds `activation:modify` alone reads a 403 `scope_missing` on a select or a preset as "this would undo or
  undermine an established choice" and asks a holder of `activation:compose` to make it. What core's seam must change
  when it integrates: the token it asks a deployer for, when it unselects or excludes, holds `activation:compose` beside
  `activation:modify`.
- The contract scenarios follow. `scopes.feature`: a modifier is refused each direct route before any lookup, and a
  curator takes it; a modifier's select that brings an overrider of an established choice, an overrider with
  conditions of it, one that conflicts with it,
  an additive preset whose member overrides it, a cascade that reaches an overrider, a select of a profile that takes
  over an established profile's role (by routing-priority, as a specialization where its conditions hold, through a `none_of` condition, where a facet
  states several values, or with conditions on many facets), a select of an ancestor that deepens an established
  profile sharing a role, a
  select that clears an exclusion, a cascade with `includeDeactivated` and a preset with `force` that clear one are
  each refused naming `activation:compose`, and a curator's is applied; a modifier's additive select that drops an
  unheld pin stays allowed, and so is a select of a profile for a role no established profile fills; a composer
  excludes but cannot select. `every-operation.feature` asks a modifier for `activation:compose` on the three direct
  routes.
