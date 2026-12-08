---
title: "First Light: architectural synthesis"
description: Consolidated findings of the four First Light architectural assessments, with responsibility diagrams, the relationship interpretation matrix and the decisions requested.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a1-service-api-adequacy
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a4-interview-generation
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read the findings, the decision requests and the delivery implications; each points to the assessment that holds its evidence.
  - profile: charter-service-contributor
    guidance_text: Read the relationship interpretation matrix and the responsibility diagrams before changing a walker, a read or a relation.
---

# First Light: architectural synthesis

**Status: investigation note, not a decision.** This page consolidates
[A1](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a1-service-api-adequacy/),
[A2](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships/),
[A3](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values/) and
[A4](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a4-interview-generation/), measured against the pinned baseline in the
[brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/) and the needs N1 to N9 in
[Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/). It decides nothing. The
[Charter delivery plan](/plans/charter-delivery-2026-12-01/) remains the planning authority, and no
[decision record](/adr/) is created or amended here.

Labels follow the brief:

| Label | Meaning |
|---|---|
| **[current]** | Current implementation at `80f820fa`, observed or read in source |
| **[intended]** | Intended architecture, per an accepted ADR or architecture page |
| **[historical]** | Historical evidence |
| **[hypothesis]** | Hypothesis |
| **[proposed]** | Proposed change, not authorized |

## 1. Findings

### 1.1 The service is broad for reading and narrow where composition needs it

- **The contract is complete and well built** [current]:
  - all 79 operations on its 71 paths are built;
  - problem+json errors with stable codes;
  - conditional reads and writes;
  - keyset paging, contract-version headers;
  - a registration dry run.

  A conventional tool and an agent can use it without core (A1 Summary, §3.1).
- **Two consumer needs have no carrier anywhere in the API** [current]:
  - referring to guidance whose authoritative home is outside Charter (N4): an `https://` target is refused, and `implemented_by` is refused when authored;
  - structured applicability (N5): `when` is prose and no read filters or explains by it.
- **Two more needs lack their key part** [current]:
  - a decline reason (N3);
  - reads of non-normative resources other than assets (N9): templates and anti-patterns are not served, so `rejects` targets are dead links.

  See A1 §3 and its gap register G1 to G19.
- **Text costs one call per artifact** [current]: an action context of 71 artifacts took 71 more reads, about 20 s, with no batch or embed (A1 G12).

### 1.2 Relations are interpreted per operation, without one shared policy

- **There is no shared policy** [current]. A2 found two walk engines:
  - a generic `GraphWalk` driver, used only by the cascade;
  - the action-context engine, which also serves governance reads.

  Beside them, read-time resolution is a separate fixed-point solver, and every operation hard-codes its own relation set. The "hard relations" set is defined twice. This falls short of the "one walking mechanism" approved in ADR-0082 d2, and the logical model's description of `GraphWalk` is stale (A2 §4.1, D11, D12).
