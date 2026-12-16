---
title: Consult a Charter without a mission
description: Ask an activation what applies to your work when you state a profile and your circumstances and no mission type or step, and read what the answer does and does not claim.
doc_status: draft
updated: 2026-12-16T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-the-service
  - adr/0088-a-charter-is-consulted-without-a-mission
  - adr/0018-action-context-read-and-seam-access-surface
  - architecture/resolution-model
audience:
  - profile: contract-consumer
    guidance_text: Follow this to read applicable governance for ad-hoc work, with no CLI and no mission runtime.
  - profile: governance-lead
    guidance_text: Read this to see what an actor outside a mission is told by the governance you established.
---

# Consult a Charter without a mission

An activation establishes a way of working for a context. Anyone who works in that context can ask it what applies,
whether or not the work is a step of a mission. This page shows the one read that answers
([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)). You need a running service, an activation and a
token with the scope `activation:read` ([Run the service](/guides/run-the-service/)).

## Ask

```bash
api=http://127.0.0.1:8080/api/v1
auth="Authorization: Bearer $CHARTER_TOKEN"

# What applies to anyone working here.
curl -sS -H "$auth" "$api/activations/$id/context"

# As a profile, doing a kind of work, with the bodies inline.
curl -sS -H "$auth" \
  "$api/activations/$id/context?agentProfile=architect-alphonso&env=activity:design-review&include=body"
```

State what you know and nothing else:

| You state | With | It adds |
| --- | --- | --- |
| The mission step you take part in, if any | `missionType=<id>&action=<id>` | The step's own walk (`action`) and what the mission type scopes (`mission_type`); with no profile, exactly the step's action context |
| The profile you work as | `agentProfile=<id>` | What the profile's governance walk reaches, when the activation puts the profile in force |
| Your circumstances | `env=<facet>:<value>`, repeatable | A mark on each item that writes conditions; it lists nothing more and nothing less |
| How far suggestions go | `depth=0` or `1` | The suggestions one `suggests` hop away |
| What to serve inline | `include=body`, `include=considerations` | Each item's body or considerations |
| What else is in force | `include=not_listed` | Every artifact in force nothing you stated reaches, with its standing |
| Material you mean to read | `consult=<kind>:<id>`, repeatable | Its standing toward your work; it lists nothing more |

The dimensions combine: a step of a mission and a profile in one request answer the step's guidance and what the
profile adds, each item labelled by the part that reached it first (`action`, `mission_type`, `profile`, `project`).
If you know a role and no profile, ask `GET …/roles/{role}/profile-selection` first and state the profile it picks;
Charter does not assign roles or check that you hold one.

## Read the answer

```json
{
  "agentProfile": {"artifactId": "architect-alphonso", "state": "active", "reason": "selected"},
  "artifacts": [
    {"kind": "directive", "artifactId": "DECISION_RECORDS", "state": "active", "reason": "selected",
     "enforcement": "advisory", "appliesThrough": "profile", "packId": "team", "level": "org"},
    {"kind": "directive", "artifactId": "JAVA_STYLE", "state": "active", "reason": "selected",
     "enforcement": "required", "appliesThrough": "project", "packId": "team", "level": "org",
     "applicability": {"outcome": "undetermined", "failed": [],
                       "open": [{"facet": "team::language", "reason": "unstated", "values": ["cobol", "java"]}]}},
    {"kind": "styleguide", "artifactId": "adr-style", "state": "active", "reason": "selected",
     "appliesThrough": "profile", "packId": "team", "level": "org"}
  ],
  "unadoptedRequirements": [],
  "notListed": {"inForceElsewhere": 1, "inForce": 1},
  "consulted": [
    {"kind": "directive", "artifactId": "TEST_FIRST", "standing": "in_force_elsewhere",
     "scopedBy": ["action:software-dev/implement"]}
  ],
  "environment": [
    {"facet": "team::activity", "values": ["design-review"], "origin": "request", "classification": "supplement"}
  ],
  "revision": "sha256:…",
  "governanceFingerprint": "sha256:…"
}
```

This is the contract's example with members left out of each object (`required`, `policy`, the links, the rest of
`agentProfile`) and without `skipped`, `tensions`, `enhancements` and `inapplicable`; no list is shortened. Each
item carries four separate facts. Do not merge them:

| Member | Says | Does not say |
| --- | --- | --- |
| `state`, `reason` | Whether the activation puts the item in force, and why | That it pertains to your work |
| `enforcement` | How strictly a directive binds where it applies, as its author wrote it | That it applies here |
| `applicability` | Whether it pertains to the circumstances you stated: `applicable`, `inapplicable` or `undetermined` | That you may or may not act: it is no permission and no exemption |
| `appliesThrough` | Which part reached it first: `action`, `mission_type`, `profile` or `project` | How important it is, or that a `profile` item is not project-wide too |

An item in force with no `applicability` writes no condition and pertains everywhere. `undetermined` means a fact is missing:
`open` names the facet and its values, so state one and ask again.

With `depth=1` the list also holds **suggestions**: artifacts a listed item suggests that the activation does not
select. A suggestion has `state: inactive` and a `suggestion` member. It is available material, not governance, and
its `appliesThrough` says how it was reached, not that it applies.

## What the answer does not claim

- **It is not the whole of the governance.** `notListed` counts every artifact in force that nothing you stated
  reaches: in force elsewhere (for example a directive only a step of a mission scopes) or in force and reached by
  nothing you stated. They are established, and they bind where they apply. Follow `not-listed` (or ask
  `include=not_listed`) for each with its standing and, when in force elsewhere, the steps or mission types that own it. If your work is one of them, state it
  and ask again: the service does not decide that for you.
- **It does not lose what is required and not adopted.** `unadoptedRequirements` names what a listed item requires
  that the activation does not put in force, such as a procedure your profile requires. It does not apply.
- **Asking about material does not make it apply.** `consulted` gives each artifact you named one standing:
  `applicable`, `inapplicable` or `undetermined` (listed, by its mark in your environment), `available_suggested`,
  `in_force_elsewhere` (with the steps or mission types that own it), `in_force` (nothing you stated reaches it),
  `available` (on offer, not adopted) or `not_available` (not on offer here).
- **Text is not a relation.** A profile's body may cite directives by name; only its graph relations put governance in
  this answer. With `include=body`, read a citation as text.
- **It does not turn available material into governance.** An artifact the activation does not put in force is
  never an item in force: it appears only as a suggestion, marked as one. The answer's `artifacts` link lists every
  artifact out of force with its state and reason; `skipped` names only what the activation's document selects or
  denies. A profile that is held and not in force is answered in `agentProfile` with its state, and adds nothing.
- **It does not check what you told it.** `environment` gives each fact its origin, `established` (the activation's)
  or `request` (yours). The service resolves from both and verifies neither.
- **It does not judge.** It lists and marks. Weighing the guidance and doing the work are yours.

## Record what governed the work

The answer is the same for the same `revision`, `governanceFingerprint` and request. Keep the pair with the work, for
example in a commit trailer: together they name the activation document and the packs the answer was resolved from.
