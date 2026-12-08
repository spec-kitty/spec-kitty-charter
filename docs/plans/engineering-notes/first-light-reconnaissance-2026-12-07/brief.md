---
title: "First Light reconnaissance: brief, scope and direction"
description: The brief, scope, direction, pinned baseline and evidence labels of the First Light reconnaissance of Charter and Open Packs and its architectural assessment.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/first-light
  - plans/charter-delivery-2026-12-01
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence
audience:
  - profile: governance-lead
    guidance_text: Read this for what the reconnaissance was asked to establish, what it was not allowed to do, and how to read its evidence labels.
  - profile: charter-service-contributor
    guidance_text: Read this for the pinned baseline every finding was measured against, before you act on a finding.
---

# First Light reconnaissance: brief, scope and direction

**Status: investigation note, not a decision.** It records how the reconnaissance was
commissioned and bounded. The planning authority remains the
[Charter delivery plan](/plans/charter-delivery-2026-12-01/) (slices M1 to M6). No
[decision record](/adr/) is created or changed by this note.

## Why this undertaking exists

It is separate from [First Light](/plans/first-light/) itself, the planned operational experiment in
which each person runs their own charter service. The reconnaissance borrows the name because it
feeds that experiment's decisions, and it does not report on the experiment.

This reconnaissance asks whether Charter, served by this repository's service and fed by the open packs,
lets an independently motivated undertaking select, adapt, extend and consume shared guidance
without maintaining its own duplicate library of guidance. It uses one concrete consumer as its
reference case: the ways of working that Wayfinder ratified on 2026-12-05
(`spec-kitty/wayfinder`, `docs/operations/ways-of-working.md` at commit `16bd52ea`).

Wayfinder discussed capabilities, not a wish list of pack content. The ratified page is a
reference case for assessing Charter's expressive, compositional, governance and consumption
capabilities. Reproducing Wayfinder's documentation as a parallel set of charter artifacts is not
the objective. The intended outcome is a reusable Charter capability that serves independently
motivated undertakings.

## The two stages

1. **Consumer reconnaissance.** It ran in December 2026, was accepted by the requester as research input (not ratified), and was
   revised twice after review. It looks at composition of the ratified practices, the continuity of
   authoring resources, consumption without core, adoption and activation, governance semantics, and
   preference elicitation. The consolidated result is
   [Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/).
2. **Architectural adequacy assessment.** Four parallel assessments against one pinned baseline,
   then a [synthesis](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/):
   - [A1, service API adequacy](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a1-service-api-adequacy/);
   - [A2, graph walkers and operation-specific relationship interpretation](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships/);
   - [A3, the existing creeds-and-values design](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values/);
   - [A4, interview-generation capability and responsibility allocation](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a4-interview-generation/).

**Scope interpretation.** The four assessment titles came with the authorization. The scopes used
are the ones those titles name, stated at the top of each assessment. Where the commissioning
specification said more, that text was not available when the assessments ran, and the reader
should treat any difference as a gap in this note, not as a decision.

## Direction that bounded the work

The architectural direction of 2026-12-05 (Wayfinder `docs/context/architect-direction-2026-12-05-charter-undertaking.md`)
and the requester's written dispositions of the reconnaissance (2026-12-06, including its clarification
of the undertaking's intent) set these rules. They are paraphrased here, and the sources
are authoritative:

- Respect the compositional design. Investigate the existing composition and resolution semantics
  before claiming a capability gap. Distinguish what the model can express from what is implemented
  and from what the shipped offering contains.
- Diagnose friction before prescribing remediation. Check that an interpretation is faithful
  before treating friction as a model or implementation deficiency.
- Do not use the limits of the legacy core CLI as evidence against the charter service.
- Semantic fidelity means preserving the intended meaning, applicability and obligations, not
  reproducing text.
- A missing offering counterpart is not automatically a content gap. A limit in composition must
  not be disguised as an offering-content problem by restating guidance locally.
- Authoring resources and their distribution stay distinct from normative governance.
- Proposed state, adoption and ratification stay in the consumer's own records provisionally.
  [ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/) and
  [ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/)
  stand as accepted. Pin honoring remains a justified gap.

**Not authorized:** implementation, content authoring, restoration of authoring resources, new
integration work, architectural changes, activation of any candidate composition as a consumer's
governance, and new accepted ADRs.

## Pinned baseline

| Item | Value |
|---|---|
| spec-kitty-charter | `main` at `80f820fa` (2026-12-05). Contract `0.2.0-SNAPSHOT`: 71 paths, 79 operations |
| Service build | built from `80f820fa`; byte-reproducible. The jar's sha256 (`42c11744…a26f57`) matches the [First Light](/plans/first-light/) R6 baseline jar, but the open-packs commit differs from R6's (`1c8959f2`), so these findings are not observations on the R6 baseline |
| Latest service release | `service-v0.1.0-rc.3` (2026-11-20), used only where a finding is marked as holding on rc.3 |
| spec-kitty-open-packs | `main` at `88c38e6b` (2026-12-03); its `charter.lock.yaml` pins charter `acb4b140` |
| Wayfinder | `main` at `16bd52ea`; the ratified ways-of-working page is the reference case |

Every service instance ran on loopback, from a scratch configuration directory, with a scratch
bearer token, and was stopped afterwards. No repository other than this one was changed.

## How to read the evidence labels

Every assessment labels each finding with one of these:

| Label | Meaning |
|---|---|
| Historical evidence | Recovered from history or earlier records; describes the past, not `80f820fa` |
| Current implementation | Observed by executing the `80f820fa` build, or read in its source at that commit |
| Intended architecture | Stated by an accepted ADR or an architecture page |
| Hypothesis | An inference or a candidate explanation not yet confirmed |
| Proposed change | A candidate change. It is never authorized by this note |

The consumer reconnaissance used an earlier labeling scheme: observed, source-supported,
documented intent, inference and unresolved hypothesis. The two schemes map one to one, in that
order.

## Limits

- One investigator per assessment. The consumer composition matrix had one independent review,
  recorded in [Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/).
- macOS was not exercised.
- One upstream source repository for authoring-resource history was not accessible.
