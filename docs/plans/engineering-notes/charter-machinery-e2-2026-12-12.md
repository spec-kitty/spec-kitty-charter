---
okf_version: "0.2"
title: "Charter machinery and functional structure, 2026-12-12"
description: How Charter's algorithms work — which parts are pure, which need storage or transport — tested by experiment, with E1 extension points and resolution independent of the recipe.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/charter-transfer-section-2026-12-12
  - plans/engineering-notes/charter-service-triage-extended-2026-12-12
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships
audience:
  - profile: governance-lead
    guidance_text: Read sections 1, 7, 9 and 10 for what the machinery can already carry, the alternatives and the decisions to refer.
  - profile: charter-service-contributor
    guidance_text: Read sections 3 and 4 for each capability's code path, its pure core and its evidence before you change an algorithm.
---

<!-- cspell:ignore Kira COBOL wayfinder Wayfinder's -->

# Charter machinery and functional structure, 2026-12-12

## About this record

This record answers strand E2 of the Architect's commission "Operation Enlightened Kitty" (2026-12-12, §4):
Charter machinery and functional structure. It builds on the
[Charter transfer section](/plans/engineering-notes/charter-transfer-section-2026-12-12/) and corrects that section
where the code says otherwise (section 11).

The strand's priority consumer is E1, applicable environments. Section 7 is written for E1.

**Revisions.** Charter `main` at `914d0e6`. The jar was built from it with
`./gradlew :deployable:bootJar` on Temurin 25.0.5+8. Its sha256 is `42c11744d318fb8f…a26f57`, the **same** as First
Light's R6 baseline (built at `acb4b140`), so the build stayed byte-reproducible. Wayfinder's commission is on branch
`claude/confident-sagan-5q30br` at `76fb46f`.

**Labels**, as the commission asks:

| Label | Meaning |
| --- | --- |
| **[observed]** | Read in the code at `914d0e6`, or seen in this record's experiments (section 5) |
| **[documented]** | Stated in an ADR, the contract or a doc; not checked against code |
| **[historical]** | A past decision or framing |
| **[interpretation]** | This session's reading |
| **[recommendation]** | This session's proposal; not decided |
| **[approved direction]** | A ruling of the Architect or the operator |

**Approved direction that frames this record** [approved direction, Architect, 2026-12-12]:

- Charter stays a purely deterministic service, with no AI or judgement component.
- Charter may provide:
  - deterministic graph traversal and resolution;
  - explicit applicability conditions;
  - established selections and obligations;
  - structured information that supports assessment.
- Applicability is not suitability, and suitability is not obligation.
- "Environmental forces" replaces the unqualified "context" in emerging design. Existing identifiers keep their
  names; this record uses `ActionContext` and "action context" only for what exists.

**How it was done.**

- Two in-session subagents traced the pack side and the activation side of the code, with `file:line`
  references. They ran on this session's model, from briefs this session wrote, so they are independent of this
  session's context but not of its framing.
- This session spot-checked their findings, ran seven experiments against the built jar (section 5), and wrote
  the analysis.

## 1. Summary

- **The machinery is a pure core surrounded by storage and HTTP** [observed]. Every algorithm the commission names
  has a deterministic core in a domain package that imports no Spring, no `java.nio.file` and no clock. Among them:
  - closure composition;
  - graph binding;
  - the layer merge;
  - the required floor;
  - in-force resolution;
  - the cascade;
  - the context walk;
  - profile selection;
  - the model ranking.

  An ArchUnit test gates these packages (`deployable/…/HexagonalArchitectureTest`). Persistence enters through two
  ports: the activation register and the pack store. Transport adds ETags, `If-Match`, paging and problem+json.
  Deployment adds the switches for pack sources and registration, the `git` binary, and locks per JVM.
- **The Java modules do not draw the domain boundaries** [interpretation].
  - `packs` holds composition, merging, in-force resolution *and* the context walk.
  - `activations` holds the register and the effective-read assembly.
  - `profiles` holds selection.

  Section 2 draws the functional structure instead: offering, composition, establishment, resolution, explanation.
- **One applicability mechanism is already evaluated**: the language filter [observed]. It is a working template
  for an environment condition. It is scoped to the activation, not the request, and locked or required items
  bypass it. Profile selection already takes environment facts per request (`language`, `framework`), but it
  judges them only for a specialization whose parent is in force (experiment X7). Edge `when` is carried, and no
  code evaluates it.
- **Resolution is recipe-bound only for activity-level reads** [observed]:
  - the action context and the step prompt need a mission type with an action node, and refuse `404` otherwise;
  - actor-level reads (profile selection, model recommendation) and artifact-level reads (the effective list,
    references, the graph, tensions) need none.

  For the COBOL-to-Java book, the activation can stay fixed while the actor and the language change per request.
  Activity-level guidance for "analyze COBOL" or "draft a chapter" needs either an authored recipe or a new
  recipe-independent read (section 6).
- **E1 can be supported by extending, not replacing** [recommendation]. Four plug points exist (section 7):
  - a sibling of the language filter in `InForceRequest`;
  - request-scoped environment facts feeding the query;
  - an evaluable edge condition in the walkers;
  - wider profile-selection facts.

  Two rulings come first: whether an environment condition can lift an obligation (locked and floor items bypass
  the filter today), and whether conditions belong to the activation or the request.

## 2. Functional structure, drawn from the domain rather than the modules

```mermaid
flowchart TB
  subgraph Offering["Offering: what exists"]
    R[Registration: sources, validation, version order, whole-pack replace]
    C[Catalogue: offering, kinds, artifacts, pack docs]
  end
  subgraph Composition["Composition: how packs combine"]
    CL[Dependency closure: depends_on, levels, sibling contests]
    G[Relationship graph: nodes, 14 relation types, endpoint table]
    LM[Layer merge: one winner per URN; overrides recorded]
    INT[Integrity: references, relations rules, mutability policy, required floor]
  end
  subgraph Establishment["Establishment: what a holder chose"]
    A[Activation document: packs, selected, deactivated, languages, pins]
    CS[Cascade on write: requires, suggests, refines, scope, instantiates, enhances]
    REV[Identity and revision: id, revision digest, If-Match]
  end
  subgraph Resolution["Resolution: what applies"]
    IF[In-force resolution: candidates, overrides, floor, locks, language filter]
    AC[Action context walk: action, mission type, project-wide passes]
    PS[Profile selection: pin, performer, role, environment fit, depth, priority, fallback]
    MR[Model recommendation: deterministic ranking, advisory]
  end
  subgraph Explanation["Explanation: why"]
    RS[reason, appliesThrough, skipped report]
    GR[Effective graph, references, tensions, governance entries]
    PR[Step prompt: stored text plus ordered fragments, not rendered]
  end
  Offering --> Composition --> Establishment --> Resolution --> Explanation
  Composition --> Resolution
```

[interpretation] The functions map onto the modules as follows:

- **Offering** is `packs` (registration, store) with `packs.application.OfferingReadService`.
- **Composition** is `packs.domain` (`PackCompositionResolver`, `GraphBinding`, `LayerMerge`, `RequiredFloor`,
  `PerPackPolicy`), with `pack-validation` and `kernel.validation` for the rule vocabulary.
- **Establishment** is `activations` (writes, cascade rules, register), using `packs.domain.Reachability`.
- **Resolution** is split across `packs.domain.InForceResolution` and `packs.application.ActionContextWalk`,
  `profiles.domain.selection` and `routing.domain.ranking`.
- **Explanation** is spread across `activations.domain` (`EffectiveSet`, `EffectiveContext`),
  `packs.application.GraphProjection` and the walkers.

