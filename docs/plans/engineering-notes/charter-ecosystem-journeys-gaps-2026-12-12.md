---
okf_version: "0.2"
title: "The Charter ecosystem: design, domain model, and gaps against the CLI's charter, 2026-12-12"
description: The intended Charter ecosystem and domain model, the as-is CLI charter journeys, how Charter and a consumer would carry each, and the service's present weaknesses.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0020-offering-and-activations
  - adr/0021-contract-first-seam-generated-client-and-routing-proxy
  - adr/0042-pack-level-files-sanitized-shapes-and-the-derived-manifest
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
  - guides/generate-a-client
  - architecture/service-lifecycle
  - context/user-journeys
audience:
  - profile: governance-lead
    guidance_text: Read the summary, then Part 3 for which CLI journeys Charter preserves, preserves differently, leaves as a gap or retires, and Part 5 for the open decisions.
  - profile: core-maintainer
    guidance_text: Read Part 2 for the as-is journeys with their source files, and Part 3 for what a later integration would ask of the consumer.
  - profile: charter-service-contributor
    guidance_text: Read Part 1 for the intended domain model, and Parts 3 and 4 for the gaps and weaknesses to close before integration.
---

<!-- cspell:ignore Organisations authorised customised Generalised judgements organisation organisational realisation realisations artefacts representability Organisational -->

# The Charter ecosystem: design, domain model, and gaps against the CLI's charter

**Status: a dated engineering note, not a decision.** The Architect asked for it through the dispatcher on
2026-12-12, as part of Operation Enlightened Kitty, strand E7 (Core integration preparation). It does five things:

- describes the intended Charter ecosystem and domain model;
- inventories the use cases and journeys of the charter system inside the spec-kitty CLI ("as-is");
- classifies how Charter and its consumer would carry each journey;
- lists the weaknesses of the present Charter service;
- names the open decisions.

The Architect's aim, as relayed: **not** conceptual or functional equivalence with the CLI, but **every main use
case and user journey preserved**.

It authorizes nothing. It changes no code, and it changes nothing in Core or on a Legacy branch.

**Revised the same day for the Architect's rulings on the afternoon decision sheet** (Wayfinder
`dispatch/2026-12-12-architect-rulings-afternoon-decision-sheet.md`, `a5a8a42`), quoted where used:

- E7-D4 (listed as E-D4 on the sheet), N1 and N2 are ruled; N3 is deferred until this document is available.
- The general direction adds journey J13: establish ways of working with Charter, document them with Doc Kitty, and
  distribute them without Spec Kitty.
- J8 and J10 are reclassified.

**Revised again the same day for the Architect's response to this note** (Wayfinder
`dispatch/2026-12-12-architect-rulings-afternoon-sheet-and-e7-journeys.md`, `1cec262`). The response says: "The document is a useful
engineering baseline." It asks, among other things, for:

- every journey assessed on three axes: representable, operational, useful (Part 3.1);
- the per-journey direction of its §7 applied (Part 3.2);
- N1 to N3 in their refined wording, as rulings (Part 5);
- the limitation register reassessed against intended capability, separating domain decisions from engineering
  defects (Part 4.1).

Its other asks fall outside this note: recover the earlier incremental interview design (§4), supply the B2 and B3
material (§3), investigate L22 (§2), and report against outcomes (§9).

## Summary

1. **The intended ecosystem** [approved direction] (Part 1):
   - Packs are independently published books of knowledge. Charter is the library: a deterministic, independently
     deployable service that offers, composes, records what is established, and resolves what applies.
   - Consumers (people, agents, the CLI, other systems) choose, adopt and consult. Actors judge and act.
   - The CLI is a prominent consumer, not the owner of the domain.
   - Rulings D1 to D10 separate:
     - adoption from operational applicability;
     - applicable, inapplicable and undetermined obligations;
     - established facts from facts stated in a request.

     They add pack-declared facets, actor-interpretable considerations and three-state allowances.
2. **The as-is CLI charter carries eleven main journeys** [observed in Core `5db8b1c`] (Part 2):
   - the interview;
   - activate and deactivate with cascade;
   - presets;
   - the organization floor;
   - context per action;
   - doctor;
   - pack sync and vendor;
   - synthesis;
   - skills projection;
   - per-branch, reviewable governance;
   - offline operation.

   Several smaller commands sit beside them.
