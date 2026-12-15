---
okf_version: "0.2"
title: Consult an activation without a mission
description: A new read answers what an activation establishes for any stated context, a profile, an activity or a mission step, none required, and reports what it does not reach.
doc_status: active
updated: 2026-12-15T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0088-mission-independent-consultation
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: contract-consumer
    guidance_text: Read this if your client consults a charter for work that is not a mission step, or reads appliesThrough.
  - profile: governance-lead
    guidance_text: Read this for what an actor outside a mission is now told by the activation you establish.
---

# 2026-12-15 — Consult an activation without a mission

**An actor can now ask an activation what governs its work without taking part in a mission:
`GET /activations/{activationId}/guidance` ([ADR-0088](/adr/0088-mission-independent-consultation/), Operation Open
Door).**

- **Every dimension is optional.** State a `profile`, environment facts (`env=activity:review`), a `missionType` and
  `action` when the work is a mission step, and artifacts to ask about by name (`consult=<kind>:<id>`). Stating nothing
  answers the project-wide governance in force.
- **One rule, generalized.** The answer is the action context's ownership rule with each part optional and a profile
  part added. Each item says why it is listed (`appliesThrough`: `action`, `mission_type`, `profile` or `project`) and
  keeps adoption, enforcement and applicability apart, as every effective read does. A mission step stated alone lists
  exactly its action context.
- **What is not reached is said, not hidden.** `scopedElsewhere` names governance in force for steps or mission types
  not stated, `notInForce` a stated profile or mission type the activation does not adopt, and `consulted` the
  standing of each asked artifact, from `listed` to `not_held`.
- **Breaking for strict clients:** `appliesThrough` gains `profile` (the action context never answers it), and an
  activation links the read as `guidance`. Regenerate a client with a closed enum.

[Consult a charter without a mission](/guides/consult-a-charter-without-a-mission/) shows the reads.
