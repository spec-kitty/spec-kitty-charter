---
title: "ADR-0088: Mission-independent consultation: the ownership rule with every dimension optional"
description: "Proposed 2026-12-15. An actor consults an activation for any stated context, with no Mission required; the ownership rule gains a profile part and reports what it does not reach."
doc_status: draft
updated: 2026-12-15T00:00:00Z
decision_status: Proposed
decision_date: '2026-12-15'
type: ADR
kind: ADR
related:
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0020-offering-and-activations
  - adr/0032-steps-name-roles-and-profile-selection-order
  - adr/0078-agent-profile-selection-performer-and-effective-profile
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
  - architecture/resolution-model
  - architecture/offering-and-activation
  - api/service-contract
audience:
  - profile: governance-lead
    guidance_text: Read the decisions for what an activation answers to work outside a mission, and the questions left open at the end.
  - profile: contract-consumer
    guidance_text: Read this for how to consult an activation for work that is not a mission step, and what each part of the answer means.
  - profile: charter-service-contributor
    guidance_text: Read this before you change the ownership rule, the action-context walk or the effective reads.
---

# ADR-0088: Mission-independent consultation: the ownership rule with every dimension optional

## Status

**Proposed**, 2026-12-15. Written for Operation Open Door, an Architect commission: "the library must be useful
without requiring the borrower to participate in a Mission". The commission delegates the API shape and representation
as engineering decisions, subject to its domain semantics; this record states the choices for the operator's and the
Architect's approval.

## Context

A charter establishes a way of working for a context. Actors must be able to consult it however their work is
coordinated. Before this decision, the service answered "what applies" along one entry point only: the effective action
context, `GET …/mission-types/{missionType}/actions/{action}/context` (ADR-0018, ADR-0020 D7). A mission type that the
activation does not put in force answers nothing there, the project-wide governance included.

Two research operations of 15 December 2026 (Wayfinder PRs #57 and #58) consumed the service directly, with no Spec
Kitty CLI. Operation Bike Shed found that "work that is not a mission step gets an empty context" and named it the one
capability gap that decided the value of an activation. Operation Unencumbered Kitty reached the same reads and found
the guidance usable but sized and shaped for a mission step.

What already served mission-independent work, and is reused here unchanged:

- The **effective list** (`listEffectiveArtifacts`) answers everything in force, marked in a stated environment
  (journey 13: one project, three activities). It does not say what applies to which work: a directive scoped to one
  step reads as a project-wide one.
- **Applicability** (I-1): an environment fact (`env`, such as `activity:implementation` or `language:java`) marks
  each in-force item applicable, inapplicable or undetermined and never changes what is in force. Activities and kinds
  of work are facets packs declare; the built-in example pack declares `activity`.
- **Profile selection** by role (`selectAgentProfile`) and the **profile's governance walk** (`GovernanceWalk`,
  `getEffectiveAgentProfile`).
- The **ownership rule** of the action context (operator ruling of 2026-11-12): three passes over one listing, the
  action's walk, the mission type's scoped roots and the project-wide roots, each item labelled `appliesThrough`.
- **Enforcement** (how a directive binds), **suggestions** (material a listed artifact suggests and the activation does
  not adopt) and the **revision and governance fingerprint** pair.

## Decisions

1. **One consultation read, every dimension optional.** `GET /activations/{activationId}/guidance`
   (`getEffectiveGuidance`, scope `activation:read`) takes `missionType`, `action`, `profile`, `consult`, `env`,
   `include` and `depth`, all optional. A consultation that states nothing answers the project-wide governance in force.
   No synthetic mission or step is created or required, and the action context read stays as it is for mission work.

2. **The ownership rule, generalized, not a second mechanism.** The read runs the action context's walk with each part
   run only for a dimension it states, and adds one part. In order, over one listing, the first part to reach an artifact
   lists it:
   1. `action`: the stated action's walk (ADR-0018's five steps), when its mission type is in force;
   2. `mission_type`: the in-force directives, tactics and paradigms the stated mission type scopes, when it is in force;
   3. `profile`: the stated profile and its in-force `specializes_from` ancestors, as roots, then steps 2 to 5 from
      them, as the profile's governance walk reaches them, when the profile is in force;
   4. `project`: the in-force directives, tactics and paradigms no action and no mission type scopes, always.

   Stating a mission type in force and an action, and no profile, lists exactly the items of their action context; a
   unit test holds the two walks equal. The profile part sits before the project part because a profile is the more
   specific context; the first-reach order changes only the label, never what is listed. `appliesThrough` gains the
   value `profile`, which the action context never answers. A role is not a dimension of its own: a consumer selects a
   profile for a role (`selectAgentProfile`) and states it, so selection and consultation stay one rule each.

