### Breaking

- A role pinned to a human-performed profile stays with a human (#707, #713; ADR-0078 decision 4, amended
  2026-12-12). This changes the answers of `selectAgentProfile` and `selectAgentProfileForStep`:
  - A human-performed specialization of the pinned profile now serves through the pin and is answered where it fits.
    It was dropped before, and the pinned profile answered.
  - An agent-performed specialization of a profile pinned to a human is no longer a candidate, even when a project pack
    adds it. Before, it took the role.
  - When no human candidate is left, a role pinned to a human answers `404 no_profile_matched`, never the
    agent-performed fallback, as `operator` already did.
  - Through a pin to an agent-performed profile, a human-performed specialization serves too.

  Core's seam: no operation or schema changes. A client that read an agent from a human pin now reads a human or
  `no_profile_matched`.
- The effective-read entity tag's domain moves to `v5`: every effective read's tag changes once for unchanged inputs,
  so a tag a client kept from rc.3, such as one for an agent that filled a role pinned to a human, answers `200` once
  and never a stale `304`.
- Journey 11's "A specialisation of the human reviewer profile still fits" (`journeys/journey-11-human-reviews.feature`)
  loses its `@WIP` and runs as `@contract`: the #707 fix makes it pass.
