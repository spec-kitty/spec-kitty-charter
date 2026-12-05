---
okf_version: "0.2"
title: "Activation authority and live governance: the accepted records, 2026-12-01"
description: How Charter's accepted records differ from the direction of 2026-12-01 on active-charter authority and live governance, classified, with two Proposed supersessions.
doc_status: draft
updated: 2026-12-01T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0020-offering-and-activations
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0034-local-and-hosted-deployment-options
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
  - architecture/offering-and-activation
  - context/conceptual-model
  - plans/first-light
audience:
  - profile: governance-lead
    guidance_text: Read the summary and section 4 for the two contradictions, the Proposed supersessions that answer them and what stays open; the operator accepted both on 2026-12-05 (ADR-0084, ADR-0085).
  - profile: charter-service-contributor
    guidance_text: Read section 5 before you build on activation authority, pack version pins, upgrade notices or the governance fingerprint.
  - profile: core-maintainer
    guidance_text: Read section 2, rows C1 to C3, for how Core's amendment of 2026-10-20 relates to Charter's records.
---

<!-- cspell:ignore Wayfinder authorised -->

# Activation authority and live governance: the accepted records, 2026-12-01

**Status: assessment, not a decision.** This page changes no accepted record. It proposes two supersessions, both
**Proposed**:

- [ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/), on which store holds the
  authoritative active charter;
- [ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/), on
  live governance.

ADR-0033 stays as its recorded text until the operator accepts them. The direction they write down already applies:
the Architect's interview of 2026-12-01, answer 7, says "It applies now". That is why section 5 recommends against work
that would entrench the old model.

**The ask.** The Architect's direction of 2026-12-01, section 4, verbatim:

> Examine the apparent differences with Charter ADR-0033 and other affected accepted records.
>
> The Charter team should:
>
> - Identify the actual semantic differences and their architectural consequences.
> - Distinguish genuine contradictions from differences in terminology or implementation assumptions.
> - Identify affected contracts and design documents.
> - Propose explicit supersession where necessary.
>
> Do not silently reinterpret accepted decisions.

**What the records are read against.** All sources are in Wayfinder, on branch `claude/wayfinder-strategic-direction`.

- **Authority**, from the
  [direction](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md),
  section 2:
  - "The Charter service is authoritative." A local copy "may serve discrepancy detection, recovery, comparison, or
    offline availability. It does not constitute a competing source of authority."
  - Four things are kept apart: authority over the applicable Charter; maintaining local copies; detecting and
    communicating discrepancies; deciding how to respond to them.
  - The operator deciding the response "does not imply that the operator arbitrarily selects which copy is
    authoritative".
  - "Do not prescribe that every client must maintain a local copy."
- **Discrepancies**, from the Architect's
  [interview](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/context/architect-interview-2026-12-01.md)
  of the same day, answer 4:
  - "In a multi-user environment, the service wins by default."
  - "The operator decides what happens."
- **Live governance**, from the direction, section 3:
  - "Live governance remains the intended direction."
  - Interview answer 5, on "A pack update takes effect at once for every project using it": the Architect chose
    "Intended: governance is live", with "Live updates are the design, not a limit; work in flight sees the change."
    This is First Light's R5 limitation 1, which the brief calls "R5(a)".
- **Provenance**, from the direction, section 3:
  - "We should be able to reconstruct the relevant governance that applied to historical work without requiring that
    governance remain frozen throughout an undertaking."
  - "A fingerprint alone does not provide reproducibility unless the referenced information remains retrievable."
  - "Do not prematurely select mechanisms for historical reconstruction."
  - The capability is intended. Only the mechanism is open.
- **Running Missions**: whether a running Mission's definition can change "remains open", per the direction, section 3.
- **Core**: "Core adapts to the intended Charter and Events contracts", per the direction, section 4.

**Operator rulings of 2026-12-01.** The operator gave these through the dispatcher, in answer to this research.

- **Q1, pins.** "DEFAULT ONLY. A deliberate pin (PackPin.version) survives as an operator choice. Only the
  opt-in-by-default upgrade stance (ADR-0033 d7) contradicts live governance."
- **Q2, scope.** "'The Charter service is authoritative' covers both deployment options, including ADR-0034's local
  CLI-spawned service. The authoritative record is the service's store wherever the service runs; a client's local file
  is a 'local copy'."

**What this page does not repeat.** Wayfinder has already published
[research on the activation authority records](https://github.com/spec-kitty/wayfinder/blob/claude/wayfinder-strategic-direction/docs/research/activation-authority-records.md).
It sets out the side-by-side passages of Charter and Core (P1 to P29), the five aspects of authority, and the eleven
points that no record decides. This page cites that research by passage number. What it adds:

- a classification against the direction;
- Charter's records beyond activation authority;
- the contract, the docs and the in-flight work.

**How this page was made.**

- One runner read the named records against `main` at `5999af1`.
- A grounding squad of three in-session lenses searched the rest:
  - every other ADR, from ADR-0001 to ADR-0083;
  - the contract and the docs;
  - the open issues, the open pull requests and the code.
- Two adversarial lenses then reviewed the drafts, and their findings are folded in.
- Every quote below was checked in its source.
- No service was run.
- Core's records were not read here; they are quoted from the Wayfinder research.

## In brief

- **There are two genuine contradictions, and both are in ADR-0033.**
  - **Decisions 1 and 3.** ADR-0033 makes the local `activation.yaml` the source of truth, and the local file wins a
    divergence. The direction makes the service authoritative and leaves the response to the operator.
  - **Decision 7.** ADR-0033 makes "Upgrades are opt-in per project" the default, and rejects "Upgrades apply
    automatically". The direction makes live updates the design. By the Q1 ruling, only the default contradicts the
    direction. A deliberate pin survives as an operator choice.
  - Each contradiction gets a Proposed supersession: ADR-0084 for decisions 1 and 3, ADR-0085 for decision 7.
- **The other differences are implementation assumptions, terminology, or no difference at all.**
  - The write-through and the cold-start check run by the CLI are implementation assumptions. ADR-0084 makes them
    non-normative, and does not forbid them.
  - Side-by-side versions and the outdated notice now serve the pinned case, so ADR-0085 keeps them. Neither is built.
  - ADR-0041 and ADR-0061 call the service's store "the activation copy of ADR-0033". That is terminology. ADR-0084
    asks for dated notes on both, and does not reread them.
- **Many records show no difference from the direction:**
  - ADR-0020 D2;
  - ADR-0011's fail-closed seam and its live freshness;
  - ADR-0034;
  - ADR-0059, ADR-0065 and ADR-0081, which are live as built;
  - `governanceFingerprint`, which the contract does not present as reproducibility.
- **Core's amendment of 2026-10-20 already agrees with the direction** on which store is authoritative. ADR-0084
  removes the contradiction between repositories that Wayfinder's research found in section 3, aspect C.
- **The old model is entrenched in docs and in two `@WIP` scenarios of journey 10, not in code.** No code builds the
  write-through, the cold-start check, side-by-side versions or the outdated notice. The only open pull request in this
  area, #691, already follows the direction.
- **Some things stay open**, and section 4 names them:
  - D-13's two unallocated responsibilities;
  - how a pinned version stays available;
  - one client using two service instances;
  - the provenance mechanism;
  - running Mission definitions;
  - the "admin proposes" process of ADR-0033 decision 3.

## 1. Classifications used

| Classification | Meaning here |
|---|---|
| **Genuine contradiction** | The record decides the opposite of the direction, and both cannot hold. An explicit supersession is needed. |
| **Terminology** | The record means something the direction allows, but names it in words that the direction reverses or keeps apart, for example "copy" for the authoritative store. No supersession is needed. A dated note or a rewording follows. |
| **Implementation assumption** | The record fixes something the direction leaves open: a mechanism, an allocation, a fixed response or a transition state. Or the record carries an assumption that a contradicting decision needed. By itself it is not a contradiction. |
| **No difference** | The record is consistent with the direction. |

## 2. The accepted records

Rows are grouped by record. Each "Passage" is verbatim. P*n* is Wayfinder's research, where the same passage is set
out with its context.

### ADR-0033: the local activation file is the source of truth (Accepted 2026-10-26)

| # | Passage | Classification | Why, and the consequence |
|---|---|---|---|
| A1 | d1: "**The local `activation.yaml` is the source of truth.**" (P21) | **Genuine contradiction** | The direction says "The Charter service is authoritative", and a local copy "does not constitute a competing source of authority". The two texts name opposite stores as the record. **Consequence:** readers build a model in which the local copy is primary and the service's store is a cache of a client file. Under that model, a client with no local file, such as a standalone user, has no source of truth. **ADR-0084 answers it.** |
| A2 | d1: "It acts as a write-through cache: a change to it results in a call to the service." | **Implementation assumption** | It is a way to send local changes on. It assumes every project keeps a local file, which the direction does not prescribe. It works as one client's mechanism. It does not work as a rule for every client. **ADR-0084 makes it non-normative.** |
| A3 | d1: "The service-side copy is what the activation and resolution answers come from." | **No difference** in substance, **terminology** in "copy" | Answers come from the service in both. **ADR-0084 keeps the sentence verbatim.** |
| A4 | d2: "On a cold start the local file is checked against the service's copy, or used to register it." | **Implementation assumption** | It gives the job of detecting a discrepancy to the CLI, at a cold start. The direction leaves that job unallocated (D-13). Registering from a local file stays a legitimate operation (ADR-0020 D6, mode 1). **ADR-0084 makes the check non-normative** and does not allocate it. |
| A5 | d3: "**Local wins, visibly.** When the two disagree on a cold start, the CLI shows the difference and warns before it re-registers the local file." | **Genuine contradiction** | It gives authority to the local file, so the local copy prevails over the service's document. That is the competing authority the direction rules out. Showing the difference stays useful, because it is "communicating discrepancies". **ADR-0084 answers it.** |
| A6 | d3: "The hosted side never changes a project's charter on its own: an admin proposes, and the project's update is the acknowledgement." | **No difference** as to the selection; **implementation assumption** in "admin proposes" | The direction gives the service no will of its own over what a project selects. How an admin's change reaches a project is a process the direction does not set (Wayfinder research, section 5, point 8). **ADR-0084 keeps the sentence verbatim** and decides the process no further. For what it means when a pack update arrives, see A9. |
| A7 | d4: "**One active charter per project.** There is no separate per-Mission charter." | **No difference** for governance; **terminology** in "per project" | Under live governance, work in flight sees the governance that applies now, so a separate per-Mission charter is not wanted. d4 does not decide whether a running Mission's *definition* can change, which stays open (D-07). "Per project" is the client's choice: under ADR-0020 D2, an `activationId` may stand for a project, a branch or a worktree. **Not superseded.** |
| A8 | d6: "It names the offering packs it builds on, by id and version." (already superseded in part by ADR-0048) | **No difference** (Q1 ruling) | Naming a version is a deliberate pin, and by the Q1 ruling a pin survives as an operator choice. `PackPin.version` stays optional, and when it is absent the pack is used at the version the service holds. **Not superseded.** |
| A9 | d7: "**Upgrades are opt-in per project.**" The rejected alternative: "Upgrades apply automatically" ("Not chosen: a project would get new required or locked items without acknowledging them") | **Genuine contradiction**, as the default (Q1 ruling) | The Architect calls live updates "the design, not a limit" (interview answer 5). ADR-0033 rejected exactly that as the default. **Consequence:** under ADR-0033, First Light's behavior is a defect, and opt-in is owed. Under the direction, it is the design. **ADR-0085 answers it.** |
| A10 | d7: "The service holds several versions of a pack side by side." | **No difference** (Q1 ruling), **not built** | A pin that survives needs its version to stay available, so this sentence now serves the pinned case. As built, a replace moves a pack forward (ADR-0081 d2), so a pin does not survive a forward replace. **ADR-0085 keeps the sentence**, names the gap and leaves the means of closing it to a later record. |
| A11 | d7: "An upgrade never writes a project's active charter." and "items that no longer exist are reported as skipped and never dropped silently, and deactivations persist" | **No difference** | A live update changes what applies through resolution. It does not rewrite the stored selection. |
| A12 | d8: "A project on an outdated pack version gets a notice with every activation answer that a newer version is available." | **No difference** for the pinned case (Q1 ruling), **not built** | A notice has a subject only where a project stays behind, and that happens only through a pin. The nearest built signal is `pinNotHeld` on reads. **ADR-0085 keeps d8.** |
| A13 | Context: "The project owns it, and a hosted service must never change it on its own." | **Terminology** | "Owns" joins two things the direction keeps apart: who chooses (the project) and which store is the record (the service). **ADR-0084 supersedes "owns" only as a claim about the record.** "The project's plate: what it chose" stands. |
| A14 | Alternatives: "The service is the authority (ADR-0020 D5). Not chosen" and "Upgrades apply automatically. Not chosen" | **Genuine contradiction**, the rationale of A1 and A9 | Each rejected alternative is the direction's position, as a default for the second one. **ADR-0084 and ADR-0085 list them.** |
| A15 | Status (on ADR-0013 d1): "The local file is the source of truth, and the service holds a written-through copy." Consequences: "Two copies exist, and the cold-start check must be built in core and the service"; "Projects that never update stay on old pack versions; the notice is the only push"; "a change it did not make cannot appear in it". Risks: the re-register mitigation. | **Genuine contradiction**, resting on A1, A4, A5 and A9 | These passages restate the superseded decisions. **ADR-0084 and ADR-0085 list each one.** "Offline work keeps a usable charter" shows no difference, because offline availability is a use the direction names for a local copy. |

### ADR-0020: the offering and activations (Accepted 2026-10-27, decided 2026-10-24)

| # | Passage | Classification | Why, and the consequence |
|---|---|---|---|
| B1 | D2: "The service stores activation documents in its own repository [...] It never reads a project's files." (P13) | **No difference** | This is the direction's model. |
| B2 | D5: "Once an activation operation is routed to the service [...] the service's document is the one in force." (P14; superseded in part by ADR-0033) | **No difference** in substance | **ADR-0084 decision 1 states the authority without a condition.** It applies once a client uses the service. It does not revive D5's wording. |
| B3 | D5: "When they differ, the service wins and core fetches again" | **Implementation assumption** (a fixed response, already superseded by ADR-0033) | As a rule for every case, it fixes the response, and the direction leaves the response to the operator. As the default in a multi-user environment, it is what interview answer 4 states. **ADR-0084 records it as that default only.** |
| B4 | D5: "core sends its content only to register it (mode 1, D6) or after the operator chooses to overwrite." | **No difference** | The operator decides, and the write is an operation the contract defines. |
| B5 | D5: "Until then, core's files are the authority, behind the in-process backend." | **Implementation assumption** (a transition state) | It describes a client that does not use the service yet, which is Core today. No service document exists to compete with. **It stands**, as ADR-0084 decision 1 says. |
| B6 | D12: "`Charter-Source-Fingerprint` and `governanceFingerprint` cover pack files only [...] An activation's freshness is its `revision`." | **No difference** | The fingerprint signals freshness. It makes no claim to reproducibility. |

### ADR-0011: the seam fails closed (Accepted; superseded in part by ADR-0034, 0038 and 0041)

| # | Passage | Classification | Why, and the consequence |
|---|---|---|---|
| D1 | d1: "There is no Python fallback and no cached last-good answer." (P4) | **No difference** for authority; a **constraint on mechanism** for offline use | The direction says a local copy "may" serve offline availability, and it chooses no mechanism. d1 rules out one mechanism: a seam that answers from a cached answer. The records' offline mechanism is the local deployment option (ADR-0034 d1). Whoever is given local copies under D-13 has to meet d1. **Not superseded.** |
| D2 | d4: "Each request checks the fingerprint. On a change the service rebuilds atomically before it answers." | **No difference** | Reads are live by design. |

### Core's amendment of 2026-10-20 (a Core record, quoted from Wayfinder P17 and P18)

| # | Passage | Classification | Why, and the consequence |
|---|---|---|---|
| C1 | P17, P18: after the 1.0.0 remote cutover, "the charter service is authoritative" and Core's ledger "is the mapped local copy" | **No difference** | The service is the record, and Core keeps a local copy. The direction allows the copy and does not require it. Core's ledger is a partial mapping: it "does not hold the charter contract's full `ActivationConfig`" (Core's own record, quoted in the research). ADR-0084 removes ADR-0033's contradiction with this amendment. |
| C2 | P17: "Until then the activation ledger stays core's authority" | **Implementation assumption** (a transition state) | It is the same as B5. It is Core's own transition, and Charter does not amend Core's records. |
| C3 | "authoritative", with no divergence rule of its own | **Terminology**, settled by the direction | The research asked what the word means here (section 5, point 1). The direction answers it. The service's document is the record, and the response to a discrepancy is the operator's to decide. |

### ADR-0034: local and hosted deployment options (Accepted, with Clarification 2026-10-28)

| # | Passage | Classification | Why, and the consequence |
|---|---|---|---|
| E1 | d1: "**Local**: the CLI spawns a local service [...] It keeps working offline. **Hosted**: [...] When the host is unreachable, it fails closed" (P25) | **No difference** (Q2 ruling) | The record is the service's store, wherever the service runs. Which instance applies when one client uses two of them is not decided (section 4). |
| E2 | d3: "the cross-project 'who is out of date' admin view" is commercial | **No difference** (Q1 ruling) | "Out of date" has a subject for pinned charters. The decision draws an open-core boundary. It is not an authority rule. |
| E3 | Positive consequence: "A team shares one charter service and one set of pack versions." | **No difference** | It is live governance, stated for a team. |

### Other accepted records found by search

| # | Record and passage | Classification | Why, and the consequence |
|---|---|---|---|
| F1 | ADR-0013 d1: "**One activation ledger is the single authority.**" (P5) | **No difference left to act on** | ADR-0020 and ADR-0033 have already superseded it in part. ADR-0084 does not revive it, and asks for a dated note on ADR-0013's status lines. |
| F2 | ADR-0041, Out of scope: "the write-through activation copy of ADR-0033 (shared storage or sticky routing) [...] state the service holds (the activation copy, the ETags) will need to be keyed per project" | **Terminology** | It was written under ADR-0033's model. It is already right that the state is the service's and is keyed for many projects. **ADR-0084 decision 6 asks for a dated note** rather than a silent rereading. |
| F3 | ADR-0061, Status: "The ruling names the activation copy of ADR-0033"; Consequences: "no change to the state model of ADR-0033" | **Terminology**; the consequence stops holding on acceptance | **ADR-0084 decision 6 asks for a dated note.** |
| F4 | ADR-0018 D8: "R9 reads activation from `charter.yaml`" | **Implementation assumption**, already overtaken | ADR-0020 D2 and D12 removed every read of a project's files. No action is needed. |
| F5 | ADR-0059, rule B1: "drop a pin no pack of the closure holds and report it in `droppedPins` [...] so a pack upgrade never leaves an activation that only a full `PUT` can repair" | **No difference** for the default; it is the **built side of the pin gap** | It keeps documents writable. With the Q1 ruling, a pin is meant to survive. `pinNotHeld` reports the gap on reads (ADR-0085 decision 2). |
| F6 | ADR-0065 D9, "The version-to-digest history"; ADR-0081 d9: "The history survives, for label reuse only" | **No difference**, with a consequence for provenance | A version label maps to a revision digest. The content a replaced version had cannot be retrieved. The direction says "A fingerprint alone does not provide reproducibility unless the referenced information remains retrievable." Here the information is not retrievable, so a cited label cannot be resolved; that inference is this page's. Nothing here selects a mechanism to change that. |
| F7 | ADR-0009, Context: "A governance fingerprint on context answers lets runtime events cite the governance that applied"; d3: "a governance fingerprint on context responses" | **No difference** as written | To cite is to give provenance evidence. It is not to reconstruct, and F6 is why. **ADR-0085 decision 5 records this**, so that no reader takes the fingerprint as the mechanism. |
| F8 | ADR-0005 d3: a config-level lockfile entry `{source, rev, snapshot_sha256}` is "the single reproducibility fact" | **No difference** | It makes a pack registration's source reproducible. It is not a mechanism for governance reconstruction. |
| F9 | ADR-0030, Risks: "the upgrade rules of ADR-0033 report items that no longer exist as skipped, never drop them silently" | **No difference** | The skip report does not depend on opt-in (A11). |
| F10 | ADR-0050: "The charter is the single source of truth for intent and declarations"; ADR-0051: "The charter is the source of truth for declarations, and the client runs them" | **No difference** | Both agree with the direction. |
| F11 | ADR-0055 D1: the service answers "activation and cascade" and "the effective reads" from "its own Java domain" (P28) | **No difference** | |

**What the search found nowhere else.** No other accepted record restates "local is the source of truth", requires a
client to keep a local file, or selects a mechanism for historical reconstruction. The search covered every ADR from
ADR-0001 to ADR-0083, for these terms: "source of truth", "write-through", "written through", "cold start", "local
wins", "service wins", "authoritative", "opt-in", "pin", "upgrade", "lockfile", "frozen", "reproducible",
"reproducibility", "fingerprint", "snapshot", "per-Mission", "local copy", "offline" and "activation.yaml".

## 3. Contracts, docs and glossary that carry the contradicting model

None of these is changed here. Each is changed in the pull request that lands an accepted ADR-0084 or ADR-0085.
Changing them now would be the silent reinterpretation the ask rules out.

### Contract

| Place | What it carries | Change on acceptance |
|---|---|---|
| `contracts/charter/scenarios/journeys/journey-10-host-centrally.feature`: its opening description, and the `@WIP` scenarios "A change to the active charter is written through to the hosted service" and "On a cold start the local active charter wins visibly", whose steps read "Then the local active charter is used / And the answer says the local copy won" | A1, A2 and A5 | Rewrite or drop them under ADR-0084. The token and login scenarios stay. |
| `contracts/charter/scenarios/journeys/journey-09-upgrade-packs.feature`: its opening description, "The project opts in by updating its active charter" | A9 | Reword it to live by default and pinned by choice (ADR-0085). |
| The same file's `@WIP` scenarios, "A new pack version does not change a project that has not opted in" and "Opting in updates the active charter to the new version", both starting "Given a project whose active charter pins the pack" | the pinned case: no difference (Q1) | They stay `@WIP` until ADR-0085's pin gap is closed. Rename them to say "pins", not "opted in". |
| `contracts/offering/schemas/ActivationConfig.schema.json` (canonical), at `#/$defs/PackPin`, and its mirror `contracts/charter/schemas/PackPin.yaml`: "(ADR-0033 D6)" and "with several versions held side by side, the newest (ADR-0033 D7)" | A8 and A10 | Add ADR-0085 to the citations. The shape does not change. |
| `governanceFingerprint` in every effective-read schema; `notices.activationsAffected`; `droppedPins`; `pinNotHeld`; the closure `ETag` | none | No change. These already fit the direction, and none of them claims reproducibility. |

### ADR status notes

These notes are added on acceptance, as ADR-0084 decision 6 and ADR-0085 decision 7 say. Each is a dated note. The
original text stays unchanged.

- **ADR-0033**: its decision status, and every superseded passage by name: decisions 1 to 3, decision 7, and the
  Status, Context, Alternatives, Consequences and Risks passages that ADR-0084 and ADR-0085 list.
- **ADR-0013**: its status notes on decision 1.
- **ADR-0020**: its status note, and the note under D5.
- **ADR-0041**: Out of scope.
- **ADR-0061**: Status and Consequences.

### Docs

| Place | What it carries |
|---|---|
| The glossary entries "Active charter", "Write-through active charter" and "Upgrade (pack version)". Their source is `site/.contextive/definitions.yaml` (ADR-0029). | A1, A2, A5 and A9 |
| `docs/context/conceptual-model.md`: "Pack versions", "Upgrades are opt-in per project" and "Local source of truth" | A1, A5 and A9 |
| `docs/context/user-journeys/`: journeys 01, 02, 08, 09 and 10 | A1, A2, A5 and A9 |
| `docs/architecture/logical-model.md`: the activation target ("that local file is the source of truth and a write-through cache") and the register operation | A1 and A2 |
| `docs/architecture/offering-and-activation.md`, "Who holds what": "The local file is the source of truth and is written through to the service; on a cold-start divergence local wins, visibly" (P29) | A1 and A5 |
| `docs/architecture/service-lifecycle.md`, `docs/plans/first-light.md`, `first-light-2026-12-01.md` section 3, and `open-questions.md` row 35: they call the live update a "limitation", and the fingerprint its "mitigation" | A9, as framing. Open pull request #691 already reworks these pages (section 5). |
| `docs/architecture/composition-and-activation-rules.md` and `resolution-model.md` | No change. Their pin and stale rules (W5, E1 and G20) describe the service as built. |

## 4. What stays open

These are named here, not answered.

- **D-13: who keeps local copies.** No record should allocate this before standalone use and the composition
  experiment inform it.
- **D-13: who detects and communicates discrepancies.** The same applies. ADR-0084 neither requires ADR-0033's
  cold-start check nor forbids it.
- **How a pinned version stays available.** The Q1 ruling says a pin survives, but the service as built holds one
  version of each pack. ADR-0085 names the gap and leaves the means of closing it to a later record.
- **One client, two service instances.** By the Q2 ruling, each service's store is the record for the documents it
  holds. Which instance's document applies when one client uses a local and a hosted instance for the same work is
  open (ADR-0084 decision 1).
- **The provenance mechanism.** Reconstruction of earlier governance is intended. Only the mechanism is open
  (ADR-0085 decision 5).
- **Running Mission definitions.** These stay open by direction (D-07).
- **The "admin proposes" process** of ADR-0033 decision 3. It stands verbatim and is not elaborated (Wayfinder
  research, section 5, point 8).

## 5. In-flight work

| Item | What it carries | Recommendation |
|---|---|---|
| PR #691, "First Light baseline on open-packs main 1c8959f2 [...] R5 point 1 as live governance" (open) | It restates R5(a) as live governance, and its row 35 says "the difference is to be examined and reconciled explicitly, as the direction asks." It edits no ADR. | **Continue.** It is aligned. Row 35 can be ruled when ADR-0085 is accepted. This pull request does not touch the pages #691 edits. |
| The `@WIP` scenarios of journey 10 (section 3) | The write-through, and local wins on a cold start | **Pause.** Do not implement them until ADR-0084 is ruled. They are the strongest entrenchment found. |
| The `@WIP` scenarios of journey 09 | The pinned case | **Narrow.** Implement them only with a way to keep a pinned version available, and rename them. Reword the opening description. |
| #226, Hosted service configuration | "The write-through activation store (ADR-0033) needs shared storage or sticky routing." | **Narrow.** Keep the profiles, properties and secrets. Treat the activation store as the service's own state. |
| #396, Multi-replica and tenancy model | It inherits #226's write-through item. | **Continue, dormant.** When it is picked up, scope it as state the service holds. |
| #127, Contract 0.x minor: hosted-first reshape | It is hosted-first, with pack-only fingerprints. | **Continue.** It is aligned. Keep the fingerprint wording a freshness signal. |
| #73, Stale, slow and unavailable service | It fails closed, and freshness is fingerprinted. | **Continue.** Keep `governanceFingerprint` a signal of change, not update or reproducibility semantics. |
| #158, pack content-hash integrity; #543, exportPack | Possible building blocks for reproducibility | **Continue**, and do not present either as the reconstruction mechanism. |
| #70, Launcher, a service per worktree | The local deployment option | **Continue.** A local service is the service (Q2 ruling). |
| The missions in progress: `adr-0066-step-enhancement-service-alignment`, `slice-g-profile-resolution` and `switch-gate-coverage` | None of these topics. Slice G's `role_pins` pin profiles, not packs. | **Continue.** |

No open issue or mission builds the write-through, the cold-start check, side-by-side versions, the outdated notice or
a snapshot store. In code, the activation store belongs to the service (`FileActivationRepository`), pins behave live
(`droppedPins`, `pinNotHeld`), and a registration reports `activationsAffected`.
