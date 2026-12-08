---
title: "First Light A2: graph walkers and relationship interpretation"
description: Every relation kind and graph walker in the charter service at 80f820fa, a relation-by-operation interpretation matrix, and twelve tagged divergences.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - adr/0025-relationships-first-class-and-lazy-repository-walk
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - architecture/logical-model
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the current behavior at 80f820fa, the evidence behind each finding and which findings need a decision.
  - profile: governance-lead
    guidance_text: Read the summary and the decision requests; the evidence labels say what is observed and what is only intended or hypothesized.
---

# First Light A2: graph walkers and relationship interpretation

**Status: investigation note, not a decision.** Part of the [First Light reconnaissance](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/).
Scope, baseline and evidence labels: [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Consolidated reading:
[synthesis](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/).

This is an assessment only. Nothing was changed in any repository. Every refactoring idea below is tagged
HYPOTHESIS or PROPOSED-CHANGE and was not committed.

## 0. Baseline, method and tags

- **Pins.** spec-kitty-charter `80f820fa`, spec-kitty-open-packs `88c38e6b` and wayfinder `16bd52ea`. Every source
  reference below is `path:line@80f820fa`. Service paths are relative to `service/` and abbreviate the Java package
  prefix `src/main/java/ai/speckitty/charter/` to `…/`.
- **Service instance.** The main build is jar `deployable-0.1.0-SNAPSHOT.jar` (sha256 `42c11744…`, built from
  `80f820fa`). The investigator ran a separate instance on `127.0.0.1:18947`, with its own config root, token and staging directory
  in a scratch directory that is not retained. For one comparison the investigator ran the rc.3 native binary on `127.0.0.1:18948`. The investigator stopped both
  afterwards.
- **Packs.** Open Packs `built-in` 5.8.0 and its closure, plus the investigator's own probe org pack **`fl3a2`** and three
  pack-doctor variants (`v1`, `v2`, `v3`). None of these probe packs is Open Packs content. Sources, scripts and raw
  output are reproduced in [A2 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a2-evidence/); see the appendix.
- **Prior work.** The investigator re-checked prior findings before using them: the semantics questions Q1–Q6 and the independent review (sections 4 and 3 of [Consumer evidence: details](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details/)) and
  the v2 delivery mapping (L1–L9). Where the investigator's runs confirm them, the text says so.

Tags used throughout:

- **CURRENT-IMPLEMENTATION**: read in source at the pin, or executed against the investigator's instance (marked *OBS*).
- **INTENDED-ARCHITECTURE**: an accepted ADR or an architecture page.
- **HISTORICAL-EVIDENCE**: earlier First Light runs, rc.3, and core's `src/charter` cited as history only.
- **HYPOTHESIS**: an inference not verified by execution.
- **PROPOSED-CHANGE**: an idea, not committed.

---

## 1. Relation kinds and their documented meaning

The service has one closed catalog of relations, `RelationType`
(`kernel/…/kernel/domain/RelationType.java:21-57@80f820fa`), with 14 constants. The endpoint table (ADR-0077 d5,
`kernel/…/EndpointTable.java`) restricts each relation's source and target kinds. `delegates_to`, `replaces` and
`impacts` are **retired**:

- a delegation is a substep's data (ADR-0064 d11);
- `replaces` is written as `overrides`;
- `impacts` is an unknown relation (ADR-0077 d6), and value impacts are a per-value list on an artifact (ADR-0028).

| Relation | Documented meaning (INTENDED-ARCHITECTURE) | Endpoints (logical model) | Uses in Open Packs 88c38e6b |
|---|---|---|---|
| `requires` | Hard dependency. "Cascade activation follows it." (`RelationType.java:22`; logical-model.md l.401) | G, agent_profile or skill → G, asset or template; asset → asset; **mission_type → action (the step link)** | 506 |
| `suggests` | Soft recommendation. "Cascade activation also follows it." (l.402) | G, agent_profile or skill → G, asset, template or agent_profile | 639 |
| `applies` | "An action applies a directive or tactic." (l.403) | action → directive or tactic | **0** |
| `scope` | "The target is in force within the source's scope." (l.404) | mission_type or action → G or agent_profile | 329 |
| `vocabulary` | Links to the glossary that supplies a node's terms (l.405; ADR-0049) | any graph kind → glossary | 1 |
| `instantiates` | "A node instantiates a template." (l.406) | action → template | 11 |
| `refines` | "**Narrows or sharpens the target without replacing it.**" (`RelationType.java:34`; l.407) | G → G | 25 |
| `specializes_from` | "Static lineage between profiles. Never used for runtime handoff." (l.408) | agent_profile → agent_profile | 7 |
| `enhances` | "Field-merge into a target … keeps the step sequence and step inputs and outputs." (l.409; ADR-0066 for step prompt fragments) | step_enhancement → action; X → X | 5 |
| `overrides` | "Full replacement of a target artifact of the same kind." (l.410; ADR-0059 D3) | X → X, X activatable, not step_enhancement | **0** |
| `tension` | "Two rules pull against each other." Bidirectional, in its own pair class beside one structural relationship (l.412; ADR-0028, ADR-0045 d1) | G ↔ G | 6 |
| `reconciles_tension` | From a reconciler to one side of a tension; "a pair is resolved only when an active artifact reconciles both sides" (l.413) | G → G | 6 |
| `rejects` | "From a good artifact to an `anti_pattern` node." (l.414) | G → anti_pattern | 299 |
| `implemented_by` | From a guard to its executable asset. Derived from the guard's field, never authored, "read by nothing" yet (l.415; ADR-0054 d3) | guard → asset | n/a (derived) |
| `supports` | Candidate only, "not a relation of the model" (l.411) | — | — |

Two rules about relationships in general (INTENDED-ARCHITECTURE):

- **Pair identity.** "At most one structural relationship exists between two components", with at most one `tension`
  beside it (logical-model.md l.447-450; ADR-0027 d1; ADR-0045 d1). The domain value implements this as equality on
  the unordered pair plus the pair class (`kernel/…/Relationship.java:48-61, 545-563@80f820fa`).
- **Single authoring source.** Graph documents are the only source of authored relationships (ADR-0064).

Two words that look alike mean different things in the service:

- **`requires`** is an edge.
- **"required"** is the *required floor*: org `required_*` lists and the `must_have` items of governing presets
  (ADR-0031). The read-time rule E5 "Requirement" and the skipped bucket `requiredNotInForce` mean the **floor**, never
  the edge (composition-and-activation-rules.md E5 l.1012; `InForceResolution.java:351-362, 400-409`).

---

## 2. Walkers and traversals in the service

"Walker" here covers anything that interprets relations across more than one node, plus the one-hop projections that
decide what a read shows.

| # | Walker (operation) | Source | Algorithm | Cycle handling / bound | Relations followed and how |
|---|---|---|---|---|---|
| W1 | **`GraphWalk`**: generic CRG driver of the kernel visitor contract `GraphWalker`/`Descent` | `packs/…/application/GraphWalk.java:76-124`; contract `kernel/…/GraphWalker.java:12` | Recursive DFS. Asks the visitor `onNode` and `onRelationship`, then obeys `CONTINUE`/`SKIP`/`STOP` | Visited set keyed by (pack, URN), l.110 | Follows whatever the visitor admits. Over a stored artifact it sees only *derived* relations (`implemented_by`, glossary `see_also` → `vocabulary`). Over an `EdgeIndex` it sees the authored edges (class doc l.28-33) |
| W2 | **`Reachability.Cascade`**: the activation cascade (select, deactivate own walk, deactivate shared walk, `includeDeactivated` clearing) | `packs/…/application/Reachability.java:66-357`; policy `activations/…/domain/CascadeRules.java:65-71, 104-118, 190-215`; request `ClosureViewSession.java:716-724`; `ReachRequest.java:26-62` | **0-1 BFS layered by `suggests` hops** (l.34-41, 141-170). Each layer is a full closure over the other relations; the steps are DFS through W1 (l.190-196) | `expanded` set per place. `depth` bounds `suggests` hops only (l.255-262). A stop predicate is the deny set | Follows `CASCADE_RELATIONS` = {`requires`, `suggests`, `refines`, `scope`, `instantiates`, `enhances`}, each forward. `suggests` costs one hop and every other relation costs none. A mission type's held steps are crossed **like `requires`** (l.268-282). **Lineage** is a second walk (`Ancestry`, l.305-355): up `specializes_from`, passing only the ancestor's `requires` and `scope` (`ReachRequest.Lineage.specializesFrom`, l.59-61). An ancestor is "passed, never reached" (l.340-347). `overrides`, `specializes_from` (as a forward edge), `vocabulary`, `rejects`, `tension`, `reconciles_tension` and `applies` are skipped (l.231-233) |
| W3 | **`ActionContextWalk.Engine`**: the shared step engine for the action context and the profile governance | `packs/…/application/ActionContextWalk.java:577-900` | Per-step multi-seed BFS with minimum-step parent choice (l.701-757, 768-798) | Each node is listed once. The `layers` bound is used for `suggests` depth. Nodes the in-force predicate refuses are neither listed nor walked through (l.787) | One relation per step, given by the step enum. No relation set is shared with W2 |
| W3a | **Action context** `walk` / `walkEffective` (E16), giving `appliesThrough` = pass | `ActionContextWalk.java:368-394, 436-487, 494-505` | Five steps: `scope` one hop, `requires` transitive, `suggests` `depth`, `requires` of suggested, `vocabulary` one hop. Three passes: ACTION, MISSION_TYPE, PROJECT (roots are in-force directives, tactics and paradigms; l.319, 454-465) | As W3 | `scope`, `requires`, `suggests`, `vocabulary`. `refines`, `instantiates`, `enhances`, `specializes_from`, `overrides`, `rejects` and `applies` are **not walked**. `enhances` is annotated per entry (`enhancedBy`/`enhances`, E12). `HARD_RELATIONS` = {`requires`, `refines`, `scope`, `instantiates`} is used **only to suppress suggestion candidates** (l.322-323, 858-877). Edge words are kept for `suggests` entries only (l.510-512) |
| W3b | **Profile governance** (`GovernanceWalk`): activation-scoped `over` and pack-scoped `overWritten` | `packs/…/application/GovernanceWalk.java:218-266`; callers `ClosureView.java:747-748` (activation) and `:768` (pack, predicate `urn -> true`) | Five steps on W3: lineage (`specializes_from`, transitive), `requires`, `suggests` `depth`, `requires` of suggested, `vocabulary` | As W3. Lineage depth by longest-path relaxation bounded by the ancestor count (l.278-311) | `specializes_from`, `requires`, `suggests`, `vocabulary`. **An ancestor out of force is not listed and seeds nothing** (class doc l.20-23; ruling `01M7115WE6WQ7Q41HSS9ZHD1F3`). Edge words are kept for **every** relation (`GovernanceEdgeWords`) |
| W4 | **`InForceResolution`**: read-time effective resolution (E2–E9) | `packs/…/domain/InForceResolution.java:84-92, 166-181, 252-307, 351-362`; edges built at `ClosureView.java:428-445` | Stratified fixed point: candidates (selected minus denied, plus locked), then override hiding, then requirement (floor) fixed point, then enhancer and binding pruning (least fixed point), then withdrawn-override rounds | DFS with a path set **refuses** an override cycle (`override_cycle`, l.183-206). Explicit step bounds of size³ (l.238-245) | Reads **only** `overrides` (transitive hiding; it also satisfies a floor requirement), `enhances` (grounding: an enhancer needs a target in force) and mission-type bindings. **Never reads `requires`, `suggests`, `refines`, `scope` or `specializes_from`**, so nothing is pulled in at read (ADR-0059 A4) |
| W5 | **Suggestion marker** of the listing (`EffectiveSet.suggestionsOf`) | `activations/…/domain/EffectiveSet.java:257-264, 369-385` | One-hop scan of merged edges from in-force sources; no walk | — | `suggests`, with its `when` and `reason`. `HARD_RELATIONS` here is **derived** as `CASCADE_RELATIONS` minus `suggests` and `enhances` = {`requires`, `refines`, `scope`, `instantiates`}. It **suppresses** the marker when a hard edge reaches the target, and gives the target no marker of its own |
| W6 | **Effective graph projection** (E15) | `packs/…/application/GraphProjection.java:138-168`; wire mapping `activations/…/api/EffectiveReadMapper.java:230-241` | Filter, no traversal. Nodes are the in-force artifacts plus the held steps of in-force mission types. An edge is kept iff **both** endpoints are nodes (l.154) | — | Every relation **except** `tension` passes through unchanged as (source, relation, target), with **no `when` or `reason`** (`Edge` constructor l.81-84; ADR-0045 d9). `tension` comes from W7 with its words and `reconciledBy` |
| W7 | **`TensionsInForce`** (ADR-0045 d8-10) | `packs/…/application/TensionsInForce.java:25-80` | Pair projection | — | `tension` and `reconciles_tension`. A pair is reconciled when an in-force artifact links to **both** sides |
| W8 | **`PackGraph.walk` + `ValidationWalker`**: the pack-level graph for registration, the composing read and pack-doctor (ADR-0082) | `packs/…/domain/PackGraph.java:158`; `ValidationWalker.java:34`; relation rules `domain/rules/PackRulesets.java:326-351`, `RelationRules.java:49-245` | Iterative pack-graph driver with rule visitors, run in phases. Cycles via `PackGraph.cyclesIn` (strongly connected components) | Phase gate | Judges relations only through `ComposedRelations`: `overrides` (`self_override`, `override_not_permitted` for a target that is not open, `override_cycle`), `enhances` (`enhances_cycle`, `ungrounded_enhancer`, `locked_step_enhanced`), both together (`conflicting_relations`) and `specializes_from` (`specialization_cycle`). These rules run only when the closure writes `enhances` or `overrides` (l.347-351), except `specialization_cycle`. Step links (`mission_type requires action`) are judged by `MissionStepLinkRule`. **No rule judges `requires`/`suggests`/`refines` cycles, dangling targets or multiple structural relations on one pair** (*OBS*, appendix E6) |
| W9 | **Endpoint check** | `kernel/…/EndpointRule.java`, `EndpointTable.java:55` | Per edge | — | Every relation's (source kind, target kind) against the ADR-0077 table |

**Callers of W2.** Every cascade path goes through `CascadeRules` → `ReachPlan` → `ClosureViewSession.requestOf` →
`ClosureView.reach` (`ClosureView.java:408-415`) → `Reachability.reach`. Neither `PUT …/presets/{id}` nor a full
`PUT /activations/{id}` cascades (HISTORICAL-EVIDENCE fl2 Q1, consistent with source).

---

## 3. Relationship interpretation matrix

The columns are the operations:

- **Cascade**: `PUT …/selections` with `cascade`, plus the deactivate walks (W2).
- **In-force**: read-time resolution (W4).
- **Floor**: the required floor, E5 inside W4.
- **Marker**: the listing's suggestion marker (W5).
- **Context**: the action context with `appliesThrough` (W3a).
- **Gov (act)** and **Gov (pack)**: the profile governance on the activation-scoped and pack-scoped reads (W3b).
- **Graph**: the effective graph (W6).
- **Validation**: registration and pack-doctor rules (W8/W9).

Cell vocabulary:

- **activates**: the target is written into `selected`.
- **in-force effect**: the relation changes a state at read.
- **follows**: the relation is walked and the target is listed.
- **filters**: the relation is walked only through in-force nodes.
- **drops edge**: the edge is omitted.
- **drops reason**: the edge is kept but its `when`/`reason` is not.
- **ignores**: the operation does not read the relation.
- *OBS*: executed against the investigator's main instance (appendix). Otherwise the cell is CURRENT-IMPLEMENTATION from source.

| Relation ↓ / Operation → | Cascade (W2) | In-force (W4) | Floor (E5) | Marker (W5) | Context (W3a) | Gov act (W3b) | Gov pack (W3b) | Graph (W6) | Validation (W8/W9) |
|---|---|---|---|---|---|---|---|---|---|
| `requires` | **activates** target as `selected`, transitively, no depth cost (*OBS* `rqc`: RQ_T `active/selected`) | **ignores**; target stays `not_selected`, unflagged (*OBS* `rq`) | **ignores**: a floor artifact's `requires` target is not in force (*OBS* `gm`: GM_DEP `not_selected`, `requiredNotInForce` empty) | suppresses the marker on its target (hard) | follows (steps 2 and 4) **only through in-force nodes**; an out-of-force target is **silently omitted** (*OBS* `rq`: RQ_S listed with `appliesThrough: project`, RQ_T absent) | filters: an out-of-force target is omitted (*OBS* `sp0`: `governance: []`) | follows regardless of state (*OBS* 03: PA_REQ at `hops 2`) | kept iff both in force; **drops reason** (*OBS* `rqc`: edge without `rq-when`/`rq-reason`) | endpoint check; a **cycle is accepted** (*OBS* v1: pack-doctor exit 0, C1 and C2 both in force); step-link rules for mission_type→action |
| `requires` mission_type → action (step link) | crossed like `requires` from a reached mission type (`Reachability.java:268-282`) | steps bound to their mission type (E6 binding) | — | — | the start node is the held step | — | — | steps are nodes, step-link edges kept (E15) | `MissionStepLinkRule`, stray-link refusal (`RelationshipRegistrationService.java:238-250`) |
| `suggests` | **activates** as `selected` (soft becomes binding); one `depth` hop each; `skippedByDepth` reported (HISTORICAL fl2 Q1, re-checked in source) | ignores | ignores | **marker** with `when`/`reason` on a `not_selected` target not reached by a hard relation | step 3 (`depth`); an out-of-force target becomes a suggestion candidate with its words | step 3, filtered | step 3 | kept iff both in force; drops reason | a **dangling target is accepted** (*OBS* v1 `directive:MISSING`; intended per DIV-007) |
| `refines` | **activates** (hard; *OBS* `rf`: RF_T `active/selected`) | **ignores**: no narrowing or merge; RF_T reads exactly as unrefined (*OBS* `rf` effective read) | ignores | suppresses the marker (hard) | **not walked**; counts as hard only to suppress candidates | not walked | not walked | kept, drops reason (*OBS* `rf`) | none beyond endpoints; **coexists with `requires` on the same pair** (*OBS* v3) |
| `scope` | activates (forward from a mission type or action); passed through from an ancestor in the lineage | ignores | ignores | suppresses (hard) | **step 1 / pass roots** (`isScopedBy`, `isProjectWide`) → `appliesThrough` = action / mission_type / project | not walked | not walked | kept iff both in force | endpoint check |
| `instantiates` | crosses action→template; a template is not activatable, so it is walked but never `selected` (`CascadeRules.java:348-354`) | ignores | ignores | suppresses (hard) | not walked | — | — | the template is never a node, so the **edge is dropped** | endpoint check |
| `enhances` | **activates** the target (forward, ADR-0059 A4) | **in-force effect**: an enhancer is in force only while one of its targets is (E6; HISTORICAL fl2: `enhanced_target_not_in_force`) | an enhancer never satisfies a requirement (E5 note) | not hard, no marker | **annotated** (`enhancedBy`/`enhances`, E12), pulls nothing | — | — | kept iff both in force | `enhances_cycle`, `ungrounded_enhancer`, `locked_step_enhanced`, `conflicting_relations` |
| `overrides` | **ignores** (*OBS* `ov1`: OV_T stays `not_selected`) | **in-force effect**: hides an `open` target transitively (E4); a cycle at read → `PACK_UNREADABLE` | an overrider **satisfies** a floor requirement (E5) | — | — (the hidden target is not in force) | — | — | **the edge is always dropped once the override applies**, because the target is not a node (*OBS* `ov2`: nodes OV_S only, edges `[]`) | `self_override`, `override_not_permitted`, `override_cycle`, `conflicting_relations` |
| `specializes_from` | **pass-through**: the parent's `requires`/`scope` targets are selected, the **parent is not** (*OBS* `sp`: CH_REQ and PA_REQ `active`, PA `not_selected`) | ignores | ignores | — | not walked | **lineage step, filtered**: a parent out of force is not listed and does not seed its `requires` (*OBS* `sp`: CH governance lists CH_REQ only, **not PA_REQ, although PA_REQ was selected because of CH**; `lineage: []`) | lists the parent and its `requires` (*OBS* 03) | kept iff the parent is in force (*OBS* `sp`: no edge) | `specialization_cycle` (*OBS* v2: exit 1) |
| `vocabulary` | ignores | ignores | ignores | — | step 5, one hop | step 5 | step 5 | kept iff both in force | endpoint check; W1 follows the derived `see_also` |
| `rejects` | **ignores** (*OBS* `rj`: probe-ap stays `not_selected`) | ignores; an anti-pattern goes into force only by explicit selection, and then reads `active/selected` like any guidance (*OBS* `rj`) | ignores | — | not walked; anti-patterns are not pass roots (`ROOT_KINDS`) | — | — | kept iff both in force (*OBS* `rj`: `RJ rejects probe-ap` once probe-ap was selected); drops reason | endpoint check |
| `tension` | ignores (*OBS* `tn1`: TN_B stays out) | ignores | ignores | — | `tensions` member (ADR-0045 d10) | not followed | not followed | **from W7, with `when`/`reason`/`reconciledBy`** (*OBS* `tn`) | identity class TENSION |
| `reconciles_tension` | ignores | ignores | ignores | — | via `tensions.reconciledBy` | — | — | kept; also folded into the tension's `reconciledBy` (*OBS* `tn` + RC) | endpoint check |
| `applies` | ignores | ignores | ignores | — | ignores | — | — | kept iff both in force (HYPOTHESIS: never authored) | endpoint check only (`EndpointTable.java:55`); **no operation interprets it** |
| `implemented_by` | ignores | ignores | ignores | — | — | — | — | — | derived only; an authored one is refused |

Two more read surfaces carry relations. Neither keeps edge words except as noted.

- **Effective and pack-scoped `…/references` reads.** They list (relation, URN) and **drop `when`/`reason`**
  (*OBS* `rq`, 03).
- **Skipped report.** It reports `overridden` (with `overriddenBy`), `enhancedTargetNotInForce`,
  `requiredNotInForce` (floor only) and `overrideNotApplied`. It has **no bucket for an unmet `requires` edge**
  (*OBS* `rq`: every bucket empty).

Edge words survive on these reads only:

- the profile governance reads (every relation);
- the action context and the listing's suggestion member (`suggests` only);
- the effective graph and the tensions read (`tension` only).

---

## 4. Assessment

### 4.1 Is there a generic walker with operation-specific policies? (CURRENT-IMPLEMENTATION)

**Partly.** The service has two generic traversal engines, two non-walking projections and one bespoke fixed-point
solver. Each holds its own relation policy.

1. **`GraphWalk` + `Reachability`** (W1/W2) is the one place where a generic driver is separated from policy.
   `ReachRequest` carries the relations, the stops, the lineage and the bound; `CascadeRules` supplies them
   (`Reachability.java:25-28` says so). Only the cascade uses it.
2. **`ActionContextWalk.Engine`** (W3) is a second generic engine. It is parameterized by `WalkStep`, and the action
   context and the profile governance both use it. It shares neither the driver nor the visitor contract with W1, so
   its cycle handling, ordering and lineage semantics are separate code.
3. **`InForceResolution`** (W4) is a bespoke set-equation solver with its own DFS for override cycles and its own
   transitive closure. ADR-0059 A4 and C-002 keep it from walking the "pull" relations; it reads three edge maps.
4. **W5, W6 and W7** are one-hop or filter projections, each with its own relation rule:
   - W5 derives `HARD_RELATIONS` from `CASCADE_RELATIONS`;
   - W3 hand-lists the same set (`ActionContextWalk.java:322` against `EffectiveSet.java:257-264`);
   - W6 special-cases `tension`.
5. **`PackGraph` + `ValidationWalker`** (W8) is the ADR-0082 driver for the *pack* graph. Relation rules are visitors
   only at whole-closure granularity (`OnClose`).

**Against intended architecture.** ADR-0082 d1-d2 (Accepted 2026-11-21) asks for "one walking mechanism, a Visitor
over the graph", driven by the domain, with outer layers narrowing only by scope. The current state meets that for
the pack graph (W8) and for the cascade (W2 on W1). It does not meet it for the action context and governance (W3),
which is a second engine, nor for in-force resolution (W4).

Documentation drift (CURRENT-IMPLEMENTATION against documentation):

- `logical-model.md` l.457-459 says `GraphWalk` "is wired to no read". That is stale: `Reachability` drives every
  cascade on it, as `offering-and-activation.md` l.405 already says.

**Verdict.** The relation interpretation is **duplicated per operation**. Each operation owns a hard-coded relation
set:

| Operation | Relation set it owns | Source |
|---|---|---|
| Cascade | `CASCADE_RELATIONS` | `CascadeRules.java:65` |
| Lineage pass-through | `{requires, scope}` | `ReachRequest.java:59-61` |
| Context and governance | step enums | `ActionContextWalk.java:77-88`, `GovernanceWalk.java:69-80` |
| Hard sets (two copies) | {`requires`, `refines`, `scope`, `instantiates`} | `ActionContextWalk.java:322`, `EffectiveSet.java:257-264` |
| In-force resolution | `Edges` | `InForceResolution.java:56` |
| Graph projection | tension special case | `GraphProjection.java:81, 152` |

Nothing in the domain states "what relation R means for operation O" in one place. `RelationType` carries only
direction and token; its Javadoc says `propagation()` is deferred (`RelationType.java:17-19`).

### 4.2 Divergences

| # | Divergence | Evidence | Classification |
|---|---|---|---|
| D1 | **Cascade stores every reached target, `suggests` included, as `selected`.** The document keeps no provenance (`selectedVia`), so a cascaded soft suggestion is binding and indistinguishable from a deliberate choice. A later read cannot tell which selections a deactivate would remove, except by re-running the walk. | `CascadeRules.java:158-163` (`withSelections`); *OBS* `rqc` and `rf` (`reason: selected`); fl2 Q1 | Mechanism **intended** (ADR-0059 D2, A4; core parity). The consequence that soft becomes binding is **undocumented**. The lost provenance is a **representational limitation** of `ActivationDocument` (v2 mapping L7) |
| D2 | **`refines` does not narrow.** It is documented as "narrows or sharpens the target without replacing it". In the implementation it is a hard cascade relation and nothing else: the refined artifact reads unchanged, the refining one stands beside it, and no read merges or relates the two except the bare graph edge (reason dropped). | `RelationType.java:34`; `CASCADE_RELATIONS`; `InForceResolution.Edges` has no `refines`; *OBS* `rf` (RF_T effective read identical) | **Divergence from documented meaning.** No ADR rules what "narrowing" does at read, so it is **undocumented** as a semantic. Today it is a **representational limitation** (no partial-provision model; v2 L1) |
| D3 | **Edge reasons are dropped inconsistently.** The effective graph drops `when`/`reason` for every relation but `tension`; so do the `references` reads and the action context (except for `suggests`). The profile governance reads keep them for every relation. | `GraphProjection.java:81-84`; `EffectiveReadMapper.java:230-241`; `ActionContextWalk.java:510-512`; `GovernanceEdgeWords.yaml`; *OBS* `rqc`, `rq`, 03 | Graph: **intended** (ADR-0045 d9, with an "*Open review item*: the words are added for tension edges only"). References and context: **undocumented**. Across reads: **inconsistent**, with no ruling that covers all of them (v2 L3) |
| D4 | **An unmet `requires` is silent everywhere.** A selected source stays in force while its `requires` target is out, and no read flags it: not the listing, any skipped bucket, the graph, the context or the activation-scoped governance. `requiredNotInForce` means the floor, not the edge. The same holds for a floor artifact's own `requires` (GM → GM_DEP) and for the locked `generic-agent` → DIRECTIVE_028 (fl2 Q4). | `InForceResolution.java:400-409`; `EffectiveSet.java:369-385` (a hard target gets no marker); `ActionContextWalk.java:787`; *OBS* `rq`, `gm`, `sp0` | "No read-time pull" is **intended** (ADR-0059 A4). The absence of any diagnostic is **undocumented**; no ADR or rule addresses it. Rule C32's "⚠ Unclear" is the nearest item. Classified as a **representational limitation with defect character**: a hard dependency has no observable state (v2 L7) |
| D5 | **The `specializes_from` interpretation differs between walkers.** The cascade (W2) passes *through* an out-of-force parent and selects its `requires`/`scope`. The governance walk (W3b) refuses an out-of-force parent and so never shows those targets as the child's governance. After a cascade on CH, PA_REQ is in force **because of CH**, yet CH's governance read does not list it. The pass-through set is `{requires, scope}` only, so the parent's `suggests`/`refines`/`instantiates` are not inherited. | `ReachRequest.java:59-61`; `Reachability.java:305-355`; `GovernanceWalk.java:20-23`; *OBS* `sp`, `sp0`, 03 | Each half is **intended** (ADR-0059 D2.4 and A2; ruling `01M7115WE6WQ7Q41HSS9ZHD1F3`). Their **combination is undocumented**: no record reconciles "the cascade installed it for the child" with "the child's governance does not show it". The narrow pass-through set is documented (D2.4) |
| D6 | **`overrides`: main against rc.3, RESOLVED.** Executed with identical probes on both builds (*OBS* 02 against 05; the diff of every listing, graph and skipped line is empty). Both builds behave identically: (a) the cascade does not follow `overrides`; (b) with both selected, the target is `inactive/overridden` and the skipped report names `overriddenBy`; (c) **the effective graph never shows an applied `overrides` edge**, because E15 drops any edge with an out-of-force endpoint and the overridden target is by definition out of force. An `overrides` edge appears only when the override does *not* apply, and registration already refuses the main such case (a target that is not open, `override_not_permitted`). C1's "overrides … in the effective graph" on main is therefore **structurally impossible, not a regression**. C1-review's main-versus-rc.3 difference came from which artifacts each run selected. | `GraphProjection.java:154`; `InForceResolution.java:147-163`; `RelationRules.java` `override_not_permitted`; *OBS* `ov1`, `ov2`, `ov3` on both builds | **Intended** per rule (E4, E15). That an override is invisible in the graph and visible only in the skipped report is an **undocumented consequence** and a **representational limitation** of a projection that keeps in-force nodes only |
| D7 | **Pair identity is not enforced for authored edges.** The documentation says "at most one structural relationship per pair". In practice a fragment with both `C1 refines C2` and `C1 requires C2` registers, passes pack-doctor (exit 0) and is projected as **two** graph edges. | logical-model.md l.447-450; `Relationship.java:545-563`; *OBS* v3 (07) | **Divergence from documented intent.** Either a **defect** (the identity rule is not applied on the fragment path) or **doc drift**, if identity was meant only for `putPackRelationship` (HYPOTHESIS; not verified on that path) |
| D8 | **`requires` cycles and dangling `suggests` targets are accepted with no diagnostic.** Both members of a `requires` cycle go into force under a cascade (the visited guard ends the walk). | *OBS* v1 (06, 07); `GraphWalk.java:110`; logical-model.md DIV-007 | Cycle: **intended** (ADR-0059 D2.1, visited guard). Dangling target: **intended** (DIV-007 retired `unresolved_edge_endpoint`). The absence of any warning is **undocumented** |
| D9 | **`rejects` has no interpretation beyond the endpoint check.** It is never walked, and an anti-pattern that is in force (only by explicit selection) reads `active/selected` like guidance. Nothing says "this is rejected": the state is the same as for a directive to follow. | *OBS* `rj`; Open Packs `doctrine-daphne` text: "the cascade does not cross `rejects`" | Not walking it is **intended** (consistent with the logical model and pack doctrine). The meaning of "an anti-pattern in force" is **undocumented**: a **representational limitation** (no polarity on the in-force state) |
| D10 | **`applies` is in the catalog and the endpoint table, but no operation interprets it,** and Open Packs uses it 0 times. | `EndpointTable.java:55`; grep counts | **Undocumented** as inert. The logical model gives it a meaning that no code implements |
| D11 | **Two `HARD_RELATIONS` definitions.** One is derived (`EffectiveSet`), the other hand-listed (`ActionContextWalk`). They are equal today and would drift silently if `CASCADE_RELATIONS` changed. | `EffectiveSet.java:257-264`; `ActionContextWalk.java:322` | **Undocumented** duplication (maintainability) |
| D12 | **The walk engines are duplicated** against ADR-0082 d2's "one walking mechanism", and the logical model's description of `GraphWalk` is stale (§4.1). | §4.1 | ADR-0082's target is **approved but only partly built**; the logical-model text is **doc drift** |

Incidental observations, outside A2's scope and recorded for other parts:

- **`governanceFingerprint` is the closure fingerprint, not the in-force set.** Activations `rq`, `rqc` and `rf`,
  whose in-force sets differ, all answered `sha256:9fe48e93…` (*OBS* 02; `EffectiveReadService.java:579` passes
  `closure.closureFingerprint()`). This bears on ADR-0085 d5's "citable fingerprint" (HISTORICAL fl2 Q6 noted the
  same for pins).
- **A sibling conflict between two other packs.** After the investigator registered two unrelated org packs
  (`v1`, `v3`) with colliding ids, and both registrations succeeded, those packs' own reads answered **500** with an
  empty body and no error code (*OBS* 07). A further `500 pack_sibling_conflict` on the unrelated pack `fl3a2`'s
  `references` read was seen during the run but **is not in the recorded output**, so it is a HYPOTHESIS to re-run:
  the pack-scoped references read may compose the whole org level, not the pack's own closure.

### 4.3 Proposed changes (PROPOSED-CHANGE / HYPOTHESIS, not committed)

1. **One relation-semantics table in the domain.** For example, a `RelationSemantics` policy keyed by
   (relation, operation) with values such as `ACTIVATE`, `HARD_REACH`, `SOFT_REACH(cost 1)`, `HIDE`, `GROUND`,
   `LINEAGE`, `ANNOTATE`, `PROJECT_WITH_WORDS` and `IGNORE`. W2, W3, W4, W5 and W6 would read their sets from it. This
   gives `RelationType.propagation()` (deferred, `RelationType.java:17`) a concrete form, removes D11, and makes this
   page's matrix a generated artifact.
2. **Converge W3 onto W1/W2** per ADR-0082 d2. The step engine's minimum-step BFS and in-force predicate become a
   `GraphWalker` visitor over `EdgeIndex`, and the lineage semantics become one policy with two declared modes:
   *pass-through* for the cascade and *filtered* for governance.
