---
title: "First Light: consolidated consumer evidence"
description: What the Wayfinder reference case showed a consumer needs from Charter, what already satisfies it, and the limits, content gaps and local content it exposed.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read this for the consumer needs the reference case demonstrated and how each finding was classified.
  - profile: charter-service-contributor
    guidance_text: Read this for the composition limits a consumer meets today, with the evidence row behind each one.
---

# First Light: consolidated consumer evidence

**Status: investigation note, not a decision.** This is the consolidated consumer evidence of the
first stage, accepted by the requester as research input on 2026-12-06 (not ratified) and kept here
unchanged in substance. "The disposition" below means the requester's written disposition of that
reconnaissance, dated 2026-12-06, whose points are summarized in the [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/).
Where the [architectural assessments](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/) later refined a
finding, the synthesis says so. This page is not edited to track them.

<!-- cspell:ignore REPR CHAL MISUND UNREC -- classification and row codes used only on these pages -->

Row identifiers (AUTH-1 to SET-2), the independent review of the composition matrix, the
semantics questions Q1 to Q6 and the consumption evidence are in
[Consumer evidence: details](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details/).

## 0. The reframing

Wayfinder is the **reference consumer case**, not a content inventory.

The question is whether Charter lets an independently motivated undertaking select, adapt, extend and consume shared guidance:

- preserving its intended meaning, applicability and obligations;
- keeping one authoritative home for reusable knowledge;
- without maintaining its own duplicate guidance library.

**Consequence for the C1 specimen** (retained as experimental evidence only):

- It restated about 20 of 44 sub-practices as local directives.
- Under this framing, much of that restatement is a **symptom, not a solution**. Some rows were restated because Charter has no way to *refer to* guidance whose authoritative home is outside Charter.
- Others were restated because existing offering knowledge could only be taken **whole**, so a narrowed reading had to be copied.
- Treating those rows as "missing offering content" would disguise **composition limitations** as content problems.
- The specimen is therefore evidence of what a consumer is forced to do today. It is not a model for the undertaking pack.

---

## 1. Demonstrated consumer capability needs

Each need is grounded in what the ratified page asks of its guidance, not in its text. Each traces to C1 rows where Charter was exercised.

| # | Capability need | Grounded in (ratified section) | Exercised in rows |
|---|---|---|---|
| **N1** | **Select** individual practices **without importing unrelated obligations** (selective adoption without over-reach) | One authoritative home; Tools (no harness prescribed); Domain modeling (strategic only) | MERGE-1/4, HOME-1, DOM-1, WRI-1, EVI-3, TOOL-1 |
| **N2** | **Adapt** shared guidance locally (narrow, rescope, reword an obligation) while the shared text keeps its authoritative home, and **know when the shared text changes** | One authoritative home ("link to it; don't copy it") | TERM-1, ATTR-3, MERGE-1, WRI-1, EVI-2 |
| **N3** | **Decline** guidance with a **recorded reason**, distinguishable from "not applicable" | Decisions and their reasons (make material judgment calls visible) | TOOL-1, DEC-1, DOM-1, HOME-1, EVI-2 |
| **N4** | **Refer to** guidance whose authoritative home is **outside Charter** (repository governance, ADRs, conventions) instead of restating it | One authoritative home; Authority (maintainers "recorded there") | DEC-1, DOM-2, SET-1, AUTH-1, CHART-1 |
| **N5** | Express **applicability and proportionality** (by stakes, claim significance, context) as part of the guidance's meaning | Evidence and intent (proportional); Challenge (in proportion to the stakes); Tools (in proportion to weight) | EVI-3, CHAL-2, TOOL-2, ATTR-3 |
| **N6** | **Inspect** the effective composition and its **transitive obligations** before adoption, telling apart deliberate choice, suggestion, binding requirement and unmet requirement | Charter section (keep composing, approving, activating, consuming apart) | transitive section; review P1; Q1, Q4 |
| **N7** | Keep **composing, approving, activating and consuming** apart, with adoption evidence. *Held provisionally in Wayfinder's records (disposition point 5)* | Charter section | CHART-1 |
| **N8** | **Consume** guidance text without Core or the CLI, by people and agents, reproducibly, with revision identity | Charter section ("consumable without Core or its CLI") | CHART-2; consumption evidence in the details page |
| **N9** | Keep **authoring resources** (templates, personas) available **without making them normative** | Writing for readers (personas are not roles; no tooling change); disposition point 6 | AUTH-5, WRI-2; Q3; reconciliation §3 |

---

## 2. Classification of the evidence into the six requested categories

### 2.1 Existing Charter capabilities that satisfy needs

These already work.

| Capability | Need | Evidence |
|---|---|---|
| Artifact-level selection (`selected.<kind>`; nothing pulled in at read) | N1 (whole artifacts) | OBS; ADR-0059 A4 |
| Deny entries held against cascades | N3 (without reason) | OBS (log 22) |
| Same-id layer replacement with provenance (`layerOverrides`) | N2 (whole artifact) | OBS on rc.3 and `main` |
| `overrides` edge (hides the target, satisfies requirements on it) | N2 (whole artifact) | OBS on rc.3; **`main` unresolved** (review P4) |
| `suggests` / `rejects` to reusable tactics, procedures and anti-patterns | N1, N5 (indirectly) | OBS. Good reuse cases: TERM-3, DEC-2, CHAL-1, WRI-2, HOME-1 anti-patterns, DOM-1 strategic tactics |
| Effective reads: in force, skipped with reason, `required`, `policy`, `appliesThrough`, tensions, graph, revision, `governanceFingerprint` | N6 (partly), N8 (partly) | OBS (Q3) |
| Live inheritance (ADR-0085 d1); activation as the service's document (ADR-0084 d1) | N2 (change *applies*) | OBS (Q6) |
| Offline validation (pack-doctor, schemas, digests) | N8 (authoring side) | OBS |
| Assets served by pack reads; templates and assets not activatable | N9 (partly) | OBS (Q3; reconciliation §3) |

### 2.2 Semantic or compositional limitations

These are capability shortfalls in Charter, not content problems.

| # | Limitation | Needs affected | Evidence | How C1 hid it |
|---|---|---|---|---|
| **L1** | **No provision-level selection or narrowing.** An artifact is taken or declined whole; `refines` adds a sibling instead of narrowing | N1, N2 | review P1; MERGE-1/2, HOME-1/2, WRI-1, EVI-3, DOM-1 | Restated narrowed readings as local directives, or accepted over-reach (8+ unratified obligations) |
| **L2** | **Whole-artifact replacement has no upstream-change notice** (a replaced shared artifact can change unseen) | N2 | TERM-1, ATTR-3 (ADR-0066 concession) | Treated as acceptable friction |
| **L3** | **Edge reasons are dropped** from the effective graph, so a reuse caveat ("reuse, except…") is lost | N1, N2, N6 | review P1 (0 of 31 edges keep a reason) | Caveats written into edges silently vanished |
| **L4** | **No decline reason** | N3 | TOOL-1, DEC-1 | Reasons carried only in prose |
| **L5** | **No reference to an external authoritative home.** Nothing can say "met by / defined in X outside Charter" | **N4** | DEC-1, DOM-2, SET-1, AUTH-1 | **Forced restatement** of Wayfinder's own governance as directives: a duplicate library in miniature |
| **L6** | **Applicability and proportionality not expressible structurally**: `when` is prose; `scope` and `explicitAllowances` unused in resolution; enforcement levels are three fixed values; tables cannot be carried | N5 | EVI-3, CHAL-2, TOOL-2, AUTH-4; Q3 | Proportionality left in prose; levels assigned without ratified basis (review) |
| **L7** | **Inspection gaps.** Cascade stores targets as `selected`, so a suggestion becomes binding and is indistinguishable (Q1). Unmet `requires` is silent (review P1, Q4). There is no pre-adoption state | N6, N7 | Q1, Q4; review P1 | Not visible in the specimen |
| **L8** | **No informative or reference-only state.** Top-level templates are not served | N9 | Q3; reconciliation §3 | — |
| **L9** | **Pin is a version label, not honored** (ADR-0085 d2, justified gap) | N2 (deliberate adoption of change) | Q6 | — |

### 2.3 Unsuitable representation of existing knowledge (offering side)

The knowledge exists in the offering, but in a form a selective consumer cannot use faithfully.

| Knowledge | Representation problem | Rows | Relation to limitations |
|---|---|---|---|
| Landing changes via PRs; merge authorization | DIRECTIVE_045 bundles PR landing with mission-spec reads and `consolidate` rules | MERGE-1/2 | L1 (could be solved by splitting, or by provision selection) |
| One authoritative home | DIRECTIVE_044 bundles canonical-source discipline with a CLI/tool mandate and an upstream-issue rule | HOME-1/2 | L1 |
| Decision records | DIRECTIVE_003 requires immediate recording and inline markers; no proportionality | DEC-1/2 | L1, L6 |
| Strategic domain modeling | The DDD paradigm requires tactical artifacts | DOM-1 | L1 |
| Citation discipline | `research-citation-discipline` bundles tiering, a register and locus citation; `bare-sha-citation`'s rationale assumes squash loss | EVI-2/3 | L1, L6 |
| Reading intent before risky operations | Generic procedure coupled to Spec Kitty Missions | MERGE-4 | (content coupling) |
| Persona reference | `declare-page-audience` names the persona field `profile`, which conflates readers with roles | AUTH-5, WRI-2 | N9 |
| Agent signing | DIRECTIVE_029's scope (unattended automation) is in prose, so it reads as universal | ATTR-3 | L6 |
| Term interpretation | DIRECTIVE_032 encodes one policy (confirm before proceeding) as universal; Wayfinder's "state your reading and carry on" is an equally legitimate alternative | TERM-1 | L6 (a variant could be an applicability choice), or legitimately local (override) |
| Mission step prompts | Instruct Legacy CLI commands, so they are unusable for independent consumers | (consumption evidence in the details page) | N8 |
| Interview guidance | Agent normalizes answers; recommended answers | (C6) | — |

### 2.4 Genuine reusable-content gaps (candidates only)

These are candidates, **not** commissioned. Knowledge with no counterpart that is generic in kind, meaning other undertakings would plausibly need it.

| Candidate knowledge | Rows | Why it may be reusable | Status |
|---|---|---|---|
| Separating roles, delegated responsibility, decision authority, technical permission and accountability; "permission to merge is not approval"; "recording a decision does not confer authority"; "metadata is not proof" | AUTH-2, MERGE-3, DEC-3, WRI-3, ATTR-2/4 | Governance distinctions independent of Wayfinder | **Candidate.** Needs an independently motivated second consumer; **reconcile with the Open Packs backlog** before any authoring |
| Agent contribution attribution (commit trailers; commissioning reference) | ATTR-1 | Generic agent-collaboration practice | **Candidate**, as above |
| Distinguishing knowledge provenance, decision traceability and operational traceability | TOOL-2 | Generic | **Candidate**, as above (also L6: tables) |
| Persona and stakeholder scaffolds; journey template | — | Authoring resources (N9), not governance | **Already in flight:** open-packs draft PR #364 and #196. No new work |

**Not content gaps** (a missing counterpart is not a gap):

- AUTH-1, AUTH-3, DEC-1, DOM-2, SET-1, CHART-1: these are **references to Wayfinder's own authoritative records**. They need L5, not content.
- AUTH-4 and TOOL-2's tables are representation (L6), not missing knowledge.

