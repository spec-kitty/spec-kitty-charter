---
title: "First Light A3: the creeds-and-values design"
description: What the creed, value, impacts and tension design intends, what the service implements and the packs ship, and how far it serves the consumer needs.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0028-impacts-is-a-value-list-and-tension-is-a-relationship
  - architecture/logical-model
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the current behavior at 80f820fa, the evidence behind each finding and which findings need a decision.
  - profile: governance-lead
    guidance_text: Read the summary and the decision requests; the evidence labels say what is observed and what is only intended or hypothesized.
---

# First Light A3: the creeds-and-values design

**Status: investigation note, not a decision.** Part of the [First Light reconnaissance](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/).
Scope, baseline and evidence labels: [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Consolidated reading:
[synthesis](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/).

<!-- cspell:ignore REPR CHAL MISUND UNREC -- classification and row codes used only on these pages -->

**Baseline:** spec-kitty-charter `80f820fa`, spec-kitty-open-packs `88c38e6b`, wayfinder `16bd52ea`.
Core (`spec-kitty` `d7daaf3f`) is cited only as HISTORICAL-EVIDENCE.
The executed evidence comes from a charter `main` build at `80f820fa` (jar sha256 `42c11744…`), run as the investigator's own
instances on ports 18631 and 18632 with scratch configuration. Both instances were stopped after use.
The commands and raw answers are in `fl3/A3-evidence/`.

**Tags.** HISTORICAL-EVIDENCE (core) · CURRENT-IMPLEMENTATION · INTENDED-ARCHITECTURE · HYPOTHESIS ·
PROPOSED-CHANGE. Citations take the form `repo:path:line@sha`. `charter` means spec-kitty-charter@80f820fa,
`packs` means spec-kitty-open-packs@88c38e6b and `wf` means wayfinder@16bd52ea.

## Verdict

1. **The design is two layers, and only one of them is built.**
   - **The tension layer is built.** It covers the `tension` and `reconciles_tension` relations, the three reads,
     and the `unreconciled_tension` findings. It is implemented, tested and served, and the investigator executed it.
   - **The values layer is not built.** It covers the value set, the per-artifact `impacts` list, the project
     creed and profile ethos. These are concepts with rulings and no representation. Every artifact schema is
     closed (`additionalProperties: false`). An `impacts` list on a directive refuses the pack with
     `artifact_schema_error: unknown key 'impacts'` (executed).
2. **No content uses the values layer.** At 88c38e6b, 0 of 729 artifacts carry a value, impacts or creed field.
   AMMERSE ships only as an analysis *technique* (a tactic), not as data. Six tension edges exist, all in
   `foundation`.
3. **The design states its purpose as explanation, not selection.** "Values make trade-offs visible; never
   auto-decide" (ADR-0014 D-3 and the conceptual model).
   - Measured against Wayfinder's needs, values could at most **explain** a selection, and only once both the
     per-artifact impacts and a creed exist.
   - Values cannot drive selection, applicability or proportionality (N5), and the design does not claim they
     can.
   - The numeric layer (matrix, ranking, bias lists) is over-reach for N1 to N9, and it is already gated as
     research.
4. **Tension fits N6, but is the wrong tool for Wayfinder's DIRECTIVE_032 case.** A tension presupposes two
   co-valid, co-active rules. Wayfinder does not want both "confirm before proceeding" and "state your reading
   and carry on". It wants the alternative. That is a decline with a reason (N3), a variant chosen by
   applicability (N5) or a local override (N2), not a tension.
5. **The open decision with the most consequence is about scope.** Is creed or value elicitation part of
   governance composition, or a separate, optional, later layer?
   - The evidence favors a separate layer: the real interview elicited practices, not values.
   - Wayfinder's roadmap keeps "Creeds and values as data" off its roadmap.

---

## 1. The design (INTENDED-ARCHITECTURE)

### 1.1 Concepts

| Concept | Meaning, as designed | Source |
|---|---|---|
| **Value (charter)** | One of a defined set of qualities a rule can cost or gain on. A base set ships (AMMERSE by default). Packs may extend it in a "half-open" way. | `charter:docs/context/conceptual-model.md:340-342`; `charter:docs/glossary/charter/README.md:1026` |
| **Value impact (`impacts`)** | A per-artifact list of `{value, strength, rationale}` entries. A strength is never shown without its rationale, and the rationale wins when they disagree. | ADR-0028 d1 `charter:docs/adr/0028-…md:75-76`; glossary `:1036` |
| **Project creed** | "The project's own voice: prose that tells agents the intent, plus value weights with rationales for heuristics". It is registered with the active charter. | `charter:docs/context/conceptual-model.md:347-349`; `charter:docs/glossary/governance/README.md:74` |
| **Profile ethos** | A profile's self-story in prose, "not a list of weights". It feeds the computed opening statement. | `charter:docs/context/conceptual-model.md:326-333`; governance glossary `:84` |
| **Tension** | An authored, bidirectional relationship between two co-valid guidance artifacts that pull against each other. It is never derived from value impacts. It has its own pair class, so it can sit beside one structural relationship. | ADR-0028 d2-d3 `:77-83`; ADR-0045 d1 `charter:docs/adr/0045-…md:72-104` |
| **`reconciles_tension`** | A directional relation from an artifact to one side of a tension. A tension is reconciled only when an artifact in force reaches both sides. | ADR-0045 d8 `:177-179` |
| **Paradigm** | A school of practice with a worldview, stating its `principles`. It is "adopted". It is "not an exclusion rule": "trade-offs between paradigms are expressed through values and tension". In D-1 it is a bias-bearing kind. | `charter:docs/context/conceptual-model.md:180-187`; ADR-0014 D-1 `:70-73` |

### 1.2 The rulings D-1 to D-5 and what later records changed

All of the following are in ADR-0014 (`charter:docs/adr/0014-…md:68-99`) unless the table says otherwise.

| Ruling | Content | Later status |
|---|---|---|
| **D-1 Value-bearing kinds** | `toolguide` carries no values. `agent_profile`, `paradigm` and the creed carry a *bias*. The profile's free-text creed description ships with the bias work. The numeric bias list (about 126 cells) is held until the I8 probe returns go. | Unchanged. In core's design, the *impact* side is directive, tactic, styleguide and procedure (HISTORICAL, `spec-kitty:docs/plans/doctrine/foundational-values-and-creed.md:356-391@d7daaf3f`). |
| **D-2 Relation** | A signed `IMPACTS` edge replaces `in_tension_with`, and tension means `impacts < 0`. | **Reversed in part** by ADR-0028: `impacts` is a per-artifact list, and `tension` is an authored relationship. The `impacts` relation and the edge strength are **retired** (ADR-0077 d6, `charter:docs/adr/0077-…md:215-217`). |
| **D-3 Arithmetic** | The creed feeds arithmetic, but stays research-grade until something produces deltas. Production reads the creed as **prose with rationales**. I8 needs a pass/stop rule first. | Unchanged. It is gated by experiment #2538/#152, and #152 is in Backlog (`charter:docs/plans/triage-2026-11-02.md:337`). |
| **D-4 Interview** | A plain budget form: N values, 100 points, a rationale per value, and provenance per weight (`operator`, `model-suggested-operator-confirmed`, `default`). Optional per-value prompts. "No authored question bank". | Unchanged. Wayfinder questions it (CQ-2, CQ-3). |
| **D-5 Rationale** | A rationale is required, as a validation error, for weights, value descriptions and deltas. The reference corpus is exempt. | Unchanged. The risk of filler is named (`:121`). |
| d6 Epic split | #77 holds the vocabulary and #16 the value layer. | #77 is closed. #16 is re-scoped (`charter:docs/plans/triage-2026-11-12-rescopes-applied.md:37`). |
| d7 API timing | Creed data arrives after the cutover, as an additive contract set. | No creed contract set exists. |

**The purposes, as stated.**

- *Explanation and conflict surfacing:* "makes the trade explicit and the deviation visible, and demands a
  rationale. Numbers are conversation prompts, not verdicts" (HISTORICAL, core design
  `foundational-values-and-creed.md:88-90`).
- *Arbitration by the agent:* core's problem statement says the system "delegates its value arbitration by
  omission" (`:74-76`). The values layer would give the agent the operator's priorities when co-valid rules
  conflict.
- *Elicitation:* D-4 elicits the creed only.
- *Not selection:* nothing in ADR-0014, ADR-0028 or the conceptual model makes values select, require or
  exclude guidance.

The core design also specified a **prose layer that "ships first, gates on nothing"** (HISTORICAL, `:461-476`):

- a `costs:` sentence on each artifact;
- an operator-authored statement of what the project deprioritizes;
- a sign and rationale polarity lint.

Charter tracks this as #18, "keep, still unbuilt" (`charter:docs/plans/triage-2026-11-02.md:249`).

---

## 2. What is implemented and what content exists

### 2.1 Contract and service (CURRENT-IMPLEMENTATION)

| Element | State at charter@80f820fa | Evidence |
|---|---|---|
| Value-set kind | **Absent.** It is not among the 27 pack schemas. #20: "Value-set kind not built". | `charter:contracts/packs/schemas/` (listing); `triage-2026-11-02.md:251` |
| `impacts` per-artifact list | **Absent and refused.** The directive, tactic, paradigm, agent-profile and other schemas have `additionalProperties: false` and no `impacts` property. Executed: `artifact_schema_error … unknown key 'impacts'`, exit 1. | `charter:contracts/packs/schemas/directive.schema.json` (props: enforcement, explicit_allowances, id, integrity_rules, intent, schema_version, scope, title, validation_criteria); `A3-evidence/neg-impacts-pack-doctor.txt:40-43` |
| `impacts` relation or edge strength | **Retired.** An `impacts` edge is an unknown relation. | `charter:contracts/charter/schemas/Relation.yaml:4`; ADR-0077 d6 |
| Creed on the charter or activation | **Absent.** `charter.schema.json` has no creed member, and no creed operation exists. #22: "Creed section still unbuilt". | `charter:contracts/packs/schemas/charter.schema.json` (top-level props); `triage-2026-11-02.md:253` |
| Profile ethos | **Absent.** `agent-profile.schema.json` has no `ethos` property. | same schema listing |
| Paradigm values | Only free-text `principles[{name, description}]`. | `paradigm.schema.json` |
| Interview | "the service has no interview model". | `charter:docs/guides/enforce-org-presets.md:137` |
| **`tension` relation** | **Implemented.** `RelationType.TENSION` is bidirectional, G↔G, and carries `when` and `reason`. It has its own pair class. Pack consistency is enforced at load: a duplicate, a reversed tension or a self-tension refuses the pack. | `charter:service/kernel/src/main/java/…/RelationType.java`, `Relationship.java`; `service/packs/…/TensionsInForce.java`, `RelationshipMerge.java`; load fixtures `shard-tension-*` |
| **Tension reads** | **Implemented.** `getEffectiveGraph` returns tension edges with `reconciledBy`. `getEffectiveActionContext.tensions` returns tensions between artifacts in force. `getActivationTensions` returns the tensions and `unreconciled_tension` findings, each with resolutions `[reconcile, deactivate_one_side]` and `exclude-*` links. | `charter:contracts/charter/paths/activations_activationId_tensions.yaml`; `schemas/TensionFinding.yaml:1-50`; `ContextTension.yaml`; `service/activations/…/TensionReadService.java` |
| Tension scenarios | `contracts/charter/scenarios/tensions.feature`, five cases, over the example pack `tensions`. | `charter:contracts/charter/scenarios/tensions.feature:1-60` |

**Executed results** (see `A3-evidence/COMMANDS.txt`):

- **Run 1, the charter example `tensions` pack.**
  - `GET /activations/a3/tensions` answered three tensions.
  - The REC pair is reconciled by `tactic:reconcile-rec` and carries `when` and `reason`.
  - The REQ pair has a tension beside a `requires`. It is unreconciled.
  - The UNREC pair has a reconciler on one side only, which reconciles nothing.
  - So there were two findings. Each had resolutions `[reconcile, deactivate_one_side]` and the four links
    (`run1-tensions.json`).
  - The `implement` action context returns the same three tensions (`run1-context.json`).
  - The effective artifact read has no member that holds values (`run1-artifact-rec-a.json`).
- **Run 2, real open-packs content.**
  - With an activation that selects the change-scope and test-deletion artifacts, all **6** open-packs tensions
    are in force, with 6 findings (`run2-tensions.json`).
  - Adding `RECONCILE_CHANGE_SCOPE_TENSIONS` and `change-scope-tension-resolution` reconciles 4 of them.
  - Two stay unreconciled (`run2-tensions-op2.json`):
    - `failing-test-triage` ↔ `read-intent-before-high-risk-operation`;
    - `keep-change-local` ↔ `tech-debt-point-cut-triage`.
  - In the effective graph, **0 non-tension edges keep a `reason`**, while tension edges do
    (`run2-graph-op2.json`). This confirms gap L3 of the delivery mapping, and shows that tension is the one
    exception to it.
  - `DIRECTIVE_032` was in force and appears in **no** tension.

### 2.2 Content (CURRENT-IMPLEMENTATION, packs@88c38e6b)

| Item | Count | Evidence |
|---|---|---|
| Artifact files | 729 | find over `packs/` (A3-evidence) |
| Files with `impacts`, `values`, `creed`, `ethos`, `value_impact`, `value_bias` or `value_set` keys | **0** | grep (A3-evidence). This reproduces the reconnaissance figure of 0% ([Consumer evidence: details](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details/), section 7). |
| `tension` edges | **6**, all in foundation | `packs:packs/foundation/directive.graph.yaml:137,167`; `packs:packs/foundation/procedure.graph.yaml:` the four tension edges in the 160-190 block |
| `reconciles_tension` edges | 6 | `directive.graph.yaml:534,537,560`; `procedure.graph.yaml:131,135,139` |
| `in_tension_with` | only as a glossary term name | `packs:packs/foundation/glossaries/spec-kitty-core.glossary.yaml:830` |
| AMMERSE | Present as a *method*: the tactic `ammerse-impact-analysis`, which scores −1..+1 with a rationale and offers first-order and second-order matrix steps. | `packs:packs/architecture/tactics/analysis/ammerse-impact-analysis.tactic.yaml:3-31` |
| Creed questions in the shipped charter interview prompt | **0** mentions of value or creed | `packs:packs/foundation/missions/software-dev/steps/charter.prompt.md` (grep count 0) |

Notes on the content:

- The six tensions form two topical clusters: the scope of a change, and deleting tests. Their `reason` texts
  are high quality: each names both sides and says how the conflict is resolved. This is the best
  "explain the trade-off" content in the offering, and it carries no value vocabulary at all.
- The AMMERSE tactic's step for the second-order matrix (`:28`) conflicts with the core design's finding that
  the published second-order matrix is "independently authored judgement" and is "not adopted" (HISTORICAL,
  `foundational-values-and-creed.md:286-299`). It is a KNOW issue of low importance, worth one sentence in the
  tactic.

---

## 3. Adequacy

### 3.1 Against the consumer needs N1 to N9 ([Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/), section 1)

| Need | What the values layer could give (designed) | What tension gives (implemented) | Assessment |
|---|---|---|---|
| N1 select without over-reach | Nothing. Values neither select nor exclude. | A finding can prompt `deactivate_one_side`. | Not a values problem. Avoid over-reach. |
| N2 adapt locally | Nothing. | Nothing. | Not a values problem. |
| **N3 decline with a reason** | A creed rationale *could* explain why, but only at project level, not per artifact. | `deactivate_one_side` is a link to the exclusion write, which carries **no reason**. **There is no "acknowledged, keep both" resolution.** A project that knowingly keeps both sides keeps a permanent finding. | **Gap (CAP).** The tension read is the natural place to record "accepted with reason" or "declined with reason". This ties to P7 (decline reason). |
| N4 refer to an external authoritative home | A creed restated in Charter would duplicate Wayfinder's own principles and ways-of-working, against "one authoritative home". | — | **Risk.** For Wayfinder, a creed would mostly be a pointer to `wf:docs/context/principles.md` (HYPOTHESIS). |
| **N5 applicability and proportionality** | None. Weights are project-wide. They do not express "when" or "how much, by stakes". | The tension `when` is prose (TensionCondition), as `suggests.when` is. | **Out of scope for values (design-need gap, but not values' job).** Building N5 on values would be over-reach. N5 needs structured applicability (P11). |
| **N6 inspect before adoption** | Per-artifact `impacts` with rationale would let a reader see what a candidate costs. The deferred prose `costs:` sentence would do that at lower cost. | **Good.** The tensions in force, the reconcilers and the unreconciled findings are inspectable through three reads. A scratch activation is enough to inspect a candidate without consuming it (run 2 did exactly that). | **Partly met.** The best-fitting part of the design. The remaining gap: the reasons on non-tension edges are dropped (L3), and no cost or value data exists. |
| N7 keep composing, approving, activating and consuming apart | — | — | Neutral. |
| N8 consume without Core | — | Tensions are served over the contract. | Met for tension. |
| N9 authoring resources | — | — | Neutral. |

### 3.2 Against Wayfinder's ratified practices and composition proposal

- **Could values or creed explain or justify selections?**
  - **In principle, yes.** That is exactly the explanatory role the design gives them, and it matches
    Wayfinder's CG-8, "recommendations explain; they do not score" (`wf:docs/plans/charter-composition/candidate-guarantees.md:40`).
  - **In practice, not now.** It would need impacts with rationales on artifacts (0%) and a creed (no carrier).
  - Wayfinder already writes its reasons as prose in its ratified page (for example
    `wf:docs/operations/ways-of-working.md:209-212`).
  - Today the only structured "why it costs" carrier that is actually served is the tension `reason`.
    `wf:docs/plans/charter-composition/discovery-and-elicitation.md:52-53,252-255` reaches the same conclusion.
- **Could tensions surface DIRECTIVE_032 against Wayfinder's carry-on stance?**
  - DIRECTIVE_032 requires that the agent "wait for explicit confirmation" and "may not proceed to
    implementation while unresolved ambiguities exist" (`packs:packs/foundation/directives/032-conceptual-alignment.directive.yaml:10-12`).
  - Wayfinder ratified "state your reading … and carry on. Ask before acting only when a misreading would be
    costly" (`wf:docs/operations/ways-of-working.md:209-212`).
  - **Nothing represents this today:** run 2 shows DIRECTIVE_032 in no tension.
  - A tension *could* be authored. ADR-0045 d1 lets any pack declare a tension, even between two artifacts it
    holds neither of (`charter:docs/adr/0045-…md:83-86`).
  - But the schema defines tension as "two co-valid, co-activatable rules … neither is deprecated by the other"
    (`charter:contracts/packs/schemas/graph-shard.schema.json:434`, description).
  - Wayfinder wants **one or the other**. Activating both and living with a finding misrepresents that.
  - **The faithful representations are not tensions:**
    1. decline DIRECTIVE_032 with a reason (N3, P7);
    2. a variant chosen by applicability: confirm when it is costly or owned by another component, otherwise
       state the reading and proceed (N5, P11, matching mapping-v2 `:99`);
    3. a local `overrides` (N2).
  - Values could add the *explanation*, roughly "032 favors correctness, carry-on favors flow, under a
    proportionate risk test" (HYPOTHESIS). Only a person can author that, and only as prose.
- **An offering-level use of tension that is legitimate (PROPOSED-CHANGE, for Open Packs, not for
  Wayfinder).**
  - If Open Packs shipped a second, equally valid term-alignment policy, a tension between it and
    DIRECTIVE_032, with a `reason`, would correctly signal "pick one" to any project that activates both.
  - The finding's `deactivate_one_side` would then be a meaningful choice.
  - This is the correct use of tension: rival policies in the shared offering.
- **Could values support preference elicitation?**
  - **Partly. D-4's provenance per weight** (operator / model-suggested-operator-confirmed / default) is the one
    existing seed of Wayfinder's CG-1, "human-expressed vs inferred" (`wf:docs/plans/charter-composition/discovery-and-elicitation.md:96-108`;
    `reconciliation.md:75`).
  - **But the trial evidence goes against values-first elicitation.**
    - The real interview elicited practices, not values. In it, 11 of 15 answers carried free-text refinements
      ([Consumer evidence: details](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details/), section 7).
    - In the trial, an absent human led to synthesized answers (P-1 to P-3,
      `wf:docs/research/wayfinder-charter-proposal-trial.md:229-238`).
    - A 100-point budget invites the same synthesis, and its numbers invite being read as a ranking (CQ-3).
- **Paradigms.**
  - The design gives paradigms the job of "trade-offs … through values and tension" (`charter:docs/context/conceptual-model.md:186-187`).
  - None of the 12 shipped paradigms is in a tension, and none has a value field. Their `principles` are the
    only value-like prose.
  - For Wayfinder's partial DDD adoption (mapping L1), paradigms neither help nor hurt here.

### 3.3 Where the design fits and where it over-reaches

