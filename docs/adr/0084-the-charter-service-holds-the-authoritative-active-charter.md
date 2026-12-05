---
title: "ADR-0084: The charter service holds the authoritative active charter; a local copy is optional and never competes"
description: "Accepted. Supersedes in part ADR-0033 d1 to d3 and the passages resting on them: the service's store is the record, and the operator decides each discrepancy."
doc_status: active
updated: 2026-12-05T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-05'
type: ADR
kind: ADR
related:
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0020-offering-and-activations
  - adr/0013-persistent-deactivation
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0034-local-and-hosted-deployment-options
  - adr/0041-containerized-configuration-model
  - adr/0061-one-replica-per-deployment
  - plans/engineering-notes/activation-authority-reconciliation-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read this to accept, amend or reject the supersession of ADR-0033's "local is the source of truth" by the Architect's direction of 2026-12-01.
  - profile: core-maintainer
    guidance_text: Read this for what a client's local activation file may and may not do once the service is the record, and what stays for you to choose.
  - profile: charter-service-contributor
    guidance_text: Read this before you build anything on the write-through, the cold-start check or the "local wins" rule.
---

<!-- cspell:ignore Wayfinder authorised autorative persistance -->

# ADR-0084: The charter service holds the authoritative active charter; a local copy is optional and never competes

## Status

**Accepted**, 2026-12-05. Decider: Stijn Dejongh (operator). Proposed on 2026-12-01; on acceptance it supersedes in part ADR-0033 decisions 1 to 3, and ADR-0033 records the supersession. Its
direction applied from 2026-12-01: the Architect's interview of 2026-12-01, answer 7: "It applies now".
Stated direction guides work from the moment it is given, and "an accepted decision record is the durable form that
follows."

**Sources.** All are in Wayfinder, on branch `claude/wayfinder-strategic-direction`:

- the Architect's direction of 2026-12-01, section 2, in
  [`docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md`](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md);
- the Architect's interview of the same day, answers 4 and 7, in
  [`docs/context/architect-interview-2026-12-01.md`](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-interview-2026-12-01.md);
- the operator's ruling on Q2, given through the dispatcher on 2026-12-01 and recorded in the
  [activation authority reconciliation](/plans/engineering-notes/activation-authority-reconciliation-2026-12-01/).

That reconciliation also holds the classification, in rows A1 to A6, A13 to A15 and B2 to B5.

**On acceptance, this record supersedes in part [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/):**

- **Decision 1**, its first two sentences: "The local `activation.yaml` is the source of truth. It acts as a
  write-through cache: a change to it results in a call to the service." Its third sentence stands.
- **Decision 2**, as a rule. The cold-start check becomes a permitted mechanism, not a required one.
- **Decision 3**, its first two sentences: "**Local wins, visibly.** When the two disagree on a cold start, the CLI
  shows the difference and warns before it re-registers the local file." Its last sentence stands, verbatim
  (decision 5).
- **Status**, the note on ADR-0013 decision 1: "The local file is the source of truth, and the service holds a
  written-through copy."
- **Context**: "The project owns it". This goes only as a claim about which store holds the record. "The active charter is
  the project's plate: what it chose." stands.
- **Alternatives considered**: "The service is the authority (ADR-0020 D5)", which ADR-0033 did not choose. Its
  substance is decision 1 below.
- **Consequences**, these passages:
  - Negative: "Two copies exist, and the cold-start check must be built in core and the service."
  - Risks: "A project re-registers a stale local file over an admin's proposal. Mitigation: the visible difference and
    the warning before re-registering."

## Context

