---
title: Consult a charter without a mission
description: Ask an activation what governs a piece of work by profile, activity or mission step, none required, and read what applies, what is material and what is not reached.
doc_status: draft
updated: 2026-12-15T00:00:00Z
type: Guide
kind: How-To
related:
  - adr/0088-mission-independent-consultation
  - architecture/resolution-model
  - architecture/offering-and-activation
  - guides/run-the-service
audience:
  - profile: contract-consumer
    guidance_text: Follow this to consult an activation from an agent, a script or a person's tool, for work that is not a mission step.
  - profile: governance-lead
    guidance_text: Read this for what an actor outside a mission is told by the activation you establish, and what it is not told.
---

# Consult a charter without a mission

An activation establishes a way of working. This page shows how an actor asks it what applies to the work in front of
it, whether or not that work is a step of a mission: `GET /activations/{activationId}/guidance`
([ADR-0088](/adr/0088-mission-independent-consultation/)). Every query parameter is optional; state what you know about
the work and nothing else.

The examples run against the charter's built-in example pack with [Run the service](/guides/run-the-service/), and the
contract scenarios in `contracts/charter/scenarios/effective-guidance.feature` pin each behavior shown here. `$api` is
the service's `/api/v1` and `$act` an activation id.

## State the context you know

| You know | Send | What it adds |
| --- | --- | --- |
| Nothing yet | no parameter | The directives, tactics and paradigms in force that no step and no mission type scopes (`appliesThrough: project`) |
| The profile you work as | `profile=java-jenny` | The profile, its in-force ancestors and what their governance requires or suggests (`profile`) |
| A role, not a profile | first `GET …/roles/{role}/profile-selection`, then `profile=<the pick>` | As above; selection and consultation stay separate |
| The activity, language or other circumstance | `env=activity:implementation&env=language:java` | A mark on each listed item: applicable, inapplicable or undetermined. It never adds or removes an item |
| The mission and step you take part in | `missionType=software-dev&action=implement` | The step's own walk (`action`) and the mission type's scoped governance (`mission_type`); with the mission type in force and no profile, exactly the step's action context |
| A practice you mean to read | `consult=tactic:tdd-red-green-refactor` | That artifact's standing toward this work, in `consulted` |

`include=body` serves each directive, tactic, styleguide, paradigm, toolguide and procedure inline, as on the other
effective reads, so one request gives an agent everything it needs to read.

## Read the answer

```bash
curl -s -H "Authorization: Bearer $CHARTER_TOKEN" \
  "$api/activations/$act/guidance?profile=java-jenny&env=activity:implementation&env=language:java&consult=directive:DIRECTIVE_030"
```

Each item in force in `artifacts` carries three facts that are kept apart (a suggestion carries the first two and no
applicability mark):

- `state` and `reason`: whether the activation adopts it and it is in force. Only `active` items are governance in
  force. An item with `state: inactive` and a `suggestion` is material a listed artifact suggests; it binds nothing
  until someone adopts it.
- `enforcement` (directives): how strictly the directive binds as its author wrote it, `required`, `lenient-adherence`
  or `advisory`.
- `applicability`: whether it pertains in the environment you stated. `inapplicable` means it does not pertain here; it
  is still in force and is never an exemption. `undetermined` names the facts you did not state.

`appliesThrough` says which part of your statement brought the item in, and `stated` and `environment` echo what you
said. `revision` and `governanceFingerprint` together identify the governance you read: cite both in the record of the
work.

## What you are not told, and why

The answer never treats unstated or unavailable guidance as binding, and never hides it:

- `scopedElsewhere` names the directives, tactics and paradigms in force that only steps or mission types you did not
  state (or stated, and the activation does not put in force) scope, with those owners. They are established for that
  other work. If your work is that work, state it and ask again; the service does not decide it for you. An item whose
  owners are all out of force is listed by no consultation until the activation adopts an owner.
- `unadoptedRequirements` names what a listed item requires and the activation does not adopt, such as a procedure a
  profile requires. It does not apply; adopting it is the activation's decision.
- `notInForce` names a mission type or profile you stated that the activation holds but does not put in force. Nothing
  is listed through it; the rest of the answer stands.
- `consulted` gives each artifact you asked about by name one standing: `listed` (in force and reached by what you
  stated; read its item's `applicability` for whether it pertains),
  `suggested` (material), `scoped_elsewhere`, `in_force_unreached` (in force, and nothing you stated reaches it),
  `not_in_force` (available, not adopted) or `not_held` (not available under this activation at all).
- An unknown mission type, action or profile is a 404 with its code, and an action without its mission type is a 400.

Governance is carried by the graph's relations, not by text inside an artifact's body: a profile whose body cites a
directive by name (its `directive-references`) does not put that directive in this answer unless the profile
`requires` it. With `include=body`, read such a citation as part of the profile's text.

## Three ways of working, one activation

- **An engineer corrects a defect without a mission.** `profile=java-jenny&env=activity:implementation&env=language:java`:
  the project-wide directives, the profile and what it requires (its specification-fidelity directive among them).
  The directives the `implement` step scopes, such as the test-and-typecheck quality gate, are named in
  `scopedElsewhere`, not listed: whether this fix follows the mission's step discipline is the engineer's call.
- **A reviewer assesses an architecture ad hoc.** `profile=reviewer-renata&env=activity:review`: the reviewer's
  required architectural-integrity directive comes through the profile, whatever mission exists.
- **An implementer works on a work package in a mission.** `missionType=software-dev&action=implement&profile=java-jenny`:
  the step's guidance, labelled `action`, then what the profile adds that the step does not, labelled `profile`.