3. **A `requiresNotInForce` diagnostic.** Use the same one-hop scan as W5, for hard relations from in-force sources
   to out-of-force targets, in the listing and the skipped report. This addresses D4 without a read-time pull. An
   operator ruling is needed.
4. **Selection provenance.** Record `selectedVia` (start, relation) on cascaded selections, or a separate `cascaded`
   list, so that a soft suggestion that became binding (D1) and a lineage pass-through (D5) stay visible.
5. **Edge words on every relationship-carrying read** (graph, references, context), or record a ruling that closes
   ADR-0045 d9's open review item (D3).
6. **Decide `refines`.** Either define a read-time narrowing semantic (ADR needed) or re-document it as "a hard
   dependency marking the source as a refinement" (D2).
7. **Show overrides in the graph** (D6): project `overrides` edges whose target is overridden, with the target marked
   as an overridden node, or document that only the skipped report shows an applied override.
8. **Enforce pair identity on the fragment path** or amend the logical model (D7). Decide whether `applies` is
   retired (D10).

---

## 5. Diagrams

### 5a. Walker and operation architecture (current, 80f820fa)

```mermaid
flowchart LR
  subgraph API["HTTP reads and writes"]
    SEL["PUT selections / exclusions<br/>(cascade, depth)"]
    LST["GET artifacts / skipped"]
    GRA["GET graph"]
    CTX["GET action context"]
    PRF["GET effective profile"]
    PPR["GET pack profile / references"]
    REG["PUT packs (registration)"]
  end
  subgraph ACT["activations domain (policy)"]
    CR["CascadeRules<br/>CASCADE_RELATIONS"]
    ES["EffectiveSet<br/>HARD_RELATIONS (derived)<br/>suggestion marker W5"]
  end
  subgraph PK["packs (mechanism)"]
    RE["Reachability W2<br/>0-1 BFS by suggests + Ancestry lineage"]
    GW["GraphWalk W1<br/>DFS driver, visited set"]
    ENG["ActionContextWalk.Engine W3<br/>step BFS, in-force filter<br/>HARD_RELATIONS (hand-listed)"]
    ACW["ActionContextWalk W3a<br/>scope→requires→suggests→req→vocab<br/>3 passes = appliesThrough"]
    GOV["GovernanceWalk W3b<br/>lineage→requires→suggests→req→vocab"]
    IFR["InForceResolution W4<br/>overrides / enhances / bindings / floor<br/>own DFS + fixed points"]
    GP["GraphProjection W6<br/>filter both-ends-in-force<br/>words only on tension"]
    TI["TensionsInForce W7"]
    PG["PackGraph.walk + ValidationWalker W8<br/>RelationRules"]
  end
  K["kernel GraphWalker / Descent<br/>RelationType (direction + token only)"]
  SEL --> CR --> RE --> GW
  RE -. implements .-> K
  GW -. drives .-> K
  PG -. implements .-> K
  LST --> ES --> IFR
  GRA --> IFR --> GP
  GP --> TI
  CTX --> IFR
  CTX --> ACW --> ENG
  PRF --> GOV --> ENG
  PPR --> GOV
  REG --> PG
  ENG -. no shared driver .- GW
```

