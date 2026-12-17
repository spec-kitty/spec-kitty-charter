---
okf_version: "0.2"
title: "E4: knowledge, composition and delegated judgment, against what Charter does today"
description: Current semantics of Charter's kinds, relationships and adopter-added edges, exercised on a five-pack composition, mapped onto K4's distinctions, with batched referrals.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-knowledge-composition-evidence-2026-12-12
  - plans/engineering-notes/e4-values-and-creeds-2026-12-12
  - plans/engineering-notes/e4-book-project-worked-example-2026-12-12
  - adr/0045-tension-beside-the-relationships-and-nodes-keep-every-declared-field
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - adr/0064-graph-documents-are-the-only-source-of-relationships
  - adr/0067-paradigms-and-styleguides-state-named-principles
audience:
  - profile: governance-lead
    guidance_text: Read the summary and the referrals at the end. Every statement carries a label saying whether it was observed, documented, interpreted or recommended.
  - profile: charter-service-contributor
    guidance_text: Read sections 1 and 3 for the current semantics with source references, and the evidence page for the raw answers.
---

# E4: knowledge, composition and delegated judgment, against what Charter does today

<!-- cspell:ignore specialisation generalised judgements organisation organisational artefact artefacts behaviour behavioural realised realise authorised judgement characterisation recognise -->

**Status: findings, not a decision.** This note answers K4's design transfer of 12 December 2026, endorsed by the
Architect (wayfinder `claude/confident-sagan-5q30br` @ `2ae3c03`,
`dispatch/2026-12-12-k4-charter-knowledge-composition-delegated-judgement.md`). It covers items 1 and 3 to 6 of its
§10. E3 covers item 2, expressive fidelity, and feeds this note.

**Baselines.**

- **Charter.** `main` @ `914d0e6`, built locally for the run.
- **Open-packs.** `main` @ `8cdc2ea`. Charter itself pins `1692a3b`.
- **E1.** @ `3863442`.
- **Evidence.** The raw answers are on the
  [evidence page](/plans/engineering-notes/e4-knowledge-composition-evidence-2026-12-12/).

**Labels.**

- **[observed]**: executed in this session against the local build, or read in code at the baseline;
- **[documented]**: an accepted record or the contract says so;
- **[verified elsewhere]**: First Light or the transfer section verified it; not re-run here;
- **[interpretation]** and **[recommendation]**: this note's own.

## Summary

1. **Most of K4's distinctions already have a home, but adoption and force leak through relationships.**
   - [observed] A cascade is opt-in on a select. When it runs, a `suggests` edge selects its target, exactly as
     `requires` does.
   - [observed] One adopter paradigm with two adopter-added edges, selected with `cascade: ["all"]`, brought **125**
     artifacts into the activation. With `depth: 0`, which follows no `suggests` hop, it brought **16**.
   - [observed] Nothing in the stored activation records why an artifact is there. Cascaded and chosen artifacts both
     read `reason: selected`.
2. **Test-first reaches documentation work through an unscoped directive.** [observed] The foundation authors scope
   `DIRECTIVE_034` (test-first) to the `software-dev` implement and review actions. In a `documentation/generate`
   action it is still served, `appliesThrough: project`, with no words. The cause:
   - `DIRECTIVE_041` (tests as scaffold) is scoped by no action and no mission type, so it applies project-wide;
   - it `requires` `DIRECTIVE_034`;
   - the ownership rule carries what a project-wide directive reaches into every action.

   This is a concrete mechanism matching the Architect's report of agents writing unit tests for documents. It is a
   mechanism, not proof of the cause of that experience, which happened in core.
3. **Adopter-added relationships work, within one rule of authority.** [observed]
   - An adopter pack can add edges **from its own artifacts** to any artifact in its closure, and a `tension` between
     two artifacts it holds neither of. Results: 201 on create, 200 on replace, 412 on a stale revision.
   - It cannot add a structural edge between two publishers' artifacts. That is refused 409 or 422.
   - [interpretation] The rule is sound: an adopter speaks through its own artifacts.
   - [observed] A **defect**: a `rejects` edge to another pack's anti-pattern is refused by the write, although the
     packs author 18 such edges in files.
