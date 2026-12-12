---
okf_version: "0.2"
title: "E4: revised assessment of values, creeds, principles and paradigms, with the book-project interview"
description: Creeds and value judgments reassessed with Principle and Paradigm, the V-B and V-D rulings recorded, and the incremental interview run on the book project.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-values-and-creeds-2026-12-12
  - plans/engineering-notes/e4-book-project-worked-example-2026-12-12
  - plans/engineering-notes/e4-knowledge-composition-2026-12-12
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a4-interview-generation
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0067-paradigms-and-styleguides-state-named-principles
audience:
  - profile: governance-lead
    guidance_text: Read the summary, section 2 (the conceptual assessment the Architect asked for) and section 5 (what still needs a ruling).
  - profile: charter-service-contributor
    guidance_text: Section 3 states what any representation must preserve, without choosing one; section 4 is the interview worked through the book project.
---

# E4: revised assessment of values, creeds, principles and paradigms, with the book-project interview

<!-- cspell:ignore organisation organisational artefact artefacts behaviour behavioural realised realise realises authorised judgement judgements recognise favour -->

**Status: conceptual assessment, not a decision.** This page answers the Architect's afternoon decision sheet of
12 December 2026 (wayfinder `claude/confident-sagan-5q30br` @ `a5a8a42`, part C):

- for V-A and V-C: "Await E4's revised conceptual assessment incorporating Principle, Paradigm and the design
  transfer. Do not prematurely settle representation";
- and: "Recover the earlier incremental interview design, if available, and use it alongside the book-project
  reference scenario".

It builds on the [knowledge and composition findings](/plans/engineering-notes/e4-knowledge-composition-2026-12-12/),
the [book-project worked example](/plans/engineering-notes/e4-book-project-worked-example-2026-12-12/) and K4's design
transfer (`2ae3c03`).

**Labels.** [observed], [documented], [historical], [approved direction], [interpretation] and [recommendation], as in
the earlier E4 notes.

## Summary

1. **Rulings recorded.** V-B and V-D are ruled (section 1). They correct two of E4's earlier recommendations, and the
   earlier pages now point here.
2. **The revised concept: three voices, and principles in the middle.**
   - **The voices.** Authors, adopters and actors each make their own statements. No statement of one voice silently
     becomes another's.
   - **Principles connect values to guidance without numbers.** A principle reflects values. A paradigm collects
     principles and the guidance that realizes them. A creed is a holder's tenets, often adopted principles. Value
     preferences and value assessments are separate statements from the creed.
   - [interpretation] This puts values into the model **qualitatively first**, through principles that authors
     already write, before any number is needed.
3. **V-A, the shape of a creed, revised.** A creed is tenets only. A tenet is either a principle the holder adopts or
   the holder's own statement, and it says what it rests on. Preferences are separate statements. The profile creed is
   the performer's tenets. Section 3 lists the invariants any representation must keep, and no representation is
   chosen.
4. **V-C, where value judgments live, revised.** A value assessment is one form of an attributed intellectual
   statement. Its siblings are D7's considerations and stated relationships such as `tension`. Any carrier must keep
   the attribution, keep the author's statement apart from an assessor's, and never merge, average or overwrite. The
   carrier stays open.
5. **The interview, recovered.**
   - [historical] Wayfinder's own interview (3 to 5 December) was **incremental**: fifteen questions over three days,
     one decision at a time, each with options from "as shipped" through "proportionate variant" to
     "offering-independent". The Architect's directions were kept verbatim, and "No charter is adopted by any answer
     here".
   - [documented] The 3 December design (`discovery-and-elicitation.md`) gives its semantics: three kinds of
     question, six answer kinds, six unanswered states, three presentations, and recommendations without scores.
   - Section 4 runs both through the book project. It shows which steps Charter computes, which an interviewer
     interprets, and which only the human decides.

---

## 1. Rulings V-B and V-D, recorded

Both rulings are pending ADR capture ([#725](https://github.com/spec-kitty/spec-kitty-charter/issues/725)).

| Item | Ruling [approved direction, `a5a8a42` part C] | What changes in E4's pages |
|---|---|---|
| **V-B, what `excludes` does** | "Intellectual incompatibility, organisational preference and established binding exclusion are distinct. Refusal requires a legitimately established binding constraint applicable to the attempted composition, not merely an attributed statement." | E4 had recommended a refusal when an organization states the `excludes`. **That is withdrawn.** An organization's `excludes` is still an attributed statement. It warns. A refusal comes only from a binding constraint that the holder with authority (organization or project) has *established* for this composition through its governance, and that applies to it. Charter's only binding mechanisms today are the preset floor, locks and guards ([observed], knowledge note §2.1). Whether exclusion gets an established form is D-C's question. |
| **V-D, effective preference** | "Specificity may determine an effective preference for the narrowly defined display/calculation policy, provided provenance and tensions remain intelligible. This does not constitute universal governance precedence or permission to override obligations." | Broader than E4 recommended (display and C2): the ruling allows the display and calculation policy, which E4 applies to display and the calculations C2, C8 and, on request, C9. Every overridden statement stays shown with its holder. A difference between holders stays visible as a C6 finding. It never touches force. |

**Three things kept apart under V-B**, using the book's two translation tactics:

| What is said | Who says it | Its effect in Charter |
|---|---|---|
| "Literal and idiomatic translation do not compose in one listing" (an intellectual incompatibility) | the book pack's author | A finding. It warns. |
| "We prefer idiomatic listings" (an organizational preference) | the organization, as a preference | Alignment information (C2). |
| "Listings in this book shall not mix the two" (an established binding exclusion) | the project's authority, established as governance for this activation | Only this may refuse the composition. Its carrier is open (D-C). |

---

## 2. The revised conceptual assessment

### 2.1 What the design transfer adds

[approved direction] K4's transfer, endorsed by the Architect, gives working meanings for these concepts:

- **Value**: what is considered important;
- **Principle**: a foundational proposition guiding reasoning and behavior, expressing the philosophy behind a
  technique;
- **Paradigm**: a collection of principles, directives and supporting material, composed by relationships;
- **Creed**: a formal statement of beliefs or tenets, "distinct from a numerical preference vector";
- **Axiom**: a fundamental truth or constraint, distinct from a chosen principle.

It also says:

- "Adopting a principle does not automatically adopt every derived practice."
- "Preserve authorial position and adopter decisions without silently overwriting either."

[observed] What exists today (knowledge note §4.1):

- principles are ordered fields without identity;
- paradigms compose their guidance either in prose or by `requires`;
- `tests-as-scaffold-not-friction` already states its principles and even names "The desiderata are the value system".

### 2.2 Three voices

[interpretation] Every value-related statement belongs to one of three voices. The distinction already runs through
the rulings: D10 ("authorship and governance authority are distinct"), V-B and V-D.

| Voice | Who | What it may state | What it may not do |
|---|---|---|---|
| **Author** (offering) | a pack's author | principles, paradigms, considerations (D7), relationships (`tension`, `supports`, `excludes`), its own value assessment of its artifacts, its view of force (`enforcement`) | bind an adopter: an author's conviction is not governance authority (K4 §5) |
| **Adopter** (establishment) | an organization or project, under its authority | a creed (tenets, adopted principles), value preferences, assessments of others' artifacts, established obligations and exclusions | silently overwrite an author's statement (K4 §6) |
| **Actor** (consultation) | the human or agent doing the work | request-scoped facts and preferences, and judgment within discretion | override an established obligation (V-D) |

### 2.3 How the concepts connect

```mermaid
flowchart LR
  subgraph Author["Author's voice (offering)"]
    PR[Principle]
    PD[Paradigm]
    G[Directives, tactics, procedures, examples]
    CO[Considerations D7]
    AA[Author's value assessment]
  end
  subgraph Adopter["Adopter's voice (establishment)"]
    CR[Creed: tenets]
    VP[Value preferences]
    AS[Assessor's value assessment]
    OB[Established obligations and exclusions]
  end
  V[Value] 
  AX[Axiom]
  PR -- reflects --> V
  PR -- grounded in --> AX
  PD -- collects --> PR
  PD -- relates to --> G
  G -- carries --> CO
  AA -- about --> G
  AA -- on --> V
  CR -- adopts --> PR
  CR -- states own tenet --> V
  VP -- on --> V
  AS -- about --> G
  OB -- binds --> G
```

*[interpretation] A conceptual map in the sense of the Sense-making model: concepts and what shapes what. These are not
types, edges or storage. "Relates to" is K4's intellectual relationship, not adoption (knowledge note P-2).*

[interpretation] What this changes from E4's earlier design:

1. **Values enter through principles first.**
   - A principle that states which values it reflects is the cheapest and most faithful link between values and
     guidance. It is qualitative, it is authored by the people who hold the philosophy, and it already half-exists
     ("The desiderata are the value system").
   - Numeric impacts remain a later, optional precision. The earlier sequence (prose first, then numbers) holds; this
     names *which* prose.
2. **A creed adopts principles rather than restating them.** If principles can be cited (P-1, option (a)), a project's
   tenet "Behaviour is the contract" can *be* a paradigm's principle, adopted. Adopting a principle does not adopt the
   paradigm's practices; that is K4's point, and the knowledge note shows the cascade must honour it (P-2).
3. **An axiom is a tenet's basis, never a preference.** "A program's observable behavior is fixed by its inputs and
   outputs" is reflected in a tenet. It is never weighted.
4. **Value preferences are not part of a creed.** They are their own statements by a holder, signed and scoped
   (V-D's policy applies to them). This is K4's "distinct from a numerical preference vector".

---

## 3. V-A and V-C: what any representation must preserve

The Architect asked not to settle representation. Instead, these are the **invariants** a later representation must
keep, each traced to its source. The open options are named without choosing between them.

*Identifiers on this page:* CR-1 to CR-6 are creed invariants and VA-1 to VA-6 value-assessment invariants. C1 to C9
are the calculations of the [E4 note](/plans/engineering-notes/e4-values-and-creeds-2026-12-12/) §5. K1, K2, R1 to R3,
V1, V2, F1 and ES1 to ES4 are the capabilities in §4.4. E1 to E5 are the strands.

### 3.1 V-A: creeds

| Invariant | Source |
|---|---|
| CR-1. A creed is a holder's tenets. It carries no number. | K4 §4 table, "Creed … distinct from a numerical preference vector" [approved direction] |
| CR-2. A tenet states its basis (a value, an axiom, or an adopted principle) and may cite what realizes it. | Sense-making: values and axioms are "reflected in" creeds [approved direction, as foundation]; E4 C5 (tenet coverage) |
| CR-3. Adopting a principle into a creed does not adopt the practices related to it. | K4 §5 [approved direction] |
| CR-4. A creed never binds. What must bind is established as an obligation. | D10, V-B [approved direction] |
| CR-5. Organization, project and profile creeds are shown side by side with their holders, never blended. | E4 §3.1 and §3.2; V-D "provenance and tensions remain intelligible" |
| CR-6. A creed's provenance (expressed, inferred and confirmed, default) is kept, and an unconfirmed inference is not a tenet. | ADR-0014 D-4 [documented]; discovery-and-elicitation answer kinds [documented, wayfinder] |

**Options left open:** where an organization or project creed is held; whether tenets cite principles by
`paradigm-id#name` or through a principle identity (P-1); and how a profile creed relates to the designed "ethos".

### 3.2 V-C: value assessments

| Invariant | Source |
|---|---|
| VA-1. A value assessment is an attributed claim about an artifact's effect on a value, with its rationale. The rationale wins over any strength. | ADR-0028 d1 (entries carry a value, a strength and a required rationale) and ADR-0028 Context ("the rationale wins when they disagree"), from the concept session of 2026-10-26 [documented] |
| VA-2. An author's assessment and an assessor's assessment are kept apart, never merged or averaged, and neither overwrites the other. | K4 §5 and §6 [approved direction] |
| VA-3. Absent means unknown; a stated neutral is not unknown. | 8 December direction [approved direction] |
| VA-4. An assessment informs and never refuses; incompatibility is not exclusion. | V-B [approved direction] |
| VA-5. An assessment may hold only under an explicit condition. Value-scoping facets never condition applicability. | E1 FR-5 and FR-19 [observed in E1's design] |
| VA-6. An assessment is never derived by Charter: not from another artifact, not from a tension, not by inference. | #82 operator ruling; D8 [approved direction] |

**Options left open:**

- (a) inside the author's D7 considerations;
- (b) attributed statements any pack may make, as `tension` already allows;
- (c) at establishment, by the holder.

These are not exclusive. [interpretation] VA-2 rules out any carrier that forces an assessor to edit the author's
artifact. The knowledge note's run shows that `enhances` and `overrides` would do exactly that.

---

## 4. The incremental interview, recovered and run on the book project

### 4.1 What was recovered

| Source | What it gives |
|---|---|
| [historical] Wayfinder's interview, `docs/context/architect-interview-2026-12-04-wayfinder-charter.md` | **The incremental practice.** Fifteen questions from 3 to 5 December, one decision each, asked as the work reached it. The options run from "adopt as shipped" through "proportionate variant" to "offering-independent". The answer is the Architect's words, with a "direction given with answer N" kept verbatim. A review of the whole follows, and adoption is separate: "No charter is adopted by any answer here". |
| [documented] Wayfinder's `docs/plans/charter-composition/discovery-and-elicitation.md` (3 December) | **The semantics.** Ask about intentions, not artifacts. Six kinds of answer, of which only a human may author a preference or an adoption. Six unanswered states, none read as assent. Composable fragments with stable ids. One interview, three presentations, no LLM required. Recommendations without scores. |
| [documented] First Light A4 (`a4-interview-generation.md`) | **The responsibility split.** Eight capabilities, each classed deterministic, interpretive or human. Option D (layered): Charter serves deterministic reads; the question set, answers, review and adoption stay with the consumer. |
| [documented] ADR-0014 D-4 | The creed's budget form, provenance per weight, and "No authored question bank". A4 and the 3 December design both flag the conflict with pack fragments (CQ-2). |

### 4.2 The book project, incrementally

The organization adopts Foundation, COBOL, Java and writing material (K4 §9). Each round is asked when the work
reaches it, not all at the start. In each row:

- **Kind** is the answer kind;
- **State** is the unanswered state;
- **Charter (det.)** is what Charter computes deterministically;
- **Human** is what stays with the person.

**Round 1, establishment: purpose, matters, fixed.**

| Q | Question (an intention, not an artifact) | Options | Answer | Kind / state | Charter (det.) | Human |
|---|---|---|---|---|---|---|
| 1.1 | What are you making? | software · publishing · research · mixed | "Mixed: a book with working migrations" | human-expressed | narrows offered guidance by mission scope; lists the packs | — |
| 1.2 | Which languages are involved? | detected: COBOL sources, Java build | "Confirm" | detected, **confirmed** | `languages: [cobol, java]`; I-1 facts | confirmation |
| 1.3 | What matters most in this book? | fidelity · reader comprehension · minimal listings · extensibility · *none ranked* | "Fidelity, then readers; listings small; not frameworks" | human-expressed | becomes **tenets** (CR-1, CR-2) and **preferences** (separate, V-A). E4's C5 shows which tenets nothing realizes | which principles to adopt |
| 1.4 | Who decides adoption? | the author alone · the author and the publisher · not decided yet | "The author; the publisher for anything that carries its name" | human-expressed | nothing: authority is not a composition act (A4 (d)) | yes |
| 1.5 | What is already fixed by the publisher? | — | org pack: client data never in print | organizational constraint (applied, not an answer) | the floor and locks; calculation C4 marks it as bound | — |

**Round 2, when the Java work starts: verification.** The question comes from a testing fragment, asked because 1.2
holds Java.

| Q | Question | Options | Answer | Kind / state | Charter (det.) | Human |
|---|---|---|---|---|---|---|
| 2.1 | How is a migrated listing shown to be right? | (a) test-first as shipped (`DIRECTIVE_034`) · (b) proportionate: show behavioral equivalence, by whatever evidence fits (the book's `BOOK_001`) · (c) offering-independent: the COBOL test deck is the oracle | "(b), and (c) where a test deck exists" | human-expressed, **with direction** kept verbatim | for (b): the `requires` closure of `BOOK_001` and its `refines` to `034`; for each option, what it brings and whether it touches the floor. Recommendation: the paradigm's principles and both rationales, no score | choosing (b) |
| 2.2 | Is test-first expected when writing prose? | yes · no · not decided yet | **deferred** | deferred | 034 is still served in drafting today (knowledge note §2.3). Charter shows the reach path; an I-1 condition would mark it inapplicable | — |

**Round 3, when chapter drafting starts: writing.** The question comes from a writing fragment, asked because the
activity is drafting.

| Q | Question | Options | Answer | Kind / state | Charter (det.) | Human |
|---|---|---|---|---|---|---|
| 3.1 | Who is each chapter for? | COBOL maintainers · Java developers · both, personas · not decided yet | "Both; two personas, no more" | human-expressed, with direction ("two personas" answers `DIRECTIVE_047`'s disadvantage `dis-seg`) | the value-scoping fact `book::readership: [cobol-maintainers, java-developers]`; `047`'s considerations served | — |
| 3.2 | Literal or idiomatic listings? | literal · idiomatic · per chapter · not decided yet | "per chapter" | human-expressed | the `excludes` finding warns when both are in force for one listing (V-B: no refusal without an established exclusion); C7 and C8 per chapter (worked example) | per chapter |
| 3.3 | (inferred) "Likely values traceability: sources are cited in drafts" | confirm · correct · decline | **declined** | inferred, then declined | stays out of the creed (CR-6). A decline is not a "no" | — |

**Review and adoption.**

| Step | Charter (det.) | Interviewer (int.) | Human |
|---|---|---|---|
| Assemble the candidate | the closure, floor, tensions, findings, unmet `requires`, open questions (2.2 deferred, 3.3 declined) and the E4 calculations, **unordered** | drafts a readable whole from the answers, marked as a draft | — |
| Review the whole | — | — | judges whether the whole represents intent, as Wayfinder's review of 5 December did |
| Adopt | records the write against the `governanceFingerprint` inspected (`If-Match`) | — | the act of adoption (CG-4) |

**Re-interview.** When a pack changes, for example a new revision of `DIRECTIVE_034` with an applicability condition:

- Charter can say which answered questions the change touches (deterministic over the record, A4 (h));
- the interviewer asks only those again, incrementally;
- a change notice is still missing (A4 §7).

### 4.3 What the run shows

- [interpretation] **Values and creeds enter the interview as questions about what matters (1.3), not as a budget.**
  The answers become tenets and preferences that the E4 calculations can use. This supports V-A's revision, and
  conflicts with ADR-0014 D-4's 100-point form (DR-1 / V-A).
- [interpretation] **The incremental form is what keeps questions relevant.** A fragment is asked when the activity
  reaches its area (rounds 2 and 3). That is also when the I-1 facts (`activity`) are known, so the interview and
  applicability share their facts.
- [interpretation] **The deterministic part is already mostly available.** Closures, floor, tensions, findings and
  the E4 calculations are deterministic.
- **What is missing:**
  - recorded answer kinds and states, held with the consumer under option D;
  - the reach-path explanation (P-3);
  - cascade provenance (P-2);
  - a decline reason (A3 I-4);
  - a change notice.

---

### 4.4 The Charter capabilities an incremental interview needs (J1)

[approved direction] The Architect's ruling J1 (wayfinder `claude/confident-sagan-5q30br` @ `1cec262`) reads: "The
interaction belongs to a consumer, not necessarily Core. Charter should independently provide the deterministic
knowledge, relationship, value-assessment and establishment capabilities that support an incremental interview. The
historical interview journey is not equivalent to the intended capability."

The walk-through in section 4.2 needs these Charter capabilities. The conversation, the question wording, the answer
records and the adoption act stay with the consumer (A4 option D).

| # | Capability | Used in | Today | Gap and owner |
|---|---|---|---|---|
| K1 | **Offering knowledge, self-described**: purpose, principles, considerations, so an option can be explained in human terms | every question's options; recommendations without scores | **Partly.** Artifact and pack reads serve `intent`, `purpose`, `summary` and `principles` [observed]. I-1 adds considerations (in construction). | No pack- or paradigm-level self-description (CQ-1). Principles cannot be cited (P-1). Owners: E3 and E1. |
| K2 | **Eligibility from stated facts**: which guidance pertains to the work and the activity | 1.1, 1.2, round triggers | **Partly.** Mission and action `scope` with the ownership rule; `languages` [observed]. I-1 facets and the three outcomes, in construction. | Reach from unscoped artifacts (P-3). Owners: E1, and E3 for content. |
| R1 | **Closure of an option**: what an option brings (`requires`), the floor and locks it meets | 2.1 options (a), (b), (c) | **Yes, with caveats.** The cascade's `applied` list on a scratch activation; floor and lock refusals [observed]. | `suggests` counted as adoption (P-2). An unmet `requires` is silent (A4 (e), L7). No non-binding preview operation, so a scratch activation stands in (A4 §7). Owner: E2. |
| R2 | **Conflicts of an option**: tensions, reconcilers, findings | 3.2, review | **Yes for `tension`** [observed]. | `supports` and `excludes` not built; the consequence of `excludes` is ruled (V-B). Owners: E4 design, E2 build. |
| R3 | **Explanation of relationships**: the `when` and `reason` of each edge, and who authored it | every recommendation; review | **Partly.** Kept on tension edges and in pack-scoped reads [observed]. | Dropped from the effective graph; no holding pack there (handed to E2). |
| V1 | **Value knowledge**: a value set, principles' reflected values, attributed value assessments | 1.3; 3.2's trade-off | **No.** A reference calculator only (`scripts/analysis/values/`) [observed]. | V-A and V-C invariants, with the Architect. Owner: E4. |
| V2 | **Deterministic value calculations**: profile, alignment, findings, satisfying set, dominance (C1 to C8), unordered | 3.2 per chapter; review | **No** in the service. Demonstrated by the reference calculator with 22 tests [observed]. | After V1. Owner: E4 design, E2 build. |
| F1 | **Interview fragments as offering content**: stable ids, conditions over facts and answers, links to what each answer affects | rounds 2 and 3 (pack-contributed questions) | **No.** | I-A (ADR-0014 D-4's scope), with the Architect. Ids could reuse glossary term ids (3 December design). |
| ES1 | **Establishment writes bound to what was inspected** | adoption | **Yes.** Activation writes with `If-Match` on the revision and `governanceFingerprint` [observed]. | No actor field (AR-5). |
| ES2 | **Adopter authoring**: an organization or project pack holding its own principles, outcome directives and edges | 2.1 (`BOOK_001`), 1.3 (tenets realized) | **Yes.** Adopter pack plus `putPackRelationship` [observed, knowledge note §3]. | Cross-pack `rejects` refused ([#720](https://github.com/spec-kitty/spec-kitty-charter/issues/720)). |
| ES3 | **Recorded reasons for establishment acts**: why adopted (the cascade path), why declined | 2.1 refinement, 3.3 decline, re-interview | **No.** Every adopted artifact reads `reason: selected`, and an exclusion has no reason [observed]. | P-2; A3 I-4. Owner: E2. |
| ES4 | **Change awareness**: which answered questions an offering revision touches | re-interview | **Partly.** Revisions and ETags on packs and activations [observed]. | No change notice (A4 §7). Owner: E2. |

[interpretation] Of the twelve capabilities:

- three exist (R2 for `tension`, ES1, ES2);
- five exist in part (K1, K2, R1, R3, ES4);
- four do not exist (V1, V2, F1, ES3).

None of the missing ones needs an interviewer inside Charter. Each is deterministic knowledge, a relationship, a value
calculation or an establishment record, which is the boundary J1 sets.

**The organizational learning loop (N2, J8).** [approved direction] N2 broadens synthesis "as an intellectual authoring
capability supporting organizational learning", with organizational and project packs as possible outputs.

[interpretation] The book project shows the loop in small:

- the direction given with answer 2.1 ("equivalence by whatever evidence fits") became the adopter's own outcome
  directive `BOOK_001`, related to the publisher's `DIRECTIVE_034` by `refines`;
- the answer to 1.3 became tenets, citing the principles they adopt.

Capturing a direction is the consumer's interpretive work. Publishing it as an organizational pack is a Charter
capability that exists today (ES2 above). The next interview then offers it as an option. E4's invariants keep the loop
honest: attribution, author against adopter, no silent overwrite.

## 5. What still needs a ruling

These are batched. Each is consequential and comes with a recommendation.

| # | Decision | Why reserved | Recommendation |
|---|---|---|---|
| V-A | The creed's concept, as revised in section 2 and invariants CR-1 to CR-6 | Amends ADR-0014 D-1 and D-4 | Accept the concept and invariants now. Leave the representation to the first consumer that needs it. |
| V-C | Value assessments, as invariants VA-1 to VA-6 | Reinterprets ADR-0028 d1 | Accept the invariants. The carrier stays open between (a), (b) and (c). |
| I-A | Does ADR-0014 D-4's "No authored question bank" cover pack-contributed interview fragments? (CQ-2) | Amends an accepted ruling and decides whether packs may contribute questions | **The creed only.** Fragments are allowed as offering content with stable ids. Charter selects them deterministically, and the interview itself stays with the consumer (A4 option D). |
| P-1 to P-3 | As in the [knowledge note](/plans/engineering-notes/e4-knowledge-composition-2026-12-12/) §6 | — | Unchanged |

V-B and V-D are ruled (section 1).