| Part | Fit |
|---|---|
| Authored tension + reconciler + findings with options, never refusing | **Fits.** It serves N6 and CG-8's conflict half. It is implemented. |
| Rationale as primary over the number; "never auto-decide" | **Fits.** It matches Wayfinder's principle (CQ-3 ownership: "values never decide" is Wayfinder's to keep). |
| Prose layer (`costs:` sentence, deprioritization statement) | **Fits N6 at low cost.** It is unbuilt. It is the most useful next step if any values work proceeds. |
| Per-artifact `impacts {value, strength, rationale}` | **Fits as explanation, if the rationale is primary.** The strength adds little for N1 to N9. Its representation is undecided (`charter:docs/architecture/logical-model.md:433-434,691-693`). |
| Creed with a 100-point budget | **Uncertain.** The provenance is valuable. The budget is a ranking hazard (CQ-3). Its stated consumer is "agents' heuristics", which none of N1 to N9 needs. |
| Bias lists, interaction matrix, ripple and ranking (I8/I10) | **Over-reach** for governance composition. It is correctly gated as research. |
| Values as a selection or applicability driver | **Not claimed by the design.** It must not be grafted on to answer N5. |

---

## 4. Gaps

Classification: **CAP** = a capability missing in the service; **REPR** = a representation (schema or shape) is
missing or wrong; **KNOW** = the content or knowledge is missing; **DOC** = documentation is wrong or drifts.

### 4.1 Gaps between design and implementation

