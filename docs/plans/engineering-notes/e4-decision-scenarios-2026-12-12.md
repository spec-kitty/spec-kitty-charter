---
okf_version: "0.2"
title: "E4: worked scenarios for decisions DR-1 to DR-9"
description: One short worked scenario per E4 decision, comparing the recommended option with its main alternative, with the evidence behind each.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-values-and-creeds-2026-12-12
  - adr/0014-foundational-values-and-creed-rulings
  - adr/0028-impacts-is-a-value-list-and-tension-is-a-relationship
  - adr/0045-tension-beside-the-relationships-and-nodes-keep-every-declared-field
audience:
  - profile: governance-lead
    guidance_text: Read one scenario per decision. Each shows what Charter would serve under the recommended option and under its main alternative, and why the difference matters.
---

# E4: worked scenarios for decisions DR-1 to DR-9

<!-- cspell:ignore synthesised parameterised organisation organisational artefact artefacts authorised behaviour favour realisedBy trialled deprioritisation Pareto -->

**Status: decision support, not a decision.** *V-B and V-D were ruled on 2026-12-12; see the [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/).* This page supports the next decision round of K4 and the Architect, at
the dispatcher's request of 2026-12-12. It goes with the E4 note,
[values, creeds and organizational principles](/plans/engineering-notes/e4-values-and-creeds-2026-12-12/). That note
defines the terms used here: C1 to C10 are the calculations, FR-V are the requirements, and section 9 holds the
decisions.

**Baselines.**

- charter `main` @ `914d0e6`;
- E4 note @ `49d47bb`;
- E1 @ `3863442`;
- wayfinder pull request #30 @ `e49024e`;
- wayfinder dispatch branch @ `8fa30fd`.

**Rulings of 12 December taken into account.** These scenarios were checked against the Architect's rulings D5 to
D10 on intellectual representation (wayfinder dispatch branch @ `c1767dd`):

- D5, facet identity: value-scoping facets share it (DR-6);
- D7, considerations: they replace the prose `costs:` option (DR-6);
- D8, no force derivation or suitability inference: consistent with every recommended option;
- D10, allowances and authority (DR-4, DR-8).

No recommendation changed.

**Labels.** The labels are the E4 note's: [documented], [historical], [observed], [interpretation],
[recommendation], [approved direction]. The scenarios themselves are illustrations: the artifacts are real where
cited, and the creeds and preferences are invented.

---

## DR-1. Creed elicitation: a 100-point budget, or signed preferences on [-1, 1]

**Scenario.** A project values empirical, simple work. It does not want speculative extensibility (the 8 December
direction, scenario 1). Its selection includes a tactic whose author states it strongly enables Extensible.

| | **Recommended: signed preferences** | **Alternative: 100-point budget (ADR-0014 D-4)** |
|---|---|---|
| What is stated | `minimal +0.8` ("we ship the least that works"); `extensible −0.4` ("we do not build for hypothetical futures"). The other values have no statement, so they are unknown. | Minimal 40, Extensible 0, and 60 more points spread over the five other values, because the total must be 100. |
| What Charter serves (C2) | A misalignment: the tactic enables Extensible, against the project's −0.4, with both rationales. | Nothing. Extensible 0 means "no weight", which reads the same as "don't care". A budget cannot say "less of this". |
| Side effects | Changing one preference changes nothing else. | Raising Minimal to 50 forces 10 points off other values, so one opinion moves others. The non-negative distribution reads as a ranking (CQ-3). Every value must get a number, so silence is not possible. |

**Why it matters.** The project's actual stance (less extensibility) becomes visible only under signed preferences.
The budget also forces numbers for values nobody has considered. That is the synthesis the Wayfinder trial recorded
when no human was present (P-1 to P-3).

**Evidence.**

- **[documented]** ADR-0014 D-4 (the budget, provenance, rationale); #18 asks for a "deprioritisation statement",
  which is the prose form of a negative preference.
