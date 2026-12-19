---
title: "ADR-0062: Weekly mutation floor"
description: "The scheduled PIT run stops being an experiment: each mutated module and packs group has a fixed floor that turns the weekly run red, never a pull request."
doc_status: active
updated: 2026-12-19T00:00:00Z
decision_status: Accepted
decision_date: '2026-11-05'
type: ADR
kind: ADR
related:
  - guides/service-build
  - adr/0023-ci-gate-required-check
  - adr/0057-performance-budgets-never-block-a-pull-request
  - adr/0058-sonarcloud-nightly-reported-and-checkstyle-complexity-per-pr
  - plans/engineering-notes/test-suite-assessment-2026-11-03
audience:
  - profile: charter-service-contributor
    guidance_text: Read this when the weekly mutation run is red, before you change a floor, or when you triage a surviving mutant.
  - profile: governance-lead
    guidance_text: Read this for why mutation testing gates the weekly scheduled run but never a pull request, and how a floor moves.
---

# ADR-0062: Weekly mutation floor

## Status

**Accepted**, operator rulings of 2026-11-03, 2026-11-04 and 2026-11-05. Decider: Stijn Dejongh (operator). On
2026-11-03 the operator adopted [#239](https://github.com/open-kitty/spec-kitty-charter/issues/239) as designed (R1 and
W1 of the [test suite assessment](/plans/engineering-notes/test-suite-assessment-2026-11-03/)). On 2026-11-04 and
2026-11-05 the operator ruled the floors and put `packs.infra.storage`, then `packs.infra.fetch`, in scope with floors
of their own. The implementation is the mission `test-mutation-floors-01M6NSDR`, in the same pull request as this ADR.

