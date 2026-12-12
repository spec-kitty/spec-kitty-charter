### Changed

- The user-journey scenarios are qualified against the service as built: 12 `@WIP` scenarios are now bound in the
  existing step vocabulary and run as `@contract`, and journey 12's step walk drops its tag now that slice F has
  landed (#572). Newly bound:
  - journey 02: deactivating an optional directive; refusing a required one.
  - journey 03: choosing a profile for the step's role.
  - journey 04: a governing preset's must-have item; a policy.yaml lock.
  - journey 06: registering a version published at a git tag.
  - journey 07: registering a mission type whose step names a role; choosing the specialist profile.
  - journey 10: the service half of the write-through.
  - journey 11: a role pinned to a human-performed profile; refusing a project's re-pin.

  The 16 that stay `@WIP` each carry a comment with the reason: a gap, a correction proposed against an accepted ADR,
  or #707 (a human specialization of a pinned profile). Their text is unchanged
  (`docs/plans/engineering-notes/journey-qualification-2026-12-12.md`). Core's seam: none; no operation or schema
  changes.
