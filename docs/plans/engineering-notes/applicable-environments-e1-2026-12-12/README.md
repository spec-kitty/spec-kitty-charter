---
okf_version: "0.2"
title: "Applicable environments (E1), 2026-12-12"
description: Requirements, designs, migration, worked artefacts and decisions for representing where guidance applies, without making Charter judge suitability.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/charter-delivery-2026-12-01
audience:
  - profile: governance-lead
    guidance_text: Read this page, then the decisions at its end. The other pages hold the requirements, the design and the worked artefacts.
  - profile: charter-service-contributor
    guidance_text: Read the design page for the representation, the resolution change and the migration, then the requirements page for the acceptance criteria.
---

<!-- cspell:ignore Kira COBOL wayfinder Wayfinder's PPP Wayfarer artefacts behaviour organisational reorganisation -->

# Applicable environments (E1), 2026-12-12

## What this is

This is strand E1 of Operation Enlightened Kitty. The Architect commissioned it on 2026-12-12 through K4::Navigator,
and the dispatcher session coordinates it. It asks for the requirements for representing the **applicable
environment** of intellectual artefacts and prescriptions in Charter and Open-Packs, and for a path to implementation.

It is written to stand alone. The four pages are:

| Page | What it holds |
| --- | --- |
| This page | The summary, the concept model, the recommended sequence and the decisions for the Architect |
| [Requirements](/plans/engineering-notes/applicable-environments-e1-2026-12-12/requirements/) | Functional and non-functional requirements, with acceptance criteria tied to the six scenarios |
| [Capability and design](/plans/engineering-notes/applicable-environments-e1-2026-12-12/design/) | What exists today, the candidate representations and resolutions, and the compatibility and migration consequences |
| [Representative artefacts](/plans/engineering-notes/applicable-environments-e1-2026-12-12/artefacts/) | Six scenarios worked in the candidate shape, with the request and the answer Charter would give |

**Authority.** Nothing here is approved. No production code changes, and nothing is released or merged. Before any
implementation, the consequential schema, authority and compatibility decisions go to the dispatcher (section
"Decisions for the Architect").

**Labels.** Every statement that matters carries one of these:

| Label | Meaning |
| --- | --- |
| **[observed]** | Read in code, schemas or content at the stated revision, or seen in an experiment (here or by a named peer) |
| **[documented]** | Stated in an ADR, the contract or a doc; not checked against code |
| **[historical]** | A past decision, ledger or framing |
| **[interpretation]** | This strand's reading |
| **[recommendation]** | This strand's proposal; not decided |
| **[approved direction]** | A ruling of the Architect or the operator |

**Revisions used.**

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `914d0e6`; triage `claude/charter-service-triage` at `a20d425`; E2 `claude/e2-charter-machinery` at `2db5fd0` |
| spec-kitty-open-packs | `main` at `f3349a7` (as read by the content review); review `claude/open-packs-content-review` at `691e1fb`; E3 `claude/e3-intellectual-recovery` at `470b825` (drafts over `4f61fe7`) |
| wayfinder | `main` at `5722e8f`; commission `claude/confident-sagan-5q30br` at `76fb46f`; E5's reference pages, as relayed by E5 (`claude/wayfinder-charter-domain-evolution` at `710d6fc` and `7ddf1f9`) |
| penguin-pragmatic-patterns (PPP) | `fbffe04` |
| spec-kitty (core), historical | `623057f9` (the import ledgers) |
| charter-cobol-migrations | `2c4ce2a` (`charter-packs/`) |

## The answer in brief

1. **Charter can already evaluate one environmental fact, and it does so in the wrong place** [observed, E2 §3.6].
   - `applies_to_languages` is a language filter inside in-force resolution.
   - The languages come from the activation, not from the request.
   - Locked and floor items bypass the filter.
   - An absent filter admits everything, so "not stated" reads as "pertains".
   - An edge's `when` is prose that nothing evaluates.
2. **The material that supports judgement was mostly lost when it was adopted, not by later reorganisation**
   [observed, open-packs review §CA.3; historical, ledgers at `623057f9`].
   - None of the ten artefacts derived from PPP carries PPP's enablers, deterrents or consequences.
   - The ledgers had asked for some of them. For example: "Include the deterrents (long-term projects,
     safety-critical contexts) as step guards".
3. **Recommended model** [recommendation]. It keeps four things apart:
   - **adoption**: what the activation established, which is today's in-force set;
   - **applicability**: whether an item pertains to the circumstances that were *stated*, evaluated deterministically
     with three outcomes: pertains, does not pertain, undetermined;
   - **normative force**: whether an applicable item binds, set by the authority that adopts it;
   - **suitability**: the actor's judgement. Charter supplies the author's account for it (forces, consequences,
     rationale, alternatives) and never evaluates it.