This ADR ends the "experiment" status of mutation testing, decided as `DM-01M57RMMBAS7275PXGNSYJZBQY`
("Nightly, as an experiment; never on every pull request and never a merge gate"). It supersedes the "experiment"
wording of the PIT-cadence decision and of User Story 5 in the
[contract-and-build mission's spec](https://github.com/open-kitty/spec-kitty-charter/blob/main/kitty-specs/charter-contract-and-build-retro-01M57QHJ/spec.md),
which FR-009 implements. The rest of that decision stands: mutation testing never runs on a pull request and is never
a merge gate.

It also amends [ADR-0058](/adr/0058-sonarcloud-nightly-reported-and-checkstyle-complexity-per-pr/), whose Context and
References describe `mutation-nightly.yml` as gating nothing and as the report-only shape the SonarCloud nightly
follows. From this ADR on, the scheduled mutation run turns red when a floor is missed; it still gates no pull request and is
no part of the required check. The SonarCloud nightly stays report-only, as ADR-0058 decides.

## Context

Until this change, `.github/workflows/mutation-nightly.yml` ran `./gradlew pitest` every night and was always green:

- **No threshold.** No module set a floor, so a falling score failed nothing.
- **Not where the logic is.** PIT reached kernel, missions and profiles only. `packs`, which holds about 90 % of the
  code, cannot apply `charter.domain-conventions` (it refuses external dependencies), so it was never mutated.
- **Barely visible.** There was no job summary and no issue on a red run, and only kernel's report was uploaded.

First-run scores, measured on main's tests (JDK 25):

| Module / group | Mutants | Score |
|---|--:|--:|
| kernel | 378 | 72.4 % (76 % with this pull request's kernel triage) |
| missions | 144 | 75.0 % |
| profiles | 66 | 53.0 % |
| packs `domain+application` | 1638 | 92.7 % |
| packs `infra.storage` | 2092 | 90.7 % |
| packs `infra.fetch` | 269 | 77.3 % |

After [#384](https://github.com/open-kitty/spec-kitty-charter/pull/384) merged, the scores are:

| Module / group | Detected / mutants | Score | Margin over floor |
|---|--:|--:|--:|
| kernel | 312 / 379 | 82.3 % | 27 (at the raised floor of 75) |
| missions | 108 / 144 | 75.0 % | 7 |
| profiles | 64 / 66 | 96.9 % | 4 (at the raised floor of 90) |
| packs `domain+application` | 1519 / 1632 | 93.0 % | 131 |
| packs `infra.storage` | 1900 / 2092 | 90.8 % | 121 |
| packs `infra.fetch` | 208 / 269 | 77.3 % | 19 |

A full `:packs:pitest` took 45m54s on an idle 4-core machine without `infra.fetch`, which adds about 2 minutes: its
narrowed run (the `infra.fetch` classes against every packs target test) took 116 s in the `pitest` task, 311 s for the
whole Gradle run. Kernel, missions and profiles together take about 3 minutes. PIT's `mutations.xml` holds raw `<`
characters in mutator descriptions, so it is not well-formed XML.

## Decision

1. **One convention.** The `charter.mutation-conventions` plugin in `build-logic` holds PIT's versions, the HTML and
   XML reports, `timestampedReports = false`, PIT's default mutators and at most four threads.
   `charter.domain-conventions` applies it for kernel, missions and profiles; `service/packs` applies it directly.
2. **The score.** A group's score is PIT's mutation score: the detected mutants over **all** mutants, uncovered ones
   included. Detected means PIT's detected statuses: KILLED, TIMED_OUT, NON_VIABLE, MEMORY_ERROR, RUN_ERROR and
   EQUIVALENT.
   - **The pass rule is exact.** A group passes when `detected × 100 ≥ floor × mutants`, in integers, not PIT's
     rounded percentage. Printed scores are truncated to one decimal, never rounded up, so a failing score never
     reads as its floor.
   - **Test strength is reported, not gated.** It is detected over covered mutants (all minus NO_COVERAGE). Coverage
     stays JaCoCo's to report.
3. **Fixed floors per module, declared in its build file** (`mutationFloors { group(...) { ... } }`):

   | Module | Group | Packages | Floor | Margin |
   |---|---|---|--:|--:|
   | kernel | `kernel` | `ai.speckitty.charter.kernel` | 75 | 27 |
   | missions | `missions` | `ai.speckitty.charter.missions` | 70 | 7 |
   | profiles | `profiles` | `ai.speckitty.charter.profiles` | 90 | 4 |
   | activations | `activations` | `ai.speckitty.charter.activations` | 85 | 37 |
   | profiles-edge | `profiles-edge` | `profiles.application`, `profiles.infra`, without the four `*.config` packages | 85 | 18 |
   | missions-edge | `missions-edge` | `missions.application`, `missions.infra`, without the four `*.config` packages | 85 | not yet measured |
   | artifacts-edge | `artifacts-edge` | `artifacts.application`, `artifacts.infra`, without the four `*.config` packages | 85 | not yet measured |
   | pack-validation | `pack-validation` | `ai.speckitty.charter.packvalidation` | 85 | 13 |
   | pack-check | `pack-check` | `ai.speckitty.charter.packcheck` | 90 | 4 |
   | packs | `domain+application` | `packs.domain`, `packs.application`, `packs.infra.storage.rules`, without `application.config` | 85 | 242 |
   | packs | `infra.storage` | `packs.infra.storage`, without `infra.storage.rules` | 85 | 210 |
   | packs | `infra.fetch` | `packs.infra.fetch`, without `infra.fetch.config` | 70 | 19 |

   The packs floors follow `floor5(score − 3)` of the first measured run (92.7 % and 90.7 % give 85 each, 77.3 % gives
   70). Missions takes the floor the operator ruled. Kernel and profiles were ruled 65 and 50, then raised to 75 and 90
   by the raise rule once #384's tests landed (see the amendment below).

   - **The margin** is how many detected mutants a group can lose and still pass, in the run that set its floor:
     `detected − ⌈floor × mutants / 100⌉` (kernel 289 of 378 with this pull request's triage, missions 108 of 144,
     profiles 35 of 66, `domain+application` 1519 of 1638, `infra.storage` 1899 of 2092, `infra.fetch` 208 of 269).
   - **What a floor catches.** A floor backstops a large regression: a deleted test class, a module's tests no longer
     running, a large piece of code arriving untested. It does not catch a single weakened test, which costs a few
     mutants, well inside every packs and kernel margin.
   - **Missions is near the trigger.** A margin of 7 mutants means a small change there, even moving a few lines of
     covered code, can turn the weekly run red. Profiles had a margin of 2 in the first run; after #384 and the raise to 90 it has 4, so it is near the trigger too.
4. **The packs scope.** PIT mutates `packs.domain.*`, `packs.application.*`, `packs.infra.storage.*`
   (`infra.storage.config` included, operator ruling) and `packs.infra.fetch.*` (operator ruling), and never the
   Spring wiring (`application.config.*`, `infra.fetch.config.*`) or `infra.api.*` (the REST adapter). It runs only
   the unit tests of those packages: no `*WiredTest`, and no test tagged `open-packs`, `whole-pack` or `timing`. The
   three groups are scored from the one `:packs:pitest` run.
5. **The floor check.** `pitest` is finalized by `checkMutationFloors`, which reads `build/reports/pitest/mutations.xml`
   with a lenient scan, never a strict XML parser, and writes `build/reports/mutation-floors/floors.json`. A group
   below its floor fails the task with `<path> <group>: mutation score S % is below its floor F % (#239, ADR-0062)`.
   A group without mutants, a missing report and `<mutation>` elements that cannot be read each fail too, so a broken
   run is never scored as a pass.
6. **Moving a floor.**
   - **Raise** a floor by pull request when the weekly score is 5 or more points above it.
   - **Lower** a floor only by an amendment to this ADR.
   - [#384](https://github.com/open-kitty/spec-kitty-charter/pull/384) has merged, so kernel and profiles qualified
     under the raise rule; they are raised to 75 and 90 (see the amendment below).
7. **Triage of a surviving mutant**, in this order:
   1. kill it by strengthening an **existing** test's assertion;
   2. mark it equivalent, with a one-line reason;
   3. accept it, naming an owner.

   A new test whose only purpose is killing a mutant is never an allowed outcome (DIRECTIVE_041). This pull request
   applies the order to `kernel.domain`: 14 survivors killed, 11 marked equivalent.

   An equivalent verdict is recorded in a triage file beside the work that made it; this pull request's is
   `kitty-specs/test-mutation-floors-01M6NSDR/tasks/WP05-kernel-survivor-triage/triage.md`. Stock PIT, as configured
   here, cannot mark a mutant equivalent: the `EQUIVALENT` status comes only from PIT extensions. So an equivalent
   mutant still counts as SURVIVED: it stays in the score's denominator and in every run's survivor count.
8. **The weekly scheduled run (or a manual dispatch)** (`.github/workflows/mutation-testing.yml`, `mutation-nightly.yml` until 2026-11-12) runs on a schedule and on `workflow_dispatch` only.
   - It syncs open-packs at the pin, then runs `./gradlew pitest --continue`, so every module reports even when one
     fails. The summary script's unit tests run after PIT, whatever its result, so they never keep PIT from running.
   - An `if: always()` step writes a job summary of every module and group from the `floors.json` files: mutants,
     score, test strength, uncovered mutants, floor, verdict and the classes with the most surviving or uncovered
     mutants.
   - Every module's report and `floors.json` are uploaded, on a red run too, and kept for 14 days.
   - When a scheduled run does not succeed, a timeout included, an alert job with only `issues: write` opens one
     issue labelled `mutation-nightly`, or comments on the open one. A `workflow_dispatch` with `force_issue` takes
     the same path, marked as a forced test run. Proving the alert with `force_issue` costs a full PIT run.
   - `timeout-minutes` is 90 (operator ruling). The mutation step has 80 of them, so the summary and the upload
     still run when PIT runs out of time.
9. **Never on a pull request.** No pull-request or `merge_group` trigger runs PIT, `verifyAll` contains no `pitest` or
   `checkMutationFloors` task, and the scheduled run is never part of the required check of
   [ADR-0023](/adr/0023-ci-gate-required-check/).

A run narrowed with `service/packs/pit-targets.init.gradle` (`-Dpit.classes`, `-Dpit.tests`) is not a floor
measurement: it skips the floor check, and the `floors.json` it leaves may be stale.

## Consequences

### Positive

- A fall in a mutation score that takes a group below its floor turns the weekly run red, names the module and group,
  and raises one issue. A smaller fall, inside the group's margin, leaves the weekly run green.
- The logic in `packs` is mutated, with floors where its scores are.
- The floors ratchet up by ordinary pull requests and only move down by a recorded decision.

### Negative

- A scheduled run takes about 51 minutes of mutation testing on four cores, 48 of them `:packs:pitest`, plus the
  set-up steps.
- Mutation coverage of a change is seen at the next weekly (or a dispatched) run, never in the pull request that caused it.
- The missions floor of 70 sits well below the packs `domain+application` and `infra.storage` floors until its
  score clears it by 5 points.
- A floor does not catch a single weakened test: the margins of packs and kernel absorb tens of mutants. Missions and
  profiles, with margins of 7 and 4 mutants, are close to the trigger instead.

### Risks

- A red weekly run can be ignored. The single open issue keeps it visible until a maintainer closes it.
- `packs` growth can push the run toward its 90-minute timeout. A timeout raises the issue like a failed floor.
- The score counts uncovered mutants, so moving code between modules can move a score without any test changing.

## Alternatives considered

### Option A: A survivor delta on changed classes

The QA-strategy lens of [#239](https://github.com/open-kitty/spec-kitty-charter/issues/239) preferred it, because it
never punishes retiring a tautological test. Not chosen: it needs a stored baseline and new tooling, and a fixed floor
is simpler to read and enforce.

### Option B: Gating test strength

Not chosen. Test strength ignores uncovered mutants, so it can stay high while coverage falls; it is reported instead.

### Option C: Running mutation testing per pull request

Not chosen. A full run takes about 51 minutes and would add that to every pull request, and
`DM-01M57RMMBAS7275PXGNSYJZBQY` keeps mutation testing out of the merge gate.
[ADR-0057](/adr/0057-performance-budgets-never-block-a-pull-request/) and
[ADR-0058](/adr/0058-sonarcloud-nightly-reported-and-checkstyle-complexity-per-pr/) keep slow or noisy signals off pull
requests for the same reason.

### Option D: PIT's own `mutationThreshold`, or floors in `gradle.properties`

The first design of [#239](https://github.com/open-kitty/spec-kitty-charter/issues/239) set `mutationThreshold` per
module, and asked whether the thresholds should live in `gradle.properties`. Not chosen:

- PIT's threshold is one rounded integer per module, so it cannot hold the packs groups to their own floors;
- it writes no machine-readable summary for the scheduled run's job summary and issue;
- a floor belongs in the build file of the module it holds, beside that module's PIT scope, not in a shared
  properties file.

## References

- [#239](https://github.com/open-kitty/spec-kitty-charter/issues/239) — the design and the operator's decisions
- [#384](https://github.com/open-kitty/spec-kitty-charter/pull/384) — kernel and profiles test gaps; it has merged, and the
  kernel and profiles floors are raised to 75 and 90 (amendment below)
- [#386](https://github.com/open-kitty/spec-kitty-charter/issues/386) — a pre-existing `Pep440Range.overlaps` defect
  found during the kernel triage
- [The service build guide](/guides/service-build/#mutation-testing) — how to run PIT and read the floors
- `build-logic/src/main/kotlin/charter.mutation-conventions.gradle.kts` and `MutationFloors.kt`
- `.github/workflows/mutation-testing.yml` (`mutation-nightly.yml` until 2026-11-12) and `scripts/ci/mutation_summary.py`

## Amendment, 2026-11-06: kernel and profiles floors raised

After #384 added kernel and profiles tests, a full `pitest --continue` (on #394's rebased head `684a8070`) scored
kernel 82.3 % (312 of 379 detected) and profiles 96.9 % (64 of 66). Both clear their floors by far more than the 5
points the raise rule asks for, so the operator approved raising them on 2026-11-06, by the same `floor5(score − 3)`
rule the packs floors use:

| Module | Floor | Raised to | Margin at the raise |
|---|--:|--:|--:|
| kernel | 65 | 75 | 27 |
| profiles | 50 | 90 | 4 |

The other floors are unchanged. Profiles is now close to its trigger, with a margin of 4 mutants.

## Amendment, 2026-11-06 (activations): the activations module joins the nightly

The operator ruled on 2026-11-06 that `service/activations` applies `charter.mutation-conventions`, with one
whole-module group, `activations`, at a floor of 85. This follows the rule of decision 3 (`floor5(score − 3)`): a trial
run scored 91.4 %, and `:activations:pitest` on this pull request's head scored 91.3 % (531 of 581 mutants detected,
28 survived, 22 uncovered, test strength 94.9 %), a margin of 37 mutants over the 85 % floor (494 of 581 needed).
`scripts/ci/mutation_summary.py` lists `activations` after `packs`, and the job summary shows "no report" for it when
no `floors.json` is written. The nightly's `./gradlew pitest` already reaches every module that applies the plugin, so
the workflow needs no change. The other floors are unchanged.

## Amendment, 2026-11-10 (profiles-edge): the profiles-edge module joins the nightly

`service/profiles-edge` applies `charter.mutation-conventions` directly, with one whole-module group, `profiles-edge`,
at a floor of 85. Its work package measured a mutation score of 100 % (121 of 121 mutants detected). The floor follows
the precedent of `:activations`, not `floor5(score − 3)`, which would give 95 on a module of this size: a first floor
of 85 leaves room for the module to grow before it is raised by pull request once the nightly score clears it by 5. The margin is 18 mutants
(103 of 121 needed). The group mutates `ai.speckitty.charter.profiles.application` and `ai.speckitty.charter.profiles.infra`,
without the four Spring wiring packages (`application.config`, `infra.api.config`, `infra.packs.config`,
`infra.activations.config`). These packages live in a different module from the `profiles` group's
`ai.speckitty.charter.profiles`, so the two scopes do not overlap. The nightly's `./gradlew pitest` already reaches the
module, and `scripts/ci/mutation_summary.py` lists it. The other floors are unchanged.

## Amendment, 2026-11-10 (missions-edge): the missions-edge module joins the nightly

Status: Accepted, as an amendment of this accepted ADR.

`service/missions-edge` applies `charter.mutation-conventions` directly, with one whole-module group, `missions-edge`,
at a floor of 85. The floor follows the precedent of `:activations` and `:profiles-edge`: a first floor of 85 until the
first nightly score is known, raised by pull request once the score clears it by 5. No mutation score has been
measured for this module yet, so the table states no margin. The group mutates
`ai.speckitty.charter.missions.application` and `ai.speckitty.charter.missions.infra`, without the four Spring wiring
packages (`application.config`, `infra.api.config`, `infra.packs.config`, `infra.activations.config`). These packages
live in a different module from the `missions` group's `ai.speckitty.charter.missions`, so the two scopes do not
overlap. The nightly's `./gradlew pitest` already reaches the module. The other floors are unchanged.

## Amendment, 2026-11-11 (#387, #388, #389): the nightly guards its own scope and shows its margins

No floor and no decision changes. The three follow-ups the operator ruled from the first squad are delivered as one
change:

- **Mutation testing stays out of the required check (#387).** The root build checks the task graph of every invocation:
  when `verifyAll` or any `check` depends on `pitest` or `checkMutationFloors`, however indirectly, the invocation fails
  before it runs (`MutationIsolation` in build-logic). Build-logic's `MutationWorkflowGuardTest` pins that
  `mutation-nightly.yml` has only the schedule and `workflow_dispatch` triggers, that no other workflow calls it or
  waits for it, and that no other workflow runs PIT or the floor check.
- **The module list comes from the build (#388).** `./gradlew mutationModules` writes
  `build/reports/mutation-floors/modules.txt`, one directory per module that applies `charter.mutation-conventions`.
  The nightly runs it beside `pitest`, and `scripts/ci/mutation_summary.py --modules` reads it, so a module whose PIT
  run writes no `floors.json` still gets its "no report" row. The hand-kept list is gone. It had already missed
  `:missions-edge`: the 2026-11-11 nightly showed no row for it. Without the list, the summary says so and is never
  green.
- **Margins and timed-out mutants are shown (#389).** `floors.json` gains `timedOut`, `marginMutants` (the detected
  mutants a group can lose and still pass, negative when below its floor) and `marginPoints` (the printed score minus
  the floor). The summary table shows them as the "Timed out" and "Margin" columns, so a slide shows before a floor
  trips.
- **A red night names its failing test (#461).** The mutation step's output is kept as
  `build/reports/mutation-floors/pitest-<shard>.log` in the `mutation-report-<shard>` artifacts (14 days), and the summary, which the
  alert issue quotes, lists PIT's lines about tests that fail with no mutation applied. Such a test leaves its module
  without a report. On 2026-11-11 the job log that named one returned errors and then expired before anyone read it.

## Amendment, 2026-11-12 (#461): a scheduled run, in shards, 120 minutes a shard

The operator ruled these changes after the nightly ran out of its 80-minute step two nights running.

- **A schedule, not a nightly.** The run is scheduled weekly for now; the cadence is the operator's to set, and the
  names say what runs, never when. A mutation result is worth a run only when someone acts on it, so the run follows
  the cadence its findings are triaged at. The workflow is renamed `.github/workflows/mutation-testing.yml` (name
  "Mutation testing") and its alert label `mutation-testing`. `workflow_dispatch` is unchanged. Where this ADR says
  "the nightly", `mutation-nightly.yml` or the `mutation-nightly` label, read the scheduled run,
  `mutation-testing.yml` and `mutation-testing`.
- **Shards.** PIT runs on three runners: `:packs`'s floor groups in two halves (domain+application with infra.fetch,
  and infra.storage with infra.archive, about half of its test runs each) and every other module. A module's shard
  is `-PmutationGroups=<groups>` (`charter.mutation-conventions`): it mutates and scores exactly those groups, so each
  group's score is the one a whole-module run gives, and writes `floors-<shard>.json`. Unknown names fail the run.
  The module list names each module's groups, and the summary shows "no report" for a group no shard reported. A
  listed module or group with no readable report also makes the summary script exit 1, so the summary job is red and the
  alert fires: a group no shard names would otherwise never be mutated while every job stays green. A group below its floor still
  exits 0, as the `pitest` step is what fails the run for it.
- **120 minutes a shard**, 110 of them for the mutation step, replacing the 90 and 80 of section 8.

Why: a full `:packs:pitest` measured 1h06m34s alone on an idle 4-core machine (7129 mutants), and a GitHub runner is
about 1.4 times slower through the whole mutation phase (run 43176780670), so `:packs` needs about 93 minutes on one
runner. Test bodies are about 9 % of that time; the rest is PIT's per-run overhead over 52,898 test runs, half of them
for survivors and late kills. A squad of three lenses measured this; its levers that change no floor and no scope are
the shards, three test-design fixes in this change, and two follow-ups (#530, minion JVM tuning; #531, the remaining
test fixes). Floors and the PIT scope are unchanged. The first sharded run (43209733136) took 48 minutes, the slowest
shard 47 of its 110, with every group at the score of a whole-module run.

## Amendment, 2026-11-12 (#536): the artifacts-edge module joins the scheduled run

Status: Accepted, as an amendment of this accepted ADR.

`service/artifacts-edge`, the edge of the asset, skill and references reads, applies `charter.mutation-conventions`
directly, with one whole-module group, `artifacts-edge`, at a floor of 85. The floor follows the precedent of
`:activations`, `:profiles-edge` and `:missions-edge`: a first floor of 85 until the first score is known, raised by
pull request once the score clears it by 5. No score has been measured yet, so the table states no margin. The group
mutates `ai.speckitty.charter.artifacts.application` and `ai.speckitty.charter.artifacts.infra`, without the four
Spring wiring packages (`application.config`, `infra.api.config`, `infra.packs.config`, `infra.activations.config`).
No other group mutates `ai.speckitty.charter.artifacts`, so the scopes do not overlap. The `others` shard's `pitest`
already reaches the module, and `mutationModules` lists it. The other floors are unchanged.

## Amendment, 2026-11-13 (#553): the pack-validation module joins the scheduled run

Status: Accepted, as an amendment of this accepted ADR.

`service/pack-validation` (ADR-0075) applies `charter.mutation-conventions` directly, with one whole-module group,
`pack-validation`, at a floor of 85. The group mutates `ai.speckitty.charter.packvalidation`, and no other group
mutates that package, so the scopes do not overlap.

- **The first run.** On #553 the module holds one class, `PackLoad`. PIT generated 1 mutant and killed it (100 %).
- **Why 85, not 95.** The rule of `floor5(score − 3)` would give 95. The floor follows the precedent of `:activations`
  and the edges instead, 85, because one mutant says little and the module's rulesets land next (#554).
- **The margin is 0.** With one mutant, a single survivor fails the scheduled run. It widens as #554's code lands, and
  the floor is raised by pull request once the score clears it by 5.

The `others` shard's `pitest` reaches the module, and `mutationModules` lists it. The other floors are unchanged.

## Amendment, 2026-11-17 (#554): the pack-validation margin measured, and the storage rules join domain+application

Status: Accepted, as an amendment of this accepted ADR. No floor is lowered.

Slice 5 of ADR-0075 ([#554](https://github.com/open-kitty/spec-kitty-charter/issues/554)) put the validation edge into
`pack-validation` (`PackCheck`, `PackVerdicts` and the placement rules) and the pack rules into `:packs`
(`packs.domain.rules`, and the storage rules in `packs.infra.storage.rules`). Its operator ruling R3-b (i) asks that the
margins documented here be re-set from a measurement.

- **pack-validation.** A whole-module `:pack-validation:pitest` on #554's head scores 88.7 % (330 of 372 mutants
  detected, 15 survived, 27 uncovered, test strength 95.6 %), against the one mutant of #553. The floor stays 85, which
  is `floor5(score − 3)` of this run, and the margin widens from 0 to 13 mutants (317 of 372 needed). #554's own
  classes (`PackCheck`, `PackVerdicts`, `Placement`, `LevelRules`, `OrgFragmentRules`, `PlacementCodes`) kill every
  mutant; the survivors and uncovered mutants are the round trip's (#578: `MeaningComparator`,
  `WholePackExpectation`, `RoundTripObservation`, `WholePackRoundTripRule`).
- **packs: the storage rules count with domain+application** (#554 squad-shaping Q6). `packs.infra.storage.rules`
  holds pure kernel rulesets over the one read, so it is held to the core rules' floor: the `domain+application` group
  gains the package, and `infra.storage` excludes it. The shard `-PmutationGroups=domain+application` on #554's
  head scores 90.7 % (3846 of 4240 detected, 240 survived, 154 uncovered, 31 timed out, test strength 94.1 %): the floor
  stays 85 (`floor5(score − 3)`), and the margin is 242 mutants, against 126 in the run that set it.
  The shard `-PmutationGroups=infra.storage`, without the storage rules, scores 91.1 % (3134 of 3439 detected, 170
  survived, 135 uncovered, 11 timed out, test strength 94.8 %): the floor stays 85, and the margin is 210 mutants,
  against 120.
- **The narrowed run of #554's code** (not a floor measurement): `packs.domain.rules`, `packs.infra.storage.rules`,
  `PackRefusals`, `StoreRead`, `Wording`, `CensusEntries`, `WholePackCensus` and `CompositionFactsBuilder` against the
  `domain`, `infra.storage` and `application` tests kill 717 of 732 mutants (98.0 %), against 698 of 733 (95.2 %)
  before WP10's triage (one uncovered mutant went with the dead method it mutated). The 15 left are named in the R2
  note (`docs/development/notes/pack-code-unification.md`, "Outcomes of WP10"): 11 equivalent or with no difference a
  read can show, and 4 uncovered, of which two are fail-safes no read reaches and two are exercised only from
  `:pack-validation`.

Decision 3's table carries these packages and margins.

The other floors are unchanged.

## Amendment, 2026-11-19 (#478): the pack-check module joins the scheduled run

Status: Accepted, as an amendment of this accepted ADR. No floor is lowered.

`service/pack-check`, the CLI of ADR-0075 decision 9, applies `charter.mutation-conventions` directly, with one
whole-module group, `pack-check`, that mutates `ai.speckitty.charter.packcheck` (the arguments, the config root, the
problems, the report and the main). No other group holds the package.

- **The first run.** A whole-module `:pack-check:pitest` on #478's WP06 base, after WP04's review, scores 93.2 % (139 of
  149 mutants detected, 5 survived, 5 uncovered, test strength 96.5 %). The survivors and uncovered mutants sit in
  `Arguments` (5), `PackCheckMain` (3), `Problems` (1) and `ReportWriter` (1).
- **Why 90.** The floor follows decision 3's rule, `floor5(score − 3)`, which gives 90. `:activations` followed the
  same rule: it measured 91.3 %, so the rule gave 85. `:profiles-edge` measured 100 % and took 85, not the rule's 95,
  to leave room for a small module to grow; `:pack-validation` (one mutant) and the other edges (no score yet) took 85
  after it. This module lands with its code whole and a measured score, so the rule applies as `:activations` applied
  it. The margin is 4 mutants (135 of 149 needed), as narrow as profiles'
  was when it was raised: one deleted test class of the CLI turns the nightly red.
- **The jar test stays out.** `jarTest` (the `jar` tag) runs the built jar in child JVMs inside `check`. `test` leaves the
  tag out, and PIT takes `test`'s excluded tags, so no mutant is judged by a child JVM.

The `others` shard's `pitest` reaches the module, and `mutationModules` lists it, so the workflow needs no change. The
other floors are unchanged.

## Amendment, 2026-11-20 (operator): weekly cadence, and no PIT in mission work

Status: Accepted, as an amendment of this accepted ADR. No floor is moved.

- **Cadence.** The operator ruled that the mutation run stays weekly, on the cron it has today (`43 2 * * 1`), with
  `workflow_dispatch` for a manual run. This ADR and the documents that follow it say "weekly scheduled run (or a
  manual dispatch)" where they said "nightly". The file name and the ids of earlier amendments stay as they are.
- **No PIT in mission work.** Implement, review, squad and closeout steps never run `pitest` or `checkMutationFloors`,
  a narrowed run (`pit-targets.init.gradle`) or a `-PmutationGroups` shard included, and no brief, acceptance criterion,
  NFR or Definition of Done asks for a mutation score, margin or floor, except a new module's first floor (exception 1
  below; charter, "How work lands"). Agent sessions had run PIT in mission
  work: `:packs` shards for 1h 21m in #556's implementation, and for about 85 minutes in #618's review.
- **Floors and margins**, apart from a new module's first floor (exception 1 below), are measured and moved only from
  the weekly or dispatched run's report, in a follow-up pull request after it. The amendments of 2026-11-17 and 2026-11-19 took their measurements from runs made inside missions;
  they stand, and later margins come from the scheduled run.
- **Two exceptions, and no other** (operator rulings, 2026-11-20):
  1. **A new module's first floor.** One in-mission PIT run is allowed, scoped to the new module only, solely to set
     its initial floor (decision 3's `floor5(score − 3)`). Every later move of that floor comes only from the weekly or
     dispatched run.
  2. **PIT tuning work** ([#530](https://github.com/open-kitty/spec-kitty-charter/issues/530),
     [#531](https://github.com/open-kitty/spec-kitty-charter/issues/531)). Narrowed local PIT runs are allowed, because
     PIT is the subject. The confirmation still goes through `workflow_dispatch`.
- **The root cause in open-packs.** The testing pack's directive tells agents to run mutation testing on the changed
  scope of each work package; [spec-kitty-open-packs#326](https://github.com/spec-kitty/spec-kitty-open-packs/issues/326)
  makes the cadence the project's call.

## Amendment, 2026-11-25 (#644): `:packs` runs in three shards

Status: Accepted, as an amendment of this accepted ADR (operator rulings, 2026-11-25). No floor, budget or PIT scope
moves.

The weekly run of 2026-11-23 (45101937079) failed. Its packs-core shard (domain+application with infra.fetch) ran out of
its 110-minute step and wrote no report: 44 minutes on 2026-11-16 (43794141037), over 110 a week later. The other packs
shard (infra.storage with infra.archive) went from 40 to 78 minutes.

- **Why.** The `:packs` suite grew in that week, mostly with #554: 101 more test classes (366 to 445 in a local run),
  7368 tests against 5350, and their summed time from 135 to 191 seconds; PIT sent 1431 test classes to its minion,
  against 1243, and its coverage phase took 113 seconds against 57. A narrowed local run (`pit-targets.init.gradle`)
  of `Reachability`, unchanged in that week, with `PackCompositionResolver`, compared on both commits: 263 to 340
  mutants, 6.17 to 7.81 tests per mutation, and mutation analysis from 75 to 121 seconds. Every mutant costs more, and
  there are more of them. No single test or hang accounts for it: the slow concurrency tests are tagged `stress`, which
  PIT leaves out.
- **Change.** `:packs`'s floor groups run in three shards: `domain+application` (packs-core), `infra.storage`
  (packs-storage), and `infra.fetch` with `infra.archive` (packs-edges), beside the shard of every other module. Each
  group is still scored on all of its mutants, as in a whole-module run, and the 120-minute budget stays.
- **Measured (dispatch 45618347444, 2026-11-25), and not enough.** packs-edges took 13 min 20 s and packs-storage
  76 min 21 s, but packs-core, `domain+application` alone, ran out of its 110 minutes again and wrote no report. On
  2026-11-16 the same group with `infra.fetch` took 44 minutes. The group's growth is more than the 1.6 times of the
  narrowed run; the likeliest share is `infra.storage.rules`, which joined `domain+application` by the amendment of
  2026-11-17 and is tested by the storage tests, which run about 22 tests per mutation. `domain+application` must
  therefore be split across runners (a new floor group, or one group's score merged across shards), or its mutants
  made cheaper (#530, #531), hence parts (below).
- **Parts: one floor group across shards (operator ruling, 2026-11-25, option (a)).** A floor group may declare parts
  that split its packages exactly, each package in one part (`part("domain", ...)` in `mutationFloors`), so every
  mutant lies in exactly one part. `-PmutationGroups=<group>/<part>` makes a shard mutate one part; that shard scores
  the part (`floors-<shard>.json` entries carry `part` and `parts`) but never fails on the floor. The summary job
  merges a group's parts, whose mutants are disjoint, and scores the group once with decision 5's rules: the exact
  comparison, the truncated percentages and the margins. A missing part leaves the group with no report; parts that
  disagree, or a group reported whole and in parts, make it unreadable; a merged group below its floor fails the
  summary job, so the run is red and the alert fires. A whole-module run still scores the group whole. Floors, the
  PIT scope and the cron are unchanged. `domain+application` runs as three parts: `domain`, `application` and
  `rules` (`infra.storage.rules`), so the run has six shards: those three, packs-storage, packs-edges and others.
  Measured (dispatch 45652654509, 2026-11-25), every shard within its 110 minutes and the run green, the summary
  scoring `domain+application` once from its three parts: packs-domain 60 min, packs-application 30, packs-rules 12,
  packs-storage 77, packs-edges 12 and others 29. **packs-storage is the shard at risk**: on the same storage code it
  took 76 min 21 s (45618347444), 108 min 9 s (45640124780) and 77 min 6 s (45652654509), so a slow runner brings it
  within two minutes of its 110. The plan, ruled by the operator on 2026-11-25 and tracked in
  [#657](https://github.com/open-kitty/spec-kitty-charter/issues/657): land the parts with storage at risk, let #530
  and #531 make its mutants cheaper first, and split `infra.storage`, one flat package, into class-pattern parts if a
  weekly run takes it over about 95 minutes.
  Superseded in part by the 2026-11-30 amendment below (#686).
- **Routing, first measured.** `:routing` joined the run without a measured first floor: its floor of 90 came with
  `aa1ae67b`, and the weekly run of 2026-11-23 measured it at 66 of 79 (83.5 %). The operator ruled on 2026-11-25 to
  keep 90 and add the missing tests: #655 strengthens two existing tests, and a narrowed local run measured 74 of 79
  (93.6 %, margin 2), confirmed by dispatch 45652654509 (79 mutants, 93.6 %). The five survivors left are equivalent
  ([routing survivor triage](/plans/engineering-notes/routing-survivor-triage-2026-11-25/)).
- **Not done.** The minion JVM flags (#530) and the test fixes of #531 remain open; they cut the cost of a mutant, where
  this change only spreads the mutants over runners, a group's parts included.

## Amendment, 2026-11-30 (#686): class-name pattern parts, and packs.domain in three parts

Status: Accepted, as an amendment of this accepted ADR, under the PIT-tuning exception. No floor is moved.

- **Why.** The first weekly run with six shards (46342756448, 2026-11-30) was green, but the packs-domain shard's
  mutation step took 107 of its 110 minutes, from 60 on 2026-11-25, as ADR-0082 moved walks and rules into
  `packs.domain`. A slow runner would time it out, and `domain+application` would have no report again (#644).
- **Parts by class-name pattern.** A part entry is now a package (with its sub-packages) or a class-name pattern
  `<package>.[X-Y]*`: the top-level classes directly in that package whose simple name starts with a capital from `X`
  to `Y`, with their nested classes. A class belongs to the part with the **most specific** entry that holds it: a
  pattern before its package, a sub-package before its parent. This replaces the nesting refusal that came with the
  parts of 2026-11-25 (#644). The part that names a group package holds the rest of it, so every class of the
  group lies in a part, new sub-packages and names no pattern covers included. The partition is refused, at
  configuration, when two parts hold the same classes (the same package, or overlapping patterns of one package), when
  a group package is not named by exactly one part, when an entry lies outside the group or inside its excludes, or
  when a part names classes inside another part's package that lies inside its own (that part's shard excludes the
  other's package, and PIT cannot take a class back in).
- **Exactly one part, per mutant.** A part's shard scores a mutant only when its part is the one that holds it;
  nothing is counted twice. On a mutant another part holds, the shard fails the check with one line per class, naming
  that part. A pattern holds whatever its PIT glob takes, a capitalized sub-package included, and a package entry may
  not be capitalized, so the shard that mutates a class is the part that holds it. A class no part holds cannot occur:
  the part that names a group package holds the rest of it, and configuration refuses a partition that leaves a gap. A
  whole-module run scores the group whole, by its packages, and needs no part.
- **One shard, one part of a group.** `-PmutationGroups` refuses groups or parts whose excludes would drop each
  other's classes, such as two parts of one group, or `infra.storage` with `storage.rules`.
- **PIT scope of a part.** A package entry mutates `<package>.*`, a pattern one glob per capital (`<package>.A*` and so
  on: PIT's globs have only `*` and `?`). A part also excludes every other part's entry inside its own packages.
- **Change.** `domain+application` runs as five parts: `domain` (the rest of `packs.domain`: classes P to Z, other
  names and the other sub-packages), `domain.a-o` (its top-level classes A to O), `domain.rules`, `application`, and
  `storage.rules` (`infra.storage.rules`, renamed from `rules`, and its shard from packs-rules to packs-storage-rules,
  so that the two rules parts read apart). On the run of
  2026-11-30 the three domain parts carry about 41, 29 and 30 % of the domain shard's 20 931 test runs. The run has
  eight shards, and `MutationWorkflowGuardTest` holds them to the parts `:packs` declares. Floors, the PIT scope, the
  cron and the 120/110-minute budget are unchanged.
- **#657.** `infra.storage` can now be split the same way, for example `part("rest", "...infra.storage")` and
  `part("a-k", "...infra.storage.[A-K]*")`, once a weekly run takes packs-storage over about 95 minutes (84 on
  2026-11-30). Superseded by the 2026-12-19 amendment below.

## Amendment, 2026-12-19 (#657): infra.storage in two parts

Status: Accepted, as an amendment of this accepted ADR, under the PIT-tuning exception. No floor is moved.

- **Why.** The weekly run of 2026-12-14 (49201080161) was green, but packs-storage took 106 of its 110 minutes (85 on
  2026-12-07), over the 95 that #657 set as its trigger. The group has 4133 mutants, from 2092 when first measured, at
  25.6 tests per mutation; its score is 89.6 % (floor 85, margin 191) and its test strength 93.7 %. The time grew with
  the code under test, not with a slower runner or one costly test: PIT's slowest storage test took 12 s, and PIT runs
  a mutant's covering tests fastest first and stops at the first kill. A shard that times out writes no report,
  and the group then has no score.
- **What the group verifies, and why it stays.** It holds the pack store's tests (reading, parsing and validating
  pack files, and the file-set fingerprint) to detecting 85 % of the mutants of `infra.storage`, the code through
  which every pack the service serves is read. The run gates no pull request (Status, above); its cost is runner time
  once a week. Narrowing its scope or moving its floor is not a PIT-tuning change and is left to the operator.
- **Change.** `infra.storage` runs as two parts: `storage.a-m` (its top-level classes A to M, about 46 % of its code
  lines) and `storage` (the rest: classes N to Z, other names, and the sub-packages `config` and `markdown`), shards
  packs-storage-a-m and packs-storage. The run has nine shards. Floors, the PIT scope, the cron and the 120/110-minute
  budget are unchanged.