### 5b. Relation semantics overview (who interprets what)

```mermaid
flowchart TB
  classDef walk fill:#dde,stroke:#446;
  classDef read fill:#ede,stroke:#464;
  classDef none fill:#eee,stroke:#999,stroke-dasharray:3 3;
  REQ[requires]:::walk
  SUG[suggests]:::walk
  REF[refines]:::walk
  SCO[scope]:::walk
  INS[instantiates]:::walk
  ENH[enhances]:::walk
  OVR[overrides]:::read
  SPE[specializes_from]:::walk
  VOC[vocabulary]:::walk
  REJ[rejects]:::none
  TEN[tension]:::read
  REC[reconciles_tension]:::read
  APP[applies]:::none
  CAS(("Cascade write<br/>(writes selected)"))
  INF(("In-force at read"))
  CXG(("Context and governance walks<br/>(in-force filtered)"))
  GRP(("Effective graph<br/>(both ends in force)"))
  VAL(("Validation"))
  REQ --> CAS
  SUG -- "hop, depth" --> CAS
  REF --> CAS
  SCO --> CAS
  INS --> CAS
  ENH --> CAS
  SPE -- "pass-through parent requires/scope" --> CAS
  OVR -- "hide target" --> INF
  ENH -- "ground enhancer" --> INF
  REQ --> CXG
  SUG --> CXG
  SCO -- "context only" --> CXG
  VOC --> CXG
  SPE -- "governance only, parent must be in force" --> CXG
  TEN -- "tensions member" --> CXG
  REC --> CXG
  REQ & SUG & REF & SCO & VOC & REJ & REC & APP -- "edge, no words" --> GRP
  TEN -- "edge with words + reconciledBy" --> GRP
  OVR -. "dropped once applied" .-> GRP
  OVR & ENH & SPE --> VAL
```

