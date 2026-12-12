# Evidence for the #707 decision brief (docs/plans/engineering-notes/adr-0078-d4-decision-brief-2026-12-12.md).
# NOT WIRED INTO ANY SUITE: this file lives outside contracts/charter/scenarios, so no runner selects it, and it is not
# part of the contract. Its assertions record what the service at main 914d0e6 answered, including the defects
# (R2, R3: a human refinement is dropped; R4 to R6: an agent refinement takes a role pinned to a human). They are
# not the intended behavior. To reproduce, copy it under contracts/charter/scenarios/ and run it with a local
# JUnit Platform suite that selects it with no tag filter, using deployable's Cucumber glue
# (ai.speckitty.charter.deployable.bdd).
@probe
Feature: Probe - a role pinned to a human-performed profile (#707 decision brief)

  Scenario: R1 pin to a human profile, no specialization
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
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["reviewer-renata"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """

  Scenario: R2 human specialization with its own java context, asked for java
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
    And the org pack "suspicious" with the file "agent_profiles/human-java.agent.yaml":
      """
      profile-id: human-java
      name: human-java
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: Reviews a change.
      specialization:
        primary-focus: Review.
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
      - source: agent_profile:human-java
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["human-java"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection?language=java"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """

  Scenario: R3 human specialization with no context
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
    And the org pack "suspicious" with the file "agent_profiles/human-any.agent.yaml":
      """
      profile-id: human-any
      name: human-any
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: Reviews a change.
      specialization:
        primary-focus: Review.
      """
    And the org pack "suspicious" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:human-any
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["human-any"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """

  Scenario: R4 agent specialization, performer absent (would it inherit human?), no context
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
    And the org pack "suspicious" with the file "agent_profiles/agent-any.agent.yaml":
      """
      profile-id: agent-any
      name: agent-any
      role: reviewer
      purpose: Reviews a change.
      specialization:
        primary-focus: Review.
      """
    And the org pack "suspicious" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:agent-any
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["agent-any"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      agent-any in suspicious as primary
      """

  Scenario: R4b the effective profile of that specialization: is performer inherited?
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
    And the org pack "suspicious" with the file "agent_profiles/agent-any.agent.yaml":
      """
      profile-id: agent-any
      name: agent-any
      role: reviewer
      purpose: Reviews a change.
      specialization:
        primary-focus: Review.
      """
    And the org pack "suspicious" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:agent-any
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["agent-any"]}}
      """
    When I GET "/activations/s/artifacts/agent_profile/agent-any"
    Then the response status is 200
    And the response body has no field at "/agentProfile/performer"

  Scenario: R5 agent specialization, performer agent, java context, asked for java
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
    And the org pack "suspicious" with the file "agent_profiles/agent-java.agent.yaml":
      """
      profile-id: agent-java
      name: agent-java
      role: reviewer
      performer: agent
      purpose: Reviews a change.
      specialization:
        primary-focus: Review.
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
      - source: agent_profile:agent-java
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["agent-java"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection?language=java"
    Then the response status is 200
    And the selection answers exactly:
      """
      agent-java in suspicious as primary
      """

  Scenario: R6 a project pack building on the org pack adds an agent specialization of the pinned human profile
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
    And the project pack "proj" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP00000000000000PRJ1
      pack_version: 1.0.0
      parent_pack: null
      name: proj
      pack_level: project
      depends_on:
        - pack_id: 01M7SVSP000000000000000RG1
          range: '>=1.0,<2'
      """
    And the project pack "proj" with the file "agent_profiles/project-bot.agent.yaml":
      """
      profile-id: project-bot
      name: Project Bot
      role: reviewer
      purpose: An agent reviews the project's changes.
      specialization:
        primary-focus: Review.
      """
    And the project pack "proj" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:project-bot
        target: suspicious::agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "proj"}], "selected": {"agent_profile": ["project-bot"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      project-bot in proj as primary
      """
