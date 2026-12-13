### Breaking

- **A preset is additive by default; a replacing preset needs `activation:compose`; every applied entry says what the
  write did** (journey J3, ADR-0087 amendment of 2026-12-13). `PresetApplication` gains `replace` (boolean; absent
  means `false`). Without it, `applyActivationPreset` adds the preset's members to each `selected.<kind>` it lists and keeps
  every selection the activation holds; until now each listed kind became exactly the preset's members, which is what
  `replace: true` does now. In both modes a kind the preset does not list is untouched, `force` keeps its meaning and
  the packs never change. `replace: true` also needs the scope `activation:compose` beside `activation:modify`: a token
  without it is refused **403** `scope_missing` naming `activation:compose`, judged once the body is read and before
  anything is looked up (the operation's security requirement stays `activation:modify`). The items of
  `ActivationChange.applied` are the new schema `AppliedChange` (`kind`, `artifactId` and the required `change`,
  `added` or `removed`) in place of `ArtifactReference`, on every operation that answers an `ActivationChange` (the
  select, unselect, deactivate, reactivate and preset writes). New example `ActivationChange.preset-replaced`.
  What a consumer has to change: send `{"replace": true}` where it relied on a preset replacing a kind, with a token
  that holds `activation:compose`; read `applied[].change` to tell a removal from an addition. What core's seam must
  change when it integrates: its preset application sends `{}` for an additive preset (the new default) or
  `{"replace": true}` for the old replacing behavior, using a token with `activation:compose`; its model of
  `ActivationChange.applied` takes the `change` member (regenerate the client); and it reports the `removed` entries to
  the user instead of treating `applied` as additions.
- The contract scenarios follow. `activation-presets.feature`: the default keeps prior selections, `replace: true`
  replaces only the listed kinds and reports the dropped ids as removed, the packs never change, and a `replace` of the
  wrong type is a 422 at `/replace`. `scopes.feature`: a modify-only token applies a preset additively and is refused a
  replacing one with `403 scope_missing` naming `activation:compose`; the new suite token `curator`
  (`activation:read activation:compose activation:modify`) applies one, each entry with its change. New step
  `Then the field at "<pointer>" holds exactly the changes:` (lines `<change> <kind>:<artifactId>`).
