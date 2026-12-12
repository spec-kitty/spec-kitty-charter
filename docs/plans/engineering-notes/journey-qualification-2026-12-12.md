---
okf_version: "0.2"
title: "Journey scenario qualification, 2026-12-12"
description: Each @WIP user-journey scenario run against the service at 914d0e6 and classified as passing, a real gap, or wrong against an accepted record, with its evidence.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - context/user-journeys
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
audience:
  - profile: governance-lead
    guidance_text: Read the summary and "Corrections proposed" for what needs a ruling.
  - profile: charter-service-contributor
    guidance_text: Read the table for the evidence behind each tag, and "How it was run" to repeat a run.
---

<!-- cspell:ignore appsec behaviour organisation specialisation -->

# Journey scenario qualification, 2026-12-12

**Status: an assessment.** The Architect's rule for this work (via the dispatcher, 2026-12-12): "establish actual
supported behaviour. Changing documentation status alone does not constitute qualification." So a tag came off only
where a run passed. The service's behavior was not changed to make a scenario pass.

## Summary

The 12 journey files in `contracts/charter/scenarios/journeys/` hold 46 scenarios, and 28 of them were tagged `@WIP`.
(A `grep -c @WIP` counts 29: the 29th match was journey 12's comment line `# @WIP until slice F`.) Every `@WIP`
scenario was run against `main` at `914d0e6` with the tag filter lifted:

| Classification | Count | Tag |
| --- | --- | --- |
| (a) Passes now: bound in the existing step vocabulary, or already bound, and the run is green | 11 | Removed |
| (b) Fails on a real gap or defect, or needs a ruling first | 7 | Kept, with the reason as a comment |
| (c) Wrong or obsolete against an accepted ADR, a ruling or the journey page's allocation | 9 | Kept, text unchanged, correction proposed below |
| (d) Cannot be executed here | 1 | Kept; its service half is bound and passes |

Ten scenarios were newly bound. Journey 12's step walk (#572, closed) already passed as written once slice F had landed. Its tag was simply never
taken off.

One (b) is a defect, filed as **#707**. With a role pinned to a human-performed profile, the service answers only that
profile, never its human specializations. ADR-0078 decision 3 says a pin narrows the candidates to the pinned profile
"and its in-force specializations"; ADR-0032 decision 4 and journey 11 step 6 agree. ADR-0078 decision 4 (a human
profile serves another role only through a pin) does not exclude them, so this breaks an accepted decision.

*Clarified 2026-12-12, after the fix:* #714 fixes #707, and journey 11's "A specialisation of the human reviewer
profile still fits" loses its `@WIP` in that pull request, on a passing run of `CharterContractSuite`. The counts
above are those of the qualification run.

The other (b) items are known gaps or need a ruling first:

- a pinned pack version is not held and the outdated notice is not built: ADR-0085 decisions 2 and 3, triage T6 (the 2026-12-12 triage on branch `claude/charter-service-triage`);
- a removal entry has no shape: ADR-0030 decision 7;
- the login flow is not decided: ADR-0034 decision 5, ADR-0041, #127;
- no `supports` relation links a companion asset to a rule (journey 06 lists it as missing); only a guard links to an
  asset, by `implemented_by` (ADR-0054 decision 3). Whether `supports` joins the vocabulary needs a ruling.

## How it was run

The scenarios run in `deployable`'s Cucumber suite. `CharterContractSuite` excludes `@WIP`, so this run used a local
suite that was not committed: it is the same as `CharterContractSuite`, except that it selects
`scenarios/journeys`, has no tag filter and writes a Cucumber JSON report. Two probe scenarios, also not committed, gave
the journey 09 and journey 05 evidence below.

```shell
./gradlew :deployable:test --tests 'ai.speckitty.charter.deployable.bdd.JourneyQualificationSuite' --continue
```

Every bound scenario also passes under `CharterContractSuite` in the final run: `CharterContractSuite` plus
`JourneyQualificationSuite`, 1628 tests, `CharterContractSuite` green. Of the 17 still `@WIP` in the qualification
suite, 15 have undefined steps, 1 fails (#707) and 1 passes (journey 10's write-through, the (d)).
That suite also applies the hooks every contract scenario runs: the response schema check, the fingerprint rule and
the link checks.

A bound scenario keeps its title and its meaning. Its steps are the vocabulary of
`contracts/charter/scenarios/README.md`, and its fixtures are inline, or charter's example packs (ADR-0070). Where a
fixture names something the example packs lack, the scenario writes it inline under the name the journey uses
(`qa`, `security-audit`, `human-reviewer`).

## Qualification table

| Journey | Scenario | Class | Evidence (run at 914d0e6) |
| --- | --- | --- | --- |
| 01 | A new project activates the sane-defaults preset of the minimal built-in pack | (c) | Steps undefined. Its "the active charter names the preset" contradicts the ActivationConfig ruling (2026-10-31: applied presets are not in the document). Applying a preset is built (`activation-presets.feature`) |
| 01 | The first Mission starts against the active charter | (c) | Steps undefined. Out of the service's scope: starting a Mission is core's act (journey 01 step 6); the service's half is the step's action context, which journey 12's walk already asserts |
| 02 | Deactivating an optional directive removes it from the effective set | (a) | Bound: `PUT …/exclusions/directive/STYLE` gives 200; the effective read gives `state excluded`, `reason deactivated`; the stored document lists `deactivated.directive [STYLE]`. Passed |
| 02 | Deactivating a required directive is refused | (a) | Bound: a governing preset requires GUARD (ADR-0031). The deactivation gives 409 `artifact_required` with `requiredBy/0/packId qa`, and GUARD stays `active`/`required`. Passed |
| 03 | A plain-language request is matched to a mission type | (c) | Steps undefined. Out of the service's scope, by journey 03 step 2: the client chooses the mission type, and the service only offers them |
| 03 | A profile is chosen for the request's role | (a) | Bound: small-change's step asks for implementer; step profile selection answers `implementer-ivan in built-in as primary`. Passed |
| 04 | A project of the organisation gets the required preset | (a) | Bound: GUARD, a must-have item of `house-rules`, reads `required: true` before the preset is applied (the required floor holds whether or not a project applies the preset, ruling 2026-11-06); applying it gives 200 with `applied [directive:GUARD]`, and GUARD stays `required`, `active`. Passed |
| 04 | A locked directive cannot be deactivated by a project | (a) | Bound: qa's policy.yaml locks GUARD. The deactivation gives 409 `artifact_locked`, `requiredBy/0/packId qa`, and GUARD stays `active`/`locked`. Passed |
| 05 | Removing one Python toolguide leaves the rest of the pack in the offering | (b) | Steps undefined. Probe: a derived pack whose policy.yaml holds `removals:` is refused, `validation_failed`, "1 fault(s), the first at policy.yaml". The policy schema is closed (`schema_version`, `kind_defaults`, `artifacts`, `role_pins`), and ADR-0030 decision 7 leaves the removal entry to a later record |
| 05 | Removing a locked Python artifact is refused | (b) | As above: no removal entry exists, so there is nothing to refuse with `governance_policy_violation` |
| 06 | A companion asset that supports a rule is registered with the pack | (b) | Steps undefined. No `supports` relation exists (graph-shard relation enum), and journey 06 lists it as missing. ADR-0054 decision 3 links only a guard to an asset, by `implemented_by`. No ADR rules either way, so this needs a ruling |
| 06 | A published pack version can be registered by others | (a) | Bound: `POST /packs` with a git source at `refs/tags/v1.0.0` succeeds and is pinned to the tag's commit; `/packs/rules` reads `version 1.0.0`; an activation pinned to `rules` at `1.0.0` is created (201) and holds the pin (`pinNotHeld []`) with GUARD `active`. The pack is named `rules` because the Background's `qa` is configured, not registered. Passed |
| 07 | A mission type whose steps ask for roles is registered | (a) | Bound: `PUT /packs/appsec` with the archive succeeds; the step read answers `role reviewer`. Passed |
| 07 | A specialist profile is chosen for the role it performs | (a) | Bound: appsec-reviewer `specializes_from` built-in's reviewer-renata; the audit step answers `appsec-reviewer in appsec as primary`. The model has no mission-type context, so the specialist for security-audit is read as the deeper specialization in the closure. Passed |
| 07 | The fallback profile is chosen when no specialist fits | (c) | Steps undefined. "The fallback profile generalist performs the role scribe" cannot hold: a fallback is role-neutral, `role: generic` (ADR-0068 decision 4) |
| 08 | The selection order decides which artifact a step resolves to | (c) | Steps undefined. Selection order is a profile rule (ADR-0032 decision 3, ADR-0078 decision 2; journey 08 step 5), not a tactic rule. Tactics apply by activation; nothing selects one per step. Between two versions of the same artifact id, the layer merge and `overrides` decide, which is not selection |
| 08 | A fallback applies when nothing specific fits | (c) | As above. The profile fallback is built (`step-profile-selection.feature`) |
| 08 | A step with nothing to resolve is reported as not found | (c) | As above. The profile `no_profile_matched` is built |
| 08 | A tie is left open | (c) | As above. The profile tie is built (org-base reviewer) |
| 09 | A new pack version does not change a project that has not opted in | (b) | Steps undefined. Probe: a document pinning qa 1.0.0, then registering 1.1.0 (a new governing preset requiring B), gives B `active`/`required` and `/skipped` `pinNotHeld [qa 1.0.0]`. The pin is not held, so the effective set changes, and no outdated notice is answered (ADR-0085 decisions 2 and 3; triage T6). The title's "has not opted in" is the pre-ADR-0085 wording; the Given pins |
| 09 | Opting in updates the active charter to the new version | (b) | Probe: re-pinning to 1.1.0 gives 200 and `pinNotHeld []`. Moving the pin works, but "no longer told it is outdated" cannot be observed while the notice is not built |
| 10 | A hosted service refuses a caller without a login token | (b) | Steps undefined. The only token is the worktree token (bound scenario 1). The login flow and token format are left to later records (ADR-0034 decision 5, ADR-0041); see #127 |
| 10 | A change to the active charter is written through to the hosted service | (d) | Bound, the service half passes in-process: `PUT /activations/team` with If-Match gives 200; reads answer the update and GUARD is `active`/`selected`. A hosted deployment cannot be run here, and how a hosted caller signs in is not decided (ADR-0034 decision 5), so the tag stays |
| 10 | On a cold start the local active charter wins visibly | (c) | Steps undefined. ADR-0084 decisions 2 and 3: a local copy never competes, the service's document stays the record, and ADR-0033's "local wins" is superseded (journey 10 step 6 as #705 words it) |
| 11 | Every review step resolves to the human reviewer profile | (a) | Bound: reviewer is pinned to the locked, human-performed human-reviewer (role operator, alt-role reviewer). The review step answers `human-reviewer in suspicious as alt`; the effective profile reads `performer human`, `role operator`. The selection answer carries no performer, so a second read checks it. Passed |
| 11 | A project cannot unpin the human reviewer | (a) | Bound: a project pack re-pinning reviewer is refused at registration, 422 `role_pin_conflict`, with a detail naming `suspicious`, and `/packs/project` is 404. Passed |
| 11 | A specialisation of the human reviewer profile still fits | (b) | Rewritten and bound; it stays `@WIP`. Selection's context is language and framework only (ADR-0078 decision 2), so the original "security review step" is written as Java work, with a control for no context. It fails: with `language=java` the service answers `human-reviewer`, not `human-appsec-reviewer`. `ProfileSelection.performer` admits a human candidate only when it is the pinned profile itself, against ADR-0078 decision 3. Defect **#707** |
| 12 | Every step comes with the context and prompt to act on | (a) | Already bound (`MissionWalkSteps`); passed as written. The comment kept it `@WIP` until slice F (#537), which has landed |

## Corrections proposed

None of these is applied: each changes what a scenario means, so it is for the Architect (the meaning) and the
operator (the record). The wording follows #705, which aligns the journey pages with ADR-0084 and ADR-0085.

- **01, preset.** Drop "the active charter names the preset"; keep "every artifact the preset selects is in the
  effective set". Journey 01 still names `sane-defaults`; charter's example built-in pack holds `default` and
  `minimal`. Bound as `PUT …/presets/minimal`, it would pass on the built behavior.
- **01, first Mission.** Recommended: delete it, since journey 12's walk already asserts the step's action context
  (DIRECTIVE_041: no duplicate assertion). The alternative is to replace it with the service's half, "the first step
  of a mission type the preset selected has an action context under the active charter".
- **03, matching.** Replace it with "the offering lists the mission types the active charter puts in force", or drop
  it: the match is the client's.
- **07, fallback.** Restate it as "when no profile in force takes the role scribe, the declared fallback answers,
  marked fallback". The fallback declares `role: generic`.
- **08, the four.** Recommended: delete all four. The built profile rules are already asserted in
  `step-profile-selection.feature` (tie, org-base reviewer; fallback; `no_profile_matched`), so restating them over
  profiles would duplicate those (DIRECTIVE_041). "The project's tactic is chosen over the org's" has no profile
  counterpart: a pin or a specialization decides, never the level. At most one journey-level scenario that points at
  the existing ones would stay.
- **09.** Retitle the first scenario "A pinned project stays on its version when a newer one is registered", and keep
  both `@WIP` until ADR-0085 decisions 2 and 3 are built, which T6 is to rule on.
- **10, write-through.** Get a ruling that "hosted" does not change what the service promises (ADR-0034: one service,
  two deployment options) and retitle on it. The tag can then come off on the run already recorded.
- **10, cold start.** Restate it as "a client's differing local copy does not change the stored active charter"; how
  to answer a discrepancy is the operator's decision (ADR-0084 decision 3).

## Not verified

- macOS, a container image, or a hosted deployment: every run was the in-process suite on Linux.
- Open-packs content: the bound scenarios use inline packs and charter's example packs.
- Whether the (c) corrections, once applied, pass: only the 01-preset rewording was checked against the built
  operation (`activation-presets.feature`), not run as written.
