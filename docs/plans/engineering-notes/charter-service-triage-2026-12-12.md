---
okf_version: "0.2"
title: "Charter service triage, 2026-12-12"
description: Prioritized triage of the Charter service at 914d0e6 — standalone utility, defects, gaps, assurance, alignment with Wayfinder, and what to do first.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/charter-delivery-2026-12-01
  - plans/first-light
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - plans/codebase-health-2026-11-25
  - plans/open-questions
  - plans/engineering-notes/charter-service-triage-extended-2026-12-12
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
audience:
  - profile: governance-lead
    guidance_text: Read the summary and section 3 for what to rule and dispatch first, and section 5 for the questions that need the Architect.
  - profile: charter-service-contributor
    guidance_text: Read section 4 for the defects and gaps, each with its evidence, before you pick one up.
---

<!-- cspell:ignore Wayfarer wayfinder Nightlies OCDD -->

# Charter service triage, 2026-12-12

**Status: a triage, not a decision.** It ranks what to act on next. It rules nothing, files and closes no
issue, and changes no code, contract or plan. The Charter delivery plan remains the planning authority. It
was commissioned by the dispatcher session in the new constructive-engineering environment, on the Architect's
authority. Section 7 says how it was done and what it leaves unverified.

## Revisions assessed

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `914d0e6` (2026-12-11) |
| spec-kitty/wayfinder | `main` at `5722e8f` |
| spec-kitty/spec-kitty (core) | `main` at `c38b45f` (2026-12-12), read only, for `charter.offering.api` |
| Released service | `service-v0.1.0-rc.3` jar, sha256 checked against its release asset |
| Issue tracker | 110 open issues and 0 open pull requests, read 2026-12-12 |

Labels used below: **[current]** is behavior observed or read in source at these revisions. **[intended]** is
an accepted Charter ADR or a Decided Wayfinder statement. **[proposed]** is this triage's recommendation.

