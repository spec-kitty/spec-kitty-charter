# Open Book, Workstream C: practical consumption with real content (2026-12-13)

Five small scenarios read through the service against real Open-Packs content (open-packs main `bab05cd2`) and
charter main `c3a6019f` (with #749 and #754). Four test fixtures, not Open-Packs content, supply what real content
does not hold: a pin with a conditional overrider of it, and two independently published offerings.

- Reproduce: `scripts/usability/open-book-c/run.sh --open-packs <checkout>` (22/22 checks hold on main). The
  fixtures are beside it, in `scripts/usability/open-book-c/fixtures/`.
- Not a suite and not in CI: it records what the current build serves, so a change in behaviour shows up as a failed
  check, not as a regression gate.

Each scenario covers four questions: what the actor knew, what Charter resolved, what the actor decided (and why that
was within its authority), and the outcome. Three separate questions are kept apart:

- *representable*: the model can state it;
- *operational*: the service serves it;
- *useful*: an actor can act on it without guessing.

## 1. A book undertaking consults test-first guidance

**The actor knew** that the undertaking is a book chapter (`medium: human-facing-text`), and that the project adopted
`DIRECTIVE_034` (test-first, required) together with `DIRECTIVE_047`, `DIRECTIVE_056` and the tactics
`acceptance-test-first` and `tdd-red-green-refactor`.

**Charter resolved:**
- `DIRECTIVE_034` stays adopted and `enforcement: required`, and is marked `inapplicable`. The deciding fact is
  `foundation::medium` expects `source-code | machine-output` but `human-facing-text` was stated, with
  `origin: established`.
- With no medium stated, it is `undetermined`, not applicable.
- Its one qualification is about review.
- It names no alternative for prose (`considerations.alternatives: null`).
- `DIRECTIVE_056` is unconditioned, and its rule "Use test-first development where it provides useful feedback,
  design discovery or defect reproduction" applies.
- `DIRECTIVE_047` is applicable.

**The actor decided** not to write source-code tests for prose. It took the intent from `DIRECTIVE_056` (early,
useful feedback) and a proportionate form from `DIRECTIVE_047`: state the reader's expectations before drafting, and
check the draft against them with a reader. This was within its authority:
- the requirement is inapplicable by a stated fact, not waived, so nothing was overridden;
- `DIRECTIVE_056` explicitly treats test-first as conditional on its benefit;
- choosing a form of feedback is the actor's own discretion.

**Outcome:**
- Representable: yes.
- Operational: yes. Applicability, force and adoption come back as three separate fields (D1).
- Useful: partly. Charter shows *that* `DIRECTIVE_034` does not suit prose, and why. The proportionate alternative is
  the actor's synthesis; no served item names it.

**Counterexample:** `acceptance-test-first` and `tdd-red-green-refactor` carry no condition, so on prose they are
served as unconditioned, with `applicability: null`. Their purpose sentences cite `DIRECTIVE_034` and "behavior with a
lasting regression risk", so a careful reader finds the limit in the text, but no mark carries it. This is a content
question for Open-Packs: either condition them on medium, or accept that their text carries the limit.

## 2. A source-code undertaking meets a pin and a conditional replacement

**The actor knew:**
- the fixture project `obc-pin` pins `implementer: java-jenny` (real `java` pack) and `reviewer: human-java-reviewer`
  (a human, role operator with alt-role reviewer, Java only);
- `jenny-reviewing` overrides `java-jenny`, applicable to `activity: review` only.

**Charter resolved** (`/roles/{role}/profile-selection`, A2 with L22, #751):

| Stated environment | `candidates` | `pin` |
| --- | --- | --- |
| java + implementation | `[java-jenny]` | applicable |
| java + review | `[]` | inapplicable, `replacedBy: jenny-reviewing` |
| python | `[]` | inapplicable, `failed: language expects java, stated python` |
| nothing | `[java-jenny]` | undetermined (`language` unstated), `replacementUndetermined: jenny-reviewing` (`activity` unstated) |
| reviewer, python | `[]` | `human-java-reviewer` inapplicable, not replaced |

- In every case the pin is still reported, and the service allocates no one in its place.
- The effective list marks `java-jenny` the same way.

**The actor decided** to escalate, not to choose a profile, when `candidates` is empty. A pin is a human allocation,
and replacing it is not within an agent's authority. With `review` stated, the actor may read `jenny-reviewing` itself:
the replacement is named, and the pinned person decides whether to use it.

**Outcome:**
- Representable: yes.
- Operational: yes for selection and for the effective list.
- Useful: yes. "Suitable" and "allocated" are distinct fields, and silence (`undetermined`) is not read as fit.

**Ambiguity and counterexample:**
- In the java + review case, the selection names `jenny-reviewing` only as `replacedBy`; it does not offer it as a
  candidate. That is the intended reading (a pin is not silently re-allocated), but an actor has to know it.
- On main, the single-profile read (`/artifacts/agent_profile/java-jenny?env=language:python`) serves
  `applicability: null`, while the list marks it. #760 (the profile read takes `env`, and the profile's governance
  entries are marked) is the change that closes this; see the note on #760 below.
- A pin naming a profile that does not take the role is refused when the pack is stored (`role_pin_not_fitting`: the
  first draft pinned `reviewer: human-in-charge`, whose role is operator with no alt-roles).

## 3. A contribution needs review: choosing corroboration

**The actor knew** that a change needs review, and that `DIRECTIVE_056`, the tactic
`reviewer-implementer-role-separation` and `testing-select-appropriate-level` are adopted (all unconditioned).

**Charter resolved:**
- The role-separation tactic's step "State the review actually performed" says scrutiny comes from what the review
  does: deriving from evidence, reproducing the behaviour, challenging assumptions. It also says "do not require a
  different model or profile merely to satisfy that label (DIRECTIVE_056)".
- `DIRECTIVE_056` adds: "a different actor, session or model does not by itself establish independence", "State what
  verification establishes and what remains unverified", and "Escalate consequential ambiguity".
- Consequence and reversibility come from a separate tactic (`testing-select-appropriate-level`: high, medium or low
  risk, low being "cosmetic, easily reversible"; `avoid-gold-plating`, "Assess reversibility").

**The actor decided** on corroboration in proportion to the change:
- reproduce the behaviour where the evidence is a claim;
- add a second reader only where uncertainty or consequence is high;
- escalate where a decision is irreversible.

It did not ask for another model as such. This was within its authority, because the guidance gives the choice of
method to the reviewer and forbids only mislabelling.

**Outcome:**
- Representable: yes, as prose.
- Operational: Charter serves the guidance. It does not compute a corroboration level, and should not: the four inputs
  (evidence, uncertainty, reversibility, consequence) are judgements about the change, not facts Charter holds.
- Useful: yes, but the actor assembles the decision from three items; no single item states the four factors together.

**Ambiguity:** the tactic's purpose still opens with "never the same agent or session". A reader can take "different
session" as the mandatory part and "different model" as the non-mandatory part. Both readings fit the text, and it
reads as intended, but the actor has to reconcile the two.

## 4. `DIRECTIVE_050` unspecified beside an explicit "none declared"

**The actor knew** the `book-project` copy of `DIRECTIVE_050` and the charter fixture `BOOK_FIXTURE_NO_ALLOWANCE`.

**Charter resolved** (`include=considerations`):

| Directive | `explicitAllowances` |
| --- | --- |
| `DIRECTIVE_050` | `{state: unspecified, allowances: []}` |
| `BOOK_FIXTURE_NO_ALLOWANCE` | `{state: none_declared, note: "…says nothing of what a governing authority may authorize."}` |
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
  effective list holds one `DIRECTIVE_050` (from `book-project`). That is the layering rule, but nothing in the read
  says that a built-in item of the same id was shadowed.

## 5. Two independently published offerings

**The actor knew** about three fixtures:
- `obc-alpha`, which holds `ALPHA_RELEASE_NOTES` (required);
- `obc-beta`, which says `BETA_CHANGELOG suggests obc-alpha::directive:ALPHA_RELEASE_NOTES` with no `depends_on`;
- `obc-gamma`, the same as `obc-beta` but declaring `depends_on: obc-alpha`.

**Charter resolved:**
- `obc-beta` is refused when the packs are stored (`pack_reference_pack_missing`: "the compose holds no pack named
  `obc-alpha`") and is not offered. A qualified reference resolves only through `depends_on` (C12).
- `obc-gamma` is offered. Its references read serves `{relation: suggests, holdingPack: obc-alpha}` with a link to the
  effective item.
- In an activation of `obc-gamma` alone, `ALPHA_RELEASE_NOTES` is `inactive, not_selected`: reachable, not adopted, and
  its `required` force is not inherited.

**The actor decided** to read alpha's directive as context for the changelog, and not to treat it as binding, because
nothing adopted it.

**Outcome:**
- Representable: only as a dependency. A relationship between offerings that do not depend on each other cannot be
  stated; that is the limitation, and I did not build anything for it.
- Operational: with `depends_on`, the relationship is served, and adoption stays explicit (no normative inheritance).
- Useful: yes for a related offering the publisher is willing to depend on. That dependency is also a composition
  dependency (alpha enters the closure, and its version range constrains installs), which is more than a pointer.

**Related counterexample:** two offerings that each publish a facet named `medium` (`book-facets`, `foundation`) are
not merged. An activation that names `medium` unqualified is refused with `environment_facet_ambiguous` and asked to
write `<pack>::medium`. The service does not guess.

## Note on #760

#760 (open, held for landing) makes the single-profile read take `env` and marks the profile's governance entries. The
scenario 2 counterexample above (the single-profile read unmarked on main) should be re-read once #760 lands.

## Summary

| # | Representable | Operational | Useful without guessing |
| --- | --- | --- | --- |
| 1 | yes | yes | partly: the proportionate alternative is the actor's synthesis; two test-first tactics are unconditioned |
| 2 | yes | yes (selection, list); the single-profile read waits on #760 | yes |
| 3 | yes, as prose | guidance served; no computed level, by design | yes, assembled from three items |
| 4 | yes | yes | yes; `none_declared` untested on real content |
| 5 | only with `depends_on` | yes, with adoption explicit | yes when a dependency is acceptable; no pointer-only relation |