Resolution and explanation are the functions most split across modules. That matches First Light A2's finding of
several walkers with no single relation policy.

## 3. The eleven capabilities

Paths are shortened as follows:

- `P/` is `service/packs/src/main/java/ai/speckitty/charter/packs/`;
- `A/` is `service/activations/…/activations/`;
- `K/` is `service/kernel/…/kernel/`;
- `PR/` is `service/profiles/…/profiles/`.

### 3.1 Offering registration and retrieval

**Entry points** [observed]:

- `registerPackFromSource` is `POST /packs`, at `P/infra/api/PackRegistrationController.java:251`. Its sources are
  `https_archive`, `git` and `filesystem`.
- `registerPackFromArchive` is **`PUT /packs/{packId}`**, at `:182`. The body is spooled to a file only the owner
  can read.
- `getOffering` is at `OfferingController.java:48`.

**Algorithm** [observed]:

1. The controller reserves a job in `RegistrationJobs` and answers `202`. The job has a 90 s deadline and is kept
   for 1 h after it finishes.
2. `PackRegistrationService.register` (`:306`) reads the tree once through the `PackReading` port. It judges it
   with `StorageRulesets.verdict`: the holding rules, then `PackRulesets.content()`, then the manifest gate.
3. It drops files the pack does not hold, stamps the manifest and computes the revision.
4. Under the registry lock and the pack's lock, `decide` (`:381`) runs, in order:
   - identity (a built-in pack is a conflict);
   - the version order (ADR-0081);
   - the preconditions (`412`);
   - the mutability gate (`409 governance_policy_violation`);
   - inbound references;
   - `ClosureImpactCheck.judge`, which recomposes every closure the pack joins, including the stored activations'
     roots.
5. A dry run stops there. Otherwise `PackCommitStore` copies the live directory, writes into the copy and swaps it
   in atomically.
6. `GET /offering` reads inside one `ConsistentRead`. A pack change during the read answers `stale_input`, and the
   read is retried three times.

**Pure core** [observed]: `PackRulesets`, `GraphBinding`, `kernel.validation`.

**Persistence**: `FileSystemPackInspector`, `GraphDocumentReader` (its file location), `PackCommitStore`,
`FilesystemPackStore`.

**Transport**: `202` with polling, `If-Match`/`412`, `428`, a 32 MiB cap (`413`), `ArtifactCursor`.

**Deployment**:

- `charter.registration.enabled` (default false) and `charter.pack-sources.*` (each off by default);
- the host `git` binary at version 2.50.1 or later;
- `PackWriteLocks`, which hold per JVM only;
- the `Clock` and executor of `RegistrationJobs`.

**Evidence**:

- Tests: `PackRegistrationServiceTest`, `RegistrationJobsTest`, `PackCommitStoreTest`, `ClosureImpactCheckTest`.
- Scenarios: `registration/whole-pack-registration.feature` (63), `registration-dry-run`, `version-order`,
  `pack-source-refusals`.
- ADRs: ADR-0026, 0065, 0073, 0081.

**Environment** [observed]: registration is keyed by pack id and version. It carries no environment.

### 3.2 Charter Relationship Graph construction

**Sources** [observed]: root `*.graph.yaml` shards (`PackFileSet.java:669`), `drg/fragment.yaml` (`:77`), and the
registered shard `registered.graph.yaml`. `putPackRelationship` writes only the registered shard.

**Algorithm** [observed]:

1. `GraphDocumentReader.read` (`P/infra/storage/GraphDocumentReader.java:51`) validates against the bundled
   `graph-shard` or `org-fragment` JSON Schema and yields raw nodes and edges, as written.
   - An edge has `source`, `target`, `relation`, an optional `when` and an optional `reason`, with
     `additionalProperties: false`.
   - A shard node has `urn`, `kind`, `label`, `provenance` and `tags`.
   - A fragment node has `id`, `kind`, `title` and `body_path`, and refuses `tags`.
2. `GraphBinding.build` (`P/domain/rules/GraphBinding.java:110`) binds nodes and edges through the endpoint table
   (ADR-0077). It refuses `drg_schema_error` (self-loops included), `tension_self`,
   `relationship_endpoint_not_allowed` and `overrides_source_not_activatable`.
3. `GraphRules` adds `tension_duplicated` and `tension_orientation`.
4. A separate pack-level graph (`P/domain/graph/PackGraph`) holds the pack edges: `DEPENDS_ON`, `PARENT_PACK`,
   `OVERRIDES`, `ENHANCES`, `SPECIALIZES`, `REFERENCES`, `STEP_LINK`.

**Pure**: the reader (over text), the binder and the rules. **Persistence**: locating the files.

**Evidence**: `GraphDocumentReaderTest`, `GraphBindingTest`, `EndpointTableAgreementTest`, `relationships.feature`,
`tensions.feature`; ADR-0064, ADR-0027, ADR-0077.

### 3.3 Node and edge semantics

**Node kinds** [observed]: `NodeKind` has 19 values (`K/domain/NodeKind.java:19-76`), among them `action`, `term`,
`guard`, `lifecycle` and `routing_catalog`. The last three are not graph endpoints.

**Relation types** [observed]: `RelationType` has 14, at `K/domain/RelationType.java:17-56`:

- `requires`, `suggests`, `applies`, `scope`, `vocabulary`;
- `instantiates`, `refines`, `specializes_from`, `enhances`, `overrides`;
- `reconciles_tension`, `rejects`;
- `tension`, which is bidirectional;
- `implemented_by`, which is derived and refused when authored.

A relation carries only its direction and token. `propagation()` is deferred.

**Edge fields** [observed]: `K/domain/Relationship.java` holds `from`, `to`, `type`, `when` and `rationale`.

- There is **no strength field**.
- Identity is the unordered pair plus a pair class (structural or tension). `when` and `rationale` are not part of
  it.
- Pair uniqueness is enforced only on `putPackRelationship`, not for authored graph documents (confirms A2 D7).

**Per-relation rules** [observed] (`RelationRules`, `EdgeIndexRules`):

- `overrides`: self, conflicting with `enhances`, onto a non-open target, cycles;
- `enhances`: cycles;
- `specializes_from`: cycles;
- every other relation: the endpoint check only.

**What each operation does with each relation** is First Light A2's matrix, which the code confirms. It is
reproduced in the transfer section, D.3.

**`when` is never evaluated** [observed]. Every consumer copies or serializes it: `EdgeIndex:456,480`,
`ActionContextWalk`, `GovernanceWalk`, `EffectiveContext:121`, the mappers and the writers.

### 3.4 Pack and artifact dependency closure

**Entry** [observed]: `ClosureQueries.snapshot(roots)` (`:154`) → `OfferingReadService.judged(roots)` (`:396-463`) →
`PackCompositionResolver.composeRooted` (`P/domain/PackCompositionResolver.java:452`), which is pure by its header.
`pack-doctor` runs the same rule bodies.

**Algorithm** [observed]:

1. **Compose** over the roots' composition closure:
   - descriptors that read;
   - a stable sort by level, then id;
   - duplicate ids and names;
   - disjoint ranges;
   - each dependency and parent (`pack_dependency_unknown`, `pack_dependency_out_of_range`,
     `pack_parent_unresolved`, `pack_level_violation`);
   - sibling contests (`pack_sibling_conflict`, settled only by the distribution pack's `overrides`);
   - topological order and cycles.

   Every fault is collected.
2. **References**: substep delegations, then qualified and unqualified references, then step-enhancement targets.
3. **Preset contests.**
4. **Case-only rules.**

The first phase with a fault ends the read. Every fault is one `ClosureFault` type, mapped to one refusal
(ADR-0075 d6).

**Evidence**: `PackCompositionResolverTest`; `composition.feature` (44 scenarios); ADR-0048, ADR-0053.

Experiment X0 shows this refusal in practice. A configuration root holding the `project` example pack without the
pack it depends on answered `GET /offering` with
`500 pack_dependency_unknown: pack 'project' … depends on pack '01M74H…RG2A', which no configured pack declares`
[observed].

### 3.5 Layer merge and integrity constraints

**Algorithm** [observed] (`P/domain/LayerMerge.java:101-137`, pure):

1. Group the artifacts by URN.
2. Pick one winner per level. A contest is settled by the distribution pack's `overrides`. An unsettled step
   contest is `pack_sibling_conflict`. For presets, the child replaces the parent.
3. Across levels, built-in < org < project. The last winner replaces the others whole, and each loser becomes a
   `LayerOverride`.

The result, `MergedClosure`, holds:

- the winners, each with its policy level;
- the overrides;
- each winner's `languages`, from its own pack only (`:146-165`);
- the merged presets;
- `RequiredFloor`: the must-have items of the governing presets. An item no pack holds is `unheld` and never put
  in force.

**Mutability** [observed]. `MutabilityLevel` has three levels: open, extendable, locked. Along a closure the highest
level wins, "tighten, never loosen" (ADR-0012 d3, ADR-0063 D3). The refusals are:

- `409 governance_policy_violation` at registration;
- `override_not_permitted`, which a read answers as **`500`** (`layer-merge.feature` l.494).

**Evidence**: `LayerMergeTest`, `RequiredFloorTest`, `PerPackPolicyTest`, `layer-merge.feature`,
`pack-write-refusals.feature`.

### 3.6 Selection and in-force resolution

**Writes** [observed]. `ActivationSelectionService.select` (`:87-108`) runs as follows:

1. `If-Match` is checked: `428` when it is missing, `412` when it is stale.
2. One pack session is opened, and the path id must be held.
3. `ActivationWrites.current` drops stale ids and unheld pins.
4. `CascadeRules.planSelect` walks the relations `requires`, `suggests`, `refines`, `scope`, `instantiates` and
   `enhances` (`CascadeRules.java:65-71`). The walk is a 0-1 BFS layered by `suggests` hops, with `depth` bounding
   only those hops. A mission type's steps are crossed like `requires`. `specializes_from` ancestors pass only their
   `requires` and `scope` (`Reachability.java:268-355`).
5. `applySelect` writes everything reached into `selected`, with no provenance.
6. The commit runs `DocumentRules.checkWrite`, then `requireComposable` (`422 prompt_slot_missing`), then a
   compare-and-set.

Neither a preset write nor a full `PUT` cascades.

**Reads** [observed]:

1. `EffectiveSet.queryOf(document)` (`A/domain/EffectiveSet.java:316`) builds
   `InForceQuery(selected, deactivated, languages, pins)` from the stored document alone.
2. `InForceResolution.Model.solve()` (`P/domain/InForceResolution.java:252`) computes:
   - **candidates** (`base()`, `:166-180`): selected, not denied and `request.admits(languages)`, **plus every
     locked artifact**;
   - **override hiding** (transitive, and only for an open target);
   - **the requirement fixed point** (`step()`, `:350-362`): the floor is added unless an in-force overrider
     satisfies it, with **no language check**;
   - **pruning** of enhancers and mission-type bindings;
   - **withdrawn-override rounds**: an unstable answer, or an override cycle, refuses `pack_unreadable`.
3. `reasonOf` (`:478-497`) gives the first matching reason:
   - in force: `locked`, `required`, `selected`;
   - out of force: `mission_type_not_in_force`, `enhanced_target_not_in_force`, `language_filtered`, `deactivated`,
     `overridden`, `not_selected`.

**Pure** [observed]: `InForceResolution` (its Javadoc says it "reads only its arguments"), `LayerMerge`,
`CascadeRules`, `Reachability`, `EffectiveSet`.

**Evidence**: `InForceResolutionTest`, `InForceResolutionPropertyTest`, the seven `CascadeRules*Test` classes,
`ReachabilityDepthTest`, `activation-cascade-depth.feature`, `effective-reads.feature`; ADR-0059 (amendments A3 to
A5), ADR-0020.

### 3.7 Activation identity, lifecycle and revision handling

**Identity** [observed]:

- `ActivationId` has the grammar `[A-Za-z0-9][A-Za-z0-9-]{0,63}`.
- `POST` mints a ULID from `Clock.systemUTC()` and `SecureRandom`. This is the **only non-deterministic step** in
  the machinery.
- `PUT` takes an id the client chooses.

**Revision** [observed]:

- `Revision.of` is a `sha256:` digest of the RFC 8785 (JCS) bytes of the document. It is the write `ETag`.
- A read's tag digests the representation, the revision and the closure fingerprint (`EffectiveTag`).

**Lifecycle** [observed]:

- `create`;
- `put`: `If-None-Match: *` creates only; `If-Match` makes the write conditional; with neither, the last writer
  wins;
- `delete`.

**Storage** [observed]. `FileActivationRepository` writes `<root>/<id>/activation.json` through a temporary file, a
`force` and an atomic move. Its locks are per id and per process.

**Pins** [observed]. `version_not_held` is refused on create. Other writes drop the pin into `droppedPins`, and reads
report `pinNotHeld`.

**`governanceFingerprint`** [observed] is `ClosureSnapshot.closureFingerprint()`, the digest of the closure's packs.
It is **not** a digest of the in-force set.

**`activationsAffected`** [observed]. `ActivationImpactAdapter.activationsAffected` (`:71`) re-resolves each stored
activation over the closure before and after the change. It names an activation only when the in-force set or an
item's pack, level or policy changes. So a change to content alone names nothing (A1 G5's mechanism).

**Evidence**: `ActivationServiceTest`, `ActivationServiceRaceTest`, the six `FileActivationRepository*Test` classes,
`RevisionTest`, `activation-register.feature`; ADR-0020 D3 and D6, ADR-0084, ADR-0085.

### 3.8 Operational resolution: the action context and the step prompt

**Context** [observed]. The path is `getEffectiveActionContext` (`ActivationController.java:198`) →
`EffectiveReadService.actionContext` (`:594`) → `ClosureViewSession.actionContext` (`:143`) →
`ActionContextWalk.walkEffective` (`P/application/ActionContextWalk.java:436`). It runs:

1. `requireAction(mt, action)` refuses `404 mission_type_not_found` or `action_not_found` *before* the ETag check.
2. If the mission type is not in force, the answer is **empty, not refused**.
3. **Pass ACTION**, from `action:<mt>/<a>`:
   - `scope`, one hop;
   - `requires`, transitive;
   - `suggests` for `depth` hops (0 or 1; 2 is `400`);
   - the `requires` of what was suggested;
   - `vocabulary`, one hop.
4. **Pass MISSION_TYPE**: the in-force directives, tactics and paradigms the mission type scopes.
5. **Pass PROJECT**: the in-force directives, tactics and paradigms that no action and no mission type scopes
   (`isProjectWide`).
6. Out-of-force nodes are neither listed nor walked through.
7. Each entry gets its enhancers, its suggestion candidates (with `when` and `reason`, for `suggests` only) and the
   tensions in force.

**Inputs** [observed]: `missionType`, `action` and `depth` from the request; `languages`, `selected` and `deactivated`
from the stored document. There is **no role, actor, framework or other environment input**.

**Prompt** [observed]. The step prompt read gives the same `404`s, then `409 mission_type_not_in_force`, then
`prompt_slot_missing`.

**Pure**: the walk over the merged `EdgeIndex`. **Persistence**: the step prompt's companion bytes.

