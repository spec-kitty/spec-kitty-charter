@contract @journey-04
# Journey: docs/context/user-journeys/04-org-house-rules.md
Feature: Journey 04 — a governance lead sets the organisation's house rules
  A governance lead publishes an org pack whose governing activation preset carries must-have items and
  whose policy.yaml locks a directive, so every project of the organisation keeps them. Registering a
  required directive in an org pack, a governing preset's must-have item and a policy.yaml lock on a
  project's activations are in the contract.

  Background:
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      requires_core: '>=1.0'
      pack_drg: drg/fragment.yaml
      """

  Scenario: A required directive registered in the org pack is read back as required
    When I PUT "/packs/qa/artifacts/directive/GUARD" with the body:
      """
      {"schemaVersion": "1.0", "title": "Guard the gate", "intent": "Guard it", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/directive/GUARD"
    Then the response status is 200
    And the field "id" of the response body is "GUARD"
    And the field at "/directive/title" is "Guard the gate"

  Scenario: A project of the organisation gets the required preset
    house-rules carries GUARD as a must-have item, so it governs (ADR-0031, ADR-0042). A governing preset's must-have
    items are required in every activation whose closure holds the pack, whether or not the project applied the preset
    (operator ruling 2026-11-06), so GUARD is required before the apply and stays required after it.
    Given the org pack "qa" with the file "directives/GUARD.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it
      enforcement: required
      """
    And the org pack "qa" with the file "presets/house-rules.yaml":
      """
      schema_version: '1.0'
      id: house-rules
      description: The organisation's house rules.
      activated_directives:
        - id: GUARD
          must_have: true
      """
    And the activation "project" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}]}
      """
    When I GET "/activations/project/artifacts/directive/GUARD"
    Then the response status is 200
    And the field at "/required" is true
    When I PUT "/activations/project/presets/house-rules" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:GUARD
      """
    When I GET "/activations/project/artifacts/directive/GUARD"
    Then the response status is 200
    And the field at "/required" is true
    And the field at "/state" is "active"

  Scenario: A locked directive cannot be deactivated by a project
    qa's policy.yaml locks GUARD (ADR-0063), so a project's deactivation is refused naming qa, nothing is stored and
    GUARD stays in force with the reason locked.
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      requires_core: '>=1.0'
      pack_drg: drg/fragment.yaml
      mutability_policy: policy.yaml
      """
    And the org pack "qa" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        directive:GUARD: locked
      """
    And the org pack "qa" with the file "directives/GUARD.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it
      enforcement: required
      """
    And the activation "project" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}]}
      """
    When I PUT "/activations/project/exclusions/directive/GUARD" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 409
    And the problem code is "artifact_locked"
    And the field at "/requiredBy/0/packId" is "qa"
    When I GET "/activations/project"
    Then the response body has no field at "/config/deactivated"
    When I GET "/activations/project/artifacts/directive/GUARD"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/reason" is "locked"