4. **Representation** [recommendation].
   - **Applicability** becomes one closed condition grammar over facets that packs declare. It replaces
     `applies_to_languages` outright, as the charter's canonical-model rule requires.
   - **Judgement support** becomes an optional, lightly structured `considerations` block. Charter serves it verbatim.
   - Not every concern gets a field. Most stays prose, inside sections the author fills.
5. **Resolution** [recommendation]. Applicability moves out of in-force resolution into a separate evaluation step
   over the in-force set. The environment comes from two places:
   - the activation's standing facts, including facets the adopter fixes;
   - the request, for the facts of the moment.

   Items that do not pertain are listed with the condition and the fact that decided them. They are never silently
   dropped.

## Concept model

```mermaid
flowchart LR
  subgraph Stated["Environment, as stated"]
    SF["Standing facts<br/>(activation: adopter)"]
    RF["Facts of the moment<br/>(request: asker)"]
  end
  subgraph Charter["Charter: deterministic"]
    AD["Adoption<br/>(in force: selected, required, locked)"]
    AP["Applicability<br/>conditions x stated facts<br/>-> pertains / does not pertain / undetermined"]
    NF["Normative force<br/>(as assigned by the adopting authority)"]
    SV["Serve the author's account<br/>(forces, consequences, rationale,<br/>alternatives, discretion)"]
  end
  subgraph Actor["Actor: judgement"]
    SU["Suitability<br/>(weighs forces and values)"]
    EN["Enforcement<br/>(guards, gates, review: outside resolution)"]
  end
  SF --> AP
  RF --> AP
  AD --> AP
  AP --> NF
  AP --> SV
  SV --> SU
  NF --> EN
```

What the model keeps apart, with the commission's terms [approved direction, Architect, commission §3; Architect
ruling of 2026-12-12 on determinism]:

| Concept | Where it lives in the model | Who decides |
| --- | --- | --- |
| Environment | Stated facts: standing (activation) and of the moment (request) | The adopter and the asker state them. Charter never reads the environment itself |
| Environmental forces (enabling, resisting) | The author's account in `considerations` | Authored. Served by Charter, weighed by the actor |
| Applicability | Conditions on artefacts and on the adopter's selections, evaluated against stated facts | Charter, deterministically |
| Suitability | Not represented as a value | The actor |
| Normative force | The force the adopting authority assigns (today `enforcement`, `required`, `locked`) | The authority: the author's default, the adopter's override |
| Enforcement | Guards, CI gates, review | Outside resolution. Charter reports force and refuses invalid writes, nothing more |

## Recommended implementation sequence

Each step is small enough to land alone, and each leaves the model canonical [recommendation].

```mermaid
flowchart TD
  D0["S0. Architect decisions D1 to D6"] --> S1
  S1["S1. Facet vocabulary and condition grammar<br/>kernel + pack schemas + pack-doctor;<br/>replace applies_to_languages; example packs"] --> S2
  S2["S2. Applicability evaluation on reads<br/>three outcomes; standing and request facts;<br/>notPertaining listing; language filter leaves in-force"] --> S4
  S3["S3. considerations block<br/>schema, round trip, served on artefact reads;<br/>edge words on the context read"] --> S4
  S4["S4. Open-Packs migration and recovery<br/>(E3): lift languages, recover forces; pin bump"]
  S2 --> S5["S5. Structured edge conditions in walks<br/>(after E2-b's single walk)"]
  S2 --> S6["S6. Optional: profile fit on facets;<br/>step or form conditions; indicator cross-reference"]
```

