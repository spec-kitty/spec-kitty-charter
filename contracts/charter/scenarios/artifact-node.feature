@contract
Feature: The item and references reads serve the provenance and tags a node declares
  A graph shard node may declare where it came from (provenance) and tags (ADR-0045 decision 3). The item reads, in a
  pack and under an activation, and the references reads serve them as node, so a client attributes an artifact
  without reading the pack's files. A node that declares neither, and an artifact no shard declares, have no node
  member. The first declaration in the pack's shards, by file name, is the one served.

  Background:
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the org pack "qa" with the file "directives/SOURCED.directive.yaml":
      """
      schema_version: '1.0'
      id: SOURCED
      title: Sourced
      intent: A directive whose node says where it came from
      enforcement: required
      """
    And the org pack "qa" with the file "directives/PLAIN.directive.yaml":
      """
      schema_version: '1.0'
      id: PLAIN
      title: Plain
      intent: A directive whose node declares nothing
      enforcement: required
      """
    And the org pack "qa" with the file "a-nodes.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:SOURCED
        kind: directive
        label: Sourced
        provenance: interview/2026-12-12#statement-3
        tags: [interviewee, confirmed]
      - urn: directive:PLAIN
        kind: directive
        label: Plain
      edges:
      - source: directive:PLAIN
        target: directive:SOURCED
        relation: requires
      """
    And the org pack "qa" with the file "b-nodes.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:SOURCED
        kind: directive
        label: Sourced again
        provenance: a later shard, never served
      edges: []
      """

  Scenario: The pack item read serves the node's provenance and tags
    When I GET "/packs/qa/artifacts/directive/SOURCED"
    Then the response status is 200
    And the field at "/node/provenance" is "interview/2026-12-12#statement-3"
    And the field at "/node/tags" holds exactly the ids:
      """
      interviewee
      confirmed
      """

  Scenario: A node that declares neither has no node member
    When I GET "/packs/qa/artifacts/directive/PLAIN"
    Then the response status is 200
    And the response body has no field at "/node"

  Scenario: The pack references read serves the target's node
    When I GET "/packs/qa/artifacts/directive/PLAIN/references"
    Then the response status is 200
    And the field at "/items/0/urn" is "directive:SOURCED"
    And the field at "/items/0/node/provenance" is "interview/2026-12-12#statement-3"

  Scenario: Under an activation, the item read serves the winner's node and the references read the holding pack's
    Given the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"directive": ["SOURCED", "PLAIN"]}}
      """
    When I GET "/activations/a-1/artifacts/directive/SOURCED"
    Then the response status is 200
    And the field at "/node/provenance" is "interview/2026-12-12#statement-3"
    And the field at "/node/tags" holds exactly the ids:
      """
      interviewee
      confirmed
      """
    When I GET "/activations/a-1/artifacts/directive/PLAIN"
    Then the response status is 200
    And the response body has no field at "/node"
    When I GET "/activations/a-1/artifacts/directive/PLAIN/references"
    Then the response status is 200
    And the field at "/items/0/node/provenance" is "interview/2026-12-12#statement-3"
