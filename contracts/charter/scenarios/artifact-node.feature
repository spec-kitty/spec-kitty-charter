@contract
Feature: The item and references reads serve the provenance and tags a node declares
  A graph shard node may declare where it came from (provenance) and tags (ADR-0045 decision 3). The item reads, in a
  pack and under an activation, and the references reads serve them as node, so a client attributes an artifact
  without reading the pack's files. A node that declares neither, and an artifact no shard declares, have no node
  member. The first declaration in the pack's shards, by file name, is the one served. When a graph document of the
  pack cannot be read, the pack item read serves no node and says why in a node_attribution_indeterminate diagnostic.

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
    And the response body has no field at "/diagnostics"

  Scenario: A node that declares neither has no node member
    Every graph document of the pack reads, so the absent node means the node declares neither field: the read
    carries no diagnostics.
    When I GET "/packs/qa/artifacts/directive/PLAIN"
    Then the response status is 200
    And the response body has no field at "/node"
    And the response body has no field at "/diagnostics"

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

  Scenario: A graph document that cannot be read does not refuse the pack item read, which then serves no node and says why
    Operator ruling of 2026-11-04: a read scoped to a pack judges only the artifact it names. The node is served only
    when every graph document of the pack reads; otherwise the read names the documents that cannot be read in a
    node_attribution_indeterminate diagnostic, so a client tells an attribution it cannot know from a node that
    declares nothing. The references read, a composed read, refuses the pack.
    Given the org pack "qa" with the file "c-broken.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:PLAIN
        kind: directive
        label: Plain
        provenance: an unreadable shard, never served
      edges:
      - source: directive:PLAIN
        target: directive:SOURCED
        relation: no-such-relation
      """
    When I GET "/packs/qa/artifacts/directive/SOURCED"
    Then the response status is 200
    And the response body has no field at "/node"
    And the field at "/diagnostics" holds exactly 1 item
    And the field at "/diagnostics/0/code" is "node_attribution_indeterminate"
    And the field at "/diagnostics/0/detail" contains "c-broken.graph.yaml"
    When I GET "/packs/qa/artifacts/directive/PLAIN"
    Then the response status is 200
    And the response body has no field at "/node"
    And the field at "/diagnostics" holds exactly 1 item
    And the field at "/diagnostics/0/code" is "node_attribution_indeterminate"
    And the field at "/diagnostics/0/detail" contains "c-broken.graph.yaml"
    When I GET "/packs/qa/artifacts/directive/PLAIN/references"
    Then the response status is 500
    And the problem code is "pack_unreadable"

  Scenario: When the shard that holds the first declaration cannot be read, a later shard's node is not served in its place
    The first declaration of SOURCED is in a-nodes, which cannot be read; b-nodes declares SOURCED too and reads. Its
    provenance is not the artifact's attribution, so the pack item read serves no node, and its diagnostic names
    a-nodes.
    Given the org pack "qa" with the file "a-nodes.graph.yaml":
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
        relation: no-such-relation
      """
    When I GET "/packs/qa/artifacts/directive/SOURCED"
    Then the response status is 200
    And the response body has no field at "/node"
    And the field at "/diagnostics" holds exactly 1 item
    And the field at "/diagnostics/0/code" is "node_attribution_indeterminate"
    And the field at "/diagnostics/0/detail" contains "a-nodes.graph.yaml"
    When I GET "/packs/qa/artifacts/directive/SOURCED/references"
    Then the response status is 500
    And the problem code is "pack_unreadable"

  Scenario: A node that declares only one of the two fields is served with that field alone
    A blank provenance or tag counts as none, so the node whose only tag is blank has no node member.
    Given the org pack "qa" with the file "directives/ORIGIN.directive.yaml":
      """
      schema_version: '1.0'
      id: ORIGIN
      title: Origin
      intent: A directive whose node declares a provenance and no tags
      enforcement: required
      """
    And the org pack "qa" with the file "directives/TAGGED.directive.yaml":
      """
      schema_version: '1.0'
      id: TAGGED
      title: Tagged
      intent: A directive whose node declares tags and no provenance
      enforcement: required
      """
    And the org pack "qa" with the file "directives/BLANK.directive.yaml":
      """
      schema_version: '1.0'
      id: BLANK
      title: Blank
      intent: A directive whose node declares a blank provenance and a blank tag
      enforcement: required
      """
    And the org pack "qa" with the file "half.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:ORIGIN
        kind: directive
        label: Origin
        provenance: interview/2026-12-12#statement-4
      - urn: directive:TAGGED
        kind: directive
        label: Tagged
        tags: [confirmed, ' ']
      - urn: directive:BLANK
        kind: directive
        label: Blank
        provenance: ' '
        tags: [' ']
      edges: []
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"directive": ["ORIGIN", "TAGGED", "BLANK"]}}
      """
    When I GET "/packs/qa/artifacts/directive/ORIGIN"
    Then the response status is 200
    And the field at "/node/provenance" is "interview/2026-12-12#statement-4"
    And the response body has no field at "/node/tags"
    When I GET "/activations/a-1/artifacts/directive/ORIGIN"
    Then the response status is 200
    And the field at "/node/provenance" is "interview/2026-12-12#statement-4"
    And the response body has no field at "/node/tags"
    When I GET "/packs/qa/artifacts/directive/TAGGED"
    Then the response status is 200
    And the response body has no field at "/node/provenance"
    And the field at "/node/tags" holds exactly the ids:
      """
      confirmed
      """
    When I GET "/activations/a-1/artifacts/directive/TAGGED"
    Then the response status is 200
    And the response body has no field at "/node/provenance"
    And the field at "/node/tags" holds exactly the ids:
      """
      confirmed
      """
    When I GET "/packs/qa/artifacts/directive/BLANK"
    Then the response status is 200
    And the response body has no field at "/node"
    When I GET "/activations/a-1/artifacts/directive/BLANK"
    Then the response status is 200
    And the response body has no field at "/node"

  Scenario: The winner's pack, the holding pack and the referring pack each serve their own node
    Org pack base and project pack proj both hold directive TRACED, and each declares a provenance for it; proj's
    CITES requires base's copy. The item read under the activation serves the node of the winner's pack, proj; a
    reference to base's copy serves the node of base, the pack holdingPack names, on both references reads; and an
    inline body is what its artifact link answers, node included.
    Given the org pack "base" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      pack_level: org
      """
    And the org pack "base" with the file "directives/TRACED.directive.yaml":
      """
      schema_version: '1.0'
      id: TRACED
      title: Traced at org
      intent: The org's copy
      enforcement: required
      """
    And the org pack "base" with the file "base.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:TRACED
        kind: directive
        label: Traced at org
        provenance: base-origin
      edges: []
      """
    And the project pack "proj" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the project pack "proj" with the file "directives/TRACED.directive.yaml":
      """
      schema_version: '1.0'
      id: TRACED
      title: Traced at project
      intent: The project's copy
      enforcement: required
      """
    And the project pack "proj" with the file "directives/CITES.directive.yaml":
      """
      schema_version: '1.0'
      id: CITES
      title: Cites
      intent: A directive that requires the org's copy of TRACED
      enforcement: required
      """
    And the project pack "proj" with the file "proj.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:TRACED
        kind: directive
        label: Traced at project
        provenance: proj-origin
      - urn: directive:CITES
        kind: directive
        label: Cites
      edges:
      - source: directive:CITES
        target: base-pack::directive:TRACED
        relation: requires
      """
    And the activation "a-2" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "base"}, {"packId": "proj"}], "selected": {"directive": ["TRACED", "CITES"]}}
      """
    When I GET "/packs/base/artifacts/directive/TRACED"
    Then the response status is 200
    And the field at "/node/provenance" is "base-origin"
    When I GET "/packs/proj/artifacts/directive/TRACED"
    Then the response status is 200
    And the field at "/node/provenance" is "proj-origin"
    When I GET "/activations/a-2/artifacts/directive/TRACED"
    Then the response status is 200
    And the field at "/packId" is "proj"
    And the field at "/node/provenance" is "proj-origin"
    When I GET "/activations/a-2/artifacts/directive/CITES/references"
    Then the response status is 200
    And the field at "/items/0/urn" is "directive:TRACED"
    And the field at "/items/0/holdingPack/packId" is "base"
    And the field at "/items/0/node/provenance" is "base-origin"
    When I GET "/packs/proj/artifacts/directive/CITES/references"
    Then the response status is 200
    And the field at "/items/0/holdingPack/packId" is "base"
    And the field at "/items/0/node/provenance" is "base-origin"
    When I GET "/activations/a-2/artifacts/directive/TRACED?include=body"
    Then the response status is 200
    And the field at "/body/packId" is "proj"
    And the field at "/body/node/provenance" is "proj-origin"
    And the field at "/body" is what the link "artifact" answers
    When I GET "/activations/a-2/artifacts?kind=directive&include=body"
    Then the response status is 200
    And the field at "/items/1/artifactId" is "TRACED"
    And the response body has no field at "/items/1/node"
    And the field at "/items/1/body/node/provenance" is "proj-origin"
    And the response body has no field at "/items/0/body/node"
    And each item of "items" carries as its body what its artifact link answers, and 2 or more do

  Scenario: The effective skill, glossary context, glossary term and agent profile reads serve the winner's node
    A glossary term is no graph node: its read serves the node of the context that holds it.
    Given the org pack "qa" with the file "skills/land-pr.skill.yaml":
      """
      schema_version: "1.0"
      id: land-pr
      title: Land a PR
      description: Lands a pull request.
      form: prompt
      body_path: land-pr.skill.md
      """
    And the org pack "qa" with the file "skills/land-pr.skill.md":
      """
      Land the pull request.
      """
    And the org pack "qa" with the file "glossaries/house.glossary.yaml":
      """
      schema_version: '1.0'
      id: house
      name: House terms
      description: The vocabulary of the house.
      terms:
        - id: mission
          name: mission
          definition: A unit of planned work.
          status: active
      """
    And the org pack "qa" with the file "agent_profiles/jenny.agent.yaml":
      """
      profile-id: jenny
      name: Java Jenny
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Java
      """
    And the org pack "qa" with the file "kinds.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: skill:land-pr
        kind: skill
        label: Land a PR
        provenance: skill-origin
        tags: [skill-tag]
      - urn: glossary_context:house
        kind: glossary_context
        label: House terms
        provenance: glossary-origin
        tags: [glossary-tag]
      - urn: agent_profile:jenny
        kind: agent_profile
        label: Java Jenny
        provenance: profile-origin
        tags: [profile-tag]
      edges: []
      """
    And the activation "a-3" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"skill": ["land-pr"], "glossary": ["house"], "agent_profile": ["jenny"]}}
      """
    When I GET "/activations/a-3/artifacts/skill/land-pr"
    Then the response status is 200
    And the field at "/node/provenance" is "skill-origin"
    And the field at "/node/tags/0" is "skill-tag"
    When I GET "/activations/a-3/artifacts/glossary/house"
    Then the response status is 200
    And the field at "/node/provenance" is "glossary-origin"
    And the field at "/node/tags/0" is "glossary-tag"
    When I GET "/activations/a-3/artifacts/glossary/house/terms/mission"
    Then the response status is 200
    And the field at "/node/provenance" is "glossary-origin"
    And the field at "/node/tags/0" is "glossary-tag"
    When I GET "/activations/a-3/artifacts/agent_profile/jenny"
    Then the response status is 200
    And the field at "/node/provenance" is "profile-origin"
    And the field at "/node/tags/0" is "profile-tag"

  Scenario: The pack item read's ETag moves when a graph shard changes the node
    The pack revision digests the root graph shards, so a client that kept the item re-reads it when its node changes.
    When I GET "/packs/qa/artifacts/directive/SOURCED"
    Then the response status is 200
    When I remember the header "ETag"
    Given the org pack "qa" with the file "a-nodes.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:SOURCED
        kind: directive
        label: Sourced
        provenance: interview/2026-12-13#statement-1
      edges: []
      """
    When I GET "/packs/qa/artifacts/directive/SOURCED"
    Then the response status is 200
    And the field at "/node/provenance" is "interview/2026-12-13#statement-1"
    And the response body has no field at "/node/tags"
    And the response header "ETag" differs from the remembered header
