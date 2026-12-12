@contract @journey-03
# Journey: docs/context/user-journeys/03-plain-language-request.md
Feature: Journey 03 — a non-engineer makes a plain-language request
  Someone who does not write code asks for a change in plain words. A recipe and an agent profile are
  chosen for them from the active charter, so they never pick governance artifacts by hand. Reading the
  pack's tactics and choosing a profile for a step's role are in the contract; choosing the mission type is the
  client's (journey 03, step 2).

  Background:
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    And the org pack "qa" with the file "rehearse.tactic.yaml":
      """
      id: rehearse
      schema_version: '1.0'
      name: Rehearse
      steps:
        - title: Only step
      """

  Scenario: The tactics a recipe can draw on are readable
    When I GET "/packs/qa/artifacts/tactic/rehearse"
    Then the response status is 200
    And the field "id" of the response body is "rehearse"

  # Qualified 2026-12-12: (c) out of the service's scope: choosing the mission type is the client's job (journey 03, step 2); correction proposed (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: A plain-language request is matched to a mission type
    Given an active charter with the mission type "small-change"
    When a request "please fix the typo on the landing page" is routed
    Then the mission type "small-change" is chosen
    And the person is not asked to name a directive or tactic

  Scenario: A profile is chosen for the request's role
    The client has matched the request to small-change, whose one step asks for the role implementer. Resolving that
    step under the active charter chooses the profile; the person never names one (ADR-0032, ADR-0078 decision 1).
    Given the example pack "built-in" of the charter
    And the org pack "requests" with the file "pack.yaml":
      """
      pack_id: 01M7REQ0000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: requests
      pack_level: org
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "requests" with the file "missions/small-change/small-change.mission-type.yaml":
      """
      schema_version: "1.0"
      id: small-change
      title: Small change
      description: Make one small change a person asked for
      steps:
        - id: change
          title: Make the change
          role: implementer
      """
    And the org pack "requests" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:small-change/change
        kind: action
        label: change
      edges:
      - source: mission_type:small-change
        target: action:small-change/change
        relation: requires
      """
    And the activation "plain" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "requests"}], "selected": {"mission_type": ["small-change"], "agent_profile": ["implementer-ivan"]}}
      """
    When I GET "/activations/plain/mission-types/small-change/actions/change/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """
