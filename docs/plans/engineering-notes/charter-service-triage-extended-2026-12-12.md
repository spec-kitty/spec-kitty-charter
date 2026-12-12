---
okf_version: "0.2"
title: "Charter service triage, extended, 2026-12-12"
description: Charter judged on its own terms — capability, collaboration readiness, core-derived mechanisms it carries, and every open issue classified by what it needs.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/charter-service-triage-2026-12-12
  - plans/charter-delivery-2026-12-01
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - context/problem
  - context/product
audience:
  - profile: governance-lead
    guidance_text: Read sections 1, 5 and 6 for the classification of outstanding work and the questions for the Architect.
  - profile: charter-service-contributor
    guidance_text: Read sections 2 to 4 for what Charter provides and needs, and which of its mechanisms came from core.
---

<!-- cspell:ignore Wayfinder's wayfinder Wayfarer OCDD AMMERSE -->

# Charter service triage, extended, 2026-12-12

**Status: a triage, not a decision.** This page extends the
[Charter service triage of the same day](/plans/engineering-notes/charter-service-triage-2026-12-12/). It answers
section 4 (and Charter's side of section 7) of the Architect's supplementary commission of 2026-12-12, "Charter
evolution and Open-Packs integrity". That commission is in Wayfinder, on branch `claude/confident-sagan-5q30br` at
`a312dd0`. The revisions assessed are those of the first page: Charter `914d0e6`, Wayfinder `5722e8f` and core
`c38b45f`. The first page's T-numbers are reused here.

The commission's frame is that **core is a prospective consumer, not the specification**. This page therefore
judges Charter against three things:

- its own intended responsibilities and acceptance material;
- Wayfinder's direction;
- the collaborations it should serve.

It does not judge Charter against what core does today. Labels follow the first page: **[current]**, **[intended]**
and **[proposed]**. Two more are added: **[historical]** for a past decision or framing, and **[hypothesis]**.

## 1. Summary

- **Charter has independent utility now, and most of what it lacks is semantic, not structural** [current]. The
  contract is fully built, and the service runs standalone. What keeps it from serving Wayfinder's intended
  collaborations is a short list (section 3.3):
  - a candidate preview that puts nothing in force;
  - the force of each item;
  - a "not established" state;
  - a notice of *what* changed;
  - scoped access;
  - batch text;
  - a held pin, with provenance.
- **Charter was not designed wholly independently of core. Its founding material is a core-extraction plan**
  [historical]:
  - `context/problem.md` opens with "The charter is tangled into the CLI";
  - `context/product.md` names core's runtime as its first consumer and says "Not hosted … scoped to one
    worktree";
  - ADR-0008, ADR-0010, ADR-0011, ADR-0016 and ADR-0021 build a strangler of core's Python charter, with a
    conformance corpus against it;
  - the nine acceptance promises in `tests/scenarios/charter/PROMISES.md` come from core's charter-offering suite.

  The turn to independent design came later: the operator rulings of 2026-10-20 (stand-alone, hosted-first, never
  read project config) and 2026-10-28 (design as if core did not exist). This **qualifies the Architect's
  observation** in commission §2.1. The independence is real, but it is a correction made partway through, and
  residues of the earlier framing remain (section 4).
- **The residues are bounded and named** [current]. They are:
  - worktree identity and naming on the wire;
  - the digest of core's `.kittify/config.yaml` and `charter.yaml` in the source fingerprint;
  - the one-daemon-per-worktree lifecycle that core starts (ADR-0011);
  - the founding pages and the core-relative divergence register;
  - a set of core-shaped issues.

  One existing issue, **#127**, removes most of the wire and persistence residues. It is necessary,
  independent, and in the wrong milestone (section 4).
- **Charter's structure is not uniformly manageable** [current], which bears on commission §2.1 and §10:
  - the main code is about 132,000 lines, of which `packs` is about 83,000 (63%);
  - seven `packs` and `activations` classes exceed 1,000 lines;
  - `packs.infra.storage` held 51% of the hotspot score on 2026-11-25;
  - the governance overhead is heavy: 85 decision records and a long process charter.

  The hexagonal slices and the ArchUnit gate hold the boundaries. The weight sits in one module and in
  relation semantics spread across several walkers (first page, T7 and T22).
- **Of 110 open issues** [proposed]:
  - 47 are necessary and can be done in Charter alone;
  - 24 need a clarification first;
  - 24 depend on another capability, mostly the consumer;
  - 11 are obsolete or disproportionate today;
  - 4 are framed by core's history and would carry it into Charter if done as filed.

  Four more issues, counted under class C, carry the same risk (#452, #335 to #337). See section 5.

## 2. Independent capability assessment (commission §4.1)

### 2.1 What counts as a requirement

| Source | Standing | Use here |
| --- | --- | --- |
| `context/product.md`, "What the charter is for": one answer to "what governs this step?", from one source, and a failure to produce it is reported | **Established**: Charter's own purpose. It matches Wayfinder INV-02 and "Applicable expectations" | Primary yardstick |
| Accepted Charter ADRs about the model (packs, activation, resolution, refusal, ADR-0084 and ADR-0085) | **Established** within Charter's authority | Yardstick, subject to section 6 |
| Wayfinder Decided statements (usable on its own; selection is separate from activation; uptake is not universal pinning; no universal combination rule) | **Established direction** for the ecosystem | Yardstick. Conflicts are reported, not chosen |
| Wayfinder Candidates (three-state answer, rules of combination, CG-1 to CG-10) | **Candidate** | Measured against, marked as candidate |
| Journeys 01 to 12 and their scenarios | Charter's acceptance material. 29 of 46 journey scenarios are `@WIP` | Partly stale (2.3) |
| `PROMISES.md` (core's nine promises) | **Historical**: inherited from core's suite | Kept where a promise matches Charter's purpose, not because core had it |
| ADR-0008, ADR-0010, ADR-0011, ADR-0016, ADR-0021, ADR-0033, the problem page | **Historical**: strangler and extraction framing | Not a requirement source (section 4) |

### 2.2 Assessment by concern

| Concern | State [current] | Judgement |
| --- | --- | --- |
| Functionality and independent utility | 79 operations built; standalone start verified on rc.3; content always comes from open-packs | **Met** for a determined user. Packaging (M1 to M3) is the gap |
| Completeness against Charter's purpose | One answer per context: yes. Failure reported: yes for unreadable packs (500 `pack_unreadable`); **no** for an unmet `requires`, which is silent | **Mostly met.** The silent unmet requirement contradicts Charter's own purpose statement, not only Wayfinder's |
| Usability and operational access | About eleven launch flags; a token by hand; one call per artifact text; no list of activations; README out of date | **Weak.** This is the cheapest area to improve |
| Semantic coherence | Relations interpreted per operation; a `suggests` becomes `selected`; edge words dropped; an anti-pattern reads as guidance; `enforcement` only on the directive body | **Weak.** It is the main architectural debt (T7) |
| Information ownership and authority | The service holds the activation (ADR-0084) [intended]; core's ledger is the operational owner [current]; Charter reads no project file as governance, but digests two | **Coherent in intent.** One residue (section 4) |
| Selection, establishment, activation, resolution | One write selects, adopts and activates. Resolution is by layer, required floor, lock and override. With no packs named, the closure is every configured pack | **Diverges** from Wayfinder (Decided: selection puts nothing in force). Combination is a realization, not the rule (T9) |
| Revision handling and continuity | Live by default; a pin cannot be held; the fingerprint cannot be resolved; the version history keeps labels only | **Gap** against both ADR-0085's own stated intent and Wayfinder's "nothing silently held" (T6, T17) |
| Guarantees and their conditions | The contract and scenarios hold under `verifyAll`. Refusal is explicit for invalid content. The round trip holds for Charter's example packs | **Held where specified.** The *semantic* guarantees have no oracle (T7) |
| Defects and gaps | First page, T3, T11 to T17, T21 | See the first page |
| Structure and maintainability | `packs` holds 63% of the main code and most of the hotspot score; ADR-0082 migration under way | **Concentrated debt**, not a spread one |
| Independent improvements | Section 3.3 and section 5, class A | — |

### 2.3 The acceptance layer lags the implementation

The user-level acceptance criteria, the journey scenarios, are mostly not executed. 29 of their 46 scenarios are
`@WIP`, and some of those describe surfaces that are now built:

- deactivating a required directive is refused (DIV-204);
- profile selection (ADR-0078);
- mission-type registration.

Journey 12's "Every step comes with the context and prompt to act on" carries the comment "Whoever merges second
drops the tag and closes #572". #572 is closed and PR #567 merged on 2026-11-15, yet the tag is still there.
`PROMISES.md` was last updated on 2026-11-15. It still reads activation reads as a "501 pin" and the active charter
as local (ADR-0033).

**Consequence:** Charter's operation-level contract is well assured, but nothing executable says that a *person's
goal* is met. This is the assurance that the commission's "meaningful acceptance criteria" asks for.

**[proposed]** An Op that re-binds the journey scenarios whose surfaces exist, and drops or rewrites the rest
against Charter's purpose. It is cheap, independent, and the best evidence of independent utility. It also
supersedes #15's intent.

## 3. Collaboration readiness (commission §4.2)

### 3.1 What Charter provides, and what it needs

| Exchange (Wayfinder catalogue where one exists) | Charter provides [current] | Charter needs from the consumer | Ready? |
| --- | --- | --- | --- |
| Discover and assess the offering | Packs, kinds, artifacts, references, relationships, pack doc | A token | **Yes, for discovery.** Assessment is weak: applicability is prose, there are no values, and built-in packs answer 404 on pack reads (T14) |
| Make an offering available (X-31, from Open-Packs) | Registration from an archive, a filesystem or git; dry run; version order; `pack-doctor` | A pack in the canonical model | **Yes**, off by default |
| Establish a Charter (X-36 to X-39: interview, candidate, recommendation) | Nothing before activation: no candidate preview, no recommendation | — | **No.** The interview is not Charter's (ADR-0020); a candidate preview is a provider gap (A1 G2) |
| Activate (X-17, X-18, X-30, X-41) | Create and replace, select and exclude, presets, deactivation | Activation document, `If-Match` | **Yes.** No actor and no reason are recorded; adoption is the consumer's record (ADR-0084 d4) |
| Ask what applies (X-16, X-19, X-29) | Effective reads, action context, governance, tensions, graph, profile selection, model recommendation | Activation id; context (mission type, action, role, task type) | **Yes, with gaps:** no force per item, no "not established", unmet requirements silent, one call per text |
| Be told of a change (X-17, X-18, X-40) | ETag, `governanceFingerprint`, `activationsAffected`, `pinNotHeld`. Pull only | Polling | **Partial:** says *that*, not *what*. No push; carriage is not Charter's |
| Reconstruct what applied | A citable fingerprint; no resolution | — | **No** (T17) |
| Consume during operational work | REST, HATEOAS, problem+json, contract-version header | A client; there is none generated or published, and no MCP | **Usable by hand.** M2 (read script) and #217 (client) close it |

### 3.2 Whose decision it is

| Decision | Belongs to | Note |
| --- | --- | --- |
| What applies in a context; combination; closure; validity of content | **Charter** | INV-02 |
| What an item means and how binding its *kind* of authority is | **Charter expresses it; Wayfinder owns the meaning** (ADR-0006 §1) | `enforcement`, `required`, locks and `policy` need one stated meaning (T7; #516) |
| Who holds authority; who may adopt; the act of adoption | **Organizational domain / consumer** | Charter must not grow an approval workflow. It should accept a reason and an actor if one is supplied (A1 G7, G11) |
| Whether a revision is taken up at once, at a boundary or on adoption | **The authority holder** (Wayfinder Candidate) | Charter provides the mechanism: hold, pin, notify (T6) |
| The interview | **Consumer** (ADR-0020); layered help from Charter's deterministic reads (First Light AR-3) | — |
| Delivering guidance to a performer, in a tool's format | **Harness Adaptation** | M2 shows where the boundary falls |
| Enforcement and observing deviation | **Others** (Wayfinder Decided) | Charter's guards (#340, #434) need checking against this (section 5, class C) |
| Lifecycle of the process that serves Charter | **The deployer** | Not core by definition (ADR-0011 is historical) |
| Event carriage | **Generic carriage** (Wayfinder UCap-10) | Charter originates the meaning of change facts; it need not write a ledger |

### 3.3 What obstructs legitimate collaboration, and where each fix belongs

| Gap | Provider (Charter) | Consumer | Shared contract | Elsewhere |
| --- | --- | --- | --- | --- |
| Candidate preview, without activating | `dryRun` on activation writes, or a candidate read | — | Contract addition | — |
| Force per item; "not established"; unmet requirement | One relation-semantics policy; carry force and an `unmetRequires` bucket | — | Meaning from Wayfinder (#516, "Applicable expectations") | — |
| Notice of what changed | A per-artifact change list on registration and reads | Decide when to take it up | Notice semantics (X-17, X-18, X-40) | Carriage: events or generic notification |
| Held pin and provenance | Keep pinned versions; resolve a fingerprint | — | — | Open-Packs: released per-pack archives |
| Scoped access, and telling agent from human | Scopes on the contract (#127) | Hold a read-only credential | Auth model | Identity: deployment |
| Batch text | An embed flag or batch read | — | Contract addition | — |
| A client | Generated clients from the contract (#217) | Use one; do not reproduce resolution | Contract release (M3) | — |
| Core's synthesized pack does not register (#452) | **Nothing**: the canonical model stands | **Core writes the canonical pack** | — | — |
| Core starts and stops the service per worktree (#70) | Document the start interface (M1's `~/.charter`) | Core adapts its launcher, if it wants one | — | Deployment |

## 4. Core-derived mechanisms Charter carries (commission §2.3)

| Mechanism | Where [current] | Origin [historical] | Recommendation [proposed] |
| --- | --- | --- | --- |
| Worktree identity on the wire: the `Charter-Worktree` header, `ServiceInfo.worktree`, `CHARTER_WORKTREE_TOKEN`, `charter.worktree-id` | Contract headers and schemas; `WorktreeToken`, `WorktreeGuard`; 22 main source files | ADR-0011 (core's per-worktree daemon) | **Retire through #127**: `Charter-Instance`, `instance`, scoped bearer. It was ruled on 2026-10-20 and is still open in "4.x cutover" |
| Digest of `.kittify/config.yaml` and `charter.yaml` in the source fingerprint | `ProjectConfigSources`, `charter.project-config-dir` | ADR-0018 D8 and D9 (freshness against core's files) | **Retire through #127**: the fingerprint covers packs only. Charter must not observe a consumer's persistence |
| One daemon per worktree, started by core | ADR-0011; `service-lifecycle.md`; #70 | Core ADR 2026-10-03-1 | **Supersede** with deployment-neutral modes (per person, per project, hosted), decided by the deployer (O6, T8). Core's launcher becomes a consumer choice |
| Strangler stages, shadow reads, conformance to core's Python | ADR-0008, ADR-0010, ADR-0016, ADR-0021; #14, #69, #74, #76; the divergence register framed "core does X, Charter does Y" | The extraction plan | **Re-file** as consumer-side adoption alternatives for the Wayfarer to design. Recast the divergence register as Charter's *rulings* (it already holds them), not deviations from an oracle |
| Founding pages: problem, product | `context/problem.md`, `context/product.md`; README status | The extraction plan | **Rewrite** around Charter's purpose and consumers in general (fold into T4 and T5) |
| `PROMISES.md` from core's suite | `tests/scenarios/charter/` | Core's acceptance suite | **Keep** the promises that state Charter's purpose (refuse unsound governance; the closure decides). **Drop** the bookkeeping (2.3) |
| Mission-type step and action vocabulary; guards and emits on transitions (#339 to #341, #434) | Mission-type schema; step contexts | Core's `next` state machine | **Clarify** (section 5, class C). Wayfinder makes a Mission Type a recipe, never a prerequisite. Guards enforce, and emits produce events. Both risk Charter modeling core's runtime |
| Charter's own governance through the core CLI (#702) | `.kittify/charter/`, `charter.md` "Known gaps" | Repository tooling | Not a Charter defect. **Opportunity:** this repository could take its own guidance from its own service, which would be a standing proof of independent utility |

**Evidence against over-reading this:**

- the contract's `@contract` scenarios assume no core CLI behavior that I found;
- the pack model was rationalized against Charter's own canonical model, with no legacy readers (charter.md,
  2026-11-10);
- the service reads no core file as governance.

The residues are at the edges (identity, freshness, lifecycle, documentation), not in the model.

## 5. Outstanding work classified (commission §4.3)

The classes are the commission's own. The class is this triage's judgement from issue titles, bodies where read,
and the plans. It edits no issue. A class with a leading star holds the items to act on first.

### A. Necessary, and can be done in Charter alone

- **★ Integrity and correctness:**
  - #701 (with #51);
  - #463;
  - #601, #675, #676, #679;
  - #477;
  - #696;
  - T3, not yet filed.
- **★ Decalcification and access:**
  - #127. It also closes A1 G17 (scoped tokens) and part of #73.
- **★ Usability and standalone use:**
  - #207, #211, #212, #214, #230;
  - M1 and M2 (no issue yet);
  - #416 (lookup cache, which bears on latency).
- **★ Release:**
  - #45 and #468, reframed as "a contract release *any* consumer can pin";
  - #549 and #632 (pack-doctor, shared with open-packs);
  - #196 before a final tag.
- **Semantics and structure** (one slice; T7, T22):
  - #614 and #636;
  - #397, #519, #518;
  - #426, #404.
- **Model hygiene before 1.0:**
  - #178 (field names across kinds);
  - #130 and #133 (refusal enums);
  - #433, #417.
- **Assurance:**
  - #68 (validate responses against the bundle);
  - #15, superseded by the journey re-bind of 2.3;
  - #645.
- **Maintenance:**
  - #49, #50, #52;
  - #197, #205, #596;
  - #530, #531, #657;
  - #543 (exportPack, which also serves provenance);
  - #61 (pack-author how-to).

### B. Requires architectural clarification first

| Issues | Question | Who |
| --- | --- | --- |
| #516 (statement authority vocabulary), #55 (override, extend, enforce) | What "binds" and "advises" mean, and how locks relate to "only the one who made an item binding may relax it" | Architect (meaning), then operator |
| #16 to #20, #22, #82, #152 (creeds and values) | Is values a separate optional layer (First Light AR-4)? Wayfinder defers creeds as data | Architect |
| #163 (framework scope), #40 (recommended tools), #157 (trust for executable assets) | Structured applicability; whether tool install and verify is Charter's or Harness Adaptation's; whether trust policy is enforcement | Architect |
| #164, #434, #513, #528 (mission-type requirements, transitions, substeps, distribution) | How much of a recipe Charter models, given "a recipe, never a prerequisite" and that execution belongs elsewhere | Architect |
| #685 (strict profile references) | Already awaiting the Architect | Architect |
| #73 (staleness and freshness) | The Charter half is the notice semantics (X-17, X-18, X-40); the seam half is the consumer's | Architect for the notice meaning |
| #349 (second writer) | Matters only for hand edits under a shared root; depends on the deployment mode (O6) | Operator |
| #226 (hosted configuration), #234 (container) | Held behind ADR-0084. Hosting is outside Wayfinder's near-term roadmap | Operator |
| #143, #158 (verifiable distribution, content hashes) | Whether provenance (T17) is reached through released archives and hashes | Architect, with Open-Packs |

### C. Depends on another capability

- **Core, as consumer:**
  - #13 (core ingests the contract);
  - #332 to #343 (core follow-ups);
  - #361 (epic);
  - #452 (core writes canonical packs);
  - #306 (waits on spec-kitty#6987);
  - #702 (a core CLI that accepts the canonical schema).

  These belong in core's tracker, or should be held until incorporation, as the issue rules already say. Each is
  the *consumer adapting*, which is the right direction.
- **A first consumer being chosen** (D-14 / A1):
  - #217 and #219 to #223 (Java client);
  - #225.
- **Open-Packs:** the rc.4 gate (open-packs #343), the paired release (O5), and the released archives for T17.

### D. Obsolete or disproportionate today

| Issue | Reason |
| --- | --- |
| #6, #142 | Epics whose scope is delivered; close with evidence, or rescope |
| #14 | Read shadow against Python: Charter is not judged against core (ruling of 2026-10-28) |
| #36 | Bootstrap review follow-ups from 2026-11-03; review and close |
| #494 | "Green nightly runs": the nightly runs are green on `914d0e6` (first page, section 4). Close with that evidence |
| #128 | Contract 1.0.0: excluded from Wayfinder's roadmap, and gated on 5.7 of the first page |
| #396 | Multi-replica tenancy: hosting is not on the roadmap |
| #159 | Accreditation needs an attestation server: no demonstrated need |
| #151 | A model-discipline benchmark pipeline: no demonstrated consumer need |
| #21, #23 | Perturbation probe; N-generic matrix and ranking. First Light A3 found the numeric layer beyond any demonstrated need |

### E. Would introduce historical constraints, or is framed by them

| Issue | Constraint | Recommendation |
| --- | --- | --- |
| #70 | Core starts and stops Charter per worktree | Re-file as a consumer concern; Charter documents a start interface (M1) |
| #69 | A per-operation switch in core, as *the* integration | Leave the adoption shape to the Wayfarer's alternatives (commission §3, §5.4) |
| #74, #76 | Strangler stages 3 and 4, and removing Python | Consumer retirement plan; not Charter work |
| #452, "alternatively, a translation at the seam" | Would carry core's legacy pack layout into the seam | Reject that alternative; core writes the canonical pack |
| #335 (rename the activation key, with a migration), #336, #337 | Core-internal migrations | Core's tracker |
| ADR-0011, ADR-0033 (part), ADR-0018 D8 and D9 | Per-worktree lifecycle; local truth; project-file freshness | Supersede (#127, O6); ADR-0033 is already partly superseded |

The counts in section 1 count each issue once: #452 and #335 to #337 under class C, though class E names them
too. #702 is counted in class C.

## 6. Charter and Open-Packs: Charter's side (commission §7)

| Concern | Charter [current] | Open-Packs [current] | Observation [proposed] |
| --- | --- | --- | --- |
| Authoring intellectual content | None; Charter's tests use their own example packs (ADR-0070) | Authors and maintains | Clean. Charter's independence from the content is real |
| Representing it | Owns the pack model, schemas and contract (ADR-0015, ADR-0017) | Follows the model; validates with `pack-doctor` | The representation lacks force, applicability and external references. Authors may compensate with `required` and prose `when` [hypothesis: the content review found 47 of 63 directives `required`, mostly without `explicit_allowances`] |
| Making offerings available | Registers packs; keeps one version | Releases per-pack archives on a final tag; none since `v0.1.0` | Pairing is by commit, not release (M3) |
| Discovery and assessment | Offering reads | Pack READMEs; Charter answers 404 for built-in packs (T14) | Assessment depends on representation |
| Selecting and composing | Charter | Presets (`default`, `minimal`) | The `default` preset puts every built-in artifact in force. Resolution follows the content faithfully, so the content decides how heavy the defaults are |
| Establishing and activating | Charter, without the authority act | Interview guidance (`charter.prompt.md`) | Open-Packs' interview guidance shapes consumers' behavior (First Light PK-1) |
| Resolving guidance | Charter | — | — |
| Preserving historical evidence | A fingerprint, not resolvable | Archives, when released | Neither holds it today; together they can (T17) |
| Consuming during work | Consumers; Harness Adaptation | Step prompts that name legacy CLI commands (A1 G14) | Content written for one consumer leaks that consumer into the offering |

## 7. Questions for the Architect

1. **The contract of record.** Is Charter's OpenAPI contract the intended Charter contract that consumers adapt to
   (ADR-0004)? If not, what is the relation between it and Wayfinder's semantic contracts (ADR-0006)? This settles
   #128 and the 1.0 path.
2. **Force and answer states.** Adopt the "Applicable expectations" guarantee's three states, and force per item,
   as Charter's resolution contract? That decides T7's oracle, #516 and the meaning of `required`, `locked` and
   `enforcement`.
3. **Selection versus activation.** Should Charter separate a candidate selection from activation, either as a
   preview or as a distinct state? Or does that belong to the consumer?
4. **Revision uptake.** Is ADR-0085's "live unless pinned" the whole mechanism, or one policy among several that the
   authority holder chooses?
5. **Mission types.** How much of a recipe (steps, transitions, guards, emits) Charter models. Where execution
   semantics start belonging to operational coordination.
6. **Deployment.** Confirm that the lifecycle is a deployer's choice, which retires ADR-0011's "started by core" as
   a Charter decision.

## 8. Answers to the Wayfarer

### 8.1 Is resolution a pure function of packs, activation document and question?

**At its core, yes** [current]. The functions are:

- `InForceResolution.resolve(MergedClosure, Edges, InForceRequest)` in `packs.domain`. It is static and is documented
  as reading "only its arguments", changing nothing but a work meter's counts.
- `LayerMerge.attempt(…)` and `LayerMerge.floorOf(…)`, which compute the layer merge and the required floor.
- `EffectiveSet.queryOf(ActivationDocument)`, which builds the question from the document alone: selections, deny
  entries, language filter and pins.
- `EffectiveSet.of(document, closure, merged, answered)` in `activations.domain`.

No class in `packs.domain` or `activations.domain` imports Spring, `java.nio.file` or a clock.

The register and the store are reached only through two ports of `EffectiveReadService`:

- `ActivationRepository.find(id)`, which reads the stored document;
- `AvailablePacks.session(packIds)`, which opens one consistent read of the closure through `ClosureQueries` and
  `ClosureView` over the filesystem store.

So the computation could run without the daemon, for example as a library or a CLI beside `pack-doctor`. No such
entry point exists today. Four qualifications:

1. **The input is the stored document, after the cascade.** The write services (`ActivationSelectionService`,
   `ActivationExclusionService`, `ActivationWrites`) write cascaded targets into `selected`. Resolution is pure over
   *that* document, not over the adopter's intent (A2 D1).
2. **"Packs" means the versions the store holds.** A pin is passed into the question, but only one version of a pack
   is held. The answer therefore depends on the register's state, not only on what the document names (ADR-0085 d2).
3. **The pack session can refuse.** It refuses with `pack_unreadable` when a named pack is no longer configured, and
   the work meter can stop a resolution at its budget. These are deliberate failure paths, not hidden state.
4. **The fingerprint is a digest of the closure's files as held.** Optionally it also covers two project files
   (section 4). So the reference the answer cites is the store's, not a content-addressed name of its inputs.

### 8.2 The Wayfarer's section 7 allocation, against section 3.2

It largely survives. The differences:

- **Force.** The Wayfarer gives force to the adopter. Today force is authored by publishers and by organization
  packs (`required`, `locked`, `enforcement`, required presets), and Charter applies it. Moving force to the adopter
  would make a pack's `required` a *recommended* force. That is a model change, and it is question 2 of section 7.
- **Composition.** "Charter as decision support" conflicts with the cascade. A `suggests` reached by a selection is
  written as `selected`, which is a selection decision Charter takes for the establisher. This strengthens T7.
- **Recording the decision and its basis.** This is allocated to Charter, but no actor or reason is recorded today
  (A1 G7, G11). It is a provider gap, not a disagreement.
- **"What was in force when".** This is allocated to Charter, but it is not built. There is no activation history,
  the version history keeps labels only, and the fingerprint cannot be resolved (T17). It is the largest gap the
  allocation exposes.
- **"Format meaning: the Charter domain."** This needs one clarification: the *domain*, whose meaning Wayfinder
  holds (ADR-0006 §1), or the Charter *component*. Section 3.2 assumed the former.
- **Consumers keep no competing copy.** Core's ledger is such a copy today. That is a consumer adaptation, in line
  with ADR-0084 and Wayfinder ADR-0006 §3.

## 9. Limits

- The issue classification reads titles for most issues and bodies for about fifteen. A different reader could
  move items between classes B and A.
- The code-size figures are line counts of `src/main` and `src/test`, not a complexity measure. Charter is not
  compared with core's size.
- The core-derived residue scan searched for worktree, `.kittify` and project-config terms, and read the founding
  pages. It did not audit every schema field for a core origin.
- No Open-Packs repository content was read for this page. Its figures come from the dispatcher's relay of the
  Open-Packs content review at `f3349a7`.
- The same subagent and spot-check limits as the first page apply.