**Evidence**: `ActionContextWalkTest`, `EffectivePromptDeterminismTest`, `effective-context-scoping.feature`,
`effective-graph-and-context.feature`, `effective-step-prompt.feature`; ADR-0018, ADR-0066.

### 3.9 Profile selection and specialization

**Entry** [observed]: `selectAgentProfile` (`EffectiveAgentProfilesController.java:94`) and
`selectAgentProfileForStep` (`:111`). Both build a `SelectionContext(language, framework)` from the query and call
`ProfileSelection.select` (`PR/domain/selection/ProfileSelection.java:54`).

**The ten steps** [observed, and documented in the contract at
`paths/activations_activationId_roles_role_profile-selection.yaml:16-58`]:

1. `generic` is refused, and `operator` never falls back.
2. A role pin keeps the pinned profile and its in-force specializations.
3. A human-performed profile stays only for `operator`, or when it is pinned.
4. Role fit: the role is the profile's primary or one of its alt-roles.
5. **Environment fit.** Only a specialization (an in-force `specializes_from` depth above 0) that declares
   languages or frameworks and is not pinned is judged.
   - It must not contradict any dimension asked, and must match at least one.
   - With nothing asked, such a specialization drops out.
6. Tier: primary beats alt.
7. Depth: the longest in-force chain.
8. `routing-priority` (default 50).
9. Ties are all returned.
10. Otherwise the fallback in force, or else `404 no_profile_matched`.

**Effective profile** [observed] (`ClosureView.resolvedProfile`, `:815-835`):

1. Take the chain of in-force ancestors.
2. Merge each profile with its in-force enhancers.
3. Fold the chain from root to leaf, replacing field by field. A drop is `500 profile_enhancement_drops_field`.

**Unread dimensions** [observed]. `SpecializationContext` also declares `filePatterns`, `domainKeywords`,
`writingStyle` and `complexityPreference` (`PR/domain/SpecializationContext.java:9-14`). Selection reads none of
them.

**Evidence**: `ProfileSelectionTest`, `profile-selection.feature`, `step-profile-selection.feature`; ADR-0032,
ADR-0068, ADR-0069, ADR-0078. Experiments X3 and X7 (section 5).

### 3.10 Relationship traversal and explanation

What each read carries [observed]:

| Read | Explanation it carries | What it drops |
| --- | --- | --- |
| Effective list, effective artifact | `state`, `reason` (nine tokens), `required`, `satisfiedBy`, `policy`, `level` | Who selected it; whether it was cascaded |
| Action context | Per item: `appliesThrough` (action, mission type or project), `reason`, a suggestion marker. Suggestion candidates carry `when` and `reason`. Tensions | `relation`, `via` and `hops`, which the walk computes and `ClosureViewSession.contextOf` (`:403-420`) drops. Edge words on non-suggestion edges (X5: 0 of 10 items carry edge words) |
| Profile governance entries (`EffectiveGovernanceEntry`) | `relation`, `via`, `hops`, and `when` and `reason` for every relation | — |
| Effective graph | Edges between in-force nodes. **Tension** edges carry `when`, `reason` and `reconciledBy` | Words on every other edge; applied overrides |
| References | `reference`, `relation`, `holdingPack`, `urn` | Edge words |
| Skipped report | Buckets: denied, overridden, language-filtered, not selected, pins not held, and so on | **No bucket for an unmet `requires`** |

### 3.11 Neutral answers and rendered guidance

- **Charter does not render** [observed; documented in `EffectiveStepPrompt.yaml:5-8`: "The charter serves it and
  does not render"]. The prompt read returns the stored text verbatim and the slots in declaration order, with their
  fragments ordered by level, then pack name, then enhancement id. It also returns diagnostics such as
  `prompt_slot_not_empty`.
- Everything else is neutral data: envelopes, links and artifact bodies as stored.
- **The model recommendation** [observed] is a deterministic ranking. It works in exact `BigDecimal`, orders by rank
  descending and then model id, and lets a tier flag a model but never hide one (`routing/…/Ranker.java`). It is
  advisory (ADR-0080 d4).

[interpretation] This matches the Architect's boundary: Charter answers with structure and stored text, and the
consumer, through Harness Adaptation, renders and judges.

## 4. Determinism map

| Capability | Pure deterministic core | Persistence | Transport | Deployment |
| --- | --- | --- | --- | --- |
| Registration | `PackRulesets`, `GraphBinding`, `kernel.validation` | Inspector, `PackCommitStore`, store | `202` and polling, `If-Match`, `413` | Registration and source switches, `git`, locks per JVM, `Clock` |
| Graph construction | Reader (over text), binder, `GraphRules` | Locating the files | — | — |
| Node and edge semantics | `RelationType`, `Relationship`, `RelationRules`, `EdgeIndexRules` | — | — | — |
| Closure | `PackCompositionResolver`, `PackRulesets.references`, `CaseOnlyRules` | Descriptor reads; `ConsistentRead` retries | problem+json | — |
| Layer merge and integrity | `LayerMerge`, `RequiredFloor`, `PerPackPolicy`, `MutabilityLevel` | `PackMutabilityPolicy` reads the closure | — | — |
| Selection and in-force | `CascadeRules`, `Reachability`, `InForceResolution`, `EffectiveSet` | Register, pack session | `If-Match`/`ETag`, cursors | — |
| Identity and revision | `Revision` (JCS digest), `DocumentRules`, `StaleIds` | `FileActivationRepository` | Conditional writes in the application service | **The ULID mint (clock, random)** |
| Operational resolution | `ActionContextWalk` over `EdgeIndex` | Step prompt bytes | ETag order | — |
| Profile selection | `ProfileSelection`, the profile fold | — | Query parameters | — |
| Traversal and explanation | Walkers, `GraphProjection` | — | — | — |
| Answers and guidance | `EffectivePrompt`, `Ranker` | — | — | — |

```mermaid
flowchart LR
  subgraph IO["Persistence and transport (adapters)"]
    H[HTTP: ETag, If-Match, paging, problem+json]
    REG[(Activation register)]
    STORE[(Pack store)]
  end
  subgraph Pure["Pure deterministic core"]
    Q["queryOf(document)"]
    CMP[composeRooted]
    M[LayerMerge.attempt / floorOf]
    IFR[InForceResolution.resolve]
    W[ActionContextWalk / GovernanceWalk]
    PSel[ProfileSelection.select]
    RK[Ranker]
    ES["EffectiveSet.of / EffectiveContext.of"]
  end
  H --> REG --> Q
  H --> STORE --> CMP --> M --> IFR --> ES
  Q --> IFR
  IFR --> W --> ES
  IFR --> PSel
  IFR --> RK
  ES --> H
```

[interpretation] Resolution could run as a library over a pack directory and an activation document. `pack-doctor`
already runs composition and validation that way. Four caveats:

- the input is the stored document **after the cascade**;
- "packs" means the version the store holds;
- the closure fingerprint is the store's digest, not a content-addressed name of the inputs;
- only the activation id mint is non-deterministic.

## 5. Experiments

**Setup** [observed]:

- the jar above;
- a configuration root holding all six of Charter's example packs (`built-in`, `org-alt`, `org-base`,
  `org-mandate`, `project`, `tensions`, from `service/packs/src/testFixtures/resources/example-packs/`);
- loopback, port 0, a random token, launched under `env -i`.

The script is in the appendix.

| # | Question | Result [observed] |
| --- | --- | --- |
| X0 | Does the closure refuse a missing dependency? | With only `built-in`, `org-base` and `project` configured, `GET /offering` answered `500 pack_dependency_unknown`, naming the missing pack |
| X1 | A baseline activation | `POST /activations {"schemaVersion":2,"packs":[{"packId":"built-in"}]}`, then `PUT …/presets/default` (`If-Match: *`, body `{}`) → `200`; 18 artifacts in force |
| X2 | Is activity-level resolution recipe-bound? | `software-dev/implement` → `200`, 10 artifacts; `software-dev/review` → `200`, 8; `software-dev/analyze-cobol` → `404 action_not_found`; `book/draft-chapter` → `404 mission_type_not_found` |
| X3 | Can the actor and the environment change per request, with the activation fixed? | `roles/implementer/profile-selection`, with no parameter and with `language=java`, `python`, `cobol` or `framework=spring` → `java-jenny` every time. `reviewer` and `writer` → `generic-agent` (fallback) |
| X4 | Where does the language filter live? | New activations with the same preset: `languages` unset → 18; `["java"]` → 18; `["python"]` → 17; `[]` → 17. A request parameter `?language=python` on the list changed nothing (18): there is none |
| X5 | What explanation does the context carry? | Top-level keys: `action`, `activationId`, `artifacts`, `enhancements`, `governanceFingerprint`, `missionType`, `revision`, `skipped`, `tensions`. Per item: `kind`, `artifactId`, `packId`, `level`, `state`, `required`, `policy`, `reason`, `appliesThrough`. 0 of 10 items carry edge words |
| X6 | Determinism | Two identical reads gave the same `ETag` |
| X7 | Why did X3 ignore the language? | `java-jenny` is in force, but its parent `implementer-ivan` is not, so its in-force depth is 0 and it is never judged for fit. After `PUT …/selections/agent_profile/implementer-ivan` on **the same activation**: no parameter → `implementer-ivan`; `language=java` → `java-jenny`; `language=python` → `implementer-ivan`; `language=cobol` → `implementer-ivan` |

**What the experiments establish** [interpretation]:

- Actor-level resolution can follow the environment per request without touching the activation, but only for
  specializations whose parent is in force. X7 shows that this rule can surprise: whether a language is honored
  depends on what else was selected.
- Artifact-level applicability (X4) is part of the activation.
- Activity-level resolution (X2) needs an authored recipe.

## 6. Resolution independent of the recipe: the COBOL-to-Java book

**Scenario.** A book undertaking moves through activities: analyzing COBOL, implementing Java, drafting a chapter,
revising it. Its actors change too: an analyst, an implementer, a writer, an editor. The established activation
should not have to change.

| Need | Today [observed] | Gap |
| --- | --- | --- |
| Which guidance is in force for the undertaking | The effective list under one activation | — |
| Which profile acts, given the actor's role and the language at hand | Role profile selection with `language` or `framework` per request | Honored only for specializations whose parent is in force (X7). There is no `domain` or "activity kind" dimension; the declared `domainKeywords` are unread |
| Guidance for "analyze COBOL" or "draft a chapter" | Only through `mission-types/{mt}/actions/{a}/context`, which needs a mission type and an action node | No mission type is authored for the book, so the read answers `404` (X2) |
| Language-specific guidance that differs between activities (COBOL analysis, then Java) | The `languages` filter on the activation | Changing language means changing the activation (X4), or holding both and filtering nothing |
| Why an item applies | `reason`, `appliesThrough`, governance entries | Edge `when` is not evaluated; edge words are mostly dropped |
| Model choice per activity | `taskType` model recommendation | `taskType` is routing-catalog vocabulary, not a graph node |

```mermaid
sequenceDiagram
  participant Actor as Actor (analyst / implementer / writer)
  participant Ch as Charter (one activation A)
  Note over Ch: Activation A fixed: packs, selected, deactivated, languages
  Actor->>Ch: GET /activations/A/artifacts (what is in force)
  Ch-->>Actor: 200, the same for every activity
  Actor->>Ch: GET /activations/A/roles/analyst/profile-selection?language=cobol
  Ch-->>Actor: 200 profile, or fallback (fit judged only below an in-force parent)
  Actor->>Ch: GET /activations/A/mission-types/book/actions/analyze-cobol/context
  Ch-->>Actor: 404 mission_type_not_found (no recipe authored)
  Note over Actor,Ch: Today, activity guidance needs a recipe.<br/>Alternatives in section 9.
```

**Ways to serve the scenario without changing the activation** [recommendation, ranked by least replacement]:

1. **Request-scoped environment facts on the reads that exist.** `queryOf(document)` would merge request facts
   (`language`, `framework`, later `domain` or `activity`) with the document's. The context and list reads would
   take them as query parameters, and their ETags already digest query inputs. The activation stays the record of
   what was *established*; the request states the environment of *this* moment.
2. **An activity-scoped context read that needs no mission type.**
   `GET /activations/{id}/context?activity=&role=&language=…` would run the same three passes. The ACTION pass would
   be replaced by roots chosen by an activity vocabulary node, or by none, leaving the mission-type pass and the
   PROJECT pass. The project-wide pass (`isProjectWide`) already answers "what applies regardless of recipe" today.
3. **A minimal provisional recipe for the book.** A `mission_type` with one action per activity, as delivery plan
   slice M4 already allows ("provisional scaffolding"). It needs no machinery change, but it ties guidance to a
   recipe, which Wayfinder says a recipe must not become: "a recipe, never a prerequisite".

## 7. Supporting E1 without replacing the algorithms

E1 asks for applicable-environment conditions on artifacts and prescriptions. The current algorithms offer these
places [observed, with the recommendation marked]:

| Plug point | Where | What it can carry | What it cannot | Effort [interpretation] |
| --- | --- | --- | --- | --- |
| **P1. A sibling of the language filter** | `InForceRequest.admits` (`InForceRequest.java:58-71`); `MergedClosure` facts the way `LayerMerge.languagesOf` (`:150`) builds languages; a new `reasonOf` row and skipped bucket | A machine-evaluable condition per artifact (domain, lifecycle phase, regulatory regime) that decides *applicability* | Suitability or judgement. And today it would **not** apply to locked or floor items, which bypass the filter | Small and contained: the template exists (`language_filtered`) |
| **P2. Request-scoped facts** | `EffectiveSet.queryOf` gains request inputs; `ContextQuery` and `EffectiveTag` include them | The environment of the moment (activity, language at hand), with the activation fixed | — | Small to medium; contract additions are additive |
| **P3. An evaluable edge condition** | The `ActionContextWalk` engine visits each edge with its words; `Reachability` stops | "This relation holds when …": a conditional `suggests` or `requires` on a walk | The in-force set, because in-force resolution reads no pull edges (ADR-0059 A4). Today's `when` is prose | Medium: a structured `when` grammar, then predicates in two walkers. ADR-0082's single walk would make it one change |
| **P4. Wider profile fit** | `SelectionContext` and `ProfileSelection.fitsContext` (`:104-118`); `SpecializationContext` already declares `domainKeywords` and `filePatterns` | Actor-to-environment fit | Fit for a root profile (depth 0), unless rule 5 changes | Small |
| **P5. Information for judgement, not evaluated** | Artifact bodies (`intent`, `purpose`, `failureModes`, examples), tension words, edge `reason` | Favorable and unfavorable circumstances, forces, benefits and trade-offs, for actors to weigh | Machine evaluation, by design | Serving edge words on more reads (A1 G3) is a small change |

**[recommendation]** A plausible first increment combines **P1 and P2** for one dimension beyond language, with a
small closed vocabulary (for example `domain` or `activity`). It would:

- carry explicit applicability as structure (P1);
- let the moment's environment arrive per request (P2);
- keep every judgement-bearing field as served text (P5).

