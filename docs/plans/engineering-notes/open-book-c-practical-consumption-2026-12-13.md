---
okf_version: "0.2"
title: "Open Book C: practical consumption with real content"
description: Five small scenarios read through the service against real Open-Packs content, separating what the model can state, what the service serves and what an actor can act on.
doc_status: draft
updated: 2026-12-13T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-book-project-worked-example-2026-12-12
  - context/user-journeys/13-one-project-three-activities
audience:
  - profile: governance-lead
    guidance_text: Read the summary table and each scenario's counterexamples; they are the content and model questions this run raised.
  - profile: charter-service-contributor
    guidance_text: The script in scripts/usability/open-book-c reproduces every claim marked as checked; it is a record, not a suite.
---

# Open Book C: practical consumption with real content

<!-- cspell:ignore judgements behaviour mislabelling -->

Five small scenarios read through the service on 2026-12-13 against real Open-Packs content (open-packs main
`bab05cd2`) and charter main `c3a6019f`. Four test fixtures, not Open-Packs content, supply what real content does not
hold: a pin with a conditional overrider of it, and two independently published offerings.

- Reproduce: `scripts/usability/open-book-c/run.sh --open-packs <checkout>` (every check holds on main, with
  Open-Packs `198e3530` or later; scenario 1's counterexample and scenario 3's tension say why an older checkout
  fails). The fixtures
  are beside it, in `scripts/usability/open-book-c/fixtures/`. Claims below that the script checks are marked
  *(checked)*; the rest it prints, or they come from reading the content.
- Not a suite and not in CI: it records what the current build serves, so a change in behaviour shows up as a failed
  check, not as a regression gate.

Each scenario covers four questions: what the actor knew, what Charter resolved, what the actor decided (and why that
was within its authority), and the outcome. Three separate questions are kept apart:

- *representable*: the model can state it;
- *operational*: the service serves it;
- *useful*: an actor can act on it without guessing.

Ruling tags used below:

- D1: adoption, force (enforcement) and applicability are three separate facts.
- D10: an allowance is unspecified, none declared or specified.
- A2 with L22: profile selection on facets, with conditional overrides.
- C12: a qualified `pack::kind:id` reference resolves only through the referring pack's `depends_on`.

## 1. A book undertaking consults test-first guidance

**The actor knew** that the undertaking is a book chapter (`medium: human-facing-text`), and that the project adopted
`DIRECTIVE_034` (test-first, required) together with `DIRECTIVE_047`, `DIRECTIVE_056` and the tactics
`acceptance-test-first` and `tdd-red-green-refactor`.

**Charter resolved:**

- `DIRECTIVE_034` stays adopted and `enforcement: required`, and is marked `inapplicable` *(checked)*. The deciding
  fact: `foundation::medium` expects `source-code | machine-output`, but `human-facing-text` was stated, with
  `origin: established`.
- With no medium stated, it is `undetermined`, not applicable *(checked)*.
- Its scope names the proportionate evidence for documentation: "A documentation change's evidence is its own checks
  (links, lint, rendering) and review" *(checked in the served body)*.
- `DIRECTIVE_056` is unconditioned *(checked)*, and its rule "Use test-first development where it provides useful
  feedback, design discovery or defect reproduction" applies.
- `DIRECTIVE_047` is applicable *(checked)*: "An artifact names its target audience before drafting".

**The actor decided** not to write source-code tests for prose. It took three things from the served guidance:

- the intent, early useful feedback, from `DIRECTIVE_056`;
- the evidence for the chapter, its own checks and review, from `DIRECTIVE_034`'s scope;
- naming the reader before drafting, from `DIRECTIVE_047`.

Checking the draft against that reader's expectations is the actor's own addition. This was within its authority:

- the requirement is inapplicable by a stated fact, not waived, so nothing was overridden;
- `DIRECTIVE_056` explicitly treats test-first as conditional on its benefit;
- choosing a form of feedback is the actor's own discretion.

