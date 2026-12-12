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

<!-- cspell:ignore Kira COBOL wayfinder Wayfinder's PPP Wayfarer artefacts behaviour organisational reorganisation Authorised generalised unauthorised -->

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
| [Worked options for D1, D3 and D10](/plans/engineering-notes/applicable-environments-e1-2026-12-12/options/) | The same scenarios under each option, for the Architect's next decision round |
| [The rc.4 increment estimate](/plans/engineering-notes/applicable-environments-e1-2026-12-12/rc4-increment/) | The smallest coherent increment for Charter rc.4: scope, effort, dependencies, qualification and the decisions it assumes |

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
| spec-kitty-charter | `main` at `914d0e6`; triage `claude/charter-service-triage` at `a20d425`; E2 `claude/e2-charter-machinery` at `2db5fd0` and `ec7394e` (probes) |
| spec-kitty-open-packs | `main` at `f3349a7` (as read by the content review); review `claude/open-packs-content-review` at `691e1fb`; E3 `claude/e3-intellectual-recovery` at `470b825` (drafts over `4f61fe7`) |
| wayfinder | `main` at `5722e8f`; commission `claude/confident-sagan-5q30br` at `76fb46f`; E5's reference pages, as relayed by E5 (`claude/wayfinder-charter-domain-evolution` at `710d6fc`, `7ddf1f9` and `d71bf87`) |
| penguin-pragmatic-patterns (PPP) | `fbffe04` |
| spec-kitty (core), historical | `623057f9` (the import ledgers) |
| charter-cobol-migrations | `2c4ce2a` (`charter-packs/`) |

## The answer in brief

1. **Charter can already evaluate one environmental fact, and it does so in the wrong place** [observed, E2 §3.6].
   - `applies_to_languages` is a language filter inside in-force resolution.
   - The languages come from the activation, not from the request.
   - Locked and floor items bypass the filter.
   - An absent filter admits everything, so "not stated" reads as applicable.
   - An edge's `when` is prose that nothing evaluates.
2. **The material that supports judgement was mostly lost when it was adopted, not by later reorganisation**
   [observed, open-packs review §CA.3; historical, ledgers at `623057f9`].
   - None of the ten artefacts derived from PPP carries PPP's enablers, deterrents or consequences.
   - The ledgers had asked for some of them. For example: "Include the deterrents (long-term projects,
     safety-critical contexts) as step guards".
3. **The model.** Its semantics are approved by the Architect's rulings on D1 to D4 [approved direction, 2026-12-12,
   wayfinder `e661fe3`]; its mechanisms are [recommendation]. It keeps four things apart:
   - **adoption**: what the activation established, which is today's in-force set;
   - **applicability**: whether an item pertains to the circumstances that were *stated*, evaluated deterministically
     with three outcomes: applicable, inapplicable, undetermined;
   - **normative force**: whether an applicable item binds, set by the authority that adopts it;
   - **suitability**: the actor's judgement. Charter supplies the author's account for it (forces, consequences,
     rationale, alternatives) and never evaluates it.
4. **Representation** [recommendation].
   - **Applicability** becomes one closed condition grammar over facets that packs declare. It replaces
     `applies_to_languages` outright, as the charter's canonical-model rule requires.
   - **Judgement support** becomes an optional, lightly structured `considerations` block: importance, forces,
     benefits, drawbacks, mitigations, rationale and alternatives. Charter serves it verbatim. Authorised exceptions
     stay in the force model (`explicit_allowances`).
   - **Force** is shown per item as `force`, and applicability takes it as an input. Where it comes from (the author's
     `enforcement` or the adopter) is the open matter D-C. `required` and `locked` stay adoption fields.
   - Not every concern gets a field. Most stays prose, inside sections the author fills.
5. **Resolution.**
   - Applicability is a marking step over the in-force set. It never changes adoption, so changing the activity never
     changes the activation (D4, approved).
   - Conditions scope obligations too. An inapplicable obligation is listed as such, with its deciding facts, and it is
     never an exemption. Authorised exceptions are the obligation's own allowances (D1, approved).
   - Established facts (activation) and operational facts (request) are combined. Each request fact is classified as a
     supplement, refinement, contradiction or unauthorised alteration. An established fact is never silently replaced.
     There is no tighten-only rule. The protection mechanism is open (D2, approved).
   - Unstated facts make an item undetermined, never applicable or inapplicable. An undetermined obligation is "binding
     if applicable", with what an actor needs to resolve or refer it (D3, approved).
   - Nothing is dropped silently.

## Concept model