[ADR-0020](/adr/0020-offering-and-activations/) D5, decided on 2026-10-24, made the service's document the one in force
once activation routes to it. Two days later ADR-0033 reversed that. The local file became the source of truth, and
the local file won a divergence. In its amendment of 2026-10-20, Core had already accepted that the service is
authoritative after routing. ADR-0033 therefore also contradicts Core's record.
[Wayfinder's research](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/research/activation-authority-records.md)
sets these passages side by side, at P14, P17 and P21 to P24.

The Architect's direction of 2026-12-01, section 2, verbatim:

> The Charter service is authoritative.
>
> A local copy may serve discrepancy detection, recovery, comparison, or offline availability. It does not constitute a
> competing source of authority.
>
> [...]
>
> The operator deciding how to respond to a discrepancy does not imply that the operator arbitrarily selects which copy
> is authoritative.
>
> [...]
>
> Do not prescribe that every client must maintain a local copy. Let standalone use and the composition experiment
> inform responsibility allocation and appropriate mechanisms.

The same section keeps four things apart:

- authority over the applicable Charter;
- maintaining local copies;
- detecting and communicating discrepancies;
- deciding how to respond to discrepancies.

The interview of the same day, answer 4, verbatim: "In a multi-user environment, the service wins by default. Though,
in general: the service is autorative, the local copy serves to identify discrepancies, or recover from failed
persistance/changes. The operator decides what happens."

ADR-0033 decisions 1 and 3 give authority to the local file, which is the opposite of the first sentence of that
direction. That is a genuine contradiction, so it is superseded explicitly here and not reinterpreted. Decisions 1 and
2 also prescribe a local file, and a check of it, for every project. That is an implementation assumption, and this
record makes it non-normative.

## Decision

1. **The service's stored activation document is the authoritative active charter.**
   - This holds in either deployment option of [ADR-0034](/adr/0034-local-and-hosted-deployment-options/). The record
     is the service's store, wherever the service runs, and a client's local file is a local copy (operator ruling on
     Q2, 2026-12-01).
   - ADR-0020 D2 stands: the service stores the document and never reads a project's files.
   - ADR-0033 decision 1's third sentence stands: answers come from the service's store.
   - No condition limits decision 1. ADR-0020 D5's "Until then, core's files are the authority" stands, and it
     describes something else: a client that does not yet use the service. Such a client has no service document, so
     nothing competes with its files. Once a client uses the service, decision 1 holds for it.
   - Each instance is the record for the documents it holds. One edge stays open: one client using more than one
     service instance for the same work, for example a local one and a hosted one. Which instance's document applies
     then is not decided here.
2. **A local copy is optional and never competes.**
   - A client may keep a local copy and use it for discrepancy detection, recovery, comparison or offline
     availability.
   - No client is required to keep one.
   - Core's `.kittify/charter/activation.yaml` is such a copy. It is partial: Core's own record says it "does not hold
     the charter contract's full `ActivationConfig`".
   - Where a local copy differs from the service's document, the service's document is still the record.
   - A client may send content from its copy to the service. Examples are a register, a replace, or the write-through
     of ADR-0033 decision 1.
   - Such a write carries the authority of the operation that sends it and no more. It does not make the copy
     authoritative.
   - Whether such a write answers a discrepancy is the operator's decision (decision 3).
3. **The operator decides how to respond to a discrepancy.**
   - No record fixes the response for every case. The operator decides it, case by case or by a policy the operator
     sets.
   - In a multi-user environment, the service wins by default (interview answer 4). The operator may decide otherwise.
   - ADR-0033's "local wins" is superseded.
   - ADR-0020 D5's "the service wins and core fetches again" is not revived as a rule for every case. As the default
     in a multi-user environment, it is what answer 4 states.
   - The responses the direction lists, verbatim: "investigating the discrepancy, accepting an intentional change,
     restoring an earlier configuration through an authorised operation, or suspending affected work."
   - Deciding the response is not choosing which copy is authoritative.
4. **Two responsibilities stay unallocated** (Wayfinder D-13). This record does not allocate them. In the direction's
   words, section 2: "Let standalone use and the composition experiment inform responsibility allocation and
   appropriate mechanisms."
   - Who maintains local copies.
   - Who detects and communicates discrepancies.

   ADR-0033 decision 2's cold-start check is therefore neither required nor forbidden.
5. **What stands from ADR-0033, verbatim.**
   - Decision 1's third sentence: "The service-side copy is what the activation and resolution answers come from."
   - Decision 3's last sentence: "The hosted side never changes a project's charter on its own: an admin proposes, and
     the project's update is the acknowledgement."
     - This record does not decide that process any further.
     - It does not decide how it applies to a pack update. That is
       [ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/)'s
       subject.
   - Decisions 4 to 9 are not touched by this record.
6. **The related records are marked, not reread.** On acceptance, the pull request that lands this record adds a dated
   note pointing here to each of these passages. The original text stays unchanged.
   - [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/): its decision status, and every passage listed
     under Status above, by name.
   - [ADR-0013](/adr/0013-persistent-deactivation/): its status notes on decision 1. This record does not revive
     decision 1.
   - [ADR-0020](/adr/0020-offering-and-activations/): its status note, and the note under D5, which restate that the
     local file is the source of truth.
   - [ADR-0041](/adr/0041-containerized-configuration-model/), "the write-through activation copy of ADR-0033". It was
     written under ADR-0033's state model, and its "activation copy" becomes the service's authoritative document.
   - [ADR-0061](/adr/0061-one-replica-per-deployment/), "the activation copy of ADR-0033" and "no change to the state
     model of ADR-0033". The same applies, and the second phrase stops holding once this record is accepted.
7. **Representation is unchanged.** No contract operation or schema changes. On acceptance, the landing pull request
   also changes these:
   - The `@WIP` scenarios of `journey-10-host-centrally.feature` encode the write-through and "local wins". They are
     rewritten or dropped.
   - The docs and glossary entries listed in the reconciliation, section 3, are updated.

## Consequences

### Positive

- There is one record for every client. A standalone user, or a hosted team with no local file, has an authoritative
  active charter.
- Charter's records agree again with Core's amendment of 2026-10-20 on which store is the record.
- A discrepancy becomes something to detect and decide, not something a hidden rule settles.

### Negative

- ADR-0033's "a change it did not make cannot appear in it" no longer follows from where the record lives. Decision 3
  of ADR-0033 still holds that the hosted side never changes a project's charter on its own. ADR-0085 covers pack
  updates.
- The docs, glossary and journeys that restate ADR-0033 must be rewritten in the landing pull request.

### Risks

- With the responsibility unallocated, nobody detects a discrepancy. Mitigation: none in this record. D-13 names the
  gap for the Architect and the operator to allocate.
- A client sends a stale copy over an intended change. Mitigation: whether to send it is an operator's response
  (decision 3). `If-Match` lets a client refuse to overwrite a newer revision (ADR-0020 D6).

## Alternatives considered

### Keep ADR-0033 as written

This was not chosen. It contradicts the direction, and it prescribes a local file for every client.

### Restore ADR-0020 D5 whole, with "the service wins and core fetches again" for every case

This was not chosen. The direction leaves the response to the operator. Answer 4 makes "service wins" a default for
multi-user use, not a rule for every case.

### Allocate copy-keeping and detection to the CLI now

This was not chosen. The direction leaves both open until standalone use and the composition experiment inform them.

## References

- Wayfinder `docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md`, section 2, and
  `docs/context/architect-interview-2026-12-01.md`, answers 4 and 7
- Wayfinder `docs/research/activation-authority-records.md` (evidence), `docs/architecture/charter.md` ("Authority and
  local copies"), and `docs/plans/open-decisions.md` D-13
- [Activation authority reconciliation, 2026-12-01](/plans/engineering-notes/activation-authority-reconciliation-2026-12-01/)
- [ADR-0020](/adr/0020-offering-and-activations/), [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/),
  [ADR-0034](/adr/0034-local-and-hosted-deployment-options/)
