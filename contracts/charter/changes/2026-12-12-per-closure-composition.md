### Breaking

- Identifier collision is an incompatibility of composition, judged per closure (#704, ruling C-1 direction (b),
  B3-1 to B3-5). Two packs that cannot compose together but share no closure are both served; only a closure that
  holds both is refused. What a consumer has to change:
  - `ActivationConfig.packs` is required on `createActivation` and `replaceActivation` (B3-4). A body without it is
    `422 activation_invalid` with a violation at `/packs`; "absent means every configured pack" is gone, and a stored
    activation file without `packs` is a corrupt store. Send the activation's root packs explicitly: their
    `depends_on` and `parent_pack` closure still resolves deterministically, and registering another pack never
    changes what the activation builds on. Operators must add `packs` to any stored activation file that lacks it:
    until #738 lands, such a file also makes `deletePack` fail closed with `500`, since the removal cannot read the
    activation to judge whether it names the pack.
  - `createActivation` and `replaceActivation` answer `pack_sibling_conflict` with `422` whenever the packs they name
    do not compose together (B3-5), a replace that keeps the stored packs included. This supersedes #722's `500` for
    that case: the `x-refusal` entry of `pack_sibling_conflict` declares `422` on both operations with no `otherwise`.
    The other composition codes keep #722's condition (`422` when the write proposes the packs, `500` otherwise). The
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
  - `deletePack` no longer declares `422`, and no `x-refusal` entry lists it: its dependents
    (`RemovalDependents`, `409 pack_has_dependents`) are what guard the removal. With explicit roots, a closure that
    holds the pack is rooted at it or at a pack that reaches it over `depends_on` or `parent_pack`, and each is a
    dependent, so a removal with no dependent leaves no closure to compose without it. The dry run's `PackImpact`
    is refused with `409` only. `deletePack` is ready in `scenarios/switch-gate.yaml`.