3. **How Charter and its consumer would carry them** (Part 3, refined for the Architect's response of 2026-12-12).
   Each journey is assessed on three axes, because "the existence of a contract operation does not establish that a
   user journey is adequately supported" [approved direction].
   - **Representable:** only 2 of the 12 fully (J6, J11); J10 not at all.
   - **Operational:** broad at the operation level. 77 of the 79 operations are `ready` in the switch gate. At the
     journey level it is thinner: 17 of the 46 journey scenarios are `@WIP`. Only J2, J3, J4 and J9 rate Yes. J8 and J10
     have no tool or operation.
   - **Useful:** **none is yet shown useful in practice.**
     - J5, guidance retrieval, is not useful at about 71 calls per context.
     - J8 and J10 are not useful, having no capability.
     - The rest are partly useful, or unknown until a consumer walks them.
   - **Compared with the CLI's form** (3.3), none is preserved unchanged, and that is by design: the Architect wants
     journeys preserved, not interface equivalence.
   - **J13**, establish, document and distribute without Spec Kitty, is now a stated governing purpose (§9). It is
     representable and operational only in part, and its utility is unknown. Its gaps:
     - synthesis and learning (N2);
     - reviewable changes (N1);
     - an effective-set export for Doc Kitty (doc-kitty #486);
     - scoped authentication;
     - the CLI-shaped residues in the contract and the pack schemas;
     - prompts that name the spec-kitty CLI.
4. **The service's weaknesses** (Part 4).
   - Defects:
     - colliding artifact ids register, and then the offering read, the `references` reads and a no-packs
       activation answer 500 (#704);
     - a human-pin guarantee can be bypassed (#713, P1; #717).
   - Unscoped authentication tied to a worktree (#127).
   - Missing operations: no list of activations, and no batch or embedded read (about 71 calls for one context).
   - Fail-wide failures: one unreadable file refuses the whole offering.
   - Release blockers: no service release since rc.3, and the contract is a candidate.

   I-1 (applicable environments) is 2 of 5 work packages built, with no change to the service contract yet.

   Part 4.1 mirrors E8's authoritative reassessment of the limitation register (`limitations-reassessed-2026-12-12.md`,
   `eb95e36`):
   - **New domain referrals:** R1 (relation semantics: L4, possibly L22), R2 (whole-offering fail-closed: L5) and R3
     (the removal-entry shape: L9).
   - **Already referred:** C-1 (L6, #704) and C-3 (L10).
   - **Engineering:** L1 to L3 (an investigation, since the intents are accepted in ADR-0085 and ADR-0033), L7
     (#722), L13 (#723) and L12 (in progress).
   - **Acceptable for now:** L11, L14, L16, L17 and L20.
   - **Operator acts:** L15 and L19.
   - **Converging:** L21.
   - **With E2:** L22.
5. **Open decisions** (Part 5):
   - N1 to N3 are ruled in refined form: proposals, established governance and history; synthesis broadened to
     organizational learning; revision availability, adoption, use and history.
   - B1 and B3 are directed; B2 asks for material.
   - E7-D4 is ruled.
   - Open: the investigations §7 asks for (presets, requirement kinds, publisher vs adopter authority), and O2 and
     release authorization.

**Evidence labels.**

| Label | Meaning |
| --- | --- |
| **[verified]** | This session or its subagents read it in code or the contract on the named revision, or ran it |
| **[reported]** | Stated by an issue, a note or another session; not re-checked here |
| **[approved direction]** | An Architect ruling, quoted or cited to its record |
| **[interpretation]** | This note's reading or classification |

**Revisions.**

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `a14e7e53` |
| Core (spec-kitty), read only | `main` at `5db8b1c86a08` |
| Wayfinder, dispatch | `claude/confident-sagan-5q30br` at `2ae3c03` (the rulings D1 to D10, and the K4 transfers) |
| Wayfinder, E5 | `claude/wayfinder-charter-domain-evolution` at `73a2604` (`charter-realisations.md`, `domain/guidance-collaborations.md`) |
| I-1 | spec on `claude/e1-applicable-environments` at `f8fbf78a`; mission on `kitty/mission-i1-applicable-environments-01M9N4TN` at `afe63434` |
| Release readiness (E8) | `claude/e8-release-readiness` at `584e7f62` |
| E7 integration preparation | `claude/e7-client-integration` at `5dd88c89`: [core-client-integration-2026-12-12.md](https://github.com/spec-kitty/spec-kitty-charter/blob/claude/e7-client-integration/docs/plans/engineering-notes/core-client-integration-2026-12-12.md) |

**How the Core journeys were established.**

- A subagent of this session read Core at `5db8b1c` and cited every claim to a file and line.
- This session re-checked a sample of those citations, and each held:
  - the fail-closed `default` preset at init (`init.py:1724-1734`);
  - context depth (`context_state.py:89-110`);
  - the single owner of every remote read (`kernel/git/remote.py:1-13`);
  - the `"required"` reason (`activation_engine.py:170`);
  - the organization policy model (`org_charter.py:136`).
- The built-in pack content (presets, step prompts, the `/spec-kitty.charter` command template) is fetched at build
  time, not checked in. It was not read.

---

## Part 1. The intended ecosystem and domain model

### 1.1 Purpose: a library of knowledge, not a workflow engine

[approved direction] The K4 debrief of 2026-12-12, §2 and §4 ("Capability before integration"), records the purpose:

- "Organisations need to capture and distribute useful intellectual material, establish which material they adopt,
  and make relevant guidance and expectations available to actors undertaking work."
- "Charter is an independently deployable, deterministic service, not an AI decision-maker or workflow engine. Packs
  are heterogeneous intellectual offerings, not executable infrastructure by default."
- "Spec Kitty CLI is presently the principal distribution point and a significant prospective consumer. Its continued
  existence is not an architectural invariant."

The Architect's library example (debrief §3): "Packs are the books … Charter is the library offering those books. A
client chooses which books to rent and decides to live according to their teachings: this is the essence of
establishing and activating a Charter … The librarian does not decide how the patron lives, and borrowing a book does
not make every sentence a binding obligation."

```mermaid
flowchart TB
  subgraph AUTH["Authors and publishers"]
    OP["Open Packs<br/>foundation, architecture, writing, ..."]
    ORG["An organization's own packs"]
    PRJ["A project's own pack"]
  end
  subgraph CH["Charter: the library (deterministic, independently deployed)"]
    REG["Registration and the offering"]
    GR["Composed relationship graph<br/>publisher and adopter relationships"]
    EST["Record of what is established<br/>activations: selections, exclusions, presets,<br/>floor and locks, established facts"]
    RES["Deterministic resolution<br/>what is in force, and what pertains<br/>to this activity in this environment"]
    REN["Rendering for a performer<br/>step prompt, profile, model recommendation"]
    PD["pack-doctor<br/>the same checks, without a service"]
  end
  subgraph CON["Consumers"]
    CLI["spec-kitty CLI"]
    AG["Agents"]
    HUM["People"]
    SYS["Other systems"]
  end
  OP --> REG
  ORG --> REG
  PRJ --> REG
  OP -. "checked by" .-> PD
  REG --> GR --> RES
  EST --> RES
  RES --> REN
  RES --> CLI
  REN --> CLI
  RES --> SYS
  CLI --> AG
  CLI --> HUM
  DEC["Whoever may establish<br/>(authority)"] -- "decision" --> EST
  AG -- "judgement and action" --> W["The work"]
  HUM -- "judgement and action" --> W
```

*Logical responsibilities, not a deployment topology (debrief §4). Charter never reads a consumer's files (ADR-0020
D2), and the deployer decides how it runs (2026-12-12 ruling; [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/), Accepted in [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730)).*

### 1.2 Responsibilities and who carries them

[interpretation] E5's reference (`charter-realisations.md`, "Responsibilities") names eight logical responsibilities,
plus delivery to the performer. The intended carrier is drawn from the rulings and K4's transfers.

| Responsibility | What it is | Intended carrier |
| --- | --- | --- |
| R1 Authoring and maintaining | Writing practices, rules, recipes and vocabulary, with their reasons | Pack authors: Open Packs, organizations, projects |
| R2 Representing and offering | The pack form and its registration, so material is on offer | Charter's pack contract and registration; `pack-doctor` |
| R3 Discovering and assessing | Reading what is on offer and judging it | Readers and consumers, through the offering reads and the files |
| R4 Selecting and composing | Choosing packs and connecting their graphs, adopter relationships included | The adopter, through Charter's relationship and preset operations |
| R5 Establishing | Recording what is in force, with its force and the decision behind it | Charter's activation registry, which is authoritative (ADR-0084), on a decision by whoever may establish |
| R6 Resolving | Deterministically answering what is in force and what pertains to an activity | Charter's resolution |
| R7 Keeping history intelligible | What a reference named, and when | Charter's revision and fingerprints. Gaps: L3, ADR-0085 |
| R8 Using what applies | Acting on the answer | Consumers and actors |
| Delivering guidance to the performer | Putting the answer in the performer's hands, in their channel | Split. Charter composes what it can compose deterministically: prompts, profiles. The consumer owns the channel, the timing and the record of the work |

### 1.3 Domain concepts

[approved direction] unless marked. Sources: the K4 transfer "Charter: knowledge, composition and delegated
judgement" §4 to §8, and the rulings D1 to D10.

| Concept | Meaning in the intended model |
| --- | --- |
| **Pack** | An independently authored and published collection of knowledge (a "book"), holding artifacts, relationships and presets |
| **Offering** | What has been published to the library and can be chosen from |
| **Artifact kinds** | Directive, paradigm (a collection of principles, directives and supporting material), procedure, tactic, styleguide, toolguide, example, template, anti-pattern, agent profile, skill, glossary, mission type. Principle is approved as a domain concept; whether it is a distinct artifact type is open |
| **Relationship** | A publisher-authored or adopter-authored connection between artifacts. Composing independently published packs through adopter relationships is "a first-class composition use case". Graph connectivity is never a source of authority |
| **Composition, adoption, activation, consultation** | Distinct acts: connecting material; establishing expectations; recording what is in force; asking what pertains. As a **candidate** synthesis, not a ruling (K4 transfer §10): "intellectual knowledge should be composable independently of adoption, and adoptable independently of operational application" |
| **Activation** | The established Charter of a group: an identified, versioned record of selections, exclusions and presets, held by the service (ADR-0084) |
| **Normative character** | Five concerns kept apart: authorial recommendation; adopter-established force; operational applicability; actor discretion; verification and enforcement. An outcome obligation and a procedural obligation can be equally binding |
| **Environment, facts and facets** | The circumstances of the work. Established facts come with the activation; request facts are stated by the asker. Facets are pack-declared dimensions with a domain-independent grammar (D5) |
| **Applicability** | Whether an obligation pertains under stated conditions: applicable, inapplicable or undetermined. Inapplicability is not an exemption, and undetermined is neither dropped nor treated as applicable (D1, D3) |
| **Considerations** | Optional, actor-interpretable material: forces, benefits, disadvantages, rationale, qualifications, alternatives. Charter serves it without interpreting it (D7) |
| **Allowances** | Three states: unspecified, explicitly none declared, specified. Authorship is not governance authority (D10) |
| **Values and Creeds** | Prospective, not delivered |
| **Suitability, permissibility, competence** | Actor judgments. Charter resolves explicit conditions only and never infers a license to act |

**The rulings D1 to D10** [approved direction] (Wayfinder dispatch, `2ae3c03`):

| Ruling | Text, abridged | State |
| --- | --- | --- |
| D1 Conditional obligations | Distinguish applicable, inapplicable, undetermined, authorized exception, unauthorized circumvention. "Inapplicability is not an exemption" | Approved; I-1 implements |
| D2 Environmental information | Combine established and operational information. Distinguish refinement, contradiction and unauthorized alteration. No universal "tighten only" rule | Approved; the protection mechanism is open |
| D3 Undetermined applicability | Preserve uncertainty explicitly. "Charter remains deterministic. Actor judgement remains external" | Approved; I-1 |
| D4 Adoption vs applicability | An adopted artifact need not pertain to every activity. "Changing activities need not change the activation" | Approved; I-1 |
| D5 Facet ownership | Pack-declared facets, a domain-independent grammar, no domain-specific code per new domain | Approved; I-1 WP01 built |
| D6 Generalised applicability | Language applicability becomes one case of it; migration evidence first | Direction; staged (L21, #712) |
| D7 Intellectual considerations | Optional, across kinds, never interpreted | Approved; I-1 WP02 built (schemas) |
| D8 Force indicators | Deferred: no automatic derivation or suitability judgement | Deferred |
| D9 Conditional steps and forms | Deferred | Deferred |
| D10 Allowances and exceptions | Three states; absence of allowances does not deny authority | Approved; I-1 WP02 built |

### 1.4 Collaborations and guarantees

[interpretation] E5's candidate semantic collaborations (`guidance-collaborations.md`, K-1 to K-7):

- reading what is on offer (K-1);
- establishing (K-2);
- asking what applies (K-3);
- competing expectations (K-4);
- change while work is under way (K-5);
- reading an old decision (K-6);
- a coordinator and a performer using what applies (K-7).

```mermaid
sequenceDiagram
  autonumber
  participant A as Actor (person or agent)
  participant C as Consumer (CLI or other)
  participant R as Charter resolution
  participant E as Record of what is established
  A->>C: start an activity (mission type, action, circumstances)
  C->>R: what applies? activation id + activity + stated facts
  R->>E: what is in force, with established facts
  E-->>R: activation at revision r
  R-->>C: items in force, each with source, force, applicability (applicable, inapplicable, undetermined) and considerations, plus the skipped report and the revision
  alt could not answer
    R-->>C: a refusal or failure, never "nothing applies"
  end
  C->>A: guidance in the consumer's channel, with activation id and revision kept on the work
  A->>A: judge suitability, decide within authority, act
```

**Guarantees** (E5, "Guarantees, gathered"):

| Guarantee | Statement | Status |
| --- | --- | --- |
| G-K2 | Selecting puts nothing in force | Decided |
| G-K3 | What is in force has one authority, an attributable decider and a stated basis | Candidate |
| G-K5 | Suitability never removes a binding item or adds force. Applicability is applicable, inapplicable or undetermined; inapplicability is not exemption | Decided |
| G-K11 | A consumer's copy never competes | Decided |
| G-K12 | Nothing carried by a machine reads the environment, ranks approaches by merit, or decides | Decided |
| G-K4, G-K6 to G-K10, G-K13 | Items explain themselves; pointers are not selections; conflicts reach a judge; nothing is silently switched or held; changes are attributable; references resolve honestly; stated facts are used either way | Candidate, or decided in part |

### 1.5 The integration direction

[approved direction] Recorded by K4 in Wayfinder `dispatch/2026-12-12-k4-wayfinder-capability-before-integration.md`
§5, after the Architect's clarification at 14:22 CET. When Charter is independently useful and qualified:

- establish the integration contract and the compatibility commitment;
- then commission K5 for "a coherent integration undertaking (which may be executed in increments)".

That undertaking will:

- "transfer governance responsibilities out of Core";
- "adapt the consumer";
- "remove redundant legacy mechanisms";
- "preserve required guarantees".

"Do not permanently run duplicate governance authorities." The E7 integration preparation (section 11 there) gives
the responsibility inventory R1 to R11 this note builds on.

---

## Part 2. The as-is CLI charter: use cases and journeys

All paths are under Core at `5db8b1c`. The citations are [verified] by the census subagent, and sampled by this
session.

### J1. Init and the interview

- **Init** seeds `mission_type_activations` from the built-in `default` preset, and fails closed if that preset is
  missing (`src/specify_cli/cli/commands/init.py:1724-1734`; `provisioning/default_charter.py:43-65`). Init does not
  run the interview (`init.py:1661`).
- **`spec-kitty charter interview`** (`cli/commands/charter/interview.py:279-514`) takes
  `--profile minimal|comprehensive`, `--defaults`, `--narrow-activation` and selection flags. In order, it:
  1. pre-fills from `org-charter.yaml` `interview_defaults` (`interview.py:348-367`; `activation/org_charter.py:180, 903`);
  2. detects and settles languages (`interview.py:369-371`, a 20% rule documented in `docs/api/charter-commands.md:108-153`);
  3. writes `.kittify/charter/interview/answers.yaml` and `languages:` in `.kittify/config.yaml` (`interview.py:482-499`);
  4. promotes the selections into the activation target (`interview.py:163-259, 505-514`).
- **Guarantees:**
  - an absent key is never filled (#6685, `interview.py:110-134`);
  - `--narrow-activation` replaces a key with the selection plus organization-required ids (`interview.py:56-63`);
  - deny entries are kept (`interview.py:86-106`).
- **Not offered:** the interview offers no presets.

### J2. Activate and deactivate, with cascade

- **Commands:**
  - `charter activate KIND ID [--cascade all|kinds [--include-deactivated]] [--only] [--compile] [--resynthesize]`
    (`activate.py:1557-1610`);
  - `charter deactivate KIND ID [--cascade]` (`deactivate.py:438-460`).
- **Steps:**
  1. A fail-closed preflight refuses a linked worktree and an invalid pack configuration (`activate.py:1400-1446`).
  2. The write happens under a synthesis lock (`activate.py:150, 1489-1491`).
  3. `ActiveCharterManager.activate` makes the direct write, with the strict organization chain (`activate.py:1462-1477`).
  4. The cascade runs, if asked for (`activate.py:1504-1513`).
  5. The catalog is recompiled (`activate.py:1618-1625`).
  6. Skills are re-projected when the kind is `skill` (`activate.py:1626`).
- **Cascade** (`activation/cascade.py:1-37`): a pure graph walk. Without `--cascade` nothing cascades. A deactivate
  cascade never removes an artifact another active source still references.
- **The "absent key stays implicit" rule:** for a kind with `effective_when_absent == "all"`, an absent key means
  everything is in force, so an activate write is skipped (`activation_engine.py:387-423`). `--only` replaces the
  kind's list.
- **State:** `.kittify/charter/activation.yaml`, the ledger (`activation_ledger.py`), with its `deactivated_*`
  exclusions (`pack_manager.py:46-52`), and `charter.yaml`.

### J3. Presets

- **Command:** `charter activate [--pack built-in|<org>] --preset NAME [--force]` (`activate.py:1129-1153`).
- **Plan and write:** one pure plan (`preset_application.py:611`), then one write (`:678-716`).
- **Semantics:**
  - Replace: listed keys are written, plus the organization `required_*` ids, and keys the preset governs but leaves
    out are removed (`:11-28`).
  - A "customised" key is refused without `--force` (`:30-40`).
  - `--force` also clears the deny entries of the listed ids (`activate.py:199-201`).
  - The preset name is not persisted (`:58`).
- **Bundle:** on a fresh project a preset does not create the compiled bundle (`docs/…/charter-pack-usage-journey.md:31-41`).

### J4. The organization floor, and deny lists

- **The policy file:** `org-charter.yaml` (`activation/org_charter.py:136-206`, `extra="forbid"`). It carries:
  - `required_<kind>` lists for 11 kinds;
  - `interview_defaults`;
  - `skill_namespace`;
  - an `activations` registry;
  - an `extends` chain.
- **Required ids** are written into allow lists by the interview, by presets and by `--only`. Deactivating one is
  refused (`activation_engine.py:201-205`).
- **Whole-file overrides:** an organization overrides a mission type's `expected-artifacts.yaml` and
  `requirement-kinds.yaml` by whole-file replacement; the last pack in the chain wins (`org_expected_artifacts.py:1-35`;
  `org_requirement_kinds.py:1-36`).
- **Deny lists** exist only in the project ledger (`deactivated_*`). There is no organization-level deny.
- **Locks** are not implemented: the code gives the reason `"required"` today and plans `"locked"` later
  (`activation_engine.py:170`).
- **Unsanctioned overrides:** `doctor charter-packs` flags organization overrides of built-in nodes that
  `replaceable-builtins.yaml` does not sanction (`doctor.py:1085-1095`).

### J5. Charter context per action

- **Command:** `charter context --action A [--include kind:id …] [--mark-loaded] [--profile] [--mission-type]
  [--include-all] [--json]` (`cli/commands/charter/context.py:91-149`). It runs `build_charter_context`
  (`activation/context.py:161`).
- **Steps:**
  1. Refresh the derived bundle (`sync.py:96-125`).
  2. Choose the depth by first-load state: 2 the first time, 1 after (`context_state.py:89-110`).
  3. Disclose progressively: `requires` edges inline, `suggests` edges as links (`progressive_disclosure.py:1-17`).
- **State:** `.kittify/charter/context-state.json`.
- **Used by:**
  - `spec-kitty next` prompts, scope-aware, failing closed on a configuration error (`runtime/next/prompt_builder.py:566-608`);
  - the agent workflow, which degrades to "Governance: unavailable" (`workflow_executor.py:628-645`);
  - `spec-kitty dispatch` capsules, always with `mark_loaded=False` (`invocation/executor.py:687-693`), with a
    `--brief` digest (`dispatch.py:110-152`).

### J6. Doctor and checks

- **`spec-kitty doctor charter-packs`** (`cli/commands/doctor.py:1072-1170`) checks:
  - that profiles load;
  - cross-grain and layer collisions;
  - that operating procedures resolve;
  - retired keys and layouts;
  - **activation-ledger drift**;
  - selections;
  - pack versions and counts;
  - unsanctioned organization overrides.

  It exits 1 when unhealthy.
- **Related commands:**
  - `doctor skills [--fix]` re-projects skills;
  - `charter consistency-check` (`consistency_check.py:21-49`);
  - `charter lint`, for orphans, contradictions and staleness (`lint.py:128-136`);
  - `charter pack validate`.

### J7. Pack sync and vendor

- **`charter pack vendor`** is a core-maintainer tool (`pack_vendor.py:1-165`).
  - It pins `packs/<pack>.source.yaml` (commit, subtree, a clean-tree sha256 digest, `requires_core`).
  - It copies no tree.
  - `--check` works offline.
- **Pack fetching:** `pack_fetch` (`charter/offering/packs/pack_fetch.py:1-11`) feeds the build hook and
  `scripts/sync_packs.py`, so the built-in pack ships in the wheel.
- **Organization packs** are fetched by `charter fetch` over git, https or API (`authoring.py:41-108`;
  `charter_packs/snapshot.py:487`).
- No upgrade migration syncs packs.

### J8. Synthesis

- **`charter generate`** (`generate.py:479-718`) requires git.
  - It compiles `charter.yaml` from the ledger, the interview and the offering.
  - It seeds `charter.md` if it is absent, updates `.gitignore`, and `git add`s the tracked files.
- **`charter synthesize`** (`synthesize.py:87-140`) validates YAML that the agent harness wrote under
  `.kittify/charter/generated/`, and promotes it to `.kittify/charter-packs/` as project-local directives, tactics and
  styleguides.
  - It records them in `synthesized-artifacts.yaml`, so a removed artifact is not re-added.
  - It makes no network calls.
- **`charter resynthesize --topic`** regenerates a bounded set.

### J9. Skills projection

- **Trigger:** activating or deactivating a `skill`, or `doctor skills --fix`.
- **Steps:**
  1. `skill_preparation` produces `PreparedSkill` records.
  2. `pack_skill_renderer` writes a thin `SKILL.md` whose preamble runs `charter context --include <urn>`. It keeps
     local edits, and reports them as drift (`pack_skill_renderer.py:1-35`).
  3. `installer.project_pack_skills` writes the skill files into each configured agent's skill root (16 agents), and
     retires entries no longer in force (`installer.py:1279-1337`; `core/config.py:213-235`).
- **Namespace:** the organization's `skill_namespace` (`org_charter.py:192-198`).

### J10. Per-branch, reviewable governance

- **Tracked files:** `charter.yaml` and `charter.md` are git-tracked, and `activation.yaml` is an optional tracked file (`bundle.py:161-166`).
  - A change to what is in force is a diff in a pull request.
  - Each branch carries its own governance, as any tracked file does.
- **Worktrees:** writes from a linked worktree are refused (`_charter_write_root.py:1-24`). Reads go to the main
  checkout unless a scope is given (`sync.py:91-93`).
- **Review aids:** `charter status` (synced or stale by hash) and `charter preflight`. No governance diff command was
  found.

### J11. Offline operation

- **Network is needed** only by:
  - `charter fetch`;
  - `charter pack vendor --ref`;
  - the pack sync at build time.

  Every remote read goes through one module (`kernel/git/remote.py:1-13`).
- **Offline:** everything else works: init, the interview, activate, presets, generate, synthesize, context, status
  and doctor.

### J12. The smaller commands

| Command | What it does |
| --- | --- |
| `charter status` (`status.py:149`) | Sync, synthesis and activation state |
| `charter list` (`list_cmd.py:43`) | Activated artifacts by kind |
| `charter mission-type list` (`mission_type.py:196`) | Activated mission types |
| `charter org init/validate/add/remove` (`org.py`) | Scaffold or register an organization pack |
| `charter new` / `validate` (`authoring.py:1-9`) | Scaffold or validate a project-layer artifact |
| `charter lint` | Graph checks |
| `charter bundle validate` (`charter_bundle.py:347`) | The tracked-file manifest |
| `charter preflight` | Pre-session check |
| `charter pack list/path/validate/assemble/regenerate-graph` | Pack tooling |

---

## Part 3. How Charter and its consumer would carry each journey

### 3.1 Three axes: representable, operational, useful

[approved direction] The Architect's response to this note (Wayfinder
`dispatch/2026-12-12-architect-rulings-afternoon-sheet-and-e7-journeys.md`, `1cec262`, §7): "Refine the assessment of
supported journeys by distinguishing: representability; operational capability; practical utility. The existence of
a contract operation does not establish that a user journey is adequately supported."

| Axis | Question | Evidence used |
| --- | --- | --- |
| **Representable** | Can the contract and the pack model express what the journey needs? | The contract and the pack schemas at `a14e7e53` [verified] |
| **Operational** | Does the built service do it? | The switch gate (`contracts/charter/scenarios/switch-gate.yaml`): **77 of 79 operations are `ready`**, every declared status asserted by a `@contract` scenario in `verifyAll`; the two held are `deleteActivation` and `getPackRegistration`, for a storage-only 500 [verified]. The journey scenarios (`scenarios/journeys/`): **17 of their 46 scenarios are tagged `@WIP`**, counted at the base revision, after #709 qualified the journey scenarios (it was 28 before) [verified]. The E7 client runs [verified] |
| **Useful** | Can a real consumer use it in practice, at acceptable cost? | Measured or reported cost: latency, startup, failure isolation, the end-to-end journey scenarios, proof over real content |

**Ratings:** Yes, Partly, No, Unknown. Each is [interpretation] on the evidence named in its row. **One rule for Operational:** a journey whose journey scenarios are tagged `@WIP` is at most Partly, since its end-to-end path is not proven, even when every operation it uses is `ready`.

| Journey | Representable | Operational | Useful | Main gap |
| --- | --- | --- | --- | --- |
| J1 Interview | Partly | Partly | Unknown | No value assessment; no incremental-interview support; no interviewer outside Core |
| J2 Selection | Partly | Yes | Partly | Absent `packs` means every configured pack; #704 and L7; no list of activations; journey 02 has no `@WIP` scenario |
| J3 Presets | Partly | Yes | Unknown | The intentions (establish, modify, scoped replace) are not distinguished |
| J4 Governance | Partly | Yes | Partly | Publisher and adopter authority are not separated; #713 and #717; requirement kinds |
| J5 Guidance | Partly | Partly | **No** | About 71 calls (about 20 s) per context; journey 08 has 4 of 5 scenarios `@WIP` |
| J6 Diagnostics | Yes | Partly | Partly | `pack-doctor` is unreleased; fail-wide offering (L5); a silent unmet `requires` (L4) |
| J7 Distribution | Partly | Partly | Partly | Revision availability is not retained (L1); registration is off by default |
| J8 Synthesis and learning | Partly | **No** | **No** | No authoring or learning-loop tool outside the CLI |
| J9 Projection | Partly | Yes | Unknown | No consumer projects from Charter yet; `cli:spec-kitty` skill expansion |
| J10 Review | **No** | **No** | **No** | No proposals, decider, basis or history |
| J11 Offline | Yes | Partly | Partly | About eleven flags to start; no start interface (M1) |
| J12 Supporting needs | Partly | Partly | Partly | No list of activations; no authoring scaffold |

### 3.2 Per journey: the direction, and where each axis stands

Each **Direction** below is quoted from §7 of the Architect's response [approved direction]. The rest is the
evidence and this note's reading.

**J1 Interview.** Direction: "The interaction belongs to a consumer, not necessarily Core. Charter should
independently provide the deterministic knowledge, relationship, value-assessment and establishment capabilities
that support an incremental interview. The historical interview journey is not equivalent to the intended interview
capability."

- *Representable, partly.* Knowledge, relationships and establishment are there: offering and taxonomy reads,
  relationships, tensions, presets, the activation writes. **Value assessment is not:** values and Creeds are
  prospective.
- *Operational, partly.* The establishment operations are `ready`. Journey 01, "getting started", has 2 of 4
  scenarios `@WIP`.
- *Useful, unknown.* No interviewing consumer exists outside Core. The Architect also asked to recover the earlier
  incremental interview design (§4).

**J2 Selection.** Direction: "Prefer explicit adoption over implicit universal inclusion. Distinguish omitted update
fields from explicitly empty selections. Starter presets can support convenient initial establishment."

- *Representable, partly.* For artifacts Charter prefers explicit adoption: "Absent means none of the kind"
  (`schemas/SelectedArtifacts.yaml:13`). **For packs it does not:** an absent `packs` means every configured pack,
  which is implicit universal inclusion at the pack level. In the stored document, absent and `[]` both mean none.
  [verified] **No write accepts a partial document:** `createActivation` and `replaceActivation` take whole
  documents, there is no PATCH, and the other writes are per item (select, unselect, deactivate, reactivate) or
  `applyActivationPreset`. The preset is the one write where "omitted means unchanged". There, "an empty list counts
  as not listed", and a preset list needs at least one item (`preset.schema.json`). So a preset cannot say "make
  this kind explicitly empty". Starter presets exist.
- *Operational, yes.* All four per-item operations are `ready`, the E7 run exercised `createActivation`, and none of
  journey 02's, "adopt a pack", 4 scenarios is `@WIP`.
- *Useful, partly.* Two same-level packs with colliding ids make `GET /offering`, the pack-scoped `references`
  reads and an activation that names no packs answer 500; activations naming a valid set of packs keep working (#704,
  L6). A write naming incompatible
  packs answers 500 (L7). There is no list of activations (L13).

**J3 Presets.** Direction: "Preserve unmentioned selections unless replacement is explicitly intended. Establishment,
modification and scoped replacement are meaningful consumer intentions. Investigate whether current semantics
adequately distinguish them."

- *Representable, partly.* `applyActivationPreset` preserves the kinds a preset does not list, so it matches the
  direction **at the kind level**. Within a kind it lists, "it becomes exactly its members": it replaces the
  selections the preset does not mention, though the request never states that replacement is intended. A preset
  also cannot make a kind explicitly empty (J2). There
  is no merging application ("modification"), and nothing in the request states which intention is meant. Creating
  an activation and then applying a preset is "establishment".
- *Operational, yes.* `ready`, with `activation-presets.feature`.
- *Useful, unknown.*

**J4 Governance.** Direction: "Investigate governing presets, required artefacts and pack mutability against the
distinctions between intellectual integrity, composition, adoption, normative force and governance authority.
Publisher authority must not be conflated with adopter authority. Investigate the requirement-kind use case before
deciding its representation or retirement."

- *Representable, partly.* Pack mutability (open, extendable, locked) is **publisher** authority, set by the pack
  author. The floor is a governing preset's must-have items, also pack data. An adopter, such as an organization
  governing its projects, has no adopter-held authority of its own. It can only publish its own pack with presets
  and locks. [interpretation] **That looks like the conflation the direction says "must not be conflated".** §7 asks for an
  investigation, which is open. The requirement-kind use case is not investigated.
- *Operational, yes.* The operations are `ready`, and none of journey 04's, "org house rules", 3 scenarios is `@WIP`.
- *Useful, partly.* The human-performer guarantee can be bypassed (#713, P1; #717).

**J5 Guidance.** Direction: "Provide practicable retrieval of coherent guidance. Address the reported excessive
request count and latency. Distinguish relationship traversal from presentation and progressive disclosure.
Consumer-specific presentation remains external."

- *Representable, partly.* `getEffectiveActionContext` covers it, and `getEffectiveStepPrompt` composes a prompt. I-1
  adds applicability and considerations. The one `depth` parameter (0 or 1 `suggests` hops) mixes traversal with
  disclosure. The CLI's depth is a rendering tier. The step prompt is a generic presentation done by the provider.
  It can stay as an optional rendering, but it is not the consumer's presentation.
- *Operational, partly.* The operations are `ready`, and the E7 run read the context and the 48 KB prompt. Journey
  08, "resolve a step", has 4 of 5 scenarios `@WIP`.
- *Useful, no.* About 71 calls (about 20 s) per context, with no batch or embedded text (triage T11, reported).
  There is no batch or embedded read. Journey 12, "a mission walk", has no `@WIP` scenario.

**J6 Diagnostics.** Direction: "Preserve meaningful diagnosis of pack validity, composition, established governance
and resolution failures; retire checks only where their underlying responsibilities genuinely disappear."

- *Representable, yes.* Pack validity has `pack-doctor` and the registration refusals. Composition has tensions,
  the skipped report, `override_not_permitted` and `pack_sibling_conflict`. Established governance has
  `denyNotApplied`, `staleIds` and `requiredNotHeld`. Resolution failures are problem+json with stable codes.
- *Operational, partly.* `pack-doctor` is built but not released.
- *Useful, partly.* One unreadable file refuses the whole offering (L5). An unmet `requires` is silent (L4). The
  CLI's ledger-drift check retires only if no local copy is kept (N1).

**J7 Distribution.** Direction: "Preserve independent publication, registration and revision-selection
capabilities."

- *Representable, partly.* Publication and registration are representable (archive, source, dry run, removal).
  Revision selection has `PackPin.version`, but the service does not retain the versions available, so a pin to one
  it does not hold is dropped (L1). See N3.
- *Operational, partly.* Registration is `ready`. Journey 06, "publish a pack", has 1 of 5 scenarios `@WIP`, and
  journey 09, "upgrade packs", has 2 of 3.
- *Useful, partly.* Registration is off by default (L11). No release carries `pack-doctor`. Open Packs pins a commit
  and has no release.

**J8 Synthesis and organizational learning.** Direction: "Preserve intellectual authoring and the organisational
learning loop, rather than the historical compilation machinery."

- *Representable, partly.* The output, a pack, is representable. **The learning loop is not:** in Core,
  `specify_cli/charter_pack_synthesizer` applies retrospective-learning proposals ("synthesizer core for the Mission
  Retrospective Learning Loop", its `__init__.py:1`). Charter has no proposal or change-request concept for packs.
- *Operational, no.* No authoring or synthesis tool exists outside the CLI.
- *Useful, no.*

**J9 Projection.** Direction: "Consumer-specific delivery and installation remain consumer responsibilities."

- *Representable, partly.* The skill reads, the assets and the skill body exist, but a skill's expansion may only be
  `builtin:` or `cli:spec-kitty`.
- *Operational, yes.* `ready`.
- *Useful, unknown.* No consumer projects from Charter yet.

**J10 Review.** Direction: "Preserve reviewable governance without making Git topology a domain invariant."

- *Representable, no.* There are no proposals, no decider or basis on an activation, and no retrievable history
  [verified].
- *Operational, no.*
- *Useful, no.*

**J11 Offline.** Direction: "Preserve local independent deployment and make service operation practicable."

- *Representable, yes.* The local profile exists.
- *Operational, partly.* The E7 runs started the jar under `env -i` on loopback. It started in 3.6 s for a `main` build
  and about 6.3 to 6.7 s for rc.3 [verified]. Native binaries exist for rc.3. Journey 10, "host centrally", has 3 of
  5 scenarios `@WIP`.
- *Useful, partly.* It takes about eleven flags to start (transfer D.10). There is no start interface (M1).
  Registration is off by default.

**J12 Supporting operations.** Direction: "Assess their underlying consumer needs rather than demand
command-for-command equivalence."

| Need | How it is met |
| --- | --- |
| Know the state and the version | `/info` and `getActivation` (revision, fingerprint) |
| List what is in force | The effective reads |
| Find one's activations | **No list of activations** (L13) |
| Check the graph | Tensions and the skipped report, in part |
| Start and check authored content | `pack-doctor` validates, but there is **no authoring scaffold** outside the CLI |
| Check a session before work | The `/info` handshake |

### 3.3 How each journey is carried, and how it compares with the CLI's form

The class column compares Charter's form with the CLI's. It is not an assessment of support; that is 3.1.

- **Preserved:** Charter's contract has the capability, and the consumer only adapts.
- **Preserved differently:** the use case survives, by a different mechanism or a different split of
  responsibility.
- **Gap:** neither the contract nor planned work carries it.

Contract operations are [verified] against `contracts/charter` at `a14e7e53`. Planned work is [reported].

| Journey | How it is carried | Operations or work | Compared with the CLI's form |
| --- | --- | --- | --- |
| **J1** Init and interview | The interview, organization pre-fill and language detection stay the consumer's: "Core owns the interview" (2026-10-20). The consumer writes the result as a document. Seeding the `default` mission types becomes a `default` preset applied at creation. Detected languages go in `ActivationConfig.languages`; later they become established facts (I-1 `environment`) | `createActivation`, `replaceActivation` (a client-chosen id), `applyActivationPreset`; I-1 WP03 | **Preserved differently** |
| **J2** Activate and deactivate, cascade | Same operations, same cascade model. **One semantic change:** in Charter "Absent means none of the kind" (`schemas/SelectedArtifacts.yaml:13`), where the CLI reads an absent key as everything of the kind and skips an activate write (`activation_engine.py:387-423`). So the CLI's "absent key stays implicit" rule, and what init and `--only` produce, need the consumer to write explicit lists, or a policy decision (Part 5). The contract states the shared-reference rule ("keeps an artifact another active one still reaches … (skippedShared)") and that a cascade "never removes an artifact a pack requires or locks". The lock becomes `If-Match` on the revision (412 or 428). The worktree refusal has no counterpart: the activation id decides | `selectActivationArtifact` (with cascade), `unselectActivationArtifact`, `deactivateActivationArtifact`, `reactivateActivationArtifact`; `revision` | **Preserved differently** (semantic change) |
| **J3** Presets | A preset is pack data in both (ADR-0042). In Charter "each selected.<kind> it lists becomes exactly its members … a key it does not list is left as it is" (`paths/activations_activationId_presets_presetId.yaml:8-12`), and a deny entry is kept unless `force`. The CLI removes the governed keys a preset omits, which widens them to "all" (`preset_application.py:20-21`), and refuses a customized key without `--force` (`:30-40`). Charter has neither. Both differ deliberately or by design; see Part 5 | `applyActivationPreset`; `listPackPresets` | **Preserved differently** (semantic change) |
| **J4** Organization floor and deny | **Floor:** in Charter the floor is the must-have items of a governing preset (`preset.schema.json`; the exclusions operation: "the union … of the must-have items"), not an organization's `required_*` lists. A different mechanism, with `denyNotApplied` when a deny meets the floor. **Locks and sanctioned overrides:** a pack's mutability policy (`policy.schema.json`: open, extendable, locked) decides what may be overridden. An override the level forbids is refused `override_not_permitted` at registration and on read (`CharterRefusalCode.yaml:183-193`), and `artifact_locked` guards writes. So the pack author sets the level, where the CLI's consumer sanctions overrides in `replaceable-builtins.yaml`. **Mission files:** expected artifacts are folded into the mission-type file (`contracts/packs/file-kinds.yaml:330-331`, ADR-0044), and an organization pack replaces a mission type through an `overrides` edge. **Gap:** nothing in the contract carries `requirement-kinds.yaml`. The organization `extends` chain maps to the `depends_on` closure. `interview_defaults` and `skill_namespace` stay the consumer's | Governing presets; pack policy; `overrides`; activation write refusals | **Preserved differently**; gap (requirement kinds) |
| **J5** Context per action | `getEffectiveActionContext` answers the in-force items for a mission type and action, with depth 0 or 1 and its `requires`/`suggests` walk. `getEffectiveStepPrompt` composes the prompt. First-load state stays the consumer's (ADR-0011 D3), and so do the `--brief` digest and the dispatch capsule. **The two depths differ:** the CLI's is a rendering tier (first load 2, "full summary + references", `context_state.py:40`); Charter's counts `suggests` hops, 0 or 1 (`parameters/Depth.yaml`). The mapping has to be designed. I-1 adds `env` and `include=considerations` and per-item applicability. **Gap:** about 71 calls (about 20 s) for one context, with no batch or embedded text (triage T11) | `getEffectiveActionContext`, `getEffectiveStepPrompt`, `selectAgentProfile`, the effective item reads; I-1 WP03 and WP04 | **Preserved differently**; gaps (cost, depth mapping) |
| **J6** Doctor | Pack health becomes `pack-doctor` (the registration's checks, without a service) and registration refusals. The ledger-drift check retires with the ledger. `doctor skills` stays the consumer's. Collision handling is weak today (#704, L6) | `pack-doctor validate [--round-trip]`; registration `dryRun` | **Preserved differently**, partly retired |
| **J7** Pack sync and vendor | Packs are registered from an archive, filesystem or git source, with a dry run. The wheel no longer embeds packs. Gaps: registration is off by default (L11), and a pinned pack version is not held (L1). **Who pins which revision for a project is open (N3)** | `PUT /packs/{packId}` (registration), `pack-registrations/{id}`; `PackPin.version` | **Preserved differently**, with gaps |
| **J8** Synthesis | **N2, ruled (refined, `1cec262`):** "Preserve and broaden synthesis as an intellectual authoring capability supporting organisational learning. Organisational and project packs are possible outputs." [interpretation] A compiled `charter.yaml` and `charter.md` have no place once the activation document is the record. Synthesis survives as authoring: it produces an organization or project pack, which is registered and checked like any other (`pack-doctor`, registration). **Gap:** the synthesizer lives in the CLI (`charter.activation.synthesizer`); no authoring tool outside Spec Kitty produces a pack yet | `PUT /packs/{packId}`; `pack-doctor` | **Preserved differently**; gap (no synthesis tool outside the CLI) |
| **J9** Skills projection | The skills come from Charter, and projection into agent roots stays the consumer's. The thin `SKILL.md` preamble would call the consumer's command, which asks Charter | `/activations/{id}/artifacts/skill`, the skill item read, assets | **Preserved differently** |
| **J10** Per-branch, reviewable governance | **N1, ruled:** "Preserve reviewable and attributable governance changes, including the Git-based PR-review journey. A committed export is a promising realisation, not a universal domain requirement. Consider non-Git consumers." Today Charter holds one document per activation id, with a revision. It has no decider or basis on an activation and no retrievable history (E5 R5; L3), so a change is neither reviewable before it applies nor attributable after. [verified] `ActivationConfig`, `Activation` and `ActivationChange` carry no decider, basis or previous revision, and storage keeps no readable history. **Candidate realizations, design open (N1):** for Git consumers, a committed, non-authoritative export reviewed in a pull request, never competing (G-K11); for any consumer, an attributable change record (decider, basis, previous revision) held by Charter (G-K3, G-K9). Per-branch state then needs one activation id per branch, or the export | — | **Gap** in Charter; ruled to preserve |
| **J11** Offline | Ordinary reads make no network calls (`service-lifecycle.md`), and local deployment is supported (2026-12-12 ruling; [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/), Accepted in [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730)). Every governance read needs a running service, so a local deployment becomes a prerequisite of offline work. The native binaries exist (rc.3). No start interface exists yet (M1) | Local deployment profile | **Preserved differently**, with a deployment gap |
| **J12** Smaller commands | `status` becomes `getActivation` (revision, fingerprint) plus `/info`. `list` and `mission-type list` become the effective reads. `org` and `new`/`validate` become pack authoring plus `pack-doctor`. `lint` becomes the tensions and skipped reads (partly). `bundle validate` retires with the bundle. `preflight` becomes the `/info` handshake. There is no list of activations (`GET /activations` is 405, L13) | `getActivation`, `listEffectiveArtifacts`, `getActivationTensions`, `getActivationSkippedReport` | Mostly **preserved differently**; one **gap** (no activation list) |

```mermaid
flowchart TB
  subgraph KEEP["Stays with the consumer"]
    J1i["J1 interview, language detection"]
    J5c["J5 channel, first-load depth, capsule"]
    J9p["J9 projection into agent roots"]
    R9["Enforcement in the workflow"]
  end
  subgraph MOVE["Carried by Charter"]
    J2["J2 select / deactivate / cascade"]
    J3["J3 presets"]
    J4["J4 floor and locks"]
    J5r["J5 resolution and step prompt"]
    J6["J6 pack checks (pack-doctor)"]
    J7["J7 registration"]
  end
  subgraph OPEN["Gap or decision"]
    J10["J10 reviewable, attributable changes (N1 ruled: preserve)"]
    J8["J8 synthesis tool outside the CLI (N2 ruled: keep)"]
    J7n["J7 who pins (N3)"]
    J4g["J4 requirement kinds"]
    J11["J11 offline needs a local service (M1)"]
  end
```

---

### 3.4 J13: establish, document and distribute without Spec Kitty

[approved direction] The general direction of the afternoon rulings: "The intended ecosystem must support
organisations that establish their preferred ways of working using Charter, document them using Doc Kitty, and
distribute the resulting material through their own infrastructure or proprietary AI systems, without requiring Spec
Kitty."

This is not a CLI journey. It is a journey of the intended ecosystem, assessed here step by step. Labels:
[verified] in the contract or code at `a14e7e53`; [reported] from E5's reference.

| Step | What the organization does | What carries it today | Assessment |
| --- | --- | --- | --- |
| 1 Author | Writes, or **synthesizes** (N2), its own pack: practices, rules, presets, a mutability policy | The pack schemas (`contracts/packs`) and `pack-doctor`, a jar that needs no service [verified]. It is built but not yet released; rc.3 ships its predecessor, `pack-check` | **Partly carried.** Hand authoring works. **Gap (N2):** the only synthesizer is in the spec-kitty CLI |
| 2 Compose | Registers its pack beside Open Packs and others, and connects them with its own relationships | Registration from an archive (`PUT /packs/{packId}`) or a source (`POST /packs`), each with a dry run; `putPackRelationship` [verified] | **Carried**, with gaps: registration is off by default (L11); colliding ids make the offering and `references` reads fail (#704) |
| 3 Establish | Creates the activation: packs, selections, presets, established facts. Floors and locks are pack data, set by publishers (J4) | `createActivation`, `replaceActivation`, `applyActivationPreset`, selections and exclusions [verified]; I-1 `environment` (planned) | **Carried.** There is no list of activations (L13) |
| 4 Review and attribute | Reviews a change before it applies, and can tell later who decided it and why (**N1**) | Nothing in Charter: no decider or basis, no retrievable history [verified] | **Gap (N1, ruled to preserve).** Candidates, design open: for Git, an export reviewed in a pull request, possibly the same effective-set export as step 5; for non-Git, an attributable change record in Charter |
| 5 Document | Publishes its ways of working as a site or pages people read | Doc Kitty renders pack pages and sites from pack files [reported, E5] | **Partly carried.** It documents what is **offered**. **Gap:** a published, versioned **effective-set export contract**, with a schema and conformance fixtures, that Doc Kitty can render from (doc-kitty #486, filed from E6's assessment). It would carry:<br>- the scope;<br>- the packs and their versions;<br>- the presets;<br>- the selected artifacts, each with kind, id, source pack and must-have;<br>- the policy levels;<br>- the overrides;<br>- a resolution digest.<br><br>Charter publishes the activation *input* (`ActivationConfig.schema.json`, a release asset) and the effective reads' response schemas (`EffectiveArtifactList`, `EffectiveActionContext`). It publishes no portable document of the *resolved* set with its provenance and a digest, and no fixtures. **One export may serve both this step and N1's committed export** (step 4): the same document, reviewed in a pull request and rendered by Doc Kitty |
| 6 Distribute | Serves the guidance from its own infrastructure, to its own people and AI systems | Independent deployment (jar, native binaries, container profile; [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/), Accepted in [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730)); the published OpenAPI contract and generated clients (Java built, Python recipe gated by #716); `getEffectiveStepPrompt` and `selectAgentProfile` for agents [verified] | **Carried in part.** Gaps: one unscoped token for every consumer (#127), with the hosted login open (ADR-0034 decision 5); no MCP adapter until a decision defines who may call it (`service-lifecycle.md`); no start interface (M1) |
| 7 Without Spec Kitty | Nothing in the path needs the spec-kitty CLI | Charter parses no consumer file, and `pack-doctor` runs alone [verified] | **Gaps, in Charter:**<br>- worktree-named identity remains in the contract;<br>- when `charter.project-config-dir` is set, the source fingerprint digests `.kittify/config.yaml` and `charter.yaml`, against ADR-0020 D2's "never reads a project's files" (#127) [verified];<br>- the pack schemas admit skill expansion only as `builtin:` or `cli:spec-kitty` (`SkillExpansion.yaml:10`; `skill.schema.json`) [verified];<br>- guards are a closed set that includes `spec-kitty-pre-review` (`guard.schema.json:77`) [verified].<br><br>**Gap, in content:** at the Open Packs revision Core pins (`a79c363`), 28 of the 30 mission-step prompts tell the agent to run spec-kitty commands, and 11 of them name `spec-kitty charter context` [verified]. The built-in mission types are, in effect, one tool's workflow. That is Open Packs' to change (E3) |

```mermaid
flowchart LR
  A["1 Author<br/>by hand, or synthesis (N2)"] --> C["2 Compose<br/>register + adopter relationships"]
  C --> E["3 Establish<br/>activation, presets, floor, locks"]
  E --> R{{"4 Review and attribute (N1)<br/>candidates: export in a PR (Git),<br/>change record (non-Git)"}}
  R --> E
  E --> D["5 Document<br/>Doc Kitty: offered (yes), established (gap)"]
  E --> S["6 Distribute<br/>own deployment, generated clients,<br/>own AI systems (prompt, profile)"]
  S --> P["People and AI systems<br/>of the organization"]
  D --> P
  X["No Spec Kitty needed (7)<br/>gaps: #127 residues, cli:spec-kitty skills,<br/>spec-kitty guards, CLI-named prompts"] -.-> S
```

*N1 and N2 are the two ruled capabilities this journey depends on. Neither is realized outside the CLI today.*

**On the three axes**, the response's §9 restates this journey as a governing purpose. "Independent utility and
optional composition are success criteria."

- *Representable, partly:* steps 4 and 5 are not.
- *Operational, partly:* step 4 has no tool or contract. Steps 1 and 5 lack synthesis and the effective-set export.
- *Useful, unknown:* no organization has walked it end to end.

## Part 4. Weaknesses of the present Charter service

### 4.1 Reassessed against intended capability

[approved direction] The Architect's response (`1cec262`, §8): "Reassess the documented limitations against intended
capabilities, rather than treating the rc.4 limitation register as an accepted long-term disposition … Distinguish
shortcomings requiring domain decisions from ordinary engineering defects. Resolve the latter within delegated
authority." §2 also retires staging B (A1), and asks for L22 to be reconciled "against the intended distinction
between replacement and conditional applicability".

**The authoritative disposition of L1 to L22 is E8's**: [Limitations reassessed against intended capability,
2026-12-12](https://github.com/spec-kitty/spec-kitty-charter/blob/claude/e8-release-readiness/docs/plans/engineering-notes/limitations-reassessed-2026-12-12.md)
(`claude/e8-release-readiness` at `eb95e36`; fact-checked by one in-session subagent). The rc.4 note's §3 stays the
register. This note mirrors E8's dispositions [reported] and adds only the items outside the register.

| Item | E8's disposition | Reason, as E8 gives it |
| --- | --- | --- |
| L1, L2, L3: pins, outdated notice, reconstruction | **Engineering (an investigation)** | The intents are already accepted: ADR-0085 D2 and ADR-0033 D7; ADR-0085 D3 and ADR-0033 D8; ADR-0085 D5. N3 delegates investigating the realizations and retention; a mechanism choice is referred only on consequential ambiguity |
| L4: relation semantics | **Domain: new referral R1** | Normative semantics |
| L5: one bad file refuses the whole offering | **Domain: new referral R2** | Whole-offering fail-closed is an operator ruling of 2026-10-31 (`CharterRefusalCode.yaml`; OQ36). E8 recommends isolating the pack in the offering and still refusing composed reads, ruled with C-1 |
| L6 / #704: colliding ids | **Domain until C-1 is ruled, then engineering** | B3 endorses the direction; C-1's sub-decisions are open |
| L7: 500 for an incompatible pack set | **Engineering, #722** | 422 only when the request changes the packs; the x-refusal model needs a conditional status |
| L8 / #707, #713, #717 | Engineering under B1 (#714 for #707 and #713) | — |
| L9: removal entry, `supports`, hosted login | **Domain only for the removal-entry shape: new referral R3**; the rest is delegated sequencing | — |
| L10: one unscoped token | **Domain: C-3**, already referred (B2) | — |
| L11: registration off by default | **Acceptable for now** | Until C-3 separates `offering:write` |
| L12: writer guard | **In progress** (`claude/349-config-root-lock`) | A second service on one configuration root refuses to start |
| L13: no list of activations | **Engineering, #723** | — |
| L14: 404 for a built-in pack | **Acceptable** | `getPack` is the registration read; ADR-0073 d9 rejects `/doc` for a built-in pack |
| L15, L19 | **Operator acts** | [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) (Accepted in [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730)); SonarCloud token (#715) |
| L16, L17, L20 | **Acceptable**, with reasons in E8's note | — |
| L18 | **Not a limitation** (§8) | — |
| L21 | **Converging under A1**, #712 | — |
| L22 | **With E2**; it joins R1 if classed as semantics | §2: investigate and reconcile |

**Items outside the register** [interpretation, this note]:

| §8 focus | Item | Disposition |
| --- | --- | --- |
| Security and governance authority | J4: publisher vs adopter authority, which appear conflated [interpretation] | Investigate, then a domain decision (§7 J4) |
| Practical startup and guidance retrieval | About eleven flags, no start interface (M1) | Engineering (§7 J11: "make service operation practicable") |
| | About 71 calls (about 20 s) per context | Engineering, with one domain point: traversal vs presentation and disclosure (§7 J5) |
| Complete establishment and guidance journeys | 17 of 46 journey scenarios `@WIP` | Engineering: complete them |
| Meaningful verification of consumer scenarios | No consumer scenario over real Open Packs content; the Python client is checked against the build (#716) | Engineering |

### 4.2 The weakness census

Sources:

- the E7 weaknesses census of 2026-12-12, from issues #704, #707, #713, #715, #717 and #127;
- E8's release readiness and the rc.4 limitations L1 to L22 (`claude/e8-release-readiness` at `584e7f62`);
- the triage transfer section (`claude/charter-service-triage` at `a20d425`).

All are [reported] unless marked [verified].

| Theme | Weakness | Source | Fix in flight |
| --- | --- | --- | --- |
| **Correctness** | Two packs that define the same artifact id both register when no stored activation joins them. Then `GET /offering`, the pack-scoped `references` reads and an activation that names no packs answer 500 `pack_sibling_conflict`; activations naming a valid set of packs keep working. Rated HIGH in the release readiness | #704; L6; C-1 | None. C-1 recommends per-closure reads; 5 decisions referred |
| | An agent specialization of a human-pinned profile takes the role, bypassing the pin (P1) | #713 | #714 |
| | A pin to a human profile drops its human specializations. [verified] `ProfileSelection.java:99-100` | #707; L8 | #714 |
| | A lower pack can override a pinned human profile's performer | #717 | Directed by B1 (2026-12-12); see Part 5 |
| | An unmet `requires` is silent; a cascaded `suggests` is written as `selected`; an anti-pattern in force reads like guidance | L4; transfer G.1 | None |
| | A configured built-in pack answers 404 on `getPack` and `getPackDocument` | L14 | None |
| **Failure reporting** | An activation write naming an incompatible pack set answers 500, not 4xx | L7 | None |
| | One unreadable file in any pack refuses `GET /offering` for every pack | L5; open question 36 | None |
| **Identity and auth** | One unscoped bearer: whoever holds the token can register and remove packs. [verified] `openapi.yaml` root `security: charterWorktreeToken` | #127; L10; C-3 | None; 7 decisions referred |
| | A worktree identity of Core origin on the wire; the fingerprint digests project files. [verified] `ProjectConfigSources.java:34` | #127 | None |
| **Lifecycle and deployment** | Resolved: [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) (Accepted in [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730)) makes a deployer-chosen lifecycle supported | L15 | [#711](https://github.com/spec-kitty/spec-kitty-charter/pull/711), [#730](https://github.com/spec-kitty/spec-kitty-charter/pull/730) |
| | No start interface: about eleven flags to launch | transfer D.10 | M1, unruled |
| | One writer per configuration root is not guarded; registration is off by default | L12; L11 | None |
| | No list of activations. [verified] `paths/activations.yaml` defines only `post` | L13 | None |
| | The released jar reports a `-SNAPSHOT` contract, so a client cannot pin from `/info`. [verified, E7 run] | E7 §5 | Next release |
| **Performance** | About 71 calls (about 20 s) for one context; no batch or embedded text | triage T11 | None |
| **Release and distribution** | `main` is 218 commits past rc.3, with 12 breaking contract fragments waiting; no release carries `pack-doctor`; publishing rc.4 is not authorized | release readiness §1, §7 | Decisions |
| | The contract is only a candidate; the 0.x breaking check is inert without a final baseline | L18; compatibility policy | — |
| | Generated clients raise on a 304; Python cannot decode `application/yaml`. [verified, E7 run] | L16 | #710 (guide), #716 (CI check) |
| | Supply chain: the wrapper checksum, signatures, `npx` tools | #701 | #703 landed in part; #708 |
| **History** | A pinned pack version is not held; no outdated notice; earlier governance cannot be reconstructed | L1 to L3 | Deferred |
| **Evidence** | SonarCloud has not completed since 2026-11-28 and reads green | #715; L19 | Operator's token |
| **Docs** | The glossary and some journeys contradict ADR-0084 and ADR-0085; the README says "bootstrap"; 17 of 46 journey scenarios are `@WIP` | transfer G.1; triage | #705; #709 |

**I-1, applicable environments** [verified from the branches; reported for the plan]:

- **Built:** WP01 (facets: `facets.schema.json`, `FacetCatalog`, `facet_value_conflict`) and WP02 (`applicability`,
  `considerations` and three-state allowances in the directive, tactic and styleguide schemas).
- **Not started:** the contract surface (WP03: `env`, `include`, `ActivationConfig.environment`, classification), the
  markers (WP04), and the example packs and scenarios (WP05). No pull request yet.
- **Release compromises:**
  - Staging B: language applicability stays in adoption (L21; successor #712).
  - An inapplicable override still hides its target (L22).
- **ETag domain:** #714 takes `v5`, so I-1 will need `v6` if #714 lands first.

---

## Part 5. Open decisions

| Id | Question | Bears on | Where it stands |
| --- | --- | --- | --- |
| N1 | Reviewable, attributable governance changes | J10, J13 | **Ruled, refined 2026-12-12** (`1cec262` §6): "Preserve reviewable and attributable governance changes, including the Git-based PR-review journey. Distinguish proposals, established governance and historical evidence. A committed export is a promising realisation, not a universal domain requirement." §7 J10: "without making Git topology a domain invariant". The realization is open |
| N2 | Synthesis and organizational learning | J8, J13 | **Ruled, refined 2026-12-12:** "Preserve and broaden synthesis as an intellectual authoring capability supporting organisational learning. Organisational and project packs are possible outputs." §7 J8: "rather than the historical compilation machinery". Where the tool lives is open |
| N3 | Revisions: availability, adoption, use, history | J7, J10 | **Ruled, refined 2026-12-12:** "Distinguish availability of offering revisions, authorised adoption of revisions, operational use of established governance and preservation of historical evidence. Deployment-level availability control and consumer-level revision adoption are complementary responsibilities. Investigate suitable realisations and retention guarantees." The investigation is open (L1 to L3) |
| E7-D4 | Retire ADR-0021's in-process proxy, shadow and per-operation switch | Integration | **Ruled 2026-12-12:** "Retire the proxy/shadow approach as the intended target architecture. This does not prohibit justified temporary transition mechanisms." ADR-0021 is to be marked accordingly |
| C-1 / B3 | How colliding ids are judged (#704) | J2, J4, J6, J7 | **Direction endorsed 2026-12-12** (B3): valid offering identity is distinct from composition incompatibility. The precise direction and its sub-decisions are to be supplied with B2 |
| C-3 / B2 | The #127 reshape: scheme, scopes, tokens, entitlement | All, through auth | **B2, 2026-12-12:** supply the token permission matrix, scenarios and outstanding decisions for assessment |
| #717 / B1 | The human-performer guarantee across profile overrides | J4 | **B1, 2026-12-12:** preserve it. "Verify whether registration refusal is appropriately scoped", and do not reject legitimate offerings globally. Implementation is delegated once the boundary is set |
| R1 / R2 / R3 | E8's new referrals: relation semantics (L4, possibly L22); whole-offering fail-closed (L5); the removal-entry shape (L9) | J2, J5, J6 | Referred by E8 (`limitations-reassessed-2026-12-12.md`, `eb95e36`) |
| O-gates | M1 (start interface), O2, release authorization | J11, distribution | §1 (2026-12-12): "There is no externally imposed rc.4 deadline." [interpretation] M1 falls under "make service operation practicable" (§7 J11) and routine engineering. O2 and release authorization are not addressed by the response; they stand as before |
| Absent kind | Whether an absent kind means "none" (Charter) or "all" (CLI) | J1, J2, J3 | **Directed 2026-12-12** (§7 J2): "Prefer explicit adoption over implicit universal inclusion. Distinguish omitted update fields from explicitly empty selections. Starter presets can support convenient initial establishment." Charter's "absent means none" agrees for artifacts. An absent `packs` still means every configured pack |
| Presets | Whether the semantics distinguish establishment, modification and scoped replacement | J3 | **Directed 2026-12-12** (§7 J3): preserve unmentioned selections unless replacement is explicitly intended; investigate. 3.2 finds no merging application, no stated intention, and no way for a preset to make a kind explicitly empty |
| Requirement kinds | Representation or retirement of an organization's `requirement-kinds.yaml` | J4 | **Directed 2026-12-12** (§7 J4): "Investigate the requirement-kind use case before deciding its representation or retirement" |

**Adversarial review (in-session subagent).**

- **Who reviewed.** One fact-checking subagent of this session. It was given the files and the sources, not this
  session's conclusions. It is not independent of this session's framing.
- **What it checked.** It re-checked about 20 Core citations (all held), every contract operation named, the quoted
  rulings and transfers, and the [verified] items of Part 4.
- **Findings: 2 HIGH, 6 MEDIUM, 3 LOW, 1 NIT, all handled.**
  - **HIGH:** J3's preset semantics are settled by the contract text, and they differ from the CLI's. J4's override
    sanction and mission-file overrides have counterparts: pack mutability levels, `override_not_permitted`, the
    mission-type file and `overrides` edges. Only requirement kinds remain a gap.
  - **MEDIUM:**
    - an absent kind means "none" in Charter and "all" in the CLI (J2);
    - the floor is a governing preset's must-have items, not `policy.schema.json`;
    - the two context depths differ;
    - a K4 "candidate synthesis" was labelled approved direction;
    - N1's "revision history" option needs new work;
    - the summary counts did not follow one rule.
  - **LOW and NIT:**
    - a section reference;
    - "every remote read" rather than all remote contact;
    - `activation.yaml` is an optional tracked file;
    - "D4" clashed with ruling D4, so it is renamed E7-D4;
    - the Charter carriers of `extends`, `interview_defaults` and `skill_namespace` are now named.

**Second review, of the revision for the afternoon rulings (J8, J10, J13, Part 5).**

- **Who reviewed.** One more fact-checking subagent, with the same lack of independence.
- **What it checked.** It re-ran the step-prompt count at the Open Packs commit Core pins.
- **Findings: 1 HIGH, 4 MEDIUM, 4 LOW, 2 NIT, all handled.**
  - **HIGH:** the census figure "14 of 30" was wrong. 11 of 30 prompts name `charter context`, and 28 of 30 tell the
    agent to run spec-kitty commands.
  - **MEDIUM:**
    - the pack schemas' `cli:spec-kitty` skill expansion and fixed spec-kitty guard names were missing from step 7;
    - "Charter reads no consumer's files" is corrected: the fingerprint may digest two `.kittify` files;
    - N1's realizations are now labelled candidates;
    - the CLI is the Git realization today.
  - **LOW and NIT:**
    - `pack-doctor` is built but not released;
    - "ruled to preserve", not "ruled to close";
    - the N3 deferral is quoted;
    - an inference in J8 is labelled;
    - source registration (`POST /packs`) is added;
    - the step 4 evidence is now [verified].

**Third review, of the refinement for the Architect's response (three axes, §7, §8).**

- **Who reviewed.** One more fact-checking subagent, with the same lack of independence.
- **What it re-counted.** The switch gate (77 of 79) and the journey scenarios (28 of 46 `@WIP` at the time; 17 of 46 after #709 and the re-count in the landing review).
- **Findings: 1 HIGH, 7 MEDIUM, 7 LOW, 1 NIT, all handled.**
  - **HIGH:** #704 was listed as delegated engineering. B3 delegates nothing yet, so it is now "direction first".
  - **MEDIUM:**
    - one rule for `@WIP` on the Operational axis, which lowered J2, J5, J7 and J11 (after #709, J2 and J4 have no
      `@WIP` scenario and rate Yes);
    - an absent `packs` means every configured pack, so J2 is Partly;
    - the "to check" is settled: no write accepts a partial document, and a preset cannot make a kind explicitly
      empty;
    - J3 matches the direction at the kind level only;
    - J5 is Partly;
    - #704 is worded as E8 reports it;
    - J13's step axes are aligned with its table.
  - **LOW and NIT:**
    - quotes made verbatim ("Verify whether …", "The document is …");
    - L22 is "investigate, then likely domain";
    - the K4 source is named;
    - the O-gates row is labelled;
    - the publisher-vs-adopter reading is labelled interpretation;
    - J13 step 3 no longer claims an activation holds floors and locks;
    - stale N2 and N1 wording are corrected;
    - J9 representability is Partly;
    - B2 is a request, not a direction.

**What this note did not do.**

- It did not run the J3 and J4 comparisons against the implementation; it read only the contract text.
- It did not re-run the #704 reproduction.
- It did not read the built-in pack content.
- It changes no code.
