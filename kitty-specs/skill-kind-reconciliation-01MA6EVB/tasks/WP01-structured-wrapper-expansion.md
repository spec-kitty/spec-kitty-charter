---
work_package_id: WP01
title: Structured wrapper expansion
dependencies: []
requirement_refs:
- FR-004
- FR-005
- FR-006
- NFR-001
- NFR-002
- C-001
- C-002
- C-004
- SC-002
planning_base_branch: mission/skill-kind-reconciliation
merge_target_branch: mission/skill-kind-reconciliation
branch_strategy: Planning artifacts for this mission were generated on mission/skill-kind-reconciliation. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into mission/skill-kind-reconciliation unless the human explicitly redirects the landing branch.
subtasks:
- T001
- T002
- T003
- T004
- T005
- T006
- T007
- T008
phase: Phase 1
history:
- at: '2026-12-19T06:30:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
authoritative_surface: kitty-specs/skill-kind-reconciliation-01MA6EVB/
create_intent: []
execution_mode: planning_artifact
owned_files:
- kitty-specs/skill-kind-reconciliation-01MA6EVB/**
tags: []
tracker_refs: []
---

# Work Package Prompt: WP01 - Structured wrapper expansion

IC-02 of plan.md: replace `target`/`args` with `consumer_command` (+ optional `instrument`) or `program`, plus `arguments`, through contract, packs schema, domain, storage, edge, examples, scenarios, tests and changelogs. Follow plan.md D1, D2, D5 and the IC-02 risks.

See tasks.md for the subtasks. Spec: ../spec.md. Plan: ../plan.md.