| Step | Delivers | Depends on | Contract effect |
| --- | --- | --- | --- |
| **S1** | A pack-declared facet vocabulary; the `applicability` condition grammar on the guidance kinds; registration and `pack-doctor` validation; `applies_to_languages` replaced; example packs updated; the round trip covers the new fields | D1, D5, D6 | Pack schemas change (breaking for `applies_to_languages`) |
| **S2** | An environment statement on the effective, context and profile-selection reads; standing facts on the activation (replacing `languages`); three-valued evaluation; an `applicability` record on each envelope; a `notPertaining` listing; `language_filtered` retired | S1, D2, D3, D4 | A 0.x minor with a `### Breaking` entry (ADR-0022) |
| **S3** | The optional `considerations` block (forces, consequences, mitigations, rationale, alternatives, discretion) with the present, considered-absent and not-recorded convention; served on artefact reads; edge `when` and `reason` served on the action context | D7. Independent of S1 and S2, and can be batched with S1 in one schema change | Additive |
| **S4** | E3's recovery content in the new shape; `applies_to_languages` lifted mechanically; a pin bump | S1 to S3 released or pinned | None in Charter |
| **S5** | A structured `condition` on graph edges, beside the prose `when`, evaluated by the walks | S2 and E2-b (one relation and applicability policy) | Additive |
| **S6** | Profile fit on facets (`SpecializationContext`'s unread dimensions); conditions on steps or forms; deterministic cross-reference of stated facts to force indicators | D8, D9 | Additive |

The sequence starts at S1 and S3, so content recovery (E3 tier 1, already valid in today's schema) never waits on
resolution work [interpretation, E3 index].

## Decisions for the Architect

These are consequential schema, authority and compatibility decisions. They go to the dispatcher before production
implementation. Each states the recommendation and what it costs.

| # | Decision | Recommendation | Why it needs the Architect |
| --- | --- | --- | --- |
| **D1** | **Can an explicit applicability condition scope a binding obligation?** | **Yes, on facts only.** An obligation is scoped by its own terms, and that is applicability, not suitability.<br>- A binding item whose explicit condition is unmet does not pertain. It is listed in `notPertaining` with the deciding fact.<br>- A preference is never a fact.<br>- The adopter can *fix* a facet or *reserve* it to the activation, so an asker cannot state their way out of an organisational obligation.<br>- Today's blanket bypass for locked and floor items becomes this explicit rule. | Authority over obligations. It changes today's behaviour, where locked and floor items always apply (E2 §10.1) |
| **D2** | **Where environment facts come from** | **Both places.** The activation holds standing facts, fixed facets and reserved facets. The request states the facts of the moment. A request that contradicts a fixed fact, or states a reserved facet, is refused (`422`), never silently overridden | Authority: who may state circumstances. It replaces the activation's `languages` |
| **D3** | **Meaning of "undetermined", and the compatibility change** | **Three outcomes.**<br>- An item with no condition pertains.<br>- An item whose condition names an unstated facet is *undetermined*: listed, marked, and never silently in or out.<br>- An undetermined binding item reads "binding if it pertains", and the actor determines whether it does.<br>- Today a language-conditioned item with no language stated is silently in. After this it is listed as undetermined | A visible behaviour change for every activation without `languages` (E5's compatibility note) |
| **D4** | **Adoption and applicability separated** | **Move the language filter out of in-force resolution.** In force means *adopted*, and applicability is evaluated per stated environment on reads. The in-force fixed point loses one input and no rule | The meaning of "in force" in the contract and ADR-0059 |
| **D5** | **Who owns the facet vocabulary** | **Packs declare the facets, and Charter owns the grammar.** The foundation pack in Open-Packs declares the common facets (`language`, `activity`, `medium`, `undertaking.lifespan`, `regime`). Charter validates every reference across the closure and builds in no facet | Model and content boundary (charter: the model; Open-Packs: the content) |
| **D6** | **Replace `applies_to_languages` outright** | **Yes**, by `applicability: [{facet: language, any_of: […]}]`, under the canonical-model rule. There is no reader for the old field | A schema replacement across five kinds, and an Open-Packs migration |
| **D7** | **How judgement support is represented** | **An optional `considerations` block on every guidance kind**, structured as lists of statements with an optional source. A section is either present, declared considered-absent, or omitted (not recorded). Long-form sources may stay in pack documents that the block references. No field is mandatory, and none is evaluated | A new schema surface on every guidance kind. It sets the line between structure and prose |
| **D8** | **May Charter cross-reference stated facts with force indicators?** | **Defer.** If allowed later, it is reported only as "this force mentions a fact you stated", never as a verdict, score or ranking | Close to the determinism boundary. It could read as a suitability judgement |
| **D9** | **Conditions on steps or forms**, for example "sandbox instead of production under `regime: safety-critical`" | **Not now.** A change of form is carried as judgement support: a resisting force linked to a mitigation or variant | Schema depth; E3's signal (b) |

Out of scope, with a pointer [interpretation]:

- **Requester-set strictness.** This is UP 020's leniency dial, lost in the repurposing of `lenient-adherence` (open-packs
  review §E.1). It is a normative-force question (D-C), not applicability.
- **Value-informed weighing.** This is E4's strand. Under the determinism ruling, Charter may provide a deterministic
  calculation, and the actors weigh.

## Collaboration record

| Peer | What it gave this strand | What this strand gave it |
| --- | --- | --- |
| E2 (Charter machinery) | Plug points P1 to P5, experiments X0 to X7, and the bypass of the language filter by locked and floor items (`2db5fd0`) | Positions on its §10.1 and §10.2 (D1, D2); probe requests P-a to P-d |
| E3 (Open-Packs evolution) | Eight representative drafts over PPP, UP and the ledgers, with [S] [C] [D] [?] [∅] markers (`470b825`) | The candidate vocabulary and the priority of kinds; the convention for considered absence and not recorded |
| E5 (Wayfinder) | The reference stance: three outcomes, two kinds of information, the asker's statement of circumstances (X-73) | Positions on outcomes, binding-but-unmet, facets beyond X-73, and where facts live |
| E4 (Values), E7 (Clients) | Peer ids received; no exchange yet | — |

Peers' replies to the probes and positions arrived after this page was written. They are not reflected here unless
cited by revision.