It touches no resolution algorithm beyond adding a filter row. E1 owns the representation; this record only shows
that the machinery accepts it.

## 8. Functional gaps

| Gap | Evidence | Bearing |
| --- | --- | --- |
| Activity guidance needs a recipe | X2; section 3.8 | Recipe independence (section 6) |
| Language applicability is part of the activation | X4; `queryOf` | Activities with different languages need different activations |
| Profile fit is judged only below an in-force parent | X3, X7; contract step 5 | Surprising selections; E1 actor fit |
| Locked and floor items bypass applicability | `InForceResolution.java:166-180, 350-362` | Needs a ruling: can an environment lift an obligation? |
| Edge `when` is never evaluated; edge words mostly not served | Section 3.3; X5 | E1 conditions; actors lose rationale |
| No unmet-`requires` bucket; a cascaded `suggests` becomes `selected` with no provenance | Sections 3.6, 3.10 | Three-state answers and force per item (Wayfinder) |
| `relation`, `via` and `hops` computed but dropped from the HTTP context | `ClosureViewSession.java:403-420` | Cheap explanation win |
| `governanceFingerprint` digests the closure, not the in-force set; `activationsAffected` is empty for a content-only change | Section 3.7 | Change notices; provenance |
| One version of each pack held, so pins are not honored | Section 3.7; ADR-0085 d2 | Revision uptake |
| Graph pair uniqueness not enforced for authored documents | Section 3.3 (A2 D7) | Integrity |
| `SpecializationContext` declares four unread dimensions | Section 3.9 | Ready slot for E1 and actor fit, or remove |

## 9. Evolutionary alternatives

