---
okf_version: "0.2"
title: "Charter delivery after First Light, 2026-12-01"
description: Six delivery slices from First Light to a useful, dependable, composable Charter, with reuse, dependencies, completion criteria, decisions and the first to dispatch.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/first-light
  - plans/first-light-2026-12-01
  - plans/release-candidates-2026-11-25
  - plans/open-questions
  - adr/0033-local-active-charter-is-source-of-truth
  - adr/0070-charter-tests-own-example-packs-not-open-packs-content
audience:
  - profile: governance-lead
    guidance_text: Decide the questions in section 6, then dispatch the Missions of section 7; this page builds and ratifies nothing.
  - profile: charter-service-contributor
    guidance_text: Take your Mission's scope, reused issues and completion criteria from section 2 before you specify it.
---

<!-- cspell:ignore Pragmatic Wayfinder wayfinder -->

# Charter delivery after First Light, 2026-12-01

This plan turns two sources into six delivery slices, M1 to M6: four Missions (M1, M2, M4, M6), a release Op (M3) and a
usage review (M5). It draws on:

- the Architect's direction of 2026-12-01, given in Wayfinder
  ([spec-kitty/wayfinder#6](https://github.com/spec-kitty/wayfinder/pull/6)): the strategic direction, the Charter
  integration dependencies, the composition experiment and ADR-0004;
- the [First Light](/plans/first-light/) findings.

Each slice delivers a capability someone can use, removes an obstacle to practical use, or produces evidence that
a later decision needs. This page is a plan only. No Mission starts and no decision is ratified until the operator
approves it.

The plan restates none of the Wayfinder material and does not wait for it to land. It applies ADR-0004 as it
stands:

- every Mission plans from the intended Charter contract;
- a consumer adapts to that contract;
- no Mission needs compatibility with core rc9 (ADR-0004 A4; First Light R2, as the operator answered it).

## Terms and goals

The goals come from the dispatch brief of 2026-12-01:

- (a) compatible Charter and Open Packs distributions;
- (b) a stable, independently usable Charter service release candidate;
- (c) guidance that people and agents can consume easily;
- (d) practical use of Charter in a meaningful undertaking;
- (e) a first automated integration, as soon as responsibly possible.

| Term | Meaning |
| --- | --- |
| First Light | A standalone experiment of 2026-12-01: each person runs their own Charter service, built from `main`. |
| I0 to I3 | First Light's increments: readable pack content (I0), a personal start script (I1), an agent read script (I2), fixes from use (I3). |
| R1 to R6 | The operator's rulings on First Light, restated in [First Light](/plans/first-light/) and the S1 plan. |
| S1 plan | [First Light, S1 plan](/plans/first-light-2026-12-01/): the I1 and I2 plans, with their acceptance items. |
| The experiment | Wayfinder's manual composition experiment. It does a real piece of work, the commissioned article "When Local Success Produces Systemic Failure", taking each step's guidance from Charter. |
| D-14 | Wayfinder's open decision "which consumer integrates first". |
| Harness Adaptation | Expressing guidance in the form a particular agent tool needs. Where Charter's serving stops and it starts is not drawn yet. |

## 1. The state on 2026-12-01

The values below were checked in this session. This session can read open-packs only through git, not its issues.
The open-packs issue states therefore come from its git history and from this repository's records.

| Subject | State |
| --- | --- |
| Pack content (I0) | [spec-kitty-open-packs#361](https://github.com/spec-kitty/spec-kitty-open-packs/pull/361) is on open-packs `main`, rebased as `a4292038`, with head `1c8959f2`. Its pack directories equal #361's head `e64ab36b`. pack-doctor from charter `acb4b140` validates them with `--round-trip --full`: 0 violations over 19 packs. PR #691, still open, moves the First Light baseline to that commit. |
| Charter distribution | No release of current `main` exists. The last tags are `service-v0.1.0-rc.3`, `contract-charter-v0.2.0-rc.3` and `contract-packs-v0.1.0-rc.2`. The rc.4 proposal ([Next release candidates](/plans/release-candidates-2026-11-25/), from merged PR #666) is gated on [spec-kitty-open-packs#343](https://github.com/spec-kitty/spec-kitty-open-packs/issues/343) being green against `main`. The R6 jars are byte-reproducible (PR #691). `main` has moved 9 commits since `acb4b140`: First Light docs, Op records and mutation-testing build logic (#686). None of them changes what the jars are built from. |
| open-packs distribution | No release since `v0.1.0` (2026-10-17), which predates the cutover. `release.yml` publishes per-pack archives with their sha256 on a final `vX.Y.Z` tag; it refuses pre-release tags. `charter.lock.yaml` pins charter commit `f6f21e4c` with an empty `release_tag`, because no `service-v*` release carries pack-doctor yet. The #343 follow-up is unlanded on `feat/pack-doctor-charter-main`: it pins `acb4b140`, is based on #361's pre-merge head, and conflicts with open-packs `main`. |
| Personal start (I1) and agent read (I2) | Planned in the S1 plan, sections 4 and 5, and awaiting operator approval. Nothing is built: `scripts/first-light/` does not exist, and no issue tracks them. |
| Read API | Already enough for guidance consumption: what is in force, the context for an action, effective reads with pack, level and reason, references, and profile selection. No MCP code exists (open question 7; R4). |
| Where activations are stored | The service stores its own activations under `<config-root>/activations/<id>/activation.json`. No service code reads a project's `activation.yaml`. ADR-0033 decisions 7 and 8 (side-by-side versions, the outdated notice) are not built. |

## 2. The slices

The numbers name the slices, not an order. Section 3 gives the order.

### M1. Personal start on a paired distribution

**Capability:** a person starts their own Charter service from a known pair of builds in a few minutes, and their
tools find it without being told a port. This is First Light I1, toward goals (a) and (b).

- **Precondition:** PR #691 has merged, so that S1 section 4 names open-packs `main` `1c8959f2`.
- **Scope:** S1 section 4 as restated by PR #691, with two additions.
  - **First work package: the `~/.charter` interface.** M2 reads it, so it is fixed and merged first:
    - `pid` holds the JVM's pid, not a wrapper's;
    - `port` and `pid` each hold one decimal integer and a newline;
    - `jar` holds the service jar's path, which the read script uses as `CHARTER_JAR`.
  - **A baseline check.** At its start commit, the Mission rebuilds the jars and compares their sha256 with R6. If
    they match, R6 stands. If not, it records a new baseline in [First Light](/plans/first-light/), with its date.
- **Distribution:** nothing needs hosting. The jars are byte-reproducible, so each user builds them from the named
  commit and checks the sha256 the quickstart gives.
- **Reuses:**
  - the S1 plan, section 4, and R5 as PR #691 restates it;
  - [#207](https://github.com/spec-kitty/spec-kitty-charter/issues/207),
    [#211](https://github.com/spec-kitty/spec-kitty-charter/issues/211),
    [#212](https://github.com/spec-kitty/spec-kitty-charter/issues/212) and
    [#214](https://github.com/spec-kitty/spec-kitty-charter/issues/214), folded into the quickstart or pointed at
    from it, as the First Light issue dispositions say;
  - [#349](https://github.com/spec-kitty/spec-kitty-charter/issues/349), whose risk the quickstart states.
- **Done when:**
  - the `~/.charter` interface is documented in the quickstart;
  - every S1 section 4 acceptance item is run and recorded in the pull request, with macOS as decision O4 rules;
  - the First Light baseline names one charter build, by sha256, and open-packs `1c8959f2`;
  - a reader who follows the quickstart reaches `/info` 200 and an activation over `built-in`.
- **Guard:** the quickstart says the service holds each activation. It presents no local file as the record
  (section 5).

### M2. Guidance reads for agents and people

**Capability:** an agent, or a person at a terminal, reads five things through one read-only script, and is told
when the governance in force has changed. This is First Light I2, toward goal (c). The five reads:

- the governance in force;
- the context for a task;
- an artifact, with its text;
- a role's profile;
- why an artifact applies.

- **Starts when** M1's interface work package has merged. It lands after M1, the order S1 section 6 sets.
- **Scope:** S1 section 5 as written. The fingerprint is a change signal, not update semantics. One addition: a
  readable mode, so a person can read the same answers without `jq`.
- **Reuses:**
  - S1 section 5;
  - [#73](https://github.com/spec-kitty/spec-kitty-charter/issues/73), as `Refs`, not `Closes`;
  - open question 7.

  [#217](https://github.com/spec-kitty/spec-kitty-charter/issues/217) and
  [#223](https://github.com/spec-kitty/spec-kitty-charter/issues/223) stay deferred behind this minimal interface,
  as the First Light dispositions say.
- **Done when:**
  - every S1 section 5 acceptance item is recorded;
  - each subcommand's JSON validates against an output schema documented beside the script;
  - the quickstart shows the readable mode of each subcommand.
- **Not in scope:** an MCP adapter and an agent skill; both are M5 candidates. Whether a reader needed knowledge of
  one particular agent tool is recorded by the experiment, not judged here.

### M3. Paired release candidate

**Capability:** a released Charter service, with pack-doctor, paired with a released open-packs distribution that
is proven against it. This delivers goal (a) by release rather than by commit, and goal (b) once decision O6 is
taken.

- **How it runs:** as the documented release procedure, an Op, not a full Mission cycle, in the order given in
  [Next release candidates](/plans/release-candidates-2026-11-25/), "Order of the release".
- **Why it matters:** no `service-v*` release carries pack-doctor yet. Until one does, open-packs can pin only a
  charter commit. ADR-0070's intent is that open-packs proves its content against a pinned charter release.
- **Open-packs steps**, run by open-packs' own sessions:
  1. Rebase the #343 follow-up onto `1c8959f2`. Run it at the head of the release pull request: the release pull
     request only changes versions and changelogs, so that tree is the one released.
  2. After the service tag publishes, open a pin pull request that names `service-v0.1.0-rc.4` and its digests.
  3. Cut a final `vX.Y.Z` tag after that pull request lands (decision O5).

  The remainder of [spec-kitty-open-packs#358](https://github.com/spec-kitty/spec-kitty-open-packs/issues/358)
  and #343 carry this work. A new draft issue is written only if neither can.
- **Reuses:**
  - the release-candidates plan;
  - [#468](https://github.com/spec-kitty/spec-kitty-charter/issues/468) and
    [#45](https://github.com/spec-kitty/spec-kitty-charter/issues/45), as `Refs`; their finals stay open;
  - [#549](https://github.com/spec-kitty/spec-kitty-charter/issues/549), one pack-validation module on the kernel
    vocabulary, packaged as pack-doctor, and its child
    [#632](https://github.com/spec-kitty/spec-kitty-charter/issues/632), the cross-pack rules open-packs still runs in
    Python (R3).

  [#196](https://github.com/spec-kitty/spec-kitty-charter/issues/196), the tag ruleset, is needed only before a
  final tag.
- **Done when:**
  - the three rc.4 tags are published, with the pack-doctor jar;
  - the release notes state First Light's limitations: limitation 1 as PR #691 restates it, and limitation 2;
  - open-packs `charter.lock.yaml` names `service-v0.1.0-rc.4` and its digests;
  - an open-packs release tag validates with that jar at 0 violations;
  - the M1 quickstart, run on the released jars and that tag, passes the S1 section 4 smoke run;
  - for goal (b): decision O6 is ruled (met: ADR-0086 accepted, 2026-12-12).

  Only the quickstart criterion follows M1.

### M4. A composed charter for the undertaking

**Capability:** a person or agent who works on the commissioned article gets guidance composed from existing packs
plus one small undertaking pack. This is goal (d), on Charter's side; Wayfinder keeps the experiment's plan and its
record.

- **Scope:**
  - **One small pack** that holds only what the article needs: its objectives, its editorial standard, its
    terminology and the obligation that must hold throughout. The Architect gives the content (decision A2).
  - **Reuse, not duplication.** The pack builds on open-packs `foundation`, `architecture` and `writing` (3.8.0)
    and repeats none of their content.
  - **Check and registration.** It is checked with `pack-doctor validate --round-trip --full`, registered through
    the filesystem source, and given one activation for the article.
  - **Optional step contexts.** If the Architect wants a context read for each step, the pack adds a minimal
    `mission_type` with one action per article step. It is marked as provisional scaffolding for the experiment,
    not a lifecycle.
- **Reuses:**
  - the open-packs packs above and the `pack-authoring` pack;
  - [Compose packs](/guides/compose-packs/) and [Check packs](/guides/check-packs/);
  - ADR-0073.
- **Done when:**
  - the pack validates at 0 violations;
  - the activation answers, through the M2 script or by hand on R6, three reads: what is in force, a role's
    profile, and an artifact with its text and its pack, level and reason;
  - if step contexts were added, each named action answers its context read;
  - the setup is written as a short appendix to the quickstart, which whoever runs the experiment can repeat.
- **Not in scope:** running the experiment and writing its record, which Wayfinder owns. The pack goes into
  open-packs only if decision A2 says so.

### M5. Usage review

**Capability:** a decision on what First Light use and the experiment found. This is First Light I3.

- **When:** two weeks after M2 lands, or when the experiment ends, whichever comes first.
- **Scope:** the review only. It reads the usage log and the experiment's record, then rules or drops each
  candidate with a reason. Each accepted fix becomes its own Op or Mission.
- **Known candidates:**
  - the one-line port-file writer in `CharterServiceApplication` (S1 section 4);
  - an agent skill over the M2 script, and an MCP adapter only if usage shows the need (R4);
  - [#685](https://github.com/spec-kitty/spec-kitty-charter/issues/685);
  - limitation 2 (open question 36).
- **Done when:** the review is recorded as a plan page, and every candidate has a disposition.

### M6. First automated integration

**Capability:** one consumer gets Charter guidance automatically, meeting the five conditions of Wayfinder's
strategic direction. This is goal (e). The consumer is open (D-14), and the first consumer is not assumed to be
Legacy Core.

- **Can be specified when** the experiment's record, partial or complete, shows one crossing that:
  - recurs;
  - someone carries by hand;
  - has clear authority and evidence.

  The experiment need not finish first.
- **Builds on** the M1 paired internal build, and moves to the M3 release when that exists. No release is needed
  to start.
- **Consumer:** chosen by the Architect (A1), whenever the evidence allows.
  - It adapts to the service's read API, through the generated client or the M2 script, and does not reproduce
    resolution.
  - If the consumer is core, it is current core mainline adapting through the generated client (ADR-0004 A1 and
    A4). It is not the 4.x cutover, so #69 and #70 are not reused.
  - The [#361](https://github.com/spec-kitty/spec-kitty-charter/issues/361) epic stays held (section 5).
- **Reuses, for a Java consumer:** [#217](https://github.com/spec-kitty/spec-kitty-charter/issues/217) and
  [#219](https://github.com/spec-kitty/spec-kitty-charter/issues/219).
- **Done when:**
  - the integration runs against a named Charter build, checked by sha256;
  - each guidance item it uses reaches the consumer with its pack, level and reason;
  - a refusal or transport failure at the boundary is passed on, is not hidden by a fallback, and is documented;
  - a named review check finds no resolution, selection or vocabulary logic duplicated in the consumer;
  - every component the integration adds is justified by a recorded crossing;
  - the consumer holds no activation copy as authoritative. If it keeps a local copy at all, the operator's
    ruling on PR #693 (decision O7) governs how.

## 3. Dependencies and parallel work

Solid arrows are dependencies. Dotted arrows reduce effort, and nothing waits on them.

```mermaid
flowchart LR
    P691["PR #691 merges"] --> M1I["M1 interface"]
    O14["Operator: O1 and O4"] --> M1I
    M1I --> M1["M1 Personal start"]
    M1I --> M2["M2 Guidance reads"]
    M1 --> M2L["M2 lands"]
    M2 --> M2L
    A2["Architect: pack content (A2)"] --> M4["M4 Composed charter"]
    REB["open-packs #343 rebased and green, or O2"] --> M3["M3 Paired release"]
    M1 --> M3Q["M3 quickstart criterion"]
    M3 --> M3Q
    EXP["Experiment (Wayfinder)"]
    M1 -.-> EXP
    M2L -.-> EXP
    M4 -.-> EXP
    EXP -- "one usable crossing recorded" --> M6["M6 First integration"]
    A1["Architect: D-14 (A1)"] --> M6
    M2L -. "two weeks" .-> M5["M5 Usage review"]
    EXP -.-> M5
```

- **PR #691, O1 and O4 come first.** M1 and M2 are scoped against the S1 plan as #691 restates it.
- **M1 and M2 overlap.** M2 starts when M1's interface work package merges, and lands after M1.
- **The experiment can start today**, on the R6 manual launch: Wayfinder finds nothing that obstructs it. M1, M2
  and M4 reduce the effort carried by hand; they do not gate it.
- **M3 runs beside M1 and M2.** It waits on the rebased #343 follow-up being green, or on decision O2. M1, M2 and M4
  never wait for it, because they use the internal build (R1). Only M3's quickstart criterion follows M1.
- **M4 waits only for the Architect's content (A2).** Its pack can be read by hand on R6; M2 makes that easier.
- **M6 waits for one usable crossing in the experiment's record, and for A1.** It does not wait for M3. The
  authority ruling bears on it only through its last criterion.
- **M5 starts two weeks after M2 lands, or when the experiment ends, whichever comes first.** Nothing waits on M5.

## 4. Release blockers, deferrable capabilities and opportunities

| Class | Items |
| --- | --- |
| **Blockers for rc.4 (M3)** | The proposal's gate: spec-kitty-open-packs#343 green against `main` ([Next release candidates](/plans/release-candidates-2026-11-25/), Gating), read as green at the release pull request's head. Decision O2 may change it. Also the release order on that page, and `verifyAll` green. |
| **Blockers for rc.4 as goal (b)** | None from the decisions: O6 was ruled on 2026-12-12 ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) accepted). |
| **Blockers before a final tag** | #196, the tag ruleset. No Mission here needs it. |
| **Not blockers for practical use** | No release is needed for the Architect to use Charter: a build with a known sha256 is enough (R1). Also not blockers: the container image #234, the native image, the hosted reshape #127, contract 1.0.0 #128, the cutover epic #69, the launcher #70 and the generated client #217. |
| **Deferrable until usage asks** | An MCP adapter and an agent skill (R4); failure isolation (limitation 2, open question 36); adoption semantics beyond the fingerprint signal (open question 35); historical reconstruction (Wayfinder D-07); strict references #685; the second-writer guard #349. |
| **Architectural opportunities** | Released per-pack archives with their sha256 would keep a fingerprint's referents retrievable. The governance that applied to earlier work could then be reconstructed without freezing governance. Refusing only what depends on a bad pack would remove limitation 2. M2's output, read against the experiment's record, shows where serving ends and Harness Adaptation starts. |

## 5. Accepted commitments that bear on delivery

Each item is stated as it stands. The resolutions are drafts for decision. This plan applies none of them.

### ADR-0033: the local file is the source of truth, and upgrades are opt-in

ADR-0033 makes the local `activation.yaml` the source of truth, and its decision 7 makes upgrades opt-in. The
Architect's direction says that the Charter service is authoritative and that governance is live. Whether and how
these differ is the research squad's question.

The parallel research squad examines this, together with ADR-0011, ADR-0020 decisions 2 and 5, and the glossary's
"Active charter". Its output is draft [PR #693](https://github.com/spec-kitty/spec-kitty-charter/pull/693), which proposes ADR-0084 and
ADR-0085. This plan does not classify
the difference.

- **Slices that proceed meanwhile:** M1, M2, M3 and M4, under the Architect's live-governance direction, while
  ADR-0033 stands as accepted.
  - No service code reads a project's file.
  - The service holds the activation.
  - M2's fingerprint file is a change signal, not a copy of the governance.
- **The slice bound by the outcome:** M6, through its last criterion.
- **Work that would entrench the assumption under examination.** This work is held until PR #693 is ruled; Charter
  development does not pause.
  - Implementing the `@WIP` opt-in scenarios of `journey-09-upgrade-packs.feature`, which follow ADR-0033
    decision 7.
  - [#226](https://github.com/spec-kitty/spec-kitty-charter/issues/226), the hosted configuration, and its
    reference table #230. #226 calls `activation.yaml` domain state.
  - The per-worktree launcher #70, the place where ADR-0033's cold-start "local wins" check (decisions 2 and 3)
    would be built. #70 itself does not name the check.
  - Core adoption under the #361 epic, which reads from the active charter, a charter that ADR-0033 locates in a
    local file.

### ADR-0011 decision 2: one daemon per worktree, started by core

This decision does not obstruct personal use, because First Light runs beside it (open question 34, "for First
Light only"). It does obstruct goal (b): while standalone use is experiment-only, the accepted records do not make
a release candidate independently usable.

**Draft resolution:** an ADR that amends ADR-0011. It adds per-person standalone operation as a supported local
mode, on M1's terms:

- loopback;
- a token from a private file;
- port 0, with a port file;
- one instance per person.

One daemon per worktree stays the mode core uses. See decision O6.

**Ruled 2026-12-12:** [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) is accepted. It goes further than this draft: the deployer decides how the service
runs, a per-person service is one supported arrangement, and core's launcher is one supported starter, not a
prerequisite. Open question 34 is decided in general.

### ADR-0011 and ADR-0073: a bad pack fails the whole offering

This is limitation 2; open question 36 gives the detail. It is deferred to M5, which drafts an amendment if usage shows that it costs work.

## 6. Decisions

### For the operator

ADR-0011, ADR-0033 and ADR-0073 are Charter's own records, so the operator decides on them, with the Architect's
direction as input.

| # | Decision | Recommendation |
| --- | --- | --- |
| O1 | Approve the I1 and I2 plans (S1 sections 4 and 5) as M1 and M2, with this plan's additions. | Approve. Both are scoped to acceptance-item level. |
| O2 | Keep the rc.4 gate (spec-kitty-open-packs#343 green against `main`) or replace it. The replacement: pack-doctor, built at the release pull request's head, validates open-packs `main` with `--round-trip --full` at 0 violations, recorded by the release runner in the release pull request. | Keep the gate if the rebased #343 follow-up is green by 2026-12-08. If not, replace it, because M3 moves the open-packs pin to the release afterwards. |
| O3 | A tracking epic for these slices, with children filed only when scheduled (Rule 6 of the [issue tracker rules](/development/issue-tracker/)). The S1 plan files none, and says I1 and I2 would close one if the operator wants it. | File the epic in the Infra & Enablers milestone, the closest fit, with M1 and M2 as children. File M3 to M6 when each is dispatched. |
| O4 | How M1's macOS acceptance item is run. Cloud sessions run on Linux only, and S1 requires every item on macOS too. | A named person on macOS runs the checklist, and M1 is not done until it is recorded. Otherwise the operator waives macOS for M1, and the item is recorded as waived. |
| O5 | The open-packs release that pairs with rc.4. `release.yml` allows only a final `vX.Y.Z`. | Decide the version, and who tags it after the pin pull request lands. This is open-packs' governance; the plan only names the need. |
| O6 | Per-person standalone operation as a supported local mode (section 5). | **Ruled 2026-12-12:** ADR-0086 is accepted, so this criterion of goal (b) is met. |
| O7 | Rule on PR #693, the proposed supersessions of ADR-0033. | **Ruled 2026-12-05:** ADR-0084 and ADR-0085 are accepted. Of these slices, only M6 is bound, through its last criterion. |

### For the Architect

| # | Decision | Notes |
| --- | --- | --- |
| A1 | Which consumer integrates first (D-14). | Given when the experiment's evidence allows. It bounds M6. |
| A2 | The content of the undertaking pack, whether it adds step contexts, and where it lives: the Architect's own pack source, or open-packs. | Keep it a personal pack until a second undertaking reuses it. |

## 7. What to dispatch first

1. Merge PR #691, which is already open.
2. Once O1 is approved, dispatch M1, with its interface work package first.
3. Dispatch M2 as soon as that work package merges.

At the same time:

- the open-packs session rebases the #343 follow-up onto `1c8959f2`;
- the Architect gives M4 its content (A2);
- the experiment may start on R6, if the Architect wishes.

**To start M1 and M2, a runner needs:**

- PR #691 merged;
- O1 approved and O4 ruled;
- the tracking issue from O3, if one is filed;
- the R6 build command and checksums.

Nothing needs hosting, because each user builds the jars and checks their sha256.

## 8. When the Architect can use Charter independently

- **Today, by hand:** the R6 baseline and the S1 appendix start the service and serve guidance, as First Light
  showed. Every step is manual.
- **In practice:** a person can use Charter once M1 has landed, through the quickstart. An agent can use it once M2
  has landed, through the read script.
- **Estimate:** one to two weeks after O1 is approved. The critical path is PR #691, M1's interface work package,
  M1, then M2. The estimate assumes:
  - an approval and merge latency of a day or less at each of those four steps;
  - one Mission cycle each, with the in-session adversarial review and fold. M2 is the larger: five subcommands,
    paging, link joining, the fingerprint store and endpoint checks on two platforms;
  - no service change turns out to be needed, and the baseline check at M1's start passes;
  - macOS is recorded within the window, or waived (O4).
- **With the article's own guidance:** M4 adds a few days once A2 is given.
