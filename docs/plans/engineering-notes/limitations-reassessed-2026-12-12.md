---
okf_version: "0.2"
title: "The rc.4 limitations L1 to L22 reassessed against intended capability, 2026-12-12"
description: "Each known limitation classed as a domain decision to refer, an engineering defect to fix, or acceptable for now with a reason, after the Architect's afternoon rulings."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/rc4-gate-advisories-limitations-2026-12-12
  - plans/engineering-notes/identifier-collision-c1-2026-12-12
  - plans/engineering-notes/token-reshape-c3-2026-12-12
audience:
  - profile: governance-lead
    guidance_text: Read "Referred, batched" for the decisions that are yours; everything else is classed with its reason.
  - profile: charter-service-contributor
    guidance_text: Read "Engineering defects" for what is filed and fixed, and in what order.
---

<!-- cspell:ignore unwired -->

# The rc.4 limitations reassessed against intended capability

**Status: a reassessment requested by the Architect's afternoon rulings of 2026-12-12, sections 1 and 8.** These rulings
retire the L1 to L22 register as an accepted long-term disposition and set no rc.4 deadline. Each limitation is
reassessed here against the capability the service is meant to have, not against a release date. Each is classed as
one of three things:

- **(a) a domain decision**, referred in one batch;
- **(b) an engineering defect**, filed and fixed within delegated authority. This includes a capability an accepted
  record already wants that is not built, and an investigation the rulings delegate;
- **(c) acceptable for now**, with the reason.

The register itself is in [the rc.4 gate note](/plans/engineering-notes/rc4-gate-advisories-limitations-2026-12-12/),
section 3. E7's journeys and gaps note (#719, `charter-ecosystem-journeys-gaps-2026-12-12`), Part 4,
covers the same weaknesses by journey. This note does not repeat E7's journey analysis: it classes the items and
names what happens next.

Section 8 of the rulings is respected: release numbering, provisional API compatibility, ETag numbering and routine
sequencing are not referred.

## Classification

