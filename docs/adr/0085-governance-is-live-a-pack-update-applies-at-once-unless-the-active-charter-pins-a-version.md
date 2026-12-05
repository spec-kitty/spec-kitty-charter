---
title: "ADR-0085: Governance is live: a pack update applies at once, unless the active charter pins a version"
description: "Accepted. Supersedes in part ADR-0033 d7 as the default stance: an unpinned active charter follows a pack update at once; a deliberate pin stays the operator's choice."
doc_status: active
updated: 2026-12-05T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-05'
type: ADR
kind: ADR
related:
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0034-local-and-hosted-deployment-options
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0081-pack-uninstall-and-the-version-order
  - adr/0009-contract-1-0-reservations-and-additive-contract-sets
  - plans/first-light
  - plans/engineering-notes/activation-authority-reconciliation-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read this to accept, amend or reject live governance as the default, the pin as an operator choice, and the gaps and questions it names.
  - profile: charter-service-contributor
    guidance_text: Read this before you build version retention, an outdated notice, or anything that treats governanceFingerprint as reproducibility.
  - profile: pack-author
    guidance_text: Read this for what a new version of your pack does to the projects that build on it.
---

<!-- cspell:ignore Wayfinder -->

# ADR-0085: Governance is live: a pack update applies at once, unless the active charter pins a version

## Status

