---
title: "ADR-0088: A Charter is consulted without a mission: the consultation context"
description: "Accepted 2026-12-16. One contextual resolution: mission, step, profile and circumstances combine, none required; standing is intelligible."
doc_status: active
updated: 2026-12-16T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-16'
type: ADR
kind: ADR
related:
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0020-offering-and-activations
  - adr/0078-agent-profile-selection-performer-and-effective-profile
  - adr/0082-the-domain-owns-every-graph-walk-and-ports-transform-and-interface
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - architecture/resolution-model
  - architecture/offering-and-activation
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: governance-lead
    guidance_text: Read this for what an actor outside a mission is told, and what the answer does not claim.
  - profile: contract-consumer
    guidance_text: Read this for the new read, its dimensions and the one new appliesThrough value.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a dimension to a context read or change the ownership rule.
  - profile: core-maintainer
    guidance_text: Read this for a governance read that needs no mission runtime.
---

<!-- cspell:ignore artefacts -->

# ADR-0088: A Charter is consulted without a mission: the consultation context

## Status

**Accepted**, 2026-12-16, ratified by the Architect (instruction given to the Wayfinder dispatcher session on 16
December 2026). The Architect ratified the record as amended and as it stood at `465fb2f`, including decision 4's
standing names.

Its history: **proposed** 2026-12-15 by Operation Open Door (commissioned by the Architect); **amended 2026-12-16** by
the Architect's reconciliation direction, which retained this record and its pull request (#780) and folded in a second
implementation's capabilities: one contextual resolution in which mission type, action, profile and circumstances
combine, none required. No existing answer changes its members or its values: the one change an existing consumer
sees is that `appliesThrough`, a schema the action context shares, gains the value `profile`, which the action
context never answers and which is declared as a break for a closed-enum client.

**Amended again 2026-12-16** by the Architect's decisions on the record's referrals, relayed by the dispatching
session. Standing is renamed to Wayfinder's terms in this record and its pull request ("Rename in #780 instead"); the
mapping is under decision 4, with the terms Wayfinder has no equivalent for marked for the Architect. Activity scoping
is not redesigned here: structured applicable context per artifact is #781, and the condition of a reaching relation
is #782.

It extends, and does not supersede:

- [ADR-0018](/adr/0018-action-context-read-and-seam-access-surface/) **D5** as amended on 2026-11-12 (the ownership
  rule). The rule's third part, "what no action and no mission type scopes", can now be asked without an action, and
  the rule gains one part, the stated agent profile.
- [ADR-0078](/adr/0078-agent-profile-selection-performer-and-effective-profile/): the profile's governance walk is the
  same walk. One difference: `getEffectiveAgentProfile` walks a profile whatever its state, and the consultation
  walks only a profile in force (decision 5).

## Context

