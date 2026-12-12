### Changed

- The user-journey scenarios are qualified against the service as built
  (`docs/plans/engineering-notes/journey-qualification-2026-12-12.md`). Ten `@WIP` scenarios are now bound in the
  existing step vocabulary and run as `@contract`:
  - journey 02: deactivating an optional directive; refusing a required one.
  - journey 03: choosing a profile for the step's role.
  - journey 04: a governing preset's must-have item; a policy.yaml lock.
  - journey 06: registering a version published at a git tag.
  - journey 07: registering a mission type whose step names a role; choosing the specialist profile.
  - journey 11: a role pinned to a human-performed profile; refusing a project's re-pin.

  Journey 12's step walk drops its tag too, now that slice F has landed (#572).

  The 17 that stay `@WIP` each carry a comment with the reason:
  - a gap, or a ruling needed first;
  - a correction proposed against an accepted record;
  - #707, a human specialization of a pinned profile;
  - for journey 10's write-through, a hosted deployment that cannot run in the suite.

  Two of them were also bound, with the tag kept: journey 10's write-through, whose service half passes, and journey
  11's specialization, rewritten as Java work because selection's context is language and framework only. The others'
  text is unchanged. Core's seam: none; no operation or schema changes.
