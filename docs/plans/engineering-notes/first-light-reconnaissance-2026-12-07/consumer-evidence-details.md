---
title: "First Light: consumer evidence details"
description: The reference case composition matrix and its review, semantics checks Q1 to Q6, consumption without core, and the adoption and elicitation reports.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief
  - architecture/composition-and-activation-rules
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the row-level evidence, the commands behind it and the review that qualified it.
  - profile: governance-lead
    guidance_text: Read the corrections and the independent review before relying on any single row.
---

# First Light: consumer evidence details

**Status: investigation note, not a decision.** These are the first-stage records that
[Consumer evidence](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/consumer-evidence/) cites, kept as written apart from
terminology alignment. Local scratch locations are named only to describe how the work ran; their contents
are not retained, except where this page reproduces them. The candidate project pack they
describe was an experimental specimen built in a scratch directory. It was never committed,
registered for a consumer or activated, and it is not the undertaking pack of slice M4.

<!-- cspell:ignore REPR CHAL MISUND UNREC unadopted unaddressable -- classification and row codes used only on these pages -->

<!-- cspell:ignore authorisation authorised authorises behaviour -- verbatim quotations of the British-English ratified page -->

Read in this order: the corrections first, because they qualify the rows below them.

## 1. Corrections after review

These follow from the qualifications and the follow-ups.

| Reconnaissance statement | Corrected position | Evidence |
|---|---|---|
| "Every adaptation can be composed; the obstacle is content, not the model" | **Qualified.** Charter can *express* every ratified practice: it validates and resolves (34 in force on `main`). The resolved result is **not a faithful normative composition**: <br>• at least 8 obligations Wayfinder never ratified come into force through reused artifacts (over-reach), and the candidate gives its local directives enforcement levels the ratified page doesn't specify; <br>• edge `reason` caveats are dropped from the effective graph (0 of 31 kept); <br>• a `requires` target not in force is silent (DIRECTIVE_047 without `audience-oriented-drafting`; `requiredNotInForce` empty); <br>• `refines` adds its target alongside rather than narrowing it. <br>Part of the gap is therefore model and representation, not content alone | A (OBS) |
| Specific artifact verdicts | DIRECTIVE_032 contradiction: **confirmed**. DIRECTIVE_029: a **narrower** conflict (unattended automation only). `bare-sha-citation`: a **tension**, not a contradiction. Terms practice "equivalent": **refuted** (the glossary tactic adds a promotion lifecycle). Domain modeling and evidence: understated | A |
| `overrides` replaced 045 and 029 | Observed on **rc.3 only**. In the `main` run nothing was overridden and no `overrides` edge appeared. **Unresolved:** the semantics check did not test `overrides` | A (OBS), HYP |
| "Declined artifacts stay out" | Only under explicit selection. The unlimited cascade has no deny list and pulled in DIRECTIVE_003 and 045 | A (OBS) |
| Cascade breadth (159) is friction | **Intended behavior**, but with an undocumented consequence: cascaded targets are stored as `selected`, so a suggestion becomes binding and cannot be told apart from a deliberate choice. Default depth is unlimited and counts `suggests` hops. Presets never cascade | B Q1 (OBS on both builds; DOC) |
| Unapplied presets' `must_have` binding is possibly a defect | **Intended** (ADR-0031, rule C31, `enforce-org-presets.md:101-102`): an org floor binds without the preset being applied. The glossary entries "Activation preset" and "Governing preset" contradict this | B Q2 |
| Locked profile vs its required DIRECTIVE_028 | Intended by rule. The **outcome is undocumented**: the requirement is `not_selected`, with no marker and no skipped-report entry | B Q4 |
| `default` preset "every built-in artifact is effective" vs 6/429 | **Wording defect in Open Packs**, inherited from Core's old "unset key activates everything" rule. The service follows ADR-0053 d10 as documented. The same wording is in open-packs `docs/organisations/index.md` and a Charter test fixture | B Q5 |
| Knowledge accessibility vs binding | Consumers *can* tell in force from not in force (`state`, `reason`, `required`, `policy`, `appliesThrough`). There is **no "reference only / informative" notion**. A `suggestion` marker appears only on inactive `suggests` targets. Templates and assets cannot be activated and are served only by pack reads (top-level pack templates are not served at all) | B Q3; C §3 |
| ADR-0084 / ADR-0085 concepts | **Live inheritance:** implemented (0085 d1). **Activation** = the service's stored document: implemented (0084 d1). **Revision pinning:** a pin is a *pack version label*, not a revision; **not honored** on `main` (0085 d2, justified gap). **Adoption evidence:** **defined by neither ADR**; the nearest notions are acknowledgement-by-update and citing the governance fingerprint | B Q6 |
| C2 restorations R1 and R2a | **Already done** in open-packs draft PR #364 (CI green, reviewed, awaiting the operator's content ruling). R2b and the template nodes without files are with #196. #363 corrects C2: the blank audience template exists upstream (`bf3d526`), and no historical journey template ever existed (only a gist) | C §1 |
| User journeys | **Narrowed:** Wayfinder demonstrated **no** journey-template requirement. Four continuity questions are **deferred archaeology**; no restoration is commissioned on Wayfinder's account. #364's journey template rests on the operator's #363 ruling, not on Wayfinder | C §2 |

---

## 2. Composition matrix of the reference case

Operation First Light, investigator C1. Written 2026-12-06. Research evidence only: not guidance, not an
adoption proposal, not an activation. Nothing was written to any repository checkout, and no candidate
was activated as Wayfinder's governance.

### Inputs and pins