### 2.5 Legitimately local content

Wayfinder's genuine local choices, expressed by **selection, decline, override or local extension**, not by a parallel guidance library.

| Local choice | Rows | Expressed by |
|---|---|---|
| Maintainer allocation; who ratifies; reservation to designated humans | AUTH-1/3, SET-1 | **Reference** to repository governance (needs L5). Not a directive |
| Wayfinder's ADR conventions, ADR-0003 views | DEC-1, DOM-2 | **Reference** (needs L5) |
| No execution harness; strategic DDD only; no Op/Mission placement | TOOL-1, DOM-1 | **Declines** (needs L4 for reasons) plus selection of strategic tactics |
| "State your reading and carry on"; signing optional; commit-pinned citation of other repositories | TERM-1, ATTR-3, EVI-2 | **Override / local variant.** A legitimate policy choice. Needs L2 (change notice) |
| Repository arrangements (`AGENTS.md`, `CONTRIBUTING.md`) | SET-2 | Out of scope for a pack |
| Specific extensions (proportional evidence; review findings do not ratify) | EVI-3, CHAL-2/3 | Local extension `refines`/`suggests` shared artifacts (needs L1, L6 to avoid restatement) |

### 2.6 Distribution, discoverability and consumption limitations

| # | Limitation | Need | Evidence |
|---|---|---|---|
| D1 | rc.3 cannot register 7/9 current org packs; no release carries pack-doctor; open-packs pins a commit and is unreleased | N8 | baseline in the details page |
| D2 | Released binary reports a snapshot contract version; no published client | N8 | consumption evidence in the details page |
| D3 | Text needs two extra calls per item; built-in pack docs 404; no list-activations read; "unreadable" reported as 404 | N8 | consumption evidence in the details page |
| D4 | An explicit config directory is needed (the default is global); host git ≥ 2.50.1 | N8 | consumption evidence in the details page |
| D5 | Documentation drift: glossary ("Active charter", preset terms), journeys 09/10, collision wording | N6 (understanding) | corrections in the details page |
| D6 | `default` preset description contradicts behavior | N6 | Q5 |
| D7 | Core consumers see stale content through core's pin | — | **With the Custodian**; excluded |

---

## 3. Proposed changes, each typed

**Type key:**

- **CAP:** addresses a missing capability.
- **KNOW:** addresses missing knowledge.
- **REPR:** addresses an unsuitable representation of existing knowledge.
- **DOC/DIST:** documentation or distribution.

No content authoring or restoration is commissioned. Content items are reconciled with existing Open Packs work.