```mermaid
flowchart LR
  subgraph Stated["Environment, as stated"]
    SF["Standing facts<br/>(activation: adopter)"]
    RF["Facts of the moment<br/>(request: asker)"]
  end
  subgraph Charter["Charter: deterministic"]
    AD["Adoption<br/>(in force: selected, required, locked)"]
    AP["Applicability<br/>conditions x stated facts<br/>-> applicable / inapplicable / undetermined"]
    NF["Normative force<br/>(as assigned by the adopting authority)"]
    SV["Serve the author's account<br/>(importance, forces, consequences,<br/>rationale, alternatives)"]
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
| Adoption | In force: `selected`, the `required` floor, `locked` | The adopter, through the activation and presets |
| Normative force | `force` on each item: `binding`, `binding with allowances` or `advisory`, with exceptions in `explicit_allowances`. Not `required` or `locked`, which are adoption | Open (D-C): the author's `enforcement` as a default the adopter overrides (today), or the adopter alone |
| Enforcement | Guards, CI gates, review | Outside resolution. Charter reports force and refuses invalid writes, nothing more |

## Recommended implementation sequence

Each step is small enough to land alone, and each leaves the model canonical [recommendation].

```mermaid
flowchart TD
  D0["S0. Architect decisions D1 to D10"] --> S1
  S1["S1. Facet vocabulary and condition grammar<br/>kernel + pack schemas + pack-doctor;<br/>replace applies_to_languages; example packs"] --> S2
  S2["S2. Applicability evaluation on reads<br/>three outcomes, marking only;<br/>established and request facts classified;<br/>inapplicable listing"] --> S4
  S3["S3. considerations block<br/>schema, round trip, served on artefact reads;<br/>edge words on the context read"] --> S4
  S4["S4. Open-Packs migration and recovery<br/>(E3): lift languages, recover forces; pin bump"]
  S2 --> S5["S5. Structured edge conditions in walks<br/>(after E2-b's single walk)"]
  S2 --> S6["S6. Optional: profile fit on facets;<br/>step or form conditions"]
