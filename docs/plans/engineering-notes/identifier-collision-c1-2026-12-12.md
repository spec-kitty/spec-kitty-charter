---
okf_version: "0.2"
title: "Identifier collision (#704): identity guarantee or composition incompatibility, 2026-12-12"
description: "Ruling C-1: the collision of #704 is an incompatibility of composition, not a breach of a global identity guarantee; the fix belongs in the reads that over-compose."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0048-pack-composition-and-the-named-packs-split
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - architecture/logical-model
  - plans/open-questions
  - plans/engineering-notes/charter-release-readiness-2026-12-12
audience:
  - profile: governance-lead
    guidance_text: Read the answer and "Decisions referred" for what needs a ruling before #704 is fixed.
  - profile: charter-service-contributor
    guidance_text: Read "Evidence" and "Where the fix belongs" before you change registration or the composed reads.
---

<!-- cspell:ignore Enlightened -->

# Identifier collision (#704): identity guarantee or composition incompatibility

**Status: an assessment for ruling C-1, not a decision.** The Architect, 2026-12-12 (release-runway rulings, C-1):
"Establish whether #704 concerns a violation of global identity guarantees or an incompatibility arising during
composition. Choose the correction accordingly. Do not prohibit the coexistence of independently valid offerings
merely because particular combinations would be invalid."

## Answer

**#704 is an incompatibility of composition, not a breach of a global identity guarantee.**

- **The records scope artifact identity to a compose, not to the service** [documented]:
  - [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/) decision 10: "URNs stay global and unqualified.
    Which pack holds an artifact is provenance, not identity, and **an id must be unique across every pack in a
    compose**."
  - Decision 9: two sibling packs that change the same artifact "**within one `depends_on` closure**" are refused.
  - The [logical model](/architecture/logical-model/), "Identity": "A pack id and a pack name are unique across a
    compose without exception. An artifact id is unique within a level, except where an `overrides` edge settles it."
    Only pack ids and pack names carry a guarantee without exception.
- **The two packs of #704 share no closure.** `v1` and `v3` declare no `depends_on` on each other, and neither is in
  the other's closure. Each is valid on its own. Their ids collide only in a compose that holds both.

**So the correction is not to refuse the registration.** Refusing `v3` because `v1` is configured would prohibit the
coexistence of two independently valid offerings. That is exactly what the ruling excludes, so option (a) of #704 is
rejected. The defect is in the surfaces that compose *every configured pack* as if the configuration were one compose
(option (b)).

## Evidence

The evidence comes from `main` `914d0e6` (`:deployable:bootJar`, sha256 `42c11744…`), using #704's script extended with
`--closures`. Three org packs are registered: `u`, which is unrelated, and `v1` and `v3`, which both define
`directive:C1` and `C2`. None declares `depends_on`. No activation is stored [observed]:

| Request | Answer | Reading |
| --- | --- | --- |
| Register `u`, `v1`, `v3` | All succeeded | Each pack is valid; nothing joins `v1` and `v3` |
| Activation naming `u` only; read its artifacts | 201, then 200 | A valid closure serves |
| Activation naming `v1` only; read its artifacts | 201, then 200 | A valid closure serves, though `v3` collides with it |
| Activation naming `v1` and `v3` | **500** `pack_sibling_conflict` | Correctly refused: this combination is invalid. See the status note below |
| Activation naming no packs | **500** `pack_sibling_conflict` | It closes over every configured pack (the default when nothing is named), so it holds both |
| `GET /offering` | **500** `pack_sibling_conflict` | It composes every configured pack whole (the contract says so) |
| `GET /packs/u/artifacts/directive/U1/references` | **500** `pack_sibling_conflict` | The pack-scoped references read resolves "the compose of the configured packs" (operator ruling of 2026-11-03), so an unrelated pack's read fails |

With an activation that names no packs stored *first*, the registration of `v3` is refused (422) instead. The
registration impact check judges the closure of every stored activation that would hold the pack, and that activation
would hold both packs (#704).

## Where the fix belongs

The composition rules are right. They refuse a combination that is invalid. What is wrong is that three surfaces treat
"every configured pack" as one compose:

1. **The pack-scoped references read** (`listArtifactReferences`). It should resolve over the pack's own closure: the
   pack and what it `depends_on`, which is what its qualified references may name (ADR-0053 decision 7). An unrelated
   collision cannot then reach it. [recommendation]
2. **The offering** (`getOffering`). It should list every configured pack and refuse only what cannot be composed. For
   example, it composes each root's closure and reports a closure that fails, without refusing the others. This is
   the failure isolation of [open question 36](/plans/open-questions/), and the two are best decided together.
   [recommendation]
3. **The default closure of an activation that names no packs** ("every configured pack"). With two incompatible
   packs configured, that default cannot compose, by definition. The choice is to keep it and refuse clearly, or to
   redefine "nothing named". It belongs with the Architect's open question on the "nothing selected" default (triage
   T9). [interpretation]

**What stays as it is** [recommendation]:

- **Registration does not refuse a pack that collides only with an unrelated pack.** That is already its behavior when
  no stored activation joins the two.
- **A registration that would break a *stored* activation's closure stays refused.** This is the strict ruling
  DM-01M6TQ67C9ZTNGZB9CY28JS54F. It protects a combination someone already relies on, so it does not prohibit
  coexistence in general.
- **An activation that names an invalid combination stays refused.** One point to settle: today it answers **500**,
  the status the contract gives a composition refusal on a read ("the configured packs are broken, not the request").
  For a write that *proposes* the combination, a 4xx such as 422 would describe it better: the request is what is
  invalid.

## Decisions referred

1. **Approve option (b)'s direction**: composition is judged per closure on these surfaces, and coexistence is never
   refused at registration for want of a common closure. Architect.
2. **Change the references read** to resolve over the pack's own closure. This changes the contract description of
   `listArtifactReferences`, which the operator ruled on 2026-11-03 ("the compose of the configured packs").
   Operator, after 1.
3. **The offering's failure isolation**, together with open question 36. Operator.
4. **The "nothing named" default** (T9). Architect.
5. **The status of an activation write that names an incompatible combination**: 500 as today, or a 4xx. A contract
   change. Operator.

**Effect on rc.4** [recommendation]: none of these is a one-line fix, and 2 and 5 change the contract. If they are not
in rc.4, the release notes state the limitation and its workaround: register only packs whose ids do not collide at
one level, or settle the collision with an `overrides` edge in a distribution pack.

## Limits

- Run on Linux, with three inline org packs. Not run with open-packs content or at other levels.
- The 2026-11-03 ruling is quoted from the contract's description of `listArtifactReferences`. Its own record was not
  read.