**Extended on the same day:** [Charter service triage, extended](/plans/engineering-notes/charter-service-triage-extended-2026-12-12/)
judges Charter on its own terms rather than against core, and classifies every open issue. Where this page frames an
item against core (#702, #332 to #343, #452, ADR-0011), the extended page reads it again.

## 1. Summary

- **The service is usable on its own today, by hand** [current]. The released rc.3 jar starts standalone in
  about 6 s, on loopback, with port 0 and a bearer token. It answers `/info` and `/offering` with 200, a
  request without the token with 401, and errors as problem+json. Per First Light (A1), all 79 operations on
  71 paths are built. What is missing for practical use is packaging, not capability: a start script, a read
  tool, and a release paired with open-packs. That is M1, M2 and M3 of the delivery plan.
- **Delivery has stalled at its decision gates** [current]. No service code has changed since 2026-11-28
  (`acb4b14`). The 31 commits since then are plans, ADRs and records. M1 and M2 have no branch, and the
  operator decisions O1 to O6 of the delivery plan are not recorded as ruled. The largest single lever for
  "Charter usable on its own" is to rule O1 and O4 and dispatch M1.
- **No consumer integration exists, and core has deferred it** [current]. Core `c38b45f` has no HTTP path to
  the service, no vendored contract and no generated client. Its charter service policy is
  `launchable=False`. Core's roadmap update of 2026-12-10 makes Charter integration 5.0 work. Core's Python
  ledger, `.kittify/charter/activation.yaml`, remains the only *operational* owner of the active charter. So
  ADR-0084 holds as intended authority only, as Wayfinder ADR-0006 §3 already allows.
- **The architecture holds up. What needs clarifying is semantic** [proposed]. Five points meet Wayfinder's
  intent only in part (section 5):
  - revision uptake beyond "live or pin";
  - rules of combination, and what applies where nothing was selected;
  - three-state answers, with the force of each item;
  - per-person deployment;
  - change notices.

  None needs a rewrite. Each needs a ruling before the next slice entrenches the current reading.
- **Assurance is strong for the contract, weaker for meaning** [current]. Contract scenarios, the ArchUnit
  gate, the whole-pack round trip and green nightlies prove that the service honors its contract. Nothing
  proves the *relation semantics* against one stated policy. First Light A2 found each operation interpreting
  relations on its own.

## 2. What the service does today

| Capability | State [current] | Evidence |
| --- | --- | --- |
| Offering: packs, kinds, per-kind artifact reads, references, relationships, pack doc | Built | `contracts/charter/openapi.yaml` (71 paths); A1 §3.1 |
| Registration: archive, filesystem source, git source, dry run, removal, version order | Built, off by default (`charter.registration.enabled`) | ADR-0065, ADR-0081; README "Host requirement" |
| Activations: create, replace, select, exclude, presets, deactivation persistence | Built. No list of activations (`GET /activations` answers 405) | rc.3 smoke run; A1 G15 |
| Effective reads: governance in force with pack, level and reason; skipped report; tensions; graph; vocabulary | Built | A1; DIV-1xx and DIV-2xx in the divergence register |
| Mission-type step context, prompt, profile selection, model recommendation | Built | paths under `/activations/{id}/mission-types/…`; ADR-0078, ADR-0080 |
| Change signals: `governanceFingerprint`, `ETag`, `notices.activationsAffected`, `pinNotHeld` | Built, as signals only | ADR-0085 d4 |
| Holding a pinned version; the outdated notice | **Not built** (ADR-0085 d2 and d3) | ADR-0085 |
| Resolving a fingerprint back to its content | **Not built** (ADR-0085 d5) | ADR-0085 |
| `pack-doctor` validation CLI | Built; released as `pack-check` in rc.3 only | rc.3 assets |
| Native binaries (Linux, macOS arm64, Windows) | Released in rc.3; the nightly is green | rc.3 assets; `service-native` runs |
| Values, creeds, `impacts` | **Not built**; tension is built | First Light A3 |
| Interview | **Not Charter's** (ADR-0020); no owner while core is excluded | First Light A4 |

**Independent utility.** A person can run the service, register open-packs content and read guidance with
`curl`, as First Light did. They need about eleven launch flags, the token by hand, and one call per artifact
text. An agent needs the same, plus link handling. On an empty configuration root the offering is empty: the
service ships no content, so open-packs is always needed. The released jar reports `contractVersion`
`0.2.0-SNAPSHOT`. ADR-0046 allows that for a pre-release, but a consumer cannot pin a contract from it.

## 3. Prioritized triage

Severity follows `charter.md`, "How work lands" (HIGH, MEDIUM, LOW). Priority is this triage's order of
action [proposed].

### Priority 1: unblock independent use and close integrity gaps

| # | Item | Severity | Recommendation |
| --- | --- | --- | --- |
| T1 | **Delivery stalled at the decision gates.** O1 (approve M1 and M2), O4 (macOS acceptance) and O3 (tracking epic) are unruled, and no service change has landed since 11-28 | — (process) | The operator rules O1 and O4, then dispatches M1 with its `~/.charter` interface package first, as plan §7 says. This is the critical path to goal (b) |
| T2 | **#701: dependency verification does not cover the Gradle wrapper, signatures or `npx` tools** | HIGH (PROJECT_002, "no unverified dependency") | Add `distributionSha256Sum` now; it is a one-line fix. Pin the `npx` tools through a lockfile. Rule on signature verification. Do this before any rc.4 |
| T3 | **Defect not yet filed: two org packs with colliding ids both register, then their reads answer 500 with an empty body and no code** | HIGH if it reproduces (contract: every error is problem+json; registration should refuse the collision) | Reproduce on `main`, then file it. Recorded in First Light A2 §4.2 (OBS 07). The related `500 pack_sibling_conflict` on an unrelated pack's `references` read is a hypothesis to re-run |
| T4 | **ADR-0084 and ADR-0085 landed without their docs** | MEDIUM | Several pages still contradict accepted records. One docs Op fixes them all; it is the "docs and glossary" step of ADR-0085 d7 |
| T5 | **README "Status: bootstrap, first code"**: its table says two read paths, a skeleton service and the corpus "next" | LOW | It misleads the first reader of an independently usable service. Fold into the T4 Op |

The pages T4 covers:

- the glossary entry "Active charter" in `site/.contextive/definitions.yaml`, which still says "the project's
  local `activation.yaml` is the source of truth";
- `context/user-journeys/01-getting-started.md` and `09-upgrade-packs.md`, which still describe a local
  source of truth and opt-in upgrades;
- open question 35, which still reads "Open" and does not cite ADR-0085.

Wayfinder's Charter cartography (`docs/research/cartography/capabilities-and-realizations.md`) reports the
same contradiction.

### Priority 2: rulings before the next slice entrenches a reading

These need a decision, not code. Section 5 sets each against Wayfinder.

| # | Item | Who decides | Recommendation |
| --- | --- | --- | --- |
| T6 | **Revision uptake.** ADR-0085 allows live by default or a pin. Wayfinder (Decided 8 Dec) does not assume universal pinning or universal immediate adoption. Today an unheld pin is dropped into `droppedPins` on the next write | Architect for the meaning; operator for ADR-0085 | Confirm whether "live or pin" is the whole of uptake, or one realization. Either way, a dropped pin is "silently held, then silently switched", so close the gap of ADR-0085 d2 before M6 |
| T7 | **One relation-semantics policy** (First Light OP-1 to OP-4): the unmet `requires` is silent, a `suggests` cascades into `selected`, edge words are dropped, and an anti-pattern in force reads as guidance | Operator | Approve OP-1 as a structural slice, with the A2 matrix as its test oracle, *before* M5 adds relation-specific reads. This is also where Wayfinder's three-state answer and "force per item" land (T9) |
| T8 | **Deployment mode** (O6): per-person standalone as a supported mode, amending ADR-0011 | Operator | Write the amending ADR as a docs Op beside M1, as the plan already recommends. Goal (b) cannot be claimed without it |
| T9 | **Rules of combination** and the "nothing selected" default | Architect for the meaning, then operator | See section 5.2. Record that the layered, lock-and-override resolution is Charter's realization of Wayfinder's Candidate rules, and which rules it does not meet |
| T10 | **rc.4 gate** (O2) and the paired open-packs release (O5) | Operator; open-packs | The O2 fallback date of 2026-12-08 has passed. Rule O2, so that M3 can start in parallel |

### Priority 3: capability gaps for consumers

From First Light A1's gap register. They are ranked by how many consumer needs each blocks. Most are M5
candidates already. **Do not build them ahead of T7**: each adds relation-specific code.

| # | Gap | A1 | Note |
| --- | --- | --- | --- |
| T11 | Batch or embedded artifact text on effective and context reads (71 calls, about 20 s, for one context) | G12 | Biggest usability cost for agents; fits M2's scope review |
| T12 | Failure isolation: one unreadable file refuses the offering for every pack | limitation 2; open question 36 | The roadmap and Wayfinder both name it as standalone friction |
| T13 | List of activations; a decline reason on exclusions | G15, G7 | Small, and additive to the contract |
| T14 | `getPack` and `getPackDocument` answer 404 for a configured built-in pack | G13 | A defect, not a capability. Fix it as an Op |
| T15 | External references, structured applicability, served templates and anti-patterns | G8, G9, G16 | Need Architect rulings AR-1 and AR-2 first |
| T16 | One unscoped token: a read-only consumer holds write power | G17 | Becomes urgent with the first automated consumer (M6) |
| T17 | Provenance: a fingerprint cannot be resolved to content | ADR-0085 d5 | Released per-pack archives (plan §4, "opportunities") would make it resolvable without freezing governance |

### Priority 4: maintenance and tracker hygiene

| # | Item | Severity | Recommendation |
| --- | --- | --- | --- |
| T18 | **Milestones and priorities predate the 12-01 direction and core's 12-10 deferral.** "4.x cutover" and "4.0 GA" hold P1 issues (#13, #45, #69, #70, #127, #128, #196, #468), which the delivery plan lists as "not blockers for practical use". Core now plans integration for 5.0 | LOW | An issue-triage Op, run by the operator, re-milestones them. This triage edits no issue |
| T19 | Core-owned issues #332 to #343 and #452 are filed here, although the issue rules say core work is not filed here until incorporation | LOW | Hold or transfer them in the same Op. #452 (core's synthesized pack does not register) is the concrete seam defect to keep |
| T20 | **#702: this repository cannot regenerate its own charter artifacts.** The core CLI (4.0.0rc9) rejects the canonical pack schema (`depends_on`, `edges.*.when`) | MEDIUM | The repository's own governance tooling lags its canonical model. It needs a core release that accepts the current schema. Record it as a dependency on core, not a charter defect |
| T21 | Small open correctness bugs: #601, #675, #676, #679 | LOW to MEDIUM | Fold into the next service Mission that touches `packs`; #679 (a 503 while a slot is free) first |
| T22 | ADR-0082 migration (#636, #614) and the `packs.infra.storage` hotspot (51% of the hotspot score on 11-25) | MEDIUM (maintenance cost) | Make T7 and #636 one slice: both converge the graph walks |
| T23 | #696: a change outside every CI concern group passes the gate with no check | MEDIUM | Small CI fix; do it before more `.kittify/` changes land |
| T24 | Over a hundred remote branches, many already merged or archived | NIT | Prune in a hygiene Op |

## 4. Assurance: what the evidence establishes

| Evidence | Establishes | Does not establish |
| --- | --- | --- |
| `verifyAll` (contract lint and breaking check, unit tests, ArchUnit, contract scenarios, whole-pack round trip), required through `CI gate / gate` | The service honors its OpenAPI contract and scenarios. Pack YAML round-trips over **charter's own example packs** (ADR-0070) | That open-packs content round-trips: open-packs proves that against a pinned charter, and its lock still pins a commit (`f6f21e4c`), not a release with pack-doctor |
| Contract scenarios: 94 `.feature` files, 98 `@contract` tags, 46 `@WIP` tags | The promised behavior is specified by example, and the `@WIP` tags show what is not yet built (for example the pinned upgrade of journey 09) | That the relation semantics are consistent across operations (First Light A2) |
| Nightlies on `914d0e6` and `174a072`: CPU-time budgets, Sonar (reported), native, docs, all green; mutation green on 2026-12-07 | The 11-25 regressions (red mutation run, cancelled timing nightly) are recovered | Sonar runs report-only; the quality gate's reason was unnamed on 11-25, and #463 (security and reliability findings) is open |
| First Light (2026-12-01) and its reconnaissance (2026-12-07) | Real open-packs content (19 packs) validates at 0 violations and serves a real undertaking's reads | macOS (not exercised); one investigator per assessment, without independent review |
| This triage's rc.3 smoke run | The released jar starts standalone, enforces the token and answers problem+json | Anything on `main` after rc.3, or with content loaded |
| This triage's targeted test run (section 7) | `kernel`, `activations` and `pack-validation`: 4,753 tests green at `914d0e6` | The other modules, the scenarios and the round trip |

## 5. Alignment with Wayfinder's intended Charter

Wayfinder's pages are drafts, except ADR-0001 and ADR-0003 to ADR-0006. "Decided" marks the Architect's
direction and "Candidate" a proposal (Wayfinder `docs/README.md`, Status). Each row is a **report, not a
choice** between the two sources, as the brief asks.

| # | Topic | Charter today | Wayfinder | Reading [proposed] |
| --- | --- | --- | --- | --- |
| 5.1 | Authority over the active charter | ADR-0084: the service's stored activation is authoritative [intended]. Core's ledger is the only operational owner [current] | Decided: the service is the intended authority. ADR-0006 §3: no operational transfer until an authorized transition | **Aligned.** Charter's own glossary and journeys still contradict ADR-0084 (T4) |
| 5.2 | Revision uptake | ADR-0085: live by default, or a pin | Decided 8 Dec: "do not assume universal revision pinning or universal immediate adoption". Candidate: uptake (at once, at a boundary, on adoption) is the authority holder's decision, per context; nothing silently switched or held | **Possible conflict (T6).** The 8 Dec direction postdates ADR-0085 (5 Dec). A dropped pin breaches "nothing silently held" today |
| 5.3 | Rules of combination | Layer order with locks, required floors and overrides. An activation that names no packs closes over every configured pack | Decided: neither "most restrictive wins" nor "most specific wins" is universal; tighten-only layering is one realization, not the rule. Candidate: where nothing was selected, only what the offering scopes applies; an unresolvable binding conflict is "not established" and referred | **Possible conflict (T9)** on the "nothing selected" default and on referral. Locks resemble "only who made it binding relaxes it" |
| 5.4 | Answer states and force | Items carry pack, level and reason. An unmet `requires` is silent; a `suggests` becomes `selected`; an anti-pattern reads like guidance | "Applicable expectations" guarantee (intent Decided, wording Candidate): *these apply*, *nothing applies* or *not established*; each item carries its force (advises or binds); the answer cites its revision | **Partly met.** Refusing a bad pack (500 `pack_unreadable`) is a form of "not established". Force and unmet requirements are not carried (T7) |
| 5.5 | Deployment | ADR-0011: one daemon per worktree, started by core. Per person only for First Light (open question 34) | Decided: usable on its own by any client | **Conflict at the record level (T8).** It is already recognized as O6 |
| 5.6 | Change notices | "Not an event producer". Signals are fingerprint, ETag, `activationsAffected` and `pinNotHeld`; the outdated notice is not built | Charter originates the meaning of X-17 and X-18 (revision, governance change) and X-40 (reassessment notice); carriage is generic; event mediation is a Candidate realization | **Compatible** if carriage stays generic. Charter still lacks a notice that says *what* changed (A1 G5) |
| 5.7 | Contract of record | ADR-0002: this repository is the source of record for the charter contract. Core adapts (ADR-0004 A1, A4) | ADR-0004 (Accepted): core adapts to the intended Charter contract. Open decision: whether the service's contract *is* that intended contract, and where it is described. ADR-0006: Charter owns the technical contract; the meaning has its own authority | **Open question for the Architect.** It decides whether 1.0.0 (#128) mints Charter's contract or Wayfinder's intended one |
| 5.8 | Ways of working | Purpose before proxy (DIRECTIVE_056); BDD and test first where useful | OCDD prescribes no workflow; applies DIRECTIVE_056 too | **Aligned** |
| 5.9 | Selection versus activation | One activation write composes, adopts and activates at once | Decided 8 Dec: selecting a Charter puts nothing in force | **Possible conflict.** A candidate preview (A1 G2) would separate them without a new document |

No repository guidance was found to conflict materially with Wayfinder guidance on *how to work*. The
conflicts above are about *what Charter means*. Under Wayfinder ADR-0006 that meaning is Wayfinder's to settle,
and under `charter.md` the model is Charter's. That allocation is itself the first thing for the Architect to
confirm (5.7).

## 6. Evolutionary opportunities and dependencies

- **One structural slice, three pay-offs** [proposed]. Converging the walks (ADR-0082, #636) and stating one
  relation-semantics policy (OP-1) would retire the main hotspot, make the semantics testable, and give 5.3
  and 5.4 one place to land.
- **Released per-pack archives** (open-packs `release.yml`) make a fingerprint resolvable (T17), and so
  close part of 5.2 without any pin machinery.
- **The M2 read script is the place to learn where serving ends** and Harness Adaptation begins (Wayfinder
  roadmap: "let the experiment show"). It should stay thin: no resolution in the script.
- **Dependencies outside Charter:**
  - open-packs #343 and its rebase gate rc.4 (O2);
  - a core CLI release that accepts the canonical pack schema unblocks #702;
  - core's 5.0 epic #6518 is the only path to operational authority (5.1).

## 7. How this triage was done, and its limits

- **Read:** `AGENTS.md`, `charter.md`, the delivery plan, First Light and its reconnaissance synthesis, the
  2026-11-25 health page, ADR-0084 and ADR-0085, open questions 34 to 36, and the open issue list.
- **Subagent reads, spot-checked:** two in-session subagents read Wayfinder's Charter pages and core's seam.
  This session spot-checked the claims in 5.2, 5.3 and the glossary finding against the source. The subagents
  ran on this session's model from briefs this session wrote. They are independent of its context, not of
  its framing.
- **Run:**
  - the rc.3 smoke run described in section 2;
  - `./gradlew :kernel:test :activations:test :pack-validation:test` on Temurin 25.0.5 at `914d0e6`. The
    result is in the test-run note below: green.
- **Not done:**
  - no `verifyAll`;
  - no reproduction of T3;
  - no open-packs issue reads (git only);
  - no macOS.

  The severity of T3 depends on its reproduction.
- **Changes nothing:** no issue, pull request, plan or ADR was changed.

**Test run.** `./gradlew :kernel:test :activations:test :pack-validation:test` at `914d0e6` on Temurin 25.0.5+8, cold cache: BUILD SUCCESSFUL in 8 min 54 s. `kernel` 3,133 tests, `activations` 1,103, `pack-validation` 517 (1 skipped); 0 failures, 0 errors. It shows that these three modules are green on this revision in a fresh environment. It does not cover `packs`, the edge modules, the contract scenarios, the whole-pack round trip or the style gates, so it is not a substitute for `verifyAll`, and passing tests say nothing about the semantic questions of section 5.
