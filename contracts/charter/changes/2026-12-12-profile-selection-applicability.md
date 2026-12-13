### Breaking

- Profile selection respects applicability (I-1 A2, #712; E1's specification section 3.1 and rulings of 2026-12-12).
  - **Parameters:** `selectAgentProfile` and `selectAgentProfileForStep` lose `language` and `framework`, with no alias:
    the language of the work is a fact of the environment like any other, stated as repeatable `env` entries
    (`<facet>:<value>[,<value>]`), as on the effective reads. `LanguageToken`, which only the `language` parameter
    used, is removed. An `env` statement the closure cannot resolve is 422
    `validation_failed` with its `environment_*` violation, before the conflicts.
  - **Selection:** each candidate is marked in the environment the activation establishes and the request states,
    on its own conditions (`applicability`): an inapplicable profile is never selected, an applicable one is preferred
    to an undetermined one, and today's order applies within each group. Through a pin, the pinned profile and its
    specializations are ranked alike, and the pinned profile is answered, marked, as the last resort when every
    specialization is inapplicable: a pin to a profile in force is the adopter's allocation, so it is never dropped
    and never falls through to the fallback. A pin to a profile out of force behaves as before. The fallback is answered with its own mark, and an inapplicable fallback is never answered: the
    read is then 404 `no_profile_matched`. A specialization is no longer judged only when its parent is in force, and
    a specialist is no longer dropped when no language is asked: it is undetermined.
  - **Answer:** `ProfileSelectionRead` loses `context` (and `ProfileSelectionContext` is removed) and gains a required
    `environment` (the facts, as the effective reads answer them) and a required `considered`, every profile that took
    the role with its `outcome` and `selection` (`picked`, `outranked` or `inapplicable`; schema
    `ProfileSelectionConsidered`). Each candidate carries `applicability` when it writes conditions or a conditional
    overrider decides it.
  - **With conditional overrides (L22):** a candidate is marked as the effective reads mark it, by the marking over the
    effective set, so a profile that an overrider with conditions overrides is inapplicable where the overrider
    applies: it is not selected, and its `considered` entry names the overrider in `replacedBy`. A pinned profile so
    replaced is still answered, marked, as the last resort, like any inapplicable pinned profile: a pin is the
    adopter's allocation and an overrider is the publisher's, and publisher authority must not be conflated with
    adopter authority (the Architect's ruling), so an overrider never enters a pinned role; the consumer decides. A fallback so
    replaced is not answered, and the 404 `no_profile_matched` names its overrider. A pick's
    `applicability` may carry `replacedBy` or `replacementUndetermined`, as an effective item's does.
  - **Agent profile:** `AgentProfileSpecializationContext` loses `languages` and `frameworks`; a profile states the
    languages and frameworks it pertains to as `applicability` on the `language` and `framework` facets.
  - **Tags:** the selection tags digest the resolved `env` in place of the asked language and framework, under the
    effective-read domain v5, which this change shares with the applicable environments and the human-pin change.
  - **Core's seam:** core regenerates its client; sends `env=language:<lang>` in place of `language=` and drops
    `framework=`; reads `environment` and `considered` in place of `context`; and treats an inapplicable or
    undetermined pick by its `applicability`.
