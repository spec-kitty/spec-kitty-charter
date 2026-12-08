---
title: "First Light A4: interview generation and responsibility"
description: Interview generation split into eight capabilities, each classed as computable, interpretive or human judgment, and four allocations of responsibility compared.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0020-offering-and-activations
  - plans/charter-delivery-2026-12-01
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the current behavior at 80f820fa, the evidence behind each finding and which findings need a decision.
  - profile: governance-lead
    guidance_text: Read the summary and the decision requests; the evidence labels say what is observed and what is only intended or hypothesized.
---

# First Light A4: interview generation and responsibility

**Status: investigation note, not a decision.** Part of the [First Light reconnaissance](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/).
Scope, baseline and evidence labels: [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Consolidated reading:
[synthesis](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis/).

Operation First Light, part A4. **Assessment only.** No interview engine is designed or built here.
Nothing was written to any repository checkout. Core (Legacy CLI) is studied only as historical
reference, never as a consumer. No service instance was run for this part: the executed evidence
reused is C4/C5's (C45: section 6 of the details page), which ran its own instance.

## 0. Baseline, tags and how to read citations

| Source | Revision | Role here |
|---|---|---|
| spec-kitty-charter | `80f820fa` | Service contract, ADRs, plans |
| spec-kitty-open-packs | `88c38e6b` | Shipped interview guidance, offering metadata |
| wayfinder | `16bd52ea` | Reference consumer: interview record, design material, ratification |
| spec-kitty (Legacy CLI) | `d7daaf3f29` | HISTORICAL reference only |

Citations are `repo:path:line@sha`, abbreviated `wf:` (wayfinder@16bd52e), `ch:` (spec-kitty-charter@80f820f),
`op:` (spec-kitty-open-packs@88c38e6), `core:` (spec-kitty@d7daaf3f29). Prior First Light evidence is cited as
`C6 §n`, `C45 §n` and `DM-v2 §n` (delivery mapping v2) and is accepted, not re-derived.

Tags:

- **[HISTORICAL-EVIDENCE]** what happened in the trial, the interview or the Legacy CLI.
- **[CURRENT-IMPLEMENTATION]** what the code, contract or shipped content does at the pinned revision.
- **[INTENDED-ARCHITECTURE]** what an accepted record, endorsed direction or candidate design says should hold.
- **[HYPOTHESIS]** the investigator's inference, untested.
- **[PROPOSED-CHANGE]** a prerequisite the investigator name as needed for an option. Not commissioned, not designed.

---

> **Citations.** `DM-v2` is [Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/). `C6` and `C45` are sections 7 and 6 of [Consumer evidence: details](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence-details/); the "C1" rows and the questions Q1 to Q6 are sections 2 and 4 of the same page. Line references such as `C6:104` point into the original working reports and are not retained; use the section instead. `wf:` is the public `spec-kitty/wayfinder` repository at `16bd52ea`, `op:` is `spec-kitty/spec-kitty-open-packs` at `88c38e6b`, and `ch:` is this repository.

## 1. Summary

1. "Interview generation" is eight capabilities, not one (section 2). Only parts of four are deterministic
   over today's metadata: eligibility by mission-type scope and language, obligation closure over `requires`,
   conflict detection (decline versus `requires`, floor, lock, tension), and the state and provenance of
   answers once they are represented. Deriving the question set, mapping refinements to composition and
   reviewing the whole are interpretation; authority allocation and ratification are human judgment
   [HYPOTHESIS grounded in C6 §4 and the Wayfinder record].
2. In Wayfinder's actual interview, the decisive options were mostly **offering-independent or narrowed**
   (rely on existing conventions, proportionate variant, strategic-only DDD, no harness) and 11 of 15 answers
   carried free-text direction [HISTORICAL-EVIDENCE, `wf:docs/context/architect-interview-2026-12-04-wayfinder-charter.md:33-47`; C6 §4].
   A question set derived only from the offering would not have offered most of what was chosen.
3. Charter today allocates the interview to Core and has "no interview model"
   [CURRENT-IMPLEMENTATION, `ch:docs/architecture/offering-and-activation.md:564`; `ch:docs/guides/enforce-org-presets.md:137`],
   and rules out an authored question bank for the creed [`ch:docs/adr/0014-foundational-values-and-creed-rulings.md:83-86`].
   With Core excluded as consumer, the interview is **allocated to nobody** for an independent consumer.
4. Of four allocations evaluated (section 5), the one that fits the current disposition (adoption and
   ratification held in Wayfinder's records, N7) and the evidence is **D: deterministic reads in Charter,
   question set, answers, review and adoption with the consumer and its records, packs optionally carrying
   option metadata later** [HYPOTHESIS]. It is the cheapest to reach because it is close to what Wayfinder
   already did by hand. Its weak points are reproducibility of the question set (CG-7) and agent anchoring,
   which no allocation removes by mechanism alone.
5. Every allocation shares the same Charter-side prerequisites: a non-binding candidate preview, an
   unmet-`requires` marker and cascade provenance, preserved edge reasons, a decline reason, an
   external-reference carrier and a change notice (section 7). These coincide with DM-v2 P6, P7, P9, P10
   and C45 G1.

---

## 2. Capability decomposition and classification

Classes: **Det** = computable from metadata, graph and recorded state, reproducible (CG-7,
`wf:docs/plans/charter-composition/candidate-guarantees.md:39`). **Int** = needs reading prose or a
human's words and producing a labeled interpretation. **Hum** = reserved to the authority holder or
another human; no tool output may stand in for it.

### (a) Deriving the question set

| Part | Class | Wayfinder example | Evidence |
|---|---|---|---|
| Filtering offered guidance by kind of work | Det (narrow) | Documentation and research actions; `scope` edges reach only 120 artifacts (16%) | C6 §2, `C6:104` [CURRENT-IMPLEMENTATION] |
| Filtering by technology | Det on confirmed facts only | Detected `typescript` from `site/` was wrong (F-7) | `wf:docs/research/wayfinder-charter-proposal-trial.md:201` [HISTORICAL-EVIDENCE] |
| Closure-driven follow-ups ("DDD requires these tactical artifacts: keep or decline?") | Det | A9 strategic-only versus the DDD paradigm's `requires` | `wf:docs/research/charter-interview-composition-first-reading.md:64` |
| Conditional follow-ups from `when` | Int | All 428 distinct `when` strings are prose | `C6:101` [CURRENT-IMPLEMENTATION] |
| Organizational constraints shown as fixed | Det | None applied to Wayfinder | CG-6, `candidate-guarantees.md:38` |
| Authoring intention-level questions ("what are you trying to do", "who decides") | Int to author; Det to select once authored | Q12 merge authority and Q15 maintainers have no offering artifact behind them | `wf:...architect-interview-2026-12-04-wayfinder-charter.md:44,47` [HISTORICAL-EVIDENCE] |
| Including offering-independent options ("rely on existing conventions", "covered locally") | Int | Q6 (b), Q11 (b), Q13 (b) were chosen | same, lines 38, 43, 45 |

No question bank exists in any pack (`C6:85`), and Charter rules out an authored one for the creed
(`ch:docs/adr/0014-foundational-values-and-creed-rulings.md:86`). The proposal wants packs to contribute
fragments (`wf:docs/context/charter-composition-proposal.md:94`); CQ-2 records the tension
(`wf:docs/plans/charter-composition/questions-and-approaches.md:30`) [INTENDED-ARCHITECTURE, unresolved].

**Finding [HISTORICAL-EVIDENCE + HYPOTHESIS].** Of Wayfinder's questions 5 to 15, nine named a shipped artifact as
one option (Q6 tactic, Q7 tactics, Q8 DIRECTIVE_032, Q9 DDD, Q10 DIRECTIVE_047, Q11 DIRECTIVE_044, Q13
DIRECTIVE_053, Q14 DIRECTIVE_029, plus the shipped evidence rule behind Q5). The shipped artifact as written was
chosen in Q10 and in part in Q7; elsewhere a local, narrowed or offering-independent option won (the investigator's reading of
lines 37-47). A generator that only enumerates offered artifacts would have anchored the questions to options
the Architect mostly did not take.

### (b) Presenting options with explanations and consequences

| Part | Class | Evidence |
|---|---|---|
| What an option is for (purpose, intent, summary) | Det (render) | ~100% coverage of prose purpose fields (C6 §2); the trial lacked only a renderer (F-2, `trial.md:241`) |
| Obligations an option brings: `requires` closure, governing-preset floor, locks | Det | `requires` closures are small (DDD 16, 045 2) (`C6:229-230`); every `must_have` of any preset in the closure binds (C45 §2, observed) |
| Suggestions it brings | Det but not a review boundary | `requires`+`suggests` closure DDD 161, 044 159 (`C6:231`) |
| Tensions it opens | Det (report) | `GET …/tensions` reports `unreconciled_tension` with resolutions (C45 §2, observed) |
| Conditional obligations (93 `requires` edges with prose `when`) | Int | `C6` §5(e) |
| What an option means *here* (fit, cost, value trade-off) | Int | 0 of 729 artifacts carry `impacts`; trade-off metadata ~1% (C6 §2) |
| Consequences of an offering-independent option | Not computable by Charter | Nothing can name a realization outside Charter (L5; CAS-13, `candidate-guarantees.md:81`) |
| Recommendation | Int, labeled; optional | CG-8 (`candidate-guarantees.md:40`); P-2 shows the steering effect (`trial.md:233-235`) |

### (c) Capturing answers, refinements and unanswered states

| Part | Class | Evidence |
|---|---|---|
| Record kind (human-expressed, detected, inferred, default, constraint, adoption) | Det once represented | `wf:docs/plans/charter-composition/discovery-and-elicitation.md:94-101` [INTENDED-ARCHITECTURE] |
| Six unanswered states | Det once represented | same, lines 118-125 |
| Free-text refinement, kept verbatim | Det (storage) | 11 of 15 answers carried "Direction given with answer N" (`C6:171-174`) |
| That a "human-expressed" answer came from the human | **Hum / identity**, not Det | Trial P-1 (`trial.md:229-232`); one worktree bearer token, hosted login `@WIP` (C45 §1, `C45:35`); `C6:255` |
| Representation: who said it vs who relayed it | Hum (decider) + Det (record both) | `wf:docs/plans/charter-composition/participation-and-authority.md:41,92-93`; interview clarification `architect-interview…md:298` |

Historical contrast [HISTORICAL-EVIDENCE]: the Legacy CLI's model is 11 fixed free-text fields
(`core:src/charter/activation/interview.py:180-218`), with `default_interview` filling packaged defaults
(`:309-345`), org `interview_defaults` pre-filled "only when the key is missing" (`:522-545`), and a regex
alias that maps "code bloat" phrases to DIRECTIVE_039 (`:225-240`). None of it has answer kinds,
unanswered states or provenance.

### (d) Mapping answers to composition

| Answer shape | Class | Composition act | Wayfinder example |
|---|---|---|---|
| Option bound to an artifact id ("adopt 047 as shipped") | Det | select | Q10 |
| Option bound to an exclusion ("do not adopt 053") | Det (exclusion); reason not storable | exclude | Q13; L4 (DM-v2 §2.2) |
| Option "met by our existing convention X" | Int; no carrier | reference outside Charter | Q6 (b) → ADR-0003; L5 |
| Option + proportionality refinement | Int | override, local artifact, or `refines`/`enhances` | Q7, Q8, Q14; P7 (`first-reading.md:68`) |
| Option declining one provision | Int; whole-artifact only | override copy | Q12 vs DIRECTIVE_045 (`first-reading.md:69`) |
| Allocation of authority | Hum; not a composition act at all | — | Q12, Q15, open item 1 of the review (`architect-interview…md:382`) |

The Legacy mapping table (`core:src/charter/activation/synthesizer/interview_mapping.py:1-30`) maps sections to
artifact kinds by key; it shows that a deterministic mapping only exists where the answer field was designed
around an artifact kind [HISTORICAL-EVIDENCE].

### (e) Identifying unresolved choices, conflicts and tensions

| Part | Class | Evidence |
|---|---|---|
| Open, deferred, declined, undecided, clarification-owed | Det over the record (CG-2) | `candidate-guarantees.md:34` |
| Decline intersecting a `requires` closure | Det | A9 vs DDD (`first-reading.md:64`) |
| Deny of a required or locked artifact | Det; the service refuses `409 artifact_required` / `artifact_locked` | C45 §2, observed |
| Unmet `requires` in a composition | Det in principle; **silent today** | L7 (DM-v2 §2.2) |
| Tension between selected artifacts | Det (reported, never refused) | C45 §2 |
| A refinement contradicting the shared text it adapts (A8 vs DIRECTIVE_032) | Int | `first-reading.md:64` |
| Choosing a side of a tension | Hum | CG-8, CAS-7 (`candidate-guarantees.md:65`) |

### (f) Review of the whole proposed composition

| Part | Class | Evidence |
|---|---|---|
| Assembling the candidate, its closure, floor, tensions and the answers behind each item | Det | C45 §1 reads (`artifacts`, `skipped`, `graph`, `tensions`) |
| Drafting the human-readable whole (Wayfinder's page) | Int | `wf:docs/operations/ways-of-working.md` drafted by an agent from answers |
| Judging that the whole faithfully represents intent | Hum | Review of 2026-12-05 changed answers 5 and 14 and set six open items (`architect-interview…md:342-391`); direction §1 "Individual interview answers are inputs, not whole-Charter adoption" (`architect-direction-2026-12-05-charter-undertaking.md:82`) |

### (g) Ratification and adoption record

| Part | Class | Evidence |
|---|---|---|
| The act of adoption | Hum | CG-4 (`candidate-guarantees.md:36`); ratification by the ADR-0001 act at `9408114` (`wf:docs/operations/ways-of-working.md:33-44`) [HISTORICAL-EVIDENCE] |
| Recording who, when, which candidate, against which governance | Det | Charter has no actor field and no history; `If-Match` on the `getActivation` ETag binds a write to the `governanceFingerprint` inspected (C45 §1, `C45:35`, observed) [CURRENT-IMPLEMENTATION] |
| Where the record lives | Unsettled | CQ-9, CQ-23 (`questions-and-approaches.md:37,60`); `wf:docs/research/activation-authority-records.md:41-60,192-205`; disposition: held in Wayfinder's records (`DM-v2:207`) |

### (h) Re-interview on offering change

| Part | Class | Evidence |
|---|---|---|
| Detecting a change that affects the composition | Det | Registration lists `notices.activationsAffected`; pack `PUT`/`DELETE ?dryRun=true` reports floor and lock changes (C45 §2); `governanceFingerprint` is an experimental signal (`ch:docs/plans/open-questions.md:67`) |
| Knowing which answered questions the change touches | Det only if answers are linked to artifact ids and revisions | No answer→artifact relation exists (C6 §5(b)) |
| Deciding whether to reopen a choice, and re-adopting | Hum | Live governance applies at once unless pinned, pin not honored (ADR-0085 d1, d2; DM-v2 L9); ADR-0085 answers open question 35 (`open-questions.md:67`), whose register row on `main` still reads "Open" |

### Classification overview

```mermaid
flowchart LR
  subgraph DET["Deterministic (once represented)"]
    a1["(a) eligibility by scope / confirmed facts"]
    a2["(a) closure-driven follow-ups"]
    b1["(b) render purpose; requires closure; floor; locks; tensions"]
    c1["(c) answer kinds, unanswered states, verbatim storage"]
    d1["(d) id-bound option → select / exclude"]
    e1["(e) open states; decline∩requires; unmet requires; tension report"]
    f1["(f) assemble candidate with provenance"]
    g1["(g) record who/when/what/fingerprint"]
    h1["(h) detect affected composition"]
  end
  subgraph INT["Interpretation (labelled)"]
    a3["(a) author intention questions; offering-independent options; prose when"]
    b2["(b) fit, trade-off, recommendation"]
    d2["(d) refinement → override / local / refines / reference"]
    e2["(e) refinement vs upstream text"]
    f2["(f) draft the readable whole"]
  end
  subgraph HUM["Human judgement"]
    c2["(c) the answer itself; human source"]
    d3["(d) authority allocation"]
    e3["(e) side of a tension"]
    f3["(f) faithfulness of the whole"]
    g2["(g) adoption act"]
    h2["(h) reopen / re-adopt"]
  end
```

---

## 3. Current state of allocation

| Capability | Who holds it today for an independent consumer | Tag |
|---|---|---|
| Interview model, answers, compile | **Core** by Charter's own allocation (`ch:docs/adr/0020-offering-and-activations.md:100,478`; `ch:docs/architecture/offering-and-activation.md:205,564`); "the service has no interview model" (`ch:docs/guides/enforce-org-presets.md:137`) | CURRENT-IMPLEMENTATION |
| Interview guidance shipped to consumers | Open Packs `charter.prompt.md`: form "an initial governance hypothesis" (`op:packs/foundation/missions/software-dev/steps/charter.prompt.md:67`), "The LLM is responsible for structuring and normalizing" (`:161`), canned `--defaults` path (`:54`); `domain-aware-decision-interview`: inspect evidence instead of asking, "include a recommended answer" (`op:packs/planning-analysis/procedures/domain-aware-decision-interview.procedure.yaml:13,16`) | CURRENT-IMPLEMENTATION |
| Composition reads (offering, references, graph, skipped, tensions) | Charter service | CURRENT-IMPLEMENTATION |
| Candidate preview | Nobody; scratch `activationId` workaround, indistinguishable from governance in force (`C45:34`) | CURRENT-IMPLEMENTATION |
| Adoption record | Wayfinder records, provisionally (`DM-v2:45,207`); ratified page (`ways-of-working.md:33-44`) | HISTORICAL-EVIDENCE |
| Creed form | Ruled (ADR-0014 D-4), unbuilt; reaches the API only as a later contract set (`ch:…0014…md:93-99`) | INTENDED-ARCHITECTURE |

With Core excluded as consumer, the interview capability is **unallocated** for Wayfinder. What Wayfinder
actually used was an agent session asking practice-level questions in conversation, the Architect answering in
his own words, source records transcribed into `docs/context/`, an agent-drafted page reviewed as a whole,
and ratification by the ADR-0001 act. No Charter call took part [HISTORICAL-EVIDENCE].

```mermaid
flowchart TB
  subgraph Human["Human authority (Architect)"]
    H1["answers in own words"]
    H2["whole-document review"]
    H3["ratifies via ADR-0001 act"]
  end
  subgraph Agent["Agent session (consumer side)"]
    A1["authors questions + options<br/>(offering-informed, ad hoc)"]
    A2["drafts ways-of-working page"]
  end
  subgraph Records["Wayfinder records"]
    R1["interview source record<br/>docs/context/…"]
    R2["ratified page<br/>docs/operations/ways-of-working.md"]
  end
  subgraph Packs["Open Packs"]
    P1["artifact prose + CRG edges"]
    P2["charter.prompt.md / interview procedure<br/>(evidence-first, recommended answers)"]
  end
  subgraph Charter["Charter service"]
    C1["offering / reference / graph / tensions reads"]
    C2["activation write = compose+adopt+activate"]
    C3["no interview model; no candidate; no adoption record"]
  end
  subgraph Core["Core (Legacy CLI) – excluded"]
    K1["interview + answers.yaml (allocated here by ADR-0020)"]
  end
  P1 -. "read by hand / C1 specimen" .-> A1
  A1 --> H1 --> R1
  R1 --> A2 --> H2 --> H3 --> R2
  P2 -. "not used; would have steered" .-> A1
  C1 -. "not used in the interview" .-> A1
  K1 -. "allocation dead-ends for independent consumers" .-> C2
```

---

## 4. What any allocation must answer

Evaluation criteria, each traceable:

- **Needs N1-N9** (DM-v2 §1).
- **Trial failure modes** named in direction §4 (`architect-direction-2026-12-05-charter-undertaking.md:99`):
  F1 synthetic answers (P-1), F2 skipped questions, F3 assumed technical choices (F-7, F-15), F4 implementation
  anchoring (P-2 and offering-shaped options).
- **Disposition:** proposed state, adoption and ratification stay in Wayfinder's records provisionally (`DM-v2:207`).
- **No duplicate guidance library** (DM-v2 §0).
- **Existing rulings:** ADR-0014 D-4 (no authored question bank, creed scope), ADR-0020 (interview owned by the
  client), proposal §6 "Exact allocation … remain open" (`charter-composition-proposal.md:100`), principle §7
  "The human retains authority over its adoption" (`:104`).

---

## 5. Allocation options

Four options. Each states what each party holds; none is a design of the engine.

### Option A: Charter-hosted interview

Charter holds an interview model: question definitions (or derivation rules), sessions, answer records with
kinds and states, candidate compositions, and possibly the adoption record. Consumers present it (text, form or
conversation, CG-9).

```mermaid
flowchart LR
  subgraph Human
    HA["answers · reviews · adopts"]
  end
  subgraph Consumer["Consumer / harness"]
    CA["presentation only"]
  end
  subgraph Charter["Charter service"]
    S1["question derivation"]
    S2["answer store: kinds, states, provenance"]
    S3["candidate + closure + conflicts"]
    S4["adoption record?"]
    S5["activation"]
  end
  subgraph Packs
    PA["artifacts + edges (+ question hints?)"]
  end
  subgraph Records["Undertaking records"]
    UA["(would mirror or defer to S4)"]
  end
  PA --> S1 --> CA --> HA --> S2 --> S3 --> HA
  HA --> S4 --> S5
  S4 -. "conflicts with disposition (N7)" .-> UA
```

### Option B: Packs carry question and option metadata; a consumer-side interviewer runs it

Packs author interview fragments (questions, permitted answers, conditions, defaults, links to artifacts,
proposal §5). Charter validates and serves them as offering reads plus composition previews. A consumer tool
or harness conducts the interview and keeps answers; adoption sits with the consumer.

```mermaid
flowchart LR
  subgraph Human
    HB["answers · reviews · adopts"]
  end
  subgraph Packs["Open Packs"]
    PB1["artifacts + edges"]
    PB2["interview fragments<br/>(questions, options, conditions)"]
  end
  subgraph Charter["Charter service"]
    SB1["serve fragments (new kind)"]
    SB2["candidate preview / closure / conflicts"]
    SB3["activation (after adoption)"]
  end
  subgraph Consumer["Consumer interviewer (tool or harness)"]
    CB1["assemble + present fragments"]
    CB2["answer store"]
  end
  subgraph Records["Undertaking records"]
    UB["answers · adoption record"]
  end
  PB2 --> SB1 --> CB1 --> HB --> CB2 --> SB2 --> HB
  HB --> UB --> SB3
  PB1 --> SB2
```

### Option C: Consumer only; Charter provides preview and closure reads

The undertaking (or its agent harness) authors its own questions per interview. Charter is consulted only for
reads: artifact text, references, closure, floor, tensions, and a non-binding preview. Answers, review and
adoption stay in the undertaking's records. This is Wayfinder's practice, plus Charter reads.

```mermaid
flowchart LR
  subgraph Human
    HC["answers · reviews · adopts"]
  end
  subgraph Consumer["Undertaking agent / harness"]
    CC1["authors questions per interview"]
    CC2["drafts the whole"]
  end
  subgraph Charter["Charter service"]
    SC1["offering + references + text"]
    SC2["preview / closure / conflicts"]
    SC3["activation (optional, later)"]
  end
  subgraph Records["Undertaking records (ADR-0001)"]
    UC["answer record · ratified page · adoption"]
  end
  subgraph Packs
    PC["artifacts + edges"]
  end
  PC --> SC1 --> CC1 --> HC --> UC
  UC --> CC2 --> SC2 --> HC --> UC
  UC -. "only when transition approved" .-> SC3
```

### Option D: Layered (deterministic reads in Charter; question set and authority with the consumer; pack option metadata later, by evidence)

Charter holds only the deterministic composition reads of section 2 (preview, closure, conflict, change
notice) plus the carriers composition already lacks (decline reason, external reference). The consumer
holds the question set, answers, refinements, review and adoption, in its own records. Packs gain option
metadata (applicability, variants, provision granularity) only where usage shows a recurring choice, not a
question bank. A shared, non-normative description of answer kinds and unanswered states (the
`discovery-and-elicitation` table) keeps presentations consistent across consumers [HYPOTHESIS].

```mermaid
flowchart LR
  subgraph Human["Human authority"]
    HD1["answers (own words)"]
    HD2["whole review"]
    HD3["adoption act"]
  end
  subgraph Consumer["Consumer / harness"]
    CD1["question set (offering-informed + offering-independent options)"]
    CD2["answer record: kinds, states, verbatim refinements"]
    CD3["draft whole + labelled interpretations"]
  end
  subgraph Charter["Charter service (deterministic)"]
    SD1["eligibility · closure · floor · locks · tensions"]
    SD2["candidate preview (not in force)"]
    SD3["decline reason · external reference carriers"]
    SD4["change notice → which items moved"]
    SD5["activation bound to inspected fingerprint"]
  end
  subgraph Packs["Open Packs"]
    PD1["artifacts + edges + reasons"]
    PD2["option metadata only where evidenced (finer artifacts, structured when)"]
  end
  subgraph Records["Undertaking records (provisional N7)"]
    UD["answers · ratification · adoption ref"]
  end
  PD1 --> SD1
  PD2 -.-> CD1
  SD1 --> CD1 --> HD1 --> CD2 --> CD3 --> SD2 --> HD2 --> HD3 --> UD
  UD --> SD5
  SD4 --> CD1
  SD3 --> SD2
```

---

## 6. Evaluation

### 6.1 Against needs N1-N9

Legend: ✔ served by the option given its prerequisites; ◐ partly; ✗ not served or worsened; — not affected.

| Need | A Charter-hosted | B Pack fragments + consumer interviewer | C Consumer only + reads | D Layered |
|---|---|---|---|---|
| N1 select without over-reach | ◐ closure shown; over-reach depends on AD-1, not on the interview | ◐ same | ◐ same | ◐ same; preview makes over-reach visible before adoption |
| N2 adapt; know upstream change | ◐ needs change notice | ◐ | ◐ | ◐ change notice is a named prerequisite (SD4) |
| N3 decline with reason | ✔ if the answer store holds it, but then the reason lives in the interview, not the composition | ◐ | ◐ reason in records only | ✔ reason carrier in composition + answer in records |
| N4 refer to an external home | ✗ an offering-shaped question set cannot offer it unless a carrier exists | ✗ same, fragments are pack-shaped | ✔ the consumer can offer "met by ADR-0003"; ◐ Charter cannot record it | ✔ with the reference carrier (SD3) |
| N5 applicability / proportionality | ◐ only structured `when` makes it Det | ◐ fragments could carry conditions | ◐ prose, judged by the human | ◐ structured `when` added where evidenced |
| N6 inspect transitive obligations | ✔ | ✔ | ✔ if preview read exists | ✔ |
| N7 compose / approve / activate / consume apart | ◐ separates them inside Charter, but contradicts the disposition and the open CQ-9/CQ-23 | ✔ adoption with consumer | ✔ | ✔ |
| N8 consume without Core | ✔ | ◐ each harness needs an interviewer | ✔ | ✔ |
| N9 authoring resources non-normative | — | ✗ risk: fragments become another normative-looking kind | — | — |

### 6.2 Against the trial failure modes

| Failure | A | B | C | D |
|---|---|---|---|---|
| F1 synthetic answers (P-1) | ◐ provenance fields exist, but one worktree bearer token cannot tell agent from human (`C45:35`) | ◐ same, in the consumer | ◐ depends on the agent's discipline and human-written records (Wayfinder quoted the Architect's own words) | ◐ same as C, plus CG-1 kinds; no mechanism authenticates the human in any option |
| F2 skipped questions | ✔ states | ✔ states, for questions that exist | ◐ visible only if the consumer records states | ✔ states recorded by the consumer |
| F3 assumed technical choices | ✔ detected facts marked | ✔ | ◐ | ✔ |
| F4 implementation anchoring | ✗ strongest: question set is the offering's shape; recommendation from the service carries authority | ✗ pack-shaped fragments; pack authors frame the choice | ◐ agent frames the choice (P-2; Q5 took the agent's recommendation and was revised at review, `architect-interview…md:37,364-368`) | ◐ offering-independent options required in the consumer's set; recommendation optional and labeled |

No option prevents authority substitution (trial A-1/A-2, C6 §6) by mechanism; only a human-only answer surface
or an authenticated act would [HYPOTHESIS].

### 6.3 Against the disposition, existing rulings and "no duplicate guidance library"

| Criterion | A | B | C | D |
|---|---|---|---|---|
| Disposition (adoption in Wayfinder records) | ✗ pulls adoption into Charter while CQ-9/CQ-23 are open | ✔ | ✔ | ✔ |
| ADR-0014 D-4 / CQ-2 | ✗ needs the ruling narrowed to the creed or reopened | ✗ fragments are an authored bank (CQ-2) | ✔ nothing authored in Charter | ✔ option metadata is not a question bank; still a boundary to keep |
| ADR-0020 (client owns interview) | ✗ reverses it | ✔ client conducts | ✔ | ✔ |
| One home for knowledge | ✔ questions beside the offering | ✔ | ◐ each undertaking writes question text; options restate practices in summary (Q8 (b) is a local practice statement) | ◐ as C, bounded: explanations come from Charter reads, local text only for genuinely local choices |
| Model expansion | Large: new resources, state machine, identity | Medium: new kind, schema, pack-doctor rules, overlap reconciliation (CQ-12) | Small: reads only | Small to medium: reads plus two carriers already on the M5 list |
| Reproducibility (CG-7) | ✔ | ✔ for fragments; ◐ for the interviewer | ✗ question set is per-session judgment | ◐ Det parts reproducible; question set is not, and is recorded instead |

### 6.4 Reading

[HYPOTHESIS] A is the most deterministic and the least compatible with what exists: it reverses ADR-0020,
needs ADR-0014 D-4 narrowed, preempts CQ-9/CQ-23 against the disposition, and maximizes anchoring, because the
service's question set and recommendation look authoritative. B keeps questions near the guidance but turns
CQ-2 into content work, and in Wayfinder's case its fragments would mostly have offered the options that were
not chosen. C is what worked, but it is reproducible only through its records. D keeps everything
deterministic where section 2 says it can be and leaves interpretation and authority where the evidence put
them. Its cost is that CG-7 holds for composition, not for the question set: the question set is recorded, not
recomputed.

The choice between B and D is not urgent. D's prerequisites are needed by every option, and B can be added
later if several consumers show recurring questions with the same options (proposal §5's
"avoid irrelevant questions" is then testable).

---

## 7. Prerequisites per option

[PROPOSED-CHANGE: named as needed, not designed or commissioned.] Cross-references: A1 (offering and
consumption reads) and A2 (closure and preview reads) of this assessment; DM-v2 §3; C45 §6.

| Prerequisite | A | B | C | D | Existing anchor |
|---|---|---|---|---|---|
| Non-binding candidate preview (what-if activation, or a marked candidate id) | ● | ● | ● | ● | C45 G1, `C45:34,64`; CG-3; CQ-4 → A2 |
| Unmet-`requires` marker and cascade provenance (selected vs cascaded) | ● | ● | ● | ● | DM-v2 P10 (L7) → A2 |
| Edge reasons preserved in the effective graph | ● | ● | ● | ● | DM-v2 P9 (L3) → A1 |
| Decline reason / kind on an exclusion | ● | ● | ○ (records) | ● | DM-v2 P7; CQ-15 |
| External authoritative reference carrier | ● | ● | ○ (records) | ● | DM-v2 P6, AD-3 |
| Change notice for overridden / adopted items; `governanceFingerprint` semantics | ● | ● | ● | ● | DM-v2 P9, P13; open question 35 |
| Faithful selective adoption (finer artifacts or provision selection) | ● | ● | ● | ● | DM-v2 P8, AD-1 |
| Structured `when` on conditional `requires` | ● | ● | ○ | ◐ evidenced only | DM-v2 P11; `C6` §9 hypothesis |
| Answer record schema (kinds, six states, verbatim refinement, decider vs relayer) | in service | in consumer | in records | shared description, consumer-held | `discovery-and-elicitation.md:94-125`; `participation-and-authority.md:92-93` |
| Interview model, sessions, identity of the answering human | ● | — | — | — | Hosted login `@WIP` (`C45:35`) |
| New pack kind for fragments; overlap reconciliation | ○ | ● | — | ○ later | CQ-2, CQ-12 |
| Ruling on ADR-0014 D-4 scope | ● | ● | — | ◐ boundary statement | CQ-2 |
| Reversal or amendment of ADR-0020's interview allocation | ● | — | — | — | `ch:…0020…md:100,478` |
| Superseding the shipped interview guidance (G14) for consumers | ● | ● | ● | ● | `op:…charter.prompt.md:67,161`; `op:…domain-aware-decision-interview.procedure.yaml:13,16` |
| Adoption record location settled (CQ-9, CQ-23, D-13) | ● (blocking) | ○ | ○ | ○ | `activation-authority-records.md:192-205` |

● required · ◐ partly · ○ optional or held elsewhere · — not needed.

The shipped guidance row deserves a note: it is in `foundation` and so ships to every consumer. It tells the
agent to form a hypothesis from the repository, to normalize answers itself and to offer recommended answers,
without separating facts from preferences. Whatever the allocation, that text currently encodes the habits that
produced P-1 and P-2 (C6 §5(a), G14) [CURRENT-IMPLEMENTATION].

---

## 8. Uncertainties and limits

- The count in §2(a) of questions where a shipped artifact was the chosen option is the investigator's reading of the
  interview table; the record gives the chosen option, not its mapping.
- No service instance was run for A4; preview, If-Match binding and dry-run behavior are C45's observations.
- A1 and A2 reports were not available when this was written; cross-references are by topic.
- Whether a "no recommendation" default reduces anchoring (CQ-13) is untested in every option.
- Option D is an allocation hypothesis, not a design; its "shared description" of answer kinds is the
  existing Wayfinder table, whose standing (candidate) is unchanged.