3. **What the stated context does not reach is reported, never listed.** Four reports keep unspecified guidance from
   being taken as binding, or as absent:
   - `scopedElsewhere`: in-force directives, tactics and paradigms every scope owner of which is an action or a mission
     type not stated (or stated and out of force), each with its owners. They are governance for that other work. The
     service does not decide whether the actor's work is that work: the consumer that takes part in it states it.
   - `unadoptedRequirements`: what a listed artifact requires and the activation holds but does not put in force,
     with what requires it. The walk lists only what is in force, so without this a requirement nobody adopted would
     vanish without a trace.
   - `notInForce`: a stated mission type or profile that the activation holds and does not put in force. Nothing is
     listed through it; the other parts answer as if it were not stated. A name the closure does not hold is 404
     (`mission_type_not_found`, `action_not_found`, `artifact_not_found`), as on the other reads.
   - `consulted`: each artifact asked by name (`consult=<kind>:<id>`) with its standing: `listed`, `suggested`,
     `scoped_elsewhere`, `in_force_unreached`, `not_in_force` (available material that binds nothing) or `not_held`
     (not available under this activation). Asking never changes the listing.

4. **Applicability, suitability, force and enforcement stay apart.** Each listed item carries `state` (adopted and in
   force or not), `enforcement` (how a directive binds, as authored) and `applicability` (whether it pertains in the
   stated environment), exactly as on the other effective reads. A suggestion is material, never governance in force.
   The read ranks nothing, filters nothing by environment and judges no work: it is deterministic, and the consumer
   interprets the guidance and exercises its discretion. Suitability (which material serves this task best) is not
   computed.

5. **Provenance.** The answer carries the activation's `revision` and `governanceFingerprint`, each item its `packId`
   and `level`, `appliesThrough`, and, for a suggestion, the edge's `when` and `reason`; `stated` echoes the dimensions
   and `environment` the facts with their origin and classification. The `ETag` digests the revision, the closure, the
   stated dimensions, the asked artifacts, the depth and the lens.

6. **Discoverable, and ordered as the action context.** The activation links the read as the templated `guidance`
   (`{?missionType,action,profile,depth}`, the same lens-free form as `effective-context`); a consultation that walks
   an action (stated, with its mission type in force) links that action's context as `effective-context`. The names
   are judged on the merged closure before the tag, and the walk runs only after a non-matching `If-None-Match`.

## Consequences

- Work outside a mission gets an answer from the activation alone: what applies project-wide, what applies to the
  profile the actor works as, how each item binds and whether it pertains, and what exists for other work.
- The empty default preset is unchanged: an activation that establishes nothing still answers nothing in force, now
  for every consultation. Establishing governance remains a curation task (Bike Shed recommendation 2).
- Material that is scoped to steps only, such as most of the built-in pack's directives, reaches non-mission work only
  through a profile that requires it or by being scoped project-wide. Packs that mean a directive for all work should
  leave it unscoped; that is pack content, in `spec-kitty-open-packs`.
- The action context and the consultation share one walk engine and one item schema; `appliesThrough` is one value
  longer (a `### Breaking` note of the 0.2 line).

## Not decided here

Left for the Architect:

1. Whether an activity (or another facet) should ever **scope** governance, not only mark its applicability. Today an
   activity marks; a directive the `implement` step scopes is not listed for an ad-hoc fix stated as
   `activity:implementation`. Mapping activities to steps would reintroduce mission semantics by another name.
2. Whether `scopedElsewhere` should also name non-root kinds (styleguides, toolguides, procedures) that only scoped
   roots reach. It names roots only.
3. Whether a role should become a dimension (consultation selects the profile itself).
4. Text search and discovery beyond titles (Bike Shed), historical revision retrieval and the empty default preset:
   not prerequisites of this decision, and not addressed.
5. The condition of a hard relation. An item a profile `requires` with a `when` (java-jenny requires DIRECTIVE_003
   "when an implementation choice departs from the plan") is listed without that condition: only a suggestion carries
   its edge's `when` and `reason`. The action context has the same gap. Carrying the reaching edge's words on every
   item is a contract change of its own, proposed as a follow-up.
6. Whether an artifact's body references (a profile's `directive-references`) should agree with its graph relations.
   In the built-in example pack they differ; pack content, for `spec-kitty-open-packs`.
