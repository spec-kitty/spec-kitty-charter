---
okf_version: "0.2"
title: "Charter transfer section, 2026-12-12"
description: The Charter sections (C, D and G) of the consolidated research transfer to Kira, self-contained, with every finding marked as documented, inspected or verified.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/charter-service-triage-2026-12-12
  - plans/engineering-notes/charter-service-triage-extended-2026-12-12
  - plans/charter-delivery-2026-12-01
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/synthesis
audience:
  - profile: governance-lead
    guidance_text: Read this as the Charter part of the research transfer; it is written to stand alone, without the branch or the sessions behind it.
  - profile: charter-service-contributor
    guidance_text: Read section D for the current implementation, with its code paths and its contract examples.
---

<!-- cspell:ignore wayfinder Wayfarer OCDD AMMERSE Kira favourable unfavourable Favourable -->

# Charter transfer section, 2026-12-12

## About this section

**What it is.** It is the Charter part of the consolidated research transfer that the Architect asked for on
2026-12-12 (operator instructions, batch 2, Part 3, §4: sections C, D and the Charter part of G). It also gives
Charter's answer to Part 1's question about the representation of circumstances and forces. It is written for
Kira, who cannot read this branch, the dispatcher's session or the Charter specialist's conversation, so it
carries the substance rather than pointers. It is drawn from findings already made; the Part 1 question needed
no new research.

**Author.** The Charter service triage specialist session, commissioned by the dispatcher
(`DISPATCHER::Wayfinder`) on the Architect's authority.

**Revisions.**

| Source | Revision |
| --- | --- |
| spec-kitty-charter | `main` at `914d0e6` (2026-12-11) |
| Wayfinder | `main` at `5722e8f`; dispatch branch `claude/confident-sagan-5q30br` at `a312dd0` (supplementary commission) and `bfcd55e` (batch 2) |
| Core (spec-kitty) | `main` at `c38b45f` (2026-12-12), read only |
| Released service | `service-v0.1.0-rc.3` (2026-11-20) |

**Evidence labels.**

| Label | Meaning |
| --- | --- |
| **[documented]** | Stated in an accepted record, contract or doc of the repository. Not checked against code |
| **[inspected]** | Read in source code or the contract at `914d0e6` |
| **[verified]** | Executed and observed: by this session, or by an earlier recorded run that is named |
| **[interpreted]** | This session's reading or recommendation; not a decision |

**Terminology.** Batch 2, Part 1, asks for "environmental forces" rather than the unqualified "context" in
emerging design. This section *describes the current implementation*, so it keeps the existing technical
identifiers (`ActionContext`, "action context", `when`). Where it interprets, it uses the new terms.

**Standing rulings that frame this section** (batch 2, Parts 2 and 3, quoted):

- "Charter shall remain a purely deterministic service. It shall not contain an AI or reasoning component
  responsible for interpreting environmental forces, determining practical suitability or exercising judgement."
- "Independent Charter deployment is endorsed. The deployer should determine the service lifecycle. Core-managed
  startup may remain a supported deployment arrangement, but must not be an architectural prerequisite."
- "Applicability and suitability are distinct concepts. Suitability does not imply obligation."

**Determinism, checked.** Charter's build pulls in no AI or LLM client library, and no main source file references
one [inspected: build files and `src/main` searched for `openai`, `anthropic` and `langchain`]. The functions that
could look like judgement are deterministic rules [documented]:

- profile selection follows an ordered rule (ADR-0032 d3, ADR-0078 d2);
- the model recommendation is an advisory deterministic ranking over a routing catalog (ADR-0080 d2 and d4);
- the values arithmetic is designed (ADR-0014 d3) but not built.

---

## C. Charter's original intent and design lineage

### C.1 The founding problem was extraction from core

Charter's own founding pages state an extraction problem, not an independent capability [documented].

**`docs/context/problem.md`.** Its four headings are "The charter is tangled into the CLI", "Every read starts from
nothing", "Governance fails quietly" and "Why Java, and why a contract". Key passages:

- "In the core CLI repository, the charter lives at `src/charter/` … about 130 files in `specify_cli`, `runtime` and
  `glossary` import charter internals directly."
- "As long as that holds: the charter cannot be released or versioned on its own; open-core consumers cannot depend
  on governance without depending on the whole CLI; no other implementation can replace the Python one."
- "The charter-resolution program in core found that authored org and project governance loads, validates and
  reports healthy, then reaches no agent … The rewrite therefore has to be **contract-first** and
  **conformance-gated**: one published contract, one conformance corpus, two implementations that must give the
  same answer until the old one retires."
- "The core ingests [the contract] and generates the DTOs its runtime (the CLI and the `next` state machine) uses."

**`docs/context/product.md`.**

- Purpose: "At every step the agent doing the work needs to know which rules apply … The **charter** answers that
  question … The charter exists so that there is one answer, derived from one source, and a failure to produce it
  is reported."
- Users: "The Spec Kitty runtime (the CLI commands and the `next` state machine) asks the charter for action-scoped
  context"; agent harnesses through a planned MCP adapter; pack authors.
- What it is not: "Not an event producer"; "Not the pack content"; "Not hosted. The service is local and scoped to
  one worktree."

[interpreted] The **purpose** statement is independent of core and still holds: one answer, from one source, and a
reported failure. The **framing** around it (consumers, deployment, conformance) is core's.

### C.2 The acceptance material

| Material | What it holds | Lineage and state |
| --- | --- | --- |
| `tests/scenarios/charter/PROMISES.md` | Nine promises from **core's** charter-offering acceptance suite, each with what accounts for it now | Inherited from core [documented]. Last updated 2026-11-15; still reads the activation reads as a "501 pin" and the active charter as local (ADR-0033), both outdated [inspected] |
| User journeys 01 to 12 (`docs/context/user-journeys/`), each with a scenario file under `contracts/charter/scenarios/journeys/` | One persona, one goal, steps, needed operations, and how core does it today | Charter's own acceptance criteria. **29 of 46 journey scenarios are `@WIP`** (not executed) [inspected] |
| Operation-level contract scenarios (`contracts/charter/scenarios/`, 94 `.feature` files) | 98 `@contract` tags (executed by `CharterContractSuite` in `verifyAll`), 46 `@WIP` tags | Charter's own; executed [documented] |

The nine promises are:

- **Governance in force is what I chose:**
  - `PR-CHARTER-GOVERNANCE-001`: a skill is in force only when the charter requires or selects it;
  - `-002`: an organization's required rule is in force on top of the project's choices.
- **The system refuses unsound governance with a clear reason:**
  - `PR-CHARTER-REFUSAL-001`: an `enhances` merge that would drop part of a profile is refused (**wired**);
  - `-002`: a reference to a missing name is refused and named (**mapped**; a bare reference no pack holds is
    accepted as external, ADR-0026);
  - `-003`: a broken charter fails closed.
- **I can share governance safely:**
  - `PR-CHARTER-SHARING-001`: an unsound team profile is not reported healthy (**wired**);
  - `-002`: the project's governance wins over the team pack (**mapped in part**);
  - `-003`: reserved skill names are refused (**retired**: the schema it hung on is gone);
  - `-004`: an asset that escapes its pack is refused (**wired**).

The twelve journeys:

1. Getting started (individual developer);
2. Adopt a pack;
3. Plain-language request (non-engineer);
4. Org house rules (governance lead);
5. Remove Python;
6. Publish a pack (pack author);
7. Add a mission type;
8. Resolve a step (contract consumer);
9. Upgrade packs;
10. Host centrally;
11. Human reviews;
12. A mission walk under one activation.

Several `@WIP` journey scenarios describe surfaces that are now built [inspected]:

- "Deactivating a required directive is refused" (built: DIV-204, `409`);
- "A specialist profile is chosen for the role it performs" (built: ADR-0078);
- journey 12's "Every step comes with the context and prompt to act on", whose comment says the tag is dropped when
  #572 closes. #572 is closed, and PR #567 merged on 2026-11-15.

The Architect has since authorized "Assessment and qualification of the 29 outstanding user-journey scenarios",
with the condition that "Changing documentation status alone does not constitute qualification" (batch 2, Part 3,
§1).

### C.3 Decision records that matter, one line each

All are accepted unless marked, and all are [documented].

| Record | Date | Decision in one line | Lineage |
| --- | --- | --- | --- |
| ADR-0001 | 2026-10-13 | Charter is a Java service built against an OpenAPI contract | Follows core ADR 2026-10-03-1 (a per-worktree Java read service) |
| ADR-0002 | 2026-10 | This repository is the source of record for the charter contract | Charter-owned |
| ADR-0004 | 2026-10-14 | The public API returns DTOs generated from the OpenAPI contract, on every surface, the in-process Python package included | Written for core's seam |
| ADR-0008 | 2026-10-18 | "Rewrite and replace": the Java service is written fresh; "The Python charter stays in core, behind `charter.offering.api`, and is replaced one stage at a time" | Strangler |
| ADR-0010 | 2026-10-27 | Cutover scope and seam boundary: nothing Python moves here; core keeps it behind the seam until its reads retire | Strangler |
| ADR-0011 | 2026-10-27 | Seam runtime: "Fail closed, always"; one daemon per worktree, started by core; freshness from fingerprints | Core lifecycle |
| ADR-0012, ADR-0063 | 2026-10, 2026-11 | Pack mutability: three levels (open, extendable, locked) in a pack-root policy file; "Tighten, never loosen" | Charter-owned |
| ADR-0014 | 2026-10-27 | Foundational values and creed rulings (see C.6); the rulings were first made in core on 2026-07-26 | Core 3.x origin |
| ADR-0016 | 2026-10-27 | A conformance corpus harness over the core CLI: a case is a pack set, a project configuration, a charter state and a load history | Conformance against core |
| ADR-0018 | 2026-10 | Action-context read and seam access; D8 and D9 make freshness cover the project's `config.yaml` and `charter.yaml` | Core files |
| ADR-0020 | 2026-10-27 | Offering and activations as separate resources; activation against an identifier, stored by the service (the ruling of 2026-10-20 below) | Turn to independence |
| ADR-0021 | 2026-10-27 | Contract-first seam: the published contract is the seam; a generated client and a routing proxy in core | Strangler |
| ADR-0022 | 2026-10 | Contract versions start at 0.x; a 0.x minor may break, with a `### Breaking` entry | Charter-owned |
| ADR-0028 | 2026-10-26 | `impacts` is an artifact's per-value list; `tension` is a relationship between two rules | Values |
| ADR-0032, ADR-0078 | 2026-10, 2026-11-14 | Steps name roles, never profiles; a deterministic profile selection order; `performer: agent \| human` | Charter-owned |
| ADR-0033 | 2026-10-26 | "The local `activation.yaml` is the source of truth", a write-through cache; upgrades opt-in (d7). **Superseded in part** by ADR-0084 and ADR-0085 | Core persistence |
| ADR-0048 | 2026-11 | Pack composition: versions at the pack level, `depends_on`, fail-closed resolution, diamonds allowed, specialist packs only add | Charter-owned |
| ADR-0054 | 2026-11-02 | Guards are enforced checks implemented by executable assets | Enforcement, Charter-designed |
| ADR-0064 | 2026-11-05 | "An edge is authored only in a pack's graph documents" | Charter-owned |
| ADR-0065, ADR-0081 | 2026-11 | Registration replaces the whole pack; uninstall; a version order (a replacement moves forward) | Charter-owned |
| ADR-0070 | 2026-11-11 | Charter tests its own example packs, not open-packs content; open-packs proves its content against a pinned Charter release | Independence from content |
| ADR-0080 | 2026-11 | The routing catalog is an artifact kind; the model recommendation is advisory only | Charter-owned |
| ADR-0082 | 2026-11 | The domain owns every graph walk; ports transform and interface (migration in progress) | Charter-owned |
| ADR-0084 | 2026-12-05 | "The service's stored activation document is the authoritative active charter"; a local copy is optional and never competes; two responsibilities stay unallocated (Wayfinder D-13) | Supersedes ADR-0033 in part |
| ADR-0085 | 2026-12-05 | Governance is live: a pack update applies at once, unless the active charter pins a version; "the service as built does not yet honor" the pin | Supersedes ADR-0033 d7 in part |

### C.4 The operator rulings that turned Charter independent

**2026-10-20**, quoted in ADR-0020, Context [documented]:

> We will never read a project's config directly. This service is intended to be stand-alone, and hosted-first. Any
> activation of charter elements must therefore happen against an identifier, and stored on the service's
> repository.
>
> Core owns the interview, and the config is written there. It either registers the existing activation config in
> the web service, or it uses the web service to create an empty one, which it then configures through API calls.
> When in the second mode, core finalizes by fetching the full activation config file, so it can store it locally.

