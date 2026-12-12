---
okf_version: "0.2"
title: "Decision brief: a role pinned to a human profile, 2026-12-12"
description: What ADR-0078 decision 4 guarantees when a role is pinned to a human-performed profile, how the service behaves today, and the options for #707.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0078-agent-profile-selection-performer-and-effective-profile
  - adr/0032-steps-name-roles-and-profile-selection-order
  - context/user-journeys
audience:
  - profile: governance-lead
    guidance_text: Read the summary and "The choice" to decide #707.
  - profile: charter-service-contributor
    guidance_text: Read "Observed behavior" for the reproduction before you implement the ruling.
---

<!-- cspell:ignore appsec -->

# Decision brief: a role pinned to a human profile, 2026-12-12

**Status: ruled.** The Architect asked for this brief before any fix. On 2026-12-12 the Architect chose to preserve the
human-only guarantee and left the fix's mechanics to the implementer, guided by option A1 below. The fix
lands with this note: ADR-0078 decision 4 is amended, and `profile-selection.feature` asserts the representative
cases. The observations below are those made before the fix.

## Summary

A role pinned to a human-performed profile does not stay with a human, and it cannot be refined by a human:

- **A human specialization of the pinned profile is never answered.** The pinned profile answers instead, with or
  without a context.
- **An agent specialization of the pinned profile is answered over the human.** This also holds when a *project* pack
  adds the specialization, even though that project could not re-pin the role (`role_pin_conflict`).

The second point is not in #707 as filed; it is #713. It means the guarantee the operator gave as the reason for tighten-only pins
("an org that pins `reviewer` to a human means it", ADR-0078 D3) does not hold today.

## The records

**ADR-0078 decision 4** (operator, D4), the bullet at issue:

> **A human-performed profile serves another role only through a pin**, and the pin must fit (decision 3).

**ADR-0078 decision 3** (operator, D3):

> A pin narrows the candidates to the pinned profile and its in-force specializations, before the order runs.
>
> **Tighten-only.** A differing pin anywhere in the closure is `role_pin_conflict`, whatever the packs' derivation: a
> project does not re-pin the role an org pinned (ADR-0012).

ADR-0078, alternatives not chosen: "an org that pins `reviewer` to a human means it, so a pin is tighten-only."

**ADR-0078 decision 2.** The filters run in this order: the role pin, the performer rule (decision 4), role fit, then
the context. Then come the tier, the depth and the priority. "Selection judges each candidate by its own declared
fields, never inherited ones (decision 6)." Decision 6 adds: "Identity fields are never inherited", and `performer`
is one.

**ADR-0032 decision 4:**

> Every step asking for that role gets the pinned profile, whatever the mission type. Profiles that specialize the
> pinned one (`specializes_from`) still fit, so an org can refine a pinned profile further.

**ADR-0032 decision 9, as ADR-0078 amends it:** "the pinned profile is answered only when no specialization survives,
and then alone."

**Journey 11, step 6** (`docs/context/user-journeys/11-human-reviews.md`): a team that wants a more specific *human*
reviewer specializes the pinned "Human reviewer". The selection order picks it where its context fits, and the pinned
profile serves elsewhere.

## The intended guarantee

Read together, the records promise two things for a role an org pins to a human-performed profile:

1. **The role stays with a human.** No pack below the org can hand it to an agent: the pin is tighten-only, and "an
   org that pins `reviewer` to a human means it".
2. **The org, or a pack built on it, can refine the human.** The specializations of the pinned profile still fit and,
   being deeper, win where their context fits (ADR-0032 decisions 4 and 9; journey 11 step 6).

Decision 4's bullet was written to stop a human profile from serving a role *nobody pinned to a human* (spec User
Story 3, scenario 3: a human-performed `reviewer` with no pin is not answered). It does not say whether a specialization
of a pinned human is "through the pin". That gap is #707.

## Observed behavior

The service at `main` `914d0e6` was probed. Every scenario uses the same fixture:

- built-in, the example pack;
- an org pack `suspicious` that depends on built-in;
- in `suspicious`'s `policy.yaml`: `role_pins: {reviewer: human-reviewer}`, with `human-reviewer` locked;
- the profile `human-reviewer`: `performer: human`, `role: operator`, `alt-roles: [reviewer]`.

Each scenario then adds one specialization, written as a `specializes_from` edge to `human-reviewer`, and selects it in
the activation. The read is `GET /activations/s/roles/reviewer/profile-selection`. The step read
(`…/mission-types/software-dev/actions/review/profile-selection`) gives the same answers: journey 11 in #709 ran both.

