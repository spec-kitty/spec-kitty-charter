---
title: "ADR-0089: The mission type references its work-package lifecycle"
description: "Accepted 2026-12-18. A mission type references its executable work-package lifecycle; steps declare the moves they perform and their completion over its states; submachine goes."
doc_status: active
updated: 2026-12-18T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-18'
type: ADR
kind: ADR
related:
  - adr/0044-mission-types-consolidated-into-one-sanitized-shape
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0066-a-step-enhancement-may-contribute-prompt-fragments
  - adr/0048-pack-composition-and-the-named-packs-split
  - architecture/logical-model
audience:
  - profile: pack-author
    guidance_text: Read this for where a mission type names its work-package lifecycle, how a step says what it does to work packages, and how rework is declared.
  - profile: charter-service-contributor
    guidance_text: Read this before building the lifecycle reference, the cross-pack lifecycle and guard references, or the read that serves resolved lifecycles.
  - profile: core-maintainer
    guidance_text: Read this for the definition a governed executor obtains from the charter, and what the charter no longer ties to the events provider.
---

<!-- cspell:ignore fulfilment -->

# ADR-0089: The mission type references its work-package lifecycle

## Status

**Accepted**, 2026-12-18. Decider: Stijn Dejongh (operator). Proposed 2026-12-17 on
[#798](https://github.com/open-kitty/spec-kitty-charter/pull/798). The operator accepted it "with the recommended
defaults", relayed by the dispatching session and confirmed to the landing session on
[#798](https://github.com/open-kitty/spec-kitty-charter/pull/798). Open questions 1, 2 and 6 are ruled at their
recommended defaults. Questions 3, 4 and 5 had no recommended default and stay open. Question 7 is resolved by the
operator's direction of 18 December (decision 6), which overrides the default the first draft recommended (guards on
a step's declared moves). It turns into Charter decisions the direction ratified on 17 December 2026 for Operation Event Horizon
(the intended architecture adopting Event Horizon's options B and C, its responsibility allocation and its further
dispositions), and the rulings of the same day on executable lifecycles, which agree D-1b. Both are recorded on
Wayfinder's `main` ([wayfinder#71](https://github.com/open-kitty/wayfinder/pull/71), landed) and gathered there in
Wayfinder's [ADR-0008](https://github.com/open-kitty/wayfinder/blob/main/docs/adr/0008-operational-coordination-decides-transitions-and-events-records-them.md),
"Operational coordination decides transitions; Events records them", which is Proposed. It takes the items L-1 to L-6 of
[open-packs#412](https://github.com/open-kitty/open-packs/issues/412#issuecomment-7818904671), section 4. Where a
mission type's added guards live (open question 7) follows the operator's direction of 18 December 2026 (decision 6).

It **supersedes in part**
[ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decisions 18 and 21, **amends**
decision 10 and qualifies decisions 1 and 19, **replaces** [ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/)
decision 19, **moves** [ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/) decision
10, **amends** [ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/) decision 3 (by annotation;
the table rows come with the schema work), and **restates** the target of the `add_lifecycle_guards` field of
[ADR-0066](/adr/0066-a-step-enhancement-may-contribute-prompt-fragments/)'s annotation of 2026-11-09. Each of those
records carries an **Amendment 2026-12-17** under its Status that points here, in force since this record's acceptance
on 2026-12-18; its original text stands.

## Context

- **The direction is settled elsewhere and is not reopened here.**
  - The research disposition's D-1: "A Mission Type specifies or references its applicable Work Package lifecycle
    definitions. Lifecycle definitions may constitute independently reusable intellectual material. Mission-level
    progression and Work Package progression need not share an identical state machine." Additional disposition 1:
    "Reusable lifecycle definitions are preferred."
  - The intended architecture's cover note: "Charter provides the applicable executable definitions", and operational
    coordination, currently Core, interprets, evaluates and executes transitions. D-1b, agreed in the rulings on
    executable lifecycles of 17 December: "Mission Types specify or reference executable lifecycle definitions.
    Operational coordination interprets them, including transitions, guards, actions and applicable verification.
    Charter supplies the applicable definition in governed operation. Ungoverned operation supplies a definition
    explicitly, through the same executor boundary." This decides the question Wayfinder's ADR-0007 left open (its
    "Not decided here"); Wayfinder's ADR-0008 (Proposed) gathers it. The same rulings favour declared
    terminal outcomes over a universal liveness rule, keep Work Package decomposition contextual, and defer progression
    facts, override representations, and continuity and projection contracts.
  - One executor serves governed and ungoverned operation: a governed project obtains its definition through Charter,
    an ungoverned one is supplied a definition explicitly (Wayfinder ADR-0007, D-1a).
  - Events records facts, never legality, guards or adjudication (D-2, D-3; additional disposition 3). "Events does
    not consult Charter to accept a progression fact, and Charter does not depend on Events" (the intended
    architecture, "Collaboration, not duplicated authority"). "Neither Charter, Core nor Events owns a mandatory
    universal lane vocabulary" (additional disposition 4; D-4).
- **Wayfinder's domain model.** "A Work Package outlives its attempts. It may exist before it is allocated or begun"
  (`work-packages-and-execution.md`). After non-acceptance comes a further attempt at the same Work Package, a changed
  Work Package, or abandonment; rework is a further attempt, not new work. A Work Package ends complete or abandoned.
  "Termination does not establish fulfilment" (`guarantees.md`, I-01). Mission Types are reusable coordination
  recipes, so dividing work into Work Packages is contextual, not universal (`undertakings-and-coordination.md`).
- **Where Charter's records disagree** (open-packs#412, section 4):
  - L-1. A mission type cannot name a work-package lifecycle at all. ADR-0044 makes the mission-type file closed at
    every level, so a new field is a decision-record change.
  - L-2. ADR-0050 decision 18 and ADR-0053 decision 19 hold the lifecycle as a submachine state of a step
    (`submachine: {lifecycle, per: work_package, add_guards?}`), so a Work Package's lifetime is bounded by the step
    that holds it. That contradicts "a Work Package outlives its attempts". Charter knows of no case that needs a
    step-scoped Work Package lifecycle: decision 18 put the lifecycle on the step for the statechart form, and its
    "lighter lifecycle" choice is per type.
  - L-3. ADR-0050 decision 10 gives a Mission-level `review -> implement` back-edge as its example of rework.
  - L-4. ADR-0050 decision 21 ties lifecycle states to the events provider's `Lane` enum; Charter issue
    [#338](https://github.com/open-kitty/spec-kitty-charter/issues/338) repeats it.
  - L-5. A cross-pack `<pack>::guard:<id>` reference is refused today (`ReferenceClosure`), and no lifecycle can be
    referenced at all (L-1), so a pack cannot reuse foundation's lifecycle or guards.
  - L-6. The service serves no read of a lifecycle, a guard or a mission type with its lifecycle, so a governed
    executor cannot obtain the definition from Charter.
- **Nothing of the step-held shape is built.** `mission-type.schema.json` has no `transitions`, `submachine` or
  `add_guards`; the `lifecycle` and `guard` schemas and their closure checks are built. Changing course costs no built
  field.

## Decision

<!-- markdownlint-disable MD029 -->
<!-- Decisions are numbered so they can be cited by number. -->
### The reference (L-1)

1. **A mission type may reference one work-package lifecycle**, with a top-level field beside `steps`, proposed
   `work_package_lifecycle: {lifecycle: <lifecycle reference>, add_guards?}` (`add_guards` is decision 6). The
   reference is the lifecycle's bare id within the pack, or `<pack>::lifecycle:<id>` across packs (decision 10), as a
   guard entry's `ref` names a guard today.
2. **Absent means the mission has no work-package lifecycle.** It does not mean a default lifecycle: Charter defines
   none. A client's built-in machine is an interim arrangement of that client (the intended architecture, "Interim
   arrangement"; Event Horizon D-7), not a contract default. Whether a mission type divides its work into Work
   Packages is its authors' choice; the field is optional because that choice is contextual.
3. **Work Package progression is a progression of its own**, beside the Mission-level progression of `steps`. Its
   instances belong to the Mission, one per Work Package, and last from the Work Package's creation until a terminal
   state of the lifecycle, whatever steps run meanwhile. A step does not hold, start or end them.

### Steps and Work Packages (L-2)

4. **A step declares the Work Package moves it performs**, proposed `work_package_moves`: a list of
   `{transition: {from, to}}`. `from` and `to` are single states of the referenced lifecycle, and the move covers
   every lifecycle edge from `from` to `to` once `"*"` and `from` lists are expanded (ADR-0050 decision 17, as
   amended), whatever its event. A move carries no guards (decision 6). Implementation and review stay separate steps concerning the same Work
   Package; each declares its own moves. The declaration says which activity performs a move. It does not make the
   move legal (the lifecycle and its guards do), and it bounds no Work Package's lifetime.
5. **A step's completion may be stated over Work Package states**, proposed
   `completes_when: {work_packages_in: [<state>, ...]}`: the step may be left only while every Work Package of the
   Mission is in one of the listed states. It guards every Mission-level transition out of the step, as a blocking
   expected output does (ADR-0050 decision 13). This replaces ADR-0050 decision 18's "the step's exit guard may
   require every instance to be in a terminal state"; the states need not be terminal. It holds while the Mission
   has no Work Package; a type that needs at least one says so with a blocking expected output of an earlier step
   (open question 6, ruled).
6. **Guards attach to transitions.** The operator's direction of 18 December 2026, relayed by the dispatching
   session: "Intuitively: guards attach to transitions, checking whether the transition is legal / desirable." So
   `add_guards` moves onto the lifecycle reference, not onto the step:
   `work_package_lifecycle.add_guards: [{transition: {from, to}, guard: [{ref, config?, blocking?}]}]`, the entry
   shape ADR-0054 decision 10 (as amended) ruled for `submachine.add_guards`. Each entry adds guards to the
   lifecycle edges from `from` to `to` (single states, expanded as in decision 4; `"*"` is not an entry value, so
   an edge from every state takes one entry per source state), for this mission type only and add-only; it never
   removes a guard. Entries on the same edge combine. Any edge of the lifecycle can be guarded, whether or not a step
   declares it as a move (a move to `blocked`, which no activity performs, for example). A step's declared moves
   carry no guards. (Its `completes_when` stays a condition on the step's own
   Mission-level transitions, decision 5.)
   - A step enhancement's `add_lifecycle_guards` (ADR-0066, annotation of 2026-11-09) keeps the same entry shape: it
     adds guards to edges of the lifecycle its target step's mission type references, for the whole mission type,
     add-only. The target step only addresses the mission type; the guards do not depend on that step running or on
     its moves. Whether the field belongs on an enhancement of the mission type's lifecycle reference instead is
     left to [#434](https://github.com/open-kitty/spec-kitty-charter/issues/434). An enhancement cannot declare a
     move: which activity performs a move is the base step's declaration.
   - The definition supplies the guards; operational coordination evaluates them when it decides a transition
     (ADR-0050 decision 2); Events records the outcome and never evaluates a guard or adjudicates a transition.
7. **`submachine` is replaced outright**, with `per: work_package` and `submachine.add_guards`. No alias, no reader
   of the old shape (the charter's canonical-model rule). The charter refuses:
   - a step that declares `work_package_moves` or `completes_when` in a mission type with no
     `work_package_lifecycle`;
   - a `work_package_lifecycle` that resolves to no lifecycle;
   - a move whose `from` or `to` is not a state of the referenced lifecycle, or between which it declares no edge,
     and a move a step declares twice;
   - a `completes_when` state the lifecycle does not declare, and an empty `work_packages_in`;
   - an `add_guards` or `add_lifecycle_guards` entry whose `from` or `to` is not a state of the lifecycle, or
     between which it declares no edge;
   - an `add_lifecycle_guards` whose target step's mission type has no `work_package_lifecycle`. This is judged when
     the enhancement and its target are composed, not when the enhancing pack registers alone.

   The refusal codes are the schema work's.

### Rework (L-3)

8. **The work-package lifecycle governs rework.** When a contribution is not accepted, the Work Package may go along
   a transition of its lifecycle to rework (in the shipped lifecycle, `changes_requested` returns it to
   `in_progress`): a further attempt at the same Work Package, which operational coordination establishes and
   Events records, not new work and not a
   Mission-level return. A changed Work Package or abandonment remain possible. A mission type declares a
   Mission-level back-edge (ADR-0050 decision 10) only where the Mission's own progression returns to an earlier step.

### No shared lane vocabulary (L-4)

9. **A lifecycle's state ids and event names are the authored definition's own.** The charter ties them to no events
   provider's vocabulary and checks them against none. The shipped work-package lifecycle keeps its current state
   names because they are the software-development recipe's configuration, not because a provider requires them.
   That a client cannot run other names today is that client's interim limitation (Event Horizon found RC9 refuses a
   custom transition in Core), not a charter rule.

### Cross-pack references (L-5)

10. **Lifecycle and guard references may cross packs**, as every reference may (ADR-0053 decision 7): a mission
    type's `work_package_lifecycle`, a lifecycle transition's guard entry, an `add_guards` entry and a step
    enhancement's `add_lifecycle_guards` entry may name
    `<pack>::lifecycle:<id>` or `<pack>::guard:<id>`. Each resolves through the *referring* artifact's own
    `depends_on` closure, with the refusals ADR-0053 decision 7 already names (`pack_reference_unqualified`,
    `pack_reference_pack_missing`, `pack_reference_artifact_missing`). An enhancement's guard references resolve in
    the enhancing pack's closure, which may differ from the mission type's. A lifecycle in another pack resolves its own
    guard references in its own pack's closure. A cross-pack guard's asset stays pinned by the pack (ADR-0054 decision
    11). Lifecycles and guards stay in force with their pack, as today; whether a reference brings them into force is
    the closure work's question, not decided here.

### The read (L-6)

11. **The charter serves the complete definition a governed executor interprets.** A mission-type read, on the pack
    and on the activation (the applicable definition), embeds or links everything the executor must interpret:
    - the steps with their Mission-level transitions, guards and actions, `work_package_moves` and `completes_when`;
    - the resolved work-package lifecycle: states, transitions, guards and actions (ADR-0050 decisions 15 and 17), with the
      mission type's `add_guards`;
    - each guard with its implementation (an asset reference or a built-in id), and each action's code asset where it
      names one (ADR-0053 decision 17);
    - on the activation read, the additions of the step enhancements in force.

    Embedding or linking is the contract work's choice; either way the executor needs no source other than the
    charter. Like every pack read of one artifact, the read carries the pack revision as its provenance; that decides
    nothing about what a progression fact references. Whether the executor can run a guard is the executor's check,
    made when it obtains the definition, and fails closed there; the charter cannot make it. This realizes the
    aggregate read ADR-0050 decision 19 allowed.

### Terminal states

12. **No universal liveness rule.** The charter keeps ADR-0050 decision 17's structural checks (a terminal state
    exists, every state is reachable from `initial`, one target per state and event) and adds no rule that every
    state can reach a terminal one: a state may legitimately be left only by an authorized decision, such as an
    override, that is not a declared transition (Event Horizon D-5), and a lifecycle other than a Work Package's may
    model a standing arrangement. Where a terminal state's meaning must be known without its name (complete or
    abandoned, for a Work Package), the favoured direction is that each terminal state **declares its outcome** in
    the lifecycle. Its field and vocabulary wait for the ruling on a shared standing vocabulary (open question 3).

### Not decided here

Deferred to the definition-driven execution undertaking (Event Horizon additional disposition 7), and not
anticipated by any decision above: the progression facts an executor records and how they reference the definition
used, override representations (ADR-0050 decision 20 stands: `force` is not declared), continuity, and projection
contracts. The executor's interpretation of the definition is Core's (ADR-0050 decision 2).

<!-- markdownlint-enable MD029 -->

## Consequences

### Positive

- A Work Package's lifetime follows the Work Package, not a step, so implementation and review act on one Work
  Package without a composite step.
- Rework is declared where it happens, in the lifecycle.
- A pack can reference foundation's lifecycle instead of copying it, and a pack can author a materially different
  lifecycle (a publishing one, Wayfinder AS-11) with no events-side change.
- A governed executor obtains the whole definition from the charter.

### Negative

- The mission-type schema gains three fields (`work_package_lifecycle`, `work_package_moves`, `completes_when`), and
  ADR-0044 decision 3's tables change again.
- The contract gains lifecycle and guard representations on the mission-type read: breaking changes on the 0.x line
  (ADR-0022).

### Risks

- An executor may read a step's declared moves as the only moves allowed while that step runs; decision 4 does not
  say so. Open question 2 (ruled 2026-12-18) leaves this to the definition-driven execution undertaking.
- Until the definition-driven execution undertaking lands, the client keeps running its own machine (Event Horizon
  D-7), so a lifecycle a pack references may not yet run end to end.

### Follow-ups

Nothing below is applied in this record.

- **Pack schemas**: `mission-type.schema.json` gains `work_package_lifecycle` and, on a step, `work_package_moves`
  and `completes_when`, with the refusals of decision 7; `lifecycle.schema.json`'s description drops "a mission step
  runs it as a submachine". The step-enhancement guard fields stay with
  [#434](https://github.com/open-kitty/spec-kitty-charter/issues/434).
- **The closure**: `ReferenceClosure` resolves `<pack>::lifecycle:` and `<pack>::guard:` through the `depends_on`
  closure (decision 10), and checks the moves and `completes_when` states against the referenced lifecycle
  (decision 7).
- **Contract**: the mission-type read with its resolved lifecycle, guards and actions (decision 11), on the pack and
  activation reads.
- **Wording that still describes the submachine**, in the schema mission's scope: `ArtifactKind.LIFECYCLE` and
  `Lifecycle` Javadoc, the `lifecycle.schema.json` description, and the two mission-type diagrams
  (`descriptor-kinds-overview`, `descriptor-mission-type-lifecycle`). The logical model's statechart row changes
  with this record.
- **Charter #338**: its "status events keep the lane names" line contradicts decision 9; it needs revising.
- **open-packs**, after the schema: each mission type that divides work into Work Packages references a lifecycle;
  steps declare their moves; the research template and the Work Package choices for `documentation` and `research`
  are their authors' (open-packs#412, section 5).
- **Wayfinder**: the acceptance of its ADR-0008 (Proposed), which gathers D-1b; Charter's records
  rely on the rulings it quotes, not on its acceptance. Wayfinder's rulings record lists L-2 as "`add_guards` moves
  with them"; the operator's direction of 18 December (decision 6) departs from that wording and should be recorded
  there through Wayfinder's own practice.

## Open questions

Ruled 2026-12-18 with the record's acceptance: questions 1, 2 and 6 at their recommended defaults, and question 7 by
the operator's direction, not at the default the first draft recommended. Questions 3, 4 and 5 had no recommended
default and stay open.

1. **Several work-package lifecycles per mission type?** D-1 says "applicable … definitions". Decision 1 takes one
   reference; a type with several kinds of Work Package would need a list and a way to bind each Work Package to
   one. *Recommended:* one, until a pack shows a real case. **Ruled 2026-12-18:** one.
2. **Do a step's declared moves restrict when a move may be performed?** Decision 4 says which activity performs a
   move, not that only that step may perform it. *Recommended:* the definition-driven execution undertaking rules
   it, since it is executor semantics. **Ruled 2026-12-18:** as recommended; this record does not restrict it.
3. **Terminal outcomes and a shared standing vocabulary** (decision 12; Event Horizon D-4): who defines the small set
   (complete or abandoned; fulfilled or ended unfulfilled), and where it is recorded. **Open:** no default was
   recommended; it waits for the ruling on Event Horizon D-4.
4. **Attempts and contributions**: does the executor alone keep them, or does a definition declare assessment and
   disposition points that feed guards as evidence? **Open:** no default was recommended; it belongs with the
   definition-driven execution undertaking.
5. **Activity-internal progression**: does any step need a lifecycle of its own? Charter knows of no case.
   **Open:** no default was recommended.
6. **The form of a step's relation to Work Packages** (open-packs#412, section 7, question 2). Decisions 4 and 5
   take "performs moves" and a completion over states, as directed for L-2. Still open: whether a step also declares
   the states it *acts on*, and whether `completes_when` holds while the Mission has no Work Package.
   *Recommended:* no "acts on" until a case needs it; `completes_when` holds with no Work Package, and a type that
   needs one says so with a blocking expected output of an earlier step. **Ruled 2026-12-18:** as recommended
   (decision 5).
7. ~~**Where a mission type's added guards live.**~~ **Resolved 2026-12-18 by the operator's direction** (relayed by
   the dispatching session): "Intuitively: guards attach to transitions, checking whether the transition is legal /
   desirable." The added guards sit on the lifecycle reference and target its transitions (decision 6). This departs
   from the commission's wording for L-2 ("`add_guards` moves with them", the steps' declared moves), which the
   first draft of this record followed.

## Alternatives considered

### Keep the step-held submachine and share instances across steps (open-packs#412, option A)

Rejected. It keeps the lifecycle under one step and stretches the submachine's meaning so that other steps can reach
its instances. Stated in the domain's terms, the lifecycle belongs to the Work Package, which is decision 3.

### One composite implement-and-review step (open-packs#412, option B)

Rejected. It merges two distinct activities to fit a representation that holds the lifecycle inside a step. (These
options are open-packs#412's, not Event Horizon's options B and C.)

### Guards on the step's declared moves

Rejected by the operator's direction (open question 7). The first draft put `add_guards` on each move a step
declares. A mission type then could guard only edges some step performs, so an edge no activity performs
(a move to `blocked`) took a guard only if a step declared it, and a guard, which checks a transition, would have been
anchored on an activity.

### A step that declares the states it acts on

Not taken (open question 6, ruled 2026-12-18): no case needs it beyond the moves and the completion condition.

### Keep `submachine` as an alias of the new field

Rejected by the charter's canonical-model rule: the rationalized shape replaces the old one outright, and nothing of
the old shape is built.

### Tie state names to the events provider's `Lane` enum

Rejected by the ratified direction (Event Horizon D-4): the authored definition owns its vocabulary.

## References

- [open-packs#412](https://github.com/open-kitty/open-packs/issues/412), comment 7818904671 (L-1 to L-7; sections 5
  to 7; this record takes L-1 to L-6).
- Wayfinder: [ADR-0007](https://github.com/open-kitty/wayfinder/blob/main/docs/adr/0007-core-executes-work-and-consumes-established-governance.md);
  Operation Event Horizon, [wayfinder#71](https://github.com/open-kitty/wayfinder/pull/71), on `main`: the
  [intended architecture](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-disposition-2026-12-17-event-horizon-intended-architecture.md),
  the [research disposition](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-disposition-2026-12-17-event-horizon.md) and the
  [rulings on executable lifecycles](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-rulings-2026-12-17-event-horizon-executable-lifecycles.md)
  of 17 December 2026, and
  [ADR-0008](https://github.com/open-kitty/wayfinder/blob/main/docs/adr/0008-operational-coordination-decides-transitions-and-events-records-them.md)
  (Proposed), "Operational coordination decides transitions; Events records them";
  [work packages and execution](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/work-packages-and-execution.md),
  [undertakings and coordination](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/undertakings-and-coordination.md),
  [guarantees](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/guarantees.md).
- Charter [#338](https://github.com/open-kitty/spec-kitty-charter/issues/338).
