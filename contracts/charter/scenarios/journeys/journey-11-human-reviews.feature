@contract @journey-11
# Journey: docs/context/user-journeys/11-human-reviews.md
Feature: Journey 11 — Suspicious Services Inc. has every review done by a human
  The organisation pins the reviewer role to a locked profile that a human performs, with the operator
  role. Specialised profiles still fit where they do not take the reviewer role away from the human.
  The pin, the human performer and the tighten-only refusal are in the contract; a human specialization of the
  pinned profile is not answered yet (#707).

  Scenario: Every review step resolves to the human reviewer profile
    The org pack pins reviewer to its locked, human-performed human-reviewer, whose role is operator and who lists
    reviewer among its alt-roles, so the pin fits (ADR-0078 decisions 3 and 4). The software-dev review step asks for
    reviewer and answers human-reviewer, although built-in's reviewer-renata takes reviewer as her primary role; the
    effective profile says a human performs it with the operator role.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        agent_profile:human-reviewer: locked
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the activation "suspicious" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"mission_type": ["software-dev"], "agent_profile": ["reviewer-renata"]}}
      """
    When I GET "/activations/suspicious/mission-types/software-dev/actions/review/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """
    When I GET "/activations/suspicious/artifacts/agent_profile/human-reviewer"
    Then the response status is 200
    And the field at "/agentProfile/performer" is "human"
    And the field at "/agentProfile/role" is "operator"

  Scenario: A project cannot unpin the human reviewer
    Pins are tighten-only along the closure (ADR-0078 decision 3): a project pack that builds on the org pack and pins
    reviewer to another profile is refused at registration with role_pin_conflict, and the service does not hold it.
    Given registration is switched on
    And the archive "org" holds the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      """
    And the archive "org" holds the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        agent_profile:human-reviewer: locked
      role_pins:
        reviewer: human-reviewer
      """
    And the archive "org" holds the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the archive "project" holds the file "pack.yaml":
      """
      pack_id: 01M7SVSP00000000000000PRJ1
      pack_version: 1.0.0
      parent_pack: null
      name: project
      pack_level: project
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01M7SVSP000000000000000RG1
          range: '>=1.0,<2'
      """
    And the archive "project" holds the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: agent-reviewer
      """
    And the archive "project" holds the file "agent_profiles/agent-reviewer.agent.yaml":
      """
      profile-id: agent-reviewer
      name: Agent Reviewer
      role: reviewer
      purpose: An agent reviews the change.
      specialization:
        primary-focus: Review by an agent.
      """
    When I PUT "/packs/suspicious" with the archive "org"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    When I PUT "/packs/project" with the archive "project"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "role_pin_conflict"
    And the field at "/problem/detail" contains "suspicious"
    When I GET "/packs/project"
    Then the response status is 404

  # Qualified 2026-12-12: (b) defect #707: the service answers the pinned human-reviewer, not its human specialization.
  # ADR-0078 decision 3 (a pin narrows to the pinned profile and its in-force specializations), ADR-0032 decision 4
  # and journey 11 step 6 say the specialization fits. The tag comes off when #707 is fixed and the run passes.
  @WIP
  Scenario: A specialisation of the human reviewer profile still fits
    human-appsec-reviewer specializes the pinned human-reviewer for Java work, so a review step in that context
    answers it (a pin keeps the pinned profile's specializations, ADR-0032 decision 4); outside that context the
    pinned profile serves (the control).
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        agent_profile:human-reviewer: locked
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the org pack "suspicious" with the file "agent_profiles/human-appsec-reviewer.agent.yaml":
      """
      profile-id: human-appsec-reviewer
      name: Human AppSec Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      applies_to_languages:
        - java
      purpose: A human reviews the security of Java changes.
      specialization:
        primary-focus: Security review by a human.
      specialization-context:
        languages:
          - java
      """
    And the org pack "suspicious" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:human-appsec-reviewer
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "suspicious" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"mission_type": ["software-dev"], "agent_profile": ["human-appsec-reviewer"]}}
      """
    When I GET "/activations/suspicious/mission-types/software-dev/actions/review/profile-selection?language=java"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-appsec-reviewer in suspicious as alt
      """
    When I GET "/activations/suspicious/mission-types/software-dev/actions/review/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """
