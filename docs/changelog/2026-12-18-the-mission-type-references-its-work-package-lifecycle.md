---
okf_version: "0.2"
title: The mission type references its work-package lifecycle
description: "ADR-0089 is accepted: a mission type references an executable work-package lifecycle, steps declare their moves, guards attach to transitions, and submachine goes."
doc_status: active
updated: 2026-12-18T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0044-mission-types-consolidated-into-one-sanitized-shape
  - adr/0066-a-step-enhancement-may-contribute-prompt-fragments
audience:
  - profile: pack-author
    guidance_text: Read this for where a mission type will name its work-package lifecycle and its added guards, and what a step declares about Work Packages.
  - profile: charter-service-contributor
    guidance_text: Read this for the decision the schema, closure and contract work will build, and what is left open.
---

# 2026-12-18 — The mission type references its work-package lifecycle

**The operator accepted [ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/)** on
2026-12-18, with the recommended defaults. It aligns Charter's records with the direction ratified on
17 December 2026 for Operation Event Horizon. This is a decision only: no schema, pack or contract changes yet.

**Before:** a step held the work-package lifecycle as a `submachine`, so a Work Package lived only as long as that
step. The rework example was a Mission-level back-edge, and lifecycle states were tied to the events provider's
`Lane` enum.

**Now (decided, to be built; the field names are proposed and the schema work settles them):**

- **A mission type references one work-package lifecycle**, `work_package_lifecycle: {lifecycle, add_guards?}`. If
  the field is absent, the Mission has no work-package lifecycle; there is no default.
- **A step declares the moves it performs** (`work_package_moves`) and may state its completion over Work Package
  states (`completes_when`). Work Packages belong to the Mission and outlive every step.
- **Guards attach to transitions.** The mission type adds its guards on the lifecycle reference, and any transition can
  be guarded. The definition supplies the guards, operational coordination evaluates them, and Events never
  adjudicates.
- **`submachine` is replaced outright.** The lifecycle governs rework, and its state names are its own.
- **Cross-pack `<pack>::lifecycle:` and `<pack>::guard:` references** resolve through the pack's `depends_on`
  closure.
- **The mission-type read** will serve the complete resolved definition a governed executor needs.

Five earlier records carry dated amendments pointing to ADR-0089. Its questions 3, 4 and 5 stay open. The schema,
closure and contract work follows as a separate mission.
