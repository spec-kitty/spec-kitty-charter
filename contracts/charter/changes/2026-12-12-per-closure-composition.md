### Breaking

- Identifier collision is an incompatibility of composition, judged per closure (#704, ruling C-1 direction (b),
  B3-1 to B3-5). Two packs that cannot compose together but share no closure are both served; only a closure that
  holds both is refused. What a consumer has to change:
  - `ActivationConfig.packs` is required on `createActivation` and `replaceActivation` (B3-4). A body without it is
    `422 activation_invalid` with a violation at `/packs`; "absent means every configured pack" is gone, and a stored
    activation file without `packs` is a corrupt store. Send the activation's root packs explicitly: their
    `depends_on` and `parent_pack` closure still resolves deterministically, and registering another pack never
    changes what the activation builds on.
  - `createActivation` and `replaceActivation` answer `pack_sibling_conflict` with `422` when the packs they name do
    not compose together (B3-5), under the condition the `x-refusal` operations map already states for them (#722):
    every create names its packs, so it always proposes them; a replace that keeps the stored packs keeps `500`. The
    other activation writes and every read keep `500`.
  - `getOffering` judges each configured pack over its own closure (B3-3). `Offering.packs` lists the packs whose
    closure composes, and the new required member `Offering.refusedClosures` (`OfferingRefusedClosure`: `root`,
    `code`, `detail`, `packs`, `violations`) lists each pack whose closure does not, with the refusal a read of that
    closure answers. A composition fault no longer answers `500` on the offering: it answers `200` and is reported
    there. What cannot be read (`pack_unreadable`) and `stale_input` still refuse the whole answer.
  - `listArtifactReferences` resolves over the pack's own `depends_on` and `parent_pack` closure, not the compose of
    every configured pack (B3-2, replacing the operator ruling of 2026-11-03). A pack outside that closure never
    refuses it.
  - `putPackRelationship` judges its `to` over the pack's own `depends_on` and `parent_pack` closure, not the compose
    of every configured pack (B3-1). A pack outside that closure never refuses the write: two unrelated packs that
    define one id no longer answer `422 pack_sibling_conflict` to it, and a bare `to` only such a pack holds is
    external. A closure of the pack that does not compose still refuses the write with its composition code.
  - `deletePack` moves from ready to held in `scenarios/switch-gate.yaml` for its declared `422`: with explicit roots,
    every closure that holds the pack names it or a dependent, so the removal answers `409 pack_has_dependents` first,
    and no activation that lists no packs remains to reach the strict compose.
