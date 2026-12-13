### Added

- The read of an agent profile under an activation marks its governance (I-1, D1; the Architect's direction on #752).
  - **Parameter:** `getEffectiveAgentProfile` takes `env`, as the other effective reads do; an `env` statement the
    closure cannot resolve is 422 `validation_failed` with its `environment_*` violation, after the 404s and before any
    If-None-Match. The ETag names the resolved `env`, and `_links.self` repeats it.
  - **Marks:** the profile and every governance entry in force that writes conditions or that a conditional overrider
    decides carry `applicability`, marked as `getEffectiveArtifact`
    marks the item, by the marking over the effective set, in the environment the activation establishes and the
    request states; read without `env`, the established facts alone decide. A required directive in a profile's
    governance that is inapplicable there reads state `active`, enforcement `required` and applicability
    `inapplicable`: three facts, none changing another. An entry out of force carries no mark, and a term's entry
    carries its glossary context's.
  - **Tags:** rides the unreleased v5 domain of `2026-12-12-applicable-environments.md`; the profile read's tag now
    digests the resolved `env` lens, so it moves once with the domain.
  - **Before:** the profile read marked nothing, so a required entry read as an obligation wherever it was listed.
  - **Core's seam:** a client that reads a profile's governance reads each entry's `applicability` beside its state and
    `enforcement`, and states its environment with `env` as on the other effective reads.
