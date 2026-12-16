---
okf_version: "0.2"
title: A Charter can be consulted without a mission
description: A new read, the consultation context, answers what an activation's governance says to an actor who states a profile and its circumstances and no mission type or step.
doc_status: active
updated: 2026-12-15T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0088-a-charter-is-consulted-without-a-mission
  - guides/consult-a-charter-without-a-mission
  - architecture/resolution-model
audience:
  - profile: contract-consumer
    guidance_text: Read this for the new read and the one new appliesThrough value.
  - profile: governance-lead
    guidance_text: Read this for what an actor outside a mission is now told.
  - profile: charter-service-contributor
    guidance_text: Read this if you change a context read or the ownership rule.
---

# 2026-12-15 — A Charter can be consulted without a mission

**`GET /activations/{activationId}/context` answers what applies to an actor who states no mission type and no step**
([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/); Operation Open Door).

- **Why.** The service could say what applies only for a step of a mission type. Work outside a mission got an empty
  context (Operation Bike Shed, 2026-12-15).
- **What it answers.** One contextual resolution: state a mission type and step, a profile, your circumstances, or
  none of them, and they combine. Each item says which part reached it first (`action`, `mission_type`, `profile`,
  `project`) and keeps its state, its `enforcement` and its applicability mark apart. A stated step with no profile
  answers its action context.
- **What it does not hide.** `notListed` counts what is in force and not reached, and names it with its standing on
  request (`include=not_listed`); `unadoptedRequirements` names what a listed item requires and the activation does not
  adopt; `consult=<kind>:<id>` answers any artifact's standing. A profile or mission type that is held and not in force adds
  nothing, and the answer says so.
- **What is reused.** The in-force resolution, the applicability marks, the profile walk and the ownership rule are the
  existing ones; the mission-keyed read, `getEffectiveActionContext`, delegates to the same walk and is unchanged on the
  wire.
- **For a client.** One new operation, the schemas `EffectiveConsultationContext`, `ConsultedAgentProfile`,
  `ArtifactStanding`, `NotListedSummary` and `UnadoptedRequirement`, the value `profile` on
  `EffectiveContextArtifact.appliesThrough`, and the links `consultation` and `not-listed`. A client with a closed
  `appliesThrough` enum regenerates it. [Consult a Charter without a mission](/guides/consult-a-charter-without-a-mission/) shows the read.
- **Not done.** The mission-keyed read does not take `agentProfile`; a consumer in a mission reads the step's context
  and the effective profile. ADR-0088 recommends adding it and leaves it to the Architect.
