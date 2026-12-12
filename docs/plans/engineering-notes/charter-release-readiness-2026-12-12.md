---
okf_version: "0.2"
title: "Charter release readiness, 2026-12-12"
description: What remains to qualify Charter as an independently useful service, with release blockers separated from future capabilities, and the decisions and evidence each needs.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/charter-delivery-2026-12-01
  - plans/release-candidates-2026-11-25
  - plans/first-light
  - plans/open-questions
  - plans/engineering-notes/activation-authority-reconciliation-2026-12-01
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
  - adr/0022-contract-versions-start-at-0-x
audience:
  - profile: governance-lead
    guidance_text: Read the verdict, section 7 for the blockers, and section 8 for the decisions only you can take.
  - profile: charter-service-contributor
    guidance_text: Read sections 3 to 6 for the evidence behind each classification and section 9 for what to run next.
---

<!-- cspell:ignore Wayfarer wayfinder Enlightened retrievability unreviewed finalisation uncomposable Untriaged undercounts -->

# Charter release readiness, 2026-12-12

**Status: an assessment, not a decision.** It was commissioned under Operation Enlightened Kitty, strand E8
(Architect, via K4 and the dispatcher, 2026-12-12). It decides nothing, releases nothing and files no issue. The
[delivery plan](/plans/charter-delivery-2026-12-01/) stays the planning authority; this page reads it against the
evidence of 2026-12-12. The guidance this assessment works under: "finalisation does not mean implementing every
future design idea."

Labels:

- **[observed]**: behavior run or measured on the revisions below;
- **[documented]**: an accepted record or the contract;
- **[interpretation]**: this assessment's reading;
- **[recommendation]**: this assessment's proposal;
- **[ruled]**: a recorded operator or Architect decision.

## Revisions assessed

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `914d0e6` (2026-12-11). Open PRs: #703 and #706 (ready for review, marked by the operator), #705, #708 and #709 (draft); #709 is the journey qualification, branch `claude/journey-qualification` at `1fe14df` |
| Last releases | `service-v0.1.0-rc.3` (tag commit `cb9b154`, 2026-11-20); `contract-charter-v0.2.0-rc.3`; `contract-packs-v0.1.0-rc.2` |
| spec-kitty-open-packs | `main` at `f3349a7`; `charter.lock.yaml` pins charter commit `acb4b140`, with an empty `release_tag` |
| spec-kitty/spec-kitty (core) | `main` at `b957e6d1` and tag `v4.0.0rc8`, read only |
| Issue tracker | 112 open issues, read 2026-12-12 |

## 1. Verdict

**What "independently useful" means here** [interpretation]. A person or a tool that is not core can:

1. obtain a released, verifiable build;
2. start it on their own;
3. register open-packs content;
4. hold an active charter on the service;
5. read the guidance in force, with its pack, level and reason;

and the result rests on decisions that say this is a supported way to run the service. That is goal (b) of the
delivery plan.

**Where Charter stands:**

- **The capability is there [observed].**
  - The released rc.3 jar starts standalone on loopback with a bearer token. It answers `/info`, `/offering` and
    errors as problem+json.
  - All 79 operations on 71 paths are built [documented: First Light A1; the count is checked against the contract].
  - Registration, activations, effective reads, step context, profile selection and change signals work. They were
    used for real work in First Light.
  - 11 of the 28 `@WIP` journey scenarios pass once bound (journey qualification, below).
