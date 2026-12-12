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
- [Charter release readiness, 2026-12-12](/plans/engineering-notes/charter-release-readiness-2026-12-12/) — what
  remains to qualify Charter as an independently useful service: the release line, milestones and decisions, the
  verification evidence, deployment, revision handling, the known defects, and the blockers for rc.4 separated from
  future capabilities.
- [Identifier collision (#704), 2026-12-12](/plans/engineering-notes/identifier-collision-c1-2026-12-12/) — ruling C-1:
  the collision is an incompatibility of composition, not a breach of a global identity guarantee, so registration
  keeps letting valid packs coexist and the fix belongs in the reads that compose every configured pack.
- [Token reshape (#127), 2026-12-12](/plans/engineering-notes/token-reshape-c3-2026-12-12/) — ruling C-3: the proposed
  scope of each of the 79 operations, the authentication scenarios a scoped bearer must meet, and who must change what.
  A proposal; nothing is implemented.
- [rc.4: the O2 gate, #706 and the known limitations, 2026-12-12](/plans/engineering-notes/rc4-gate-advisories-limitations-2026-12-12/) —
  the open-packs release gate defined precisely and run green on `main`, what #706 adds against the guarantees that
  already exist, and the limitations an rc.4 states.
- [The 0.x compatibility policy, 2026-12-12](/plans/engineering-notes/compatibility-policy-0x-2026-12-12/) — what the
  contract's compatibility gates enforce today, why they already let an unwired 0.x contract break with a Breaking
  entry, the obsolete wording to update, and the validation that stays.
- [The rc.4 limitations reassessed, 2026-12-12](/plans/engineering-notes/limitations-reassessed-2026-12-12/) — L1 to
  L22 classed against intended capability as a domain decision, an engineering defect or acceptable for now, with the
  three new referrals batched and the defects in the order they are taken up.