| # | Change | Type | Addresses | Where (existing slice or work) | Status |
|---|---|---|---|---|---|
| **P1** | **Semantics note**: cascade stores as `selected`; unmet `requires` silent; edge reasons dropped; `refines` adds rather than narrows; unapplied preset floor binds (ADR-0031); locked-profile outcome. **Plus a targeted `overrides` check on `main`** | DOC (exposes L1, L3, L7) | N1, N2, N6 | Charter docs Op; **gates M4** | Recommended now |
| **P2** | Charter documentation reconciliation (glossary, journeys 09/10, collision wording) | DOC | D5 | Charter docs Op | Recommended now |
| **P3** | `default` preset wording | REPR (wording) | D6 | Open Packs | Recommended now |
| **P4** | Paired release; the binary reports its released contract | DIST | D1, D2 | **M3** (in scope) | Planned |
| **P5** | Independent reads with text; quickstart notes | DIST | D3, D4 | **M1, M2** (in scope) | Planned |
| **P6** | **Refer to an external authoritative home** (a reference or "realized by" carrier) | **CAP** | **N4 (L5)** | **M5 candidate** | Evidence-backed candidate. The largest source of forced duplication in the specimen |
| **P7** | **Decline reason** | **CAP** | N3 (L4) | M5 candidate | Candidate |
| **P8** | **Faithful selective adoption**: either (a) provision-level selection or narrowing `refines`, or (b) finer-grained offering artifacts | **CAP** (a) vs **REPR** (b) | N1, N2 (L1) | **Decision AD-1**; (b) reconciles with Open Packs; (a) is an M5 candidate | Decide which before acting (§4) |
| **P9** | Upstream-change notice for replaced/overridden artifacts; preserve edge reasons in the effective graph | **CAP** | N2, N6 (L2, L3) | M5 candidates | Candidate |
| **P10** | Inspection markers: unmet `requires`; cascade provenance (selected-by-cascade vs deliberate) | **CAP** | N6 (L7) | M5 candidates | Candidate |
| **P11** | Structured applicability and proportionality (`when`, `scope` used in resolution) | **CAP** (resolution) + **REPR** (content using it) | N5 (L6) | M5 candidate; **no content change until the capability exists** | Candidate, lower priority |
| **P12** | Informative or reference-only treatment of authoring resources (served templates or assets) | **CAP** | N9 (L8) | Decision AD-4; M5 candidate | Decide representation first |
| **P13** | Pin honoring | **CAP** | N2 (L9) | ADR-0085 d2 (held gap) | Unchanged |
| **P14** | Mission step prompts decoupled from Legacy CLI commands (or labeled) | REPR | N8 | Open Packs; relevant to M6 | Reconcile with Open Packs |
| **P15** | Split or rescope bundled directives (045, 044, 003, DDD paradigm, citation styleguide); applicability scope on 029 and 032; persona field naming | REPR | N1, N2 | Open Packs. **Only after AD-1** decides P8 (a) vs (b) | Hold |
| **P16** | Generic governance-distinction knowledge, attribution, traceability kinds (§2.4) | KNOW | — | Open Packs backlog. **Not commissioned on Wayfinder alone** | Record only |
| **P17** | Persona and stakeholder scaffolds; system-context canvas | KNOW (authoring resources) | N9 | Open-packs **#364** (operator ruling), **#196** | Already in flight |

---

## 4. Notes for the plan owners on M1–M6 (not adopted)

These are acceptance criteria and sequencing points only. No scope is added.

| Slice | Current text (Charter plan) | Reconsideration | Why |
|---|---|---|---|
| **M4** | "One small pack that holds only what the article needs … builds on `foundation`, `architecture` and `writing` … and repeats none of their content." Done when it validates, is registered and answers three reads | **If adopted**, added acceptance evidence: <br>(1) the resolved obligations of every reused artifact are reviewed against intended meaning, so over-reach is visible; <br>(2) any local restatement is classified as legitimately local or as a recorded composition limitation (L1/L5), never silently; <br>(3) the transitive closure is reviewed (cascade-as-`selected`, unmet `requires`). <br>**Sequencing:** making M4 wait for P1 would change its dependency in the plan, which has M4 wait only for the Architect's content (plan decision A2); that is the plan owner's decision | C1 shows "repeats none of their content" is **not currently achievable faithfully**. Bundled artifacts force either over-reach or restatement (L1), and external references force restatement (L5). Without these criteria M4 could pass while binding unagreed obligations or growing a local guidance library. **The C1 specimen is not the M4 pack** |
| **M2** | Five reads, including "why an artifact applies" | If adopted, its acceptance record could note that "why" cannot show reuse caveats (L3) | So that M2 is not mistaken for full inspection (N6) |
| **M5** | Usage review; known candidates listed | If adopted, P6, P7, P9, P10, P11, P12 and P8(a) could be added to its known candidates, with this evidence, and ruled from use | Keeps capability decisions evidence-driven; nothing built early |
| **M3** | Paired release | If adopted, a contract-version check (P4) would be an added acceptance item | D2 |
| **M6** | First automated integration | Note that shipped step prompts are CLI-bound (P14) when the plan's decision A1 (D-14) is taken | Affects any non-Core consumer |
| **M1** | Personal start | Quickstart notes (D4) | — |