**Outcome:**

- Representable: yes.
- Operational: yes. Applicability, force and adoption come back as three separate fields (D1).
- Useful: yes. The inapplicability, its reason and the documentation evidence are all served.
  - The `considerations.alternatives` field is empty; the proportionate form is in the scope's text, so the actor has
    to read the body.

**Counterexample:** `acceptance-test-first` and `tdd-red-green-refactor` carry no condition, so on prose they are
served as unconditioned, with `applicability: null` *(checked)*.

- `acceptance-test-first`'s purpose cites `DIRECTIVE_034` and "behavior with a lasting regression risk".
- `tdd-red-green-refactor`'s purpose cites neither; the limit appears only in a later step.
- No mark carries the limit for either. This is a content question for Open-Packs: condition them on medium, or
  accept that their text carries the limit.
- **Acted on:** Open-Packs #400 (`66495ea0`) conditions `acceptance-test-first` on medium `source-code |
  machine-output`, as `DIRECTIVE_034` is, and `tdd-red-green-refactor` on `source-code`. Against it, both stay
  adopted and are marked `inapplicable` on prose, deciding on `foundation::medium` *(checked)*.

## 2. A source-code undertaking meets a pin and a conditional replacement

**The actor knew:**

- the fixture project `obc-pin` pins `implementer: java-jenny` (an agent profile in the real `java` pack) and
  `reviewer: human-java-reviewer` (a fixture profile with `performer: human`, role operator with alt-role reviewer,
  Java only);
- `jenny-reviewing` overrides `java-jenny`, applicable to `activity: review` only.

**Charter resolved** (`/roles/{role}/profile-selection`, A2 with L22, #751), every row *(checked)*:

| Stated environment | `candidates` | `pin` |
| --- | --- | --- |
| java + implementation | `[java-jenny]` | applicable |
| java + review | `[]` | inapplicable, `replacedBy: jenny-reviewing` |
| python | `[]` | inapplicable, `failed: language expects java, stated python` |
| nothing | `[java-jenny]` | undetermined (`language` unstated), `replacementUndetermined: jenny-reviewing` (`activity` unstated) |
| reviewer, python | `[]` | `human-java-reviewer` inapplicable, not replaced |

- In every case the pin is still reported, and the service allocates nothing in its place.
- The effective list marks `java-jenny` inapplicable under python, deciding on `language` *(checked)*. It names no
  replacement there: she already fails on language, whatever the activity.

**The actor decided** to escalate to whoever made the pin, not to choose a profile, when `candidates` is empty. A pin
is an allocation a human made, and replacing it is not within an agent's authority. With `review` stated, the actor may
read `jenny-reviewing` itself: the replacement is named, and the pin's owner decides whether to use it.

**Outcome:**

- Representable: yes.
- Operational: yes for selection and for the effective list.
- Useful: yes. "Suitable" and "allocated" are distinct fields.
  - An undetermined pin stays a candidate, but it is marked undetermined with the open facets named, so the actor can
    see that fit was not established rather than assume it.

**Ambiguity and counterexample:**

- In the java + review case, the selection names `jenny-reviewing` only as `replacedBy`; it does not offer it as a
  candidate. That is the intended reading (a pin is not silently re-allocated), but an actor has to know it.
- On main, the single-profile read (`/artifacts/agent_profile/java-jenny?env=language:python`) serves
  `applicability: null`, while the list marks it. #760 (the profile read takes `env`, and the profile's governance
  entries are marked) closed this on main; see the note on #760 below.
- A pin naming a profile that does not take the role is refused when the pack is stored (`role_pin_not_fitting`). The
  first draft of the fixture pinned `reviewer: human-in-charge`, whose role is operator with no alt-roles. The script
  does not reproduce this.

## 3. A contribution needs review: choosing corroboration

**The actor knew** that a change needs review, and that `DIRECTIVE_056`, the tactic
`reviewer-implementer-role-separation` and `testing-select-appropriate-level` are adopted (all unconditioned).

**Charter resolved:**

- The role-separation tactic is adopted and unconditioned *(checked)*. At `bab05cd2` it set three hard limits:
  - "they must be different agents or sessions";
  - an implementing session must not review its own work;
  - no self-certified approval.
- Its step "State the review actually performed" says scrutiny comes from what the review does: deriving from evidence,
  reproducing the behaviour, challenging assumptions. It also says "do not require a different model or profile merely
  to satisfy that label (DIRECTIVE_056)" *(checked)*.
- `DIRECTIVE_056` adds: "a different actor, session or model does not by itself establish independence", "State what
  verification establishes and what remains unverified", and "Escalate consequential ambiguity".
- Consequence and reversibility come from separate tactics: `testing-select-appropriate-level` rates risk high, medium
  or low, low being "cosmetic, easily reversible" *(checked)*; `avoid-gold-plating` has "Assess reversibility".

**The actor decided** on corroboration in proportion to the change, inside the tactic's limits:

- the review runs in a context separate from the implementation;
- reproduce the behaviour where the evidence is a claim;
- add further corroboration (another reader, another kind of evidence) only where uncertainty or consequence is high;
- escalate where a decision is irreversible.

It did not ask for another model as such. This was within its authority: the guidance leaves the method to the
reviewer, inside the separation and no-self-approval limits.

**Outcome:**

- Representable: yes, as prose.
- Operational: Charter serves the guidance. It does not compute a corroboration level, and should not: the four inputs
  (evidence, uncertainty, reversibility, consequence) are judgements about the change, not facts Charter holds.
- Useful: yes, but the actor assembles the decision from three items; no single item states the four factors together.

**Tension (for an operator decision or an Open-Packs issue), as observed at `bab05cd2`:**

- The tactic makes a different agent or session mandatory.
- This repository's charter, amended on 2026-12-13, says "no separate session, model or profile is required merely to
  satisfy a nominal independence criterion" ("How work lands").
- The two can be reconciled: a separate session that does real scrutiny is not merely nominal. But an actor bound by
  both has to choose a reading, and the content does not settle which governs when they differ.

**Acted on:** Open-Packs #401 (`198e3530`), under the Architect's proportionate-review definition, rewords the tactic.

- Who performs the review is "chosen in proportion to the consequence of the work; for consequential work, prefer a
  reviewer who did not produce it" *(checked)*.
- The step "Do not accept your own implementation unexamined" replaces "Do not review your own implementation"
  *(checked)*: an agent continuing into review switches to the reviewer role and derives its verdict from the evidence.
- Forging or self-certifying an `approved` artifact stays a failure.

The actor's decision above now sits inside the tactic as written, and the tension with the charter is gone.

## 4. `DIRECTIVE_050` unspecified beside an explicit "none declared"

**The actor knew** the `book-project` copy of `DIRECTIVE_050` and the charter fixture `BOOK_FIXTURE_NO_ALLOWANCE`.

**Charter resolved** (`include=considerations`):

| Directive | `explicitAllowances` |
| --- | --- |
| `DIRECTIVE_050` | `{state: unspecified, allowances: []}` *(checked)* |
| `BOOK_FIXTURE_NO_ALLOWANCE` | `{state: none_declared, note: "…says nothing of what a governing authority may authorize."}` *(checked)* |
| `DIRECTIVE_056` (real) | `unspecified` |

Enforcement is `required` throughout and is a separate field.

**The actor decided** that `DIRECTIVE_050` grants nothing explicit and forbids nothing beyond its own rules, so any
deviation goes to whoever governs the project. For the fixture, the author has said there is no allowance, and the note
keeps that from being read as a ban on what an authority may grant. Neither case let the actor invent an allowance.

**Outcome:**

- Representable: yes (D10, three states).
- Operational: yes.
- Useful: yes. The distinction lives in `state`, not in an empty list.

**Ambiguity and counterexample:**

- Without `include=considerations`, `explicitAllowances` is absent. "Not requested" and "unspecified" look alike to a
  careless reader.
- Real Open-Packs content uses only `specified` (20 directives) and `unspecified`. `none_declared` appears only in the
  charter fixture, so its usefulness on real content is not yet tested.
- With `book-project` beside `foundation`, the project's copy of `DIRECTIVE_050` stands in for foundation's, and the
  effective list holds one `DIRECTIVE_050` (from `book-project`) *(checked)*. That is the layering rule, but nothing in
  the read says that a built-in item of the same id was shadowed.
- The same activation, written with an unqualified facet name, is refused with `environment_facet_ambiguous`
  *(checked)*. `book-facets` and `foundation` each publish a facet named `medium`; the service asks for
  `<pack>::medium` and does not guess.

## 5. Two independently published offerings

**The actor knew** about three fixtures:

- `obc-alpha`, which holds `FIXTURE_ALPHA_RELEASE_NOTES` (required);
- `obc-beta`, which says `FIXTURE_BETA_CHANGELOG suggests obc-alpha::directive:FIXTURE_ALPHA_RELEASE_NOTES` with no `depends_on`;
- `obc-gamma`, the same as `obc-beta` but declaring `depends_on: obc-alpha`.

**Charter resolved:**

- `obc-beta` is refused when the packs are stored (`pack_reference_pack_missing`: "the compose holds no pack named
  `obc-alpha`") and is not offered *(checked)*. A qualified reference resolves only through `depends_on` (C12).
- `obc-gamma` is offered. Its references read serves `{relation: suggests, holdingPack: obc-alpha}` with a link to the
  effective item *(checked)*.
- In an activation of `obc-gamma` alone, `FIXTURE_ALPHA_RELEASE_NOTES` is `inactive, not_selected` *(checked)*: reachable, not
  adopted, and its `required` force is not inherited.

**The actor decided** to read alpha's directive as context for the changelog, and not to treat it as binding, because
nothing adopted it.

**Outcome:**

- Representable: only as a dependency. A relationship between offerings that do not depend on each other cannot be
  stated. That is the limitation; this run reports it and builds nothing for it.
- Operational: with `depends_on`, the relationship is served, and adoption stays explicit (no normative inheritance).
- Useful: yes for a related offering the publisher is willing to depend on. That dependency is also a composition
  dependency (alpha enters the closure, and its version range constrains installs), which is more than a pointer.

## Note on #760

PR #760 makes the single-profile read take `env` and marks the profile's governance entries. It was open when this run
was made; the script run against its head (`e9b643d0`) passed every check, and the read showed the following:

- Scenario 2's gap closes: `/artifacts/agent_profile/java-jenny?env=language:python` serves `inapplicable`, deciding on
  `foundation::language` *(checked)*.
- With `language: java` and `medium: human-facing-text` stated, `java-jenny` is `undetermined` (activity unstated,
  `replacementUndetermined: jenny-reviewing`) and lists `conditionallyOverriddenBy: jenny-reviewing`.
- Where the activation adopts `DIRECTIVE_034`, her governance entry for it is marked `inapplicable` *(checked)*, so
  scenario 1's test-first limit reaches an actor who loads the profile, not only one who reads the directive. An entry
  out of force carries no mark.

PR #760 landed on main as `0bda577e`; the script checks both marks there.

## Summary

| # | Representable | Operational | Useful without guessing |
| --- | --- | --- | --- |
| 1 | yes | yes | yes, from the body text; the two test-first tactics are marked since Open-Packs #400 |
| 2 | yes | yes (selection, list, and the single-profile read since #760) | yes |
| 3 | yes, as prose | guidance served; no computed level, by design | yes, assembled from three items; the session-separation tension closed by Open-Packs #401 |
| 4 | yes | yes | yes; `none_declared` untested on real content; shadowing unannounced |
| 5 | only with `depends_on` | yes, with adoption explicit | yes when a dependency is acceptable; no pointer-only relation |