A Charter is an established way of working pertaining to an organizational or operational context, made available to
the actors who work in that context (Architect, closeout decisions of 2026-12-14, Q9). How their work is coordinated
is not part of that definition. The service, however, could only say *what applies* through one route,
`…/mission-types/{missionType}/actions/{action}/context`. Operation Bike Shed (2026-12-15) ran a contributor against
the service with no CLI and no mission: its activation answered an empty context, and the assessment named this as the
one capability gap that decided the value of the activation ("contextual resolution exists only along mission type and
action").

Most of what a mission-free answer needs was already built, and the gap was narrower than it looked:

| Needed | Already there |
| --- | --- |
| What is established | The in-force resolution (`state`, `reason`), independent of any mission |
| What pertains to the circumstances | Applicability marks from `env` facets (activity, language, medium, …): applicable, inapplicable, undetermined |
| How strictly it binds | `enforcement`, a separate fact on every item |
| Declared against established context | `environment`, each fact with its origin (`established` or `request`) |
| Guidance for a profile | The profile's governance walk (`getEffectiveAgentProfile`), and role-keyed profile selection, both mission-free |
| What applies whatever the step | The ownership rule's third part: directives, tactics and paradigms no action and no mission type scopes |
| Provenance | `revision`, `governanceFingerprint`, and each item's `packId` and `level` |

The third part of the ownership rule was the missing piece: it is computed only inside an action's walk.

## Decision

1. **One contextual resolution, every dimension optional.** `getEffectiveConsultationContext`,
   `GET /activations/{activationId}/context` (scope `activation:read`, authority A4 of
   [ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/)), answers what the activation's governance says
   for the context an actor states. Its dimensions combine, and none is required:
   - the **activation**: the organizational, project or repository context whose way of working is established;
   - the **mission type** and **action** (`missionType`, `action`), when the work is a step of a mission;
   - the **agent profile** the actor works as (`agentProfile`);
   - the **circumstances** the actor states (`env`): the activity or kind of work, the language, the medium, and any
     other facet the closure declares.

   Mission participation is never a prerequisite, and no synthetic mission stands in for ordinary work.
2. **The ownership rule with its parts optional, one implementation.** An artifact in force is listed by the first part
   that reaches it, in this order over one listing; a part runs only for a stated dimension in force, and the project
   part always runs:
   - `action`: [ADR-0018](/adr/0018-action-context-read-and-seam-access-surface/)'s five steps from the stated step;
   - `mission_type`: the in-force directives, tactics and paradigms the stated mission type scopes;
   - `profile`: the stated profile and its in-force `specializes_from` ancestors as roots, then steps 2 to 5 as the
     profile's governance walk runs them ([ADR-0078](/adr/0078-agent-profile-selection-performer-and-effective-profile/));
     a term its vocabulary hop reaches is listed as its glossary context, and the profile itself is answered in
     `agentProfile`, not as an item;
   - `project`: the in-force directives, tactics and paradigms that no action and no mission type scopes, judged on the
     authored `scope` edges whether or not their owner is in force.

   `ActionContextWalk.walkConsultation` is the one walk. `getEffectiveActionContext` stays as a consumer entry point for
   a step and delegates to it with the mission type and action stated and no profile, so a consultation that states the
   same answers the same items (a unit test and a scenario hold the two equal). The one behavior the entry point keeps
   apart: for a mission type not in force it answers no items, because there is no step to run; the consultation still
   answers the other parts. `EffectiveContextArtifact.appliesThrough` gains `profile`.
3. **Contextual declarations qualify; they never establish, revoke or relax** (Architect, 2026-12-16, direction 1). An
   environment fact marks each listed item applicable, inapplicable or undetermined, and changes no item: an
   inapplicable or undetermined item stays listed and in force, and the mark is no exemption. A stated mission type or
   profile scopes what applies only if the activation has established it: one the closure holds and the activation does
   not put in force runs no part (the profile is answered in `agentProfile` with its state, the mission type is named in
   `skipped.missionTypeNotInForce`). Activities do not scope governance by authored edges in this decision; they qualify
   it through applicability conditions, which packs write.
4. **Standing is intelligible across kinds, without an inventory by default** (direction 2). One schema,
   `ArtifactStanding`, says how any artifact stands toward a consultation, in the terms Wayfinder keeps apart
   (available, selected, established, in force, applicable; Architect, 2026-12-14, Q9): `applicable`, `inapplicable`
   or `undetermined` (listed in force, by the item's applicability outcome in the stated environment),
   `available_suggested`, `in_force_elsewhere` (in force, scoped to actions or mission types not stated, with its owners
   in `scopedBy`), `in_force`, `available` or `not_available`. It answers in two places:
   - `notListed` always counts the artifacts in force no stated dimension reaches, split into `inForceElsewhere` and
     `inForce`, so an answer never passes for the whole of the governance (Architect, 2026-12-14, section 13); with
     `include=not_listed` (and the `not-listed` link) it names each with its standing;
   - `consulted` answers each artifact asked by name (`consult=<kind>:<id>`). Consulting intellectual material is not
     resolving governance: asking changes no item.

   `unadoptedRequirements` names, always, what a listed artifact requires and the activation does not adopt: small,
   and otherwise lost without a trace.

   The standings were first named in this pull request's own words; the Architect ruled to rename them to Wayfinder's
   terms before the merge. The mapping, for the Architect to confirm where Wayfinder has no equivalent:

   | Before | Now | Wayfinder basis |
   | --- | --- | --- |
   | `listed` | `applicable`, `inapplicable` or `undetermined` | *Applicable*: "particular guidance pertains to the circumstances of the work" (Q9). A listed item marked inapplicable in the stated environment does not pertain, so one word could not stay faithful: the standing takes the item's mark, as ruling D1's states do. *Inapplicable* and *undetermined* are D1's words, not Q9's |
   | `suggested` | `available_suggested` | *Available*, qualified: a listed item points to it and the activation did not adopt it. No Wayfinder term; ratified by the Architect, 2026-12-16 |
   | `scoped_elsewhere` | `in_force_elsewhere` | *In force*, qualified: it governs work the actor did not state. No Wayfinder term; ratified by the Architect, 2026-12-16 |
   | `in_force_unreached` | `in_force` | *In force*: "the established arrangement presently governs that context"; the answer does not say it applies |
   | `not_in_force` | `available` | *Available*: "intellectual material can be discovered and retrieved" |
   | `not_held` | `not_available` | Not *available* under this activation. Wayfinder has no term for the negation; ratified by the Architect, 2026-12-16 |

   *Selected* and *established* have no standing of their own: the activation records selection and establishment in
   one act, so the service cannot tell them apart (Wayfinder lists this under "Where definitions disagree").
5. **Roles inform; Charter does not assign or verify** (direction 3). A consumer that knows a role and no profile asks
   `selectAgentProfile` and states the profile it picks. Role assignment and authority verification stay outside
   Charter; the read resolves from what it is told (Architect, 2026-12-14, section 12).
6. **Authored text is not a relation** (direction 4). What an artifact's body cites by name (a profile's
   `directive-references`) puts nothing in the answer: governance is carried by the graph's relations. Where body and
   relations disagree, that is pack content to make congruent, referred to Open Packs.
7. **Four facts stay apart.** Each item carries its adoption (`state`, `reason`), its normative force
   (`enforcement`), its applicability mark and the part that listed it (`appliesThrough`). The read ranks nothing and
   emits no verdict on suitability.
8. **Deterministic resolution, not verification.** The answer is a function of the activation's revision, the closure
   (`governanceFingerprint`) and the request. The names are judged on the merged closure before the tag; the walk runs
   only after a non-matching `If-None-Match`.
9. **Discoverable.** `getActivation` links `consultation`
   (`{?missionType,action,agentProfile,consult*,env*,include*,depth}`); the consultation links `artifacts`, `not-listed`
   when it did not ask the inventory, and `effective-context`: the walked step's own context, else the mission-keyed
   read as a template.

## Contract compatibility

Against the last release candidate (`0.2.0-rc.3`), which holds none of this:

- **Added:** the operation, its parameters (`missionType`, `action`, `agentProfile`, `consult`, the consultation's
  `include`), the schemas `EffectiveConsultationContext`, `ConsultedAgentProfile`, `ArtifactStanding`,
  `NotListedSummary` and `UnadoptedRequirement`, the `consultation` link on an activation and the `not-listed`
  relation.
- **Breaking for a closed-enum client:** `EffectiveContextArtifact.appliesThrough` gains `profile`. The action context
  never answers it. Recorded under `### Breaking` of the 0.2 line (ADR-0022 allows a 0.x minor to break).
- **Unchanged:** `getEffectiveActionContext` on the wire. Its implementation now delegates to the shared walk.
- Within this unreleased work, the standings and the `notListed` counts are renamed to Wayfinder's terms (decision 4),
  so no deprecation window applies. The first proposal's `inForceNotListed` (an exhaustive list on every answer) is replaced
  by `notListed`, and a parallel `/guidance` read that was prototyped alongside is not added. No released contract
  carried either.

## Consequences

- An actor with a token and an activation id gets applicable governance in one call, with bodies when it asks
  `include=body`, whether or not it takes part in a mission, and with its mission step and profile combined when it does.
- An activation whose directives are all scoped by missions answers few items to work outside a mission, and counts the
  rest as in force elsewhere. That is a true statement about the material: governance meant for ordinary work must be
  authored unscoped, or reached from a profile. Open Packs is read against that (see "Referred").
- A styleguide, toolguide, procedure or skill in force is listed only when something listed requires or suggests it,
  as in the action context; otherwise it is counted as in force.

## Alternatives considered

- **Two reads with parallel semantics** (the first proposal: a mission-free read beside the mission-keyed one). Rejected
  by the Architect's reconciliation direction: one resolution, existing operations as entry points.
- **A separate `/guidance` read** with every dimension optional (prototyped in parallel). Its semantics are kept here;
  the route is not, so the contract has one consultation read.
- **An exhaustive list of what is not listed on every answer.** Rejected: ordinary consumption should not pay for an
  inventory. Counts plus inspection on request meet section 13 of 2026-12-14.
- **Answer from the effective list alone**, **recipes as mission types**, **scoring**: rejected as before (no step
  ownership in the list, no synthetic missions, no centralized judgement).

## Not decided here

- **An activity that scopes governance by an authored edge**, as an action scopes it. Direction 1 permits qualifying
  scope; this record qualifies through applicability conditions only. The Architect ruled (2026-12-16) that applicable
  context is to be modelled per artifact in a structured, deterministic way, kept apart from activation filtering, with
  the client following `_links` as the alternative: #781. No request-time scoping is added here.
- **A role as a dimension the consultation resolves itself**, beyond direction 5's composition.
- **The condition of a hard relation:** an item a profile `requires` with a `when` is listed without that condition;
  only a suggestion carries its edge's words. The action context shares the gap. Referred as #782.
- **Text search** and **help in establishing an activation** (Bike Shed).

## Referred

- **Charter:** governance artifacts activatable and in force project-wide on their own, without a mission-step scope
  (#783, the Architect's reframing of "ordinary work gets no governance"); structured applicable context per artifact
  (#781); the condition of a reaching relation (#782).
- **Open Packs:** reconcile what profiles require with what the presets adopt (open-kitty/open-packs#406); profile
  bodies reference no other artifacts, relations carry them (open-kitty/open-packs#407; the Architect: "edges are
  authoritative, bodies shouldn't reference other artefacts"). Evidence:
  `docs/plans/engineering-notes/open-door-open-packs-evidence-2026-12-16.md`.
- **Wayfinder:** the Charter domain pages may state that contextual resolution combines mission, profile and
  circumstances and presupposes none of them, citing this record.
