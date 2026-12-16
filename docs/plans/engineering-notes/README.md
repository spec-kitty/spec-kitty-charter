---
okf_version: "0.2"
title: Engineering notes
description: Point-in-time engineering assessments and findings, dated, that feed decisions and issues rather than state conventions in force.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Hub
audience:
  - profile: charter-service-contributor
    guidance_text: Read a note for the evidence behind a recommendation; the decision it feeds lands in an ADR or an issue.
  - profile: governance-lead
    guidance_text: Read these for dated assessments and the operator rulings recorded in them.
---

# Engineering notes

Dated, point-in-time assessments. Each note records what was measured, on which revision, and what
it recommends. Decisions it feeds land in a [decision record](/adr/) or an issue. A note's
measurements are not updated as the code moves on; a later assessment gets its own note. A note may
carry dated clarifications, marked with their date, that correct a reading of its findings.

<!-- cspell:ignore Workstream -->

- [Decision brief: a role pinned to a human profile, 2026-12-12](/plans/engineering-notes/adr-0078-d4-decision-brief-2026-12-12/) —
  what ADR-0078 decision 4 guarantees for a role pinned to a human-performed profile, the service's behavior with
  a reproduction (a human refinement is dropped, an agent refinement takes the role), and the options for #707 and #713.
- [Journey scenario qualification, 2026-12-12](/plans/engineering-notes/journey-qualification-2026-12-12/) — each
  `@WIP` user-journey scenario run against the service at `914d0e6`: 11 pass and lose the tag, 7 are gaps or need a
  ruling (one defect, #707), 9 are wrong against an accepted record with a correction proposed, and 1 cannot run here.
- [Test suite assessment, 2026-11-03](/plans/engineering-notes/test-suite-assessment-2026-11-03/) —
  how good the test suite is against the packs' testing rubric, and the five weaknesses ranked by
  risk. It also gives the SonarCloud recommendation (nightly, report-only) and the operator's rulings.
- [Code and test suite quality assessment, 2026-11-12](/plans/engineering-notes/code-and-test-quality-assessment-2026-11-12/) —
  the 2026-11-03 assessment re-run nine days on, plus a production-code lens: six test gaps proved by
  planted breaks, the slow and timing-sensitive tests, the code hotspots, and four questions for the operator.
- [Codebase assessment, 2026-11-20](/plans/engineering-notes/codebase-assessment-2026-11-20/) — where change
  concentrates and how costly those places are to change, with a lens each on hotspots and churn, design, tests and static
  analysis, what moved on the 2026-11-12 top 5, and the actions ranked with their issues. Its summary is the
  [codebase health page](/plans/codebase-health-2026-11-20/).
- [Codebase assessment delta, 2026-11-25](/plans/engineering-notes/codebase-assessment-delta-2026-11-25/) — what
  moved in the 109 commits after the 2026-11-20 assessment: one new contract defect, the hotspots that grew, the nightly
  checks that got worse, and the progress of each of the ten ranked actions.
- [Service usability run, 2026-11-09](/plans/engineering-notes/service-usability-run-2026-11-09/) — how
  ready the service is for core. It registers the open-packs, activates this repository's charter, and reads a profile, its
  guidance and a mission. It gives the gaps with their issues and the recommended order of the next work.
- [Service usability run, 2026-11-10: mission types](/plans/engineering-notes/service-usability-run-2026-11-10-mission-types/) —
  a client that starts at the API root reaches `software-dev`, its 13 steps, its 5 step contracts and its skeletons,
  from the pack and under an activation. It is the proof of SC-001 of the mission type reads (#99).
- [Service usability run, 2026-11-12: the slice B pin](/plans/engineering-notes/service-usability-run-2026-11-12-slice-b-pin/) —
  at open-packs `1692a3b`, `internal` and `qa` register as they are and the run passes all 146 hops (#466).
- [Open-packs drift watch research, 2026-11-13](/plans/engineering-notes/open-packs-drift-watch-research-2026-11-13/) —
  why the drift watch (#509) stays red on `main` after #545, where its design leaks, what gates what across
  charter and open-packs, and the operator's rulings on each recommendation.
- [Routing survivor triage, 2026-11-25](/plans/engineering-notes/routing-survivor-triage-2026-11-25/) —
  the verdict on every `:routing` survivor after #655: eight killed by strengthened tests, five equivalent.
- [Mutation testing no-report research, 2026-11-13](/plans/engineering-notes/mutation-testing-no-report-research-2026-11-13/) —
  why each red mutation run since 2026-11-10 left a module with no report, what main already fixes,
  and the failure class still open: a `test` system property PIT's minion never receives (#461).
- [CI dependency resolution research, 2026-11-18](/plans/engineering-notes/ci-dependency-resolution-research-2026-11-18/) —
  why CI builds failed on Maven Central HTTP 429, why the Gradle cache did not prevent it, what each remedy costs
  (ADR-0079), and the prebuilt Linux build image tracked in #596.
- [Activation authority and live governance, 2026-12-01](/plans/engineering-notes/activation-authority-reconciliation-2026-12-01/) —
  where the accepted records differ from the Architect's direction of 2026-12-01 on who holds the authoritative active
  charter and on live governance, classified record by record, with the affected contract and docs, the Proposed
  ADR-0084 and ADR-0085, and the in-flight work to continue, narrow or pause.
- [First Light reconnaissance, 2026-12-07](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/) — what
  Charter and the open packs offer an independently motivated undertaking, measured on `80f820fa` with one consumer's
  ratified ways of working as the reference case: consumer evidence, four architectural assessments (service API, graph
  walkers and relationship interpretation, creeds and values, interview generation) and a synthesis with the decisions
  they request.
- [E4: values, creeds and organizational principles, 2026-12-12](/plans/engineering-notes/e4-values-and-creeds-2026-12-12/) —
  the recovered values and creed design (ADR-0014, ADR-0028, ADR-0045, epic #16, A3, the Architect's directions of
  8 and 12 December), its intended semantics, the deterministic calculations Charter may serve, scenarios,
  requirements, candidate designs, dependencies and the original decisions (their referral superseded; V-B and V-D since ruled). Candidate, not a decision.
- [E4: worked scenarios for decisions DR-1 to DR-9, 2026-12-12](/plans/engineering-notes/e4-decision-scenarios-2026-12-12/) —
  one short scenario per E4 decision, the recommended option against its main alternative, with the evidence, for
  the next decision round.
- [Open Door: the consultation context over Open Packs content, 2026-12-16](/plans/engineering-notes/open-door-open-packs-evidence-2026-12-16/) —
  what the reconciled consultation answered over the 19 Open Packs packs, and what the material says about ordinary work.
- [E4: values and creeds worked through the book project, 2026-12-12](/plans/engineering-notes/e4-book-project-worked-example-2026-12-12/) —
  how values and creeds inform establishment and consultation for the COBOL-to-Java book, shown by a deterministic
  reference calculator (`scripts/analysis/values/`) over real artifacts, with the one consolidated values referral.
- [E4: knowledge, composition and delegated judgment, 2026-12-12](/plans/engineering-notes/e4-knowledge-composition-2026-12-12/) —
  Charter's kinds, relationship grammar and add-relationship operation against K4's distinctions, a five-pack
  composition with adopter-added edges run on a local build, the test-first reach into documentation work, and
  batched referrals. Evidence: [the run's transcripts](/plans/engineering-notes/e4-knowledge-composition-evidence-2026-12-12/).
- [E4: revised assessment of values, creeds, principles and paradigms, 2026-12-12](/plans/engineering-notes/e4-revised-assessment-2026-12-12/) —
  the V-B and V-D rulings recorded; creeds and value assessments reassessed with Principle, Paradigm and K4's design
  transfer as invariants rather than representations; and the incremental interview recovered and run through the
  book project. Pending with the Architect: V-A, V-C (as invariants), I-A and P-1 to P-3.
- [Open Book, Workstream D: decisions on relationships, values, interview, principles and contracts, 2026-12-13](/plans/engineering-notes/open-book-d-discussion-package-2026-12-13/) —
  one discussion package for the Architect and K4: replacement versus conditional specialization and E8's R1 to R3,
  V-A, V-C, I-A, P-1 to P-3, U-1's content referrals, Principle and Paradigm compared on real artifacts, and the
  collaboration contracts.
- [Reviewable governance, version selection, and governance mechanisms: findings, 2026-12-12](/plans/engineering-notes/n1-n3-j4-findings-2026-12-12/) —
  findings on N1 (no activation history, attribution or proposals), N3 (one version per pack, so a pin can stop
  holding, signalled but not gated; publication is adoption by default) and J4 (a lock implies an obligation; governing presets bind by
  inclusion; requirement kinds are declared but not consumed in Core), with the decisions each needs.
- [The Charter ecosystem: design, domain model, and gaps, 2026-12-12](/plans/engineering-notes/charter-ecosystem-journeys-gaps-2026-12-12/) —
  the intended ecosystem and domain model from the Architect's rulings D1 to D10 and the transfers recorded by K4, the Wayfinder debrief "Capability before integration" of 2026-12-12; the as-is CLI
  charter journeys with source files; how Charter and a consumer would carry each (preserved, preserved differently,
  gap or retired pending decision); and the service's present weaknesses and open decisions.
- [Open Book C: practical consumption with real content, 2026-12-13](/plans/engineering-notes/open-book-c-practical-consumption-2026-12-13/) —
  five scenarios read through the service against real Open-Packs content (test-first on a book, a pin with a
  conditional overrider, review corroboration, unspecified and none-declared allowances, two independently published
  offerings), separating what the model can state, what the service serves and what an actor can act on.
