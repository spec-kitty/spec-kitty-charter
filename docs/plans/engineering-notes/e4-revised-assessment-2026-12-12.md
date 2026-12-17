---
okf_version: "0.2"
title: "E4: revised assessment of values, creeds, principles and paradigms, with the incremental establishment pattern on the book project"
description: Creeds and value judgments reassessed with Principle and Paradigm, the V-B and V-D rulings recorded, and the incremental establishment pattern run on the book project.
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
    guidance_text: Section 3 states what any representation must preserve, without choosing one; section 4 records the historical interview (I17, closed without a design) and runs the incremental establishment pattern through the book project.
---

# E4: revised assessment of values, creeds, principles and paradigms, with the incremental establishment pattern on the book project

<!-- cspell:ignore incentivise realisation unrealised deprioritisation deprioritise deprioritising organisation organisational artefact artefacts behaviour behavioural realised realise realises authorised judgement judgements recognise favour -->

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

1. **Rulings recorded.** V-B and V-D are ruled on 2026-12-12, pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)) (section 1).
   They correct two of E4's earlier recommendations, and the earlier pages now point here.
2. **The revised concept: three voices, and principles in the middle.**
   - **The voices.** Authors, adopters and actors each make their own statements. No statement of one voice silently
     becomes another's.
   - **Principles connect values to guidance without numbers.** A principle reflects values. A paradigm collects
     principles and the guidance that realizes them. A holder's creed holds tenets (beliefs and positions,
     often adopted principles) and value preferences (relative importance or direction). Neither replaces the other.
     Value assessments are separate, attributed statements about artefacts.
   - [interpretation] This puts values into the model **qualitatively first**, through principles that authors
     already write, before any number is needed.
3. **V-A, the shape of a creed, revised (and corrected by the Architect's clarification, section 3.1).** A creed is not
   reducible to numbers, and tenets do not replace value preferences: both are meaningful, and distinct. A tenet is a
   belief or position the holder subscribes to (an adopted principle or the holder's own statement, with what it rests
   on). A value preference states relative importance or direction, possibly under conditions, including what the holder
   is willing to deprioritise. A profile's orientation need not carry numbers.
   Section 3 lists the invariants any representation must keep, and no representation is chosen.
4. **V-C, where value judgments live, revised.** A value assessment is one form of an attributed intellectual
   statement. Its siblings are D7's considerations and stated relationships such as `tension`. Any carrier must keep
   the attribution, keep the author's statement apart from an assessor's, and never merge, average or overwrite. The
   carrier stays open.
5. **The interview: what exists and what was never designed.**
   - [documented, relayed] **The historical value and creed interview, core's "I17 interview instrument", was closed
     without a design** on 2026-07-26, "G3 unreachable, not deferred". Only its constraint survives, as ADR-0014 D-4.
     Section 4.0 gives the sources.
   - [historical] What this page runs instead is the **incremental establishment pattern**: Wayfinder's own interview
     (3 to 5 December), fifteen questions over three days,
     one decision at a time, each with options from "as shipped" through "proportionate variant" to
     "offering-independent". The Architect's directions were kept verbatim, and "No charter is adopted by any answer
     here".
   - [documented] The 3 December design (`discovery-and-elicitation.md`) gives its semantics: three kinds of
     question, six answer kinds, six unanswered states, three presentations, and recommendations without scores.
   - Section 4 runs both through the book project. It shows which steps Charter computes, which an interviewer
     interprets, and which only the human decides.

---

## 1. Rulings V-B and V-D, recorded

Both rulings are pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)).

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
4. **Value preferences sit beside tenets, and neither replaces the other.** A preference is a holder's statement,
   signed and scoped, and V-D's policy applies to it. K4's "distinct from a numerical preference vector" means a creed is
   not *only* numbers. It does not mean numbers are excluded: the Architect's clarification (section 3.1) keeps
   meaningful value preferences, including deprioritisation under particular circumstances.

---

## 3. V-A and V-C: what any representation must preserve

The Architect asked not to settle representation. Instead, these are the **invariants** a later representation must
keep, each traced to its source. The open options are named without choosing between them.

*Identifiers on this page:* CR-1 to CR-8 are creed invariants and VA-1 to VA-6 value-assessment invariants. C1 to C9
are the calculations of the [E4 note](/plans/engineering-notes/e4-values-and-creeds-2026-12-12/) §5. K1, K2, R1 to R3,
V1, V2, F1 and ES1 to ES4 are the capabilities in §4.4. E1 to E5 are the strands.

### 3.1 V-A: creeds

The Architect's clarification of 12 December 2026 (source record below, at CR-1) is approved direction and is not yet
captured in an ADR, so CR-1 and CR-6 to CR-8 are not ADR content until then. On this page, "Architect clarification, §N"
means a section of that clarification, not of this page.

| Invariant | Source |
|---|---|
| CR-1. A creed is not reducible to numbers. A holder's orientation has distinct parts: **tenets** (beliefs and positions the holder subscribes to) and **value preferences** (relative importance or directional preference, possibly conditional, including what the holder will deprioritise under particular circumstances). Neither replaces the other. Numbers support deterministic calculation and comparison, and are never the whole creed. | K4 §4 table; Architect clarification of 12 December 2026, source record wayfinder pull request #36 @ `566406c`, `docs/context/architect-clarification-2026-12-12-ai-assisted-establishment.md` (also verbatim at `claude/confident-sagan-5q30br` @ `973087b`), §4 [approved direction] |
| CR-2. A tenet states its basis (a value, an axiom, or an adopted principle) and may cite what realizes it. | Sense-making: values and axioms are "reflected in" creeds [approved direction, as foundation]; E4 C5 (tenet coverage) |
| CR-3. Adopting a principle into a creed does not adopt the practices related to it. | K4 §5 [approved direction] |
| CR-4. A creed never binds. What must bind is established as an obligation. | D10, V-B [approved direction] |
| CR-5. Organization, project and profile creeds are shown side by side with their holders, never blended. | E4 §3.1 and §3.2; V-D "provenance and tensions remain intelligible" |
| CR-6. Every statement keeps which of these it is: **made directly by the interviewee**; an **interpretation inferred** from their answers; a **recommendation** generated by an interviewing agent; **inherited** organisation or project material; or **confirmed or established** by an appropriately authorised actor. Recommendation, confirmation and establishment stay distinct. An agent may prepare, and where authorised establish, material on behalf of another actor; its contribution and its authority stay intelligible. An AI-generated interpretation never silently becomes a belief attributed to the interviewee, and a creed with no statement from the holder is never presented as the holder's. | Architect clarification of 12 December 2026, source record wayfinder pull request #36 @ `566406c`, `docs/context/architect-clarification-2026-12-12-ai-assisted-establishment.md` (also verbatim at `claude/confident-sagan-5q30br` @ `973087b`), §6 [approved direction]; ADR-0014 D-4; the hardened design's fix 3 [documented, relayed] |
| CR-7. Unknown, neutral, conflicting and deliberately unexpressed preferences are distinct. Agreement is never inferred from the absence of an objection. | Architect clarification of 12 December 2026, source record wayfinder pull request #36 @ `566406c`, `docs/context/architect-clarification-2026-12-12-ai-assisted-establishment.md` (also verbatim at `claude/confident-sagan-5q30br` @ `973087b`), §5 [approved direction] |
| CR-8. A sparse but considered creed is legitimate. Tenet coverage (calculation C5) informs; it never rewards or demands more tenets, and must not incentivise platitudes. | Architect clarification of 12 December 2026, source record wayfinder pull request #36 @ `566406c`, `docs/context/architect-clarification-2026-12-12-ai-assisted-establishment.md` (also verbatim at `claude/confident-sagan-5q30br` @ `973087b`), §5 [approved direction] |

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

## 4. The incremental establishment pattern, run on the book project

### 4.0 The historical value and creed interview (I17): closed without a design

[documented, relayed] The dispatching session read core for this note (spec-kitty `main` @ `c38b45f0`). This note's author could not, as read access to core was not granted to this session:
read access to core was not granted to this session. The findings:

- **I17 was never designed in detail.**
  - `docs/plans/doctrine/manifesto-program-delivery-sequence.md:105` and `:228` read: "I17 interview instrument
    [CLOSED 2026-07-26 — G3 unreachable, not deferred (§10); was: gated on G3 + D-4]".
  - It was estimated at 5 to 10 files, and described as closing "the production-side laundering".
  - Its gate G3, the #2538 experiment rig, does not exist in the repository.
- **The design document has no interview section.** `docs/plans/doctrine/foundational-values-and-creed.md` touches the
  interview in three places only:
  - §0 (line 63): the perturbation probe jitters "the creed weights by the wobble a real interview produces";
  - §7.7: the creed on the charter, with `value_set: <id>` and N weights, each with a rationale, and a three-state
    loader;
  - §13 D-4: "Interview instrument: authored question bank + forced choice, or model-chosen questions?"
