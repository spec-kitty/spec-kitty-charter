@contract @journey-02
# Journey: docs/context/user-journeys/02-adopt-a-pack.md
Feature: Journey 02 — an individual developer adopts a pack and deactivates one directive
  A developer adds a pack from open-packs, reads what it offers, and switches one optional directive
  off. A required directive cannot be switched off. Reading the pack, deactivating an optional
  directive and the refusal of a required one are in the contract.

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

  Scenario: The adopted pack's directives are listed
    When I PUT "/packs/qa/artifacts/directive/GUARD" with the body:
      """
      {"schemaVersion": "1.0", "title": "Guard the gate", "intent": "Guard it", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts?kind=directive"
    Then the response status is 200
    And the field at "/items/0/id" is "GUARD"

  Scenario: An unknown pack is refused, not read as empty
    When I GET "/packs/no-such-pack/artifacts"
    Then the response status is 404
    And the problem code is "pack_not_found"

  Scenario: Deactivating an optional directive removes it from the effective set
    STYLE is selected and nothing requires or locks it, so a deactivation takes it out of force (state excluded, reason
    deactivated) and the active charter records the deny entry (ADR-0013, ADR-0020 D6).
    Given the org pack "qa" with the file "directives/STYLE.directive.yaml":
      """
      schema_version: '1.0'
      id: STYLE
      title: Keep the house style
      intent: Keep it
      enforcement: advisory
      """
    And the activation "dev" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"directive": ["STYLE"]}}
      """
    When I GET "/activations/dev/artifacts/directive/STYLE"
    Then the response status is 200
    And the field at "/state" is "active"
    When I PUT "/activations/dev/exclusions/directive/STYLE" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/dev/artifacts/directive/STYLE"
    Then the response status is 200
    And the field at "/state" is "excluded"
    And the field at "/reason" is "deactivated"
    When I GET "/activations/dev"
    Then the field at "/config/deactivated/directive" holds exactly the ids:
      """
      STYLE
      """

  Scenario: Deactivating a required directive is refused
    GUARD is a must-have item of qa's governing preset, so it is required (ADR-0031): the deactivation is refused
    naming qa, nothing is stored and GUARD stays in force.
    Given the org pack "qa" with the file "directives/GUARD.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it
      enforcement: required
      """
    And the org pack "qa" with the file "presets/governing.yaml":
      """
      schema_version: '1.0'
      id: governing
      description: GUARD is required.
      activated_directives:
        - id: GUARD
          must_have: true
      """
    And the activation "dev" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}]}
      """
    When I PUT "/activations/dev/exclusions/directive/GUARD" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 409
    And the problem code is "artifact_required"
    And the field at "/requiredBy/0/packId" is "qa"
    When I GET "/activations/dev"
    Then the response body has no field at "/config/deactivated"
    When I GET "/activations/dev/artifacts/directive/GUARD"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/reason" is "required"
