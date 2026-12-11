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
reconciled with it.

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
  runner sizes the review: a squad of lenses when the change could cause a failure named under
  "What must never go wrong" or moves a module boundary, fewer lenses otherwise. The review
  states what it covered, what it left unverified and how independent it was.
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
  - **Findings are handled by severity** (operator, 2026-11-22, made proportionate 2026-12-08;
    "deferred nits and minors tend to cause big problems later on"). The scale:
    - **HIGH**: a correctness, data, security or contract risk, or a PROJECT_002 failure. Fixed
      before the merge.
    - **MEDIUM**: a defect or a maintenance cost that matters but is not HIGH. Fixed before the
      merge, or filed with the `follow-up` label when the fix does not belong in this change.
    - **LOW** (a minor) and **NIT**: folded into the pull request before it merges by default,
      also when it predates the change. When folding it is wrong for this change, needs an
      operator decision or collides with work in progress, it is recorded under "Not done" with
      that reason. It is never filed.

    Only the operator accepts a deviation from this: a HIGH merged unfixed, a MEDIUM neither fixed
    nor filed, or a LOW or NIT filed as an issue. No deviation is accepted for a PROJECT_002 failure
    or a red required gate: those are never merged. The boy-scout rule files only defects found
    outside the Mission's domain, not tidy-ups.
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
  comment (amended 2026-12-08). The comment states the review's actual independence: the
  subagents run in the runner's session, on the runner's model, from a brief the runner wrote, so
  they are independent of the runner's context but not of its framing. It is not called
  independent without that statement.
- Every commit a Claude agent session makes in this repository ends with the trailer
  `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name (operator, 2026-11-25). No
  commit message or PR body names a model. This replaces the earlier rule, set in session briefs,
  of adding no Co-Authored-By trailer.

## Purpose before proxy

The operator adopted this directive on 2026-12-08 (#699) as binding on all work in this
repository. It wins over any conflicting text here, in `AGENTS.md` and in the docs, and that text
was amended with it. The integrity protections, PROJECT_002's non-negotiable failures, the
required `CI gate / gate` check and the release requirements stay in force. Until the directive
lands in the `spec-kitty-open-packs` foundation pack, this section quotes it; once it lands, this
quote is replaced by a pointer to the pack, which becomes its single authoritative home.

<!-- The directive is quoted verbatim. -->
<!-- cspell:ignore realise behaviour artefacts -->

> Engineering practices exist to realise benefits. Observable adherence is not a substitute for those benefits.
>
> Verification
> - Verify meaningful behaviour, contracts, architectural boundaries and operational guarantees.
> - Prefer verification that remains valid under behaviour-preserving implementation changes.
> - Do not introduce tests solely to increase coverage, mutation scores, test counts or other quantitative indicators.
> - Do not assert incidental implementation names, private structure or interaction sequences unless they represent an intentional guarantee.
> - Preserve meaningful negative cases and evidence that verification can detect relevant failures.
>
> Engineering practices
> - Use test-first development where it provides useful feedback, design discovery or defect reproduction.
> - Do not retrospectively manufacture procedural compliance.
> - Report the actual development sequence and evidence honestly.
> - Treat recommendations as recommendations unless their applicable governance explicitly establishes an obligation.
>
> Enforcement
> - Distinguish the importance of an expectation from the appropriate consequence of deviation.
> - Exercise explicitly permitted discretion.
> - Do not introduce additional enforcement merely because an expectation exists.
> - Establish whether an existing actor, mechanism or boundary already provides the necessary protection.
> - Escalate consequential ambiguity rather than inventing additional obligations.
>
> Complexity
> - Before introducing a compensating mechanism, investigate whether the generating constraint can be removed, simplified or relocated.
> - Prefer a single authoritative representation of a rule where practical.
> - Consider the maintenance burden introduced by implementation and verification together.
> - Do not undertake unrelated historical cleanup merely to demonstrate compliance with this directive.
>
> Evidence and authority
> - State what verification establishes and what remains unverified.
> - Do not describe delegated review as independent without explaining its actual independence.
> - Technical permission does not establish delegated decision authority.
> - Existing integrity protections, mandatory checks and release requirements remain in force.
>
> The objective is improved engineering outcomes, not additional compliance artefacts.
> No separate attestation, checklist, test suite or recurring report is required merely to demonstrate adherence to this directive.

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
  This file's text governs. They are regenerated through `spec-kitty charter resynthesize` in a
  separate change, because the CLI here can't load the synced org packs (see the org layer
  under "Designing during the rewrite").