- **`docs/plans/3-2-x-milestone-roadmap.md:513`** says closing I14 and I17 removed an "unquantified authoring tail" of
  1,372 to 1,596 cells. It adds the caveat that the conclusion reverses if the rig exists in the operator's
  environment.
- **The archived earlier designs** (`docs/archive/plans/doctrine/`) hold the nearest thing to an interview design:
  - *As proposed*, §3 "Charter creation" (lines 68 to 76), one paragraph of intent: "During charter creation /
    interviewing, a set of LLM-chosen questions can be asked of the operator/team to determine how they rank each of
    the values (again, a normalized score on an easy-to-reason-with scale). This directly results in the capture in
    creed.yaml, which in turn allows the LLM to use the doctrine API to look for artefacts that align with the chosen
    value-importance assignments."
  - *Hardened*, §4 "The interview loop — the sharpest live objection" (lines 438 to 466), the objection:
    - all the axes are virtues, so independent scoring is an acquiescence instrument and yields a near-flat creed;
    - a near-flat creed is inert (r = 0.980 against ignoring it);
    - provenance launders: "the operator ranked 0.8" cannot be told from "the model proposed 0.8 and the operator did
      not object";
    - the elicitation format decides the answer.
  - The hardened fixes, verbatim: "an authored, versioned question bank (the model administers, does not design);
    forced-choice or constant-sum (21 pairwise comparisons, or a 100-point budget across 7 — both make the flat creed
    unreachable); per-weight provenance (source: operator | model-proposed-accepted | default, and refuse to render
    the creed as operator authority when the operator count is zero); and apply the mandatory-negative rule to the
    creed itself — require the operator to name what they are deprioritising, with a rationale."
  - Its §7 item 5 left the choice open as D-4, which Charter's ADR-0014 D-4 then decided.

  **So the historical design is one paragraph of intent, the hardened objection with its fixes, and D-4's decision.
  No question bank and no interview flow was ever authored.**

**What survives is a constraint, not a design.** Charter's ADR-0014 D-4 settles core's §13 D-4: a plain budget form,
100 points, a rationale per value, and the provenance of each weight. Core gives its reason:

> "Model-chosen over N virtues with no budget predictably yields a near-flat creed, the regime in which the creed is
> inert — and nothing records who supplied each weight, so a model's prior can acquire operator provenance."

[recommendation] That reason binds any value or creed interview, including the signed preferences of V-A. An
interview must:

1. never let a model's prior pass as the holder's statement: per-statement provenance (CR-6) is mandatory, and an
   unconfirmed inference is not a statement;
2. resist a near-flat creed. An unstated value stays **unknown** (VA-3), and a deliberately unexpressed one is
   recorded as such (CR-7), never as a weak weight. Forced choice, constant-sum allocation, comparative scenarios and
   explicit deprioritisation are available techniques for when they help, and none is a prescribed procedure
   (Architect clarification, §5). Whether free statement resists flattening as well as a budget does is empirical, and
   stays gated with the I8 probe (#21).

**Compared with this page's walk-through** (section 4.2) and V-A [interpretation, except where marked]:

| Historical element | The establishment pattern and the book walk-through | Status |
|---|---|---|
| Intent: model-chosen questions; the model then finds artefacts that "align with the chosen value-importance assignments" | The consumer's interviewing agent may choose and formulate questions and may assist in finding aligned artefacts. Charter supplies the deterministic offering, relationship, value-assessment and establishment capabilities (C2, C8, closures, findings), and needs no LLM itself. | **Consistent with the intended architecture** (Architect clarification, §1: "Do not remove or constrain these capabilities on the basis of J1 or the deterministic service boundary"). *Corrected:* an earlier revision of this page called it a deliberate departure. The guard is provenance, not exclusion: an agent's recommendation is never an established belief or an adoption (CR-6). |
| Fix 1: an authored, versioned question bank; the model administers and does not design | Question 1.3 is authored. An authored bank is offering content (F1). | **Kept, and widened.** The bank is "a useful addition to the intellectual offering": questions, scenarios and exercises associated with values, principles, paradigms and environmental forces, for human-led, AI-assisted or automated interviews. It is not an exhaustive script, and an interviewing agent may formulate further questions (Architect clarification, §3). Its realisation should reuse existing artefact and relationship mechanisms before any dedicated subsystem. |
| Fix 2: forced choice or constant-sum, so a flat creed is unreachable | Signed preferences, with these techniques available when they help. | **Available, not prescribed** (Architect clarification, §5). Where they are not used, an unstated value stays unknown and a deliberately unexpressed one is recorded as such (CR-7), so flatness shows as *few statements* rather than equal weights. How the techniques compare is the I8 question (#21). |
| Fix 3: provenance per weight, and **refuse to render the creed as operator authority when the operator count is zero** | CR-6, now with five provenance classes and the zero-statement rule. | **Met**, as CR-6 (Architect clarification, §6). |
| Fix 4: the mandatory-negative rule: the operator names what they deprioritise, with a rationale | Question 1.3's answer included "not frameworks", which became Extensible −0.3 with a rationale. #18's deprioritisation statement is the prose form. | **Available, not prescribed.** Explicit deprioritisation is a useful technique, and it must stay expressible, including under particular circumstances (CR-1). It is not a universal step. *Corrected:* an earlier revision recommended always asking for it. |
| The objection itself: virtue axes invite acquiescence | — | Answered by the interview's character, not by a format: see below. |

**What the interview has to elicit, after the Architect's clarification.**

- **Both tenets and value preferences.** The historical design elicited only weights. V-A adds tenets ("what do you hold
  to, and why?"), but they do not replace preferences ("what matters more here, in which direction, and what would you
  give up, and when?"). A creed is not reducible to the numbers, and the numbers stay useful for calculation and
  comparison (CR-1).
- **A developed position, not an extracted one.** The interview "should help the interviewee develop, challenge and
  articulate an informed position", and it is not a fixed questionnaire (Architect clarification, §2). The
  interviewing agent may challenge an answer with a comparative scenario, surface a tension, or propose a reading. Each
  such contribution is recorded as the agent's recommendation or interpretation until the interviewee confirms it
  (CR-6).
- **Acquiescence is answered by the dialogue and by provenance, not by coverage pressure.**
  - A platitude ("we value quality") is challenged in conversation, not counted.
  - Tenet coverage (C5) only informs (CR-8), and a sparse but considered creed is preferred to a long agreeable one.
  - Agreement is never inferred from silence (CR-7).

The incremental establishment pattern below is therefore **not** the historical value and creed interview. It is the
establishment interview Wayfinder practiced, with values and creeds asked about within it (question 1.3). Its
questions are representative, not a script (section 4.5 shows the adaptive character).

### 4.1 What the establishment pattern draws on

| Source | What it gives |
|---|---|
| [historical] Wayfinder's interview, `docs/context/architect-interview-2026-12-04-wayfinder-charter.md` | **The incremental establishment pattern.** Fifteen questions from 3 to 5 December, one decision each, asked as the work reached it. The options run from "adopt as shipped" through "proportionate variant" to "offering-independent". The answer is the Architect's words, with a "direction given with answer N" kept verbatim. A review of the whole follows, and adoption is separate: "No charter is adopted by any answer here". |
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
  The answers become tenets and preferences that the E4 calculations can use. This supports V-A's revision. It
  does not use ADR-0014 D-4's 100-point form, which the Architect's clarification (§5) makes an available technique
  rather than a prescribed one, but it keeps D-4's reason: provenance per statement, and no flat
  creed by default (section 4.0).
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

### 4.4 The Charter capabilities the incremental establishment pattern needs (J1)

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
| F1 | **An authored question bank as offering content**: stable ids, conditions over facts and answers, links to what each answer affects; a useful addition, not an exhaustive script | rounds 2 and 3 (pack-contributed questions) | **No.** | I-A, with the Architect. Reuse existing kinds and relations before any subsystem (Architect clarification, §3): for example, questions as steps of a tactic or procedure, related to the guidance they inform, with glossary term ids as stable question ids. Note that a `suggests` from such an artefact adopts its target on a cascade (P-2). |
| ES1 | **Establishment writes bound to what was inspected** | adoption | **Yes.** Activation writes with `If-Match` on the revision and `governanceFingerprint` [observed]. | No actor field (AR-5). |
| ES2 | **Adopter authoring**: an organization or project pack holding its own principles, outcome directives and edges | 2.1 (`BOOK_001`), 1.3 (tenets realized) | **Yes.** Adopter pack plus `putPackRelationship` [observed, knowledge note §3]. | Cross-pack `rejects` refused ([#720](https://github.com/open-kitty/spec-kitty-charter/issues/720)). |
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

### 4.5 Representative interview scenarios: V-A, I-A, C5, CR-6 and I8 together

[interpretation] These scenarios show the adaptive character the Architect asked for (clarification §2) on the book
project. They are illustrations, not procedures. In each, the consumer's interviewing agent conducts the dialogue and
Charter answers deterministically. Nothing is established until an authorised actor establishes it.

| # | What happens | What it exercises |
|---|---|---|
| IS-1 | **Challenging a position.** The author says "fidelity above everything". The agent poses a comparative scenario: a literal listing that is faithful, but that Java readers cannot follow. The author refines this to "fidelity first, but never at the cost of a listing no reader can follow". The agent records its scenario as a *recommendation* and the refined statement as the author's *direct statement*. | Developmental interview (§2). CR-6: recommendation against direct statement. V-A: the tenet and a conditional preference (fidelity +0.9, reader comprehension +0.8) both come out of one exchange. |
| IS-2 | **A question beyond the bank.** The writing pack's bank has no question about COBOL idioms. Hearing "our readers maintain COBOL", the agent asks whether to explain the PERFORM semantics in prose or only in code. | I-A: the bank is not exhaustive, and the agent formulates further questions (§3). The question and the answer are recorded with their provenance. |
| IS-3 | **Four kinds of absence.** Asked about Extensible, the author says "I'd rather not say yet". The publisher's inherited organisation material states Maintainable +0.5. The author states Maintainable +0.2 for listings. Nobody mentions Environmental. | CR-7: Extensible is *deliberately unexpressed*, Maintainable shows a *conflict* between inherited and direct material (C6 shows it, V-D's display policy applies, nothing is resolved silently), Environmental is *unknown*. CR-6: the publisher's statement is *inherited*. |
| IS-4 | **Conditional deprioritisation.** "When a chapter is a week from its deadline, we deprioritise extensibility further." | CR-1: a preference under particular circumstances, expressed with a value-scoping condition (VA-5, E1's grammar) and never an applicability condition. |
| IS-5 | **An agent's reading, not yet the author's.** From the answers, the agent infers "values traceability". The author has not confirmed it. | CR-6: an *interpretation*, shown as such, never a tenet attributed to the author. If the author never confirms it, the creed carries no such tenet. |
| IS-6 | **A sparse creed.** At the end, the author's creed holds three tenets and four preferences. C5 shows that one tenet is unrealised by the selection. | CR-8: three considered tenets are a legitimate creed. C5 informs the adoption review and asks for nothing more. |
| IS-7 | **Establishment.** The project lead reviews the whole, confirms two tenets and establishes the creed for the book project. | CR-6: confirmation and establishment by an authorised actor are recorded apart from the author's statements and the agent's recommendations (ES1, ES3). |
| IS-8 | **Elicitation by technique.** The author cannot choose between the two idiomatic candidates, so the agent offers a pairwise forced choice between Maintainable and Minimal for listings. | §5: forced choice is used because it helps here, and it is not prescribed. Whether answers elicited this way differ from free statements, and so change C8 and C9, is the I8 question (#21). The record keeps which technique produced each preference, so the probe can compare them. |

## 5. What still needs a ruling

These are batched. Each is consequential and comes with a recommendation.

| # | Decision | Why reserved | Recommendation |
|---|---|---|---|
| V-A | The creed's concept, as revised in section 2 and invariants CR-1 to CR-8 (corrected by the Architect's clarification) | Amends ADR-0014 D-1 and D-4 | Accept the concept and invariants now. Leave the representation and any calculation policy to the first consumer that needs them. |
| V-C | Value assessments, as invariants VA-1 to VA-6 | Reinterprets ADR-0028 d1 | Accept the invariants. The carrier stays open between (a), (b) and (c). |
| I-A | The question bank: the Architect's clarification (§3) settles its *character*: a useful offering, not exhaustive, with agent-formulated questions allowed. Open is its *realisation*. | How the bank is represented, and D-4's "No authored question bank" | Supersede D-4's "No authored question bank" for the bank's existence by ADR; until that ruling, D-4 stands. Prototype the bank with existing kinds (a tactic or procedure whose steps are questions, relations to the guidance it informs, term ids as question ids) before proposing any new kind. |
| P-1 to P-3 | As in the [knowledge note](/plans/engineering-notes/e4-knowledge-composition-2026-12-12/) §6 | — | Unchanged |

V-B and V-D are ruled on 2026-12-12, pending ADR capture ([#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)) (section 1).