**2026-10-28** (epic #186), as recorded in the repository's charter, "Designing during the rewrite"
[documented]. No verbatim operator text is in the repository; the records paraphrase it:

- "While the charter service is rewritten, work is designed against this repository's own model, contract and
  packs, as if core did not exist (operator, 2026-10-28; epic #186)."
- "No compatibility with core's current formats or behavior, and no 'core first' ordering."
- "Until the service is incorporated into core, core is not a consumer of the service or its contract, so both are
  judged against the charter's own model, contract and packs, not core's current behavior (operator ruling, epic
  #186, 2026-10-28)."

**Later rulings in the same line** [documented]:

- **2026-11-10:** "The charter's model is the canonical data model … A change defines the rationalized shape and
  replaces the old one outright: no deprecation window, no reading of the old shape beside the new one."
- **2026-12-01:** "Legacy rc9 compatibility is not a concern for charter or spec-kitty-open-packs; core adjusts to
  them."

**Interpretation** [interpreted]. Charter began as a strangler of core's Python charter. It became independent
through these rulings, made between 6 and 12 days after ADR-0001. The rulings changed the model, which has no
legacy readers. They did not clean up every edge: see D.10 and D.11.

```mermaid
timeline
    title Charter lineage (dates from the records)
    2026-07-26 : Values and creed rulings, in core (3.x)
    2026-10-13 : ADR-0001 Java service + OpenAPI (core's per-worktree read service direction)
    2026-10-18 : ADR-0008 rewrite and replace (strangler of core's Python charter)
    2026-10-19/27 : ADR-0010, 0011, 0016, 0018, 0021 seam, daemon per worktree, conformance against core
    2026-10-20 : Ruling - never read project config; stand-alone, hosted-first; activation by identifier
    2026-10-26 : ADR-0028 tension and impacts; ADR-0033 local activation.yaml is the source of truth
    2026-10-28 : Ruling - design as if core did not exist (epic 186)
    2026-11-10 : Ruling - Charter's model is canonical; no legacy shapes
    2026-11-20 : Releases service-v0.1.0-rc.3, contract-charter-v0.2.0-rc.3
    2026-12-01 : First Light; Architect's direction (live governance; service authoritative)
    2026-12-05 : ADR-0084 and ADR-0085 accepted
    2026-12-12 : Architect - deterministic service; independent deployment endorsed
```

### C.5 The delivery plan of 2026-12-01: slices M1 to M6 and gates O1 to O7

Source: `docs/plans/charter-delivery-2026-12-01.md`, a draft plan last updated 2026-12-11 [documented].

The plan serves five goals:

- (a) compatible Charter and Open-Packs distributions;
- (b) a stable, independently usable Charter service release candidate;
- (c) guidance that people and agents can consume easily;
- (d) practical use of Charter in a meaningful undertaking;
- (e) a first automated integration.

| Slice | Capability | Done when (abridged) | State at `914d0e6` |
| --- | --- | --- | --- |
| **M1** Personal start on a paired distribution | A person starts their own service from a known pair of builds; tools find it without being told a port. A `~/.charter` interface (`pid`, `port`, `jar`), a baseline sha256 check | The interface is documented; every acceptance item of the S1 plan's section 4 is run, macOS included (O4); a reader reaches `/info` 200 and an activation over `built-in` | Not started: no branch, no issue [inspected] |
| **M2** Guidance reads for agents and people | One read-only script with five reads (governance in force; context for a task; an artifact with its text; a role's profile; why an artifact applies), a change signal, and a readable mode | JSON validates against documented output schemas; the readable mode is shown | Not started [inspected] |
| **M3** Paired release candidate | A released service with `pack-doctor`, paired with a released open-packs that is proven against it. Run as a release Op | The three rc.4 tags are published; open-packs' `charter.lock.yaml` names rc.4; an open-packs tag validates at 0 violations; O6 is ruled | Gated on open-packs #343 or O2 |
| **M4** A composed charter for the undertaking | One small undertaking pack over `foundation`, `architecture` and `writing`; registered; one activation | The pack validates at 0 violations; three reads answer; a repeatable appendix | Waits on the Architect's content (A2) |
| **M5** Usage review | A disposition for every candidate the usage found | Recorded as a plan page | Two weeks after M2 |
| **M6** First automated integration | One consumer gets guidance automatically; it adapts to the read API and does not reproduce resolution; failures are passed on, not hidden | Runs against a named build by sha256; no duplicated resolution logic; no authoritative activation copy | Waits on the experiment's evidence and A1 (D-14) |

| Gate | Decision | Plan's recommendation | State |
| --- | --- | --- | --- |
| O1 | Approve the I1 and I2 plans (S1 sections 4 and 5) as M1 and M2 | Approve | Not recorded as ruled |
| O2 | Keep the rc.4 gate (open-packs #343 green against `main`) or replace it with a `pack-doctor` run at the release head | Keep it if green by 2026-12-08, else replace | Not recorded as ruled; the date has passed |
| O3 | File a tracking epic for the slices | File it in "Infra & Enablers" | Not recorded |
| O4 | How M1's macOS acceptance item is run | A named person on macOS runs it, or the operator waives it | Not recorded |
| O5 | The open-packs release that pairs with rc.4 | Open-packs' governance decides | Not recorded |
| O6 | Per-person standalone operation as a supported local mode, amending ADR-0011 | Write the amending ADR beside M1 | **Overtaken:** the Architect endorsed independent deployment on 2026-12-12, with the deployer choosing the lifecycle. The ADR amendment itself is not written |
| O7 | Rule on PR #693 (ADR-0084 and ADR-0085) | — | **Ruled 2026-12-05:** both accepted |
| A1 | Which consumer integrates first (Wayfinder D-14) | — | Open; batch 2 keeps "Selection of the initial integration responsibility" open |
| A2 | The undertaking pack's content and home | A personal pack until a second undertaking reuses it | Open |

### C.6 Existing designs for values, creeds and value-informed selection

**Designed** [documented]. ADR-0014 (2026-10-27; the rulings were first made in core on 2026-07-26) and ADR-0028
(2026-10-26), with epic #16 and issues #17 to #23:

- **A value set**, AMMERSE by default, held in a repository.
- **Value-bearing kinds** (ADR-0014 D-1): `agent_profile` and `paradigm` carry a bias, as does the charter creed.
  `toolguide` carries none ("it is consulted, not adopted").
- **`impacts`**: an artifact's per-value list, each entry naming a value, a strength and a **required rationale**
  (ADR-0028 d1, ADR-0014 D-5).
- **`tension`**: a relationship between two rules, which may coexist with one structural relation on the pair, and
  `reconciles_tension` targets a pair joined by `tension` (ADR-0028 d2 to d4).
- **A weighted creed** on each charter. The interview is "a plain budget form": N values, 100 points, a rationale
  per value, and the provenance of each weight (`operator`, `model-suggested-operator-confirmed` or `default`)
  (ADR-0014 D-4).
- **Arithmetic is research-grade.** A perturbation-stability probe (#21) and a ranking (#23) run on the corpus
  only; production reads the creed as prose (ADR-0014 D-3).
- **Creed data reaches the API after the cutover**, as an additional contract set (ADR-0014 decision 7).

**Built** [verified by First Light A3, 2026-12-07, on `80f820fa`; inspected here]:

- **Tension is built and works.** On real open-packs content, 6 tension edges came into force, and two reconciling
  artifacts reconciled 4 of them.
- **Values, creed and `impacts` are not built.** The artifact schemas are closed, so a directive carrying `impacts`
  is refused, and 0 of 729 artifacts carry value data.

**First Light's reading** [interpreted, A3]:

- By design, values explain trade-offs and never select guidance.
- The numeric layer (matrix, ranking) goes beyond any demonstrated need.
- Tension is the wrong tool for "one rule instead of another": the faithful options are a decline with a reason, a
  variant chosen by applicability, or a local override.
- The recommendation AR-4: creed and value elicitation as a separate, optional layer outside charter composition.

**Organizational principles.** No separate design was found beyond:

- `paradigm.principles` and `styleguide.principles`, which are named principles (ADR-0067);
- pack levels (built-in, org, project);
- required presets and locks.

[interpreted] Under the 2026-12-12 boundary, the designed arithmetic (weights, a ranking) is a "deterministic
calculation" Charter may provide. Eliciting and weighing values is the actors' judgement.

---

## D. The current Charter implementation

Code paths are relative to `service/<module>/src/main/java/ai/speckitty/charter/`. The main code is about 132,000
lines, of which `packs` is about 83,000 (63%) [inspected: line counts].

```mermaid
flowchart LR
  subgraph Contract["contracts/charter (OpenAPI 3.1, 71 paths, 79 operations)"]
  end
  subgraph Service["Java 25 / Spring Boot 4 service (hexagonal slices, ArchUnit-gated)"]
    WT[web-transport: problems, refusals, body guard]
    PK[packs: registration, store, composition, closure, in-force resolution]
    AC[activations: register, effective reads, action context, tensions]
    PR[profiles + profiles-edge: selection, effective profile]
    MI[missions + missions-edge: mission types, steps, prompts]
    RO[routing + routing-edge: catalog, model recommendation]
    AE[artifacts-edge: assets, skills, references]
    KE[kernel: artifact kinds, URNs, refusal codes, fingerprints]
    PV[pack-validation: kernel rule vocabulary]
  end
  PD[pack-doctor CLI]
  FS[(config root: packs/, activations/)]
  Contract --> WT
  WT --> PK & AC & PR & MI & RO & AE
  AC --> PK
  PK --> PV
  PD --> PV
  PK --> FS
  AC --> FS
```

### D.1 Offering registration and catalogue construction

- **Pack sources** [documented: README, ADR-0065, ADR-0073]:
  - an uploaded archive;
  - a filesystem source;
  - a git source, which runs the host `git` binary (2.50.1 or later), without JGit or a work tree.

  Registration is off by default (`charter.registration.enabled`), and so is each source. *Corrected 2026-12-12,
  from the code:* an archive is registered with `PUT /packs/{packId}`, and `POST /packs` takes the other sources.
- **A registration replaces the whole pack** (ADR-0065). It has a dry run, a version order in which a replacement
  must move forward, and removal (ADR-0081) [documented].
- **Real packs register as they are** (ADR-0073). Pack content is never rewritten by the service [documented].
- **Flow** [inspected]. Asynchronous jobs live in `packs/application/RegistrationJobs.java` (1,208 lines). The
  commit, in `packs/infra/storage/PackCommitStore.java`, copies the live pack directory, writes into the copy and
  swaps it in. A per-JVM write lock (`PackWriteLocks`) serializes writers inside one process only [documented:
  `service-lifecycle.md`, "One writer per pack"]. The filesystem store is
  `packs/infra/storage/FilesystemPackStore.java` (1,739 lines).
- **The catalogue** is `GET /offering`, with every configured pack, and `GET /offering/kinds` [verified: rc.3 run;
  on an empty configuration root, `packs` is `[]`].
- **Validation at registration** runs the closure and schema rules, refusing with `422` and stable codes
  [documented]. *Corrected 2026-12-12, from the code:* the mutability gate answers `409`, and a read answers
  `override_not_permitted` as `500`. The same rules run offline in `pack-doctor` (ADR-0075) [verified by First Light: 0 violations over
  19 open-packs packs at `1c8959f2`, 2026-12-01].

### D.2 Pack composition and dependencies

All of the following is [documented] in ADR-0048:

- Versions live at the pack level. A pack declares what it builds on (`depends_on`). Artifact links stay
  unversioned, and their consistency is checked by a closure check.
- Resolution fails closed on a dependency cycle, an unknown pack or a version that does not match.
- Packs may form diamonds.
- "Specialist packs only add."
- `built-in` is a distribution pack. The three levels are `built-in`, `org` and `project`.
- `parent_pack` is lineage only.

**Layering** [inspected: `packs/domain/LayerMerge.java`, `PackCompositionResolver.java` (1,359 lines)]. When two
packs define one artifact at different levels, the merge keeps the higher level's copy (the "winner"). The
`required` floor is derived from the must-have items of every governing preset in the closure, at read time
(DIV-205). Locks follow the mutability levels, under "Tighten, never loosen" (ADR-0012 d3).

**An activation that names no packs** closes over every configured pack [documented: open question 36].

**Defect** [verified by First Light A2, OBS 07; not reproduced here]. Two unrelated org packs with colliding ids
both registered. After that, their reads answered `500` with an empty body and no code. The Architect has
authorized its reproduction.

### D.3 The Charter Reference Graph: representation and relationship semantics

**Representation** [documented: ADR-0064, ADR-0027]. Edges are authored only in a pack's graph documents: the root
`*.graph.yaml` shards, `registered.graph.yaml` and `drg/fragment.yaml`. No artifact field authors an edge. A pair
has one structural edge, apart from `tension`, which may coexist with one (ADR-0028 d3).

An edge may carry `when` and `reason` words (`GovernanceEdgeWords`) [inspected].

**Semantics by operation** [verified by First Light A2 on `80f820fa`, with executed evidence per cell]:

| Relation | Activation cascade (a write) | In force at read | Context and governance reads | Effective graph |
| --- | --- | --- | --- | --- |
| `requires` | Activates the target as `selected` | No pull; an unmet target is **silent** | In-force targets only | Kept if both ends are in force; words dropped |
| `suggests` | Activates the target as `selected` (**soft becomes binding**) | — | A candidate, with its words | Words dropped |
| `refines` | Activates (hard) | **No narrowing**, no merge | Not walked | Kept; words dropped |
| `scope` | Activates | — | The root of `appliesThrough` | Kept |
| `instantiates` | Walked; a template is never selected | — | Not walked | Dropped (a template is not a node) |
| `enhances` | Activates the target | The enhancer is in force only while a target is | Annotated | Kept |
| `overrides` | Not followed | Hides an open target (`inactive`, reason `overridden`) | The target is out of force | **Never shown once applied** |
| `specializes_from` | Passes through to the parent's `requires` and `scope`; the parent is not selected | — | Governance filters out a parent that is out of force | Kept if the parent is in force |
| `vocabulary` | Ignored | — | One hop | Kept |
| `rejects` | Ignored | An anti-pattern in force **reads like guidance** | Not walked | Kept; words dropped |
| `tension` | Ignored | — | A `tensions` member | Kept **with** words and `reconciledBy` |
| `reconciles_tension` | Ignored | — | Through `reconciledBy` | Kept |
| `applies` | Ignored | — | Ignored | Kept; interpreted by no operation |
| `implemented_by` | — | — | — | Derived only; refused when authored |

**Structure** [verified by A2; inspected]. There are two walk engines:

- a generic `GraphWalk` driver, used only by the cascade;
- the action-context engine.

Read-time resolution is a separate fixed-point solver, every operation hard-codes its own relation set, and the
"hard relations" set is defined twice (for example `activations/domain/EffectiveSet.java`, `HARD_RELATIONS`). The
ADR-0082 migration (#636, #614) is converging them.

### D.4 Activation registry: identity, persistence and updates

- **Identity** [documented: ADR-0020; inspected: `activations/domain/ActivationId`]. A service-assigned activation
  id. Each activation has a `revision` (sha256) that works as an `ETag`, and writes take `If-Match`.
- **Persistence** [documented: delivery plan §1; inspected: `activations/domain/ActivationRepository`]. Each
  activation is stored as `<config-root>/activations/<id>/activation.json`. No service code reads a project's
  `activation.yaml`.
- **Authority** [documented]. ADR-0084: "The service's stored activation document is the authoritative active
  charter." Operationally, core's `.kittify/charter/activation.yaml` ledger is still the only owner in core, which
  does not call the service [inspected, core `c38b45f`: `src/kernel/activation_ledger_store.py:64`].
- **Updates** [documented: the contract]:
  - create (`POST /activations`) and replace (`PUT /activations/{id}`);
  - select and exclude per artifact (`PUT …/selections/{kind}/{id}`, `PUT …/exclusions/{kind}/{id}`);
  - apply a preset (`PUT …/presets/{presetId}`);
  - delete.

  A write cascades along the relations in D.3, and the stored document holds the cascaded targets in `selected`.
  It keeps no provenance of which entry was chosen and which was cascaded; that was ruled on 2026-10-31 (A1 G4).
- **No list of activations** [verified: rc.3, `GET /activations` answers `405`].
- **No actor or reason on a write; no history read** [verified by A1, G11].

**Example** [documented: `contracts/charter/examples/Activation.minimal.yaml`, abridged]:

```yaml
activationId: a-1
revision: sha256:3f1b2c4d5e6f708192a3b4c5d6e7f8091a2b3c4d5e6f708192a3b4c5d6e7f809
config:
  schemaVersion: 2
_links:
  self:              { href: /api/v1/activations/a-1 }
  artifacts:         { href: "/api/v1/activations/a-1/artifacts{?kind,state}", templated: true }
  edit:              { href: /api/v1/activations/a-1, method: PUT }
  select:            { href: "/api/v1/activations/a-1/selections/{kind}/{artifactId}", templated: true, method: PUT }
  exclude:           { href: "/api/v1/activations/a-1/exclusions/{kind}/{artifactId}", templated: true, method: PUT }
  apply-preset:      { href: "/api/v1/activations/a-1/presets/{presetId}", templated: true, method: PUT }
  graph:             { href: /api/v1/activations/a-1/graph }
  skipped:           { href: /api/v1/activations/a-1/skipped }
  tensions:          { href: /api/v1/activations/a-1/tensions }
  effective-context: { href: "/api/v1/activations/a-1/mission-types/{missionType}/actions/{action}/context{?depth}", templated: true }
```

**A refusal** [verified: rc.3, `POST /activations` with `{}`]:

```http
HTTP/1.1 422
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"title":"Activation invalid","status":422,"code":"activation_invalid",
 "detail":"The activation request body breaks its schema in 1 place(s).",
 "violations":[{"pointer":"/schemaVersion","code":"invalid_value",
   "detail":"The value at '/schemaVersion' must not be null."}]}
```

### D.5 In-force resolution

**The functions** [inspected]:

- `packs/domain/InForceResolution.resolve(MergedClosure, Edges, InForceRequest)` is static. Its Javadoc says it
  "reads only its arguments and changes nothing but the counts of a `WorkMeter`".
- `packs/domain/LayerMerge.attempt(…)` and `floorOf(…)` compute the merge and the required floor.
- `activations/domain/EffectiveSet.queryOf(ActivationDocument)` builds the question from the document alone:
  `selected`, `deactivated`, `languages` and the pins.
- `EffectiveSet.of(document, closure, merged, answered)` builds the effective set.

Neither `packs.domain` nor `activations.domain` imports Spring, `java.nio.file` or a clock.

**The ports** [inspected: `activations/application/EffectiveReadService.java`, 1,435 lines]. The service is wired
with two ports:

- `ActivationRepository`, the register, read through `find(id)`;
- `AvailablePacks`, which opens one consistent read of the closure through `ClosureQueries` and `ClosureView` over
  the filesystem store.

**Is resolution a pure function of the packs, the document and the question?** [interpreted, from the inspection]
At its core, yes. It could run as a library or a command-line tool, without the service; no such entry point exists
today. Four qualifications:

1. The input is the **stored, post-cascade** document, not the adopter's intent.
2. "Packs" means the **version the store holds**. A pin is part of the question, but only one version is held.
3. The session can **refuse**, for example `pack_unreadable` when a named pack is no longer configured, or when the
   work meter's budget runs out.
4. The cited reference, `governanceFingerprint`, is the **digest of the closure's files as held**. It is not a
   content-addressed name of the inputs.

**What an effective item carries** [documented: `EffectiveArtifact.yaml`; example `EffectiveArtifactRead.directive.yaml`]:

```yaml
activationId: a-1
revision: sha256:3f1b…f809
governanceFingerprint: sha256:9e8d…9e8d
kind: directive
artifactId: DIRECTIVE_010
packId: main
level: org          # built-in | org | project: the level of the winning copy
state: active       # in force or not
required: false     # part of the required floor (must-have items of governing presets)
policy: open        # mutability of its pack: open | extendable | locked
reason: selected    # why it has its state
_links:
  artifact: { href: /api/v1/packs/main/artifacts/directive/DIRECTIVE_010 }
```

```mermaid
sequenceDiagram
  participant C as Client
  participant E as EffectiveReadService
  participant R as ActivationRepository
  participant P as AvailablePacks / ClosureView
  participant D as Domain (LayerMerge, InForceResolution, EffectiveSet)
  C->>E: GET /activations/{id}/artifacts
  E->>R: find(id)
  R-->>E: StoredActivation (post-cascade document)
  E->>P: session(packIds) - one consistent read of the closure
  P-->>E: ClosureSnapshot, MergedSnapshot (or refusal pack_unreadable)
  E->>D: queryOf(document) -> InForceQuery
  E->>P: inForce(query)
  P->>D: InForceResolution.resolve(merged, edges, request)
  D-->>E: InForceAnswer
  E->>D: EffectiveSet.of(document, closure, merged, answer)
  D-->>E: items with level, state, required, policy, reason
  E-->>C: 200, ETag, governanceFingerprint (or problem+json)
```

### D.6 Contextual and action-specific traversal

- **Read** [documented]: `GET /activations/{id}/mission-types/{missionType}/actions/{action}/context{?depth}`. It
  answers the artifacts that apply to one action, with `appliesThrough` (action, mission type or project), and the
  `tensions` in force. The prompt read is `…/prompt`. *Corrected 2026-12-12, from the code and an experiment:* the
  HTTP context does **not** carry `relation`, `via` or `hops`. The walk computes them and `ClosureViewSession.contextOf`
  drops them; DIV-105's fields belong to the offering walk, which no HTTP operation exposes.
- **"Context" is the mission type and action.** The other inputs are the activation's selections and its language
  filter. No other environmental force is an input [inspected: `EffectiveSet.queryOf`].
- **Applicability** [verified by First Light A1, G9; documented]:
  - the only structured filter is `applies_to_languages` (with `framework` on profile selection, ADR-0078 d1). It is
    evaluated in in-force resolution from the activation's `languages`. *Added 2026-12-12:* locked and required-floor
    items bypass it (`InForceResolution.java:166-180, 350-362`);
  - an edge's `when` is prose, accepted, and evaluated by no read;
  - a node with no action in the graph answers `404 action_not_found` (DIV-101).
- **Cost** [verified by A1, G12]. An action context of 71 artifacts took 71 more reads, about 20 s, to fetch their
  text. There is no batch read and no embed.

### D.7 Profile resolution

Selection is deterministic and documented in ADR-0032 d3 and ADR-0078 d2. *Corrected 2026-12-12:* the contract and
the code have ten steps, not the five first summarized here:

1. `generic` is refused, and `operator` never falls back;
2. a role pin keeps the pinned profile and its specializations;
3. a human-performed profile stays only for `operator`, or when pinned;
4. role fit: primary or alt-role;
5. environment fit (`language`, `framework`), judged only for a specialization whose `specializes_from` parent is in
   force;
6. tier: primary beats alt;
7. the longest in-force specialization chain;
8. `routing-priority`;
9. ties are all returned;
10. otherwise the declared fallback, or else not found.

Role pins in `policy.yaml` `role_pins` are tighten-only. `performer: agent | human` marks a human-only role.

The reads are [documented]:

- `GET …/roles/{role}/profile-selection`;
- `GET …/mission-types/{mt}/actions/{action}/profile-selection`;
- the effective profile, which is merged first and then inherited (ADR-0078 d6).

An enhancement that would drop fields is refused (`500 profile_enhancement_drops_field` at read, `422` at
registration). That is promise `PR-CHARTER-REFUSAL-001`, wired.

### D.8 Revision handling and provenance

All [documented: ADR-0085; verified by A1, G5 and G6]:

- **Live by default.** A new version of a pack changes every activation that names it without a version, from the
  next answer.
- **The pin is not held.** The service holds one version of each pack. Create through `POST` with an unheld pin
  refuses `422 activation_invalid` (`version_not_held`). Every other write drops the pin into `droppedPins`. Reads
  report it in `pinNotHeld`.
- **The outdated notice is not built** (ADR-0085 d3, ADR-0033 d8).
- **The signals** are `ETag`, `governanceFingerprint`, `notices.activationsAffected` on a registration, and
  `pinNotHeld`. They say *that* something changed, not *what*. `activationsAffected` is empty for a content-only
  change (A1 G5).
- **Provenance.** The version history keeps a version-to-revision map "for label reuse only" (ADR-0081 d9), so a
  replaced version's content cannot be retrieved. A cited fingerprint cannot be resolved back to its guidance
  (ADR-0085 d5: "a gap against the stated goal"). Activations with different in-force sets can share one
  fingerprint, because it digests the closure's packs (A2).

### D.9 Normative force and enforcement

**What exists** [documented and inspected]:

- `directive.enforcement`: `required`, `lenient-adherence` or `advisory` (`Directive.yaml`). It is a **field of the
  directive body only**. It is not on the effective envelope and does not take part in resolution.
- `required` on effective items, the preset floor: in force even under an allow list that omits it (DIV-201).
  Denying it is refused `409` (DIV-204).
- `policy` (mutability), set at the pack level: `open`, `extendable` or `locked`. A lock cannot be relaxed by a
  lower level, under "tighten, never loosen".
- `anti-pattern.severity`: `smell`, `severe` (should block review) or `breaking` (must block), in
  `contracts/packs/schemas/anti-pattern.schema.json`. Anti-patterns are not served as reads (A1 G16), and one in
  force reads like guidance (A2 D9).
- Guards (ADR-0054): enforced checks implemented by executable assets. The runner is core's (#340), so none is
  built in Charter.
- The routing recommendation is advisory only (ADR-0080 d4).

**What does not exist** [interpreted]:

- a uniform statement of force per item ("binds" or "advises");
- a "not established" answer state;
- a separation between suitability and obligation.

Batch 2 keeps "D-C: normative force, contextual preferences and requester discretion" open for design.

### D.10 Independent deployment

**Verified on 2026-12-12 by this session** with the released `service-v0.1.0-rc.3` jar, whose sha256 was checked
against the release asset. The run used Temurin 25.0.5, an empty configuration root, `env -i`, loopback, port 0,
and a token from a mode-600 file:

- It started in about 6 s.
- `/api/v1/info` answered `200`:
  `{"contractVersion":"0.2.0-SNAPSHOT","serviceVersion":"0.1.0-rc.3","worktree":"af604f58d39fbee6","sourceFingerprint":"sha256:8091…","_links":{…}}`.
- `/offering` and `/offering/kinds` answered `200` with the token. Without it, every path answered `401`.
- `/offering` held no packs: the service ships no content.
- `POST /activations` with `{}` answered `422` as problem+json (D.4).

**Released binaries** for rc.3 [inspected]: the jar, native Linux x64 and arm64, macOS arm64, Windows x64, and
`pack-check` (the predecessor of `pack-doctor`). The `service-native` nightly is green.

**The supported arrangements today** [documented]:

- one daemon per worktree, started by core (ADR-0011). Core has not built it: `launchable=False` at `c38b45f`;
- one service per person, as a First Light exception (open question 34).

The Architect endorsed independent deployment on 2026-12-12, so ADR-0011's "started by core" is to be amended. No
start script exists yet (M1). The First Light launch needs about eleven flags:

```text
--configRootLocation=<root>  --server.address=127.0.0.1  --server.port=0
--spring.config.location=classpath:/application.yaml
--charter.registration.enabled=true  --charter.registration.staging-dir=<staging>
--charter.pack-sources.filesystem.enabled=true  --charter.pack-sources.filesystem.root=<packs-src>
env: CHARTER_WORKTREE_TOKEN=<token>   (launched under env -i with HOME, PATH, LANG=C.UTF-8, TZ=UTC)
```

**The released contract version** is a `-SNAPSHOT`. ADR-0046 allows that for a pre-release, but a consumer cannot
pin a contract from `/info`.

### D.11 Core dependencies and integration mechanisms

**In core, at `c38b45f`** [inspected]:

- **There is no HTTP path to the service.** No generated client, no vendored charter contract, no routing proxy, no
  toggle and no shadow mode. `charter.offering.api` exports 12 hand-written Python symbols, and its census
  calls them "transitional".
- `CHARTER_SERVICE` is recorded with `launchable=False`. The launcher serves only the write service.
- Core's activation ledger, `.kittify/charter/activation.yaml`, is the operational owner.
- Core's roadmap (2026-12-10) says "Nothing that requires integrating the Charter service … gates 4.0.0". The
  Charter-service issues moved to "5.0 successor architecture" on 2026-12-11.
- Core is at strangler stage 1, "Callers move onto the seam".

**In Charter, mechanisms that came from core** [inspected]:

| Mechanism | Where | Disposition |
| --- | --- | --- |
| Worktree identity on the wire: the `Charter-Worktree` header, `ServiceInfo.worktree`, `CHARTER_WORKTREE_TOKEN`, `charter.worktree-id` | 22 main source files (`WorktreeToken`, `WorktreeGuard`) | #127 renames them to `Charter-Instance` and `instance`, with a scoped bearer. Authorized 2026-12-12 "subject to compatibility assessment" |
| The source fingerprint digests `.kittify/config.yaml` and `charter.yaml` when `charter.project-config-dir` is set | `packs/infra/storage/ProjectConfigSources.java` (`FILES = List.of("config.yaml", "charter.yaml")`) | #127: the fingerprint covers pack files only |
| One daemon per worktree, started by core | ADR-0011, `service-lifecycle.md`, #70 | Overtaken by the 2026-12-12 endorsement; the amendment is to be written |
| Strangler and conformance framing | ADR-0008, ADR-0010, ADR-0016, ADR-0021; a divergence register phrased as "core does X, Charter does Y"; #14, #69, #74, #76 | Becomes consumer-side adoption alternatives |
| Founding pages and README status ("bootstrap, first code") | `context/problem.md`, `context/product.md`, `README.md` | Authorized as "Correction of demonstrably outdated Charter documentation" |
| Charter's own repository governance runs through the core CLI | `.kittify/charter/`; #702 | The core CLI 4.0.0rc9 rejects Charter's canonical pack schema (`depends_on`, `edges.*.when`) |

**Counterweight** [inspected]:

- no `@contract` scenario assumes core CLI behavior that this session found;
- the pack model has no legacy readers;
- the service reads no core file *as governance*.

The residue is at the edges (identity, freshness, lifecycle, documentation), not in the model.

---

## Part 1 question: what Charter's representation preserves

The question is what in Charter's representation preserves favourable and unfavourable circumstances, enabling and
resisting forces, benefits and disadvantages, rationale and trade-offs, and relationships. The answer is drawn
from existing findings and a reading of the contract's schemas [documented and inspected]; no Open-Packs content
was reviewed for this table.

| Aspect | Carried by the representation | Served, and used in resolution? |
| --- | --- | --- |
| **Favourable and unfavourable circumstances** | `when` on a graph edge, as prose. `applies_to_languages` on tactics and styleguides (structured). `framework` and `language` filters on profile selection. A profile's context descriptor | `applies_to_languages` and the profile filters are evaluated. Edge `when` is **accepted and never served** on references or the graph, and never evaluated (A1 G3, G9). It is served only on governance reads (`GovernanceEdgeWords`) and on tensions |
| **Enabling and resisting forces** | No dedicated field. Closest: `tactic.failureModes`, anti-patterns (`description`, `bad_example`, `good_example`, `severity`), `rejects` edges | Failure modes are served as artifact text. Anti-patterns are **not served** as a read kind, and `rejects` targets are dead links (A1 G16) |
| **Intended benefits and disadvantages** | `directive.intent`, `tactic.purpose`, `paradigm.summary` and `principles`, `styleguide.principles` and `patterns` (with `goodExample` and `badExample`). The designed `impacts` per-value list (strength plus required rationale) is **not built**: schemas refuse it, and 0 of 729 artifacts carry it | Served as text. Not used in resolution |
| **Rationale and trade-offs** | Edge `reason` (prose). `tension` between two rules with `when`, `reason` and `reconciledBy`. `reconciles_tension`. `directive.validationCriteria` and `explicitAllowances`. Required rationale is designed for values (ADR-0014 D-5) | `tension` is **built and served**, with its words, on the graph, the action context and the tensions read. Edge `reason` follows the same pattern as `when` |
| **Relationships with other artifacts** | 14 relation types (D.3), authored only in graph documents | Served on references, the graph and contexts; interpreted per operation, with the losses in D.3 (words dropped, `refines` not narrowing, `suggests` becoming binding, `applies` uninterpreted) |
| **Normative force** | `directive.enforcement`; preset `required`; `policy` (open, extendable, locked); anti-pattern `severity` | `required` and locks are enforced in resolution. `enforcement` is not. There is no per-item "binds or advises" (D.9) |

[interpreted] The representation has **places** for circumstances, rationale and trade-offs, mostly as prose on
edges and artifacts. Most of them are not *exposed* where an actor resolves guidance, and none of them is a
structured applicability condition apart from language and framework. This fits the Architect's hypothesis in batch
2, §5, as a matter of representation and exposure. Whether the **content** carries the material is an Open-Packs
question. The relayed content review found 47 of 63 directives `required`, mostly without `explicit_allowances`,
which suggests that authors may express force where circumstances would serve. That is an untested hypothesis.

Under the deterministic boundary, Charter could:

- serve the words it already holds;
- evaluate *explicit* applicability conditions;
- report force and unmet requirements.

It must not judge suitability. That stays with the actors.

---

## G. Engineering and assurance findings (Charter)

### G.1 Defects

| Defect | Severity (repository scale) | Evidence | Tracked |
| --- | --- | --- | --- |
| Two org packs with colliding ids both register, then their reads answer `500` with an empty body and no code | HIGH if it reproduces (a contract and error-shape risk) | First Light A2, OBS 07 [verified there, not reproduced here]. A further `500 pack_sibling_conflict` on an unrelated pack's `references` read is a hypothesis | Not filed. Reproduction authorized 2026-12-12 |
| Dependency verification does not cover the Gradle wrapper (no `distributionSha256Sum`), signatures (`verify-signatures=false`) or `npx` tools | HIGH (PROJECT_002, "no unverified dependency") | #701 [documented]. The settings are as described in the issue; this session did not re-check them | #701; authorized 2026-12-12 |
| An unmet `requires` is silent on every read | MEDIUM (it contradicts Charter's own "a failure to produce it is reported") | A2 D4 [verified there] | Not filed (First Light OP-2) |
| A `suggests` reached by a cascade is written as `selected`; a selection keeps no provenance | MEDIUM (semantic) | A2 D1 [verified there] | Not filed (OP-3) |
| `getPack` and `getPackDocument` answer `404 pack_not_found` for a configured built-in pack | LOW to MEDIUM | A1 G13 [verified there] | Not filed (OP-7) |
| An unheld pin is dropped silently on the next non-create write | MEDIUM (against ADR-0085 d2) | A1 G6 [verified there] | Named in ADR-0085 as a gap |
| Documentation contradicts accepted ADR-0084 and ADR-0085: the glossary "Active charter" (`site/.contextive/definitions.yaml`: "The project's local `activation.yaml` is the source of truth"), journeys 01 and 09, open question 35 still "Open" | MEDIUM | [inspected] | Authorized 2026-12-12 |
| Smaller open bugs: #601 (the closure judge sees a pack read before the lock), #675 (hash-ordered pack named in a refusal), #676 (a reference dropped in `referencesAfter`), #679 (`takeSlot` can refuse `503` while a slot is free), #477 (the round trip refuses an `impacts` edge strength) | LOW to MEDIUM | [documented: issues] | Open |
| SonarCloud security D and reliability E | MEDIUM | #463 [documented] | Open |
| A change outside every CI concern group passes the gate with no check | MEDIUM | #696 [documented] | Open |

### G.2 The rc.3 run and the test results

- **rc.3 standalone run**: see D.10 [verified, 2026-12-12].
- **Targeted tests**: `./gradlew :kernel:test :activations:test :pack-validation:test` at `914d0e6`, Temurin
  25.0.5+8, cold cache. BUILD SUCCESSFUL in 8 min 54 s:

  | Module | Tests | Failures | Errors | Skipped |
  | --- | --- | --- | --- | --- |
  | `kernel` | 3,133 | 0 | 0 | 0 |
  | `activations` | 1,103 | 0 | 0 | 0 |
  | `pack-validation` | 517 | 0 | 0 | 1 |

  This establishes that these three modules are green in a fresh environment [verified]. It does not cover `packs`
  (the largest module), the edge modules, the contract scenarios, the whole-pack round trip or the style gates, so
  it is not `verifyAll`.
- **CI on `main`** [inspected: GitHub Actions run list]. The nightly runs at `914d0e6` and `174a072` were all green:
  CPU-time budgets, Sonar (report-only), `service-native` and docs. The weekly mutation run was green on
  2026-12-07. "Docs site" failed on two pushes (12-05, 12-08) and passed on 12-11. No service code has changed
  since `acb4b14` (2026-11-28); the 31 commits after it are documentation and records.

### G.3 Supported arrangements

All [documented]:

- **Deployment:** per worktree under core, not built in core; per person for First Light. Independent deployment
  is now endorsed.
- **Pack sources:** archive, filesystem and git, each off by default.
- **Auth:** one bearer token per instance, unscoped. A read-only consumer holds write power (A1 G17); #127 adds
  scopes.
- **Platforms:** jar on Java 25; native Linux, macOS arm64 and Windows binaries in rc.3. macOS was not exercised
  by First Light or this session.
- **Content:** Charter tests only its own example packs (ADR-0070). Open-packs proves its content with
  `pack-doctor`, against a pinned Charter **commit**, because no release carries `pack-doctor` yet.

### G.4 Guarantees and their conditions

| Guarantee | Holds when | Assurance |
| --- | --- | --- |
| The service honors its OpenAPI contract | `verifyAll` is green (the required `CI gate / gate` check) | Contract lint, the breaking-change check, `@contract` scenarios [documented] |
| Pack YAML round-trips without loss of meaning (ADR-0036) | Over Charter's example packs (ADR-0070) | The whole-pack round trip in `verifyAll`. Open-packs content is proven by open-packs, not here [documented] |
| No unverified dependency (PROJECT_002) | Maven artifacts: strict sha256 | **Not** the wrapper, signatures or `npx` tools (#701) |
| Refusal is explicit, as problem+json with a stable code | For invalid content and documents | Scenarios [documented]; rc.3 run [verified]. **Counterexample:** the empty-body `500` of G.1 |
| A failure to produce the answer is reported (Charter's purpose) | For unreadable packs and missing activations | **Not** for an unmet `requires` (G.1) |
| Fail closed | A bad file refuses the whole offering, which is limitation 2 (open question 36) | [documented]; First Light smoke control [verified there] |
| The architectural boundaries hold | ArchUnit gate | [documented] |
| The semantic guarantees (relation meaning across operations) | — | **No oracle exists** (A2) |

### G.5 The 110 open issues, classified

Issues were read on 2026-12-12: 110 open, 0 open pull requests. The classes are the supplementary commission's
(§4.3), and each issue's class is this session's judgement [interpreted]. Most were judged from their titles,
about fifteen from their bodies. Each issue is counted once. The 2026-12-12 authorizations are marked †.

| Class | Count | Issues |
| --- | --- | --- |
| **A. Necessary, and can be done in Charter alone** | 47 | Integrity and correctness: #701†, #51, #463, #601, #675, #676, #679, #477, #696. Decalcification and access: #127†. Usability: #207, #211, #212, #214, #230, #416. Release: #45, #468, #549, #632, #196. Semantics and structure: #614, #636, #397, #519, #518, #426, #404. Model hygiene: #178, #130, #133, #433, #417. Assurance: #68, #15, #645. Maintenance: #49, #50, #52, #197, #205, #596, #530, #531, #657, #543, #61 |
| **B. Requires architectural clarification** | 24 | Force and policy: #516, #55. Values and creeds: #16, #17, #18, #19, #20, #22, #82, #152. Applicability, tools, trust: #163, #40, #157. Mission-type depth: #164, #434, #513, #528. #685 (awaiting the Architect). #73 (notice semantics). #349 (depends on the deployment mode). Hosting: #226, #234. Provenance: #143, #158 |
| **C. Depends on another capability** | 24 | Core as consumer: #13, #332, #333, #334, #335, #336, #337, #338, #339, #340, #341, #342, #343, #361, #452, #306, #702. A first consumer chosen: #217, #219, #220, #221, #222, #223, #225 |
| **D. Obsolete or disproportionate today** | 11 | #6, #142 (delivered epics); #14 (read shadow against Python); #36 (stale review follow-ups); #494 (the nightly runs are already green); #128 (contract 1.0, excluded from Wayfinder's roadmap); #396 (multi-replica); #159 (accreditation server); #151 (benchmark pipeline); #21, #23 (perturbation probe; matrix and ranking) |
| **E. Would introduce historical constraints** | 4 | #69 (a per-operation switch in core as *the* integration); #70 (core starts the service per worktree); #74, #76 (strangler stages 3 and 4) |

Four issues counted in class C carry the same risk as class E:

- #452's alternative of "a translation at the seam", which would carry core's legacy pack layout into Charter. The
  recommendation is that core writes the canonical pack.
- #335, #336 and #337, which are core-internal migrations.

Work not tracked by any issue:

- M1 and M2;
- the collision defect (†);
- the journey qualification (†);
- the documentation corrections (†).

### G.6 What was reproduced, inspected or interpreted

| Finding | Basis |
| --- | --- |
| The standalone start; auth `401`; problem+json; empty offering; no list of activations | **Reproduced** by this session (rc.3, 2026-12-12) |
| Three modules green at `914d0e6` | **Reproduced** by this session |
| The relation semantics matrix; the silent unmet `requires`; `suggests` becoming binding; the colliding-id `500`; pins dropped; 71 reads for one context; built-in `404` | **Verified by First Light** (2026-12-07, at `80f820fa`), recorded with evidence files. **Not re-run** here |
| Pure resolution core; ports; worktree residue; `ProjectConfigSources`; `enforcement` only on the directive; no AI dependency | **Inspected** by this session |
| Core has no HTTP path; core's ledger is the operational owner; 4.0 deferral | **Inspected** by a subagent of this session in core `c38b45f`, not spot-checked line by line |
| Wayfinder alignment (selection versus activation, revision uptake, combination rules, three-state answers) | **Inspected** by a subagent; two claims spot-checked by this session (Wayfinder's statement on revision uptake, Decided 8 December, and its "nothing selected" options) |
| Issue classification; priorities; residue dispositions; the Part 1 answer | **Interpreted** |

### G.7 Counterexamples to the hypotheses

1. **"Charter was designed independently of core"** (supplementary commission §2.1). Partly contradicted. Its
   founding pages, its first ADRs (0001, 0008, 0010, 0011, 0016, 0021) and its acceptance promises are a
   core-extraction design. Independence came from the rulings of 2026-10-20 and 2026-10-28.
2. **"Independent development may explain Charter's manageable structure"** (§2.1). Mixed:
   - the slices and the ArchUnit gate hold;
   - `packs` is 63% of the main code;
   - seven classes exceed 1,000 lines;
   - `packs.infra.storage` held 51% of the hotspot score on 2026-11-25;
   - there are 85 decision records and a heavy process charter.

   The debt is concentrated, not spread.
3. **"Integration would import core's constraints into Charter."** Partly. The *model* shows no core residue, but
   the *edges* already carry some (D.11). The risk is live mainly in #69, #70, #74, #76 and #452's seam-translation
   option.
4. **"Pattern-library material is absent"** (batch 2, §5). Partly contradicted for representation:
   - `tension` with `when`, `reason` and `reconciledBy` is built and served;
   - tactics carry `failureModes`;
   - styleguides and anti-patterns carry good and bad examples.

   The hypothesis is supported for exposure and structure: edge `when` and `reason` are not served, applicability
   is prose, and anti-patterns are not served.
5. **First Light's rc.3-against-`main` question** (applied overrides missing from the graph). It resolved as
   identical on both builds, an intended rule with an undocumented consequence (A2 D6). It is not a regression.
6. **This session's own first triage** framed #702, #332 to #343, #452 and ADR-0011 against core. The extended
   triage re-read them with core as a consumer (classes C and E above).

### G.8 Limits of this section

- Most First Light findings are quoted from its recorded runs at `80f820fa` and were not re-run at `914d0e6`. No
  service code changed between those two commits, but that does not prove the behavior is identical.
- The issue classification is a judgement made largely from titles.
- No Open-Packs repository content was read by this session.
- Core and Wayfinder were read by in-session subagents. They are independent of this session's context, not of its
  framing.
- macOS was not exercised. `verifyAll` was not run.