| Alternative | What changes | Keeps | Risks [interpretation] |
| --- | --- | --- | --- |
| **E2-a. Extend in place** (P1, P2, P4, plus serving the words already held) | New filter dimensions; request facts; edge words on more reads; `relation`, `via` and `hops` on the context | Every algorithm, the contract shape, the module structure | Applicability logic spreads further across reads unless one policy states it |
| **E2-b. One relation and applicability policy first** (ADR-0082's single walk plus First Light OP-1), then extend | The walkers converge into one engine with one relation × operation table, which becomes the test oracle | The pure core and the contract | Larger first step, but every later condition lands once. It also fixes D1, D4 and the dropped words |
| **E2-c. A resolution library beside the service** | Expose the pure core (compose, merge, in-force, walk, select) as a library or CLI, as `pack-doctor` did for validation | The service as one deployment of it | A second entry point to keep in step; good for offline and harness use, and for determinism tests |
| **E2-d. Recipe-independent context read** (section 6, option 2) | A context keyed by activity or role, not mission type | The mission-type reads | A new contract operation; needs a small vocabulary for activities |

**[recommendation]** Begin with E2-a's P1 and P2 for E1's first dimension, because it is small and proves the
representation. Then schedule E2-b before more relation-specific reads are added. E2-c and E2-d stay optional, to
be decided by E7 (clients) and the scenario evidence.

## 10. Decisions to refer

Each goes to the dispatcher, and from there to the Architect where the authority is the Architect's.

1. **Can an environment condition remove an obligation?** Today locked and required-floor items bypass the language
   filter. Should an E1 condition behave the same (obligations always apply) or be able to scope an obligation?
   This bears on Wayfinder's "suitability does not imply obligation" and on normative force (D-C).
2. **Activation or request?** Should environment facts be part of the activation (what was established) or of the
   request (the moment's environment), or both, with one rule for which wins?
3. **Is a recipe-independent activity read wanted** (E2-d), or should activities stay expressed only through
   authored mission types?
4. **Profile fit rule 5.** Should a language-declaring profile be judged for fit even when its parent is not in
   force? X7 shows the present rule can return a Java specialist for a COBOL request.
5. **Order of work.** Should the single relation and applicability policy (E2-b) come before or after E1's first
   dimension?

## 11. Corrections to earlier records

The tracers' code reading corrects three statements in the
[transfer section](/plans/engineering-notes/charter-transfer-section-2026-12-12/). They are fixed in that page on
this branch:

1. **D.6:** the HTTP action context does **not** carry `relation`, `via` or `hops`; only `appliesThrough`. DIV-105's
   fields belong to the offering walk, which no HTTP operation exposes.
2. **D.7:** profile selection has ten steps (section 3.9), not the five summarized.
3. **D.1:** an archive is registered with **`PUT /packs/{packId}`**. `POST /packs` takes sources. Refusals are not
   only `422`: the mutability gate answers `409`, and a read answers `override_not_permitted` as `500`.

The transfer section also omitted the language filter as an evaluated applicability mechanism, and the bypass for
locked and floor items. Section 3.6 adds both.

## 12. Limits

- The experiments ran on Charter's example packs, not on open-packs content. Counts (18, 17, 10, 8) belong to
  those fixtures.
- The tracers read code without running tests. This session ran no test suite for this record; the earlier triage
  ran three modules green at the same commit.
- The trace confirms First Light A2's relation matrix at the level of code lines, but it did not re-run A2's
  executed evidence.
- The plug-point efforts in section 7 are judgments, not estimates.
- Wayfinder's E1 requirements were not yet available to this record. Section 7 shows capacity, not a design.

## 13. Probes for E1, 2026-12-12

E1 asked for four probes. Their setup:

- the same jar, and copies of the six example packs in a scratch directory (the repository is unchanged);
- three edits to those copies, made only for these probes:
  - `styleguide:aggregate-design-rules` gets `applies_to_languages: [java]` and a `scope` edge from
    `action:software-dev/implement`;
  - `tactic:architectural-gate-non-vacuity` gets `applies_to_languages: [python]` and is made `locked` in
    `policy.yaml`;
- the `default` preset over `built-in`.

The required floor includes `styleguide:boring-code-review` (`[python]`, must-have) and
`toolguide:efficient-local-tooling` (`[shell]`, must-have). The offering accepted the edited copies; configured packs
are not checked against their manifest at read time.

| Item | `languages` unset | `["java"]` | `["cobol"]` |
| --- | --- | --- | --- |
| `aggregate-design-rules` (`[java]`, selected) | active, `selected` | active, `selected` | **inactive, `language_filtered`** |
| `boring-code-review` (`[python]`, floor) | active, `required` | **active, `required`** | **active, `required`** |
| `architectural-gate-non-vacuity` (`[python]`, locked) | active, `locked` | **active, `locked`** | **active, `locked`** |
| `efficient-local-tooling` (`[shell]`, floor) | active, `required` | **active, `required`** | **active, `required`** |
| Implement context | 11 items, including all four | 11 | **10**: `aggregate-design-rules` is absent |
| `skipped.languageFiltered` (context and `/skipped`) | `[]` | `[]` | `[java-jenny, aggregate-design-rules]` |

**What they establish** [observed]:

- **P-a.** A selected artifact that fails the language filter is `inactive` with reason `language_filtered`.
  - The context read lists it only in `skipped.languageFiltered`, never among its items.
  - The same bucket is on `/skipped`.
  - No read exposes the artifact's declared languages beside its state.
- **P-b.** Floor and locked items that fail the filter stay `active`, with reason `required` or `locked`.
  - Nothing on any read says that they fail the language condition: there is no flag and no bucket.
  - A locked item also reports `required: true`.
  - The obligation stands, and the mismatch is silent.
- **P-c.** No third state can be represented today.
  - The states are `active`, `inactive` and `excluded`.
  - The `reason` enum is closed, with nine values.
  - The skipped report has fourteen fixed buckets; none means "undetermined" or "fails a condition but stays
    binding".
  - Notices exist only on registrations (`activationsAffected`).
  - [interpretation] The cheapest carrier is two parts:
    - a new skipped bucket, for example `applicabilityUndetermined`, together with an
      `applicabilityNotMet` bucket for binding items that fail and stay in force;
    - a new `reason` value.

    Both are contract changes. The enums are closed (#133 is the open question about extensible enums), so under
    ADR-0022 this is a 0.x minor with a `### Breaking` entry.
- **P-d** [interpretation]. An `env` query parameter on the effective and context reads:
  - **Contract:** additive. It is a new optional query parameter.
  - **ETag:** the context tag already digests every query input (`EffectiveTag.ContextQuery`). The list tag and its
    cursor binding need the parameter added (`EffectiveReadService` tag rule).
  - **Code:** `EffectiveSet.queryOf` takes request facts beside the document. `InForceRequest` holds a facet map.
  - **Caching:** per-request tags differ, so representations do not collide.
  - **Caveat:** `activationsAffected` resolves documents without any request, so "affected" would mean "under the
    standing facts only".
  - **Effort:** small to medium. It is P2 of section 7.

**The candidate shape on paper** [interpretation]. The artifact carries
`applicability: [{facet: language, any_of: [java]}, {facet: activity, any_of: [implementation, review]}]`. The
request carries `?env=language:cobol&env=activity:analysis`. It would thread through as follows:

1. `CompositionFactsBuilder` reads `applicability` into a facet map per artifact, as it reads `applies_to_languages`
   today (`:284-295`).
2. `LayerMerge` keeps the winner's own conditions, as it does for languages (C18, `:146-165`).
3. `InForceRequest` holds the facts: the document's standing and fixed facets, merged with the request's `env`. A
   request that contradicts a fixed facet is refused.
4. `admits` becomes three-valued per facet: stated and matching is *in*; stated and not matching is *out*; unstated
   is *undetermined*. Across facets, any *out* gives out; otherwise any *undetermined* gives undetermined.
   - Here, `language: cobol` against `[java]` is *out*, so the item is out, whatever the activity.
   - With only `env=activity:implementation`, the item is undetermined.
5. In `candidate()` (`InForceResolution.java:166-180`), *out* gives inactive with a new reason (or the existing
   `language_filtered`, generalized). *Undetermined* gives the new state or reason, and its bucket.
6. Floor and locked items, under E1's position (1), pass through `admits`, unless the adopter fixed the facet.
   - An item scoped out is reported in a bucket, never dropped silently.
   - This replaces the blanket bypass (`base()` `:169`; `step()` `:350-362`), so it changes behavior.
7. `reasonOf` gains a row, and the tags digest `env`.

**A behavior change, not only an addition.** Today, "not stated" admits everything (`admits` returns `true` when the
filter is absent). Treating "unstated" as *undetermined* would change the answers of existing activations that set
no `languages`. That needs a ruling (E1 and the Architect), or a compatibility rule that limits "undetermined" to the
new facets.

## 14. The machinery side of an rc.4 applicable-environment increment

**Basis.** The Architect's steer of 2026-12-12: applicable environments are "a preferred inclusion for rc.4, not an
unconditional release blocker", and the increment must be "not … schema additions without meaningful consumption".
E1 leads the estimate. This section gives only the machinery side. It is an **estimate and a recommendation, not a
plan.**

**What the language field costs today** [observed]. `applies_to_languages` is a per-kind field on five pack schemas:
agent profile, procedure, styleguide, tactic and toolguide. It reaches the code through about 35 main classes: per
kind, a YAML record, a DSO, a binding, a domain type and a DTO. Then it goes through `CompositionFactsBuilder` and
`PackCompositionFacts` into `MergedClosure`. Directives and paradigms have no such field.

**Where the representation lives drives the cost** [interpretation]:

| Representation option | Touches | Effort |
| --- | --- | --- |
| R1. A generic `applicability` field on every kind | About 12 kinds × the 5 layers, plus contract schemas, round-trip fixtures and example packs | Large |
| R2. The field on the kinds that carry languages today, plus `directive` (needed for obligation scenarios) | 6 kinds × 5 layers, plus schemas and fixtures | Medium |
| R3. One pack-level applicability document (URN → conditions) or a graph-node attribute | One schema, one reader, one binding into `MergedClosure`; kinds untouched | Small to medium. Authors keep conditions apart from the artifact, which is E1's and E3's trade-off to judge |

**The increment's parts on the machinery side** [interpretation]:

| Part | Change | Effort |
| --- | --- | --- |
| M-a. Facts | Parse conditions (R1, R2 or R3); carry the winner's conditions through `LayerMerge` the way languages are carried (C18) | See the table above |
| M-b. Evaluation (P1) | `InForceRequest` holds a facet map; `admits` becomes three-valued; `candidate()` and `reasonOf` gain rows | Small. It is pure and covered by property tests |
| M-c. Request facts (P2) | An `env` query parameter on `listEffectiveArtifacts`, `getEffectiveArtifact` and the action context (optionally profile selection); `queryOf(document, env)`; the list tag and cursor include `env` | Small to medium. The contract change is additive |
| M-d. Answer states | New `reason` value(s); skipped buckets `applicabilityUndetermined` and `applicabilityNotMet` (for binding items) | Small code. **The contract change is breaking** (closed enums), so it needs a `### Breaking` 0.x minor entry (ADR-0022) |
| M-e. Considerations for actors | Serve the artifact's conditions and its judgment material (circumstances, forces, trade-offs) on effective reads and the context, as additive fields; serve edge words on the context | Small |
| M-f. Obligations | Floor and locked items through `admits`, unless the facet is fixed (E1's position 1) | Small once ruled. **A behavior change** |
| M-g. Validation | `pack-validation` rules for the condition grammar and the facet vocabulary, so `pack-doctor` checks open-packs content | Small to medium |
| M-h. Scenarios and consumer proof | `@contract` scenarios per rule; one consumer scenario (the COBOL-to-Java book) over example packs, runnable as a script beside M2's read script | Medium |

**Smallest coherent increment** [recommendation, for E1 to accept or change]:

- R2 or R3 for the representation;
- two facets: `language`, which subsumes or maps today's field, and one new facet such as `activity`;
- M-b, M-c, M-d and M-e;
- M-f as ruled;
- M-g;
- M-h with one consumer scenario.

Making "undetermined" apply only to the new facets keeps today's answers for `language` (section 13), unless the
Architect rules otherwise.

[interpretation] Rough machinery effort is about one Mission of five to eight agent-days with R2 or R3, plus the
in-session review. R1 would take roughly half again as long. This excludes the open-packs content (E3) and the
time rulings take.

**Dependencies:**

- E1's representation choice (R1, R2 or R3) and its facet vocabulary;
- rulings on obligation scoping (§10.1) and on the meaning of an unstated fact (§13);
- the canonical-model rule: if `applicability` subsumes `applies_to_languages`, the old field is replaced outright,
  with no reader for both (`charter.md`, "Designing during the rewrite"). That extends the change to open-packs
  content and to profile selection;
- E3's updated artifacts;
- the rc.4 gate (O2) and the paired open-packs release.

**Qualification implications:**

- `verifyAll` must stay green, including:
  - the contract's breaking-change check, which will flag the enum additions (expected; it needs the `### Breaking`
    entry);
  - the whole-pack round trip over example packs, which must carry the new field (ADR-0070);
  - the ArchUnit gate.
- Open-packs must validate with the rc.4 `pack-doctor` at 0 violations, so the M3 pairing.
- `activationsAffected` changes meaning: it is computed under standing facts only.
- The new journey scenario is the evidence of independent utility the steer asks for.
- No mutation testing in the Mission (`charter.md`, "How work lands").

## 15. What the Architect's rulings D1 to D4 mean for the machinery

**The rulings** [approved direction, Architect, 2026-12-12; Wayfinder dispatch record
`2026-12-12-architect-rulings-applicable-environment-semantics.md`]:

- **D1.** Conditions may scope binding obligations. The rulings keep these distinct: applicable, inapplicable,
  undetermined, authorized exception, and unauthorized circumvention. "Inapplicability is not an exemption."
- **D2.** Established and operational information are combined, with no universal tighten-only rule. Refinement,
  contradiction and unauthorized alteration stay distinct.
- **D3.** Undetermined is preserved explicitly and is never silently discarded or assumed.
- **D4.** Established adoption is separate from operational applicability. "Changing activities need not change the
  activation."

The rulings approve no schema, grammar, migration or API change. These rulings settle the decisions of §10.1 and
§10.2.

**The placement they imply** [interpretation]:

| Layer | Answers | Machinery today | Under D1 to D4 |
| --- | --- | --- | --- |
| Adoption | What the established Charter holds in force | `InForceResolution`: selection, floor, locks, overrides, enhancers, bindings | Unchanged. It stays the adoption answer, and applicability does not feed back into it |
| Operational applicability | Whether an adopted item pertains to *this* activity under *these* facts | Only the language filter, which sits **inside** adoption (`candidate()`, `InForceResolution.java:176-180`) | A pure evaluation **after** adoption: `Applicability.evaluate(conditions, facts)` gives applicable, inapplicable or undetermined (with the open facets). It applies to binding items too (D1) |
| Facts | Established facts from the activation; operational facts from the request | `languages` on the document; profile-selection query parameters | Combined (D2). A contradiction is distinguished from a refinement, and how established facts are protected is left open |

**What this settles** [interpretation]. The semantic risk raised for a post-pass (overrides, enhancers, floor
satisfaction, walk-through) dissolves under D4. Those four are **adoption-level** and stay as they are; applicability
only marks adopted items. The context walk keeps walking adopted nodes, and each item carries its applicability
outcome.

**Two consequences to resolve** [interpretation; for E1 and then the Architect]:

1. **An inapplicable overrider still hides its target.** Override hiding is adoption-level. Suppose an organization
   overrides a general directive with a Java-specific variant. In a COBOL activity the variant is inapplicable, yet
   the general directive stays hidden, so nothing applies. The same holds for an enhancement whose enhancer does not
   pertain. Options:
   - (a) accept it, and report it: the overridden target is listed with "overridden by an item that does not
     pertain";
   - (b) evaluate applicability-aware overrides per request, which turns override hiding into an operational
     question.

   (a) keeps D4's separation. (b) blurs it.
2. **The language filter sits in the adoption layer.** Under D4, language is operational. Keeping
   `applies_to_languages` inside `candidate()` for rc.4 (E1's staging option B) is a known inconsistency. A
   language-mismatched advisory item is *not adopted*, while a new-facet mismatch is *adopted but not pertaining*.
   The inconsistency should be recorded as staged, with language moving to the operational layer later. It is
   visible on the wire as `language_filtered` (not in force) versus the new applicability outcome (in force,
   marked).

**The distinctions of D1, against existing mechanisms** [observed / interpretation]:

| D1 distinction | Existing carrier [observed] | Gap [interpretation] |
| --- | --- | --- |
| Applicable obligation | `required` or `locked`, in force | None, once the outcome is `applicable` |
| Inapplicable obligation | None; failing floor and locked items are silently active (§13, P-b) | The outcome `inapplicable` on the item, never a removal |
| Undetermined obligation | None | The outcome `undetermined`, with the open facets named (D3) |
| Authorized exception | Overrides of `open` targets (layer level); denying a required item is refused `409` | No item-level exception with an authority and a reason. A future construct, kept apart from inapplicability |
| Unauthorized circumvention | Locks; `409` on denying a required item; tighten-never-loosen mutability | Charter cannot judge intent. It can refuse a request that **contradicts an established fact** (D2), and it records what was stated |

**Machinery-side preparation** [recommendation, nothing approved]:

- the pure `Applicability` evaluation beside `InForceResolution`, not inside it;
- a facts value combining the document's established facts with the request's operational facts, with a
  contradiction check;
- the per-item outcome carried through `EffectiveSet` and `EffectiveContext`;
- property tests showing that adoption is unchanged by any request facts. That is D4 made testable: for every
  activation and every pair of request facts, the in-force set is the same.

## Appendix: experiment script

The script below reproduces X0 to X7. Change `S` to a scratch directory and pass the jar path as its argument.
Its output is quoted in section 5.

```bash
#!/usr/bin/env bash
set -u
S=/path/to/scratch/e2; R=$S/root; JAR=$1
rm -rf $R; mkdir -p $R/packs
cp -r service/packs/src/testFixtures/resources/example-packs/{built-in,org-alt,org-base,org-mandate,project,tensions} $R/packs/
TOK=$(openssl rand -hex 32)
env -i HOME=$HOME PATH=$PATH LANG=C.UTF-8 TZ=UTC CHARTER_WORKTREE_TOKEN=$TOK java -jar $JAR \
  --configRootLocation=$R --server.address=127.0.0.1 --server.port=0 \
  --spring.config.location=classpath:/application.yaml > $S/svc.log 2>&1 &
PID=$!
for i in $(seq 1 60); do P=$(grep -o 'Tomcat started on port [0-9]*' $S/svc.log | grep -o '[0-9]*$'); [ -n "$P" ] && break; sleep 1; done
B=http://127.0.0.1:$P/api/v1; H="Authorization: Bearer $TOK"
get()  { curl -s -H "$H" "$B$1"; }
code() { curl -s -o /dev/null -w '%{http_code}' -H "$H" "$B$1"; }
mk()   { curl -s -H "$H" -H 'Content-Type: application/json' -X POST -d "$1" $B/activations \
         | python3 -c 'import json,sys; print(json.load(sys.stdin)["activationId"])'; }
preset() { curl -s -o /dev/null -w '%{http_code}' -H "$H" -H 'If-Match: *' -H 'Content-Type: application/json' \
           -d '{}' -X PUT $B/activations/$1/presets/default; }
A=$(mk '{"schemaVersion":2,"packs":[{"packId":"built-in"}]}'); preset $A
# X2: action contexts
for p in software-dev/implement software-dev/review software-dev/analyze-cobol book/draft-chapter; do
  echo "$p $(code /activations/$A/mission-types/${p%/*}/actions/${p#*/}/context)"; done
# X3: role profile selection per request
for qs in "" language=java language=python language=cobol framework=spring; do
  echo "implementer ?$qs $(get "/activations/$A/roles/implementer/profile-selection?$qs")"; done
# X4: the language filter is in the activation
for L in '' '"languages":["java"],' '"languages":["python"],' '"languages":[],'; do
  X=$(mk "{\"schemaVersion\":2,${L}\"packs\":[{\"packId\":\"built-in\"}]}"); preset $X >/dev/null
  echo "$L $(get "/activations/$X/artifacts?state=active")"; done
# X7: select the parent profile on the same activation, then ask again
TAG=$(curl -s -D - -o /dev/null -H "$H" $B/activations/$A | grep -i '^etag' | tr -d '\r' | cut -d' ' -f2)
curl -s -o /dev/null -H "$H" -H "If-Match: $TAG" -H 'Content-Type: application/json' -d '{}' \
  -X PUT $B/activations/$A/selections/agent_profile/implementer-ivan
for qs in "" language=java language=python language=cobol; do
  echo "implementer ?$qs $(get "/activations/$A/roles/implementer/profile-selection?$qs")"; done
kill $PID
```