**Sequencing:** running P1 and P2 before M4 would change the plan's M4 dependency and needs the plan owner's decision. The critical path (M1 → M2; M3) would be unchanged.

---

## 5. Architect decisions

The undertaking intent changes AD-1, AD-2 and AD-5 from the earlier mapping. AD-5 is withdrawn: a missing counterpart is not, by itself, a content gap.

| # | Decision (operational terms) | Recommendation | Consequence | Effort |
|---|---|---|---|---|
| **AD-1** | **How should faithful selective adoption be achieved** (L1)? <br>(a) Charter gains provision-level selection or narrowing `refines` (**capability**); <br>(b) the offering is re-represented as finer-grained artifacts (**representation**); <br>(c) accept whole-artifact reuse and its over-reach | **Try (b) first, on the evidenced bundles only, through Open Packs' normal process. Keep (a) as an M5 candidate** if (b) proves insufficient. Reject (c): it binds obligations nobody agreed | (b) keeps the model small and improves every consumer. (a) is more general but expands the model. (c) undermines semantic fidelity | (b) S–M per bundle; (a) M–L |
| **AD-2** | **Fidelity standard:** the resolved composition must preserve intended meaning, applicability and obligations, **not literal text**. Is any unratified obligation acceptable if explicitly reviewed? | **Recommended:** adopt the standard set by the requester's clarification of 2026-12-06 (see the [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/)), with "explicitly reviewed and recorded" as the only route for extra obligations | Defines M4's added acceptance evidence | — |
| **AD-3** | **External authoritative homes (L5):** pursue a reference carrier as a Charter capability (P6)? | **Yes, as the first M5 capability candidate.** It removes the largest source of forced duplication | Undertakings point at their own governance instead of copying it | M |
| **AD-4** | **Authoring resources vs normative governance (N9):** how non-binding resources are represented and served (reconciliation options A–E) | **Keep them as pack templates and assets, never directives.** Decide on serving top-level templates (P12) after M5 shows a consumer needs them | Prevents useful resources from becoming binding by accident | — |
| **AD-6** | Persona metadata fields (#363 G4) | Do not adopt `responsibilities`, consistent with the ratification | — | — |
| **Plan decisions A1, A2** | Charter plan decisions (A1 is D-14) | Plan decision A2: **do not** start from the C1 specimen. Compose the undertaking pack from selections, declines, references and genuinely local guidance only, under AD-1/AD-2 | — | — |

**Provisional, from the requester's disposition of 2026-12-06:** proposed state, adoption and ratification stay in Wayfinder's records (N7). ADR-0084 and ADR-0085 stand, and P13 remains a justified gap.

**Operator decisions** (Charter and Open Packs): P1–P3 Ops; the #364 ruling; adding the M5 candidates; P14 and P15 within Open Packs' process after AD-1.

---

## 6. What the corrected findings say about the intended outcome

**Today** [INF from OBS]: an independently motivated undertaking *can* consume shared guidance without Core, and *can* select, decline and replace whole artifacts. But to stay faithful it must either:

- restate guidance locally, for every bundled artifact (L1) and every external reference (L5); or
- accept obligations it never agreed.

That is the duplicate-library pattern the undertaking wants to avoid.

**The smallest path to the intended outcome** [INF]:

- Finer-grained offering representation where evidence shows bundling (AD-1 b).
- One capability for external authoritative references (AD-3).
- Inspection markers that show what actually binds (P10).
- Then let M5 usage decide the rest (P7, P9, P11, P12, provision-level selection).

Content authoring for its own sake is not on that path.

## Uncertainties

- `overrides` behavior on `main` (resolved by P1's targeted check).
- The reusable-knowledge candidates (§2.4) rest on one consumer. Their generality is an inference.
- The row-level classification above is a reclassification of the single C1 matrix plus its independent review, made without a fresh composition run.