4. **Publisher and adopter edges cannot be told apart where an actor consults.** [observed]
   - The effective graph lists adopter edges with no pack and no reason.
   - Only the pack-scoped references read names the holding pack.
5. **Principles exist, but only as ordered fields of one paradigm or styleguide** (ADR-0067). [observed]
   - They have no identity, so they cannot be shared across paradigms.
   - `tests-as-scaffold-not-friction` carries K4's TDD lesson almost verbatim ("Protect change", "Asserting calls adds
     coupling"). It links to its own directives only in prose.
   - `trunk-based` links to its directives with `requires`.

   Two patterns coexist: a paradigm as explanation, and a paradigm as an adoption bundle.
6. **Referrals.**
   - Three new semantic referrals, P-1 to P-3, are batched at the end.
   - V-A is refined: K4 defines a creed as distinct from a preference vector.
   - V-B and V-D were ruled on 2026-12-12 (see the revised assessment).
   - One defect was filed as [#720](https://github.com/open-kitty/spec-kitty-charter/issues/720).

---

## 1. Kinds and relationships today (§10 item 1)

### 1.1 K4's concepts against the kinds that exist

| K4 concept | Carrier today | Status |
|---|---|---|
| Value | none | [observed] Not built; prospective (E4 note) |
| Principle | `principles: [{name, description}]`, ordered, on paradigm and styleguide (ADR-0067) | [observed] A field, no identity, not shareable |
| Paradigm | kind `paradigm`: `summary`, `principles` | [observed] 12 shipped across 8 packs |
| Directive | kind `directive`: `intent`, `enforcement`, `scope`, `integrity_rules`, `validation_criteria`, `explicit_allowances` | [observed] |
| Procedure | kind `procedure`; a directive's steps are procedures linked by `requires` (ADR-0064 d3) | [documented] |
| Example | fields (`examples` on steps; `good_example` and `bad_example` on anti-patterns and styleguides); exemplar **assets** | [observed] Not a kind; reached by `suggests` to an asset |
| Anti-pattern | kind `anti_pattern`, reached by `rejects` | [observed] Not served as a read kind (A1 G16, [verified elsewhere]) |
| Template | kind `template`, reached by `instantiates` from an action | [observed] |
| Profile | kind `agent_profile`; `specializes_from` lineage | [observed] |
| Creed | none; "ethos" is designed, not built | [observed] |
| Axiom | none | [observed] |

### 1.2 The relationship grammar

**[observed]** The catalogue is closed: 13 authored relations and 1 derived one (`implemented_by`), in
`service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/RelationType.java`. Which kinds each relation may join
is written once, in `EndpointTable.java` (ADR-0064 d13). Edges are authored only in graph documents (ADR-0064 d1).

| Relation | Endpoints | Meaning as declared | Adoption cascade | Action-context walk |
|---|---|---|---|---|
| `requires` | guidance, profile or skill → guidance, asset or template; asset → asset; mission type → action | hard dependency | selects the target | reached |
| `suggests` | guidance, profile or skill → guidance, asset, template or profile | soft recommendation | **selects the target** (the soft relation becomes binding) | listed as a *suggestion*, with its `when` and `reason`, when not otherwise in force |
| `refines` | guidance ↔ guidance | narrows the target without replacing it | selects; **no narrowing** | not walked |
| `scope` | mission type or action → guidance or profile | the target governs within the source | selects | defines `appliesThrough` |
| `instantiates` | action → template | — | walked | — |
| `enhances`, `overrides` | same activatable kind (diagonal); `enhances` also step enhancement → action | field-merge, or replacement | `enhances` selects; `overrides` is not followed | an overridden item is out of force |
| `specializes_from` | profile → profile | lineage | passes through | — |
| `vocabulary` | any declarable kind → glossary or term | terms | ignored | one hop |
| `rejects` | guidance → anti-pattern | names a bad practice | ignored | not walked |
| `tension` | guidance ↔ guidance, its own pair class | two co-valid rules pull against each other | ignored | a `tensions` member |
| `reconciles_tension` | guidance → guidance | settles a tension | ignored | through `reconciledBy` |
| `applies` | action → directive or tactic | — | ignored | ignored |

Sources:

- [documented] ADR-0059 D2, rule 1, as amended on 2026-11-06 and 2026-11-07 (#408): the cascade walks `requires`, `suggests`, `refines`, `scope`, `instantiates`
  and `enhances`.
- [verified elsewhere] The read-side columns are A2's per-operation matrix (transfer section D.3).
- [observed] The `suggests` column for the action context comes from the contract's ownership rule
  (`EffectiveActionContext.yaml`).

**[interpretation]** The grammar holds most of the intellectual distinctions K4 lists:

| K4's list | Carrier |
|---|---|
| prerequisite | `requires` |
| adaptation or specialisation | `refines`, `enhances`, `specializes_from` |
| alternative | none (prose and E3's considerations only) |
| tension | `tension` |
| incompatibility | none |
| bad practice | `rejects` |

**Every relation that a paradigm or directive can use to point at guidance is also an adoption relation.** No relation
says "this explains or relates to that" without bringing the target into force when a cascade runs. `vocabulary` points
only at terms, and `rejects` only at anti-patterns.

### 1.3 The add-relationship operation

**[documented]** The operation is `PUT /packs/{packId}/relationships` (`putPackRelationship`); its removal is
`DELETE`. **[observed]** The run confirmed each row below (S1 to S8).

| Property | Semantics |
|---|---|
| Where the edge lives | In the **pack** named in the path, in its `registered.graph.yaml`. The service creates the file and declares the edge's endpoints as nodes in it. Not in the activation. |
| Authority | `from` must be an artifact the pack holds (else 409 `registration_conflict`; a pack-qualified `from` is 422). `to` may be any artifact of the pack's `depends_on` closure, pack-qualified. Exception: a `tension` may join two artifacts the pack holds neither of. The mutability level of the pack owning `from` gates the write (409 `governance_policy_violation`, ADR-0012). |
| Identity and revision | One slot per unordered pair and pair class. Re-registering replaces the edge, last write wins (200 instead of 201). Every write needs `If-Match` on the pack revision (428 without it, 412 when stale) and answers a new ETag. |
| Conflicts | The write is judged over every closure the pack joins, under the registry lock. A closure that would no longer compose, or would break an override or enhancement rule, refuses the write and names the packs. |
| Removal | Only edges in `registered.graph.yaml`. An author-written edge is 409 `relationship_not_registered`: a removal never rewrites what an author wrote. |
| Off switch | The write depends on `charter.registration.enabled`, off by default. Removal answers 503 while it is off. |

---

## 2. Authorial intent, adoption, applicability, discretion, enforcement (§10 item 3)

### 2.1 Where each concern lives today

| Concern (K4 §5) | Carrier today | Notes |
|---|---|---|
| **Authorial recommendation** | `intent`, `purpose`, `summary`, `principles`; edge `when` and `reason`; considerations (I-1) | [observed] Served as text. Edge words are dropped from the effective graph except on `tension` (A3 L3; seen again here: the adopter's `requires` rationale is not on the graph). |
| **Author's view of force** | `directive.enforcement` (`required`, `lenient-adherence`, `advisory`), set by the **author** | [documented] Served, never used in resolution (transfer D.9). [interpretation] The author's conviction travels with the artifact to every adopter, against K4: "An author's strong conviction does not itself establish governance authority over consumers". |
| **Adopter-established force** | the preset floor (`required`, ADR-0031); locks (`policy`, ADR-0012); guards (ADR-0054) | [observed] Every cascaded artifact read `required: false`. Traversal never confers the floor. |
| **Adoption** | the activation's `selected` and `deactivated` lists and `packs` roots; cascade on a select (opt-in, scoped by kind, `depth` counting `suggests` hops) | [observed] Adoption has no reason field. Cascaded and chosen artifacts are indistinguishable. A deactivation carries no reason (A3 I-4). |
| **Applicability** | `languages` (to be generalised by I-1, D6); action and mission-type `scope` with the ownership rule; I-1's facet conditions (coming) | [observed] The ownership rule spreads what an unscoped artifact reaches into every action (§2.3). |
| **Discretion** | `explicit_allowances`; `lenient-adherence`; `suggests` served as a suggestion; tension resolutions; D10's three allowance states (I-1) | [observed] |
| **Verification and enforcement** | guards (fail closed, executed by the client); `validation_criteria` (text) | [documented] Charter verifies nothing about conduct. |

### 2.2 Outcome obligations and procedural obligations

[observed] No marker tells an outcome from a procedure. The content does, inconsistently:

- **`DIRECTIVE_034` "Test-First Development"** has a procedural title and an intent that is mostly about the outcome:
  > "Behavior a future edit could break unnoticed ships with a test that detects that break, whatever order it was
  > written in. Where a real run or an existing gate already proves configuration or glue work, that evidence stands
  > in for the test."

  The procedural part ("Test-first where it provides useful feedback") is already conditional in prose. It is
  `enforcement: required`.
- **`DIRECTIVE_036` Black-Box Integration Testing** is a procedural obligation (the integrity rules say how) whose
  `validation_criteria` are outcome checks.
- **`DIRECTIVE_056` Purpose Before Proxy** states the principle in force: "Observable adherence is not a substitute for
  those benefits."

[interpretation] The material already distinguishes outcome from procedure in prose. The representation loses the
distinction, because `enforcement` is one label on the whole directive. A single `required` says, about `DIRECTIVE_034`
as a whole, what is only true of its outcome. K4 §5's last two rows ("demonstrate intended behavioural correctness"
against "write a failing behavioural test first") are both inside this one directive.

[recommendation] Do not add a field yet. The test in §4 shows that splitting the outcome from the procedure into two
directives, linked by `refines` or `suggests`, can already be expressed. Whether `enforcement` should become two
statements, one per obligation, belongs to D-C (normative character), with E1's `force`.

### 2.3 Does traversing relationships carry normative force?

Four observations:

1. **At adoption, yes, if a cascade is asked for.** [observed] Selecting `paradigm:migration-craft` with
   `cascade: ["all"]` selected 125 artifacts. Among them were `DIRECTIVE_034`, which carries the author's
   `enforcement: required`, and 18 other directives. Nothing in the activation says they came by cascade.
2. **`suggests` is treated as `requires` by the cascade, and as a suggestion by the action context.** [observed]
   - With `depth: 0` the same select brought 16 artifacts.
   - The two operations disagree on what a soft relation means. A2 recorded this ("soft becomes binding").
3. **At consultation, through the ownership rule.** [observed]
   - In `documentation/generate` and `documentation/design`, `DIRECTIVE_034` is served `appliesThrough: project`.
   - In the effective graph, of the 16 edges into it, the ones whose source is project-wide in that action are:
     - `DIRECTIVE_041`, through `requires`;
     - three tactics, through `suggests`.
   - The authors' `scope` edges from `software-dev/implement` and `review` do not stop it.
4. **The floor is never conferred by traversal.** [observed] Every cascaded artifact read `required: false`, and
   `DIRECTIVE_034` could be excluded (S15).

[interpretation] K4 says "Intellectual relationships do not themselves imply normative inheritance". Today they imply
**adoption** on a cascade and **relevance** through the ownership rule. Force then follows from the author's label on
whatever was reached. That is the path by which a practice brings its procedure.

---

## 3. A five-pack composition with adopter-added relationships (§10 item 4)

**Setup.** [observed]

- **Packs.** Five independently published packs from open-packs: `foundation`, `java`, `writing`, `refactoring` and
  `testing`.
- **Adopter pack.** `book-org`, an org-level pack written for this run. It depends on all five and holds:
  - one paradigm, `migration-craft`, with two principles: "Behaviour is the contract" and "Establish expectations
    early";
  - one outcome directive, `BOOK_001` "Demonstrate behavioural equivalence".
- **Activation.** Rooted at `book-org`.

### 3.1 What happened

| Step | Request | Answer | What it shows |
|---|---|---|---|
| S0 | the offering | 200; the six packs compose | Independent packs compose through `depends_on` |
| S1 | `migration-craft` `requires` `foundation::directive:DIRECTIVE_036` | **201** | An adopter connects its own artifact to a publisher's |
| S2 | `migration-craft` `suggests` `writing::directive:DIRECTIVE_047`, with `when` | **201** | The same, across another publisher |
| S3 | `migration-craft` `rejects` `refactoring::anti_pattern:big-bang-rewrite` | **422** `drg_schema_error`: "declared with no file; an anti-pattern is held by … in the same pack" | **Defect, [#720](https://github.com/open-kitty/spec-kitty-charter/issues/720).** The write declares the foreign anti-pattern as a local node, and the node rule refuses it. Authored files carry 18 cross-pack `rejects` (for example `java/drg/fragment.yaml:126`). |
| S4 | `BOOK_001` `refines` `foundation::directive:DIRECTIVE_034` | **201** | The adopter states its outcome directive as an adaptation of the publisher's procedural one |
| S5 | `DIRECTIVE_034` `requires` `java::styleguide:java-conventions`, from the adopter pack | **422** (qualified `from`) and **409** `registration_conflict` (bare `from`) | The adopter cannot add a structural edge between two publishers' artifacts |
| S6 | `tension` `DIRECTIVE_034` ↔ `DIRECTIVE_047`, the adopter holding neither | **201** | The one relation an adopter may state between foreign artifacts |
| S7 | S1 again, with a new rationale | **200**, new ETag | A revision replaces the slot; last write wins |
| S8 | the same write with the old ETag | **412** | Concurrent revision is detected |
| S9 | activation `book`, `packs: [{packId: book-org}]` | 201; the closure read lists the dependency packs (the transcript is cut after four) | The adopter's pack roots the closure |
| S10 | select `paradigm:migration-craft`, `cascade: ["all"]` | 200; **125** applied | §2.3, item 1 |
| S11 | select `directive:BOOK_001` with cascade | 200; 1 applied (`DIRECTIVE_034` was already selected) | |
| S12 | effective reads of `DIRECTIVE_036`, `034`, `047`, `BOOK_001` and `migration-craft` | all `state: active`, `required: false`, `policy: open`, `reason: selected` | Traversal confers adoption, not the floor; why it was adopted is not recorded |
| S13 | effective graph | 126 nodes, 221 edges; the adopter's `requires` and `suggests` appear with **no pack and no reason** | Provenance is lost where an actor consults |
| S14 | tensions | before S15, the adopter's tension appears beside foundation's own, with its reason | An adopter-stated tension is served like a publisher's |
| S15 | exclude `DIRECTIVE_034` | 200; `state: excluded`, `reason: deactivated`; `BOOK_001` stays active; the adopter's tension and `refines` leave the graph | The adopter keeps the outcome and declines the procedure. The exclusion carries no reason. |
| S16 | the adopter pack's document, its references and `registered.graph.yaml` | edges stored in the pack, with `when` and `reason` intact; the references read names the holding pack of each target | Persistence and provenance exist **in the pack**, not on the consulted reads |

### 3.2 What exists and what does not

| Need (K4 §6) | Exists today | Missing |
|---|---|---|
| Connect independently published material without forking it | **Yes.** An adopter pack plus `putPackRelationship`, from the adopter's own artifacts; `tension` between any two [observed] | `rejects` across packs through the write [observed, defect] |
| Tell publisher edges from adopter edges | In the pack: `registered.graph.yaml`, references read [observed] | On the effective graph and the action context [observed] |
| Authority | The `from` rule, the mutability levels of `from`'s owner, tighten-never-loosen (ADR-0012) [documented, observed] | Nothing separates *who may add* an edge in a pack from who may register the pack: one token (AR-5, [verified elsewhere]) |
| Conflicts | Closure re-judged on every write; sibling conflicts refused (ADR-0048 d9) [documented] | Not exercised here |
| Revisions | ETag per pack revision; last write wins per slot; `If-Match` required [observed] | Old edge versions: the contract says "the version history is kept" for a removal; not exercised |
| Composition without adoption | The adopter's edges change nothing until a select names something [observed] | A cascade turns composition into adoption in one step, including through `suggests` [observed] |

---

## 4. Principle and Paradigm, values and creeds, and I-1 (§10 item 5)

### 4.1 Findings

- [observed] **A principle has no identity.** Principles are list items of one paradigm or styleguide, and are ranked by
  their author (ADR-0067). The same idea is written separately in each list. K4 wants "Principles can be shared across
  paradigms".
- [observed] **Two ways to compose a paradigm coexist.**
  - `trunk-based` `requires` three directives, so adopting it with a cascade adopts them.
  - `tests-as-scaffold-not-friction` names `DIRECTIVE_041` and `DIRECTIVE_054` only in its prose summary ("The rules
    that follow from this view are …"), with no edge to them. `DIRECTIVE_041`'s intent points back in prose.
  - [interpretation] The second is the intellectual relationship K4 describes. The first is an adoption bundle. The
    grammar offers only the second through prose.
- [observed] **The paradigm that holds K4's TDD lesson is itself the path that spreads TDD.** Its rule,
  `DIRECTIVE_041`, `requires` `DIRECTIVE_034` and is unscoped (§2.3). [interpretation] The philosophy ("Protect change";
  "a test earns its place by failing exactly when the contract it guards is violated") is right. The relationship
  carries the procedure where the philosophy would decline it, which is K4's martial-arts point exactly.

### 4.2 How the concepts relate

| Concept | Relates to values and creeds | Relates to I-1 |
|---|---|---|
| **Value** | What a principle reflects; what an impact claims about | none (D-C and values are outside I-1) |
| **Principle** | A creed **tenet** may adopt a principle: hold it as the holder's own. A tenet's basis is a value or an axiom (E4 note §3.1) | A principle is philosophy, not a condition. "When not to use" belongs in E3's considerations (D7), which I-1 serves |
| **Paradigm** | A paradigm states principles. An adopter's creed may adopt a paradigm's principles without adopting its procedures | Paradigms carry no applicability in I-1, whose conditions cover three kinds. No expansion is proposed |
| **Creed** | K4: "a formal statement of beliefs or tenets, distinct from a numerical preference vector" | none |
| **Axiom** | It constrains and is never preferred or weighted | none |

**Re-check of the E4 referral (V-A to V-D).**

- **V-A (the shape of a creed).** *Superseded:* this note's earlier refinement ("tenets only", preferences "not part
  of the creed") is corrected by the Architect's clarification of 12 December: tenets complement value preferences
  and do not replace them. See the
  [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/), section 3.1 (CR-1 to CR-8).
  Profile numbers stay withheld until I8.
- **V-C (where value judgments live) stands and is strengthened.** "Preserve authorial position and adopter decisions
  without silently overwriting either" is what attributed assessment statements do.
- **V-B and V-D were ruled** on 2026-12-12 (wayfinder `a5a8a42`), pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)); see the revised assessment. V-A and V-C are pending (reframed as invariants in the revised assessment).

**I-1.** Nothing here expands it. [recommendation] E3 may give `DIRECTIVE_034` an applicability condition (for example
`medium: [source-code]`), so that I-1 marks it inapplicable in drafting. That is content in I-1's existing shape. It
narrows the symptom of §2.3, not its cause.

---

## 5. The four scenarios (§10 item 6)

| Scenario | Explicit conditions Charter can evaluate today | Forces left to actors | What is served today [observed] | Assessment |
|---|---|---|---|---|
| **TDD for new behavior** | `scope` from `software-dev/implement` and `review` | When test-first gives feedback; when another gate already proves the work (`DIRECTIVE_034`'s own prose) | `DIRECTIVE_034` `appliesThrough: action` in `implement` | **Fits.** The prose already holds the qualification. |
| **Refactoring** | none beyond action scope | Whether a structural check protects a real structural requirement (K4 §2) | Foundation paradigm principles ("Asserting calls adds coupling"); `rejects` to `assert-on-mock-interactions`; refactoring tactics on equivalence verification and behavioral boundaries | **The capital exists.** The paradigm and its anti-patterns name the failure K4 reports. It is reached only if the paradigm or the anti-pattern is in force, and anti-patterns are not served as a read kind (A1 G16). |
| **Documentation** | none today; I-1 adds `activity` and `medium` | Whether a test or editorial criteria is the right expectation | `DIRECTIVE_034` in `documentation/generate` and `design`, `appliesThrough: project`, through `DIRECTIVE_041` | **Misfit.** The procedure arrives without its qualification. The writing pack's own expectations (`DIRECTIVE_047`, citation discipline) are served beside it. An actor sees "test-first, required" in a writing step. |
| **The mixed-language book** | `languages` today; I-1 facets; the adopter pack's own edges | Suitability per activity; the trade-offs the value layer shows | One activation, different activities: E4's worked example and E1's demonstration | **Workable** with an adopter pack. The same reach rule applies, so a book activation that selects the documentation mission type also gets test-first in its chapter work. |

---

## 6. Referrals, batched

These are consequential semantics only. Each states why it is reserved, the consequence, the alternatives and a
recommendation.

| # | Decision | Why reserved | Consequence | Alternatives | Recommendation |
|---|---|---|---|---|---|
| P-1 | **Should Principle have its own identity?** | K4 leaves it open: "Whether Principle warrants a distinct technical artefact type remains open" | Whether paradigms can share a principle, and whether a creed tenet can cite one | (a) keep principles as fields, cited as `paradigm-id#name`; (b) a principle kind, related by an existing relation; (c) leave principles unshared | **(a) first**: no new kind. It gives principles identity without a taxonomy change. Revisit (b) when two packs hold the same principle. |
| P-2 | **What a soft or intellectual relationship does at adoption** | The meaning of `suggests` and of "relates to" decides whether composing knowledge adopts it (K4 §5, §6, §10) | Today one select with a cascade brought 125 artifacts against 16 without `suggests`, and nothing records why | (a) unchanged; (b) a cascade never selects across `suggests`, as the action context already treats it as a suggestion; (c) a new non-adopting relation | **(b)**: align the cascade with the action context's existing meaning. Record the cascade path as the adoption reason. No new relation. Its implementation belongs to E2. |
| P-3 | **What an unscoped artifact carries into an action** | Applicability semantics: the ownership rule spreads what a project-wide artifact reaches into every action, past its authors' `scope` | `DIRECTIVE_034` reaches documentation actions through `DIRECTIVE_041` | (a) unchanged; (b) what a project-wide artifact reaches keeps any `scope` its own authors gave it; (c) content only (scope `DIRECTIVE_041`, or I-1 conditions) | **(c) now, (b) to decide.** Content fixes the case. Only (b) stops the class. |
| V-A to V-D | See the [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/): V-B and V-D ruled 2026-12-12, pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)); V-A and V-C pending (reframed as invariants in the revised assessment) | — | — | — | — |

**Not referred.**

- **The `rejects` write defect.** Routine; filed as [#720](https://github.com/open-kitty/spec-kitty-charter/issues/720) (below).
- **Provenance of adopter edges on consulted reads** (§3.2). [recommendation] Add the holding pack and keep the words
  on graph edges. This is A3's L3 and P9, already candidates, and goes to E2.
- **A reason on an exclusion.** A3's I-4, unchanged.

**Filed as [#720](https://github.com/open-kitty/spec-kitty-charter/issues/720)** (Bug, `follow-up`, 2026-12-12), on the dispatcher's word. The text as drafted:

> **putPackRelationship refuses a cross-pack `rejects` edge that a graph document may author.**
>
> - `PUT /packs/{p}/relationships` with `{"from":"paradigm:x","to":"refactoring::anti_pattern:big-bang-rewrite","type":"rejects"}`
>   answers 422 `drg_schema_error`: "anti_pattern:big-bang-rewrite is declared with no file; an anti-pattern is held by
>   anti_patterns/big-bang-rewrite.anti-pattern.yaml in the same pack".
> - Cause: the write declares the target as a node of `registered.graph.yaml`, and
>   `GraphRules.antiPatternsWithoutFile` refuses an anti-pattern node with no file in the pack.
> - The packs author 18 cross-pack `rejects` in `drg/fragment.yaml`, which load.
> - Observed on `914d0e6`; transcript on the E4 evidence page, S3.

## Not done

- **Item 2 (expressive fidelity)** is E3's.
- **Not exercised:** sibling conflicts, edge history after a removal, and a project-level adopter pack.
- **Content baseline:** the run used open-packs `main` @ `8cdc2ea`, not Charter's pin `1692a3b`.
- **No changes** to code, contracts or ADRs. One issue was filed: #720.