Key facts the diagram encodes:

- No arrow from `requires` reaches "In-force at read". A `requires` edge never affects read-time state (D4).
- `refines` reaches only the cascade and the bare graph (D2).
- `rejects` and `applies` reach nothing but the graph.

---

## Appendix: executable evidence

The files are reproduced in [A2 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a2-evidence/).

| File | What it shows |
|---|---|
| `packsrc/fl3a2/` (and `fl3a2.tgz`) | The probe org pack, depending on `built-in` 5.8.0. Its edges: `RQ_S requires RQ_T` (with `when`/`reason`), `RF_S refines RF_T`, `OV_S overrides OV_T`, `TN_A tension TN_B` with `RC` reconciling both, `RJ rejects anti_pattern:probe-ap`, `GM requires GM_DEP` (GM is the `must_have` of the unapplied preset `a2-gov`), `CH specializes_from PA`, `PA requires PA_REQ`, `CH requires CH_REQ` |
| `bin/api.py`, `bin/reg.py`, `bin/probe.py` | The client, the registration helper and the scenario script (port from `A2PORT`; 18947 is main) |
| `01-register.out` | `fl3a2` registered on main: `floorAdded GM`, `locksAdded generic-agent` |
| `02-probe.out` | **Main** scenarios `rq`, `rqc`, `rf`, `ov1`–`ov3`, `tn`, `tn1`, `rj`, `gm`, `sp`, `sp0`: listing states, graph edges and nodes, skipped report, context entries, references, effective profile governance |
| `03-pack-scoped.out` | Pack-scoped profile CH governance (lists PA and PA_REQ) and references (no words) |
| `04-pack-relationships.out` | `GET /packs/fl3a2/relationships` → 405 (write-only resource) |
| `05-probe-rc3.out` | The same scenarios on the **rc.3** native binary (registration diagnostic `file_not_held` for the anti-pattern file). The listing, graph and skipped lines are identical to main (D6) |
| `06-pack-doctor.out`, `06-pack-doctor-v1.json`, `06-pack-doctor-v3.json` | pack-doctor (`validate --round-trip --full`): fl3a2 exit 0; v1 (`requires` cycle, dangling `suggests`) exit 0 with no relation warning; v2 (`specializes_from` cycle) exit 1 `specialization_cycle`; v3 (`refines` + `requires` on one pair) exit 0 |
| `07-variants.out` | v1 and v3 on the service: both registered; v3 graph shows two structural edges on one pair; v1 cascade puts both cycle members in force; the incidental 500 `pack_sibling_conflict` on pack-scoped references |

Reproduction outline:

1. Start the main jar per the run recipe in [A1 evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/evidence/a1-evidence/), with your own root, port and token.
2. Run `python3 -I bin/reg.py packsrc/fl3a2.tgz fl3a2`.
3. Run `python3 -I bin/probe.py > out`.
4. For rc.3, start the native binary on another port and run the same commands with `A2PORT=<port>`.

Both instances the investigator started (main on 18947, rc.3 on 18948) are **stopped**.
