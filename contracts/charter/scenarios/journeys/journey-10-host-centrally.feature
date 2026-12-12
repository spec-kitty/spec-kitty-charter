@contract @journey-10
# Journey: docs/context/user-journeys/10-host-centrally.md
Feature: Journey 10 — a team lead hosts the charter service centrally
  A team lead runs the service for the whole team instead of one per worktree. Callers present a token,
  the service fails closed, and the active charter is written through; on a cold start the local copy
  wins and says so. The worktree token guard is in the contract; the
  service half of the write-through is bound but stays @WIP (it passed in the 2026-12-12 qualification run, not in
  the suite), and hosting and a login token are not run.

  Scenario: A request without the token is refused
    When I GET "/info" without the worktree token
    Then the response status is 401
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A request with the token is answered for its worktree
    When I GET "/info"
    Then the response status is 200
    And the field "worktree" of the response body is "scenario-worktree"

  # Qualified 2026-12-12: (b) the login flow and token format are not decided (ADR-0034 decision 5, ADR-0041); see #127 (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: A hosted service refuses a caller without a login token
    Given the service is hosted for the team
    When a caller without a login token reads the active charter
    Then the request is refused and nothing is answered from the packs

  # Qualified 2026-12-12: (d) the service half passed in-process in the qualification run, but no hosted deployment can be run here, and how a
  # hosted caller signs in is not decided (ADR-0034 decision 5) (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: A change to the active charter is written through to the hosted service
    The service half of the write-through (ADR-0033 decision 1, ADR-0084 decision 1): the client replaces the stored
    activation with its updated document, and every later read answers the update. Hosting is a deployment option of
    the same service (ADR-0034), so the scenario holds for either option.
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    And the org pack "qa" with the file "directives/GUARD.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it
      enforcement: required
      """
    And the activation "team" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}]}
      """
    When I PUT "/activations/team" with the stored ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"directive": ["GUARD"]}}
      """
    Then the response status is 200
    When I GET "/activations/team"
    Then the response status is 200
    And the field at "/config/selected/directive" holds exactly the ids:
      """
      GUARD
      """
    When I GET "/activations/team/artifacts/directive/GUARD"
    Then the field at "/state" is "active"
    And the field at "/reason" is "selected"

  # Qualified 2026-12-12: (c) the service's document is the record and a local copy never competes, and ADR-0033's "local wins" is superseded (ADR-0084 decisions 2 and 3); correction proposed (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: On a cold start the local active charter wins visibly
    Given a project whose local active charter differs from the hosted one
    When the hosted service starts cold
    Then the local active charter is used
    And the answer says the local copy won