- **The divergences behind the consumer limitations are now explained** [current, with A2's classification]:

| Consumer limitation (consumer evidence) | Mechanism (A2) | A2 classification |
|---|---|---|
| A suggestion becomes binding; cascaded selections are indistinguishable (L7) | The cascade writes every reached target, `suggests` included, into `selected`; the document keeps no provenance (D1) | Mechanism intended; consequence undocumented; representational limitation |
| `refines` does not narrow (L1) | `refines` is only a hard cascade relation; no read merges or narrows (D2) | Divergence from documented meaning; undocumented semantic |
| Reuse caveats lost (L3) | Edge words dropped by the graph, `references` and context reads; kept by governance reads (D3) | Graph intended (ADR-0045 d9, open review item); others undocumented; inconsistent |
| Unmet requirement silent (L7) | No read flags a hard target out of force; `requiredNotInForce` means the floor only (D4) | No-pull intended (ADR-0059 A4); missing diagnostic undocumented, with defect character |
| Locked profile vs its required directive | The same mechanism as D4: the locked `generic-agent` is in force, its required DIRECTIVE_028 is not, and no read flags it | As D4 |
| A parent's requirements selected for a child but not shown as its governance | `specializes_from`: the cascade passes through to the parent's `requires`/`scope`, the governance read filters an out-of-force parent (D5) | Each half intended; combination undocumented |
| An applied override never shows in the graph | The graph keeps in-force nodes only, and an overridden target is out of force (D6) | Intended by rule; undocumented consequence. **Resolves the rc.3-against-main question: identical on both builds** |

- **Further issues** [current]:
  - pair identity is not enforced for edges authored in a fragment (D7);
  - `requires` cycles and dangling `suggests` targets are accepted silently (D8);
  - an anti-pattern in force reads exactly like guidance to follow (D9);
  - `applies` is interpreted by no operation (D10).
- **Outside A2's scope** [current]:
  - `governanceFingerprint` is the digest of the closure's packs, as the source documents and ADR-0085 d5 intends, so activations with different in-force sets can share it [intended]. The open question is only whether a citable digest of the in-force set is also needed [hypothesis].
  - After two unrelated org packs with colliding ids both registered, those packs' own reads answered 500 with an empty body [current, recorded in A2 evidence `07-variants.out`]. A2 also reports a 500 `pack_sibling_conflict` on a third pack's `references` read; that request is not in the recorded evidence, so it is a [hypothesis] to re-run.

### 1.3 Values are designed but absent; tension is built and useful

- **The values half is not built** [current]:
  - The intended creed, value set and per-artifact `impacts` (ADR-0014, ADR-0028) have no representation: the artifact schemas are closed, so a directive carrying `impacts` is refused.
  - They have no content: 0 of 729 artifacts carry value data.
- **The tension half is built and works** [current]. On real open-packs content, 6 tension edges came into force; adding two reconciling artifacts reconciled 4 of them (A3 §2).
- **By design, values explain trade-offs and never select guidance** [intended]. A3 reads this to mean they cannot meet applicability (N5), and that the numeric layer (matrix, ranking) goes beyond any demonstrated need [hypothesis] (A3 §3.3).
- **Tension is the wrong tool for "one rule instead of another"** (DIRECTIVE_032 against the reference case's carry-on stance). Tension assumes both rules stay active. The faithful options are a decline with a reason, a variant chosen by applicability, or a local override (A3 §3.2) [hypothesis: reasoned from the design, not probed against a project pack].
- **Five documentation inconsistencies** in the values area (A3 §4.4).

### 1.4 Nobody owns the interview for an independent consumer

- **The interview is assigned to core.** ADR-0020 gives it to core, and the service states it has no interview model [intended]. With core excluded, the role is empty (A4 §3).
- **Interview generation splits into eight capabilities** (A4 §2) [hypothesis: A4's classification]:
  - **Computable from the graph and metadata once represented:** eligibility, closure, floors, locks, tensions, decline-versus-requirement conflicts, answer states, change detection.
  - **Interpretive:** intention-level questions, options independent of the offering, prose conditions, mapping refinements.
  - **Human:** the answers themselves, authority, judging the whole, adoption.
- **In the reference interview, the shipped artifact as written won in only one question and in part of another; local, narrowed or offering-independent options won the rest** [historical; investigator's reading]. A question set derived only from the offering would anchor.
- **Shipped interview guidance** [current for the quoted text; that it encourages the trial's failure conditions is a hypothesis]:
  - `foundation` `charter.prompt.md:67`: "Inspect the repo quickly to form an initial governance hypothesis";
  - the same prompt, `:161`: the agent normalizes answers;
  - `planning-analysis` `domain-aware-decision-interview.procedure.yaml:16`: "include a recommended answer".

  *(The consumer evidence quoted the second and third of these, but not the hypothesis-first wording at `:67`.)*
- **No allocation prevents synthetic answers or authority substitution by mechanism** [hypothesis] (A4 §6.2). The service sees one worktree bearer token, so it cannot tell an agent from a human [current].

### 1.5 Cross-cutting reading

[hypothesis] The model already expresses most of what the reference case needs. What blocks a faithful,
duplication-free composition is a small set of **interpretation and representation choices**:

- no selection provenance;
- `refines` without a narrowing semantic;
- edge words dropped;
- no unmet-requirement diagnostic;
- no external reference;
- no decline reason;
- applicability in prose.

There is also **one structural debt**: relation semantics scattered across walkers. A single relation-semantics
policy (A2 §4.3 item 1) would make most of these choices explicit and testable in one place. That is a
proposed change and needs a decision, not a conclusion of this note.

## 2. Responsibility diagrams

### 2.1 Current allocation [current]

```mermaid
flowchart LR
  subgraph Human["Human authority"]
    H1[Answers and judgement]
    H2[Ratification and adoption]
  end
  subgraph Consumer["Consumer and its records (e.g. Wayfinder ADR-0001)"]
    C1[Interview: questions, capture, mapping]
    C2[Adoption record, provisional]
    C3[References to own governance, restated locally]
  end
  subgraph Charter["Charter service"]
    S1[Registration and validation]
    S2[Composition: select, deny, replace, override]
    S3[Effective reads: state, reason, appliesThrough, tensions]
    S4[Activation document, live inheritance]
  end
  subgraph Packs["Open Packs"]
    P1[Guidance artifacts and relations]
    P2[Interview guidance: hypothesis-first, recommended answers]
  end
  H1 --> C1
  H2 --> C2
  C1 -->|one write = compose, adopt, activate| S2
  S2 --> S4
  S4 --> S3
  P1 --> S1
  P2 -.->|shapes agent behaviour| C1
  C3 -.->|no external-reference carrier| S2
```

The one activation write composes, adopts and activates at once, and nothing in Charter records
who adopted or why. Adoption evidence lives only in the consumer's records.

### 2.2 Layered allocation, A4 option D [hypothesis, not a proposal]

```mermaid
flowchart LR
  subgraph Human["Human authority"]
    H1[Answers, trade-offs]
    H2[Ratification]
  end
  subgraph Consumer["Consumer and its records"]
    C1[Question set and capture]
    C2[Review of the whole]
    C3[Adoption record]
  end
  subgraph Charter["Charter service: deterministic reads only"]
    S1[Candidate preview: closure, floors, tensions, unmet requires]
    S2[Selection provenance and decline reasons]
    S3[External-reference carrier]
    S4[Change notice per artifact]
  end
  subgraph Packs["Open Packs"]
    P1[Guidance artifacts]
    P2[Option metadata, only where use shows a need]
  end
  H1 --> C1 --> S1
  S1 --> C2 --> H2 --> C3
  C3 -->|activation write| S2
  P1 --> S1
  P2 -.-> C1
  S4 -.-> C1
```

A4's prerequisite table (§7) marks these as needed by every option:

- a candidate preview that puts nothing in force;
- an unmet-requirement marker and selection provenance;
- edge words kept;
- per-artifact change notice;
- faithful selective adoption;
- replacing the shipped interview guidance.

It marks decline reasons and an external-reference carrier as needed by every option except the
consumer-only one (C), which can keep them in its own records.

## 3. Relationship interpretation matrix (condensed)

The full matrix, with source references and executed evidence per cell, is
[A2 §3](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships/). This condensed form shows only the
effect that matters to a consumer [current]:

| Relation | Cascade write | In force at read | Context / governance | Effective graph | Notes |
|---|---|---|---|---|---|
| `requires` | activates target as `selected` | no pull; unmet target silent | context and activation-scoped governance: in-force targets only, an unmet target omitted; pack-scoped governance: listed | kept if both in force, words dropped | cycles accepted |
| `suggests` | activates as `selected` (soft becomes binding) | — | candidate with its words | words dropped | dangling target accepted (DIV-007) |
| `refines` | activates (hard) | no narrowing, no merge | not walked | kept, words dropped | coexists with `requires` on one pair |
| `scope` | activates | — | root of `appliesThrough` | kept | — |
| `instantiates` | walked; template never selected | — | not walked | edge dropped (template not a node) | — |
| `enhances` | activates target | enhancer in force only while a target is | annotated | kept | cycle and grounding rules |
| `overrides` | not followed | hides an open target (listing: `inactive`, reason `overridden`) | target out of force | **never shown once applied** | `overriddenBy` only in the skipped report |
| `specializes_from` | passes through to the parent's `requires`/`scope`; parent not selected | — | governance filters out an out-of-force parent | kept if parent in force | the two walkers disagree (A2 D5) |
| `vocabulary` | ignored | — | one hop | kept | — |
| `rejects` | ignored | anti-pattern in force reads like guidance | not walked | kept, words dropped | no polarity |
| `tension` | ignored | — | `tensions` member | kept **with** words and `reconciledBy` | the only edge with words in the graph |
| `reconciles_tension` | ignored | — | via `reconciledBy` | kept | — |
| `applies` | ignored | — | ignored | kept [hypothesis: never authored] | interpreted by no operation |
| `implemented_by` | — | — | — | — | derived only; refused when authored |

## 4. Decisions requested

These are grouped by who decides. Each states the operational question, the evidence and a
recommendation [proposed]. None is taken by this note.

### 4.1 Architect

| # | Decision | Recommendation | Evidence |
|---|---|---|---|
| AR-1 | **Should Charter carry references to authoritative guidance held outside Charter** (N4)? Today every such reference must be restated locally, which is the duplicate-library pattern the undertaking wants to avoid | Yes, as the first capability candidate for slice M5 | A1 G8; consumer evidence L5 |
| AR-2 | **Faithful selective adoption** (N1, N2): define a narrowing semantic for `refines`, or split bundled offering artifacts, or both | Split the evidenced bundles first (a representation fix); decide `refines` (A2 §4.3 item 6) once that evidence is in | A2 D2; consumer evidence L1 |
| AR-3 | **Interview responsibility for independent consumers:** adopt the layered allocation (A4 option D) as the working direction, with adoption held in the consumer's records | Adopt as a direction to test, not as architecture; no interview engine | A4 §5, §6 |
| AR-4 | **Creed and value elicitation** as a separate, optional layer outside charter composition (A3 D-A) | Yes, as A3 D-A recommends. Any further values work waits for a demonstrated consumer need | A3 §3, §4.5 |
| AR-5 | **Agent and human distinguishability** at the service boundary (one token cannot tell them apart) | Record as an open architectural question; no change now | A4 §6.2; related: A1 G17 (unscoped write power) |

### 4.2 Charter operator (Charter's own records)

| # | Decision | Recommendation | Evidence |
|---|---|---|---|
| OP-1 | **One relation-semantics policy** (relation × operation) and converging the walk engines per ADR-0082 d2 | If approved, a refactoring slice with this matrix as its test oracle, for the plan owner to place | A2 §4.1, §4.3 items 1 and 2 |
| OP-2 | **Unmet-requirement diagnostic** (`requiresNotInForce`) without read-time pull | Add to M5's candidates; operator ruling needed (A2 §4.3 item 3) | A2 D4 |
| OP-3 | **Selection provenance** (`selectedVia` or a cascaded list) | Add to M5's candidates; needs a ruling on the activation document | A2 D1, D5 |
| OP-4 | **Edge words on every relationship-carrying read**, or close ADR-0045 d9's open review item | Rule on d9 | A2 D3 |
| OP-5 | **Applied overrides in the graph**, or document that only the skipped report shows them | Document now; project later if use shows a need | A2 D6 |
| OP-6 | **Pair identity** on the fragment path; retire or interpret `applies` | Enforce or amend the logical model; retire `applies` if no use | A2 D7, D10 |
| OP-7 | **Decline reason** on the activation surface; **list of activations**; **batch text** on context reads; **404 for configured built-in packs** | Decline reason and list as M5 candidates; batch text in M2's scope review; the 404 as a defect fix | A1 G7, G12, G13, G15 |
| OP-8 | **Tension closure by acknowledgement with a reason** (A3 D-C) | M5 candidate | A3 §4.5 |
| OP-9 | **Fingerprint meaning:** the closure digest is intended (ADR-0085 d5); is a separate citable in-force digest needed? | Document the current meaning; decide on an in-force digest only if a consumer needs one | A2 incidental |
| OP-10 | **Documentation drift:** logical model (`GraphWalk`, `applies`, pair identity, values), A1 G18, A3 §4.4 | One docs Op | A1 G18; A2 D12; A3 §4.4 |

### 4.3 Open Packs operator (via its own process)

| # | Decision | Recommendation |
|---|---|---|
| PK-1 | Replace or rescope the shipped interview guidance (hypothesis-first, agent normalization, recommended answers) | Review against the trial's failure modes; no authoring commissioned here |
| PK-2 | Split the evidenced bundled directives (AR-2) | Only after AR-2 |

## 5. Notes for the plan owners (not adopted)

These notes are offered to the owners of the [Charter delivery plan](/plans/charter-delivery-2026-12-01/)
and change nothing in it. Each is phrased as what would follow **if** the related decision is
adopted. Where a note would change a slice's sequencing or acceptance, it says so, because that
would be a change to the plan and needs the plan owner's decision.

| Slice | If adopted |
|---|---|
| **M1** | Nothing from this assessment beyond the quickstart notes in the consumer evidence |
| **M2** | Its acceptance could record that "why an artifact applies" cannot show reuse caveats (D3) or unmet requirements (D4). Batch text (OP-7) could be considered within its existing five reads |
| **M3** | A contract-version check (consumer evidence P4) would be an added acceptance item |
| **M4** | Making M4 wait for the semantics documentation (OP-5, OP-10) and AR-2 would **change its dependency**: the plan has M4 wait only for the Architect's content (plan decision A2). Reviewing transitive obligations with A2's matrix (D1, D4) would be an added acceptance item |
| **M5** | AR-1, OP-2, OP-3, OP-4, OP-7 (decline reason, list of activations), OP-8 and the candidate preview could be added to its known candidates |
| **M6** | AR-5 and PK-1 bear on whichever consumer the plan's decision A1 (D-14) picks |
| **New slice** | OP-1, if approved, would be a new structural slice. Placing it before M5's candidates would avoid adding more relation-specific code first |

## 6. Limits

- One investigator per assessment, without independent review of A1 to A4.
- The scope of each assessment follows its title (see the brief).
- The A4 answer-outcome count is one investigator's reading of the interview record.
- The A3 DIRECTIVE_032 conclusion is reasoned from the design, not probed.
- macOS was not exercised.
- Issue states in A3 come from triage documents, not the live tracker.