| Source | Revision | Used for |
|---|---|---|
| `spec-kitty/wayfinder` | `main` `16bd52ea` | `docs/operations/ways-of-working.md` (ratified at `9408114`, recorded 2026-12-05), ratification and direction records, prior composition research |
| `spec-kitty/spec-kitty-open-packs` | `main` `88c38e6b` | the offering: `packs/{foundation,writing,architecture,planning-analysis,refactoring,testing}` |
| `spec-kitty/spec-kitty-charter` | `main` `80f820fa` | composition and resolution semantics (`docs/architecture/composition-and-activation-rules.md`, `resolution-model.md`, `logical-model.md`, ADR-0059, ADR-0077), contract schemas, pack-doctor and the service built from this commit |
| Charter service release | `service-v0.1.0-rc.3` (native, from investigator A's verified download) | a second, released resolver; used read-only from A's directory, own instance on port 18093 |

Scratch layout (all under `(scratch evidence, not committed)`):

- `candidate/config-root/packs/wayfinder-ways-of-working/` - the candidate project-level pack (12 directives, 1 anti-pattern, 1 preset, `drg/fragment.yaml`, derived manifest).
- `candidate/config-root/packs/{foundation,...}` - unmodified copies of the six built-in packs in its closure.
- `candidate/activation-rc3.json`, `candidate/activation-main-resolved-config.json` - the activation documents used.
- `logs/` - every command output, numbered; `logs/COMMANDS.md` lists the commands.

Tags: **OBS** observed in a run here; **SRC** source-supported (file and line cited); **DOC** documented intent
(an ADR, guide or direction says so, not verified in behavior); **INF** inference; **HYP** unresolved hypothesis.

Gap classes: **MISUND** existing capability misunderstood; **DISC** discoverability or documentation; **CONTENT**
missing or unsuitable content; **FRICTION** composition friction; **DIST** distribution or consumption;
**DEFECT** implementation defect; **REPR** representational limitation; **DECISION** unresolved product or
architectural decision.

### How the candidate was composed (capabilities used)

Each mechanism was checked in the Charter sources before use, per the direction's section 2 ("Investigate
existing composition and resolution semantics before claiming a capability gap").

| Mechanism | Charter semantics (source) | Used for |
|---|---|---|
| Selective selection | Activation `selected.<kind>`: absent means none; a list means exactly those (ActivationConfig schema; DIV-203). Nothing is pulled in at read (ADR-0059 A4). | Picking individual offering artifacts without their packs' other content |
| Deny entries | `deactivated.<kind>`, held against cascades; reported in `skippedDeactivated` with no reason field (ADR-0013; skipped report). | Declining DIRECTIVE_053, DIRECTIVE_044, DIRECTIVE_003, the DDD paradigm, `bare-sha-citation` |
| Layer override (same id, nearer level) | The project copy replaces the built-in copy whole; no field merge (C17, C18; ADR-0059 d3); losing copy's outgoing edges dropped (C19), incoming edges re-pointed (C20); allowed only while the target is `open` (C21). | `DIRECTIVE_032` (Terms) |
| `overrides` edge | Full replacement of a same-kind target; overrider in force hides the target and satisfies a requirement on it (E-strata; W26); reported as `overridden` / `overriddenBy`. | `WF_PROPOSING_AND_MERGING` over `DIRECTIVE_045`; `WF_ATTRIBUTING_AGENT_CONTRIBUTIONS` over `DIRECTIVE_029` |
| `refines` edge | "Narrows or sharpens the target without replacing it", G to G; a cascade relation (logical model, relation table; ADR-0059 d2). | `WF_WRITING_FOR_READERS` refines `DIRECTIVE_047` |
| `suggests` / `requires` / `rejects` edges | Soft and hard references; `rejects` from guidance to an anti-pattern (ADR-0077 d5). | Pointing local directives at reusable tactics, procedures, styleguides and anti-patterns |
| Local artifacts | Project-pack directives and anti-patterns. | Practices the offering does not carry |
| Preset (no `must_have`) | A named selection applied in one write (ADR-0059 D6); `must_have` would make it a governing floor (C30, C31). | `presets/wayfinder.yaml`, convenience only |

### Composition matrix

Strength is quoted from the ratified page. "Resolved" is what the service built from `80f820fa` put in force
for the candidate activation (logs 20 to 23), unless noted.

| ID | Practice (section) and normative strength | Existing offering content | Selective adoption? | Candidate representation | Resolved result | Semantic verdict | Gap class | Tag |
|---|---|---|---|---|---|---|---|---|
| AUTH-1 | Architectural vs maintenance authority kept apart. "Nothing else confers it: no merge, review, label, CI result, agent statement, record or signature." Maintainers are "recorded there ... not inferred from technical permissions." | None in shipped packs. Nearest: `foundation::agent_profile:human-in-charge` (performer: human, "approve, decide"); `spec-kitty-internal::anti_pattern:agent-merges-the-mainline` (internal pack, not consumer content). | n/a | Local `WF_AUTHORITY_AND_PARTICIPATION` (required) + local `anti_pattern:record-as-authority` (`rejects`). | Both active, project level. | Equivalent only by restatement of Wayfinder text. | CONTENT (generic authority-separation guidance absent); REPR (no field to point at the repository governance page instead of naming it in prose) | OBS, SRC |
| AUTH-2 | Keep participants, roles, delegated responsibilities, decision authority, technical permissions and accountability apart. "Fulfilling a role is not the same as holding decision rights." | None. Charter's model has roles and profiles (ADR-0069, ADR-0078) but no decision-right or accountability concept in content. | n/a | In `WF_AUTHORITY_AND_PARTICIPATION` intent. | Active. | Equivalent by restatement. | CONTENT; DECISION (whether Charter models decision rights at all, cf. Wayfinder CQ-23) | SRC, INF |
| AUTH-3 | "Ratification and the authorisation of merges are reserved to the designated human authorities." Local allocation, "not an ecosystem-wide rule". | `human-in-charge` profile names `operator` role; no reservation rule. | n/a | Integrity rule + `explicit_allowances` (agents fill delegated roles). | Active. Locked `foundation::agent_profile:generic-agent` is also in force (see Transitive obligations). | Equivalent by restatement; the local-vs-ecosystem qualifier survives only as prose. | CONTENT | OBS |
| AUTH-4 | Participation modes (direct, assisted, delegated preparation, delegated decision-making) do not determine authority; an agent communicating a human's decision keeps it apart. "None of this is a classification to fill in, or a workflow." | None. | n/a | Prose; the four-row example table cannot be carried (directive fields are strings and string lists, `additionalProperties: false`). | Active (text only). | Partial: the table is flattened into a sentence. | REPR | SRC (`contracts/packs/schemas/directive.schema.json`) |
| AUTH-5 | "Reader personas are not roles." | `writing::procedure:declare-page-audience` and the common-docs field call the persona reference `profile`. | n/a | `WF_WRITING_FOR_READERS` scope states it. | Active; `declare-page-audience` text still says `profile`. | Conflicting vocabulary remains in the reused procedure. | CONTENT (field naming in the offering) | SRC |
| MERGE-1 | "Changes reach `main` through pull requests." (enforced by the ruleset) | `foundation::directive:DIRECTIVE_045` (required), `procedure:land-changes-via-pull-request`. | Yes, but 045 bundles mission-spec reads and `spec-kitty consolidate` rules. | `WF_PROPOSING_AND_MERGING` `overrides` `DIRECTIVE_045`. | 045 `overridden`, `overriddenBy: WF_PROPOSING_AND_MERGING` (rc3 log 12; same rule on main). | Equivalent after override; the override drops 045's `requires` to `land-changes-via-pull-request` (C19). | FRICTION (bundled provisions force a whole copy) | OBS |
| MERGE-2 | "An agent merges only when someone authorised ... explicitly instructs it, and it records where the instruction was given." | 045: "must not ... `gh pr merge` without explicit operator instruction". No "record where". "Operator" is an undefined single human. | As above | In the override. | Active. | 045 alone would be weaker (no recording) and differently scoped (operator, not the governance page's list). | CONTENT | SRC |
| MERGE-3 | "Permission to merge is not approval." Never set approval markers "unless the Architect explicitly instructs it". Record where. | None. `writing::styleguide:publication-authority` is about code being the source of truth, a different sense of authority. | n/a | Integrity rule + `record-as-authority`. | Active. | Equivalent by restatement. | CONTENT | OBS |
| MERGE-4 | Understand destructive Git operations first; force-push with lease on own branch is fine; shared branches need coordination and authorization. | `procedure:read-intent-before-high-risk-operation` ("Read the mission spec ... never execute from a task title"; "Never delete a test"). | Yes (procedure selectable alone). | Selected, plus `suggests` from the local directive; force-push allowance in local text. | Procedure active. | Over-reach: mission-spec wording and a test-deletion rule Wayfinder never adopted. Kept as a suggestion for discussion; a stricter candidate would drop it. | CONTENT (Spec-Kitty-mission coupling in a generic procedure) | SRC |
| EVI-1 | "Intent precedes implementation. ... never becomes intended architecture by being recorded." | `writing::anti_pattern:aspirational-documentation-ahead-of-the-code` (opposite direction: docs ahead of code); `writing::styleguide:publication-authority` says "Code is the source of truth". | Yes | Local `WF_EVIDENCE_AND_INTENT`; `rejects` aspirational-doc anti-pattern. `publication-authority` not selected. | Active. | Offering's documentation stance (code is truth) conflicts with Wayfinder's architectural stance (intent precedes, evidence informs). The rejected anti-pattern is only loosely related. | CONTENT | SRC, INF |
| EVI-2 | "Everywhere: cite evidence from other repositories by repository, path and commit, and mark it as evidence." | `writing::styleguide:research-citation-discipline`: "never a bare commit SHA"; `anti_pattern:bare-sha-citation` (severe). | Yes | Not selected; `bare-sha-citation` denied. Local text carries the rule. | Styleguide not in force; anti-pattern `excluded` (log 22). | Tension: the offering forbids what Wayfinder requires (commit-pinned citation), on the rationale that SHAs vanish on squash, which does not hold for `main` commits of other repositories. | CONTENT | SRC, INF |
| EVI-3 | Proportional evidence discipline: "according to the nature and significance of a claim"; source every evidential claim, label unsourced as hypothesis, keep source apart from conclusion, extract before interpret. "Pages without evidential claims don't need this apparatus." | `research-citation-discipline` principles 1 and 2 match closely, but it also requires tiering, a source register, retrieval context and locus citation. `planning-analysis::tactic:analysis-extract-before-interpret` matches "extract the facts before you interpret them". `writing::anti_pattern:unsourced-assertion`, `citation-laundering`, `confidence-inflation`. | Yes | Local `WF_EVIDENCE_AND_INTENT` (lenient-adherence, allowances carry proportionality); `suggests` the tactic; `rejects` three anti-patterns. | All active. | Semantically equivalent core; proportionality lives only in prose and the `lenient-adherence` level. Selecting the styleguide instead would over-reach (four extra obligations) and contradict EVI-2. | REPR (no scope-by-claim carrier; P6 in prior research); CONTENT (styleguide bundles) | OBS, SRC |
| EVI-4 | "Source records in `docs/context/` keep the giver's words unchanged. They are not themselves authority." | None. | n/a | In local intent. | Active. | Equivalent by restatement. | CONTENT | OBS |
| DEC-1 | "Use Wayfinder's existing conventions": ADR template, ADR-0001 supersede-never-edit, ADR-0003 §6, source records. | `DIRECTIVE_003` (required) requires `procedure:decision-record-keeping`, `tactic:decision-marker-capture`, `tactic:traceable-decisions` ("record it immediately", inline `DECISION` markers); `tactic:adr-drafting-workflow`. | Yes | `DIRECTIVE_003` denied; local `WF_DECISIONS_AND_REASONS` points at Wayfinder's conventions by name. | 003 `excluded` (log 22). | Equivalent intent; nothing in Charter can say "met by a convention outside Charter" (ADR-0003 is not an artifact). Restating ADR-0001 rules would duplicate authority, so the directive only names them. | REPR (realization outside Charter, CQ-17); DECISION | OBS, SRC |
| DEC-2 | Make "material judgement calls, assumptions, deviations and trade-offs visible"; "Routine decisions need no exhaustive record". | `traceable-decisions` (records every significant choice immediately); `planning-analysis::anti_pattern:premature-decision-records` matches the restraint. | Yes | Local text; `rejects` `premature-decision-records`. | Active. | Equivalent. A good reuse: the anti-pattern carries the proportionality Wayfinder wants. | - | OBS |
| DEC-3 | "Recording a decision does not confer authority to make it." | None. | n/a | Integrity rule; `rejects record-as-authority`. | Active. | Equivalent by restatement. | CONTENT | OBS |
| CHAL-1 | Challenge assumptions; methods chosen by "uncertainty, consequences, complexity and the cost of being wrong"; "available practices, not required steps". | `foundation::tactic:dialectic-research`, `tactic:premortem-risk-identification`, `tactic:review-intent-and-risk-first`, `procedure:adversarial-squad-deployment` (self-described "Optional ... it enriches the flow, it does not gate it"). | Yes, each its own artifact. | All four selected; local `WF_CHALLENGE_AND_SCRUTINY` (advisory) `suggests` them. | All active. | Strong match for three tactics. Squad procedure: "profile-loaded subagents", model routing; Wayfinder's squad is "several independent reviewers", human or agent. Premortem prescribes "10-30 items", a timer. Method detail exceeds Wayfinder's "available practice" framing but does not contradict it. | - (minor CONTENT: agent-centric squad) | OBS, SRC |
| CHAL-2 | "Independent scrutiny is expected in proportion to the stakes." Routine editorial work does not need it. | No proportionality artifact. | n/a | Local advisory directive with allowances. | Active. | Equivalent by restatement; "expected" mapped to `advisory`, which may under-state it. | REPR (enforcement vocabulary is three fixed levels) | INF |
| CHAL-3 | Keep challenging a decision apart from verifying faithful recording; "Review findings contribute to judgement; they do not ratify anything." | `tactic:reviewer-implementer-role-separation` (different concern). | n/a | Local text. | Active. | Equivalent by restatement. | CONTENT | OBS |
| TERM-1 | "State your reading ... and carry on. Ask before acting only when a misreading would be costly, or the term is owned by another component." | `DIRECTIVE_032` (required): "must explicitly state its interpretation ... and confirm that interpretation with the requester"; "may not proceed ... while unresolved ambiguities exist". Requires `procedure:term-interpretation-alignment` ("have the requester choose before proceeding"). | Only whole. | **Layer override**: project `DIRECTIVE_032` with Wayfinder's text (lenient-adherence). | Project copy wins; `layerOverrides: {artifact: directive:DIRECTIVE_032, winner: project, loser: foundation}` (log 23). Foundation 032's `requires term-interpretation-alignment` is gone from the effective graph (C19 observed). | Equivalent after override. Without it, the offering contradicts the ratified rule (mandatory confirmation vs carry on). | FRICTION (whole-artifact copy; no drift notice when foundation 032 changes, ADR-0066 concession) | OBS |
| TERM-2 | "Reference component-owned terms; don't redefine them." | None as a rule. Glossary contexts and `vocabulary` edges exist (ADR-0049), so a term can be referenced, not re-authored. | n/a | In the 032 override text. | Active. | Equivalent by restatement. Representing Charter's own Pack/Activation terms via `vocabulary` edges was not attempted (no glossary context carries them in these packs). | HYP (a `vocabulary` edge to a Charter glossary context could carry it) | INF |
| TERM-3 | Glossary entries "clear, functional and written for a first-time reader". | `writing::styleguide:kitty-glossary-writing` ("Clear, not clever", "Functional over compositional", "Human-focused"). | Yes | Selected; project 032 `requires` it. | Active. | Semantic match, close to verbatim. Best reuse in the set. | - | OBS |
| TERM-4 | "Raise terminology drift ... rather than fixing it silently." | `planning-analysis::anti_pattern:terminology-policing` (warns the other way, against needless correction). | n/a | In 032 override. | Active. | Equivalent by restatement; `terminology-policing` deliberately not selected (it is compatible but not the same rule). | CONTENT | INF |
| DOM-1 | Strategic DDD "is not a prescribed method"; "Tactical DDD patterns are out of scope here." | `architecture::paradigm:domain-driven-design` `requires` tactical tactics (`aggregate-boundary-design`, `entity-value-object-classification`, `domain-event-capture`, `anti-corruption-layer`), `styleguide:aggregate-design-rules`, `DIRECTIVE_001`, `_031`, `_032`. Principles include "The model is the product ... code is a direct expression of it". | Yes at artifact level: deny the paradigm, select strategic tactics individually. | Paradigm denied; `strategic-domain-classification`, `context-mapping-classification`, `bounded-context-identification` selected via local `WF_DOMAIN_MODELLING` `suggests`. | Paradigm `excluded`; three tactics active; no tactical artifact in force (log 21). | Equivalent for selection. The paradigm cannot be taken in part (principles not individually selectable); a local paradigm override was an option and was not needed. | CONTENT (paradigm bundles tactical requirements) | OBS |
| DOM-2 | Keep ADR-0003's three views distinct; classifying subdomains apart from designing contexts. | None (ADR-0003 is Wayfinder's). | n/a | Local text. | Active. | Equivalent by restatement. | REPR (external convention, as DEC-1) | OBS |
| DOM-3 | "Classifications are proposals ... don't present an unratified classification as established architecture." | `strategic-domain-classification` steps classify every context by competitive advantage and investment; no proposal framing. | n/a | Integrity rule. | Active alongside the tactic. | Partial tension: the tactic presents classification as a decision tool; Wayfinder's rule only survives because the local directive is also in force. A consumer reading the tactic alone would miss it. | CONTENT | INF |
| WRI-1 | "Name the intended reader before you write." "Plain language is not oversimplification." | `writing::directive:DIRECTIVE_047` (advisory): tailor to "a named, identifiable audience"; requires `procedure:audience-oriented-drafting` ("Prefer persona-specific variants"). `styleguide:plain-language` ("not a fixed reading grade", plus short words, active voice, "you", cut hedging). | Yes | 047 selected; local `WF_WRITING_FOR_READERS` `refines` 047; plain-language selected via `suggests`. | 047 and local both active as **two separate artifacts**; `refines` edge present in the graph (log 23); no merged text. | Core equivalent. Over-reach: persona-specific variants, and plain-language's stylistic rules beyond "at that reader's level". | FRICTION (`refines` adds a sibling, not a merged reading); CONTENT | OBS |
| WRI-2 | Audience metadata "using the persona ids ... each with a line of guidance"; added on creation or substantial revision; "no retrospective migration"; "Keep the persona collection small". | `procedure:declare-page-audience`: `audience:` list of `profile` + `guidance_text`; "Require the field on touched pages only"; doc-kitty persona resolution. | Yes | Selected; local `requires` it. | Active. | Near-equivalent mechanism ("touched" is broader than "substantially revised"). Field is named `profile` (AUTH-5). | CONTENT (naming) | SRC |
| WRI-3 | "Metadata is not proof." | None. | n/a | Local text. | Active. | Equivalent by restatement. | CONTENT | OBS |
| HOME-1 | "Each item has one authoritative home. Link to it; don't copy it. ... no particular tool or command is required." | `DIRECTIVE_044` (required) bundles "use the canonical template, skill, or CLI command" and "a missing CLI command ... must produce ... upstream issue". `writing::anti_pattern:duplicated-fact-with-no-canonical-home`, `second-documentation-root`. | Partly: 044 only whole. | 044 denied; local `WF_ONE_AUTHORITATIVE_HOME`; `rejects` both anti-patterns. | 044 `excluded`; anti-patterns active. | Equivalent via local text + anti-patterns. 044 would add a tool mandate Wayfinder rejected. | CONTENT (bundled directive) | OBS |
| HOME-2 | "Resolve them, or raise them." Duplication differs from "legitimate representation" (quotations, summaries, source records, indexes, generated projections, audience explanations). | 044: "consolidating ... is the only acceptable resolution"; `foundation::tactic:split-brain-authority-detection` (distributed-systems sense). | n/a | Local text and allowances. | Active. | 044 is stricter and lacks the legitimate-representation carve-out. | CONTENT | SRC |
| HOME-3 | "Consolidating must not destroy information, erase decision history or silently settle a substantive disagreement." | `procedure:canonical-source-discipline` ("Never drop a load-bearing invariant without a migration path proven safe by tests") is code-oriented. | n/a | Integrity rule. | Active. | Equivalent by restatement. | CONTENT | OBS |
| TOOL-1 | "Wayfinder prescribes no execution harness ... Don't open Ops or Missions just because an agent is doing the work." | `DIRECTIVE_053` (required): every governed piece of work "must be placed in exactly one" of Op or Mission. | Yes (deny) | 053 denied; local `WF_TOOLS_AND_TRACEABILITY`. | 053 `excluded`, no reason recorded (log 22). | Equivalent. The deny cannot say "declined because Wayfinder prescribes no harness"; it reads the same as "not applicable". | REPR (no decline reason, CQ-15) | OBS |
| TOOL-2 | Keep knowledge provenance, decision traceability and operational traceability apart; trace "in proportion to their weight". | None. | n/a | Local text; the three-row table flattened. | Active. | Partial (table flattened). | REPR; CONTENT | OBS |
| ATTR-1 | "Identify the contributing agent in an appropriate commit trailer"; reference what commissioned the work "where it is available and appropriate to disclose". | `DIRECTIVE_049` (advisory) is a conversational self-declaration, not attribution. No trailer guidance in any built-in pack. | n/a | Local `WF_ATTRIBUTING_AGENT_CONTRIBUTIONS` (required). | Active. | Equivalent by restatement. | CONTENT | OBS |
| ATTR-2 | "Never present the commissioning human as the author or the approver of work they did not author or approve." | None. | n/a | Integrity rule; `rejects record-as-authority`. | Active. | Equivalent by restatement. | CONTENT | OBS |
| ATTR-3 | "Signing is optional. Agents may sign when suitable credentials are available and their use is authorised." | `DIRECTIVE_029` (required): agent commits "must avoid GPG or SSH signing"; `procedure:agent-commit-signing` ("Commit with signing disabled"). | Whole only. | Local directive `overrides` `DIRECTIVE_029`. | 029 `overridden` by the local directive (rc3 log 12). | Equivalent after override; without it the offering contradicts the ratified rule. | FRICTION | OBS |
| ATTR-4 | Keep authorship, attribution, authentication and authorization apart; "Neither attribution nor a signature is architectural ratification." | None. | n/a | Local text. | Active. | Equivalent by restatement. | CONTENT | OBS |
| CHART-1 | The page is authoritative; keep composing, approving, operational activation and consuming apart. | None; Charter's activation document deliberately carries no per-entry provenance or applied presets (ActivationConfig description, ruling 2026-10-31). | n/a | Local `WF_CHARTER_RELATIONSHIP`; pack README states "not approved, not activated". | Active as text. Nothing in the service distinguishes "composed" from "approved": an activation is only an activation. | Representable as a statement; not representable as state. | DECISION (adoption decision has no carrier; CG-4, CG-5, CQ-23) | SRC |
| CHART-2 | On an approved transition the page "becomes a reference to the applicable Charter"; Charter "consumable without Core or its CLI"; hosting "not a prerequisite". | n/a | n/a | Not represented (it is about the page, not about contributors' work). | Consumption observed: effective reads answer state and links, not text; every read needs a bearer token; content is fetched per artifact from the pack-scoped read (logs 13, 21). | Consumable without Core: yes (OBS). Readable by a person without tooling: no. | DIST (CAS-14) | OBS |
| SET-1 | Maintainer allocations stay on repository governance; "no appointments by assumption". | n/a | n/a | Named by reference in `WF_AUTHORITY_AND_PARTICIPATION`; names not copied. | Active. | Equivalent intent; the reference is prose, not a link a resolver can follow. | REPR | INF |
| SET-2 | `AGENTS.md` and `CONTRIBUTING.md` as summaries and mechanics; audience metadata progressive; persona review separate; evidence significance left to judgment. | n/a | n/a | Only the progressive-audience and proportional-evidence points are carried (WRI-2, EVI-3). | - | Out of scope for a pack: repository arrangements, not working practices for consumers. | - | INF |

### Per-practice notes

**Authority and participation (AUTH-1 to AUTH-5).** The open packs have no artifact that separates
architectural authority from maintenance authority, decision rights from roles, or participation modes from
authority (SRC: search of `packs/*` for ratification, authority and attribution terms found nothing in
consumer packs). The internal pack has `agent-merges-the-mainline`, but that pack never ships to consumers
(core CLAUDE.md, pack tiers). The whole section therefore had to be written as local directives. The rule
is partly Wayfinder-specific (who the Architect is) and partly generic (a record, review or merge is not
authority). The generic part is a CONTENT gap in the offering, not a model limit. The four-mode table
cannot be carried: directive fields are closed strings and string lists (`directive.schema.json`,
`additionalProperties: false`). That is REPR, minor.

**Proposing and merging (MERGE-1 to MERGE-4).** DIRECTIVE_045 holds the right core and the wrong bundle:
mission-spec reads, `spec-kitty consolidate`, an unnamed "operator", and no "record where the instruction was
given". An `overrides` edge replaced it cleanly. The service reported `overridden` with
`overriddenBy: WF_PROPOSING_AND_MERGING` (OBS, rc3 log 12). An org floor requiring 045 would be satisfied by
the override (W26, SRC; not exercised here, because no floor names 045). The override costs a whole local
statement of the merge rules, and Wayfinder gets no notice when 045 changes (ADR-0066's "drifts from the
base", per Wayfinder `interview-insights.md`).

**Evidence and intent (EVI-1 to EVI-4).** The nearest artifact, `research-citation-discipline`, matches two
of Wayfinder's three sub-rules almost word for word. It also adds four obligations (tiering, a source register,
retrieval context, locus citation) and contradicts commit-pinned citation through its `bare-sha-citation`
principle and anti-pattern. A consumer who selected it would get stronger and partly contrary guidance. The
candidate therefore keeps Wayfinder's text locally and reuses the parts that fit: the extract-before-interpret
tactic and three anti-patterns. Proportionality ("according to the nature and significance of a claim") has no
structured carrier. It sits in `explicit_allowances` and the `lenient-adherence` level, which are a coarse
proxy (REPR; prior research P6).

**Decisions (DEC-1 to DEC-3).** Wayfinder's realization is outside Charter (ADR-0001, ADR-0003, the ADR
template). Charter has no construct for "this practice is met by an external convention". The candidate's
directive names those conventions without restating them, so that it does not become a second authority
(REPR, DECISION; CQ-17). `premature-decision-records` is a good fit for "routine decisions need no
exhaustive record".

**Challenge (CHAL-1 to CHAL-3).** This is the best reuse in the set. Each method is its own artifact and can
be selected individually, and the squad procedure already calls itself optional. The remaining difference
is one of framing: the offering's squad is agent- and model-routing-centric, while Wayfinder's is
reviewer-centric.

**Terms (TERM-1 to TERM-4).** DIRECTIVE_032 contradicts the ratified rule, so a layer override was the
faithful route. The service confirmed C17 to C19: the project copy wins, a `layerOverrides` record names the
built-in loser, and the loser's `requires term-interpretation-alignment` edge is gone from the effective graph
(OBS, logs 14 and 23). Other packs' edges *to* DIRECTIVE_032, such as the DDD paradigm's and several profiles',
now point at Wayfinder's version (C20, SRC). This is a side effect: any consumer of those artifacts in the same
activation gets Wayfinder's proportionate reading. It is intended here, but it is not visible from the paradigm
or profiles themselves (INF).

**Domain modeling (DOM-1 to DOM-3).** The paradigm-level bundle is avoided by denying the paradigm and
selecting three strategic tactics. The deny holds, and no tactical artifact entered the effective set (OBS,
log 21). The "classifications are proposals" rule is carried only by the local directive.

**Writing (WRI-1 to WRI-3).** `refines` behaves as documented. It is a graph edge and a cascade relation,
and the consumer receives DIRECTIVE_047 and the local refinement as two artifacts side by side (OBS, log 23).
Nothing composes a single "refined" reading. For directives the effective read returns state and links, not
merged content; only agent profiles get a field-merged effective read (`getEffectiveAgentProfile`, logical
model). The audience mechanism (`declare-page-audience`) is a near-exact fit apart from the `profile` naming.

**One authoritative home (HOME-1 to HOME-3).** Denying DIRECTIVE_044 and using two writing anti-patterns plus
local text keeps Wayfinder's tool-neutral reading. 044's "only acceptable resolution" leaves no room for
"raise them" and has no carve-out for legitimate representation.

**Tools and traceability (TOOL-1, TOOL-2).** Denying DIRECTIVE_053 works and holds (OBS). The skipped report
records `skippedDeactivated` with `viaRequires` and `requiredBy` but no reason, so "declined on principle" and
"not applicable" look the same.

**Attribution (ATTR-1 to ATTR-4).** No offering content covers trailers, commissioning references, or the
separation of authorship, attribution, authentication and authorization. DIRECTIVE_029 contradicts Wayfinder
on signing and was replaced by an `overrides` edge (OBS: `overridden`).

**Charter (CHART-1, CHART-2).** The candidate can *say* that composing is not approving. It cannot *be* in a
"composed, not approved" state. The service's activation document has no adoption-decision or provenance
field, by ruling (ActivationConfig description). This is a product decision (DECISION), not a defect.

### Additional obligations introduced by composition, including transitive ones

| Obligation | Mechanism | Observed effect | Tag |
|---|---|---|---|
| `foundation::agent_profile:generic-agent` is in force, `required`, `locked` | `foundation/policy.yaml` locks it; the locked set is part of the floor (C32); it is in force whatever the selection | Present in every activation whose closure holds `foundation`, the candidate included (logs 10, 21). It `requires` DIRECTIVE_028 and `suggests` 030, 034, 041, 054 and DISCIPLINED_REFACTORING, none of which were put in force (no read-time pull, ADR-0059 A4), so the consumer gets a locked profile whose declared requirement is not met | OBS |
| `suggests` cascade explosion | `suggests` is a cascade relation with unlimited depth by default (ADR-0059 d2; `depth` absent means unlimited) | Selecting only the 12 candidate directives **with cascade** put **159** artifacts in force: TDD, mutation testing, refactoring catalogs, `RED_MAIN_RELEASE_DISCIPLINE`, `DIRECTIVE_034` test-first, and others (log 17). Depth 0: 17. Depth 1: 32, adding `DIRECTIVE_042` Common Docs and `code-review-incremental` (log 18) | OBS |
| Straight reuse of the nearest offering artifacts | Selecting 032, 044, 045, 003, 029, 047, `research-citation-discipline` and the DDD paradigm with cascade, rooted on the four built-in packs | Unlimited: **165** active (22 directives, 87 tactics). Depth 0 (requires, refines and enhances only): 33, including every tactical DDD artifact, `decision-marker-capture` and `term-interpretation-alignment` (logs 15, 16) | OBS |
| `refines` pulls its target | `refines` is a cascade relation | A cascade from `WF_WRITING_FOR_READERS` selects DIRECTIVE_047 and, through 047's `requires`, `audience-oriented-drafting` (depth 0, log 18). A refinement intended to *narrow* a target therefore adopts it in full | OBS |
| Override side effects | C20 re-points incoming edges to the winner | Edges from the DDD paradigm, `analyst-annie`, `reviewer-renata`, `architect-alphonso` and others to DIRECTIVE_032 resolve to Wayfinder's copy | SRC |
| Override drops the target's own dependencies | C19 | `land-changes-via-pull-request` (from 045) and `agent-commit-signing` (from 029) are no longer reached unless selected | SRC, OBS |
| Org floors | `must_have` presets of org packs in the closure | None in this closure. The `spec-kitty-internal` pack's `base` preset would impose its must-have items if it were in the closure; it is not a consumer pack | SRC |
| `depends_on` widens what can be selected | Project pack depends on four built-in packs; their own `depends_on` adds `refactoring` and `testing` | Closure is seven packs and about 440 activatable artifacts. Nothing beyond the explicit selection is put in force without a cascade (OBS: 34 active, 402 inactive) | OBS |

### Validation record

| Check | Result | Log |
|---|---|---|
| Open-packs schema pass on the candidate pack | Only a missing manifest (house rule); fixed by `pack-doctor remediate` | `logs/01`, `logs/03` |
| Open-packs cross-pack house rules | **Refused**: "directive:DIRECTIVE_032: declared by packs of different levels ... not allowed here". This is an open-packs repository rule, while the charter takes it as a layer override (ADR-0053 d6) | `logs/02` |
| pack-doctor (built from charter `80f820fa`) `validate --config-root --round-trip --full` over the seven packs | Exit 0, 0 violations, 17 warnings (all `file_not_held` READMEs in upstream packs) | `logs/04` |
| Negative controls | A `requires` edge from a directive to an anti-pattern is refused `relationship_endpoint_not_allowed`; a dangling `writing::directive:DIRECTIVE_999` is refused `pack_reference_artifact_missing` | `logs/05`, `logs/06` |
| Service `service-v0.1.0-rc.3` | Composes the candidate. **Applying the preset fails** `422 unknown_artifact` for `anti_pattern:record-as-authority`: rc3 lists `anti_pattern` as an activatable kind but serves no anti-pattern artifacts (`GET .../artifacts?kind=anti_pattern` is 400). Without anti-patterns, the overrides, layer override and denies resolve as documented | `logs/07` to `logs/18` |
| Service built from charter `80f820fa` | Preset applies (200); 34 in force; overrides, layer override, `refines` and `rejects` edges all in the effective graph | `logs/20` to `logs/23` |

### Findings by class

1. **CONTENT (dominant).** About half the sub-practices (AUTH, MERGE-3, EVI-4, DEC-3, CHAL-3, HOME-3, TOOL-2,
   ATTR) have no offering counterpart and had to be restated locally. Others have a counterpart that is
   bundled (044, 045, 003, the DDD paradigm, `research-citation-discipline`) or that contradicts the ratified
   rule (032 on terms, 029 on signing, `bare-sha-citation` on citation). The granularity and stance of the
   shipped offering, not the model, is the main obstacle. Several offering artifacts are written for Spec
   Kitty missions (mission specs, operators, consolidate) while presented as generic.
2. **The composition model was sufficient for every adaptation needed (MISUND avoided).** Selective selection,
   deny, layer override, `overrides`, `refines`, `rejects` and presets all worked as documented on the service
   built from `main` (OBS). No practice needed a fork.
3. **FRICTION.** An override replaces a whole artifact, with no drift notice. `refines` adds a sibling and
   pulls its target in under a cascade, rather than narrowing it. The default unlimited `suggests` cascade
   turns 12 deliberate choices into 159 obligations.
4. **REPR.** There are no structured carriers for proportionality, scope by kind of claim, a decline reason,
   a realization outside Charter, a reference to an external authoritative page, or tabular distinctions.
   Enforcement has three fixed levels, and the activation document cannot re-weight a directive's level, so
   only an override can.
5. **DECISION.** Adoption or approval is not representable as state (CHART-1). This is consistent with
   Charter's ruling that the activation document carries no provenance.
6. **DEFECT / version skew.** In rc3, `anti_pattern` is offered as activatable but its artifacts are not
   served, so a preset with anti-pattern items fails. This is fixed on `main` (OBS). It is a release-currency
   issue for consumers of rc3, not a model gap.
7. **DISC.** The open-packs guide `author-a-charter-pack.md` §3 says a colliding id "field-merges into the
   built-in". The charter service replaces it whole (ADR-0059 d3, DIV-216), and the open-packs cross-pack
   house rule refuses the collision. These are three different answers to one question.
8. **DIST.** The service is consumable without Core (OBS), but a person cannot read the governance without
   tooling: the reads are token-gated and per-artifact, and effective reads return state rather than text.

### Limits

- The semantic verdicts are one investigator's reading. No independent reviewer checked them, and the
  Architect has not reviewed any of this.
- The candidate is one of several faithful compositions. A stricter one would drop
  `read-intent-before-high-risk-operation` and `plain-language`. A looser one would select
  `research-citation-discipline` and accept its extra obligations.
- Org floors and locks were checked only for the packs in this closure.
- The per-step action context was not exercised, because Wayfinder uses no mission types.
- Cascade counts are from the rc3 resolver. The main resolver was used only for the explicit-selection
  activation.

## 3. Independent review of the composition matrix

Independent reviewer, Operation First Light follow-up. Written 2026-12-06. Read-only; no service re-run
(the investigator's logs were sufficient and are re-read here). Nothing written outside scratch.

Pins: wayfinder `16bd52e` (`docs/operations/ways-of-working.md`, ratification record); open-packs `88c38e6`;
charter `80f820f`. Specimen, logs and report were kept in a scratch directory and are not retained; the report is reproduced in this section.

Tags: **OBS** observed (here, in a file or log); **SRC** source-supported; **DOC** documented intent;
**INF** inference; **HYP** unresolved hypothesis.

Method: read the ratified page and ratification record, then the candidate pack, then the offering artifacts
it reuses or declines, and formed a view before reading the report. Then tested each claim against
the logs.

### Verdict table

| Claim | Verdict | Core evidence |
|---|---|---|
| P1 "Every adaptation can be composed; the obstacle is offering content, not the model" | **QUALIFIED** | Expressive capability: confirmed (pack-doctor exit 0; main service applied the preset, 34 in force; OBS logs 04, 20-21). Correct normative composition: **not achieved**. The resolved set binds obligations Wayfinder never ratified (see Over-reach) and the model gives no way to take part of an offered artifact except a whole local restatement. Several limits are model-level, not content: edge `reason` fields (where the candidate wrote its caveats) are dropped from the effective graph (OBS log 23: 0 of 31 edges carry `reason`); a selected directive can be in force while its `requires` target is not, with `requiredNotInForce` empty (OBS logs 21-22: DIRECTIVE_047 active, `audience-oriented-drafting` not); `refines` adds a sibling and cascades the target rather than narrowing; no decline reason; no approval state; three fixed enforcement levels. The report's own findings 3-5 concede most of this, so the headline is stronger than its body. |
| P2 ~half the sub-practices have no offering counterpart | **CONFIRMED** (minor qualification) | My count of the report's 44 rows: ~20 with "None" or only a different-concern neighbor. Grep of foundation/writing/architecture/planning-analysis/testing/refactoring/qa: 0 hits for "trailer", "Co-Authored", "approval marker", "source record", "decision right" (OBS). Qualification: `qa::tactic:qa-promise-elicitation` has a "named product authority ratifies ... records who and when" pattern, domain-specific and outside the closure, not mentioned by the report (SRC). |
| P3a DIRECTIVE_032 contradicts | **CONFIRMED** | "confirm that interpretation with the requester"; "may not proceed ... while unresolved ambiguities exist" vs ratified "state your reading ... and carry on. Ask before acting only when a misreading would be costly" (SRC). |
| P3b DIRECTIVE_029 contradicts | **QUALIFIED** | 029 (required) "must avoid GPG or SSH signing in unattended workflows"; ratified "Signing is optional ... may sign when ... authorised". Real conflict for authorized unattended signing, but 029 is scoped to unattended automation, so it is a partial, not general, contradiction (SRC). |
| P3c `bare-sha-citation` contradicts | **QUALIFIED** | The anti-pattern (severe) and `research-citation-discipline` forbid a bare SHA in durable artifacts; Wayfinder requires "repository, path and commit". Real tension, but the offering allows a SHA when no PR/tag exists, and its rationale (local rewrite) does not apply to other repos' `main` commits. "Tension", as the report's own matrix row says, is more accurate than "contradiction" (SRC, INF). |
| P3d 044/045/003/DDD/research-citation bundle unrelated obligations | **CONFIRMED** | 044: template/CLI mandate + upstream-gap rule + "only acceptable resolution"; 045: PRs-only + mission-spec read + `spec-kitty consolidate`; 003: "every major trade-off has an attributable written record" (stricter than "where that helps"); DDD paradigm requires tactical artifacts; styleguide adds tiering, register, retrieval context (all SRC). |
| P4 same-id replacement and `overrides` work with provenance; declined stay out | **QUALIFIED** | Layer override OBS on both services (`layerOverrides` winner/loser in logs 14, 23). `overrides` OBS **only on rc3**, where 045 and 029 were explicitly selected to observe it (log 12: `overridden`/`overriddenBy`). On main the targets were never selected, `overridden` is empty (log 22) and **no `overrides` edge appears in the main effective graph** (log 23 relations: refines, rejects, requires, suggests), contrary to the report's validation-record line "overrides ... all in the effective graph". Denies: OBS for explicit selection (`skippedDeactivated`, no reason field). Under the unlimited cascade (log 17, no denies) DIRECTIVE_003 and DIRECTIVE_045 were selected; cascade-plus-deny was not tested, so "declined stay out" is established only for explicit selection. |
| P5 cascade 159; depth 0 = 17; locked generic-agent in force without DIRECTIVE_028 | **CONFIRMED**, with precision notes | Summaries: log 17 active 159, log 18 depth0 17, depth1 32, log 15 165, log 16 33 (OBS). Both 159 and 17 count the locked `generic-agent`; log 17 selects 159 artifacts of which one is not active (INF: the overridden 045). Locked profile `requires` DIRECTIVE_028 (SRC `foundation/agent_profile.graph.yaml`); 028 inactive in logs 10/21 but **active in the unlimited cascade** (log 17), so the unmet-requirement holds for explicit selection only. Unreported sibling: the candidate's own DIRECTIVE_047 is in force without its required `audience-oriented-drafting` (log 21), unflagged. All cascade numbers are rc3, not main. |
| P6 semantic-fidelity verdicts (sampled) | **QUALIFIED** (two refuted rows, several understated) | See below. |

### P6 sample (7 practices)

| Practice | Report verdict | Review verdict | Evidence |
|---|---|---|---|
| Authority and participation (AUTH-1..5) | Equivalent by restatement; table flattened | **QUALIFIED: under-reach** | Local directive omits the four things to keep apart (involvement, explicit delegation, autonomy, representation) and "Delegation may allocate decision rights. Assisted exercise of authority need not transfer them." It folds "persona confers no ... authority" from the ratification record's persona review into scope without citing it (SRC). Substance otherwise faithful. |
| Terms and shared language (TERM-1..4) | TERM-1 equivalent after override; TERM-3 "semantic match ... best reuse in the set" | TERM-1 **CONFIRMED**; TERM-3 **REFUTED** | `kitty-glossary-writing` also binds "All new terms enter as candidate: the operator promotes to canonical" (a promotion lifecycle and an "operator" authority Wayfinder never allocated) and "Foundational terms (API, CLI, YAML, JSON) must exist in the glossary". The local 032 `requires` it, so these are hard-bound (SRC; OBS log 23 edge). Side effect noted correctly in the report: keeping the id `DIRECTIVE_032` re-points other packs' edges to Wayfinder's softened rule (SRC C20). |
| Attributing agent contributions (ATTR-1..4) | Equivalent | **CONFIRMED** (minor) | Text faithful. `enforcement: required` on a practice ratified "in proportion to the contribution" is an investigator choice with no ratified basis (INF). |
| Evidence and intent (EVI-1..4) | EVI-1: anti-pattern "only loosely related" | EVI-1 **QUALIFIED: understated, misleading in force**; EVI-2/3 confirmed | `aspirational-documentation-ahead-of-the-code` (severity breaking) says "Document shipped behaviour only; keep intent in the spec or an ADR", and the candidate puts it in force via `rejects`. For a knowledge base whose architecture pages state intended architecture ("Intent precedes implementation"), a consumer would read a prohibition Wayfinder does not hold (SRC, INF). `lenient-adherence` also covers the unconditional "Everywhere: cite ... by repository, path and commit" (INF). |
| One authoritative home (HOME-1..3) | Equivalent via local text + anti-patterns | **CONFIRMED** | Local text carries the legitimate-representation carve-out and "resolve or raise". `second-documentation-root` is Common-Docs-specific but compatible (SRC). |
| Charter (CHART-1, 2) | Statement only; CHART-2 not represented | **CONFIRMED** | Agrees: composed-vs-approved has no carrier; CHART-2 (page becomes a reference; consumable without Core) omitted by design (SRC). |
| Domain modeling (DOM-1..3), extra sample | DOM-3 "partial tension: no proposal framing" | **QUALIFIED: understated** | `strategic-domain-classification` step 1 classifies *bounded contexts* as Core/Supporting/Generic, merging the two activities Wayfinder ratified apart ("classifying subdomains, and identifying and designing bounded contexts"), and adds investment, staffing and build-vs-buy. `context-mapping-classification` classifies "every relationship ... using the nine canonical ... patterns" against "don't force the model into predefined categories" (SRC). All three tactics are in force (log 21). |

### Over-reach (obligations in force that Wayfinder never ratified)

All in force in the main resolution (OBS log 21) unless noted; texts SRC in open-packs `88c38e6`.

1. `kitty-glossary-writing`: candidate status, operator promotion, foundational-terms rule (above).
2. `strategic-domain-classification` / `context-mapping-classification`: conflation of subdomain and context classification; forced canonical categories; investment strategy.
3. `aspirational-documentation-ahead-of-the-code`: "document shipped behaviour only".
4. `read-intent-before-high-risk-operation`: "Read the mission spec", "escalate to the operator", "Never delete a test". The candidate's caveat ("apart from its mission-spec wording") lives only in an edge `reason`, which the effective graph drops (OBS log 23). It also contradicts the candidate's own reason for overriding 045 (mission-spec coupling) (INF). Reported by C1 as over-reach; agreed.
5. DIRECTIVE_047: applies to every human-readable artifact (reports, summaries, stakeholder updates) and validates "the artifact names its target persona"; it `requires` `audience-oriented-drafting` ("prefer persona-specific variants") and suggests DIRECTIVE_042 (Common Docs). Wayfinder asks for audience metadata only on pages created or substantially revised. `refines` does not narrow 047 (OBS log 23: two artifacts, no merged reading).
6. `declare-page-audience`: "every touched page" (broader than "substantially revised"); allows a persona "in plain words" and a recorded gap, against "using the persona ids" and "keep the persona collection small"; field named `profile` (C1 noted).
7. `premortem-risk-identification`: 10-30 items, timer, "assigned owners", merge-halt example; `adversarial-squad-deployment`: profile-loaded subagents, model-tier routing, a findings-disposition contract. Suggested methods, but activated and in force, so a consumer receives the detail (C1 noted it as minor).
8. Enforcement levels on all 12 local directives (required / lenient-adherence / advisory) are the investigator's normative weighting; the ratified page assigns none (INF).
9. Locked `generic-agent` profile in force under every activation with `foundation` in the closure (OBS; correctly reported).

### Under-reach (ratified content missing or weakened)

- Authority: the four dimensions and the delegation/assisted-exercise sentence; the mode table (REPR, C1 noted the table only).
- Evidence: "Research and evidence pages ... and architecture pages that report observed implementation" (the scoping examples).
- Challenge: "The aim is rigour and constructive collaboration, not procedural completion."
- Writing: "Keep the persona collection small" is filed as an `explicit_allowance` rather than an instruction (INF).
- Charter: CHART-2 and "does not wait for client provisioning" (acknowledged by C1).
- Overrides drop the targets' own `requires` (`land-changes-via-pull-request`, `agent-commit-signing`); the first is consistent with Wayfinder, so no loss (SRC).

### Loose or misleading restatements

- Local `DIRECTIVE_032` keeps the built-in id and title root "Conceptual Alignment"; any profile or paradigm in the same activation that requires 032 now silently gets Wayfinder's proportionate rule (SRC C20; C1 noted).
- Edge-reason caveats are the candidate's main carrier for "reuse, except ..." and are invisible to a consumer of the effective graph (OBS). Any reused artifact whose fit depends on such a caveat (items 4, 5 above) misleads when read alone.
- The local directives otherwise track the ratified wording closely; I found no local directive that states a rule Wayfinder contradicts.

### Other findings on the report

- The rc3 activation document (`activation-rc3.json`) selects DIRECTIVE_045 and DIRECTIVE_029 on purpose (COMMANDS.md says so); readers should not take it as the candidate. The main document does not select them (OBS).
- Validation-record line for main ("overrides ... in the effective graph") is not supported by log 23 (OBS).
- Open-packs cross-pack house rule refuses the layer override (log 02) while the charter accepts it: the candidate is valid in the Charter model but not admissible in the open-packs repository (OBS, correctly reported).

### Overall

The investigator's work is careful and largely honest about friction; its numbers reproduce from its logs.
Its central framing overstates: the candidate *expresses* every practice, mostly by restating Wayfinder's
text locally, but the *resolved* set is not a faithful composition. It binds at least eight unratified
obligations through reused artifacts, two of which (glossary lifecycle, DDD classification) the report rates
as good matches. Whether the fix is content (rewrite the offering) or model (partial selection, carried edge
reasons, enforced `requires`, narrowing `refines`) is a product question; the evidence shows both are
involved (INF).

## 4. Normative semantics, questions Q1 to Q6

Researcher, Operation First Light follow-up. Date 2026-12-06. Read-only toward every repository.

### 0. Setup and tags

- **Builds.**
  - **rc.3**: the release native binary `spec-kitty-charter-service-0.1.0-rc.3-linux-x64`, from investigator A's
    downloads.
  - **main**: the jar built from charter `main` 80f820fa (`deployable-0.1.0-SNAPSHOT.jar`, sha256 42c11744…). From
    acb4b140 to 80f820fa only docs and `service/packs/build.gradle.kts` changed (`git log`/`git diff --stat`).
  - Each build ran as its own instance: rc.3 on 127.0.0.1:18931, main on 127.0.0.1:18932. Each had its own config
    root, token and staging directory under `fl2/sem/{rc3,main}`.
  - Both instances are **stopped**.
- **Packs.** Open Packs 88c38e6b: `built-in` 5.8.0 and its closure (`foundation`, `writing`, `testing`,
  `refactoring`, `architecture`, `planning-analysis`). Plus my own probe org pack, **`fl2-org`**, which is not Open
  Packs content. Its source is `fl2/sem/packsrc/`. It holds:
  - one source/target directive pair per relation (`requires`, `suggests`, `refines`, `enhances`);
  - a profile pair `fl2-child specializes_from fl2-parent`, where `fl2-parent requires P_REQ`;
  - a governing preset `fl2-gov` (`G_MUST` `must_have`) that is **never applied**;
  - a convenience preset `fl2-conv`.
- **Scripts and raw output.** Scripts are in `fl2/sem/bin/` (`api.py`, `reg.py`, `start.sh`). Raw output is in
  `fl2/sem/q1.out`, `q1q2.out` and `q5.out`; the rest of the output is quoted below.
- **Builds agree.** Every observation below was identical on rc.3 and main. Each row says so.
- **Tags:**
  - OBSERVED: I ran it.
  - SOURCE-SUPPORTED: contract schema or code.
  - DOCUMENTED-INTENT: an ADR, a rule page or a guide.
  - INFERENCE.
  - UNRESOLVED-HYPOTHESIS.

### 1. Summary table

| Q | Finding | Build | Evidence (tag) | Classification |
|---|---|---|---|---|
| Q1 | Nothing puts a relation's target in force at read time. Only a **cascading write** does, and it copies each target into `selected`. The cascade walks `requires`, `suggests`, `refines`, `scope`, `instantiates` and `enhances` forward. It passes **through** `specializes_from` to the parent's `requires`/`scope` and never puts the parent in force. A select has **no cascade by default**. When a cascade is sent, `depth` defaults to **unlimited**, and `depth` counts `suggests` hops only. A **preset apply has no cascade parameter at all**. Without a cascade, a selected source stands in force while its `requires` target is out of force. Once a cascade has run, its targets are indistinguishable from deliberate choices (`reason: selected`). | rc.3 = main | OBSERVED (`q1q2.out`, `q1.out`); DOCUMENTED-INTENT (ADR-0059 D2 and A4, amendment #408; logical-model §relations l.401–417); SOURCE-SUPPORTED (`SelectionRequest.cascade`/`depth`, `PresetApplication` has only `force`) | **Intended** for the mechanics. Unlimited depth is the documented default, chosen "as in core" (ADR-0059 D2.1, amendment #408). The size of the result (C1's 159, my 200) follows from that default, and no document judges whether the size is acceptable. Mitigation is documented: `depth`. That a cascade turns soft `suggests` into binding `selected` entries is a consequence of the rules, and no document addresses it: **undocumented** as a consequence. |
| Q2 | Every `must_have` item of any governing preset of any pack in the activation's closure is in force (`required`, deny → `409 artifact_required`), even when no preset was ever applied. | rc.3 = main | OBSERVED (fl2-gov never applied; `G_MUST active/required`; registration `floorAdded G_MUST`); DOCUMENTED-INTENT (ADR-0031 d1–d3; rule C31; enforce-org-presets.md l.38, l.75–80, **l.101–102**: "the project need not apply the preset") | **Intended.** It is a **documentation** inconsistency in the glossary: "Activation preset … a project applies" and "Governing preset … every project that takes it" both suggest the preset must be applied. |
| Q3 | The listing gives every artifact `state` (active/inactive/excluded), `reason` (9 values), `required` and `policy`. A **`suggestion`** member (`when`, `reason`) appears only on an inactive `not_selected` artifact reached **only through `suggests`** from something in force. The action context adds `appliesThrough`. There is no "reference only" or "informative" state. An unmet **`requires`** target carries no marker in the listing, the effective graph, the skipped report or the effective profile read. Templates, assets and actions are not activatable and are never in the listing; they are reached through pack-scoped reads. | rc.3 = main | OBSERVED; SOURCE-SUPPORTED (`EffectiveArtifact`, `EffectiveArtifactSuggestion`, `EffectiveArtifactReason`, `ActivatableKind`, E9/E11/E14/E16) | A consumer can tell in force from not in force, and can tell a suggestion from neither. **There is no notion of "available for reference" or "informative"**: **undocumented**, never decided. Everything in force is equally binding to the service, and directive `enforcement` (`advisory` …) is served and not resolved. |
| Q4 | The locked `foundation::agent_profile:generic-agent` is in force in **every** activation whose closure holds `foundation`, even an empty one. Its `requires` target `DIRECTIVE_028` is `inactive/not_selected`, with **no** `suggestion` member and no skipped bucket. The effective profile read has `governance: []`. The profile's own `directiveReferences` still names DIRECTIVE_028. The relation is visible only on the pack-scoped read. | rc.3 = main | OBSERVED; DOCUMENTED-INTENT (E3: `Base = Cand ∪ Lk`; ADR-0059 A4 "no read-time pull"; contract: `suggestion` "absent for one reached through requires") | **Intended** by the composition of documented rules. The outcome (a binding profile whose hard requirement is not in force, with no signal) is **undocumented**: no rule or ADR addresses it. Rule C32 carries an open "⚠ Unclear" on whether a lock also forces the artifact in force. Not a defect against the contract. |
| Q5 | Applying `built-in`'s `default` preset selects 4 mission types and 1 routing catalog. Result: `active 6, inactive 423` (the 6th is the locked `generic-agent`), and the `software-dev/implement` context has **0** artifacts. The description "Every built-in artifact is effective" comes from Core's absent-key semantics (`effective_when_absent: all`), which ADR-0053 d10 replaced for the service ("an absent activation key means none"). | rc.3 = main | OBSERVED (`q5.out`); SOURCE-SUPPORTED (open-packs `packs/built-in/presets/default.yaml` at 88c38e6b, last touched 8705ef9 2026-11-28; the comment removed after 213a059 said "a kind whose activation key is absent is unrestricted"); DOCUMENTED-INTENT (ADR-0053 d10; E2/E9) | **Wording defect** in Open Packs. It is repeated in `docs/organisations/index.md` l.76, and charter's test fixture `example-packs/built-in/presets/default.yaml` carries the same string. Behavior matches the service's documented intent. Not a measurement error: reproduced exactly on both builds. |
| Q6 | The accepted ADRs define three of the four concepts. **Live inheritance** (ADR-0085 d1) and **activation** as the service's stored document (ADR-0084 d1) are implemented and observed. **Pinning** (ADR-0085 d2) is a pack `version` label, not a revision or digest. It is **not honored** on main: the pinned and live activations read the same fingerprint, `pinNotHeld` is reported, and the next write drops the pin (`droppedPins`, stored `packs: [{packId}]`). **"Adoption evidence" is not a term of either ADR.** The nearest notions are "the project's update is the acknowledgement" (ADR-0084 d5, ADR-0085 d2) and the citable `governanceFingerprint` as "provenance evidence, not reproducibility" (ADR-0085 d5). No adoption record exists. | rc.3 = main | OBSERVED (pin test below); DOCUMENTED-INTENT (ADR-0084 d1–d5, ADR-0085 d1–d5) | Pin honoring is the **remaining implementation gap the ADR names** (d2: "The service as built does not yet honor this"): confirmed on main. Adoption evidence is **undocumented** as a concept. Doc drift: journey-09 still says "The project opts in", which ADR-0085 d7 requires the landing PR to reword. |

### 2. Q1: transitive obligations in detail

Observations below hold on both builds. "In force" means `state: active`.

| Relation (source S → target T) | Select S, no cascade | `cascade: [all]` | `cascade: [all], depth: 0` | At read (no write) |
|---|---|---|---|---|
| `requires` | S active; T `inactive/not_selected`, **no marker** | T active, `reason: selected` | T active | no pull |
| `suggests` | T inactive **with `suggestion {when, reason}`** | T active, `selected` (marker gone) | T inactive with `suggestion` | no pull; the suggestion is shown |
| `refines` | T inactive, no marker | T active | T active (hard relation) | no pull |
| `enhances` (S enhances T) | **S itself not in force**: `enhanced_target_not_in_force`, although selected | S and T active | S and T active | an enhancer is in force only while a target is (E6) |
| `specializes_from` (child → parent; parent `requires P_REQ`) | child active | child active, **P_REQ active, parent not in force** | (as cascade) | no pull |
| profile `directive-references` field | not resolved; served only as profile data | — | — | — |
| locked artifact | in force unconditionally (E3) | — | — | — |
| governing preset `must_have` | in force unconditionally (C31, E5) | — | — | — |

On the built-in closure, selecting `mission_type/software-dev` gave these counts:

| Write | Active artifacts | Items in `implement` context | `skippedByDepth` |
|---|---|---|---|
| No cascade | 2 | 0 | — |
| Cascade, depth 0 | 117 | 86 | 56 |
| Cascade, depth 1 | 182 | 142 | 13 |
| Cascade, unlimited (the default) | **200** | 158 | — |

For DIRECTIVE_010, every cascade variant gave 3 active artifacts.

C1's **159** (the candidate pack's 12 directives, unlimited cascade, rc.3) is the same mechanism. I did not re-run the
candidate pack. The default write paths differ:

- `PUT …/selections/{kind}/{id}`: no cascade unless `cascade` is sent; with `cascade`, depth is unlimited unless
  `depth` is sent.
- `PUT …/presets/{id}`: never cascades (OBSERVED: `default` gave the mission types only, and C45 found the same);
  `force` only clears deny entries.
- `PUT /activations/{id}` (full document): no cascade.

### 3. Q2 minimal reproduction (both builds)

1. Register `fl2-org` 1.0.0. The notice reads `floorAdded: [directive:G_MUST]`. `G_MUST` appears only in preset
   `fl2-gov` (`must_have: true`).
2. Create `{"schemaVersion":2,"packs":[{"packId":"fl2-org"}]}`. Nothing is selected and no preset is applied.
3. `G_MUST` reads `active / required / required:true`.
4. `PUT …/exclusions/directive/G_MUST` returns `409 artifact_required`, `requiredBy: [{packId: fl2-org}]`.
5. Applying only the convenience preset `fl2-conv` leaves `G_MUST` required as well.

### 4. Q6 pin reproduction (both builds)

1. Create `pin` with `packs: [{fl2-org, version: 1.0.0}]` and `live` with `packs: [{fl2-org}]`. Both select `S_REQ`.
2. Register `fl2-org` 1.1.0, which changes only the text of `S_REQ`. The result is `outcome: replaced`,
   `previousVersion 1.0.0`, with **`activationsAffected: []`** even though `S_REQ` is selected in both activations. That
   is a content-only change, which matches C45 G5.
3. `pin` reports `pinNotHeld [{fl2-org, 1.0.0}]`. `live` reports none. The `governanceFingerprint` of `pin` equals
   that of `live`.
4. The next selection write on `pin` returns `200 droppedPins [{fl2-org, 1.0.0}]`, and the stored packs become
   `[{packId: fl2-org}]`.

The four concepts, as the accepted ADRs define them:

| Concept | ADR text | Implemented? |
|---|---|---|
| Live inheritance | 0085 d1: an unpinned charter "is governed by the new version from the next answer. No acknowledgement … is needed." | Yes (OBSERVED) |
| Pinning ("revision pinning") | 0085 d2: "names a pack with a `version` … stays on that version until its pin is changed." The pin is a version label. No digest or revision pin is defined (the lockfile design is `@WIP`). | **No**: the named gap (OBSERVED on main) |
| Adoption evidence | Not defined. The nearest are "the project's update is the acknowledgement" (0084 d5, 0085 d2) and the fingerprint citation as "provenance evidence, not reproducibility" (0085 d5); "a cited fingerprint cannot be resolved back" | Only the fingerprint is citable; no record |
| Activation | 0084 d1: "The service's stored activation document is the authoritative active charter"; a local copy "never competes" (d2); the operator decides the discrepancy response (d3) | Yes (stored document; no actor or history) |

### 5. Residual questions

- UNRESOLVED-HYPOTHESIS: whether the governance walk should list unmet `requires` targets with a marker, the way the
  listing marks suggestions. No ruling covers it. C32's "⚠ Unclear" is the nearest open item.
- INFERENCE: whether "159/200 obligations" is the intended practical outcome is a product judgment the docs do not
  make. They state the mechanism and the default, citing core parity.

## 5. Consumption without core

Run on 2026-12-06 (UTC, about 06:05 to 06:25), in one agent session, inside a Linux sandbox. Read-only towards every
repository. Everything ran under the scratch directory
`(scratch evidence, not committed)` (written `$S` below). No Spec Kitty
CLI was used. Core's Python charter was not consulted, so nothing below rests on legacy behavior.

**Tags:** **OBS** = observed here; **SRC** = supported by source, contract or tests; **DOC** = documented intent;
**INF** = inference; **HYP** = unresolved hypothesis.

Run recipe for other investigators: `$S/SERVICE.md`. Both instances started here are stopped. The three checkouts show
no changes (`git status` is clean).

---

### §0 Reference baseline

| Item | Value | Source / tag |
|---|---|---|
| Charter `main` | `80f820fa4298048e073aa740de27f37029f4ebc0`, 2026-12-05T08:21Z ("ADR-0084 and ADR-0085 accepted") | `gh api …/commits/main`, local checkout (OBS) |
| Charter version strings on `main` | `gradle.properties` `version=0.1.0-SNAPSHOT`; OpenAPI `info.version` `0.2.0-SNAPSHOT` (OpenAPI 3.1.0); `openPacksRef=1692a3b1…` (the pin used by `syncPacks` and the usability script) | files (OBS) |
| Latest service release | `service-v0.1.0-rc.3`, 2026-11-20, pre-release, tag commit `cb9b1542…`. Assets: jar, native binaries (linux-x64/arm64, macos-arm64, windows-x64), `pack-check-0.1.0-rc.3.jar`, a `.sha256` per asset and `SHA256SUMS`. **No pack-doctor jar.** Earlier: `service-v0.1.0-rc.1` (2026-11-18). | `gh api …/releases` (OBS) |
| Contract releases | `contract-charter-v0.2.0-rc.3` (charter-openapi.yaml + .sha256, ActivationConfig.schema.json, charter-scenarios.tar.gz) and `contract-packs-v0.1.0-rc.2` (packs-contract.tar.gz + sha256), both at tag commit `33f3ad46…`, 2026-11-20 | releases API (OBS) |
| Provenance of release assets | Each rc.3 asset checked (jar, linux-x64 binary, pack-check) has one SLSA v1 provenance attestation from `.github/workflows/service-release.yml` at `refs/tags/service-v0.1.0-rc.3`. The digests match `SHA256SUMS`. | `gh api …/attestations/sha256:<digest>` (OBS) |
| Distances | rc.3 tag → `acb4b140`: 187 commits. `acb4b140` → `main`: 22 commits, 42 files, of which only one is under `service/` (`service/packs`); the rest are docs, ADRs, plans, kitty-ops and build-logic | compare API (OBS) |
| Open Packs `main` | `88c38e6b50d845a647eb65eed805616bbf661dd2`, 2026-12-03. 19 packs (built-in is a distribution pack aggregating six members at `==3.8.0`). No GitHub releases: the releases API returns 0. Tags exist: `v0.1.0`, `pre-charter-cutover`, `core-rc8-glossary-6562`. | API, files (OBS) |
| Open Packs → Charter alignment | `charter.lock.yaml`: `commit: acb4b140b0a69172556ad168fe66f54be82297d5` (a main pin by operator ruling of 2026-11-25/29). `release_tag`, `jar_sha256` and `pack_doctor_sha256` are empty, so CI builds from source and does not download a release. Open Packs is **not** aligned to any released service. | `charter.lock.yaml` (OBS) |
| First Light baseline (charter's own record) | Charter `acb4b140`, open-packs `1c8959f2`; service jar sha256 `42c11744…a5f26f57`, pack-doctor sha256 `1a9aea27…bf4060` | `docs/plans/first-light.md` §R6 (DOC) |
| Charter contract | 71 paths, 79 operations. The switch gate (`contracts/charter/scenarios/switch-gate.yaml`) marks 77 `ready` and 2 `held` (`deleteActivation`, `getPackRegistration`, each for an unasserted 500), and none reserved. ADR-0022 D6: the first operation core switches needs contract 1.0.0. | files (SRC) |
| Packs contract | `contracts/packs/`: `file-kinds.yaml`, 28 JSON Schemas (Draft 2020-12; 5 Markdown-structure schemas, `charter.schema.json` included), `conformance/classifier-cases.yaml`. Version carried by the top heading of `contracts/packs/CHANGELOG.md`. | README (SRC) |
| Tooling | Service (REST, HAL-style `_links`, OpenAPI served at `/api/v1/openapi.yaml`); `pack-doctor` (validate/remediate; built from source only); `pack-check` (released, older); generated `client-java` (built, not published, #220); `scripts/usability/service-usability-run.sh` (manual); docsites for charter, open-packs and wayfinder all answer 200; open-packs `scripts/ci/*` (schema pass, digest check, service check, pack-doctor gate) | files, curl (OBS) |
| Not present | The First Light I1 quickstart and start script (`~/.charter` interface, M1) and the I2 read-only agent script (M2) are planned in `docs/plans/charter-delivery-2026-12-01.md` and not on `main`. No container image is published (#234). No published Java or Python client. | grep, docs (OBS/DOC) |

**Wayfinder ratification state** (ADR-0001 §2: `doc_status: active` plus a `verified` stamp by the Architect, or an ADR
`## Status: Accepted`; checked at wayfinder `16bd52ea`, OBS):

- **Ratified pages:** only `docs/operations/ways-of-working.md` (`active`, verified by the Architect at
  2026-12-05T11:18:43Z).
- **Accepted ADRs:** ADR-0001, ADR-0003 and ADR-0004. ADR-0002 is "Proposed. Not approved."
- **Not ratified:** everything else is `draft`. That includes `architecture/charter.md`,
  `plans/charter-integration-dependencies.md`, `research/activation-authority-records.md`, the charter-composition
  proposal, and both 2026-12-05 source records. Source records are records of direction, not authority (their own
  notes say so).
- **Direction records used as context, not as ratified content:**
  - The direction record of 2026-12-05 says "not an accepted ADR … authorises no implementation".
  - The ratification of 2026-12-05 states that "ratification … does not constitute adoption or activation of a
    technical Charter configuration".
- **Charter side:** ADR-0084 (service holds the authoritative active charter) and ADR-0085 (live governance; pin by
  choice) were Accepted 2026-12-05 by the operator (SRC).

---

### Capability inventory: what the Charter service does today

| Capability | State | Evidence |
|---|---|---|
| Service metadata, hypermedia root, served contract | Implemented | `/api/v1/info`, `/api/v1/`, `/api/v1/openapi.yaml` 200 (OBS). |
| Offering (packs configured under `<root>/packs/` plus registered ones), kind taxonomy | Implemented | `/offering` lists id, level, version and `dependsOn`; `/offering/kinds` (OBS). |
| Pack-scoped reads: artifacts by kind, mission types with steps and skeletons, presets, glossary, assets with payloads, skills, routing catalogs, references | Implemented | e.g. `GET /packs/foundation/artifacts/directive/DIRECTIVE_010` returns the structured directive (OBS). |
| Pack registration: filesystem source | Implemented, off by default | 7 org packs registered on the main build (OBS). |
| Pack registration: https archive source | Implemented, off by default | Allowlist refusal observed (OBS). A real download was not proven: the upstream failed in this sandbox, and the source is documented to use no proxy (SRC, HYP that the sandbox is the cause). |
| Pack registration: git source | Implemented, needs host git ≥2.50.1 | Here 503 `pack_source_unavailable` (git 2.43) (OBS). |
| Archive upload (`PUT /packs/{id}`), artifact and relationship writes, pack delete | Implemented per contract | Not exercised (SRC). |
| Activations (create, replace, delete, select, exclude, apply preset), with If-Match concurrency | Implemented | Stored as `<root>/activations/<id>-<hash>/activation.json`. 428 without If-Match, 415 without a JSON body (OBS). |
| Resolution: effective set with state and reason per artifact (`selected`, `required`, `locked`, `not_selected`…), skipped report, tensions, effective graph, references ("why it applies") | Implemented | (OBS) |
| Task guidance: `…/mission-types/{mt}/actions/{action}/context`, `/prompt`, `/profile-selection`; role-based profile selection; model recommendation (needs `agentProfile`) | Implemented | (OBS) |
| Org governance: governing presets (`must_have`), `policy.yaml` locked/extendable | Implemented | 409 `artifact_required` / `artifact_locked` (SRC, enforce-org-presets guide; not exercised). |
| Live governance | Implemented | A content edit changes `governanceFingerprint` at once, and restoring the content restores the same value (OBS). |
| Version pins honored (ADR-0085 D2) | Not built | The pinned 2.4.0 became `pinNotHeld` after re-registration as 2.5.0. The stored config keeps the pin (OBS; ADR-0085 says "not built"). |
| Outdated-version notice (ADR-0033 D8) | Not built | (DOC) |
| Reconstructing past governance from a fingerprint | Not built | ADR-0085 D5 names the gap (DOC). |
| Listing or enumerating activations, binding an activation to a project | Not built | `GET /activations` returns 405 (OBS). There is no project-identity member (SRC). |
| Authn/authz | One bearer token. No roles, so every holder can read and write. Requests carrying `Origin` are 403. In container mode, an allowed-hosts check. An audit log line names the operation, pack, source and locator. | (OBS) |
| Offline file validation | Implemented in pack-doctor and in the Open Packs schema pass | See C3 below. |

---

### C3 Independent consumption

#### Getting the service

1. **Released artifact (OBS).** All seven rc.3 assets downloaded in about 9 s:
   - via `gh api -H "Accept: application/octet-stream" …/releases/assets/<id>`, since `gh release download` fails (GraphQL is blocked in this environment);
   - `sha256sum -c SHA256SUMS --ignore-missing` passes for the jar, the linux-x64 binary and pack-check.
2. **Native binary run (OBS).** It started in 0.31 s with the flags below. Startup log: "git 2.43.0 … older than 2.50.1. The git source answers 503."

   ```bash
   env -i HOME=$R PATH=/usr/bin:/bin LANG=C.UTF-8 TZ=UTC CHARTER_WORKTREE_TOKEN=$(cat $R/token) \
     $S/dl/rc3/spec-kitty-charter-service-0.1.0-rc.3-linux-x64 --configRootLocation=$R/root \
     --server.address=127.0.0.1 --server.port=18081 --spring.config.location=classpath:/application.yaml \
     --charter.registration.enabled=true --charter.registration.staging-dir=$R/staging \
     --charter.pack-sources.filesystem.enabled=true --charter.pack-sources.filesystem.root=$R/src
   ```

3. **Build from a scratch clone of `main` 80f820fa (OBS).**
   - Command: `./gradlew --no-daemon :deployable:bootJar :pack-doctor:packDoctorJar -PopenPacksDir=…`, with a fresh
     `GRADLE_USER_HOME`.
   - Duration: 10 min 56 s, which includes a 1.2 GB dependency download and a host shared with other builds.
   - `syncPacks` was not needed. The shallow clone was sufficient.
   - The **jar sha256 values are byte-identical to First Light R6**: `42c11744…`, and pack-doctor `1a9aea27…`. The
     `acb4b140`→`main` delta does not affect the artifacts, and the build is reproducible.
   - Startup: 3.7 s. `:client-java:jar` then took 30 s and generated 222 Java files.

**Configuration a consumer must supply (OBS/SRC):**

- **Token.** It is read only from the environment, and must be at least 32 characters in container mode.
- **Port.** The default is 0 (random). It is in the log line "Tomcat started on port N".
- **`--configRootLocation`.** The default is `~/.spec-kitty/charter`, a global location, so set it explicitly.
- **Registration and each source kind.** Each is off unless switched on.
- **Fixed API prefix.** `/api/v1`.
- **Nothing is created on first run.** The packs must be copied in by hand.

#### Version skew between the release and the content (OBS)

The rc.3 release and current Open Packs disagree. The open-packs pin names a `main` commit with no release (see the
baseline).

- **Serving still works.** rc.3 serves the 7 built-in packs copied into `<root>/packs/`: offering 200.
- **Registration refuses most org packs.** rc.3 refuses 7 of 9 org packs (python, java, go, rust, qa, event-driven,
  pack-authoring) with `422 validation_failed` / `manifest_membership` ("lists constituent anti_pattern:… which the
  pack does not hold"). Only cave-kitty and spdd register.
- **The rc.3 pack-check fails too.** It exits 1 on Open Packs, with 265 `manifest_membership` and 265 `round_trip_red`
  ("no adapter models kind other:anti_patterns").
- **The main build accepts the same content.** It registers all seven packs that rc.3 refused, and pack-doctor exits 0:
  19 packs, 5 checks (PACK, CLOSURE, REFERENCES, RELATIONS, ROUND_TRIP), 0 violations, 19 `file_not_held` warnings,
  13 s.
- **Built-in content loads under rc.3 although registration of the same file shapes is refused.** The built-in packs
  carry anti-pattern files too (e.g. refactoring). The hypothesis that config-root reads only warn on unheld files while
  registration applies the membership rule is unresolved (HYP).

**Conclusion (INF):** no released Charter artifact can currently consume the published packs end to end.

#### Consumer 1: a human contributor seeking applicable guidance

- **Discovery.**
  - The docsites answer (OBS).
  - The open-packs generated per-pack page is an inventory with counts and a checksum. It carries no artifact text:
    `DIRECTIVE_010` and "Specification Fidelity" are absent from the foundation page (OBS).
- **Retrieval.** `GET /packs/{id}/doc` serves README Markdown (`Accept: text/markdown`) for registered packs, e.g.
  cave-kitty (OBS).
- **Built-in packs give 404.** `/packs/foundation/doc` and `GET /packs/foundation` answer 404 `pack_not_found`: "built-in
  pack: read-only and has no registration summary" (OBS). A person reading built-in guidance via the service gets
  structured JSON artifacts, not documents.
- **Reading packs directly from the repository works offline** with no tooling.
- **Preset descriptions do not match behavior (OBS).**
  - The `built-in` preset `default` says "Every built-in artifact is effective".
  - After applying it, the effective summary reads `active 6, inactive 423`. The action context for
    `software-dev/implement` holds **0 artifacts**.
  - Rule E9 in `composition-and-activation-rules.md` makes only selected or required artifacts active (SRC).
  - The preset text reflects other semantics: the absent key in-force behavior that
    `CLAUDE.md` attributes to `effective_when_absent: all`. That is INF, from legacy-era wording; it is not evidence
    about the service.

#### Consumer 2: an AI collaborator seeking task-specific guidance

The route is **implemented** (OBS). After the `minimal` preset plus one tactic selection:

- **Context.** `GET …/mission-types/software-dev/actions/implement/context` returns 7 artifacts. Each carries `kind`,
  `artifactId`, `packId`, `level`, `state`, `reason: selected` and `appliesThrough: action`, plus `revision` and
  `governanceFingerprint`.
- **Explanation.** `…/references` explains links (e.g. DIRECTIVE_010 `requires` procedure
  specification-traceability-check).
- **Number of calls.** The effective-artifact read carries **no text**. The text needs a third call to the pack
  artifact link. That gives 1 + N×2 calls, plus If-Match handling for writes.
- **Profile selection.** `…/profile-selection` (role `implementer`) returned only the fallback `generic-agent`.
- **The step prompt (19 KB) is tool-specific (OBS).** It is the old `/spec-kitty.implement` command prompt. It instructs
  `spec-kitty agent action implement`, `spec-kitty next`, `spec-kitty charter context`, `spec-kitty safe-commit` and
  others. The step's `bootstrap` substep has `command: spec-kitty charter context --action implement --json`. An agent
  without the CLI receives instructions it cannot follow. This is pack content, not a service defect (INF).
- **No read tool or adapter exists.** M2 is planned, not built (DOC).

#### Consumer 3: a conventional tool wanting structured data

- **Contract and JSON (OBS).**
  - The OpenAPI is served and released with a sha256. Responses are JSON with `_links`.
  - Problem+JSON errors carry `code`, `detail` and `violations[].pointer`. For example, the bad member `pack` in an
    activation body returned "/packs/0/pack unknown_member".
  - ETag/If-None-Match → 304. Paging uses `pageCursor`.
  - Headers on every answer: `Charter-Contract-Version`, `Charter-Worktree`, `Charter-Source-Fingerprint`.
- **Client.** A Java client generates and compiles from source in 30 s (OBS). None is published (#220).
- **Version reporting (OBS).** The rc.3 binary reports `contractVersion: 0.2.0-SNAPSHOT`, not `0.2.0-rc.3`. A client
  cannot tell from `/info` which released contract it speaks.
  - The served OpenAPI differs between rc.3 and `main` from line 2737, although both are labeled `0.2.0-SNAPSHOT`.
  - The `main` build reports `serviceVersion: 0.1.0-SNAPSHOT`.

#### Consumer 4: an organization administrator

- **Registration diagnostics (OBS).**
  - Registration is asynchronous: 202, then poll `/pack-registrations/{id}`.
  - Diagnostics are clear: fault count, file pointer, code.
  - The result records `outcome: replaced`, `previousVersion` and `source {kind, path}`.
  - Each registration writes an audit log line.
- **Inspecting adopted governance (OBS).**
  - `GET /activations` is 405, so the service cannot enumerate stored activations. They are visible only on disk under
    `<root>/activations/`.
  - The offering shows no per-pack revision or source. `getPack` does, but only for registered packs.
- **Updates (OBS).**
  - Re-registering python with a new version made a pinned activation report `pinNotHeld`.
  - `notices.activationsAffected` was `[]` for two activations whose closure holds python. This agrees with the contract
    definition (only in-force-set or in-force-version changes count), because no python artifact was selected.
  - It is unresolved whether a text-only change to an in-force artifact with no version bump is ever notified (HYP).
- **Org presets and policies.** Present in the contract and guide; not exercised here.

#### Cross-cutting properties

- **Revision identity and reproducibility (OBS).**
  - `revision` (the document) and `governanceFingerprint` (the closure's packs) are separate. Selections change
    `revision`; a pack edit changes the fingerprint deterministically.
  - The fingerprint cannot be resolved back to content (ADR-0085 D5, DOC).
  - Artifacts are digest-pinned and attested; builds are reproducible.
- **Offline use (OBS).**
  - The service runs entirely from local files with filesystem sources.
  - The Open Packs schema pass runs offline with `--contract <dir>`.
  - Its default fetch of the pinned contract failed with HTTP 404 only because a `GITHUB_TOKEN` in the environment was
    sent to raw.githubusercontent. It succeeds with `env -u GITHUB_TOKEN`: 19/19 packs ok, 15 s. This is
    environment-specific (OBS).
- **Failure isolation (OBS).**
  - One malformed built-in file (`refactoring/agent_profiles/randy-reducer.agent.yaml`) made `/offering`, the unscoped
    activation's context and its effective reads answer 500 `pack_unreadable`, naming the file and the parse error.
  - A pack-scoped read of foundation and an activation scoped to `packs:[foundation]` still answered 200.
  - The broken artifact's own read answered **404 `artifact_not_found`** ("has no agent_profile"), not "unreadable",
    which is a misleading diagnostic.
  - With the content restored, everything recovered without a restart.
  - Unreachable or refused sources fail cleanly:
    - git (old binary): `503 pack_source_unavailable`;
    - a non-allowlisted https host: `pack_source_refused host_not_allowed`;
    - an unreachable https host: refused with problem 502 "the upstream failed", which has no `code`;
    - a bad filesystem path: `path_refused`.

#### Operations possible without a persistent service (OBS)

| Tool | Result |
|---|---|
| `pack-doctor validate --config-root . --round-trip --full` (built from main) | exit 0, full report JSON. A broken pack gives exit 1, `unreadable`, and the pointer to the file. |
| `pack-doctor remediate` | Available; not run. |
| rc.3 `pack-check` (released) | Runs, but is outdated against current content (exit 1). |
| open-packs `validate_pack_schemas.py` (needs pyyaml, jsonschema) | 19/19 ok |
| `check-pack-digests.sh` | All tree digests match |
| `charter_service_check.py` / `charter_pack_doctor.py` | Wrap the jar; need Java 25 and a jar. Not run. |
| Reading the YAML and Markdown in `packs/` | Works, but with no resolution: no effective set and no context. |

Composition and resolution, meaning the effective set, task context and profile selection, require the running service
(SRC: no CLI entry for them in pack-doctor).

## 6. Adoption, activation and governance semantics (C4/C5)

Cited elsewhere as "C45". Run on the rc.3 service with test packs; see the corrections in section 1 for what later runs on `80f820fa` changed.

Operation First Light, researcher C4/C5. Date 2026-12-06. Read-only toward every repository; all work in scratch
((scratch, not retained)).

### 0. Sources, setup and evidence tags

- spec-kitty-charter `main` 80f820fa (shallow checkout: release tags are absent, so rc.3 cannot be diffed against
  `main`). Running binary: release asset `spec-kitty-charter-service-0.1.0-rc.3.jar`, which investigator A downloaded
  ((scratch, not retained)). It reports `serviceVersion 0.1.0-rc.3` and `contractVersion 0.2.0-SNAPSHOT`. ADR-0084 and
  ADR-0085 both state "Representation is unchanged", so the newer docs-only commits on `main` should not change
  behavior. That is an INFERENCE.
- spec-kitty-open-packs `main` 88c38e6b. Wayfinder: the docs named in the brief.
- **My own instance:** `java -jar …rc.3.jar` on **127.0.0.1:18745**. It ran with these settings:
  - its own config root, (scratch, not retained);
  - its own worktree token;
  - `CHARTER_REGISTRATION_ENABLED=true`;
  - the filesystem source on.

  Charter's example `built-in` pack is copied into `root/packs/`; that copy is test fixture content, not Open Packs.
  Scripts are in (scratch, not retained) (`start.sh`, `reg.sh`, `snap.sh`). Raw outputs were kept in scratch and are not retained. **Stopped**: PID 2220 was killed. Investigator A's native instance, PID 2176, was not touched.
- I wrote my own test packs, which are not Open Packs content:
  - `fl-org`, an org pack, registered as v1.0.0, then 1.1.0, 1.2.0 and 1.2.1;
  - `fl-proj`, a project pack;
  - Charter's example `tensions` pack, registered unchanged.
- Tags: **OBSERVED**, **SOURCE-SUPPORTED**, **DOCUMENTED-INTENT**, **INFERENCE** and **UNRESOLVED-HYPOTHESIS**.
- Core's Python charter is not used as evidence anywhere in this file.

### 1. Vocabulary the Charter service actually has (C4 core question)

| Wayfinder candidate stage (terms-and-boundaries.md) | Charter concept / surface | Verdict |
|---|---|---|
| **PROPOSED composition** (candidate, inspectable, not in force) | No such state exists. An activation document (`/activations/{id}`, `ActivationConfig`) is in force the moment it is written: there is no draft or proposed flag. ADR-0033 d3 says "an admin proposes, and the project's update is the acknowledgement", and ADR-0084 d5 keeps that sentence, but there is no operation for it (Wayfinder terms-and-boundaries row "Candidate Charter": "'admin proposes', which has no operation yet"). | **Not distinguished.** SOURCE-SUPPORTED (contract has no proposal resource, no state field, and no `dryRun` on any activation write; `DryRun` appears only on `packs.yaml` / `packs_packId.yaml`). Workaround, INFERENCE + OBSERVED mechanics: `activationId` is opaque and its meaning is the client's (ADR-0020 D2), so a client can create a scratch id (`candidate-…`), inspect every effective read on it, then `PUT` its `config` to the real id. Nothing marks the scratch id as a candidate. Any reader can read it as governance in force. |
| **RATIFIED adoption** (recorded human act bound to a specific candidate) | Writing the activation document *is* the adoption. Nothing records who wrote it or why. `Activation` holds `activationId`, `revision`, `config`, `dropped` and `droppedPins`, and no actor field. There is no revision history: there is no `/revisions` path. Access is one worktree bearer token (hosted login is `@WIP`, journey-10). **Partial binding exists.** `If-Match` with the `getActivation` ETag covers both the revision and the closure's `governanceFingerprint`. OBSERVED: after a pack-only change (v1.2.1), a write that carried the earlier `getActivation` ETag was refused `412`, and the same write carrying the bare revision was accepted. So a client can bind its write to the governance it inspected. | **Not represented as a concept.** Binding is possible as a precondition, not as a record. SOURCE-SUPPORTED + OBSERVED. |
| **OPERATIONAL activation** (adopted charter in force; resolution reads it) | Stored `ActivationConfig` (`packs`, `selected`, `deactivated`, `languages`), plus the derived floor (`Req ∪ Lk`). ADR-0084: the service's store is the authoritative record. | **Represented, validated, resolved.** OBSERVED. |
| **CONTEXTUAL consumption** (what applies to this action, now) | Effective reads, listed below. Each carries `revision` and `governanceFingerprint`. | **Represented and resolved.** Enforcement belongs to the consumer. OBSERVED. |

The effective reads behind contextual consumption:

- `GET …/artifacts{?kind,state}` (state, reason, `required`, `policy`, `satisfiedBy`);
- `…/skipped`;
- `…/graph` (incl. `layerOverrides`);
- `…/tensions`;
- `…/mission-types/{mt}/actions/{a}/context`, where each artifact has `appliesThrough: action|project` (OBSERVED for `software-dev/implement`);
- `…/prompt`, `…/profile-selection` and `…/model-recommendation`.

**Net:** Charter has two stages, not four. One write is composition, adoption and operational activation at once.
Contextual consumption is a separate read side. Wayfinder's own reading agrees: "Candidate composition, adoption and
activation are one write" (terms-and-boundaries.md §"Discovery and contextual resolution exist in part").

### 2. C4 mechanisms, one by one

| Need | Existing mechanism | Evidence |
|---|---|---|
| **Select individual practices** | `PUT …/selections/{kind}/{id}` with optional `cascade` (a kind list or `["all"]`), `depth` (counts `suggests` hops) and `includeDeactivated`. `PUT …/presets/{presetId}` expands a preset into `selected`. A full `PUT` of `ActivationConfig` also works. **Absent means none** (ADR-0053 d10, DIV-203): an empty document puts nothing in force except the floor. | OBSERVED: `fl-baseline` applied FL_A and FL_C; select `fl-tactic` with cascade. |
| ↳ caveat: presets do not cascade | Applying `fl-baseline` selected FL_A but **not** FL_B, which FL_A `requires`. A cascading select of FL_A later added FL_B and FL_D. | OBSERVED (r-snap v1; select output `applied: FL_B, FL_D`). |
| **Refine / extend adopted guidance** | (a) **Layer override**: the same id at a later level (project over org over built-in) replaces the whole artifact when the owner's level is `open` (ADR-0059 D3, C21). (b) **`overrides` edge** onto an `open` target (C27). (c) **`enhances` edge**: adds to the target without replacing it; allowed on `open` and `extendable` targets. (d) A step enhancement plus prompt fragments (ADR-0066). | OBSERVED: `fl-proj` FL_A won over `fl-org` FL_A (`layerOverrides: winner fl-proj, loser fl-org`). Trying to replace the locked FL_B gave `409 governance_policy_violation`. |
| **Exclude unsuitable prescriptions** | Per activation: `PUT …/exclusions/{kind}/{id}` (deny list, persists across pack upgrades: ADR-0013). Pack-wide: removal by a derived pack (ADR-0030, C26) is **ruled, not built**; the representation is undecided. A required item can be denied only when an active override of it satisfies it (R6/W26). A locked item can never be denied. | OBSERVED: deny of required FL_D → `409 artifact_required` (names `requiredBy: fl-org`). After FL_LOCAL `overrides` FL_D at project level, a create denying FL_D was accepted; FL_D read `excluded`, with `satisfiedBy: FL_LOCAL`. |
| ↳ caveat: governing presets apply on closure membership | Every `must_have` item of **any** preset of **any** pack in the closure joins the required floor (C31), **whether or not that preset was ever applied**. Adopting one practice from a pack therefore imports that pack's whole governing floor. Open Packs `internal/presets/base.yaml` relies on this ("The required floor of every project whose closure holds this pack"). | OBSERVED: `fl-mandate` was never applied, yet FL_C came out `required`/`reason: required`, and registration reported `floorAdded: FL_C`. |
| **Resolve conflicting guidance** | Compose time, refusal: two siblings changing one artifact, or two siblings holding one preset id, refuse the compose. Only the distribution pack's `overrides` entry settles the conflict (ADR-0048 d9; `composition.feature` scenarios 642–1127). Levels: the later level wins only where the owner permits (`μ`, tighten-never-loosen, ADR-0012). Content tension: a `tension` edge plus `reconciles_tension` (ADR-0028/0045). The service **reports** a tension and does not refuse it. | OBSERVED: activation `fl-tension` created `201` while holding an unreconciled pair. `GET …/tensions` gave `findings: unreconciled_tension`, `resolutions: [reconcile, deactivate_one_side]` and hypermedia `exclude-source`/`exclude-target` links. The reconciled pair named `reconciledBy`, `when` and `reason`. |
| **Express local applicability conditions** | `scope` relation (mission_type/action → guidance); action context `appliesThrough`; `languages` filter (an artifact's language tags); `when` and `reason` on edges; directive `scope` text; profile `appliesToLanguages`. `contextActivations` (per mission type or action activation) were **left out** of the document (ADR-0020 ruling 2). | SOURCE-SUPPORTED. `when`/`reason` OBSERVED on the tension read. Directive `scope` is served as text and does not affect resolution (§3). |
| **Preserve integrity constraints** | `policy.yaml` levels `open`/`extendable`/`locked` (ADR-0012/0063). The floor `Req ∪ Lk` is derived and never stored (I6). Registration validates schema, closure, ranges, relation endpoint table and manifest. Removing a pack with dependents is refused. | OBSERVED: `artifact_locked`, `artifact_required`, `governance_policy_violation`; `deletePack?dryRun=true` gave `409 pack_has_dependents` naming both activations. |
| **Inspect the effective composition before adoption** | For a pack change: `PUT /packs/{id}?dryRun=true` and `DELETE …?dryRun=true` report `notices` (`activationsAffected`, `floorAdded/Removed`, `locksAdded/Removed`) without writing. For an activation: **no dry run**. You inspect only after writing, unless you use the scratch-id workaround. | OBSERVED: dry run of v1.2.0 named `floorAdded FL_D`, `locksAdded FL_B` and both activations, and the stored version stayed 1.1.0. |
| **Adopt a reviewed composition** | Write the document (above). No adoption record (§1). | — |
| **Revise / withdraw** | Unselect, re-activate, deactivate and replace, each optionally `If-Match`-guarded. `DELETE /activations/{id}` → `204`. Restoring an earlier configuration means PUTting a client-held copy, because the service keeps no history. Re-registering an **older pack version is refused** (`409 pack_version_conflict`: the version only moves forward, ADR-0081 D2). | OBSERVED: re-registering v1.0.0 after 1.1.0 was refused. |

### 3. Exercise: pack update against an adopted composition (OBSERVED unless marked)

Setup:

- `fl-org` 1.0.0 holds directives FL_A, FL_B and FL_C, tactic `fl-tactic`, and the edge `FL_A requires FL_B`.
- Its presets are `fl-baseline` (FL_A, FL_C) and `fl-mandate` (FL_C `must_have`).
- `fl-live` has `packs: [{fl-org}]`.
- `fl-pinned` has `packs: [{fl-org, version: 1.0.0}]`.
- Both had `fl-baseline` applied and `fl-tactic` selected.

| Step | Change | Result |
|---|---|---|
| 1.0.0 → **1.1.0** | FL_B text changed; FL_C and `fl-mandate` removed; FL_D added with edge `FL_A requires FL_D` | `outcome: replaced`, `previousVersion 1.0.0`, `activationsAffected: [fl-live, fl-pinned]`, `floorRemoved: FL_C` |
| | **Auto-inherited** | Yes, at once, with no acknowledgement. The pack read serves the v2 FL_B text. |
| | Stored document | **Unchanged**: same `revision`, still selects FL_C. |
| | Effective reads | `governanceFingerprint` and ETags changed. FL_C is dropped from the answer and listed in `skipped.staleIds`. |
| | New `requires` edge | **Did not** bring FL_D into force: FL_D read `inactive / not_selected`, so FL_A was active without a requirement. Only a later cascading write picked FL_D up. |
| | **Pin** | `fl-pinned` read **exactly the same 1.1.0 content and the same fingerprint** as `fl-live`. Its only signal was `skipped.pinNotHeld: [{fl-org, 1.0.0}]`. |
| | First later write on `fl-pinned` | Silently converted the pin to unpinned and reported it: `droppedPins: [{fl-org, 1.0.0}]`, `dropped: FL_C`. The stored config became `packs: [{packId: fl-org}]`. This is the gap ADR-0085 d2 names: "The service as built does not yet honor this." |
| Deny, then **1.2.0** | FL_B was denied in `fl-live`; then 1.2.0 locked FL_B and made FL_D `must_have` | The dry run predicted it all. After registration: FL_B `active / locked`, the deny entry kept but not applied (`denyNotApplied: directive:FL_B`, reason `locked`); FL_D `required`. A `GET`→`PUT` of the same body was accepted. A newly added deny of required FL_D was refused `409` (ruleset A4/W26: a replace is judged only on the deny entries it adds). |
| **1.2.1** | Text of the **in-force, selected** FL_A changed | `activationsAffected: []` and every notice empty. Only the fingerprint and ETag changed. Source: `ActivationImpactAdapter.differs()` compares the in-force set and each winner's (pack, level, policy), not content. The contract (`PackRegistrationNotices.activationsAffected`) says the same. |

Answers to the brief:

- **Auto-inherited?** Yes, by default (ADR-0085 d1, DOCUMENTED-INTENT, and OBSERVED).
- **Pinned by digest?** No. A pin is a `version` label only. Pins are not honored: the service holds one version per
  pack, and a later write drops the pin. There is no digest pin on an activation. The two-tier lockfile integrity
  design (`integrity/pin-and-verify.feature`) is `@WIP` and not in the contract.
- **Explicit adoption required?** No, for unpinned charters. ADR-0033 d7's opt-in is superseded. Journey-09's
  opt-in scenarios are `@WIP`.
- **Diff or drift detection?**
  - Coarse, per activation: `governanceFingerprint`, the ETag, `staleIds`, `pinNotHeld`, `denyNotApplied`,
    `requiredNotHeld`.
  - Per registration: `activationsAffected` and the floor and lock notices, which only cover membership, level and
    policy changes.
  - **No artifact-level content diff, no content-change notice, and no way to fetch a replaced version's content.**
    ADR-0085 d5 says the version history is "for label reuse only".
- **Detection vs authority:**
  - The service only detects and communicates (ADR-0085 d4: "communicated, not gated").
  - Authority over the *response* lies with the operator (ADR-0084 d3). Charter neither represents nor records it.
  - Authority to *change the offering* comes from holding the registration flag and the token. Pack registration is
    not an adoption act for any activation.

### 4. C5 — semantics table

R = REPRESENTED (field/relation), V = VALIDATED (refused if violated), Res = RESOLVED (changes effective output),
E = ENFORCED (something prevents action at runtime). "Charter-E" means the service refuses a *charter write*, not work
actions.

| Distinction | R | V | Res | E | Notes / evidence |
|---|---|---|---|---|---|
| **Applicable vs inapplicable** | Yes: `state` active/inactive/excluded, `reason`, `languages`, `scope` edges, `appliesThrough`, `missionTypeNotInForce` | Yes: unknown ids `422`; stale ids dropped | **Yes** | No (consumer) | OBSERVED. The applicability of directive `scope` text is not evaluated (SOURCE: `Directive.scope` is only serialized). |
| **Mandatory vs preference** | Yes: `must_have` in presets → `required`; directive `enforcement` (`required`, `lenient-adherence`, `advisory`); `requires` vs `suggests` | `must_have` yes (deny refused). `enforcement`: token parsed only. `requires`: endpoint table only. | `must_have` **yes** (floor); `enforcement` **no**; `requires`/`suggests` **only at write time (cascade)** | Charter-E for the floor; no runtime E | OBSERVED: FL_A active without its required FL_B, and invariant §6 has no "requires closure in force". `enforcement` is used only in `ArtifactDtos`/YAML binding (SOURCE). |
| **Permission vs prohibition** | Prohibition: required+locked directive phrased inversely (ADR-0031 d4); `rejects` → anti_pattern (severity smell/severe/breaking). Permission: directive `explicitAllowances`; mutability levels as permissions over packs | Anti-pattern needs its file; mutability yes | Mutability yes; `explicitAllowances` and anti-pattern severity no | Mutability is Charter-E (`governance_policy_violation`) | Permission/prohibition over **work** is prose in artifacts. Over **charter composition** it is the mutability policy. |
| **Recommendation vs adopted prescription** | Offering/pack (available) vs activation (selected/required); `suggests`; convenience vs governing preset (derived from `must_have`) | Yes | **Yes** | No | There is no "recommended but not adopted" state inside an activation: `inactive / not_selected` covers both "not chosen" and "never considered". |
| **Integrity constraint vs organizational policy** | Integrity: `policy.yaml` `locked`/`extendable` ("never changed"). Org policy: governing preset `must_have` ("always present"). The two are independent by design (enforce-org-presets guide; ADR-0031 d3) | Both | Both | Charter-E only | Retired `org-charter.yaml`/`required_*` is refused (`retired`, #431); none found in Open Packs. "Cross-repository policing is out of scope" (ADR-0031 d5). |
| **Delegated responsibility vs decision authority** | Responsibility: profile `role`/`altRoles`, `collaboration.handoffTo/From`, substep `delegation` (guidance candidates, never profiles), `role_pins`, profile-selection. **Decision authority: not represented.** No actor, adopter, approver or authority field anywhere in `ActivationConfig`/`Activation` | Role pins tighten-only; profile endpoints | Profile selection yes | No | `delegates_to` is retired (ADR-0077 d6). Decision authority ("operator decides", ADR-0084 d3) lives outside Charter. |
| Conflict (tension) | `tension`, `reconciles_tension`, `when`, `reason` | Endpoints | Reported (`findings`) | No (write accepted) | OBSERVED |
| Lineage | `specializes_from` | Endpoints, cycles | Walked as pass-through; never put in force | — | ADR-0059 D2.4 |
| Guards | `guard` + `implemented_by` asset, `blocking`, `on_indeterminate` | Closure check | Served | **By the client** (guard/1: "the client passes … stdin") | ADR-0054. Charter declares; the runtime executes. |

### 5. Concepts that belong to consumers or other ecosystem responsibilities

- **Runtime enforcement** of directives, guards, anti-pattern severity and step transitions: the Mission Engine or
  harness (ADR-0054; Wayfinder charter.md "does not interpret lifecycles").
- **Adoption records, approver identity and delegated decision rights:** candidate concepts in Wayfinder
  (CG-4, CG-5, participation-and-authority.md), allocated nowhere. Events `DecisionPoint` carries an actor and an
  authority role, so it is a plausible home. That is an INFERENCE.
- **Local copies and discrepancy detection:** unallocated (ADR-0084 d4, Wayfinder D-13).
- **Historical reconstruction:** a goal with no mechanism (ADR-0085 d5, D-07). The fingerprint can be cited but not
  resolved.
- **Cross-repository compliance policing:** org CI or a commercial package (ADR-0031 d5).
- **Modeling the organization** (who does what): outside Charter (Wayfinder charter.md).

### 6. Gap classification

| # | Finding | Class |
|---|---|---|
| G1 | No proposed/candidate state and no adoption record; composition, adoption and activation are one write | **Unresolved product-architectural decision** (CG-4/5 are candidates). Partly **existing capability misunderstood**: `If-Match` on the `getActivation` ETag binds a write to the inspected governance, and a scratch `activationId` gives an inspectable candidate. |
| G2 | Must-have items of an unapplied preset still bind every activation whose closure holds the pack | **Discoverability/documentation**: the glossary's "Activation preset" says "a project applies". Also **composition friction** for selective adoption from a pack that carries a governing preset. |
| G3 | `requires` is a write-time cascade, not a read-time integrity constraint; presets do not cascade; a new `requires` edge in an update does not reach existing activations | **Representational limitation / unresolved decision** (I14 and the absence of any "requires-closure" invariant are deliberate). Easily misunderstood as integrity. |
| G4 | Pins are not honored; a later write silently unpins (reported in `droppedPins`) | **Implementation gap acknowledged by an ADR** (ADR-0085 d2). Not a defect against the current contract. |
| G5 | Content-only change of an in-force artifact gives `activationsAffected: []`; no per-artifact content diff; old versions not retrievable | **Representational limitation** (consistent with the contract text), against ADR-0085 d4's "communicated" intent and d5's provenance goal. |
| G6 | No dry run for activation writes | **Composition friction** |
| G7 | Pack-wide removal by a derived pack | **Ruled, not built** (C26): **missing capability**, representation undecided |
| G8 | Directive `enforcement`, `scope`, `explicitAllowances` and `integrityRules` are served but never used in resolution | **Unresolved decision on consumer vs Charter responsibility**. Probably belongs to consumers (INFERENCE). |
| G9 | Doc drift after the 12-05 acceptance: the glossary "Active charter" still says the local `activation.yaml` is the source of truth; journey-09's description still says "opts in"; journey-10 `@WIP` scenarios still encode "local wins". ADR-0084 d7 and ADR-0085 d7 require these to change "in the landing pull request" | **Discoverability-documentation**, pending follow-up |
| G10 | Restoring an earlier pack version is impossible (forward-only), and the service keeps no activation history | **Unresolved decision** (ADR-0085 d5). Restoring needs a client-held copy. |

### 7. Command log (abridged; full scripts in (scratch, not retained))

```text
start.sh: CHARTER_WORKTREE_TOKEN=<file> CHARTER_CONFIGROOT=run/root SERVER_PORT=18745 SERVER_ADDRESS=127.0.0.1 \
          CHARTER_REGISTRATION_ENABLED=true CHARTER_PACKSOURCES_FILESYSTEM_ENABLED=true java -jar …rc.3.jar
reg.sh <tgz> <packId> [?dryRun=true]   # PUT /api/v1/packs/{id} (application/gzip), poll /pack-registrations/{id}
PUT /activations/fl-live   If-None-Match:*  {"schemaVersion":2,"packs":[{"packId":"fl-org"}]}            -> 201
PUT /activations/fl-pinned If-None-Match:*  {"schemaVersion":2,"packs":[{"packId":"fl-org","version":"1.0.0"}]} -> 201
PUT …/presets/fl-baseline {"force":false}; PUT …/selections/tactic/fl-tactic {"cascade":["all"]}       (If-Match)
snap.sh <act> <label>  # GET activation, artifacts?kind=directive|tactic, skipped, graph, artifacts/directive/FL_*
reg v1.1.0 -> replaced; activationsAffected [fl-live, fl-pinned]; floorRemoved FL_C
PUT …/selections/directive/FL_A {"cascade":["all"]} on fl-pinned -> applied FL_B,FL_D; droppedPins 1.0.0; dropped FL_C
reg v1.0.0 again -> refused 409 pack_version_conflict
PUT …/exclusions/directive/FL_B (fl-live) -> 200; reg v1.2.0?dryRun=true -> floorAdded FL_D, locksAdded FL_B, stored stays 1.1.0
reg v1.2.0 -> fl-live denyNotApplied FL_B (locked); exclusion FL_D -> 409 artifact_required; PUT new doc deny FL_B -> 409 artifact_locked
reg v1.2.1 (FL_A text only) -> activationsAffected []; stale getActivation ETag write -> 412; revision write -> 200
DELETE /packs/fl-org?dryRun=true (If-Match:*) -> 200 PackImpact refused 409 pack_has_dependents
reg tensions; PUT /activations/fl-tension -> 201; GET …/tensions -> unreconciled_tension finding
reg fl-proj (project; FL_A layer override; FL_LOCAL overrides fl-org::FL_D); PUT fl-local deny FL_D -> 201, satisfiedBy FL_LOCAL
reg fl-proj 1.1.0 redefining locked FL_B -> 409 governance_policy_violation
kill 2220
```

## 7. Preference elicitation (C6)

Cited elsewhere as "C6".

Operation First Light, assignment C6. **Assessment, not design and not implementation.** No interview
engine was built. Nothing was written into any any other checkout checkout. Core's interview
(`spec-kitty@d7daaf3f29`) is used only as **historical reference (Legacy CLI)**.

### 0. Scope, revisions, tags

| Source | Revision |
|---|---|
| wayfinder | `16bd52e` |
| spec-kitty-charter | `80f820f` |
| spec-kitty-open-packs | `88c38e6` (inventory run over a scratch copy at (scratch, not retained)) |
| spec-kitty (Legacy CLI, reference only) | `d7daaf3f29` |

Scripts: (scratch, not retained) (field coverage), (scratch, not retained) (requires / suggests closures),
both run with `python3 -I` on the scratch copy.

Tags: **[OBS]** observed by me in files or by running a script; **[SRC]** source-supported (a record
says so, not re-verified by running); **[INTENT]** documented intent (proposal, plan, direction);
**[INF]** my inference; **[HYP]** unresolved hypothesis.

**Sibling dependency.** At the time of writing, (scratch, not retained) and (scratch, not retained) held only working
directories (no `C1-composition-matrix.md`, no `C45-adoption-semantics.md`). This report proceeds
from sources. Points that C1 (per-practice composition matrix) and C45 (adoption semantics) should
confirm or overturn are marked **→C1** / **→C45**.

---

### 1. What "the candidate deterministic interview design" is

There is no single design document. The candidate is the union of:

1. **Proposal §2 "Deterministic interview capability"** (`wayfinder docs/context/charter-composition-proposal.md`,
   Architect and the Navigator, 2026-12-03; "Direction endorsed; detailed semantics, schema and allocation remain
   candidates") [INTENT]: "A deterministic capability owns question selection, conditional follow-ups,
   permitted answers, defaults and unanswered states; provenance of answers and inferred facts;
   candidate selection, compatibility checking and recommendation rationale. Agents may assist
   interpretation and recommendations without becoming the source of human preferences. Activation is
   separate from recommendation." Plus §1 self-describing packs (8 candidate dimensions), §4 values
   inform not decide, §5 pack-contributed interview fragments.
2. **`docs/plans/charter-composition/discovery-and-elicitation.md`** [INTENT]: six answer kinds
   (human-expressed, detected fact, inferred, suggested default, org constraint, adoption decision);
   six unanswered states (not asked, open, deferred, declined, not decided yet, asked for
   clarification); "one interview, three presentations" (text, form, conversation; "No LLM is required");
   recommendations without scores.
3. **`candidate-guarantees.md` CG-1..CG-10 and CAS-1..CAS-9** [INTENT], and scenarios S1/S-team
   ("A deterministic tool assembles an interview from the offering, the detected facts … and the
   organization's constraints").
4. **Direction of 2026-12-05 §4** [SRC]: "A more deterministic interview approach is an established
   research direction, not a prerequisite for completing this interview."
5. **Charter ADR-0014 D-4** [SRC] constrains the creed part: "A plain budget form … 100 points … a
   rationale per value, and the provenance of each weight (`operator`,
   `model-suggested-operator-confirmed` or `default`). … No authored question bank." (CQ-2 records the
   tension with pack-contributed fragments.)

No artifact in spec-kitty-charter or spec-kitty-open-packs implements or specifies it. The only
"deterministic" hits there are the Legacy `charter interview --defaults` path in
`packs/foundation/missions/software-dev/steps/charter.prompt.md` ("Path C: Deterministic defaults
bootstrap"), which fills answers from packaged defaults — the opposite of CG-2 [OBS].

---

### 2. Metadata actually present in the offering (open-packs `88c38e6`) [OBS]

729 artifact files across 16 kinds (graph/source/config files excluded). Field coverage per kind
(`inventory.py`):

| Kind | n | Self-description fields (coverage) | Applicability fields | Values / trade-offs |
|---|---|---|---|---|
| anti-pattern | 265 | description 100%, severity 100%, bad/good example 100/50% | — | — |
| tactic | 147 | purpose 100%, steps 100%, failure_modes 68% | — | — |
| procedure | 89 | description 100% | entry_condition / exit_condition 100% (prose) | — |
| directive | 62 | intent 100%, integrity_rules 77%, validation_criteria 95%, explicit_allowances 30% | scope 100% (**prose string**) | enforcement 100% (required 49, lenient-adherence 10, advisory 3) |
| styleguide | 41 | principles 100%, quality_test 70% | scope 100% (categorical: docs 18, code 12, testing 6, architecture 2, operations 2, glossary 1); applies_to_languages 21% | — |
| agent profile | 33 | purpose, specialization 100% | applies_to_languages 21% | — |
| toolguide | 28 | summary 100% | applies_to_languages 39% | — |
| asset | 25 | title only | — | — |
| paradigm | 12 | summary 100%, named principles 100% | — | — |
| mission-type | 6 | description 100% | — | — |
| guard / skill / glossary / step-enh. / lifecycle / routing | 21 | description | skill `triggers` 100% | — |

Across all 729: **`impacts` / values / creed fields 0%**; `applies_to_languages` 27 artifacts (3.7%);
no "applicability by kind of work or domain", "assumptions", "trade-offs" or "configurable
preferences" field anywhere. No interview question bank exists in any pack. Five `*.prompt.md`
step prompts (incl. `charter.prompt.md`) are agent instructions, not question definitions.

Relationships (CRG edges, 1,834 total):

| Relation | Count | With `when` | With `reason` |
|---|---|---|---|
| suggests | 639 | 374 | 172 |
| requires | 506 | 93 | 220 |
| scope (action/mission-type → artifact) | 329 | 4 | 2 |
| rejects | 299 | — | 299 |
| refines | 25 | 4 | 3 |
| tension | 6 | — | 6 |
| reconciles_tension | 6 | — | 3 |
| other (instantiates, specializes_from, enhances, vocabulary) | 24 | — | 6 |

- `reason` on 39% of edges; `when` on 26% of edges (226 distinct targets). **Every `when` is
  natural-language prose** (428 distinct strings, e.g. "when writing or reviewing the tests that
  accompany an implementation"). None is a machine-evaluable condition over facts or answers.
- `scope` edges attach 120 distinct artifacts (16%) to 39 actions / mission types (documentation,
  research, plan, qa, software-dev, cave-dev). This is the only structured "kind of work" signal.
- Tension: 6 edges touching 9 artifacts (DIRECTIVE_024/025, change-scope procedures); top-level
  `tensions:` blocks: 0. Trade-off metadata covers ~1% of the offering.
- Presets (8 files) are id lists with a one-line `description`; they hold no preferences.
- Directive provisions (`integrity_rules`, `validation_criteria`) are unnamed string lists: not
  individually addressable (e.g. DIRECTIVE_044 has 3 rules, all Spec Kitty-workflow-specific).

Charter service / contracts [SRC, grep at `80f820f`]: no creed, value-set or interview operation in
`contracts/charter`; ADR-0014 decision 7 defers creed data to a later additive contract set; ADR-0028
keeps `impacts` as a per-value list on an artifact ("Nothing mints `impacts` … today");
ADR-0077 retired the `impacts` relation. Dry run exists for pack registration/deletion (ADR-0081 D5),
not for activation. Rosetta R8 (historical) found the values layer "concept and decision only".

**Summary [OBS→INF]:** the offering is richly *self-explaining in prose* (purpose/intent ~100%) and
moderately *related* (requires/rejects with reasons), but almost not *self-describing in the
proposal's structured dimensions*: of the eight candidate dimensions, only "Composition"
(requires/suggests/rejects/tension) and a sliver of "Technical considerations" (languages) and
"Applicability" (mission-type scope) have structured carriers.

---

### 3. Creed elicitation vs governance composition

| | Creed elicitation | Governance composition |
|---|---|---|
| Object | Values, beliefs, principles, how trade-offs are weighed | Which practices / artifacts apply, how, and with what scope |
| Charter mechanism | ADR-0014 D-4 budget form over a value set (AMMERSE default); prose in production (D-3) | Activation / deactivation, presets, overrides, refines, cascade (ADR-0059) |
| Representation today | **None** in contracts, service or packs [SRC/OBS] | Activation document; no candidate, no adoption record (CQ-4, CG-4/5) |
| Link to the other side | Would need artifact `impacts` lists: 0 of 729 [OBS] | Paradigm principles are the nearest value-like text (12 paradigms) |
| Determinism | Collection is deterministic (a form); use is judgment ("values inform, never decide", R8 F1) | Eligibility and closure deterministic; fit is interpretation |

**What Wayfinder's actual interview elicited [OBS, interview record]:** 15 questions, all
**practice-level composition questions** ("How contributors handle terms", "Domain modeling
methods", "Changes and merges"), each with 2–4 practice options, several naming a directive as one
option. No value weights were asked. Values surface only implicitly (traceability, intellectual
honesty, authority integrity — the trial answers' `risk_boundaries`: "The most costly failure is
false authority"). **[INF]** For Wayfinder the effective unit of elicitation was the *practice with
a proportionality refinement*, not the value. A creed would explain choices (why proportionate
scrutiny) but could not have selected them, because no artifact carries value impacts. Creed
elicitation and composition should be treated as two capabilities; only composition is supportable
from today's metadata, and the creed→artifact bridge is a missing-content and unresolved-decision
gap (D-3 research-grade arithmetic, CQ-3).

---

### 4. Decision types, with Wayfinder's ratified practices

| Class | Wayfinder example (source) | Why this class | Metadata that carries it today |
|---|---|---|---|
| **Deterministically derivable** | Technology facts: Markdown, Git, docs site (trial answers) | Observable; but must be shown for confirmation — the trial detected `typescript` from `site/` (F-7) | Detection, not pack metadata (CQ-11) |
| | Eligibility by kind of work: documentation / research actions | `scope` edges from `action:documentation/*`, `action:research/*` | 16% of artifacts [OBS] |
| | Obligation closure of a selection: DDD paradigm `requires` 16 artifacts incl. `tactic:aggregate-boundary-design`, `styleguide:aggregate-design-rules` | Graph walk; reproducible | `requires` (506 edges) [OBS] |
| | Conflict between a human exclusion and a `requires` edge: A9 excludes tactical DDD while the paradigm requires tactical artifacts | Set intersection of declined ids and closure | Detectable; the paradigm text still states the opposite (first reading P3) |
| | Org constraints applied | Required floor / locked items | None apply to Wayfinder (scenario S1) |
| **Requires interpretation** | A8 "proportionate" term handling ↔ DIRECTIVE_032 ("state interpretations and wait for confirmation") | Mapping intent to an artifact whose rule partly contradicts it; needs a refinement or local artifact | Directive `intent` prose; no provision ids |
| | A9 "strategic DDD as shared vocabulary only, classifications are proposals" ↔ DDD paradigm + 2 tactics | Partial adoption of a paradigm whose principles are not selectable one by one | Named principles (ADR-0067) but no per-principle selection |
| | A11 "one authoritative home, no tool mandate" ↔ DIRECTIVE_044 | All three 044 integrity rules are Spec Kitty-workflow rules (kitty-specs templates, CLI gap reports) [OBS]; fit requires reading content | Prose |
| | Answer 5 → review: evidence discipline "according to the nature and significance of a claim" | Scope is a judgment criterion, not a page kind; no carrier (P6) | None |
| | A13 "no execution harness" ↔ declining DIRECTIVE_053 | Decline for *reason* "covered locally / not applicable" vs "not considered" (P4/P5, CQ-15) | Absence only |
| | Recommending dialectic research / premortem / adversarial squad as *available, not required* (A7) | Adopting tactics as optional methods — "available" vs "required" is a mode the activation does not carry | `enforcement` exists only on directives |
| **Requires explicit human judgment** | Who ratifies: the Architect, by the ADR-0001 act | Authority allocation; no metadata can derive it (trial A-1, A-2: agent substituted "operator" → "Architect" without asking) | None (CQ-7) |
| | Who may instruct merges (A12, A15): "no appointments by assumption" | Allocation deliberately left open by the Architect | None |
| | Agent signing optional; attribution not authorization (A14) | Trade-off between provenance and credential exposure | None |
| | "Significance of evidential claims … left to proportionate judgement" (ratification choice 2) | Explicitly reserved to judgment | — |
| | Adoption of a composed Charter; transition of the ops page to Charter | Ratification; "Individual interview answers are inputs, not whole-Charter adoption" (direction §1) | No adoption record in Charter (CG-4/5) |

**Observation on refinement density [OBS]:** of 15 answers, 5 carry an explicit qualifier in the
answer itself ("with a limited extension from C", "with refinement", "with an expectation of…"), and
11 carry an attached free-text "Direction given with answer N". Two answers (5 and 14) were changed
again at the whole-document review. **[INF]** A closed-option deterministic form would have captured
the *option* in every case and the *decision* in roughly a third of them. The design must treat
"option + human-authored refinement" as a first-class answer kind, and the refinement's mapping to
artifacts falls in the interpretation class.

---

### 5. Assessment against the six capabilities

Verdict scale: **Supported** / **Partly** / **Not supported** by *existing* offering metadata,
values, paradigms, relationships and applicability conditions.

#### (a) Meaningful preference elicitation — **Partly**

- Supports *presenting and explaining options*: purpose/intent/summary prose ~100%, paradigm principles,
  procedure entry conditions [OBS]. Trial F-2 ("No command shows what an artifact is for") is a
  discoverability gap over metadata that exists.
- Does not support *selecting questions*: no question definitions, no structured applicability beyond
  languages (3.7%) and mission-type scope (16%); `when` conditions are prose, so conditional
  follow-ups cannot be evaluated deterministically [OBS].
- Creed elicitation is collectable (D-4 form) but has nothing to act on [SRC/OBS].
- The existing elicitation doctrine works against CG-1: `domain-aware-decision-interview` says "If the
  answer can be discovered from repository evidence, inspect that evidence instead of asking the human"
  and "Each question should include a recommended answer" [OBS]; `charter.prompt.md` says "Inspect the
  repo quickly to form an initial governance hypothesis" and "The LLM is responsible for structuring and
  normalizing the user's answers" [OBS]. **[INF]** Both are sound for facts and harmful for preferences;
  they do not distinguish the two, which is exactly the P-1/P-2 failure.

#### (b) Explainable recommendations (answer → artifact via metadata) — **Not supported** for the answer→artifact hop; **Partly** for artifact→artifact

- No answer, question or value id is linked to any artifact; there is no "serves answer X" relation.
  Every answer→artifact trace today would be an interpretation, which CG-7/CG-8 say must be labeled as
  judgment [OBS/INTENT].
- Artifact→artifact explanation is reasonable: 39% of edges carry `reason`, all 299 `rejects` do; the 6
  tension edges carry prose reasons [OBS].
- The Legacy CLI's only answer→artifact link is a regex alias (`_LYNN_COLE_CONCERN_PATTERNS` mapping
  "code bloat" phrases to DIRECTIVE_039 / deep-module-design) [OBS, Legacy reference] — illustrative of
  why an unlabeled heuristic is not explanation.

#### (c) Selective adoption — **Partly** (→C1, →C45)

- Artifact level: supported (activate/deactivate, local override with provenance, `refines` followed by
  the service in cascade and action context) [SRC: first-reading qualification, ADR-0059].
- Provision level: not supported — integrity rules are unnamed strings; the only route is a whole
  override (P8) [OBS].
- Paradigm principle level: named (ADR-0067) but not selectable (P3) [SRC].
- Scope-limited adoption ("research pages only", later "claims of significance"): no carrier (P6) [SRC].
- Decline reasons: no carrier; P4 vs P5 indistinguishable (CQ-15) [SRC].

#### (d) Identification of unresolved choices — **Not supported today; deterministically achievable if represented**

- The design's six unanswered states are well specified [INTENT]. Nothing represents them: the Legacy
  `answers.yaml` schema is 11 fixed free-text fields filled from packaged defaults (`default_interview`),
  and the trial's file was entirely agent-authored with a header comment as the only provenance [OBS].
- Once represented, "open" is a pure function of the record (CG-2) — deterministic.
- 226 `when`-conditioned targets cannot be resolved by rule; a deterministic engine must surface them as
  open/interpretation rather than decide them [INF].

#### (e) Review of proposed obligations, incl. transitive — **Partly**

- `requires` closures are small and reviewable: DDD 16 (3 `when`-conditioned), DIRECTIVE_047 2,
  044 1, 045 2, 053 2 [OBS, `closure.py`, pack-prefix-normalized].
- `requires`+`suggests` closures explode: DDD 161, DIRECTIVE_044 159, 045 152 [OBS]. **[INF]**
  "Suggested" cannot be the review boundary; the candidate must show the requires closure as
  obligations and suggestions as a separate, collapsible layer.
- "Required" is overloaded: 49 of 62 directives say `enforcement: required` (79%), independent of whether
  a project chose them; plus required floor and `requires` edges (first reading, distinction table) [OBS/SRC].
- 93 `requires` edges are conditional in prose → a transitive obligation may hold or not depending on a
  condition only a reader can judge [OBS/INF].
- The service computes cascades with `skippedShared` reporting (ADR-0059) [SRC, not run], but there is no
  candidate/what-if activation to review before it is in force (CG-3, CQ-4; trial F-10) [SRC].

#### (f) Explicit human ratification — **Not supported in Charter; achieved outside it**

- Activation "records what was chosen, never who chose it" (Rosetta R9, cited in CG-5) [SRC]; no adoption
  record, no binding of adoption to a candidate revision (CG-4) [SRC]. Where adoption is recorded and
  which copy is authoritative is unsettled (activation-authority-records §5; CQ-9) [SRC].
- Wayfinder ratified its practices by the ADR-0001 act on a Markdown page at revision `9408114`, with a
  source record [OBS]. **[INF]** This is the reference implementation of (f) today, and it works because
  it is outside the tooling: the human reviews a coherent whole, not answers.

---

### 6. Trial failure modes: prevented or not

| Failure (trial / direction §4) | Would the candidate design prevent it? | Mechanism / limit |
|---|---|---|
| P-1 / "synthetic answers": agent synthesized every answer while the human was away | **Partly.** CG-1 provenance + "the interview stays pending" removes the *legitimacy* of synthesis. | A deterministic store cannot authenticate the human; an agent can still type into a text questionnaire. Needs an authenticated act or a human-only surface [INF]. Shipped prompt + interview procedure currently instruct the opposite [OBS]. |
| P-2: "open choices with recommended answers" steer | **Partly.** Recommendation labeled as judgment, kept separate from the answer; scenario "lists options and trade-offs without recommending one". | Anchoring is behavioral; in the real interview Q5 was recorded as "the agent's recommendation" and then revised at review [OBS]. Design should allow "no recommendation" mode by default [HYP]. |
| P-3: first question asked after composition, activation, commit, PR | **Yes, if** a candidate state exists (CG-3) and activation requires adoption (CG-5). | Candidate state does not exist (CQ-4) [SRC]. |
| F-10: composing = activating; later work ran under unadopted selection | **Yes, if** CG-3/CG-5 are implemented. | Same dependency. |
| "Skipped questions" | **Yes.** Unanswered states make a skip visible; `not asked` is distinct from `declined`. | Only if the question set is complete for the concern; offering-shaped question sets omit concerns the offering does not cover (below). |
| "Assumed technical choices" (F-7 typescript, F-15 software defaults, `mission: documentation`, `available_tools: spec-kitty`) | **Mostly.** Detected facts shown for confirmation; defaults marked and never silently applied (CG-1, CAS-1). | Detection can still be wrong; prevention is confirmation, not accuracy. |
| "Implementation anchoring" (agent excluded DIRECTIVE_032 on a software-delivery assumption; interview read through the CLI's shape) | **Partly.** "Ask intentions, not artifacts" helps. | A deterministic interview *assembled from the offering* is itself anchored to the offering: it cannot ask about practices no pack covers (A6 "existing local mechanism", A13 "no harness"). Needs offering-independent answers: "covered locally", "not in offering", free-text refinement [INF]. |
| A-1/A-2 authority substitution (who approves never asked) | **No.** | Authority allocation is human judgment; the engine can require that a question be asked, not that the answer is legitimate (CQ-7). |
| F-2 cannot see what an artifact is for | **Yes** (discoverability). | Prose exists for ~100%; a renderer suffices. |
| F-16 inherited references to rejected artifacts | **Yes** (closure review shows them). | — |
| Agent's inconsistent criteria (kept 045 on criteria used to reject 046) | **Partly.** Recorded reasons per decision make inconsistency reviewable. | Requires a reason carrier (CQ-15). |
| O-1 / F-12 / O-2 side effects (home-folder installs, `kitty-ops/` writes) | **Not by interview design.** | Orthogonal; CG-10 states it as a guarantee of discovery/composition, needs its own enforcement. |

---

### 7. Gaps, classified

| # | Gap | Class | Tag |
|---|---|---|---|
| G1 | Artifact purpose/intent prose exists for ~100% but is not surfaced to choosers (trial F-2) | Discoverability / documentation | [OBS] |
| G2 | Override, `refines` and deny already give artifact-level local adaptation; "partial adoption = fork" was a misreading | Existing capability misunderstood | [SRC] (→C1) |
| G3 | No question definitions, no stable question/answer ids, no answer kinds or unanswered states anywhere in Charter or packs | Unresolved product/architectural decision (CQ-2 vs ADR-0014 D-4 "no question bank") + missing content | [OBS/SRC] |
| G4 | `when` conditions on 475 edges are prose; not evaluable over facts/answers | Representational limitation | [OBS] |
| G5 | No answer→artifact relation; recommendations cannot be traced by metadata | Representational limitation | [OBS] |
| G6 | Values/`impacts`: 0 of 729 artifacts; creed has no contract; arithmetic research-grade | Missing content + unresolved decision (ADR-0014 D-3, CQ-3) | [OBS/SRC] |
| G7 | Applicability beyond languages and mission-type scope absent (domain, kind of page, team shape, assumptions, trade-offs, preferences) | Missing content (schema) | [OBS] |
| G8 | Provisions inside directives unaddressable; paradigm principles not selectable | Representational limitation (or offering granularity — splitting bundled directives may close most, [HYP] from first reading) | [OBS] (→C1) |
| G9 | No decline/selection reason; no scope-limited adoption carrier | Representational limitation (CQ-15, P6) | [SRC] |
| G10 | No candidate (proposed, not in force) state; activation is the only write | Unresolved product/architectural decision (CQ-4) | [SRC] (→C45) |
| G11 | No adoption record bound to a candidate revision; authority location contested | Unresolved product/architectural decision (CG-4/5, CQ-9, activation-authority §5) | [SRC] (→C45) |
| G12 | `enforcement: required` on 79% of directives conflates authored strength with a project's obligation | Representational limitation / composition friction | [OBS] |
| G13 | Suggests-closure ~150–160 nodes for single artifacts; review boundary unclear | Composition friction | [OBS] |
| G14 | Shipped charter step prompt and `domain-aware-decision-interview` instruct evidence-first answering, recommended answers and LLM normalization, without separating facts from preferences | Missing/unsuitable content (pack doctrine) — note it lives in built-in/foundation, so it ships to consumers | [OBS] |
| G15 | Legacy `answers.yaml`: fixed software-oriented fields (`performance_targets`, `deployment_constraints`), defaults pre-filled, no provenance | Legacy implementation limitation (reference only; not a consumer path) | [OBS] |
| G16 | Practice-level refinements dominate real answers; no "option + human refinement" answer kind in the design's kinds table | Unresolved product decision (design gap) | [OBS/INF] |

---

### 8. Conclusions

1. **[INF]** The deterministic part of the candidate design is sound and narrow: question *state*,
   answer *provenance*, detected-fact *confirmation*, eligibility by mission type, `requires`
   closure, exclusion-vs-requires conflicts, and refusal to activate without adoption. Each is
   deterministic once represented; none is represented today.
2. **[INF]** Existing metadata supports **explaining** options well and **selecting questions or
   recommending** poorly. Recommendation from answers to artifacts is interpretation in every
   Wayfinder case examined, and must be labeled as such (CG-7/8). This is not a defect of the
   design — it is what the design already says — but it bounds how much "deterministic" can claim.
3. **[INF]** Creed elicitation is separable and, for composition, currently inert: no artifact
   carries value impacts. For Wayfinder, values would have explained, not selected.
4. **[OBS]** The real Wayfinder interview succeeded through practice-level options plus
   human-authored refinements and a whole-document review that changed two answers. A deterministic
   interview that does not carry refinements and whole-review would have under-captured it.
5. **[INF]** The design prevents the *structural* trial failures (composing = activating, silent
   skips, silent defaults, unlabeled synthesis) only once candidate and adoption states exist
   (G10, G11, →C45). It cannot prevent authority substitution, behavioral anchoring, or offering-
   shaped blind spots; those need human-only answer surfaces, a no-recommendation mode and
   offering-independent answer options.
6. **[OBS]** Shipped built-in doctrine (G14) currently encodes the elicitation habits that produced
   P-1/P-2; any assistance capability would have to supersede it, not sit beside it.

### 9. Unresolved hypotheses

- [HYP] Splitting bundled directives (044, 045, 032) into practice + mechanism artifacts would turn
  most interpretation cases in §4 into artifact-level selection (→C1).
- [HYP] Structured `when` (over a small fact/answer vocabulary) could be added to the ~93 conditional
  `requires` edges without touching the 374 conditional `suggests`, which may stay prose.
- [HYP] A default "no recommendation" presentation measurably reduces anchoring relative to
  "recommended answer" (CQ-13 asks how this would be known; untested).
- [HYP] Glossary term ids (`term:<context>/<term>`) are adequate as question ids (CQ-12); not tested.

### 10. Not verified

- The Charter service was not run; cascade, `skippedShared` and `refines` behavior are from records.
- Closure counts are over raw pack edges (pack prefixes normalized), not the service's resolved graph;
  cross-pack id collisions were not checked.
- C1 and C45 findings were not available; alignment is pending.