- **The release is not there [observed].**
  - `main` is 218 commits ahead of rc.3 (GitHub's compare of `service-v0.1.0-rc.3...914d0e6`), and 112 of them touch
    `service/` or `contracts/`. The charter contract has 38 change fragments waiting for rc.4, **12 of them
    breaking**. The packs contract has breaking changes too, and the pack checker is renamed pack-doctor, with no
    alias (section 2).
  - No `service-v*` release carries the pack-doctor that open-packs uses, so open-packs pins a charter *commit*.
  - The rc.4 gate (open-packs #343) is not met, and its alternative (O2) is not ruled.
  - Publishing rc.4 needs its own authorization. The Architect retains release decisions, and no current commission
    authorizes release publication (Enlightened Kitty section 13; batch 2) [documented].
- **The supporting decisions are not there [documented].**
  - O1 and O4, which govern the start interface, are unruled.
  - For O6, the Architect's direction is given: "Independent Charter deployment is endorsed. The deployer should
    determine the service lifecycle." (2026-12-12) [ruled]. The operator's record of it is outstanding.
    ADR-0011 decision 2 (one daemon per worktree, started by core) and ADR-0034 decision 1 ("the CLI spawns a local
    service") still describe a client-started local service. No record yet makes a local lifecycle chosen by the
    deployer a supported mode.

**In one line:** Charter is functionally ready for an rc.4 that is independently usable. What stands between it and
that release is mostly **decisions, authorization and one release Op**. It is not missing capability. Section 7 lists
eight blockers; one (#704) needs a design ruling, and one (S5443) is already resolved.

## 2. Release candidate and delivery milestones

### Release line

| Item | State | Label |
| --- | --- | --- |
| rc.3 (2026-11-20) | Published: jar, four native executables, the `pack-check` jar (the validator's earlier name), SHA256SUMS | observed |
| rc.4 proposal | [Next release candidates](/plans/release-candidates-2026-11-25/): the three tags together, gated on open-packs #343 green against `main`; #196 (tag ruleset) is needed only before a *final* tag | documented |
| What rc.4 adds | As [Next release candidates](/plans/release-candidates-2026-11-25/) lists it (35 fragments then, 38 now, all dated 2026-11-20 to 11-27). **12 breaking**, among them: letter-case variants judged in lower case (#661); `case_variant` (#624); the pack-name part of a reference is a pack id (#582); anti-pattern files (#154); `manifest_stale` refused; one `PackDoctorReport`; the pack checker renamed pack-doctor with no alias. Also 2 added and 21 changed. The packs contract has breaking changes of its own (#582, #154, #661), so a service release now needs a new packs release (#650). Since 11-25: pack-doctor judges relations and the specialization cycle (#632), and agent-profile references are judged as references (#673) | documented, observed |
| Contract version | `0.2.0-SNAPSHOT`. ADR-0022 R1: a candidate is never a compatibility baseline, so a break between candidates is listed under `### Breaking` | documented |
| Build integrity | Strict SHA-256 for Maven artifacts. The Gradle wrapper sum and pinned docs tools: #703 (qualified, gate green, **not merged**). The GraalVM compiler of the native executables stays unverified until #708 merges (Architect ruling, 2026-12-12) | observed |

### Milestones M1 to M6 (delivery plan, section 2)

| Slice | Goal | State on 2026-12-12 | Blocks rc.4? |
| --- | --- | --- | --- |
| M1 Personal start on a paired distribution | (a), (b) | Not started; waits for O1 and O4 | **No** for the tags. M3 is not done until the M1 quickstart runs on the released jars (M3's done-when) |
| M2 Guidance reads for agents and people | (c) | Not started; waits for M1's interface | No |
| M3 Paired release candidate | (a), (b) | Not started; waits for open-packs #343, or O2 | **It is the release** |
| M4 Composed charter for the undertaking | (d) | Not started; waits for A2 | No |
| M5 Usage review | — | Two weeks after M2 | No |
| M6 First automated integration | (e) | Waits for A1 and a recorded crossing | No |

### Decisions O1 to O7 and A1 to A2 (delivery plan, section 6)

| Id | Decision | State | Bears on |
| --- | --- | --- | --- |
| O1 | Approve the I1 and I2 plans as M1 and M2 | **Not ruled** | M1, M2 |
| O2 | Keep the rc.4 gate (open-packs #343) or replace it with pack-doctor validating open-packs `main` at the release head | **Not ruled**; the plan's recommended fallback date, 2026-12-08, has passed | M3 |
| O3 | A tracking epic for the slices | Not ruled | Process only |
| O4 | How M1's macOS acceptance item is run | **Not ruled** | M1 |
| O5 | The open-packs release that pairs with rc.4 | Not ruled; open-packs' governance | M3 |
| O6 | Per-person standalone operation as a supported mode | **Architect's direction given** (2026-12-12; the consolidated transfer calls O6 "overtaken"). The operator's record is outstanding: an ADR that amends ADR-0011 decision 2 and ADR-0034 decision 1 | Goal (b) |
| O7 | ADR-0084 and ADR-0085 | **Ruled 2026-12-05**, both accepted | M6 |
| A1 | Which consumer integrates first (D-14) | Open | M6 |
| A2 | The undertaking pack's content | Open | M4 |

## 3. Functional and contract verification

| Evidence | What it establishes | What it does not establish | Label |
| --- | --- | --- | --- |
| `verifyAll` through the required `CI gate / gate`: contract lint and breaking check, unit tests, ArchUnit, contract scenarios, whole-pack round trip over charter's example packs | The service honors its OpenAPI contract and its `@contract` scenarios; pack YAML round-trips on charter's packs (ADR-0070) | That open-packs content round-trips against a *release*: open-packs proves it against commit `acb4b140` | documented, observed (green on #703's head) |
| Scheduled runs on `914d0e6`, 2026-12-12: native (four targets), CPU-time budgets and docs nightly green. Mutation green on 2026-12-07. **SonarCloud: stale or unavailable, not passing.** The `Sonar (nightly, reported)` run shows green, but no analysis has completed since 2026-11-28 (#715) | The 11-25 regressions have recovered; the native build works on all four targets | Any current SonarCloud rating: the last analysis is from 2026-11-28, and #463's ratings predate it | observed |
| **Journey qualification** (draft PR #709, branch `claude/journey-qualification`, 2026-12-12): 28 `@WIP` journey scenarios run against `914d0e6` | (a) 11 pass and have their tag removed; (b) 7 fail on a real gap or need a ruling; (c) 9 are wrong against an accepted record; (d) 1 cannot run here (hosted). One new defect, #707 | macOS, containers, hosted deployments, open-packs content: the runs used inline packs and charter's example packs | observed |
| First Light (2026-12-01) and its reconnaissance (2026-12-07) | Real open-packs content (19 packs) validates at 0 violations and serves a real undertaking's reads | macOS; independent review | observed |
| rc.3 smoke run (triage, 2026-12-12) | The released jar starts, enforces the token and answers problem+json | Anything after rc.3 | observed |
| OBS 07 reproduction (#704) | A registration can leave the offering uncomposable (below) | — | observed |

**Reading [interpretation].**

- The contract and its scenarios are well verified.
- The *journeys*, the user-level promises, are partly verified. The 7 (b) items are the honest list of what the
  service does not yet do for a journey, and section 7 classifies each.
- The 9 (c) items are scenario text to correct, not service defects. #705 aligns the journey *pages* with ADR-0084 and
  ADR-0085. The `.feature` corrections are the journey qualification's proposals and still need a ruling.

## 4. Standalone deployment and service lifecycle

| Aspect | State | Label |
| --- | --- | --- |
| Starting it | `java -jar` or a native executable, with a bearer token in `CHARTER_WORKTREE_TOKEN` (never on argv) and about eleven settings. The port is printed in the log; no port file is written | observed |
| Content | The service ships no packs. open-packs is always needed, registered through the filesystem, archive or git source. Registration is off by default (`charter.registration.enabled`) | documented |
| Activations | The service stores them under `<config-root>/activations/`. It reads no project files, and ADR-0084 makes its document the authoritative active charter | documented |
| The record of deployment | ADR-0011 decision 2: one daemon per worktree, started by core. ADR-0034 (accepted 2026-10-26) supersedes it in part: "One service, two deployment options", local ("the CLI spawns a local service") and hosted, with a self-hosted service allowed. ADR-0041 covers the container model. The operator ruled on 2026-10-20 that the service is "stand-alone, and hosted-first" (ADR-0020). Open question 34 allows per-person operation for First Light only. The Architect has endorsed independent deployment, with the deployer choosing the lifecycle. **No record yet makes a local lifecycle chosen by the deployer a supported mode** | documented, ruled |
| Core's launcher | Recorded for shape only (`launchable=False`) in core `b957e6d1` | observed |
| Container | `deploy/compose` and `run-in-a-container.md` exist. No image is built or published (#234) | observed |
| Hosted | One worktree token, unscoped. The hosted reshape (#127) is assessed but not ruled | documented |

**Reading.**

- **[interpretation]** Standalone running *works*. What is missing is (i) the record that makes it a supported mode
  (O6) and (ii) the small start interface that makes it practical (M1).
- **[recommendation]** Treat the O6 ADR as an rc.4 blocker for the claim "independently usable". It is a docs Op:
  - it amends ADR-0011 decision 2 and ADR-0034 decision 1 ("the CLI spawns") in favour of a lifecycle the deployer
    chooses;
  - it keeps a CLI-started service, core's launcher among them, as one supported arrangement;
  - it closes open question 34.

## 5. Revision handling and historical retrievability

| Promise | State | Label |
| --- | --- | --- |
| A pack update applies at once to an active charter that names the pack without a version | Built | documented (ADR-0085 d1), observed |
| An update is communicated, not gated: `notices.activationsAffected`, the `ETag`, `governanceFingerprint` and `pinNotHeld` | Built | documented (d4), observed |
| A deliberate pin survives | **Not built.** The service holds one version of each pack. An unheld pin is reported in `pinNotHeld`, then dropped into `droppedPins` on the next write other than a create. The journey 09 probe confirms it | documented (d2), observed |
| The outdated notice for a pinned project | **Not built** | documented (d3) |
| Reconstructing the governance that applied to earlier work | Intended; **no mechanism chosen**. A fingerprint cannot be resolved back to content; the version history keeps labels only | documented (d5) |
| Released per-pack archives (open-packs `release.yml`) | Exist as a mechanism. No final open-packs release since `v0.1.0` | observed |

**Reading [interpretation].** ADR-0085 was accepted *knowing* these gaps. They are stated limitations, not
regressions. For rc.4 they need to be stated in the release notes; they do not block the tag.

**[recommendation]** Hold the pin gap open until the Architect rules on revision uptake (triage T6). The Architect's
direction of 8 December ("do not assume universal pinning or universal immediate adoption") may reshape it, and
building side-by-side versions first would entrench one reading.

## 6. Known defects and compatibility concerns

| Item | Severity (charter.md scale) | Effect | Label |
| --- | --- | --- | --- |
| **#704** A registration whose artifact ids collide with an unrelated same-level pack succeeds when no stored activation joins them. `GET /offering` and every composed `references` read then answer 500 for **every** pack. The same registration is refused (422) when an activation that names no packs exists | **HIGH**, this assessment's reading of the scale: a contract risk, since `paths/packs_packId.yaml` says registration refuses a closure that no longer composes, and whether a registration is accepted depends on unrelated state. The issue has no priority label yet | Fixing it is a design choice, referred to the Architect: (a) judge the whole-configuration compose at registration, or (b) compose the reads per closure. Neither is a one-liner | observed |
| **#707** A pin to a human profile drops that profile's human specializations from selection | MEDIUM | Journey 11 step 6. Fixing it needs a reading of ADR-0078 decision 4 | observed |
| #679, #676, #675, #601 | LOW to MEDIUM, follow-ups | Small correctness bugs in registration and closure judging; #679 can answer 503 while a slot is free | documented |
| #477 Whole-pack round trip refuses an `impacts` edge strength | MEDIUM | Affects pack authors using `impacts` | documented |
| #463 SonarCloud security D, reliability E | **S5443: not exploitable, and already addressed** (assessed 2026-12-12, after the Architect's ruling) | S5443 flagged `Files.createTempDirectory` in the shared temp directory, used as git HOME by `GitVersionCheck` (the git `--version` probe). It was **fixed on 2026-11-11**: `c9d388b` uses an owner-only home, `740e93a` and `915f551` add the ACL fallback; rc.3 (2026-11-20) has the fix. It was also not exploitable before the fix: the JDK creates a temp directory `rwx------` on POSIX whatever the umask (checked on JDK 25 with `umask 000`), and the probe runs only `git --version`, with an empty environment, under a 10 s deadline. #463's checkbox was never ticked. **SonarCloud evidence is stale or unavailable, not passing:** no nightly analysis has completed since 2026-11-28 (#715). Nine nights failed with `Not authorized or organization not found` and three never reached the scan; the job stays green because it is report-only. The operator's action is in #715. The other critical findings (S6416 ×3, S2095, S9428) are untriaged reliability items | observed |
| #701 supply chain | HIGH (PROJECT_002) | Gradle wrapper and docs tools: #703 (qualified, not merged). Docs-tool advisories: #706 (low exposure). **GraalVM compiler of the released executables: #708** (Architect-approved). Signature verification is deferred by ruling | observed, ruled |
| **#127** Worktree identity, unscoped token, project-config fingerprint | Compatibility | Breaking for a generated client. No current consumer reads these; open-packs CI is touched in three places: the token env var, the bearer it sends, and its pack registration, which needs a pack-write scope (E7, observed in open-packs `8cdc2ea`). The assessment is with the Architect (8 decisions). It can land in `0.2.0-SNAPSHOT` under `### Breaking` | observed, documented |
| Limitation 2 (open question 36) | — | One unreadable file in any configured pack refuses `GET /offering` for every pack | documented |
| #702 | — | This repository's charter artifacts cannot be regenerated with the current core CLI; a core dependency, not a service defect | documented |

### Consumers and what each has qualified

| Consumer | What it uses | Qualified against | Effect of rc.4 | Label |
| --- | --- | --- | --- | --- |
| open-packs CI (`validate-packs.yml`, `charter_service_check.py`, a hand-written HTTP client) | Starts the service; `GET /offering`; registers each pack with `PUT /packs/{packId}` and polls the registration; runs pack-doctor `validate --round-trip --full` | Charter **commit** `acb4b140`, not a release. pack-doctor validated 19 packs at 0 violations on open-packs `1c8959f2` (First Light); its `main` is now `f3349a7`, not re-measured here | It must move its lock to rc.4 (M3) and absorb the 12 breaking charter changes and the packs-contract breaks. It already uses pack-doctor at `acb4b140`, so most of them are already in force for it | observed |
| doc-kitty | Re-syncs against the released contract ([Next release candidates](/plans/release-candidates-2026-11-25/)) | rc.3 | It re-syncs on rc.4 | documented |
| Wayfinder's manual experiment | Reads guidance by hand from a First Light build | The R6 build, by sha256 | None until M1 and M2 | documented |
| Core | Nothing: no HTTP path; `launchable=False` | — | None today; generates from the contract when it integrates (5.0 line) | observed |
| Generated Java client (#217) | — | Not published | — | documented |
| A Python client generated from `contract-charter-v0.2.0-rc.3` (strand E7) | The read and registration operations, with no core involved | The released `service-v0.1.0-rc.3` jar: 12 of 14 probes pass | Two client-side gaps: a `304 Not Modified` surfaces as an `ApiException`, and the generated Python client cannot decode `getOpenApiDocument`'s `application/yaml`. [Generate your own client](/guides/generate-a-client/) mentions neither. [recommendation] Document both before rc.4; not a blocker | observed (E7) |

## 7. Release blockers and future capabilities

**rc.4 as an independently usable release candidate (goal (b)):**

| Class | Items |
| --- | --- |
| **Blockers** [recommendation] | 1. **Authorization to publish rc.4.** The Architect holds release decisions, and no commission authorizes publication (Enlightened Kitty section 13). The operator pushes the tags (release-candidates plan) |
| | 2. **#704**: fix it, or rule it a documented limitation with a workaround (store an activation that names no packs before registering). Only the operator accepts a HIGH left unfixed (charter.md, "How work lands") |
| | 3. **#701's remediation merged**: #703 and #708, since rc.4 ships native executables; #706 at the operator's discretion |
| | 4. ~~#463's S5443~~ **Resolved: addressed on 2026-11-11 and not exploitable** (section 6). It remains to tick it in #463 with that evidence. The broken Sonar authentication should be fixed so that the ratings can be re-measured; that is not a blocker |
| | 5. **O6 recorded in an ADR**: independent deployment as a supported mode (the Architect's direction; section 4) |
| | 6. **O2 ruled, and its gate met at the release PR's head**: either open-packs #343 green, or pack-doctor built at the head validating open-packs `main` at 0 violations, recorded in the release PR |
| | 7. **Release notes that state the known limitations**: the pin is not held and no outdated notice (ADR-0085 d2 and d3); no historical reconstruction (d5); limitation 2; #707; the journey (b) items; and the pack-doctor rename with no alias. `service-release.yml` writes fixed notes, so the operator adds these after publishing (ruling 3 of the release-candidates plan) |
| | 8. `verifyAll` green at the release head, and the release order of [Next release candidates](/plans/release-candidates-2026-11-25/) |
| **Recommended, not blocking the tags** | M1 (start interface and quickstart). M3 is not done until its quickstart runs on the released jars, so "independently usable" holds for a person, not only for someone who knows the flags. The journey `.feature` corrections (journey qualification, "Corrections proposed") |
| **Not blockers** | #127 (hosted reshape), #128 (1.0.0), the container image (#234), the generated client (#217), the cutover (#69, #70), M2 to M6, an MCP adapter |
| **Documented as deferrable** (delivery plan, section 4) | Historical reconstruction (D-07; ADR-0085 d5); failure isolation (open question 36); adoption semantics beyond the fingerprint (open question 35); strict references (#685); the second-writer guard (#349); an MCP adapter and an agent skill |
| **Recommended to defer past rc.4** [recommendation] | Held pins and the outdated notice (ADR-0085 d2 and d3: "left to a later record"; triage T6 recommends closing d2 before M6); relation semantics (OP-1: triage T7 recommends it as a structural slice before M5); values and creeds (strand E4 is active); scoped tokens and per-activation entitlement (#127's decisions) |

**A final `0.2.0` and `0.1.0` (not rc.4):** add #196 (the tag ruleset) [documented]. A final also makes the contract
a compatibility baseline, so #127's breaking reshape should land *before* the first final [recommendation]. Otherwise
it costs a `0.3.0`.

## 8. Decisions, in the order that unblocks most

| # | Decision | Who | Evidence in hand | Recommended default |
| --- | --- | --- | --- | --- |
| 0 | Authorize publishing rc.4, once the blockers below are met | Architect | This assessment | — |
| 1 | #704: fix by (a) or (b), or ship it as a documented limitation | Architect (design), then operator | #704's reproduction on `main` and rc.3; the `ClosureImpactCheck` scope | (a) for rc.4, because it leaves the read operations as they are; its size is not yet estimated. (b) belongs with open question 36 |
| 2 | O6 as an ADR | Operator, on the Architect's direction | The direction of 2026-12-12; the First Light runs | Write it now as a docs Op |
| 3 | O2: the rc.4 gate | Operator | The recommended fallback date has passed. pack-doctor at `acb4b140` validated open-packs `1c8959f2` at 0 violations (First Light); its current `main`, `f3349a7`, is not re-measured | Replace the gate: pack-doctor at the release head validates open-packs `main` at 0 violations, recorded in the release PR |
| 4 | O1 and O4: M1 and M2, macOS acceptance | Operator | The S1 plan | Approve; waive macOS for M1, recorded as waived, unless a macOS user is named |
| 5 | #127: the 8 decisions of its assessment | Architect, referred | The compatibility assessment of 2026-12-12 | Before the first *final* tag, not before rc.4 |
| 5a | #463: tick S5443 with the evidence of section 6; fix the Sonar analysis's authentication; triage the remaining critical reliability findings | Operator | Section 6 | Not an rc.4 blocker |
| 6 | O5: the open-packs release that pairs with rc.4 | open-packs | `release.yml` allows finals only | — |
| 7 | T6: revision uptake | Architect | ADR-0085; the direction of 8 December | Keep "live, or pin" for rc.4 as documented. Rule before building held pins |

## 9. Evidence still to produce

1. A **wrong-sum refusal and a cache hit in CI** for #708. The cache-miss path has run green on all four targets.
2. The **rc.4 release run**: `verifyAll`, the four native executables, the smoke check, and the SHA256SUMS.
3. **open-packs validated against the rc.4 pack-doctor jar** at 0 violations, and its lock moved to the release
   (M3's done-when).
4. The **M1 quickstart run on the released jars**, on Linux and on macOS or recorded as waived (O4).
5. The **journey qualification merged** (#709), so that the 11 passing scenarios count in `CharterContractSuite`. Its run already has `CharterContractSuite` green with every journey scenario that is not `@WIP` passing.

## 10. Bounded engineering underway

| Work | State |
| --- | --- |
| #703 Gradle wrapper sum, pinned docs tools | Being landed by the operator's session, with #706 folded in (merge on green authorised) |
| #706 markdownlint-cli2 0.24.2 (clears the high advisories) | Folded into #703 by the operator and closed |
| #708 GraalVM archive pinned, verified on every run, cached | Ready for review; gate green; cache-miss and cache-hit runs green on four targets |
| #705 Docs aligned with ADR-0084 and ADR-0085 | Draft; gate green after a fix |
| #704 Collision defect | Filed; design choice referred |
| #127 Compatibility assessment | With the Architect; shared with E7 |
| Journey qualification | Draft PR #709, by another session. It leaves open #707, the rulings on the (c) corrections, the `supports` relation and the hosted write-through |

## How this was done, and its limits

- **Read:** the delivery plan, the release-candidates plan, the triage notes of 2026-12-12, the journey
  qualification, the consolidated research transfer's decision tables, the open issue list, the release assets,
  open-packs' `charter.lock.yaml` and the latest scheduled runs.
- **No new runs** beyond those cited: the OBS 07 reproduction and the #708 CI run were made for their own PRs.
- **Commit counts** come from GitHub's compare API. The local clone is shallow, so `git rev-list` on it undercounts.
- **Not verified:** macOS; a container; a hosted deployment; open-packs' own issue states (read through git only).
- **Review (in-session subagent).** One subagent checked the claims against the sources. It ran in this session, on
  this session's model, from a brief this session wrote, so it is independent of this session's context but not of
  its framing.
  - **HIGH:** the commit counts, which came from the shallow clone, and the description of what rc.4 contains.
  - **MEDIUM:**
    - #703 was missing from the blockers;
    - O2 named without its gate;
    - no release authorization;
    - ADR-0034 missing from the O6 scope;
    - the deferred label overstated;
    - #463 left unclassified;
    - no consumer table.
  - **LOW and NIT:** five LOW and three NIT, also folded.

  All of them are folded into this version.
