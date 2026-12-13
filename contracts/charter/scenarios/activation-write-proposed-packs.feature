@contract @activations
Feature: An activation write that proposes packs which do not compose is the request's fault
  #722: two org packs that both define the directive SAME do not compose (pack_sibling_conflict). A create or replace
  that changes the packs an activation builds on, to a set that does not compose, asked for what is refused: it is
  422, with the composition code and its packs, as a registration of the same packs is. A write that does not change
  the packs, or a create that names none (its closure is every configured pack, which the request did not choose),
  meets packs that stopped composing on their own: that stays 500, the packs' fault. Nothing is stored either way.

  Background:
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/SAME.directive.yaml":
      """
      schema_version: '1.0'
      id: SAME
      title: Same, from left
      intent: One side of the collision
      enforcement: required
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the org pack "right" with the file "directives/SAME.directive.yaml":
      """
      schema_version: '1.0'
      id: SAME
      title: Same, from right
      intent: The other side of the collision
      enforcement: required
      """

  Scenario: A create that names packs which do not compose is 422
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"

  Scenario: A create that names one of them composes, and is created
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}]}
      """
    Then the response status is 201

  Scenario: A create that names no packs is 500: every configured pack is the closure, and they do not compose
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2}
      """
    Then the response status is 500
    And the problem code is "pack_sibling_conflict"

  Scenario: A create by PUT under If-None-Match that names packs which do not compose is 422
    When I PUT "/activations/a-5" with the header "If-None-Match": "*" and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"

  Scenario: A replace that changes the packs to a set that does not compose is 422, and the stored document is kept
    Given the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}]}
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    When I GET "/activations/a-1"
    Then the response status is 200
    And the field at "/config/packs" holds exactly 1 items

  Scenario: A replace that keeps packs which stopped composing is 500, the packs' fault
    The stored document names both packs, as it could before the second one was configured; the replace re-sends them.
    Given the stored file of the activation "a-2" holds:
      """
      {"packs":[{"packId":"left"},{"packId":"right"}],"schemaVersion":2}
      """
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "right"}, {"packId": "left"}]}
      """
    Then the response status is 500
    And the problem code is "pack_sibling_conflict"

  Scenario: A replace under If-Match that changes the packs is 422 too
    The judged document is the one the If-Match matched, which names left only.
    Given the activation "a-3" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}]}
      """
    When I PUT "/activations/a-3" with the stored ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"

  Scenario: A replace that names no packs is 500: like a create that names none, it did not choose every configured pack
    Given the activation "a-4" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}]}
      """
    When I PUT "/activations/a-4" with the body:
      """
      {"schemaVersion": 2}
      """
    Then the response status is 500
    And the problem code is "pack_sibling_conflict"

  Scenario Outline: No other code carries a condition on <operation>: exactly these answer 422 when proposed, else 500
    Then the contract says exactly these refusal codes are answered with 422, otherwise 500, by the operation "<operation>":
      | pack_dependency_cycle           |
      | pack_dependency_unknown         |
      | pack_dependency_out_of_range    |
      | pack_parent_unresolved          |
      | pack_level_violation            |
      | pack_name_conflict              |
      | pack_duplicate_id               |
      | pack_sibling_conflict           |
      | pack_reference_unqualified      |
      | pack_reference_pack_missing     |
      | pack_reference_artifact_missing |
      | profile_enhancement_drops_field |
      | self_override                   |
      | override_not_permitted          |

    Examples:
      | operation         |
      | createActivation  |
      | replaceActivation |

  Scenario Outline: The contract declares <code> 422 on the create and the replace, under their condition
    Then the contract says "<code>" is answered with status 422 by the operation "createActivation"
    And the contract says "<code>" is answered with status 422 by the operation "replaceActivation"

    Examples:
      | code                            |
      | pack_dependency_cycle           |
      | pack_dependency_unknown         |
      | pack_dependency_out_of_range    |
      | pack_parent_unresolved          |
      | pack_level_violation            |
      | pack_name_conflict              |
      | pack_duplicate_id               |
      | pack_sibling_conflict           |
      | pack_reference_unqualified      |
      | pack_reference_pack_missing     |
      | pack_reference_artifact_missing |
      | profile_enhancement_drops_field |
      | self_override                   |
      | override_not_permitted          |
