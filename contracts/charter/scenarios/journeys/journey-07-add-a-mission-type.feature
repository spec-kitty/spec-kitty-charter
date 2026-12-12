@contract @journey-07
# Journey: docs/context/user-journeys/07-add-a-mission-type.md
Feature: Journey 07 — a pack author adds a mission type
  A pack author adds a mission type whose steps ask for roles, plus specialist profiles that perform
  those roles and a fallback profile. Registering the mission type and choosing the specialist are in the
  contract.

  Scenario: A mission type whose steps ask for roles is registered
    The author registers a pack whose mission type security-audit has a step that names the role reviewer and no
    profile (ADR-0032 decision 1); the pack read of that step answers the role.
    Given registration is switched on
    And the archive "appsec" holds the file "pack.yaml":
      """
      pack_id: 01M7APPSEC0000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: appsec
      pack_level: org
      """
    And the archive "appsec" holds the file "missions/security-audit/security-audit.mission-type.yaml":
      """
      schema_version: "1.0"
      id: security-audit
      title: Security audit
      description: Audit a change for security faults
      steps:
        - id: audit
          title: Audit the change
          role: reviewer
      """
    And the archive "appsec" holds the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:security-audit/audit
        kind: action
        label: audit
      edges:
      - source: mission_type:security-audit
        target: action:security-audit/audit
        relation: requires
      """
    When I PUT "/packs/appsec" with the archive "appsec"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    When I GET "/packs/appsec/artifacts/mission_type/security-audit/steps/audit"
    Then the response status is 200
    And the field at "/role" is "reviewer"

  Scenario: A specialist profile is chosen for the role it performs
    appsec-reviewer specializes built-in's reviewer-renata and takes reviewer as its primary role, so the audit step of
    security-audit, which asks for reviewer, answers the specialist: the longer specializes_from chain wins (ADR-0078
    decision 2). The win comes from specialization depth alone: selection has no mission-type context, so this does
    not cover scoping a profile to a mission type.
    Given the example pack "built-in" of the charter
    And the org pack "appsec" with the file "pack.yaml":
      """
      pack_id: 01M7APPSEC0000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: appsec
      pack_level: org
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "appsec" with the file "missions/security-audit/security-audit.mission-type.yaml":
      """
      schema_version: "1.0"
      id: security-audit
      title: Security audit
      description: Audit a change for security faults
      steps:
        - id: audit
          title: Audit the change
          role: reviewer
      """
    And the org pack "appsec" with the file "agent_profiles/appsec-reviewer.agent.yaml":
      """
      profile-id: appsec-reviewer
      name: AppSec Reviewer
      role: reviewer
      purpose: Review a change for security faults.
      specialization:
        primary-focus: Security review.
      """
    And the org pack "appsec" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:appsec-reviewer
        target: built-in::agent_profile:reviewer-renata
        relation: specializes_from
      """
    And the org pack "appsec" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:security-audit/audit
        kind: action
        label: audit
      edges:
      - source: mission_type:security-audit
        target: action:security-audit/audit
        relation: requires
      """
    And the activation "audit" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "appsec"}], "selected": {"mission_type": ["security-audit"], "agent_profile": ["reviewer-renata", "appsec-reviewer"]}}
      """
    When I GET "/activations/audit/mission-types/security-audit/actions/audit/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      appsec-reviewer in appsec as primary
      """

  # Qualified 2026-12-12: (c) a fallback profile is role-neutral, role generic (ADR-0068 decision 4); correction proposed (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: The fallback profile is chosen when no specialist fits
    Given no profile specialised for the mission type "security-audit" performs the role "scribe"
    And the fallback profile "generalist" performs the role "scribe"
    When the step that asks for the role "scribe" is resolved
    Then the profile "generalist" is chosen
