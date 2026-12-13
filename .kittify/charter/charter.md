# Project Charter — curated companion

<!--
This file is a hand-authored, display-only companion to the authoritative
`.kittify/charter/charter.yaml`. It holds the human *rationale* behind your
project's governance and doctrine.

It is NEVER a charter-resolving input, and `charter generate` NEVER overwrites
it. Keep it in step with charter.yaml's governance and activation sections.
-->

Interviewed with the operator on 2026-10-18. Amended 2026-10-27 (operator): the round-trip
rule of PROJECT_002 reads as equality of meaning (ADR-0036). Amended 2026-10-28: rules for
orchestrating cloud sessions, and the rewrite is designed without regard to core. Amended
2026-10-29 (operator): until the service is incorporated into core, PROJECT_002's first two
failures are judged against the charter's own model, contract and packs (epic #186). Amended
2026-11-05 (operator): the whole-pack round trip is a gate before merge (epic #186). Amended
2026-11-10 (operator, charter #456 to #458): the charter's model is the canonical data model, and
legacy shapes get no compatibility. Amended 2026-11-11 (operator, ADR-0070): the round-trip gate
runs over charter's own example packs; spec-kitty-open-packs proves its content against a pinned charter release.
Amended 2026-11-11 (operator, issue triage Op 01M75XTFKEJG0AGWB78QZMCC12): rules for filing and
closing issues. Amended 2026-11-20 (operator): mutation testing never runs in mission work; only the
weekly scheduled run (or a manual dispatch) runs it (ADR-0062). Amended 2026-11-22 (operator): nits
and minors are folded before the merge. Amended 2026-11-25 (operator): reviews run in the child
session (runner), with subagents, and every commit a Claude agent session makes ends with the
trailer `Co-Authored-By: Claude <noreply@anthropic.com>`; no commit or PR names a model. Amended
2026-12-08 (operator, #699): the "Purpose before proxy" directive binds this repository's work and
wins over conflicting text; the fold rule, review squads, review labels and test-first are
reconciled with it. Amended 2026-12-11 (operator, #699): the directive's text is read from the
foundation pack (DIRECTIVE_056), and a finding below HIGH is deferred only when its size warrants
it; the runner sizes review without a fixed squad trigger, and the severity scale leaves
PROJECT_002's failures and the required gates in force. Amended 2026-12-13 (operator): review
follows proportionate review and corroboration; independence is a characteristic of the
assessment, not of the reviewer, and no separate session, model or profile is required merely to
satisfy a nominal independence criterion.

## What this repository is for

The Java 25 charter offering service that replaces core's Python charter by rewrite
(ADR-0008), and the charter contract it serves (`contracts/charter/`, ADR-0002). Core's
Python charter stays in core as the oracle; core vendors the contract and generates its
DTOs from it.

## What must never go wrong

1. **Divergence from the charter's own model.** The governance content the service answers
   matches the charter's own model, contract and packs.
2. **Breaking the OpenAPI contract.** The service honors the contract, and contract changes
   follow the contract's own versioning rules (ADR-0022: the 0.x line may break on a minor,
   with a `### Breaking` CHANGELOG entry; no released contract is broken incompatibly).

Until the service is incorporated into core, core is not a consumer of the service or its
contract, so both are judged against the charter's own model, contract and packs, not core's
current behavior (operator ruling, epic #186, 2026-10-28). When the service is incorporated
into core, the oracle and core-compatibility clauses return; that work is planned then.

Also: pack YAML always round-trips without loss of meaning, proven on charter's own example packs
(ADR-0070; ADR-0036: the same
meaning, not the same bytes, so formatting and comments may change), and no unverified
dependency enters the build. None of these is traded for speed, and no exception is granted for the first
two.

## How work lands

- Non-trivial work runs as a spec-kitty mission; a small ad-hoc fix runs as an Op. Both
  land by pull request.
- Contract, architecture and domain changes get **adversarial review proportionate to their
  risk** at the plan point and before merge, then operator approval (amended 2026-12-08). The
  review follows **proportionate review and corroboration** (operator, 2026-12-13). Its purpose
  is to improve confidence in the correctness, suitability and consequences of a contribution,
  and the runner selects the review arrangement in proportion to the consequences, uncertainty
  and nature of the work. Where more assurance is warranted, the runner considers deriving
  conclusions directly from the relevant evidence, reproducing reported behavior or experimental
  findings, challenging assumptions and competing interpretations, applying complementary
  disciplinary perspectives, and separating production, assessment and acceptance. A separately
  reproduced behavioral result is useful corroboration even when the same model family performed
  both executions. Independence is a characteristic of an assessment and its relationship to the
  work, not of the reviewer: separate actors, sessions, profiles, models, organizations and
  evidence sources may reduce correlated errors, anchoring and conflicts of interest, but none
  establishes independence merely by being different. No different model, profile or session is
  required merely to satisfy a nominal independence criterion, and complete independence is not a
  prerequisite for useful assurance. The review states how it was arranged and why, what it
  actually did, and the limitations that materially affect confidence in its conclusions, not
  ritual disclaimers.
- A call made without review is logged as an open review item, never left implicit.
- **No PIT in mission work: only `mutation-testing.yml`'s weekly scheduled run (or a manual dispatch) runs it**
  (operator, 2026-11-20; ADR-0062). Implement, review, squad and closeout steps never run `pitest` or
  `checkMutationFloors`, narrowed runs included, and no brief, acceptance criterion, NFR or Definition of Done asks for
  a mutation score, margin or floor, except a new module's first floor (below). Apart from that first floor, floors and
  margins are measured and moved only from that workflow's report, in a follow-up pull request. This overrides the
  open-packs testing doctrine's "run it on the changed scope under review". Two exceptions, and no other (operator,
  2026-11-20): a **new module** may take one in-mission PIT run, scoped to that module only, solely to set its first
  floor; and **PIT tuning work** (#530, #531) may run narrowed PIT locally, confirmed through `workflow_dispatch`.
- **Issues stay small** (operator, 2026-11-11; the detail is in
  `docs/development/issue-tracker.md`):
  - **Every finding is handled when the work lands** (operator, 2026-11-22, made proportionate
    2026-12-08, 2026-12-11; "deferred nits and minors tend to cause big problems later on"). The
    scale:
    - **HIGH** (critical or major): a correctness, data, security or contract risk, or a
      PROJECT_002 failure. Fixed before the merge; never deferred.
    - **MEDIUM**: a defect or a maintenance cost that matters but is not HIGH. Fixed before the
      merge. Deferred only when the size of its fix warrants it, and then filed with the
      `follow-up` label.
    - **LOW** (a minor) and **NIT**: folded into the pull request before it merges, also when it
      predates the change. Deferred only when the size of its fix warrants it, and then recorded
      under "Not done" with that reason. It is never filed.

    A finding that needs an operator decision is escalated to the operator, not deferred.

    Only the operator accepts a deviation from this: a HIGH merged unfixed, a finding deferred for a
    reason other than its size, a MEDIUM deferred without a follow-up, or a LOW or NIT filed as an
    issue. PROJECT_002's non-negotiable failures and the required gates stay in force: this scale
    does not relax them. The boy-scout rule files only defects found outside the Mission's
    domain, not tidy-ups.
  - Every Mission closeout and landing closes the issues it delivered, with evidence, and ticks
    the parent epic.
  - An auto-filed follow-up carries the `follow-up` label and expires after 21 days without a
    milestone or assignee.
  - Pack content is filed in `spec-kitty-open-packs`, and core work is not filed here until
    incorporation.
  - The native issue type is the only kind carrier.

## Designing during the rewrite

While the charter service is rewritten, work is designed against this repository's own model,
contract and packs, as if core did not exist (operator, 2026-10-28; epic #186):

- No compatibility with core's current formats or behavior, and no "core first" ordering.
- No core issues as prerequisites; pack divergences are fixed in `spec-kitty-open-packs`.
- **The charter's model is the canonical data model** (operator, 2026-11-10; charter #456 to #458).
  The shapes packs carry today grew incrementally and were never redesigned; they are not set in
  stone. A change defines the rationalized shape and replaces the old one outright: no deprecation
  window, no reading of the old shape beside the new one. `spec-kitty-open-packs` follows the
  model to stay valid; core aligns once the API is functional and released, through the generated
  client.
- **Tests and examples carry only the canonical shape.** An old or invalid shape appears in a test
  only to exercise an error-handling path (an invalid pack or invalid content), never as a
  supported input. Fixtures, example packs and contract examples are updated with the model,
  never exempted from a parity or round-trip check.
- Core changes when the service is incorporated into core; that work is planned then.
- This repository's own org layer is lost under the as-is CLI, and that is accepted (operator,
  2026-11-05; open-packs #118). `.kittify/config.yaml` registers `packs/internal` and `packs/qa` by
  path, and once synced they declare `depends_on`, which CLI 4.0.0rc8 rejects. `charter status` and
  `charter context` still exit 0; `doctor charter-packs` exits 1 and names the fault.

## Orchestrating cloud sessions

When a session hands Missions to child cloud sessions, it follows these rules. The detail is in
`docs/development/cloud-session-setup.md` ("Running several cloud sessions").

- Session tooling (the Spec Kitty CLI, CodeGraph) is installed by the environment setup script,
  never per session.
- Sibling repositories are cloned read-only; child sessions are not given push access to them.
- A child session that needs to write to a sibling repository writes draft issues into its Mission
  research directory, with `open-packs#TBD-<slug>` placeholders; the orchestrator files them and
  replaces the placeholders before merge.
- An ADR number is chosen when the ADR is written, against `main` and the open PRs.
- A session the permission classifier blocks is replaced, not retried.
- No reviewer sessions (operator, 2026-11-25): the child session (runner) runs its own adversarial
  review with in-session subagents, handles each finding by severity ("How work lands"), confirms
  how each was handled and posts the review as an "Adversarial review (in-session subagents)"
  comment (amended 2026-12-08). The comment describes the review actually performed and the
  limitations that materially affect confidence in it ("How work lands", amended 2026-12-13).
- Every commit a Claude agent session makes in this repository ends with the trailer
  `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name (operator, 2026-11-25). No
  commit message or PR body names a model. This replaces the earlier rule, set in session briefs,
  of adding no Co-Authored-By trailer.

## Purpose before proxy

The operator adopted this directive on 2026-12-08 (#699) as binding on all work in this
repository. It wins over any conflicting text here, in `AGENTS.md` and in the docs, and that text
was amended with it. The integrity protections, PROJECT_002's non-negotiable failures, the
required `CI gate / gate` check and the release requirements stay in force.

The directive's text lives in one place: `DIRECTIVE_056` ("Purpose Before Proxy") in the
`spec-kitty-open-packs` foundation pack, at
`packs/foundation/directives/056-purpose-before-proxy.directive.yaml` (open-packs #366, `f3349a7`).
Read it there; this file does not restate it.

How it reads against the rules above:

- Review is proportionate ("How work lands"); the operator approval and the gates below are not
  relaxed by it.
- Existing retired-name scans stay: they guard against a retired shape coming back. A new one is
  added when a retired name could return through a real path, not because an earlier Mission had
  one.

## Gates before merge

- `./gradlew verifyAll` on **Java 25**, with strict SHA-256 dependency verification: the
  charter's own contract checks, contract validation and generation, unit tests, the
  ArchUnit gate, the contract scenarios and the whole-pack round trip over charter's example packs (ADR-0070). CI never builds with
  `-Pcharter.javaVersion=21`.
- The **Java style check** on hand-written sources, wired into `verifyAll`: palantir-java-format
  (Spotless) and Checkstyle, with Error Prone, NullAway and doclint beside them. What each
  gate covers: `docs/guides/service-build.md`.
- The **whole-pack round trip** (`:pack-validation:wholePackRoundTrip`), required through `CI gate / gate` for every
  pull request that changes the contracts, the service or the build (operator ruling, 2026-11-05; epic #186).
- The docs checks: `check_docs.py` (all eight), markdownlint-cli2 and cspell.

## Practices in force

- **BDD / specification by example:** scenarios first; `contracts/charter/scenarios/`
  drives the implementation.
- **Test first** where it gives useful feedback, design discovery or defect reproduction
  (amended 2026-12-08, "Purpose before proxy"); the pull request reports the actual sequence.
  Tests are held to the same quality bar as production code: no fake green, outcome assertions,
  tests as scaffold rather than friction, and no test added only to move a count or a score.
- **Domain-driven design** in core's charter vocabulary.
- **C4** levels for architecture documentation.
- **Boy-scout rule**, reconciled with smallest-viable-diff by the
  change-scope-tensions directive.
- Architectural integrity, decision documentation, specification fidelity, conceptual
  alignment, living documentation and supply-chain safety.

Everything else in the offering stays available, but not in force.

## Known gaps

- `charter consistency-check` reports the two activated glossary packs as missing from
  the compiled catalog: `generate` does not compile glossary packs.
- Some generated artifacts still read the wording from before the 2026-12-08 amendment: mandated
  squads, the "dropped" disposition and absolute test-first. They are the PROJECT_001 directive
  and its tactic, `review-policy-tactic`, `how-we-apply-directive-001`,
  `how-we-apply-directive-034`, and the quality-gates and testing style guides. The DIRECTIVE_034
  summary in `charter.yaml` also reads test-first as absolute; it is open-packs content and changes
  there (`tdd_required` stays).
  This file's text governs. This repository owns the model and the approach, open-packs owns the
  content, and core's tooling follows: the generated artifacts align when open-packs carries the
  amendment and core regenerates them, not through a change here.
