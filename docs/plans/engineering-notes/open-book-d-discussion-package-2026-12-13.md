---
okf_version: "0.2"
title: "Open Book, Workstream D: decisions on relationships, values, interview, principles and contracts"
description: One discussion package for the Architect and K4, built from existing research, with the wording, bounded alternatives, decision required and consequences for each open item.
doc_status: draft
updated: 2026-12-13T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-revised-assessment-2026-12-12
  - plans/engineering-notes/e4-knowledge-composition-2026-12-12
  - plans/engineering-notes/e4-book-project-worked-example-2026-12-12
  - architecture/composition-and-activation-rules
audience:
  - profile: governance-lead
    guidance_text: Read the decision table first, then only the items you are deciding. Each item ends with the decision required and its consequences.
  - profile: charter-service-contributor
    guidance_text: Section 8 holds the proposed logical mappings, kept apart from the domain contracts in sections 1 to 7.
---

<!-- cspell:ignore Workstream deprioritise behaviour timebox normalise authorised organisational realisation realisations unranked judgement favourable unfavourable -->

# Open Book, Workstream D: decisions on relationships, values, interview, principles and contracts

This package gathers the open items of Workstream D for one design discussion with the Architect and K4. It is built
from existing research and does not repeat it: each item quotes the wording that stands today, gives bounded
alternatives with an example, and states the decision required and its consequences. It stops where that is enough to
decide.

Nothing in this package is decided or built unless it is labelled [observed] or [approved direction]; every
alternative and recommendation is a proposal.

**Sources, pinned.**

- spec-kitty-charter `main` at `2f2e178` (it holds #748, #751 and the E4 notes);
- spec-kitty-open-packs `main` at `7bb23fb` (it holds I-1's content, open-packs #394). `main` has since moved (#398,
  #399); of the artifacts cited here, only `DIRECTIVE_039` changed (§4, #371-a);
- E8's limitations reassessed (`docs/plans/engineering-notes/limitations-reassessed-2026-12-12.md`)
  on `claude/e8-release-readiness` at `e82f005`;
- E1's I-1 specification on `claude/e1-applicable-environments` at `4227642`;
- the dispatcher's decision sheet of 12 December for U-1's referrals (unversioned, quoted in §4).

Where a source is a branch, a branch may not persist; the hash is the reference.

**Labels.** [observed] seen in code, content or a run; [documented] stated in a record; [documented, relayed] stated
in a message or transcript that is in no repository; [approved direction] the Architect's; [interpretation] and
[recommendation] this package's. "Candidate" marks wording proposed but not decided. [observed] items citing a run or
a pull request are carried from that record and were not re-run for this package; items citing open-packs `main` at
`7bb23fb` were read at that commit.

**Identifiers.** Several sources number their items R1, R2 and so on. Here they are prefixed, except inside
quotations and in D.2-1's table, which keeps the source's R1 to R8: E8-R1 to E8-R3 (E8's referrals), U1-R2 to U1-R5
(U-1's content referrals), DA-R1 to DA-R8 (D-A's responsibilities, §6), and "request R3" for the book-project worked
example's requests. E4 and E5 name sessions; composition rules are written "rule E4".

**Boundary.** Sections 1 to 7 are domain contracts and decisions. Section 8 holds proposed logical mappings (which
field, relation or kind would carry a decision). A mapping is never the decision.

## Decisions at a glance

| Item | Decision required | Recommendation |
|---|---|---|
| [RS-1](#rs-1-replacement-or-conditional-specialization) | Does an overrider's own applicability decide whether it replaces or specializes its target? | Keep the current reading as the rule; make it explicit in the domain text |
| [RS-2](#rs-2-what-a-relationship-carries-at-adoption-e8-r1) | One policy for `requires`, `suggests` and `rejects` at adoption | `suggests` adopts only when the asker opts in (default 0 hops); an unmet `requires` is reported; an anti-pattern in force reads as a prohibition |
| [RS-3](#rs-3-failure-isolation-e8-r2) | Does one unreadable pack refuse the whole offering? | Isolate it in the offering; keep refusing a composed read whose closure holds it |
| [RS-4](#rs-4-the-shape-of-a-removal-entry-e8-r3) | How a derived pack states a removal | Defer until RS-1 is ruled |
| [V-A](#v-a-creeds) | Accept CR-1 to CR-8; amend ADR-0014 D-4 (budget no longer the creed's shape) and D-1 (bias is tenets now) | Accept; defer elicitation form and representation |
| [V-C](#v-c-attributed-value-assessments) | Accept VA-1 to VA-6; amend ADR-0028 so that impacts are attributed statements | Accept; carrier open between three non-exclusive options |
| [I-A](#i-a-the-question-bank) | Supersede ADR-0014 D-4's "No authored question bank" | Supersede by ADR; realize the bank in existing kinds first |
| [P-1](#p-1-principle-identity) | Should a principle have its own identity? | See D.1 |
| [P-2](#p-2-soft-relationships-at-adoption) | What a soft relationship does at adoption | Same decision as RS-2 |
| [P-3](#p-3-what-an-unscoped-artifact-carries) | What an unscoped artifact carries into an action | Content now; decide the rule |
| [U-1 R2 to R5](#4-u-1-content-referrals-r2-to-r5) | Nine content decisions on open-packs directives: U1-R2 to U1-R4, four cases under U1-R5, #371-b and #371-c (#371-a is done) | See §4 |
| [D.1](#5-d1-principle-and-paradigm) | How Principle and Paradigm are represented | Option 1 now (existing kinds, principle citation); option 2 only on evidence |
| [D.2](#6-d2-collaboration-contracts-d-a) | D-A: eight responsibilities, seven collaborations, the name of DA-R5, the mapping onto the logical architecture | E5: (a), (b), open, (c) |
| [W40](#7-wayfinder-40-the-exchanges) | Six restated exchanges: X-37 to X-40, X-42 and X-75 | E5: per row |

## 1. Relationships and composition (E8-R1 to E8-R3)

### RS-1. Replacement or conditional specialization

**Wording today** [documented, `docs/architecture/composition-and-activation-rules.md`, rule E4, amended 2026-12-12; the
"provisional" sentence sits in its chain rule (1)]:

> `ov` holds only for an overrider `E` whose winner writes no applicability condition, a **replacement**. An overrider
> that writes conditions is a **conditional specialization**: it hides nothing and satisfies no requirement (E5), so a
> floor item it overrides stays in force […]. Adoption still never reads the environment (D4) […]. This is a
> provisional resolution that conforms to the I-1 rulings; the question of replacement versus conditional
> specialization stays open for the Architect's relationship-semantics discussion (E8 R1).

The behaviour is confirmed, not final (#748 for items, #751 for profile selection, which marks each candidate as the
effective reads mark it). In the shipped example, org-base's `java-conventions-while-implementing` overrides built-in's
`java-conventions` under `activity any_of [implementation]`: during implementation the original is inapplicable with
`replacedBy`; during analysis it applies; with the activity unstated it is undetermined, with `replacementUndetermined`
[observed, #748's run]. In profile selection, both profiles are then undetermined and tie [observed, #751's scenario].

**Alternatives.**

| | Reading | Trade-off | Example |
|---|---|---|---|
| (a) Today | An overrider's own conditions decide: none means replacement, at adoption; some means specialization, decided per read | No new relation; the publisher's conditions carry the intent. An author cannot say "replace wherever I apply, and hide the original elsewhere too" | The Java styleguide pair above |
| (b) Declared mode | `overrides` carries an explicit mode, `replace` or `specialize`, defaulting to today's inference from conditions; conditions only scope it | Intent is stated where it matters. Adds a field authors must understand; most will leave the default | The same pair, marked `specialize` |
| (c) Always replacement | Any overrider hides its target at adoption, as before #748 | Simplest; brings back L22 (E8's limitation "An inapplicable override hides its target"): an overrider that does not pertain leaves no applicable guidance | During analysis, neither Java styleguide applies |

**Decision required.** Accept (a) as the rule, choose (b), or return to (c).

**Consequences.**

- (a): rule E4's "provisional" is removed; nothing on the wire changes; core's seam is as #748's change fragment states.
- (b): a contract field and a pack-schema field; with the default inferred from conditions, content changes only where
  an author opts in.
- (c): reverts #748 and #751's marking; core keeps reading the skipped report.

[recommendation] (a). It keeps D4 and adds nothing to the grammar. The publisher states conditions; the adopter
decides adoption; the consumer reads the mark. Write the rule into the domain text without "provisional".

### RS-2. What a relationship carries at adoption (E8-R1)

**Wording** [documented, E8-R1]:

> One policy for three questions: whether an unmet `requires` refuses, or is reported; whether a cascade adopts what a
> `suggests` edge reaches; how an anti-pattern in force is presented as a prohibition, not as guidance.

Today a cascade's `depth` defaults to unlimited (ADR-0059 D2). One cascade adopted 125 artifacts against 16 with
`depth: 0`, and nothing records why [observed, E4 five-pack run, step S10]. The action context already treats
`suggests` as a suggestion [observed]. The J2 direction, "Prefer explicit adoption over implicit universal inclusion",
was given for absent kinds and presets [approved direction]; E8 reads it as pointing to a default of 0 hops
[interpretation, E8].

| Question | Options | Recommendation |
|---|---|---|
| `suggests` | (a) unchanged: adopts on a cascade, `depth` unlimited by default; (b) default 0 hops: `suggests` targets are reported as suggestions with their path, and the asker opts in with `depth` (E8's proposal); (b′) never adopts, whatever `depth` says (the knowledge note's P-2 wording); (c) a new non-adopting relation | (b) |
| Unmet `requires` | (a) silent, as today (E8 L4; reconnaissance note A4, item (e)); (b) reported on the read and the write; (c) refused | (b) |
| Anti-pattern in force | (a) served as guidance; (b) served as a prohibition with its severity | (b) |

**Decision required.** One policy across the three. The `suggests` row amends ADR-0059 D2.

**Consequences.** (b) shrinks what a default cascade adopts, keeps `depth` for an asker who wants more, and records the
cascade path as the adoption reason (ES3, "Recorded reasons for establishment acts", revised assessment §4). (b′)
goes further and makes `depth` (the #408 amendment) pointless. Either changes activation results for a client that
relied on unlimited depth. `suggests` (c) adds a relation to the contract and the pack schema, and needs existing
`suggests` edges reclassified. `requires` (c) refuses a selection with an unmet `requires`, where (b) reports
it and lets the adopter decide. Anti-pattern (a) is what E8-R1's wording implies is served today [interpretation].
Implementation belongs to E2.

### RS-3. Failure isolation (E8-R2)

**Wording** [documented, E8-R2]: "Today one unreadable pack refuses the whole offering", by the operator ruling of
2026-10-31 recorded in `CharterRefusalCode.yaml`. E8's recommendation has two parts: list a broken pack in the
offering with an unreadable status and its fault, while the other packs stay listed; and keep refusing a read whose
closure holds the broken pack.

Since #745 (ruling B3-3, #704: a configured pack roots its own compose), the offering already isolates a closure that does not *compose*: it serves the others and lists the
failure in `refusedClosures`. An unreadable file (`pack_unreadable`) and `stale_input` still refuse the whole answer
[observed, `contracts/charter/changes/2026-12-12-per-closure-composition.md`]. So E8-R2 is now only about an unreadable
pack, and (b) would extend B3-3's shape to it.

**Alternatives.** (a) fail closed for everything, as today; (b) isolate in the offering, refuse composed reads that
need the pack (E8); (c) isolate everywhere and drop the pack from composed reads.

**Decision required.** Choose. (c) weakens authority silently, so it is listed only for completeness.

**Consequences.** (b) changes fail-closed semantics for listing only. It overlaps C-1's offering isolation (C-1: how
colliding ids are judged, #704), and the two can be ruled together.

### RS-4. The shape of a removal entry (E8-R3)

**Wording** [documented, E8-R3]: ADR-0030 decides that removal is distinct from deactivation and leaves the
representation open (decision 7).

**Alternatives** [interpretation, this package's]. (a) a removal list in the derived pack's manifest; (b) a relation
from the derived pack's artifact to the removed one; (c) an override with an empty replacement.

**Decision required.** None now: confirm that RS-4 waits for RS-1, because (c) depends on how `overrides` reads. The
options are listed so the dependency is visible, not for a choice in this discussion.

**Consequences.** Each needs a schema change in open-packs and a composition rule in Charter.

## 2. Values, Creeds and attributed assessments

### V-A. Creeds

**Wording** [approved direction for CR-1, CR-3, CR-4 and CR-6 to CR-8; CR-2 and CR-5 are E4's; the invariants in full are in the
[revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/), §3.1]:

> CR-1. A creed is not reducible to numbers. A holder's orientation has distinct parts: **tenets** […] and **value
> preferences** (relative importance or directional preference, possibly conditional, including what the holder will
> deprioritise under particular circumstances). Neither replaces the other.

CR-2 to CR-5: a tenet states its basis; adopting a principle does not adopt its practices; a creed never binds;
holders are shown side by side, never blended. CR-6: five provenance classes. CR-7: unknown, neutral, conflicting and
deliberately unexpressed are distinct. CR-8: a sparse creed is legitimate.

**Alternatives** (for elicitation; ADR-0014 D-4): (a) D-4's 100-point budget; (b) signed preferences on [-1, 1]
beside prose tenets; (c) no numbers in the creed itself, preferences held only where a calculation needs them.

**Example.** The book project's "Extensible −0.3" (prefer less extensibility) cannot be expressed in a 100-point
budget, and it drives alignment C2 [observed, the reference calculator, `scripts/analysis/values/`].

**Decision required.** Accept CR-1 to CR-8 as the creed's concept. Amend ADR-0014 D-4 so that the 100-point budget is
no longer the creed's shape (it may remain one elicitation technique), and D-1 so that a profile's bias is tenets now,
with numbers withheld until I8 (the perturbation-stability probe, #21; ADR-0014 D-3). Rule out (a) as the shape now;
leave (b) and (c) to the first consumer that needs numbers.

**Consequences.** Accepting needs an ADR that amends ADR-0014 D-4 and D-1; no later ADR amends either today (ADR-0028
supersedes ADR-0014 in part, and not D-1 or D-4), so until one lands ADR-0014 stands as written. Representation stays
open: where a creed is held, and whether a tenet cites a principle by
`kind:artifact-id#name` or by its own identity (P-1, D.1). Profile numbers stay withheld until I8.

### V-C. Attributed value assessments

**Wording** [documented and approved direction as labelled per invariant in the [revised assessment](/plans/engineering-notes/e4-revised-assessment-2026-12-12/), §3.2]: VA-1 an
assessment is an attributed claim with its rationale, and the rationale wins over a strength; VA-2 an author's and an
assessor's assessment are kept apart, never merged; VA-3 absent means unknown, a stated neutral is not unknown; VA-4 an
assessment informs and never refuses; VA-5 it may hold under an explicit condition; VA-6 Charter never derives one.

**Alternatives** (carrier, not exclusive): (a) in the author's considerations; (b) attributed statements any pack may
make, as `tension` already allows; (c) at establishment, by the holder.

**Example.** The organization's assessment of `avoid-gold-plating` exists only because an assessor could state it
without editing the open-packs artifact [observed, book-project worked example, request R3].

**Decision required.** Accept VA-1 to VA-6, and amend ADR-0028 (decision 1) so that impacts are attributed statements.

**Consequences.** Accepting needs an ADR that amends ADR-0028; until it lands, ADR-0028 stands as written. VA-2 rules out any carrier that makes an assessor edit the author's artifact; `enhances` and
`overrides` would do exactly that [interpretation, from the five-pack run].

## 3. Interview and intellectual representation

### I-A. The question bank

**Wording** [documented, ADR-0014 D-4]: "No authored question bank". The Architect's clarification of 12 December
settles the bank's character [approved direction]: useful, not exhaustive, with agent-formulated questions allowed and
existing kinds reused first.

**Alternatives.** (a) keep D-4 as is; (b) supersede the phrase by ADR and realize the bank with existing kinds; (c)
supersede and design a question-bank kind.

**Example.** The construction experiment (#731) built a question bank as a tactic, `book-interview-questions`, whose
steps are questions, with a `suggests` edge to the directive it informs, and read every statement back with who said
it [observed, `scripts/analysis/values/interview-experiment/`]. Its gap: no structured carrier for a value preference
(V-A).

**Decision required.** Supersede D-4's phrase by ADR (until then D-4 stands), and choose (b) or (c).

**Consequences.** (b) needs no schema change. Its `suggests` edge adopts the directive on a cascade until RS-2 is ruled.
No LLM inside Charter, no mandatory questionnaire and no new approval step [approved direction].

[recommendation] Supersede by ADR; realize the bank in existing kinds first, which is (b).

### P-1. Principle identity

Decided through D.1 below.

### P-2. Soft relationships at adoption

The same decision as RS-2's `suggests` row. Wording and evidence: the
[knowledge note](/plans/engineering-notes/e4-knowledge-composition-2026-12-12/), §6, P-2.

### P-3. What an unscoped artifact carries

**Wording** [documented, knowledge note §6]: the ownership rule spreads what a project-wide artifact reaches into every
action, past its authors' `scope`.

**Example.** `DIRECTIVE_034` (test-first) reached documentation actions through the unscoped `DIRECTIVE_041`, which
`requires` it [observed, knowledge note §2.3]. On open-packs `main` at `7bb23fb` (#394), both 034 and 041 carry
`applicability: medium any_of [source-code, machine-output]` [observed], so where `medium` is stated they are
inapplicable to documentation, and where it is not they are undetermined. Content option (c) has closed the example.

**Alternatives.** (a) unchanged; (b) what a project-wide artifact reaches keeps the `scope` its own authors gave it; (c)
fix by content only (scope `DIRECTIVE_041`, or I-1 conditions).

**Decision required.** Whether (b) becomes a composition rule; only the class question remains.

**Consequences.** (c) fixed this case and needed no ruling. Only (b) stops the class, and it changes reach for every
unscoped artifact.

[recommendation] Content now; decide the rule.

## 4. U-1 content referrals R2 to R5

U-1 (the open-packs curator session, archived) referred these on 12 December. U1-R1 (import `DIRECTIVE_032`'s tiered
calibration) was partly realized by E3's recovery [documented, open-packs #391]. Status is as observed on open-packs
`main` at `7bb23fb`.

| # | Question (decision sheet) | Recommendation then | State on `main` |
|---|---|---|---|
| U1-R2 | Replace `DIRECTIVE_028`'s file obligation with the guarantee? | yes | Not realized: the validation criteria still require `.kittify/memory/available_tooling.md` [observed] |
| U1-R3 | Make 039 and 055 opt-in rather than default-on? | yes | Partly: both state in their suitability text that "activation remains the adopter's choice"; both stay `enforcement: required`. No preset selects either. 055 is reached by `implementer-ivan`'s `suggests` edge and by a `refines` edge from the internal pack's build-identity directive, `SPEC_KITTY_BUILD_IDENTITY`; 039 is reached by a hard edge, architecture's `deep-module-design` `requires` it [observed] |
| U1-R4 | `DIRECTIVE_052`: a field or prose? | open | Prose: 052 names its tension with `DIRECTIVE_024`, `DIRECTIVE_025` and the smallest-diff tactic in an integrity rule; no `tension` edge, and `RECONCILE_CHANGE_SCOPE_TENSIONS` reconciles 024, 025 and the tactic but not 052, which `suggests` it and which its scope names in prose [observed] |
| U1-R5 | Four further force mismatches: which side yields in each? | open | All four still stand on `main` [observed]; listed below |
| #371-a | Keep "environmental forces" in the Suitability text? | kept by the dispatcher | At `7bb23fb` the phrase is gone ("teams that face these conditions", `c83b635f`); restored on `main` by open-packs #399 (`bab05cd2`) [observed]. Nothing left to decide |
| #371-b | Make 039's TDD criterion defer to `DIRECTIVE_034`? | referral | Realized in prose: the intent says the test rule and the criterion "defer to DIRECTIVE_034 for scope", and the TDD rule names 034; the criterion itself still reads "New behavior is test-driven and covered by relevant automated tests" [observed] |
| #371-c | Make 055's collector and peer rules conditional? | referral | Only in the intent: "Its collector and peer rules apply only where the team has a collector or a peer compatibility check"; the collector and peer integrity rules and their criterion stay unconditional [observed] |

**U1-R2. Wording** [observed, `DIRECTIVE_028`]: "`.kittify/memory/available_tooling.md` captures the chosen local tools,
missing-tool decisions, and any remediation guidance for the session." Alternatives: (a) keep the file; (b) state the
guarantee (the choices are visible and recorded) and leave the file as one way to meet it. Consequence of (b): an
outcome obligation instead of a procedural one; no consumer is forced to keep a file. [recommendation] (b).
*A note on sources:* E3 reads `DIRECTIVE_028` as having no file obligation; its second validation criterion, quoted
here, names the file. The decision sheet's "the guarantee" is defined in no record found, so (b) is this package's
reading [interpretation].

**U1-R3. Alternatives:** (a) keep as now, opt-in by the adopter's activation, with suitability prose; (b) remove them from
any default selection and from cascades over `suggests` (RS-2 does the latter); (c) move them out of `foundation` into
their own packs. Consequence of (c): a pack-level choice, visible in the offering. [recommendation] (a) with RS-2,
which stops the `suggests` path to 055. RS-2 does not stop the `refines` path to 055 from the internal pack's
`SPEC_KITTY_BUILD_IDENTITY`, since the cascade walks `refines` too (ADR-0059 D2). Nor does it stop 039: a cascade that
adopts `deep-module-design` adopts 039 over `requires`. Making 039 opt-in needs (b) to cover that edge too (content:
`requires` → `suggests`), or (c).

**U1-R4. Alternatives:** (a) prose, as now; (b) `tension` edges from 052 to 024, 025 and the tactic, and
`RECONCILE_CHANGE_SCOPE_TENSIONS` `reconciles_tension` 052 as well; (c) both. Consequence of (b): the tension is served
in tensions in force, which prose is not. [recommendation] (c): keep the prose, add the edges.

**#371-b and #371-c. Alternatives:** (a) leave the condition in the intent, as now; (b) carry it into the criterion and
rules themselves (for 039, "New behavior with a lasting regression risk is test-driven"; for 055, each collector and peer
rule opens with its condition); (c) express it as I-1 applicability conditions where a facet fits. Consequence of (a): a
reader of the rule alone sees an unconditional obligation. [recommendation] (b), content only, in open-packs.

**U1-R5. Provenance:** U-1's message to the dispatcher of 12 December, 11:15Z, never written to a repository, recovered
from the dispatcher's transcript [documented, relayed]: "Each needs a ruling on which side yields." Checked against
open-packs `main` at `7bb23fb` [observed]:

| Case | The declared force | The text | Bounded alternatives |
|---|---|---|---|
| U1-R5-1. `QA_005`, `QA_006` | `enforcement: lenient-adherence` | QA_006: "FAIL when no written charter exists, regardless of findings"; "out of policy outright". QA_005 fails only where no justification is recorded, which fits its force; U-1 named it, and the case is QA_006's | (a) the force yields: `required`; (b) the text yields: an unchartered session is a recorded deviation; (c) split: the charter's existence is a separate required rule, the timebox stays lenient |
| U1-R5-2. SPDD `DIRECTIVE_038` and tactic `reasons-canvas-review` | 038: `lenient-adherence` | The tactic's outcomes "(b) unrecorded scope drift (block), (c) safeguard violation (block)" | (a) the force yields; (b) the tactic yields: drift is recorded, not blocked; (c) split: a safeguard violation blocks, scope drift is a recorded deviation |
| U1-R5-3. `ACTION_ITEM_ATTRIBUTION` | `enforcement: required` | "The em-dash separator (—) is canonical; tolerate en-dash or hyphen only during extraction, normalise before the final response" | (a) keep: formatting binds as required; (b) the text yields: delete the separator rule from the directive, since the `meeting-minutes-format` styleguide already states it; attribution stays required |
| U1-R5-4. Procedure `agent-self-declaration` and `DIRECTIVE_049` | 049: `enforcement: advisory` | The procedure's first step, with no condition: "Before substantive work, state the agent's role and the task scope. Then state every hard constraint that governs the work" | (a) the force yields: 049 `required`; (b) the procedure yields: its steps say "where 049 is adopted" and carry no stronger force than 049 |

[recommendation] U1-R5-1 (c), U1-R5-2 (c), U1-R5-3 (b), U1-R5-4 (b). In each, the stronger text keeps only what the publisher
clearly means to bind, and the rest takes the declared force. Content only, in open-packs.

**Decision required.** U1-R2 and U1-R3 confirm; U1-R4 choose; U1-R5 one choice per case;
choose where the condition lives for #371-b and #371-c; nothing for #371-a, which is done (#399).

## 5. D.1 Principle and Paradigm

The domain concept was approved on 12 December [approved direction]; its representation is open. No schema migration,
mandatory field or inheritance hierarchy is proposed.

**What the content shows** [observed, open-packs `main` at `7bb23fb`; 400 principles: 71 on paradigms, 329 on styleguides]:

- One idea, written separately in different packs:
  - "One source of truth" (testing, `specification-by-example`) and "Preserve a single source of truth" (foundation,
    `boring-code-review`);
  - "One language for everyone" (testing, `behaviour-driven-development`) and "Experts and developers share one
    language" (architecture, `domain-driven-design`);
  - "Living documentation" (BDD), "Documentation that keeps pace" (`specification-by-example`) and "Documenting the
    system" (`testing-principles`).
- The same name in three language packs: "Quad-A test structure" in `java-conventions`, `python-conventions` and
  `typescript-conventions`.
- A paradigm reaches its rules two ways: `trunk-based` `requires` three directives; `tests-as-scaffold-not-friction`
  names `DIRECTIVE_041` and `DIRECTIVE_054` in prose, and they reach it the other way, each `refines` the paradigm, so
  adopting 041 on a cascade adopts the paradigm.

**Options.**

| | Option | Readability | Source fidelity | Composition across packs | Consumer retrieval | Adoption kept distinct |
|---|---|---|---|---|---|---|
| 1 | **Existing kinds and relationships.** Principles stay ordered fields (ADR-0067). A principle is cited as `kind:artifact-id#name` (paradigm or styleguide; the name is the anchor). A paradigm reaches its rules by relation only where adopting it should adopt them | High: unchanged files | High: the author's wording and order stay | A second pack cites the first's principle; equivalence across packs is not stated | Read the paradigm; a citation resolves to it | Yes, if RS-2 stops `suggests` adopting |
| 2 | **A dedicated `principle` kind**, related to paradigms and styleguides by an existing relation | Lower: one idea, one more file | Medium: the paradigm's ordered list becomes references | Packs share one principle by identity | Read and list principles directly | Yes, if the relation does not adopt |
| 3 | **Minimal: a glossary term per shared principle**, which principles may reference | High | High: wording unchanged | A glossary is already cross-pack | Through the glossary | Yes: a term carries no obligation and relates to no practice |

**Example, option 1.** A project creed tenet "We keep one source of truth" cites
`paradigm:specification-by-example#One source of truth`. Adopting the tenet adopts no directive (CR-3).

**Example, option 2.** `principle:single-source-of-truth`, related from `specification-by-example` and
`boring-code-review`. Both packs must agree on the shared id.

**Example, option 3.** Glossary term `single-source-of-truth` in a shared glossary; each principle entry names the term.
Equivalence is stated once; the principle's wording stays the author's. As with option 2, a third pack has
to know the shared item exists.

**Decision required.** Choose a representation, or confirm option 1 for now with a trigger for option 2.

**Consequences.** Option 1 needs only a citation convention and serves P-1 and V-A's tenet basis. Option 2 adds a kind
to the contract, the pack schema and the graph rules. Option 3 needs a reference field on a principle entry.

[recommendation] Option 1 now. Revisit option 2 when two independently published packs need to share one principle by
identity, not merely by similar words; option 3 is the lighter path to that if equivalence is what is needed.

## 6. D.2 Collaboration contracts (D-A)

*Supplied by E5.* Source of record: wayfinder branch `claude/open-book-wayfinder-40` at `7e74964`,
`docs/research/operation-open-book/wayfinder-issue-40-package-items.md`, with the fuller account, `R1` to `R8`, the
mapping and `K-1` to `K-7` in full in `wayfinder-issue-40-input.md`, annexes A to C. Wording is quoted from wayfinder
`main` at `dcc4f32` unless another commit is named. Every item is Candidate. In this section, R1 to R8 inside quotations
are D-A's responsibilities, DA-R1 to DA-R8 elsewhere.

**Frame** [approved direction]: Charter is "a purely deterministic service"; actors assess "applicability and
suitability where judgement is required" (direction of 12 December, part 2). "Charter itself does not require an LLM.
Its consumers are not subject to that restriction" (clarification of 12 December). The boundary is established; its
formulations below are open.

### D.2-1. The eight responsibilities, DA-R1 to DA-R8

**Wording** [documented, Candidate, `knowledge-establishment-and-guidance.md`, "Responsibilities"]:

| | Responsibility | Decides | Does not own |
|---|---|---|---|
| R1 | "**Authoring and maintaining** ways of working" | "What a practice says; its rationale; the benefit intended; the circumstances and forces it is written for and against; alternatives; when it is revised or retired" | "Whether anyone adopts it. Its force anywhere" |
| R2 | "**Representing and offering**" | "The form, and what a publisher states for material to be offered" | "The meaning of the kinds and relations, which is the Charter domain's. The material" |
| R3 | "**Discovering and assessing** what is offered" | "Nothing; it is a reader's act of judgement" | "Selection" |
| R4 | "**Selecting and composing**" | "Which ways of working to propose for an environment, and why; which relationships to add between material from different authors" | "Putting anything in force. The relationships authors stated" |
| R5 | "**Adopting** (putting in force)" | "That a selection is in force for an environment; the force of each item there; what may relax it; which revision is taken up and when" | "Who holds the authority: the organisational domain locates that" |
| R6 | "**Resolving** what pertains" | "Nothing about the work. How established items combine, by stated rules" | "Content. Force. Suitability. Compliance. Enforcement" |
| R7 | "**Keeping history intelligible**" | "Nothing" | "Judging past work" |
| R8 | "**Using** what applies during work" | "How to do the work; what suits; whether to report a deviation; when to ask again" | "The answer. Any copy that competes with it" |

"R3, R4 and R8 are judgement. R5 is authorised decision. R6 is the only one that is purely deterministic. R1 is
knowledge work, and R2 and R7 are keeping."

**Alternatives.**

- (a) Accept the eight as the division: a stable vocabulary for Charter, Open-Packs and consumers. Cost: eight more
  names beside the logical architecture's ten.
- (b) Accept the division by kind only (judgement, authorised decision, deterministic, keeping). Lighter. Cost: the
  collaborations cite DA-R numbers.
- (c) Fold DA-R3 into DA-R4, and DA-R7 into its three keepers. Cost: loses reading what is on offer with no software as a
  responsibility in its own right; a pack's independent usefulness depends on DA-R3 standing alone.

**Decision required.** (a), (b) or (c). E5 recommends (a).

**Consequences.** Settles who judges, who decides and what is deterministic. It does not settle realisations,
guarantees G-K1 to G-K15 or exchanges X-73 to X-80.

### D.2-2. The seven collaborations, K-1 to K-7

**Wording** [documented, Candidate, `guidance-collaborations.md`; the purposes in full]:

- **K-1. Reading what is on offer, with nothing but the material.** "A person or an agent decides whether a collection
  of ways of working is worth adopting, and learns from it, before anything is installed, registered or selected."
- **K-2. Establishing what a group will work by.** "Ways of working are chosen for an environment, looked at, and put
  in force by someone entitled to."
- **K-3. Asking what applies to a piece of work.** "Anyone establishes which expectations pertain to a piece of work,
  and how strongly, without following a recipe or invoking anything."
- **K-4. Competing expectations.** "Where two expectations that bind cannot both be met, the conflict reaches someone
  who may judge it. It is not settled by the performer, by a tool or by reading order".
- **K-5. What applies changes while work is under way.** "Work continues under what applies now, and what applied
  earlier can still be told apart from it."
- **K-6. Reading an old decision.** "Someone looking at earlier work, a decision or a piece of assurance evidence can
  tell what applied when it was done."
- **K-7. A coordinator and a performer using what applies.** "Those who coordinate and perform work, under any
  arrangement, use applicable governance without reproducing it."

**Alternatives.**

- (a) Accept the seven as the situations a realisation must serve. Cost: each names Candidate guarantees and exchanges
  that are then presumed.
- (b) Accept the purposes only; participants, order and guarantees stay Candidate. Example: K-5's purpose stands while
  its uptake mechanics wait on N3.
- (c) Accept a subset: K-1 to K-3, which the first applicable-environment increment exercises.

**Decision required.** (a), (b) or (c). E5 recommends (b).

**Consequences.** Under (b), the collaborations become the stated intent that journeys J1 to J12 are checked against,
with no contract detail ratified.

### D.2-3. DA-R5, named "Adopting"

**Wording.** Historical (branch at `3421071`): "R5 | **Establishing**". Documented, Candidate: "R5 | **Adopting**
(putting in force)", with "R5 is named *Adopting* so that it is not read as the logical architecture's *Establishing
what applies*, which is R6."

**Alternatives.**

- (a) Keep "Adopting": no collision with *Establishing what applies*, and it matches ruling D4, "Separate established
  adoption from operational applicability". Cost: the rest of the reference says "establish" for this act (X-30,
  X-74, X-78; the clarification's "recommendation, confirmation and establishment").
- (b) Return to "Establishing": one word throughout; the collision returns.
- (c) Two acts: adopting material into a Charter, and establishing a Charter for an environment. Example: an
  organization adopts a security pack once and establishes its Charter for each project. Cost: DA-R5 splits.

**Decision required.** (a), (b) or (c). E5 makes no recommendation; (c) deserves a hearing because the Architect's own
wording uses both verbs. [interpretation, E4] Under (a), this package's wording stands: "adoption" in RS-2 and D.1 is
the selection put in force, environment-free under D4. Under (c), that act would be read as establishing a Charter for
an environment, and RS-2's and D.1's "adoption" would be renamed to match.

**Consequences.** Under (a) or (c), wording elsewhere follows; under (c), the glossary gains a distinction.

### D.2-4. The mapping onto the logical architecture's ten

**Wording** [documented, Candidate, `knowledge-establishment-and-guidance.md`, "How these relate to the logical
architecture"; added at landing "as the implementer's reading" (wayfinder issue 40)]: DA-R6 is "*Establishing what
applies*"; DA-R8 is "*Performing work*; *Coordinating work* where the asker is a coordinator"; DA-R7 is "In part
*Operational record*; in part *Establishing what applies*, for its references"; DA-R1 to DA-R5 are "Not among the ten",
DA-R5 being "An authorised decision by whoever may decide, located by *Establishing who may decide*".

**Alternatives.** (a) accept the mapping: five of eight then lie outside the ten, which gives the logical architecture a
stated boundary; (b) drop it, keeping DA-R1 to DA-R8 unmapped, so nothing false is asserted; (c) put it to the logical
architecture as a question: do the ten cover authoring, offering, composing and adopting ways of working, and where
does DA-R5's authorized decision belong?

**Decision required.** (a), (b) or (c), independently of D.2-1. E5 recommends (c).

**Consequences.** Under (a), *Establishing what applies* is read as purely deterministic resolution. Under (c), a design
question is added to the logical architecture, and DA-R1 to DA-R8 stand on their own.

## 7. Wayfinder #40: the exchanges

*Supplied by E5* (wayfinder PR #45 at `7e74964`), from `docs/architecture/domain/charter-domain.md`, "Charter composition exchanges"; historical
wording from wayfinder `main` at `5722e8f`.

| Item | Historical | Documented, Candidate | Alternatives | E5's recommendation |
|---|---|---|---|---|
| W40-1. X-37 | "Candidate Charter", "Query: the answer, as advice": "A proposed selection with rationale, alternatives, conflicts and what it would bring into force. Inspectable, not in force." | "Consequences of a selection": "For a selection the asker proposes: what it would bring into force, what it requires, which stated tensions and exclusions it contains, and what would change against what is in force. Deterministic. Inspectable, not in force. The proposal and its rationale are the selector's." | (a) confirm: Charter never proposes; (b) add a deterministic enumeration of the compositions that satisfy stated constraints, for example "every selection that includes the security floor and excludes nothing I named"; (c) keep the old name, narrowed, which reads as judgement | (a) now; (b) as a separate exchange if a consumer needs it. K-2 depends on it |
| W40-2. X-38 | "Approach recommendation", "as advice": "Which applicable approaches suit the situation, and why, with trade-offs." | "Applicable approaches, with their authors' accounts": "The approaches that pertain to the circumstances the asker stated, each with what its author says of where it serves: favourable and unfavourable circumstances, benefits, costs, alternatives and stated relationships. Not ranked, and not a recommendation. Which suits is the actor's judgement." | (a) unranked always; (b) unranked by default, ordered by a formula the asker supplies, for example "order by my stated weights for speed and safety" | (b): under (a) the phrase is stricter than the boundary requires |
| W40-3. X-39 | "Where selected elements compete, support or exclude one another, and what each choice would cost." | "[…] in the words their authors gave. What each choice would cost here is for the actor to weigh." | (a) confirm; (b) also say what may still be returned: a cost an author stated, and what a selection deters per declared value | (b): bears on V-C |
| W40-4. X-40 | "A relevant change may make a selection or activation unsuitable. A request for attention." | "Something a selection or activation draws on has changed, and what changed. A request for attention. Whether the selection still suits is the holder's judgement." | (a) every change notifies; (b) filtered by a declared interest, for example "changed force or withdrawn items, not rewording" | (a) now; record (b) as a need under N3 |
| W40-5. X-42 | "Selection advice request": "Which ways of working suit this context?" | "Selection information request": "What is offered that pertains to these circumstances, and what do its authors say of it?" | (a) confirm; (b) merge with X-38's request side | (a) |
| W40-6. X-75, withdrawn | Branch `claude/wayfinder-charter-domain-evolution` at `3421071`: X-37 restated, plus "Where values are declared, it may add […] per value, what the selection enables, deters, leaves neutral or leaves unknown." | "X-75 […] is withdrawn as a separate exchange: it is the same exchange as X-37 (restated) […] Its id stays so that references to it remain stable." | (a) confirm, and move the value-calculation note into X-37's row; (b) reinstate X-75 for the value calculation only | (a) |

**Decision required.** One choice per row.

**Consequences.** Recommending a composition is a consumer's act with no Charter exchange (W40-1 (a) and (b)). K-3
uses X-38 for discretion; K-5 opens with X-40's notice, which N3 relies on being a notice, not an update. W40-6 (a)
adds one sentence to X-37's row. [interpretation, E4] W40-2 (b), W40-3 (b) and W40-6 (a) are where the value
calculations of the E4 note (C2, alignment) would surface, and W40-3 (b) bears on C2 in particular; they hold to VA-4 and VA-6.

**E5's limits.** Prepared by one session from the landed pages and its own earlier branch; nothing was executed. The
rationale for withdrawing X-75 and for renaming DA-R5 is reconstructed from the landed pages, since both changes were made
at landing by another session.

## 8. Proposed logical mappings (not domain contracts)

| Decision | Possible carrier | Notes |
|---|---|---|
| RS-1 (b) | `mode` on an `overrides` edge | Only if (b) is chosen |
| RS-2 | cascade default `depth: 0`, `depth` to opt in; `reason` with the cascade path | E2 |
| V-C (b) | statements in any pack, shaped like `tension` | Attributed by the stating pack |
| I-A (b) | a tactic or procedure whose steps are questions; glossary term ids as question ids | Shown in #731 |
| D.1 option 1 | `kind:artifact-id#name` | A citation convention, no schema change |
| D.1 option 3 | a term reference on a principle entry | One optional field |
| D.2-4 (a) | D.2-4's wording, recorded as a mapping (in full in E5's input, annex B) | Only if D.2-4 (a) is chosen |
| U1-R4 (b) | `tension` and `reconciles_tension` edges | Existing relations |
