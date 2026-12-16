---
okf_version: "0.2"
title: "Open Door: the consultation context over Open Packs content"
description: What the reconciled consultation context answered over the 19 Open Packs packs on 2026-12-16, with and without a mission, and what it says about ordinary work.
doc_status: draft
updated: 2026-12-16T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0088-a-charter-is-consulted-without-a-mission
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: governance-lead
    guidance_text: Read the findings. The first decides what an activation over the built-in presets tells an actor outside a mission.
  - profile: pack-author
    guidance_text: Read the referrals at the end; they concern which directives are meant for work outside a mission.
---

# Open Door: the consultation context over Open Packs content

Evidence for [ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/), gathered on 2026-12-16 by the reconciliation
of Operation Open Door. The service ran from the reconciled branch of #780, built locally (`deployable-0.1.0-SNAPSHOT`).
The configuration root held all 19 packs of `open-kitty/open-packs` at `ce51f84`. The offering composed all 19 and
refused none.

## The activation

The activation was over `built-in`, `architecture`, `java`, `python` and `qa`. It was established with the `default`,
then the `minimal` preset, and selected four profiles: `architect-alphonso`, `java-jenny`, `reviewer-renata` and
`implementer-ivan`. That put 16 artifacts in force: 5 directives, 1 tactic, 4 mission types, 5 agent profiles
(`generic-agent` among them) and 1 routing catalog.

## What each consultation answered

| Consultation | Items listed | `notListed` (scoped elsewhere / unreached) | `unadoptedRequirements` |
| --- | --- | --- | --- |
| Nothing stated | 0 | 6 / 10 | 0 |
| `agentProfile=architect-alphonso` | DIRECTIVE_001 (`profile`) | 5 / 9 | 12 |
| `agentProfile=java-jenny&env=language:java&depth=1` | `implementer-ivan`, DIRECTIVE_010, 024, 030, `acceptance-test-first` (`profile`), and 3 suggestions | 2 / 8 | 16 |
| `missionType=software-dev&action=implement` | DIRECTIVE_001, 010, 024, 028, 030 and `acceptance-test-first` (`action`) | 0 / 10 | 5 |
| The same, with `agentProfile=java-jenny` | the step's 6 items (`action`) and `implementer-ivan` (`profile`) | 0 / 8 | 18 |
| `agentProfile=python-pedro` (not selected) | 0; `agentProfile` answers `inactive` | 6 / 10 | 0 |

In the last row, a profile that is held but not adopted contributes nothing, and the answer says so.

Each of the following was observed in this run:

- **The mission-keyed read and the consultation agree.** For `software-dev/implement` with no profile, the kind, id,
  state and `appliesThrough` of every item matched `getEffectiveActionContext` exactly.
- **Standing.** With `consult`:
  - DIRECTIVE_030 answered `scoped_elsewhere` (now `in_force_elsewhere`), owned by `software-dev/implement` and `review`;
  - DIRECTIVE_032 and `java-conventions` answered `not_in_force` (now `available`);
  - an unknown id answered `not_held` (now `not_available`).

  `include=not_listed` named all 16 artifacts in force with their standing and owners. DIRECTIVE_010 is scoped by 23
  actions across four mission types.
- **Size.** The answers are small. With nothing stated the answer is 1.2 KB. The step with java-jenny is 6.8 KB, and
  19 KB with `include=body`. The inventory of what is not listed is served only on request.

## Findings

1. **Nothing stated, nothing applies.** The `minimal` preset adopts five directives, and all five are scoped to
   mission steps. An actor outside a mission who states no profile is therefore told that nothing applies. The answer
   does say, by its counts, that 6 artifacts are established for other work and 10 more are in force and unreached.
   The answer is truthful about the material. The Bike Shed gap remains open in the content, not in the service.
2. **Profiles carry most of the governance for ordinary work.** An actor gets guidance outside a mission mainly
   through a profile's `requires`. The profiles require much that the presets do not adopt: 12 artifacts for the
   architect and 16 for java-jenny. Among them are DIRECTIVE_003, DIRECTIVE_051 and the procedures that directives
   require. `unadoptedRequirements` makes that visible. Before, it was silent.
3. **Activity is declared, and rarely written.** The `foundation` facets declare `activity` (analysis, design,
   implementation, review and others). Of the items listed here, only `acceptance-test-first` writes a condition
   (undetermined, on the language). In this Open Packs revision `java-jenny` writes no condition on the activity, so
   stating `activity:analysis` changed nothing for it. Charter's example pack writes one.

## Referred to Open Packs

- **Governance meant for ordinary work.** Decide which directives apply to work outside a mission, and author them
  unscoped, or have the relevant profiles require them. Alternatively, give the `minimal` preset unscoped governance.
  Today an activation over the built-in presets tells an actor outside a mission nothing applies.
- **Profiles and presets.** Reconcile what profiles require with what the presets adopt, so that adopting a profile
  does not leave a dozen of its requirements not adopted.
- **Applicability on activity.** Write activity conditions where a profile or a practice pertains to some activities
  only, as the example packs do for `java-jenny`.
- **Body and relations** (direction 4). Check that a profile's `directive-references` agree with its `requires`
  relations, and treat text as text where they do not.