| # | The specialization added | Asked | Answer | As the records intend |
| --- | --- | --- | --- | --- |
| R1 | None | No context | `human-reviewer in suspicious as alt` | Yes |
| R2 | `human-java`, its own `performer: human`, `languages: [java]` | `language=java` | `human-reviewer in suspicious as alt` | No: the human refinement should answer |
| R3 | `human-any`, its own `performer: human`, no context | No context | `human-reviewer in suspicious as alt` | No: a deeper specialization should answer |
| R4 | `agent-any`, `role: reviewer`, performer left out | No context | `agent-any in suspicious as primary` | No: the role leaves the human |
| R4b | The effective profile of `agent-any` | — | No `performer` member: not inherited from `human-reviewer` | As decision 6 says |
| R5 | `agent-java`, `performer: agent`, `languages: [java]` | `language=java` | `agent-java in suspicious as primary` | No: the role leaves the human |
| R6 | `project-bot` in a *project* pack `proj` built on `suspicious`, `role: reviewer` | No context | `project-bot in proj as primary` | No: a project escapes the org's pin, which it could not re-pin |

The cause is `ProfileSelection.performer`
(`service/profiles/src/main/java/ai/speckitty/charter/profiles/domain/selection/ProfileSelection.java:98-100`):

```java
// Step 3: a human performs only the operator role, or a role pinned to it.
return candidate -> operator || !candidate.profile().humanPerformed() || candidates.isPinned(candidate);
```

- The pin step (lines 94-95) keeps the pinned profile and `pinnedSpecializationIds()`.
- The performer step then drops every human candidate except the pinned profile itself, which explains R2 and R3.
- It keeps every agent candidate, which explains R4 to R6. An agent specialization that takes `reviewer` as its
  primary role then also wins the role-fit tier over the pinned profile's alt fit. Depth alone would already make it
  win.

`locked` on the pinned profile does not help. A lock refuses override, enhancement and deactivation (ADR-0012); a
`specializes_from` edge from another artifact is none of those.

How it was run: the probe scenarios ran in `deployable`'s Cucumber suite through a local runner that was not
committed:

```shell
./gradlew :deployable:test --tests 'ai.speckitty.charter.deployable.bdd.JourneyQualificationSuite'
```

The probe scenarios were kept as `docs/plans/engineering-notes/evidence/probe-707.feature` in PR #714 and removed
before it merged; read them at that PR's commit `94275a161bd32142f360d950d8d90bdb5acb209e`. They were never wired into
any suite, and their assertions record the answers above, defects included. R2 and R3 are the journey 11 scenario that #709 keeps `@WIP`.

## The choice

The ruling is how a pin to a human-performed profile treats the pinned profile's specializations.

| Option | Rule | R2/R3 | R4–R6 | Guarantee 1 (stays human) | Guarantee 2 (can be refined) |
| --- | --- | --- | --- | --- | --- |
| **A. The pin carries the performer** | Through a pin to a human profile, only human-performed specializations are candidates; through a pin to an agent profile, any specialization is | Answered | Not candidates | Held | Held, by humans only |
| **B. The pin is a lineage only** | Any specialization of the pinned profile is a candidate, whatever its performer | Answered | Answered | **Broken** | Held, by anyone |
| **C. Today** | Only the pinned profile itself is a human candidate; agent specializations stay candidates | Dropped | Answered | **Broken** | **Broken** for humans |
| **D. A human pin admits no specialization** | Through a pin to a human profile, only the pinned profile is a candidate | Dropped | Not candidates | Held | **Broken** (ADR-0032 decision 4, journey 11 step 6) |

**Consequences:**

- **A** keeps both guarantees and matches journey 11 as written.
  - Decision 4 gains one sentence: "a human-performed specialization of a profile pinned to the role serves it through
    that pin, and through a pin to a human-performed profile, only a human-performed specialization does".
  - The fix is the performer step alone.
  - The agent-performed refinements in R4 to R6 stop answering. Such content is unlikely, since the human pin exists to
    exclude agents.
  - A sub-choice:
    - **A1:** "human-performed" is the specialization's own declared `performer`. This is consistent with decisions 2
      and 6: a specialization that is silent about its performer is an agent, and is not a candidate.
    - **A2:** a specialization inherits the pinned profile's performer for selection. That reopens decision 6's "never
      inherited", so A1 is the smaller change.
- **B** makes a human pin a suggestion that any pack below the org can override with an agent, without the
  `role_pin_conflict` that a re-pin gets. It contradicts the operator's reason for tighten-only.
- **C** keeps the defect in both directions: the wanted refinement is refused, and the unwanted one is answered.
- **D** keeps guarantee 1 by giving up guarantee 2. It contradicts ADR-0032 decision 4, and journey 11 loses step 6.

**Recommendation: A, with A1.** It is the only option that keeps both guarantees the records give. It changes one
filter and adds one sentence to decision 4.

## Not covered

- Whether role fit should judge the pinned candidates. Today an agent `reviewer` primary fit outranks the pinned
  profile's alt fit (R4). Under A that question goes away for human pins, and it stays open for agent pins.
- A pin to an agent profile with a human specialization: decision 4 already admits it through the pin under A, and it
  was not probed before the ruling. The fix serves it, and a scenario asserts it.