| # | Gap | Class | Decision needed? |
|---|---|---|---|
| I-1 | There is no field or kind for a value set, `impacts`, the creed or ethos. The closed schemas refuse authoring today (executed). | REPR + CAP | **Yes.** The representation is "candidate, undecided" (logical-model `:433-434`, `:693`). Decide whether the prose `costs:` sentence comes first. |
| I-2 | The prose layer is unbuilt, although "gates on nothing" (#18). | REPR | No; it is ruled already. It is scheduling. |
| I-3 | No creed contract set or creed operation exists (ADR-0014 d7). | CAP | Only if the scope decision D-A below says yes. |
| I-4 | A tension finding offers no resolution of "acknowledge with reason", and `deactivate_one_side` carries no reason. | CAP | **Yes.** Is an acknowledged tension a state? Tie it to the decline-reason capability (P7). |
| I-5 | Non-tension edge reasons are dropped from the effective graph. Only tension keeps `reason`, through a `oneOf` (ADR-0045 d9 `:186-189`). | CAP | Already candidate P9. The tension precedent shows it can be done. |

### 4.2 Gaps between design and content

| # | Gap | Class | Decision needed? |
|---|---|---|---|
| C-1 | 0% value data. AMMERSE exists only as a scoring technique. | KNOW (it is blocked by I-1 anyway) | No. Do not author anything until I-1 is decided. |
| C-2 | Six tensions, two of them unreconciled by design. The tension against DIRECTIVE_032 is absent, and no paradigm is in a tension. | KNOW | Open Packs' call. A rival-policy tension needs a rival artifact first. |
| C-3 | The AMMERSE tactic offers the second-order matrix, which core's design rejects. | KNOW (minor) | No. Add a sentence. |

### 4.3 Gaps between design and need

| # | Gap | Class | Decision needed? |
|---|---|---|---|
| N-1 | Values do not address N5. Tension `when` is prose. | (not a values gap) CAP/REPR under P11 | No change to values. Keep N5 on structured applicability. |
| N-2 | DIRECTIVE_032 against carry-on cannot be represented faithfully by tension. It needs a decline reason, a variant or an override. | CAP (P7, P11) | Covered by AD-1 and P7/P11. Record that **tension is not the answer**. |
| N-3 | Elicitation: D-4's "no question bank" conflicts with Wayfinder's interview fragments (CQ-2), and the budget conflicts with "no ranking" (CQ-3). | — | **Yes (D-A, D-B below).** |
| N-4 | A creed in Charter duplicates a project's own authoritative principles (N4). | REPR | Covered by D-A, and by P6 (external reference). |

### 4.4 Documentation drift (DOC)

| # | Drift | Where |
|---|---|---|
| D-1 | The logical model says "core today carries a signed `impacts` strength on an edge". The divergence register says core has neither. | `charter:docs/architecture/logical-model.md:119-121` against `charter:docs/conformance/divergence-register.md:337-339` |
| D-2 | ADR-0014's Status says D-6 "stays open". Core's design says it closed on 2026-07-26. d7's text still speaks of the contract "carrying `impacts`". | `charter:docs/adr/0014-…md:34,94-99` against `spec-kitty:docs/plans/doctrine/foundational-values-and-creed.md:596-599@d7daaf3f` |
| D-3 | ADR-0028's status text calls ADR-0045 "(2026-10-31, proposed)". It is accepted. | `charter:docs/adr/0028-…md:49-52` |
| D-4 | The conceptual model says values "are part of the model now", and packs "may extend" the set. No mechanism exists. | `charter:docs/context/conceptual-model.md:336-342` |
| D-5 | The schema's description of tension ("co-valid, co-activatable") is the operative definition, but the glossary entry does not say "co-activatable". | `graph-shard.schema.json:434` against glossary `:960` |

### 4.5 Decisions to put to the operator or Architect

- **D-A (scope).** Is creed and value elicitation a **separate, optional layer**, not part of governance
  composition? Wayfinder CQ-6 asks this (`wf:docs/plans/charter-composition/questions-and-approaches.md:34`).
  - Recommendation (HYPOTHESIS): **yes.**
    - The real interview elicited practices.
    - Values cannot select.
    - Wayfinder's roadmap leaves "Creeds and values as data" out (`wf:docs/plans/roadmap.md:186-193`).
    - D-3 already makes production prose-only.
- **D-B (instrument).** Does D-4's "no authored question bank" cover the creed only? If it does, the
  pack-contributed composition fragments (CQ-2) are left open. If the budget form stays, should a ranking
  reading of the weights be explicitly disallowed (CQ-3)?
- **D-C (finding lifecycle).** Should a tension finding be resolvable by an acknowledgement with a reason, so
  that it stops showing? Or should keeping both sides always show the finding?
- **D-D (first representation).** If values work resumes, should the prose `costs:` field (and the
  deprioritization statement) ship before any `impacts {strength}` field?

---

## 5. Diagram: designed against implemented

```mermaid
flowchart LR
  subgraph Designed["Designed (ADR-0014, ADR-0028, ADR-0045, conceptual model)"]
    VS["Value set<br/>(AMMERSE default, extensible)"]
    A1["Artifact<br/>directive, tactic, styleguide, procedure"]
    IMP["impacts list<br/>{value, strength, rationale}"]
    CR["Project creed<br/>prose + weights + rationale + provenance<br/>(D-4 budget interview)"]
    PR["Profile ethos (prose)<br/>bias list held on I8"]
    PD["Paradigm (bias)"]
    T["tension<br/>(authored, G↔G, when, reason)"]
    RT["reconciles_tension"]
    NUM["Matrix, ripple, ranking<br/>(research-grade, I8/I10)"]
    A1 --> IMP --> VS
    CR --> VS
    PR -.-> VS
    PD -.-> VS
    A1 <-->|tension| T
    RT -->|both sides| T
    CR -.-> NUM
    IMP -.-> NUM
  end
  subgraph Implemented["Implemented and served (charter 80f820fa, packs 88c38e6b)"]
    T2["tension relation<br/>6 edges in open-packs"]
    RT2["reconciles_tension<br/>6 edges"]
    R1["getEffectiveGraph<br/>tension edge + reconciledBy + reason"]
    R2["action context .tensions"]
    R3["getActivationTensions<br/>findings: reconcile / deactivate_one_side"]
    X["Closed artifact schemas<br/>'impacts' refused (artifact_schema_error)"]
    Z["No value set, creed, ethos, bias:<br/>0 of 729 artifacts"]
    T2 --> R1
    T2 --> R2
    T2 --> R3
    RT2 --> R3
  end
  T == built ==> T2
  RT == built ==> RT2
  IMP -. not built .-> X
  VS -. not built .-> Z
  CR -. not built .-> Z
  PR -. not built .-> Z
```

---

## Evidence appendix

- `fl3/A3-evidence/COMMANDS.txt`: every executed call, its status and the static counts.
- `fl3/A3-evidence/run1-*.json`: the example `tensions` pack: activation, tensions, context and artifact read.
- `fl3/A3-evidence/run2-*.json`: open-packs content: two activations, tensions before and after the
  reconcilers, and the effective graph.
- `fl3/A3-evidence/neg-impacts-pack-doctor.txt`: an `impacts` list on a directive is refused by the pack-doctor
  validator.
- Limits:
  - the investigator did not probe a project-pack tension against DIRECTIVE_032. ADR-0045 d1 and the registration scenario
    (`tensions.feature`, case 4) cover that path. The investigator did not author content.
  - Issue states (#16, #18, #20, #22, #152) are taken from the triage documents, not from the live tracker.