**Accepted**, 2026-12-05. Decider: Stijn Dejongh (operator). Proposed on 2026-12-01; on acceptance it supersedes in part ADR-0033 decision 7, and ADR-0033 records the supersession. Its
direction applied from 2026-12-01 (Architect's interview of 2026-12-01, answer 7: "It applies now").

Sources, in Wayfinder, branch `claude/wayfinder-strategic-direction`:

- the Architect's direction of 2026-12-01, section 3, in
  [`docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md`](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md);
- the interview of the same day, answer 5, in
  [`docs/context/architect-interview-2026-12-01.md`](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-interview-2026-12-01.md).

Interview answer 5 was given to the question "A pack update takes effect at once for every project using it. Is that
acceptable for first use?" The Architect chose "Intended: governance is live", with "Live updates are the design, not a
limit; work in flight sees the change."

The operator also ruled on Q1 on 2026-12-01, through the dispatcher. That ruling is recorded in the
[activation authority reconciliation](/plans/engineering-notes/activation-authority-reconciliation-2026-12-01/), which also
holds the classification (rows A7 to A12, A14, A15, D2, E2 and F5 to F8). The ruling, verbatim: "DEFAULT ONLY. A
deliberate pin (PackPin.version) survives as an operator choice. Only the opt-in-by-default upgrade stance (ADR-0033 d7)
contradicts live governance."

**On acceptance, this record supersedes in part [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/):**

- **Decision 7**, "**Upgrades are opt-in per project.**", as the default for an active charter that names a pack
  without a version.
- **Alternatives considered**: "Upgrades apply automatically", which ADR-0033 did not choose. It becomes the default
  (decision 1).
- **Consequences**, for an active charter that names a pack without a version:
  - Positive: "The project owns its choices, and a change it did not make cannot appear in it."
  - Negative: "Projects that never update stay on old pack versions; the notice is the only push."

Everything else in decisions 7 and 8 stands (decision 3).

## Context

ADR-0033 decision 7 made upgrades opt-in per project. It did not choose "Upgrades apply automatically", on the grounds
that "a project would get new required or locked items without acknowledging them". The service was built otherwise:

- It holds one version of each pack, and a replace moves it forward
  ([ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/) decision 2).
- A registration reports the activations it changes (`notices.activationsAffected`).
- A pin to a version no longer held is reported by reads (`pinNotHeld`), and dropped into `droppedPins` by any write
  other than a create ([ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/), rule B1).

[First Light](/plans/first-light/) recorded the live update as a known limitation.

The Architect's direction of 2026-12-01, section 3, verbatim, with elisions marked:

> Live governance remains the intended direction.
>
> Historical reproducibility and live governance are complementary capabilities, not mutually exclusive alternatives.
>
> [...]
>
> We should be able to reconstruct the relevant governance that applied to historical work without requiring that
> governance remain frozen throughout an undertaking.
>
> A fingerprint alone does not provide reproducibility unless the referenced information remains retrievable.
>
> [...]
>
> The question of whether and under what circumstances a running Mission's definition can change remains open.
> Changing applicable governance is not necessarily equivalent to changing the lifecycle of an undertaking already in
> progress.
>
> Do not prematurely select mechanisms for historical reconstruction.

Opt-in as the default decides the opposite of live governance, so it is a genuine contradiction and is superseded
explicitly here. A deliberate pin is not opt-in by default. It is an operator's choice, and the Q1 ruling keeps it.

## Decision

1. **By default, a pack update applies at once.**
   - Decision 1 applies to an active charter whose closure holds the pack and which names the pack without a version.
   - When the service registers a new version of that pack, the active charter is governed by the new version from the
     next answer. No acknowledgement by the project is needed.
   - Work in flight sees the governance that applies now (interview answer 5).
2. **A deliberate pin is the operator's choice, and it survives** (operator ruling on Q1, 2026-12-01).
   - An active charter that names a pack with a `version` stays on that version until its pin is changed.
   - Changing the pin moves it. That is the part of decision 7 that stands: "A project moves when it re-registers or
     updates its active charter, and that update is the acknowledgement."
   - **The service as built does not yet honor this.** It holds one version of each pack, so a forward replace leaves
     the pin unheld. Reads then report the pin in `pinNotHeld`, and the next write other than a create drops it into
     `droppedPins`.
   - Closing that gap needs the pinned version to stay available. ADR-0033 decision 7's "The service holds several
     versions of a pack side by side" is the accepted statement of that intent, and it stands.
   - How the pinned version is kept is left to a later record.
3. **What stands from ADR-0033 decisions 7 and 8.**
   - "An upgrade never writes a project's active charter." Both a live update and a pinned charter leave the stored
     selection unchanged.
   - Newly required or locked items apply. Items that no longer exist are reported as skipped and never dropped
     silently. Deactivations persist.
   - Decision 8 stands, for the pinned case: "A project on an outdated pack version gets a notice with every activation
     answer that a newer version is available." It is not built. `pinNotHeld` is the nearest built signal.
4. **An update is communicated, not gated.**
   - A registration reports the activations it changes (`notices.activationsAffected`).
   - An effective read's `ETag` and `governanceFingerprint` change with a pack of the closure.
   - Reads report pins no longer held (`pinNotHeld`).
   - These are signals of a change. They are not a gate.
   - A pin, which is decision 2, is how a project holds a version. How the operator responds to a change is the
     operator's call, and this record does not list the responses.
5. **Provenance is intended; no reconstruction mechanism is chosen.**
   - "We should be able to reconstruct the relevant governance that applied to historical work" is a stated goal.
     Only the mechanism is open.
   - `governanceFingerprint` stays what the contract says: "With revision, it ties the answer to both the document and
     the packs of its closure."
   - [ADR-0009](/adr/0009-contract-1-0-reservations-and-additive-contract-sets/) lets runtime events cite it. A
     citation is provenance evidence, not reproducibility.
   - The version history of [ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) decision 9 maps a
     version to a revision digest. ADR-0081 decision 9 keeps it "for label reuse only". The content a replaced version
     had is therefore not retrievable from it.
   - So today a cited fingerprint cannot be resolved back to the guidance it named. That is a gap against the stated
     goal. This record names the gap and selects nothing to close it.
6. **Running Mission definitions stay open.**
   - ADR-0033 decision 4 (one active charter, no per-Mission charter) stands for governance.
   - It does not decide whether a running Mission's definition can change. That stays open (Wayfinder D-07).
7. **Representation is unchanged.** No contract operation or schema changes. On acceptance, the landing pull request
   also changes these:
   - `journey-09-upgrade-packs.feature`: its opening description ("The project opts in by updating its active
     charter") is reworded to live by default and pinned by choice. Its two `@WIP` scenarios are the pinned case and
     are consistent with decision 2. They stay `@WIP` until decision 2's gap is closed.
   - The descriptions in `contracts/offering/schemas/ActivationConfig.schema.json` (canonical) and
     `contracts/charter/schemas/PackPin.yaml`, which cite ADR-0033 D6 and D7, add this record.
   - The docs and glossary listed in the reconciliation, section 3, are updated.
   - First Light's "limitation" wording for R5 point 1 is reworded.
   - A dated note pointing here is added to ADR-0033's decision status, naming decision 7 and every passage listed
     under Status above.

## Consequences

### Positive

- The records describe the default the service already has and the direction intends. First Light's behavior stops
  being a defect that someone owes a fix for.
- A team gets one shared answer that moves with its packs (ADR-0034's "one set of pack versions").
- An operator who needs to hold a version can still pin it.

### Negative

- An unpinned project can get new required or locked items without acknowledging them. That was ADR-0033's reason
  against this choice. The change is communicated (decision 4), and the operator can pin or respond.
- Pins do not yet survive a forward replace (decision 2). Until they do, a pin protects less than the ruling intends.
- Until a provenance mechanism exists, what applied to earlier work can be cited but not reconstructed (decision 5).

### Risks

- A careless pack release changes every unpinned project at once. Mitigation: pack registration is validated
  (pack-doctor), and `activationsAffected` names who is reached.
- A pin is relied on before it is honored. Mitigation: decision 2 states the gap, and reads report `pinNotHeld`.

## Alternatives considered

### Keep ADR-0033 decision 7, upgrades opt-in by default

This was not chosen. It contradicts the direction.

### Remove `PackPin.version`

This was not chosen. The operator ruled that a deliberate pin survives.

### Make the fingerprint, or a version-history snapshot, the reproducibility mechanism

This was not chosen. The direction says not to select a mechanism for historical reconstruction yet.

## References

- Wayfinder `docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md`, section 3, and
  `docs/context/architect-interview-2026-12-01.md`, answers 5 and 7
- Wayfinder `docs/architecture/charter.md` ("Live governance and historical provenance"), and
  `docs/plans/open-decisions.md` D-07
- [Activation authority reconciliation, 2026-12-01](/plans/engineering-notes/activation-authority-reconciliation-2026-12-01/)
- [First Light](/plans/first-light/), "Known limitations (R5)"
- [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/), [ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/),
  [ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/), [ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/)