- **[approved direction]** 8 December, work package D: "Signed contextual value preferences on a scale of [-1, 1]".
- **[documented, A3 §3.2]** The budget invites synthesis, and its numbers invite a ranking reading.
- **[recommendation]** Keep D-4's provenance and rationale, replace the budget, amend ADR-0014.

---

## DR-2. Profile creed: tenets now and numbers behind I8, or the D-1 numeric bias now

**Scenario.** The `implementer` profile is served to an agent in a project whose creed favors Solvable over speed.

| | **Recommended: tenets now; numeric preferences gated by I8** | **Alternative: ship D-1's bias list now** |
|---|---|---|
| What the profile carries | Tenets: "takes small, reversible steps"; "states its reading and proceeds unless a misreading is costly". Each tenet states its basis and the values it reflects. | A bias vector, for example Agile +0.6, Minimal +0.4, …, one of about 126 cells over 18 profiles and 7 values. |
| What the agent sees | The opening statement carries the tenets. The action context carries the project's creed. C6 shows where the two differ, with both holders. | Numbers without a validated meaning. Nobody knows whether +0.6 against +0.5 changes any outcome, because I8 has not run. |
| Conflict with the records | None. It matches "ethos … not a list of weights" (conceptual model), and D-1's bias waits on I8 as D-1 itself says. | It contradicts the conceptual model and ships the numbers D-1 itself held back. |

**Why it matters.** Agents act on what they read. A number without a stability result looks precise and
authoritative when it is neither. Tenets carry the same intent and can be reviewed.

**Evidence.**

- **[documented]** ADR-0014 D-1 ("numeric bias list … held until the I8 probe returns go").
- **[documented]** Conceptual model, "Ethos" ("not a list of weights").
- **[documented, R8 F3]** Both are in force and do not read alike.
- **[approved direction]** 8 December: "Profile-specific Creeds".

---

## DR-3. Impact strength: ordinal −2 to +2, or continuous [-1, 1]

**Scenario.** Two assessors rate `avoid-gold-plating` on Minimal. The pack author says 0.7. An organization assessor
says 0.8. A project compares two candidate selections with dominance (C8).

| | **Recommended: ordinal, five steps** | **Alternative: continuous** |
|---|---|---|
| What is stated | Both say "enables (+1)", or one says "strongly enables (+2)" because the rationale says so. | 0.7 and 0.8. |
| C1 and C8 | Same step, so no false difference. Dominance is decided only by differences an author meant. | A candidate "dominates" by 0.1, which is a difference in how two people pick numbers. Pareto sets move on noise. |
| Arithmetic | Linear mapping to {−1, −0.5, 0, 0.5, 1} where a formula needs [-1, 1]. | Native. |

**Why it matters.** The direction's own wording is ordinal: "from strongly deterring to strongly enabling". Charter
may not break ties (the four-part test), so it must not manufacture differences either.

**Evidence.**

- **[approved direction]** 8 December wording.
- **[documented, R8 F8]** The AMMERSE tactic scores −1 to +1, but says "Treat numeric outputs as conversation prompts,
  not deterministic verdicts".
- **[documented]** ADR-0028: the rationale wins over the number.

---

## DR-4. What `excludes` does when both sides are in force

> **Ruled 2026-12-12 (V-B, wayfinder `a5a8a42`; pending ADR capture, [#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)):** "Refusal requires a legitimately established binding constraint
> applicable to the attempted composition, not merely an attributed statement." The recommended option below is
> **withdrawn** where it lets an organization's stated `excludes` refuse. The scenario stays as the record of the
> decision support.

**Scenario.** Suppose Open Packs ships a second term-alignment policy as a valid alternative to DIRECTIVE_032 (it
does not today), with an
`excludes` between them (A3 §3.2, "rival policies"). Separately, an organization states "no exploratory spike without
tests on a production code path" as an `excludes` with a condition. A project activates both policies by mistake, and
later plans a spike on a production path.

| | **Recommended: a finding by default; refusal only when the organization stated it** | **Alternative: always refuse the activation write** |
|---|---|---|
| Both policies activated | The activation succeeds. An exclusion finding names the pair. Its resolutions offer excluding either side, withholding a required or locked side (as ADR-0045 d12 does). | The write is refused. Any pack's `excludes` vetoes another pack's adoption, including packs the project never asked about. |
| Organization exclusion, condition pertains (E1) | The write that would put both in force is refused, with the organization named as the source. | The same refusal. |
| Condition undetermined | A finding marked undetermined, carrying the words. The actor judges. | A refusal on a condition nobody could evaluate, or no refusal, which is inconsistent. |

**Why it matters.** Refusal is an exercise of authority. An offering author has no authority over a project's
adoption. An organization that states a hard incompatibility does. D10 makes the same point in general: "Artifact
authorship and governance authority are distinct responsibilities, even where exercised by the same actor."

**Evidence.**

- **[approved direction]** Architect C-1, 12 December release-runway rulings: "Do not prohibit the coexistence of
  independently valid offerings merely because particular combinations would be invalid".
- **[approved direction]** 12 December: "Recommendations do not independently confer authority".
- **[documented]** ADR-0045 d11: tension findings "warn".

---

## DR-5. Effective preference across organization, project and request

> **Ruled 2026-12-12 (V-D, wayfinder `a5a8a42`; pending ADR capture, [#725](https://github.com/open-kitty/spec-kitty-charter/issues/725)):** specificity may decide the effective preference for the display and
> calculation policy only, with provenance and tensions kept intelligible. It is not a governance precedence and never
> overrides an obligation.

**Scenario.** The organization states `agile +0.3`. The project states `agile +0.8`. A requester asks for a fix to a
billing calculation with `agile −0.5` for this request only ("be careful, not fast").

| | **Recommended: published "most specific scope wins", overridden statements shown** | **Alternative: serve all three, compute nothing** |
|---|---|---|
| C2 alignment | Computed against −0.5. A fast-path tactic in force shows as a misalignment. The +0.8 and +0.3 are listed as overridden for this request. | Three alignment sets, or none. Every client decides precedence itself, and two agents reading the same answer may do opposite things. |
| Who decides | The holders, through a rule they can read. Charter applies it mechanically. | The consuming agent, implicitly, each time. |
| Obligations | Untouched. A binding directive stays bound whatever the effective preference (C4, force per E1). | The same. |

**Why it matters.** The rule is deterministic and stated, so Charter may compute it. Leaving it to clients hides
judgment inside each client instead of removing it.

**Evidence.**

- **[documented]** The project's local activation is the source of truth (ADR-0033).
- **[approved direction]** D-C ("contextual preferences and requester discretion") is open.
- **[recommendation, as ruled]** Apply the rule to display and the calculations (C2, C8 and, on request, C9) only, never to obligations.

---

## DR-6. Where impacts live: assessment documents, or a field on the artifact

**Scenario.** An organization wants to state that the open-packs directive `avoid-gold-plating` deters Maintainable
(−1) when the undertaking is long-lived (E1 scenario 1). The pack author's own statement says it strongly enables
Minimal.

| | **Recommended: assessment documents (B), with D7 considerations (C)** | **Alternative: `impacts` field on the artifact (A)** |
|---|---|---|
| How the organization says it | One statement in its own pack's values document, keyed by the directive's URN, with `when` on a shared value-scoping lifespan facet (E1 FR-5, FR-19; identity per D5). Its prose reasoning can sit in the organization's own D7 considerations. | It must change the artifact: `enhances` field-merges its list into the author's, so the author's statement is altered and attribution is lost; or `overrides` replaces the artifact, which is then "never shown once applied" (transfer D.3). |
| What C1 shows | Two attributed statements side by side: the author's (Minimal +2) and the organization's (Maintainable −1, long-lived). | One merged list, or the organization's copy only. |
| Schema change | One new pack-level document kind (ADR-0039, ADR-0042). | `impacts` added to at least five closed artifact schemas (directive, tactic, styleguide, procedure, anti-pattern). |

**Why it matters.** The 8 December direction asks for provenance and for impacts as assessments. Under option A only
the author can assess without distorting the artifact.

**Evidence.**

- **[documented]** ADR-0045 d1: a pack may declare a tension between two artifacts it holds neither of. B extends that
  precedent to impact statements.
- **[approved direction]** D7: considerations are optional, and Charter does not interpret them. They carry the
  prose "disadvantages" that option C used to propose, so C needs no field of its own.
- **[documented]** ADR-0028 d1 says "an artifact's per-value list". Option B reinterprets that text, which is why it
  is referred.
- **[observed via A3]** Today the closed schemas refuse `impacts`.

---

## DR-7. Values as an optional layer (AR-4) together with "Charter supports selection with values"

**Scenario.** Wayfinder registers an activation with no creed and no preferences. A month later it states
preferences and asks for decision support on a candidate selection.

| | **Recommended: an optional layer, never a prerequisite** | **Alternative: values as a step of composition** |
|---|---|---|
| First registration | Unchanged from today. The creed state is `absent`, and that is information, not an error (S11, FR-V-15). | Composition waits on a creed or an interview. |
| Later | X-45 declares the preferences. X-75 returns C1 to C8 for the candidate, unordered, with unknowns listed. | The same, but only after the mandatory step. |
| Risk | None to existing consumers. | An absent human leads to synthesised answers (trial P-1 to P-3). The real interview elicited practices, not values, and 11 of 15 answers carried free-text refinements (A3 §3.2). |

**Evidence.**

- **[interpretation, First Light synthesis AR-4]** Values elicitation as a separate, optional layer.
- **[approved direction]** 8 December: "Charter supports selection with values".
- **[approved direction]** 12 December release-runway rulings, section 2: "Charter's independent utility is an
  explicit objective".
- **[documented]** wayfinder X-45 and X-75 at `499770f`.

---

## DR-8. Requester strictness (the 0–4 dial): value preference, or D-C

**Scenario.** A requester asks for an ADR to be written from the template, and says "level 3: follow the template
closely, justify every deviation". A binding directive requires ADRs to record alternatives.

| | **Recommended: part of D-C, sharing the statement carrier** | **Alternative: a value preference** |
|---|---|---|
| How it is stated | An adherence expectation on the request: `{holder: requester, scope: request, strictness: 3, rationale}`. | A preference on some value, for example a "Fidelity" value at +0.5. |
| What it affects | How closely to follow a *form*, inside whatever the binding directive leaves open. "Safety wins": it can tighten and loosen only structural adherence, never the integrity of the record. An exception beyond the directive's allowances, whether they are unspecified or none, is a governance act, not a strictness setting (D10). | Nothing coherent. C2 would compare artifact impacts on "Fidelity" against +0.5, but no artifact impact concerns how closely a requester wants a template followed. A loosening level would read as a preference against a binding rule, which FR-V-07 forbids. |

**Evidence.**

- **[historical]** Upstream directive 020: "Requester Duty: State the leniency level (0–4)"; "When leniency
  contradicts safety/ethical rules, safety wins"; consolidated transfer §E.1.
- **[approved direction]** 12 December: D-C, "normative force, contextual preferences and requester discretion", is
  open.
- **[documented]** E1 lists strictness as out of scope and points to D-C (`3863442`).

---

## DR-9. Issues #21 and #23: keep as research, or close

**Scenario.** A year on, a consumer asks Charter for a ranking (C9) with its own weights.

| | **Recommended: keep #21 and #23 as research, gating only C9 and C10** | **Alternative: close both** |
|---|---|---|
| What the consumer gets | A ranking marked "recommendation, actor-parameterised, research-grade". Its status changes only when the I8 probe records go or stop against the pass and stop rule written on #21. | A ranking whose standing nobody can state. ADR-0014's revisit trigger ("I8 returns go … I8 returns stop") can never fire, so the numeric layer stays neither adopted nor dropped. |
| Cost | No scheduling: both stay in Backlog. | None now; an undecided ADR later. |

**Evidence.**

- **[documented]** ADR-0014 D-3 and its "Revisit when".
- **[documented]** Transfer G.5 classes #21 and #23 as "obsolete or disproportionate today".
- **[documented]** Epic #16's "Done when" accepts a recorded stop result.