| Item | Limitation | Class | Capability it bears on | Next |
| --- | --- | --- | --- | --- |
| L1 | A pinned pack version is not held | (b), investigation | Revision fidelity | The intent is accepted: a pin survives, and the service holds several versions of a pack side by side (ADR-0085 D2, ADR-0033 D7). N3 delegates the realization and its retention guarantees. See "Engineering defects" |
| L2 | No outdated notice for a pinned project | (b), after L1 | Revision fidelity | Accepted and not built (ADR-0085 D3, ADR-0033 D8). `pinNotHeld` is only the nearest signal, and the next write other than a create drops the pin, after which nothing signals it |
| L3 | Earlier governance cannot be reconstructed | (b), investigation | Historical evidence | The goal is stated (ADR-0085 D5); only the mechanism is open. N1 and N3 delegate investigating realizations. A concrete mechanism choice is referred when there is one |
| L4 | Relation semantics are not one policy | (a) | Relationship semantics, normative character | Referred: R1 |
| L5 | One unreadable file refuses the whole offering | (a) | Failure isolation | Referred: R2 |
| L6 | Two packs with colliding ids register, then reads answer 500 (#704) | (a) then (b) | Offering identity, composition | C-1 is referred already. The fix is engineering once it is ruled |
| L7 | An activation write that proposes an incompatible pack set answers 500 | (b) | Diagnostics (J6) | Filed. See "Engineering defects". It withdraws C-1 decision 5 |
| L8 | A human pin drops the profile's human specializations (#707) | (b) | Profile selection, authority | In flight: #714, with #713 |
| L9 | Removal entry, `supports`, hosted login not built | (a) for one part, (b) for the rest | Complete journeys | Referred: R3, the shape of a removal entry only |
| L10 | One unscoped token | (a) | Security and authority | C-3 is referred already (7 decisions) |
| L11 | Registration is off by default | (c) | Security and authority | See "Acceptable for now" |
| L12 | One writer per configuration root is not guarded (#349) | (b) | Practicable operation (J11) | In progress: see "Engineering defects" |
| L13 | No list of activations | (b) | Practicable operation, retrieval | Filed. Its scope under C-3 follows that ruling |
| L14 | A built-in pack answers 404 on `getPack` and `getPackDocument` | (c) | Guidance retrieval (J5) | See "Acceptable for now" |
| L15 | ADR-0086 is Proposed | Operator act | Practicable operation | The operator accepts or returns #711. Not a decision to refer again |
| L16 | Generated clients raise on a 304; Python cannot decode YAML | (c) | Consumer verification | #710 documents both; #716 checks the recipe in CI |
| L17 | pack-doctor renamed with no alias | (c) | — | Charter model rule: no legacy alias |
| L18 | The contract is a candidate | Not a limitation | — | Release numbering and provisional compatibility: not referred (section 8) |
| L19 | SonarCloud evidence is stale | Operator act | Evidence | #715 names the action. Records say "stale", not "passing" |
| L20 | macOS covered by CI only | (c) | Consumer verification | See "Acceptable for now" |
| L21 | Language applicability staged | Being converged | Applicability | Ruling A1 converges it now. #712 is the vehicle; its title's "staging B" predates A1 |
| L22 | An inapplicable override hides its target | Under investigation | Relationship semantics | E2. It joins R1 if E2 finds it is semantics, not a defect |

## Engineering defects

These are taken up within delegated authority, in this order.

1. **L12, the second writer (#349).** Starting a second process on one configuration root is an ordinary mistake, more
   so where a deployer starts the service (ADR-0086, Proposed). It silently loses an acknowledged write of the first.
   The fix is the one #349 asks for: the service takes an exclusive lock on a file in the configuration root when it
   opens the root, and refuses to start with a named error when another process holds it. It refuses to start rather
   than refusing writes, because a read can repair an interrupted commit and so writes too (ADR-0061). This settles
   #349's one open point. It is a startup behavior, not a contract change. ADR-0061 decision 2's "documented, not
   enforced" is updated with it.
2. **L7, the status of an activation write.** A create or replace whose packs do not compose answers 500 today, for the
   eleven composition codes and for the two layer-merge codes (`self_override`, `override_not_permitted`). When the
   request is what proposes the set, it is at fault, and 422 describes it: the registration and the impact-checked writes
   already answer these codes 422. The fault is the request's only when the request changes the packs:
   - a create that names packs;
   - a replace whose `packs` differs from the stored document's.

   A replace that re-sends the stored packs over a closure that has since stopped composing is the configured packs'
   fault, as are the select, unselect, deactivate, re-activate and preset writes, which never change the packs. Those
   keep 500. A create that names no packs also keeps 500 until C-1's "nothing named" default is ruled: its closure is
   every configured pack, which the request did not choose.

   The contract's `x-refusal` model gives one status per operation (`CharterRefusalCode.yaml`, `operations`). It cannot
   say "422 when the request changes the packs, 500 otherwise". The fix therefore needs three changes:
   - the refusal model learns a status that depends on that condition;
   - the handler applies it;
   - the texts that state 500 today are updated: `createActivation`, `replaceActivation` (DIV-230),
     `resolution-model.md` and `composition-and-activation-rules.md` (E20).

   This is a change in provisional API status. Under section 8 it is not referred, and it withdraws C-1's decision 5.
   That decision was addressed to the operator, who is told with this note.
3. **L13, a list of activations.** `GET /activations` is not declared; `activations.yaml` holds only the create. A service
   holding several projects' activations gives a consumer that lost its id no way to find it. A list operation is
   additive, and no record rejects it. Under one token it exposes nothing that token cannot already read by id. Its
   scope under C-3 (`activation:read`, and any per-project entitlement) follows the C-3 ruling.
4. **L1, L2 and L3, the revision and history realizations.** Each intent is accepted. The rulings delegate how they are
   realized, with retention guarantees, separating:
   - availability of offering revisions, which the deployer controls;
   - authorized adoption, which the consumer pins;
   - operational use;
   - historical evidence.

   The investigation comes before any build. It refers a mechanism choice only if one carries consequential ambiguity.

L6 joins this list once C-1 is ruled. The fix is per-closure reads and isolation of an offering entry; the C-1 note
gives it.

## Acceptable for now

- **L11, registration off by default.** While one unscoped token covers every operation (L10), turning registration on
  lets every token holder change the offering. Off by default keeps that a deployer's explicit choice. It is
  reconsidered when C-3 separates `offering:write`.
- **L14, a built-in pack's registration read and document.** Both are accepted decisions.
  - `getPack` is the registration read: it returns a `PackRegistration`, whose level is org or project. The contract
    says a built-in pack has none.
  - ADR-0073 decision 9 names serving a built-in pack's README read-only at `/doc`, and rejects it: the read would
    answer a `pack` link and an ETag for a read that does not exist.

  A built-in pack's artifacts stay readable: `GET /packs/foundation/artifacts` answers 200 on `main`. The guidance a
  consumer needs is in the artifacts, not in a README. If the J5 retrieval work finds otherwise, that is a referral to
  amend ADR-0073.
- **L16, the generated clients.** The contract is correct: a 304 is the conditional read working, and YAML is the
  declared media type. The generators' behavior is documented with a working recipe in each language (#710), and CI
  checks the Python recipe against the built jar (#716).
- **L17, no alias for pack-checker.** The charter's model rule forbids a legacy alias beside a renamed shape.
- **L20, macOS covered by CI only.** CI builds the native binary for macOS and smoke-checks it on every release run. A
  person's run would add evidence of the desktop experience, not of correctness. Decision O4 stands.

## Referred, batched

R1 to R3 are new. C-1 and C-3 are referred already and are not repeated here.

- **R1. Relationship semantics (L4, and L22 if E2 classes it so).** One policy for three questions:
  - whether an unmet `requires` refuses, or is reported;
  - whether a cascade adopts what a `suggests` edge reaches;
  - how an anti-pattern in force is presented as a prohibition, not as guidance.

  Today a cascade's `depth` defaults to unlimited (ADR-0059 D2, the issue #408 ruling). So a cascade that names a kind
  adopts every `suggests` target of that kind. The J2 ruling prefers explicit adoption. That points to a default of 0
  hops, adopting only over hard relations, with `suggests` targets reported as suggestions. The change would amend an
  accepted ADR, so it is referred, not made.
- **R2. Failure isolation (L5).** Today one unreadable pack refuses the whole offering. The rule is the operator ruling
  of 2026-10-31 that the contract records (`CharterRefusalCode.yaml`), with open question 36. ADR-0073 records it as a
  negative consequence. The recommendation is in two parts:
  - **The offering:** isolate a pack. It is listed with an unreadable status and its fault, while the other packs stay
    listed.
  - **A composed read:** keep refusing a read whose closure holds the broken pack. Silently dropping a governing org
    pack would weaken authority.

  This changes fail-closed semantics, so it is referred. It overlaps C-1's offering isolation, and the two can be ruled
  together.
- **R3. The shape of a removal entry in a derived pack (L9).** ADR-0030 decides that removal is distinct from
  deactivation and leaves the representation open (decision 7). The other two parts of L9 are ordered as routine
  sequencing, which is delegated:
  - the `supports` relation between a companion asset and a rule;
  - the hosted login (ADR-0034 decision 5).

## Review

**Adversarial review (in-session subagent).** One fact-checking subagent of this session was given the note, the
register, the rulings and the sources. It was not given this session's reasoning. It is not independent of this
session's framing.

It found 2 HIGH, 6 MEDIUM, 3 LOW and 2 NIT. All are handled.

- **HIGH:**
  - L1 was referred, although ADR-0085 D2 accepts the intent and N3 is ruled. It is now (b), an investigation.
  - Serving a built-in pack's document would amend ADR-0073 decision 9. L14 is now (c).
- **MEDIUM:**
  - L7's condition did not fit the one-status-per-operation refusal model.
  - A replace that re-sends unchanged packs would have been blamed.
  - The 500 texts (DIV-230, E20) and the layer-merge codes were missing.
  - L2 is accepted and not built.
  - L3's goal is decided.
  - L9's priority question is sequencing.
- **LOW and NIT:**
  - R2's basis is the 2026-10-31 ruling, not ADR-0011.
  - L12's status was inconsistent.
  - The operator is told of C-1 decision 5's withdrawal.
  - No offering entry has a self link.
  - A1 supersedes staging B.

## Limits

- L4 and L14 were relayed by First Light and the triage. L14 was re-run on `main` `914d0e6` for this note. L4 was
  checked against the contract and the selection code only, not re-run.
- The fixes in "Engineering defects" are planned here. Their pull requests carry their own evidence.