```

| Step | Delivers | Depends on | Contract effect |
| --- | --- | --- | --- |
| **S1** | A pack-declared facet vocabulary; the `applicability` condition grammar on the guidance kinds; registration and `pack-doctor` validation; `applies_to_languages` replaced; example packs updated; the round trip covers the new fields | D5, D6 | Pack schemas change (breaking for `applies_to_languages`) |
| **S2** | An environment statement on the effective, context and profile-selection reads; established facts on the activation; request facts classified against them (D2); three-valued marking over the in-force set; `force` and an `applicability` record on each envelope; an inapplicable listing; the adopter's notice of undetermined obligations | S1, D1 to D4 | A 0.x minor with a `### Breaking` entry (ADR-0022) |
| **S3** | The optional `considerations` block (importance, forces, benefits, drawbacks, linked mitigations, rationale, alternatives) with the present, considered-absent and not-recorded convention and a `basis` per item; the same convention on `explicit_allowances`; served on artefact reads; edge `when` and `reason` served on the action context, references and graph edges | D7, D10. Independent of S1 and S2, and can be batched with S1 in one schema change | Additive |
| **S4** | E3's recovery content in the new shape; `applies_to_languages` lifted mechanically; a pin bump | S1 to S3 released or pinned | None in Charter |
| **S5** | A structured `condition` on graph edges, beside the prose `when`, evaluated by the walks | S2 and E2-b (one relation and applicability policy) | Additive |
| **S6** | Profile fit on facets (`SpecializationContext`'s unread dimensions); conditions on steps or forms | D9 | Additive |

The sequence starts at S1 and S3, so content recovery (E3 tier 1, already valid in today's schema) never waits on
resolution work [interpretation, E3 index].

## Decisions for the Architect

These are consequential schema, authority and compatibility decisions. They go to the dispatcher before production
implementation. Each states the recommendation and what it costs.

| # | Decision | Recommendation | Why it needs the Architect |
| --- | --- | --- | --- |
| **D1** | **Can an explicit applicability condition scope a binding obligation?** | **Ruled: approved** [approved direction, 2026-12-12]. Conditions may scope binding obligations. The answer keeps apart an applicable obligation, an inapplicable one, an undetermined one, an authorised exception (the obligation's own allowances) and unauthorised circumvention (enforcement, outside Charter). "Inapplicability is not an exemption." A binding item is one whose *force* is binding, not one that is `required` or `locked` by adoption | — |
| **D2** | **Where environment facts come from** | **Ruled: approved** [approved direction]. Established (activation) and operational (request) facts are combined, and refinement, contradiction and unauthorised alteration are kept apart. **No universal tighten-only rule.** The protection mechanism stays open; protected and releasable facets are candidates only. [recommendation] For the mechanism: a contradiction leaves the established value standing and is reported | **Open:** the protection mechanism |
| **D3** | **Meaning of "undetermined"** | **Ruled: approved** [approved direction]. Uncertainty is preserved explicitly. Potentially applicable obligations are never silently discarded, and undetermined is never treated as applicable. The actor gets enough to resolve or refer. The compatibility change for unstated languages comes with the language field's replacement (staging A) | — |
| **D4** | **Adoption and applicability separated** | **Ruled: approved** [approved direction]. An adopted artefact may stay adopted without pertaining to every activity, and changing activity need not change the activation. To be demonstrated with the COBOL, Java and book scenario. [recommendation] Applicability is a marking step that never changes the in-force set (E2 §14 shows why) | — |
| **D5** | **Who owns the facet vocabulary** | **Packs declare the facets, and Charter owns the grammar.** The foundation pack in Open-Packs declares the common facets (`language`, `activity`, `medium`, `regime`, and `framework` for profiles). Specialist packs may only extend them. Charter validates every reference across the closure and builds in no facet. Charter's example packs carry their own small facet pack. A facet is declared only when a pertinence condition needs it: no force-shaped facets such as lifespan | The boundary between model and content (Charter owns the model; Open-Packs owns the content) |
| **D6** | **Replace `applies_to_languages` and the activation's `languages` outright** | **Yes**, under the canonical-model rule. The packs need no old-field reader. For **stored** activation documents there is a choice: follow the existing `schemaVersion` on-read upgrade precedent (`ActivationConfig.yaml`, v1 to v2), or refuse old documents until they are rewritten. Recommendation: the upgrade, because it is a storage migration rather than a supported input shape; but the Architect should confirm that reading under C-4 | A schema replacement across five kinds and the activation, an Open-Packs migration, and the C-4 reading |
| **D7** | **How judgement support is represented** | **An optional `considerations` block on every guidance kind.** Sections: importance, enabling and resisting forces, benefits, drawbacks, mitigations (linked to what they address), rationale, alternatives. Each item carries a `basis` (source-stated, current, or derived and unconfirmed) and a source reference. A section is present, considered absent with its evidence, or omitted (not recorded). Long-form sources may stay in pack documents that the block references. No field is mandatory, and none is evaluated. `failure_modes` stays separate, for misapplication | A new schema surface on every guidance kind. It sets the line between structure and prose |
| **D8** | **May Charter ever relate stated facts to an item's forces?** | **No.** The schema carries no indicators. Highlighting forces that match stated facts would steer the suitability judgement, even if worded neutrally | It closes a path along the determinism boundary |
| **D9** | **Conditions on steps or forms**, for example "sandbox instead of production under `regime: safety-critical`" | **Not now.** A change of form is carried as judgement support: a resisting force with a mitigation that `addresses` it | Schema depth; E3's signal (b) |
| **D10** | **The considered-absent form for `explicit_allowances`** | **Yes.** An author can state, with evidence, that an obligation admits no exception (`DIRECTIVE_050`), as distinct from never having said (`DIRECTIVE_001`) | A change to the force model, which belongs to the open matter D-C below |

Out of scope, with a pointer [interpretation]:

- **Requester-set strictness.** This is UP 020's leniency dial, lost in the repurposing of `lenient-adherence` (open-packs
  review §E.1). It is a normative-force question, not applicability. It belongs to the matter the Architect's batch 2 keeps open as "D-C: normative force, contextual preferences and requester discretion".
- **Value-informed weighing.** This is E4's strand. Under the determinism ruling, Charter may provide a deterministic
  calculation, and the actors weigh.

## Collaboration record

| Peer | What it gave this strand | What this strand gave it |
| --- | --- | --- |
| E2 (Charter machinery) | Plug points P1 to P5, experiments X0 to X7, and the bypass of the language filter by locked and floor items (`2db5fd0`); probes P-a to P-d: the silent bypass, no representable third state, and the cost of a request parameter (`ec7394e`) | Positions on its §10.1 and §10.2 (D1, D2); probe requests P-a to P-d |
| E3 (Open-Packs evolution) | Eight representative drafts over PPP, UP and the ledgers, with [S] [C] [D] [?] [∅] markers (`470b825`). Four asks, all adopted: keep failure modes apart from drawbacks; an `importance` section; considered absence with a statement and source; a `derived` basis | The candidate vocabulary and the priority of kinds; the convention for considered absence and not recorded |
| E5 (Wayfinder) | The reference stance: three outcomes, two kinds of information, the asker's statement of circumstances (X-73) | Positions on outcomes, binding-but-unmet, facets beyond X-73, and where facts live. E5 reconciled its pages at `d71bf87`, and asked about walking through not-pertaining items (answered in FR-10) |
| E4 (Values), E7 (Clients) | Peer ids received; no exchange yet | — |

## Review

An adversarial review of this note was run by one in-session subagent. It ran on this session's model, from a brief
this session wrote, so it is independent of this session's context but not of its framing. The brief gave the
binding constraints, and the pages but not the reasoning behind them.

It found 4 HIGH, 11 MEDIUM, 7 LOW and 3 NIT findings. All were folded in. The HIGH findings were:

- `required` and `locked` used as force (now: a separate `force` field);
- escape by misstatement (first answered with a tighten-only rule, which the Architect's D2 ruling then excluded; now: established facts are never silently replaced, and the deciding facts are recorded for audit);
- exceptions placed in judgement support (now: in `explicit_allowances`);
- a force-shaped facet, lifespan (now removed, with the authoring rule FR-5).

Two factual errors were corrected:

- the service already has an on-read upgrade of activation documents;
- the language filter is a named rule (E2).

The review did not check claims sourced from the peer branches.
