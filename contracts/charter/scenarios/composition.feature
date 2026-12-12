@contract @composition
Feature: The compose resolves the configured packs' dependency graph
  One compose is one depends_on closure, across levels (ADR-0053 decision 6, as amended). GET /offering judges
  each configured pack over its own closure (ruling B3-3, #704): it answers the packs whose closure composes in the
  resolver's order, dependencies before the packs that need them, each pack once (FR-019), and every entry carries
  the dependencies its pack.yaml declared, each with the range it declared and the version of the depended-on pack
  the compose resolved for it (FR-020, NFR-002). A closure the resolver cannot serve is never served partially: the
  offering lists it in refusedClosures, naming the pack that broke the graph and why (ADR-0048 decisions 1 and 10,
  ADR-0053 decisions 4, 7, 8 and 9), and serves the other packs. Two packs that cannot compose together but share no
  closure are both served; a closure that holds both, such as an activation naming both, is refused (rulings B3-1
  and B3-5). Every refusal code here has a negative control on the same fixture shape — the happy path that would
  break if the refusal fired wrongly (NFR-005) — so a no-op resolver cannot pass this file.

  Scenario: A shared dependency appears once, before the packs that need it
    The diamond of User Story 1: top depends on left and right, and both depend on apex. Apex is
    answered once, before left and right; the two ranges on apex overlap; every entry carries the
    resolved edges, in the descriptor's declared order.
    Given the org pack "apex" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: apex-pack
      pack_level: org
      """
    And the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 2.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0,<2'
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 3.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      """
    And the org pack "top" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 4.0.0
      parent_pack: null
      name: top-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=2.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '<4.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "packs": [
          {"packId": "apex", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "level": "org", "name": "apex-pack", "version": "1.0.0", "dependsOn": [], "_links": {"artifacts": {"href": "/api/v1/packs/apex/artifacts"}}},
          {"packId": "left", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943S", "level": "org", "name": "left-pack", "version": "2.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "range": ">=1.0,<2", "version": "1.0.0"}], "_links": {"artifacts": {"href": "/api/v1/packs/left/artifacts"}}},
          {"packId": "right", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943T", "level": "org", "name": "right-pack", "version": "3.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "range": ">=1.0", "version": "1.0.0"}], "_links": {"artifacts": {"href": "/api/v1/packs/right/artifacts"}}},
          {"packId": "top", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943V", "level": "org", "name": "top-pack", "version": "4.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943S", "range": ">=2.0", "version": "2.0.0"}, {"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943T", "range": "<4.0", "version": "3.0.0"}], "_links": {"artifacts": {"href": "/api/v1/packs/top/artifacts"}}}
        ],
        "refusedClosures": [],
        "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}
      }
      """

  Scenario: The single built-in tree still loads
    A built-in pack with one graph shard resolves as before (FR-018's scenario level; the
    byte-level ratchet is WP04's).
    Given the built-in pack "core" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the built-in pack "core" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: mission_type:software-dev
        kind: mission_type
        label: software-dev
      edges: []
      """
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {"packs": [{"packId": "core", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "level": "built-in", "name": "core-pack", "version": "1.0.0", "dependsOn": [], "_links": {"artifacts": {"href": "/api/v1/packs/core/artifacts"}}}], "refusedClosures": [], "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}}
      """

  Scenario: A dependency cycle refuses the compose naming a pack on it
    Alpha depends on beta and beta depends on alpha. Two org packs may depend on each other's
    artifacts (a same-level edge is allowed), so the refusal is the cycle, not a level violation;
    the pack named is the first in the stable order that still has outstanding dependencies.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) is on a dependency cycle: `alpha-pack` -> `beta-pack` -> `alpha-pack`"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A dependency no configured pack declares refuses the compose
    Alpha depends on an id no configured pack declares; the refusal names alpha and the missing id.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943X
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_unknown"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) depends on pack `01M4P01D5TWB5FKZGNNQG3943X`, which no configured pack declares"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A broken compose refuses the composed read, while a pack-scoped read of one artifact still answers
    A broken compose never reaches a composed read (operator ruling of 2026-11-03): the offering and the
    references of an artifact are both refused with the composition code. The pack-scoped read of one artifact by
    id resolves no compose, so an author can inspect a broken pack. The control of the refusal is
    the scenario below: the same descriptor with its dependency configured is served.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943X
        range: '>=1.0.0'
      """
    And the org pack "alpha" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_unknown"
    When I GET "/packs/alpha/artifacts/directive/SHARE/references"
    Then the response status is 500
    And the problem code is "pack_dependency_unknown"
    And the field at "/packs/0/name" is "alpha-pack"
    When I GET "/packs/alpha/artifacts/directive/SHARE"
    Then the response status is 200
    And the field "id" of the response body is "SHARE"
    And the field at "/directive/title" is "Share the load"

  Scenario: A declared dependency a configured pack declares resolves
    The negative control of the unknown-dependency and the cycle refusals: the same descriptor with
    the target configured, in range, and one edge instead of two. The dependency comes before the
    pack that needs it even though its pack_id sorts after the dependent's, so the order is the
    resolution's, not the directory listing's. The entry carries the resolved edge: the target's pack_id, the declared
    range and the version that satisfied it.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"
    And the field at "/packs/1/dependsOn/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/dependsOn/0/range" is ">=1.0.0"
    And the field at "/packs/1/dependsOn/0/version" is "1.0.0"

  Scenario: Two ranges on one pack that share no version refuse the compose
    Left asks apex for <2 and right asks apex for >=2: the compose holds one copy of apex, so no
    version can satisfy both, and that fault comes first: it names both declaring packs and both ranges.
    The held version 1.0.0 is then outside right's range too, and since #556 (FR-006) the one refusal
    names every fault of the phase: the first's code and detail, and a header violation per fault. The
    control is the diamond above, whose two ranges on apex overlap.
    Given the org pack "apex" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: apex-pack
      pack_level: org
      """
    And the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '<2'
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=2'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 1 item
    And the field at "/refusedClosures/0/root" is "right"
    And the field at "/refusedClosures/0/code" is "pack_dependency_out_of_range"
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_dependency_out_of_range"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943S) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943T) require pack `apex-pack` (01M4P01D5TWB5FKZGNNQG3943R) in ranges `<2` and `>=2`, which no version satisfies together (2 fault(s); every one is in violations)"
    And the field at "/violations" holds exactly 2 items
    And the field at "/violations/0/code" is "pack_dependency_out_of_range"
    And the field at "/violations/1/code" is "pack_dependency_out_of_range"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943T"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A depends_on range that is no PEP 440 specifier refuses the offering as unreadable
    A malformed range answers the same code whichever path reads the pack: the descriptor rules of
    validate mode run on the offering too, so the answer is pack_unreadable (500), never a
    composition code. The control is the scenario above that resolves a declared dependency in range.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: banana
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the field "detail" of the response body is "pack.yaml of alpha: depends_on[0] range 'banana' is not a PEP 440 version specifier"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: An exact range the held version misses refuses as out-of-range, not unknown
    The target is configured and holds 1.9.0; alpha declares ==2.0.0. The refusal is the range,
    naming alpha, the target and the held version — an unheld version of a configured pack is
    out-of-range, never an unknown dependency.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '==2.0.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.9.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_out_of_range"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) requires pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) in range `==2.0.0`, but `beta-pack` is at version 1.9.0"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/refusedClosures/0/packs/1/packId" is "beta"
    And the field at "/refusedClosures/0/packs/1/name" is "beta-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A range the held version satisfies resolves
    The negative control of the out-of-range refusal: the same fixture with a range 1.9.0 satisfies,
    and the resolved edge reports the satisfying version.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.9.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.9.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/1/dependsOn/0/range" is ">=1.9.0"
    And the field at "/packs/1/dependsOn/0/version" is "1.9.0"

  Scenario: A parent_pack no configured pack declares refuses the compose
    The parent is refused rather than degraded to a root pack; the refusal names the pack and the
    parent id it declared.
    Given the org pack "orphan" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943X
      name: orphan-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "orphan"
    And the field at "/refusedClosures/0/code" is "pack_parent_unresolved"
    And the field at "/refusedClosures/0/detail" is "pack `orphan-pack` (01M4P01D5TWB5FKZGNNQG3943R) names parent_pack `01M4P01D5TWB5FKZGNNQG3943X`, which no configured pack declares"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "orphan"
    And the field at "/refusedClosures/0/packs/0/name" is "orphan-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A parent_pack a configured pack declares resolves, the parent first
    The negative control of the unresolved-parent refusal: the same child with its parent
    configured. The parent is an ordering edge, as a dependency is (the operator ruling of
    2026-11-06): the pack it extends merges before it, whatever the configured order, so child is
    served after root although it is configured before it.
    Given the org pack "root" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: root-pack
      pack_level: org
      """
    And the org pack "child" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: child-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "root"
    And the field at "/packs/1/packId" is "child"

  Scenario: Two packs naming each other as parent_pack refuse the compose as a cycle
    The parent_pack is a cycle edge as a dependency is (the operator ruling of 2026-11-06).
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943S
      name: alpha-pack
      pack_level: org
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) is on a dependency cycle: `alpha-pack` -> `beta-pack` -> `alpha-pack`"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A pack naming itself as its parent_pack refuses the compose as a cycle
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: alpha-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) names itself as its parent_pack"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"

  Scenario: An org pack depending on a project pack refuses the compose
    A pack may take a dependency or a parent only at its own level or one nearer built-in (ADR-0048
    decision 7), so an org pack
    leaning on a project pack is refused, naming both packs and both levels. A same-level edge is
    allowed (spec.md User Story 2 scenario 5 as corrected in 33cbb7d0, data-model.md invariant 3 and
    the resolver agree), and the same-level case is proven by the cycle and diamond scenarios above.
    Given the org pack "house" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943W
        range: '>=1.0.0'
      """
    And the project pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "house"
    And the field at "/refusedClosures/0/code" is "pack_level_violation"
    And the field at "/refusedClosures/0/detail" is "pack `house-pack` (01M4P01D5TWB5FKZGNNQG3943R) at org depends on pack `team-pack` (01M4P01D5TWB5FKZGNNQG3943W) at project; a pack may take a dependency or a parent only at its own level or one nearer built-in"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "house"
    And the field at "/refusedClosures/0/packs/0/name" is "house-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943W"
    And the field at "/refusedClosures/0/packs/1/packId" is "team"
    And the field at "/refusedClosures/0/packs/1/name" is "team-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A project pack depending on an org pack resolves
    The negative control of the level-violation refusal: the same two packs with the dependency
    pointing from the project pack onto the org pack, one level nearer built-in. The org pack is answered first.
    Given the org pack "house" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the project pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "house"
    And the field at "/packs/1/packId" is "team"

  Scenario: An org pack naming a project pack as its parent_pack refuses the compose
    The parent edge follows the same level rule as depends_on (ADR-0048 decision 7): a pack may take
    a parent only at its own level or one nearer built-in. The negative control is the scenario above
    that resolves an org child under an org parent.
    Given the org pack "child" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943W
      name: child-pack
      pack_level: org
      """
    And the project pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "child"
    And the field at "/refusedClosures/0/code" is "pack_level_violation"
    And the field at "/refusedClosures/0/detail" is "pack `child-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org names pack `team-pack` (01M4P01D5TWB5FKZGNNQG3943W) at project as its parent_pack; a pack may take a dependency or a parent only at its own level or one nearer built-in"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/refusedClosures/0/packs/0/packId" is "child"
    And the field at "/refusedClosures/0/packs/0/name" is "child-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943W"
    And the field at "/refusedClosures/0/packs/1/packId" is "team"
    And the field at "/refusedClosures/0/packs/1/name" is "team-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: Two packs declaring one name refuse the compose
    A name is unique inside a compose (data-model invariant 2), so a pack-qualified reference is
    never ambiguous. The refusal names the second pack in the stable order and both pack ids.
    Given the org pack "one" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: shared-house-rules
      pack_level: org
      """
    And the org pack "two" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: shared-house-rules
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "one"}, {"packId": "two"}]}
      """
    Then the response status is 422
    And the problem code is "pack_name_conflict"
    And the field "detail" of the response body is "packs `shared-house-rules` (01M4P01D5TWB5FKZGNNQG3943R) and `shared-house-rules` (01M4P01D5TWB5FKZGNNQG3943S) both declare the name `shared-house-rules`"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "two"
    And the field at "/packs/0/name" is "shared-house-rules"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "one"
    And the field at "/packs/1/name" is "shared-house-rules"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: Two configured packs declaring one pack_id refuse the compose
    A pack_id appears once in a compose (data-model invariant 2); two configured directories
    declaring the same id is a misconfiguration, and the refusal names the id.
    Given the org pack "one" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: one-pack
      pack_level: org
      """
    And the org pack "two" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: two-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "one"
    And the field at "/refusedClosures/0/code" is "pack_duplicate_id"
    And the field at "/refusedClosures/0/detail" is "packs `one-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `two-pack` (01M4P01D5TWB5FKZGNNQG3943R) both declare the pack_id 01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "two"
    And the field at "/refusedClosures/0/packs/0/name" is "two-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/1/packId" is "one"
    And the field at "/refusedClosures/0/packs/1/name" is "one-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: Two configured packs with distinct pack_ids resolve
    The negative control of the duplicate-id and the name-conflict refusals: the same two configured
    packs, each declaring its own id and its own name, served in the stable order. A descriptor that
    declares no depends_on is served with dependsOn [] (offering.feature's ordering scenario).
    Given the org pack "one" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: one-pack
      pack_level: org
      """
    And the org pack "two" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: two-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "one"
    And the field at "/packs/1/packId" is "two"

  Scenario: Two siblings changing one artifact, unsettled, refuse the compose
    WP01's contest (FR-012): left and right, both at org, each declare an overrides edge on the same
    directive in their graphs (an enhances edge is additive and contests nothing, A14), and no pack of the compose declares an overrides edge settling it. A
    conflict must be a decision, not load order, so the compose is refused (500, like every composition refusal) naming both packs
    and the artifact.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/LEFT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT-FIRST
      title: LEFT-FIRST
      intent: LEFT-FIRST
      enforcement: advisory
      """
    And the org pack "left" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:LEFT-FIRST
        kind: directive
        label: LEFT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:LEFT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the org pack "right" with the file "directives/RIGHT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT-FIRST
      title: RIGHT-FIRST
      intent: RIGHT-FIRST
      enforcement: advisory
      """
    And the org pack "right" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:RIGHT-FIRST
        kind: directive
        label: RIGHT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:RIGHT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both change the artifact `directive:software-dev/test-first`, and no pack of the compose declares an overrides edge settling it"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: An overrides edge settling the contest serves the compose
    The negative control of the sibling refusal (User Story 2, scenario 7): the same two siblings
    and the same two graphs, with the distribution pack, which depends on both and which no pack
    depends on (#358), declaring the overrides edge that names the winning member. The compose is
    served, the members before the distribution pack.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/LEFT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT-FIRST
      title: LEFT-FIRST
      intent: LEFT-FIRST
      enforcement: advisory
      """
    And the org pack "left" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:LEFT-FIRST
        kind: directive
        label: LEFT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:LEFT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the org pack "right" with the file "directives/RIGHT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT-FIRST
      title: RIGHT-FIRST
      intent: RIGHT-FIRST
      enforcement: advisory
      """
    And the org pack "right" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:RIGHT-FIRST
        kind: directive
        label: RIGHT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:RIGHT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the org pack "settler" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: settler-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:software-dev/test-first
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "left"
    And the field at "/packs/1/packId" is "right"
    And the field at "/packs/2/packId" is "settler"

  Scenario: Two siblings defining one artifact, unsettled, refuse the compose
    Two packs at one configured level that both hold the directive SHARE contest it (ruling 13): the
    compose is refused, naming both packs and the artifact, as for two siblings changing one artifact.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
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
    And the org pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both define the artifact `directive:SHARE`, and no pack of the compose declares an overrides edge settling it"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A member's overrides edge does not settle a contest, and the refusal names the member
    #358, operator ruling (a) as refined on 2026-11-18: the distribution pack is derived, the pack that
    depends on every contestant and that no pack of the contest's level depends on, and only its
    overrides edge settles a sibling contest. Here member declares the edge naming left, and the
    distribution pack dist depends on left, right and member, so member is not the distribution pack:
    the contest stays unsettled, and the refusal names member first, the pack that broke the rule.
    The distribution-pack control is the scenario above that settles the contest.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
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
    And the org pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "member" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: member-pack
      pack_level: org
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    And the org pack "dist" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943V
        range: '>=1.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "dist"
    And the field at "/refusedClosures/0/code" is "pack_sibling_conflict"
    And the field at "/refusedClosures/0/detail" is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both define the artifact `directive:SHARE`, and an overrides edge settling it is declared by pack `member-pack` (01M4P01D5TWB5FKZGNNQG3943V), which is not the distribution pack, the pack that depends on every contestant and that no pack of the contest's level depends on"
    And the field at "/refusedClosures/0/packs/0/packId" is "member"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943V"
    And the field at "/refusedClosures/0/packs/1/packId" is "right"
    And the field at "/refusedClosures/0/packs/2/packId" is "left"

  Scenario: A contestant's overrides edge does not settle its own contest
    #358: a contestant cannot decide its own contest, even when nothing depends on it. left declares
    the edge naming itself; with no distribution pack the contest stays unsettled and the refusal
    names left first, as the declaring pack.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    And the org pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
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
    And the org pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both define the artifact `directive:SHARE`, and an overrides edge settling it is declared by pack `left-pack` (01M4P01D5TWB5FKZGNNQG3943R), which is not the distribution pack, the pack that depends on every contestant and that no pack of the contest's level depends on"
    And the field at "/packs/0/packId" is "left"
    And the field at "/packs/1/packId" is "right"

  Scenario: Two distribution packs settling one artifact refuse the compose
    #358: two packs that both depend on the siblings and that no pack depends on are two distribution
    packs. Both settle directive:SHARE, naming the same winner, and the compose is refused
    pack_sibling_conflict naming both first.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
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
    And the org pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "dist" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    And the org pack "other" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: other-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}, {"packId": "other"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both define the artifact `directive:SHARE`, and overrides edges settling it are declared by packs `dist-pack` (01M4P01D5TWB5FKZGNNQG3943T) and `other-pack` (01M4P01D5TWB5FKZGNNQG3943W), more than one distribution pack, and only one may settle a contest"
    And the field at "/packs/0/packId" is "dist"
    And the field at "/packs/1/packId" is "other"
    And the field at "/packs/2/packId" is "right"

  Scenario: On charter's example packs, the project settles the org contest as the distribution pack
    #358, ADR-0070, the canonical settlement: org-base and org-alt both define styleguide:reasons-canvas-writing
    at org, so they contest it. The project pack depends on both, and no org pack depends on it, so it is their
    distribution pack, and its overrides entry names org-base. The compose is served, the members before the
    distribution pack. The control is the next scenario, the same org packs with no distribution pack.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    And the example pack "project" of the charter
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "built-in"
    And the field at "/packs/1/packId" is "org-alt"
    And the field at "/packs/2/packId" is "org-base"
    And the field at "/packs/3/packId" is "project"

  Scenario: On charter's example packs, the org contest without its distribution pack refuses the compose
    #358: the control of the scenario above. Without the project pack, nothing settles the contest of org-base and
    org-alt over styleguide:reasons-canvas-writing, and the compose is refused, naming both.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "org-base"}, {"packId": "org-alt"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `org-alt` (01M74H0000000000000000RG2A) and `org-base` (01M6Y9ACNAAD96XPNQS0XWP2FF) at org both define the artifact `styleguide:reasons-canvas-writing`, and no pack of the compose declares an overrides edge settling it"
    And the field at "/packs/0/packId" is "org-base"
    And the field at "/packs/1/packId" is "org-alt"

  Scenario: An org pack and a project pack defining one artifact compose as a layer override
    The negative control of the duplicate-definition refusal: the same directive held at two
    different levels is the layer override of ADR-0053 decision 6, not a sibling conflict. Both packs are
    served, the org pack first.
    Given the org pack "house" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the org pack "house" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the project pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    And the project pack "team" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "house"
    And the field at "/packs/1/packId" is "team"

  Scenario: Two siblings holding one preset id refuse the compose
    Two org packs related by no parent_pack both hold the preset "team": neither would win by anything but
    load order, so the compose is refused (the operator ruling of 2026-11-06), as two siblings that define
    one artifact are. The pack named first is the second contestant in the stable order.
    Given the org pack "left" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the org pack "left" with the file "directives/LEFT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "left" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The left copy of the team preset.
      activated_directives:
        - id: LEFT_ONLY
          must_have: true
      """
    And the org pack "right" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the org pack "right" with the file "directives/RIGHT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "right" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The right copy of the team preset.
      activated_directives:
        - id: RIGHT_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) at org both hold the preset `team`, and neither extends the other by parent_pack"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/1/packId" is "left"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A child pack and the parent_pack it extends may hold one preset id
    The negative control of the preset contest: the child extends the parent, so it merges after it and its copy
    takes the place of the parent's. Both packs are served, the parent first.
    Given the org pack "parent" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: parent-pack
      pack_level: org
      """
    And the org pack "parent" with the file "directives/PARENT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: PARENT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "parent" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The parent copy of the team preset.
      activated_directives:
        - id: PARENT_ONLY
          must_have: true
      """
    And the org pack "child" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: child-pack
      pack_level: org
      """
    And the org pack "child" with the file "directives/CHILD_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: CHILD_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "child" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The child copy of the team preset.
      activated_directives:
        - id: CHILD_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "parent"
    And the field at "/packs/1/packId" is "child"

  Scenario: An org pack and a project pack holding one preset id compose as a layer override
    The cross-level negative control: a preset id held at two levels is the layer override of ADR-0053 decision 6
    and ADR-0059 D3, not a contest. Both packs are served, the org pack first.
    Given the org pack "house" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the org pack "house" with the file "directives/HOUSE_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: HOUSE_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "house" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The house copy of the team preset.
      activated_directives:
        - id: HOUSE_ONLY
          must_have: true
      """
    And the project pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    And the project pack "team" with the file "directives/TEAM_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: TEAM_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the project pack "team" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The team copy of the team preset.
      activated_directives:
        - id: TEAM_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "house"
    And the field at "/packs/1/packId" is "team"

  Scenario: The compose is the closure of the activated packs, not every available pack
    FR-011: the catalog is the set of available packs and the activated packs are the closure's roots.
    A pack that is neither activated nor depended on is available but is not in the compose: the
    activation's closure read (#360) lists beta, which alpha depends on, then alpha, and not gamma.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "gamma" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: gamma-pack
      pack_level: org
      """
    And the project activates the pack "alpha"
    When I GET "/activations/project/packs"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"
    And the answer holds exactly 2 packs

  Scenario: A bare cross-pack reference is refused naming the holding pack
    SC-004's refusal half (FR-015), on the two-pack fixture shared with the two scenarios below: alpha's
    graph writes the bare reference directive:SHARE, which only beta holds. A reference to another
    pack's artifact must be written pack-qualified, so the compose is refused, naming the holding
    pack, rather than resolving by load order.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: directive:SHARE
        relation: scope
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the bare reference `directive:SHARE`, which resolves only in pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S); a cross-pack reference is written pack-qualified"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"
    And the response has no "Charter-Source-Fingerprint" header


  Scenario: A pack-qualified reference outside the referring pack's closure is refused naming the missing pack
    SC-004's second refusal (FR-017): the same fixture, with alpha writing beta-pack::directive:SHARE but
    declaring no depends_on. Beta is in the compose, yet not in alpha's own depends_on closure, so
    alpha may not rely on it: the compose is refused, naming beta.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_pack_missing"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `beta-pack::directive:SHARE`, but pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) is outside its depends_on closure"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"
    And the response has no "Charter-Source-Fingerprint" header


  Scenario: Every reference fault of the compose is named in the one refusal
    #556 (FR-006, D1, US5): alpha declares no depends_on and writes three faulty references, a bare one that
    resolves only in beta, one qualified with beta (outside alpha's closure) and one qualified with a pack the
    compose does not hold. The offering is refused once with the first fault's code, and its violations name
    every fault, a header per fault. The negative control is the scenario before: one fault is answered with
    no violations and the plain detail.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: directive:SHARE
        relation: scope
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      - source: action:software-dev/implement
        target: gone-pack::directive:SHARE
        relation: scope
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field at "/violations" holds exactly 3 items
    And the field at "/violations/0/code" is "pack_reference_unqualified"
    And the field at "/violations/1/code" is "pack_reference_pack_missing"
    And the field at "/violations/2/code" is "pack_reference_pack_missing"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/1/packId" is "beta"

  Scenario: A pack-qualified reference inside the closure resolves
    SC-004's control (FR-013, FR-017), on the same fixture: alpha now declares depends_on beta, so the
    reference beta-pack::directive:SHARE is inside its closure and the compose is served, beta before alpha.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"

  Scenario: A pack-qualified reference to an artifact the named pack does not hold is refused naming both packs
    The control is the scenario above (ADR-0048 decision 2). Alpha depends on beta and writes
    beta-pack::directive:SHARE, so beta is inside its closure, but beta holds no directive SHARE: the compose is
    refused, naming alpha, the pack that wrote the reference, then beta, the pack that does not hold it.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_reference_artifact_missing"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `beta-pack::directive:SHARE`, but pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) does not hold `directive:SHARE`"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/refusedClosures/0/packs/1/packId" is "beta"
    And the field at "/refusedClosures/0/packs/1/name" is "beta-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario Outline: A relationship whose target the compose cannot resolve is refused 422 before anything is written
    The registration judges its own to against the compose of the pack it writes into (FR-017), so an edge
    the next offering read would refuse never lands. That compose is alpha's own closure (ruling B3-1, #704).
    alpha depends on beta and not on gamma: a qualifier naming gamma names no pack of that closure, so the
    refusal names alpha alone; a bare SHARE only beta holds is unqualified, and beta-pack::NOPE names a pack
    of the closure that does not hold it. Each of the three reference codes answers 422 on putPackRelationship
    (the contract's x-refusal operations map) where the reads answer 500, and the packs member names alpha
    first. The refused write changed nothing: the same remembered ETag still registers a target no pack holds,
    which is external.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "gamma" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: gamma-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "directives/MINE.directive.yaml":
      """
      schema_version: '1.0'
      id: MINE
      title: Mine
      intent: Mine
      enforcement: required
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    Then the contract says "<code>" is answered with status 422 by the operation "putPackRelationship"
    And the contract says "<code>" is answered with status 500
    When I GET "/packs/alpha/artifacts/directive/MINE"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/alpha/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:MINE", "to": "<to>", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "<code>"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/<last>/descriptorPackId" is "<last descriptor>"
    And the field at "/packs/<last>/packId" is "<last pack>"
    And the field at "/packs" holds exactly <count> items
    When I PUT "/packs/alpha/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:MINE", "to": "directive:ELSEWHERE", "type": "requires"}
      """
    Then the response status is 201

    Examples:
      | code                            | to                          | count | last | last pack | last descriptor            |
      | pack_reference_pack_missing     | gamma-pack::directive:SHARE | 1     | 0    | alpha     | 01M4P01D5TWB5FKZGNNQG3943R |
      | pack_reference_unqualified      | directive:SHARE             | 2     | 1    | beta      | 01M4P01D5TWB5FKZGNNQG3943S |
      | pack_reference_artifact_missing | beta-pack::directive:NOPE   | 2     | 1    | beta      | 01M4P01D5TWB5FKZGNNQG3943S |

  Scenario: The references of an artifact are read across packs, each resolved through the compose
    A composed read (operator ruling of 2026-11-03). Alpha depends on beta, and alpha's graph document relates its
    directive USE to beta-pack::SHARE (ADR-0064): the read answers the edge's target as written, under the edge's
    relation, held by beta, resolved to the bare URN, and its artifact link reads beta's directive. The artifact the
    read is asked for must exist, exactly as for the pack-scoped read.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the org pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:USE
        target: beta-pack::directive:SHARE
        relation: suggests
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "beta-pack::directive:SHARE"
    And the field at "/items/0/relation" is "suggests"
    And the field at "/items/0/urn" is "directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "beta"
    And the field at "/items/0/holdingPack/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/items/0/holdingPack/name" is "beta-pack"
    And the field at "/items/0/_links/artifact/href" is "/api/v1/packs/beta/artifacts/directive/SHARE"
    And following the link "artifact" of every element of "items" answers 200
    When I GET "/packs/alpha/artifacts/directive/NOPE/references"
    Then the response status is 404
    And the problem code is "directive_not_found"

  Scenario: A bare reference is held by the pack that writes it, which shadows another pack's artifact of that id
    FR-014: alpha (project) and beta (org) both hold directive SHARE, and alpha's graph document relates USE to it
    bare. The read answers alpha as the holding pack, with no refusal, and its artifact link reads alpha's directive.
    alpha's own SHARE is related to beta-pack::SHARE, a qualified reference to another pack's artifact of the same
    id: legal (R2), not a self-loop, and it resolves to beta.
    Given the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the project pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Beta's share
      intent: Share it
      enforcement: required
      """
    And the project pack "alpha" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Alpha's share
      intent: Share it
      enforcement: required
      """
    And the project pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the project pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:SHARE
        target: beta-pack::directive:SHARE
        relation: suggests
      - source: directive:USE
        target: directive:SHARE
        relation: suggests
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "alpha"
    And the field at "/items/0/_links/artifact/href" is "/api/v1/packs/alpha/artifacts/directive/SHARE"
    When I GET "/packs/alpha/artifacts/directive/SHARE"
    Then the response status is 200
    And the field at "/directive/title" is "Alpha's share"
    When I GET "/packs/alpha/artifacts/directive/SHARE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "beta-pack::directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "beta"

  Scenario: A qualified reference naming a pack absent from the compose refuses the composed read
    The refusal is the compose's, raised when it resolves (FR-017): the references read is refused with the same
    pack_reference_pack_missing as the offering, naming alpha, the pack that wrote the reference. The pack-scoped read
    of the same directive still answers.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the org pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:USE
        target: ghost-pack::directive:SHARE
        relation: suggests
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 500
    And the problem code is "pack_reference_pack_missing"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `ghost-pack::directive:SHARE`, but the compose holds no pack named `ghost-pack`"
    And the field at "/packs/0/name" is "alpha-pack"
    And the response has no "Charter-Source-Fingerprint" header
    When I GET "/packs/alpha/artifacts/directive/USE"
    Then the response status is 200

  Scenario: A bare cross-pack edge from a tactic is refused naming the holding pack
    The same refusal as above (FR-015), from a tactic: alpha's graph document relates its tactic to directive
    SHARE bare, and only beta holds it. A graph edge is the one carrier of a reference (ADR-0064).
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "alpha" with the file "uses-share.tactic.yaml":
      """
      id: uses-share
      schema_version: '1.0'
      name: Uses share
      steps:
        - title: Only step
      """
    And the org pack "alpha" with the file "tactic.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: tactic:uses-share
        target: directive:SHARE
        relation: suggests
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the bare reference `directive:SHARE`, which resolves only in pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S); a cross-pack reference is written pack-qualified"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"

  Scenario: A pack-qualified edge from a tactic inside the closure resolves
    The control of the scenario above (FR-013, FR-017): the same tactic is related to the directive
    pack-qualified, and alpha declares depends_on beta, so the compose is served, beta before alpha.
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the org pack "beta" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the org pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the org pack "alpha" with the file "uses-share.tactic.yaml":
      """
      id: uses-share
      schema_version: '1.0'
      name: Uses share
      steps:
        - title: Only step
      """
    And the org pack "alpha" with the file "tactic.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: tactic:uses-share
        target: beta-pack::directive:SHARE
        relation: suggests
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"

  Scenario: Two packs that define one artifact but share no closure are both served, and only a closure holding both is refused
    #704, rulings B3-1, B3-2, B3-3 and B3-5: u, v1 and v3 are org packs, none depends on another, and v1 and v3 both
    define directive:C1. Each closure composes, so the offering serves all three and the references of u's artifact
    answer. An activation naming v1 and v3 proposes a closure that does not compose, so the write is refused 422
    pack_sibling_conflict and nothing is stored. Once w depends on both, w's own closure is the one the offering
    reports, and the others are still served.
    Given the org pack "u" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: u-pack
      pack_level: org
      """
    And the org pack "u" with the file "directives/U1.directive.yaml":
      """
      schema_version: '1.0'
      id: U1
      title: Unrelated
      intent: Do it
      enforcement: required
      """
    And the org pack "v1" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: v1-pack
      pack_level: org
      """
    And the org pack "v1" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The first C1
      intent: Do it
      enforcement: required
      """
    And the org pack "v3" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: v3-pack
      pack_level: org
      """
    And the org pack "v3" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The second C1
      intent: Do it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs" holds exactly 3 items
    And the field at "/refusedClosures" holds exactly 0 items
    When I GET "/packs/u/artifacts/directive/U1/references"
    Then the response status is 200
    When I GET "/packs/v1/artifacts/directive/C1/references"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "v1"}, {"packId": "v3"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/packs/0/packId" is "v3"
    And the field at "/packs/1/packId" is "v1"
    When I GET "/activations/both"
    Then the response status is 404
    When I PUT "/activations/one" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "v1"}], "selected": {"directive": ["C1"]}}
      """
    Then the response status is 201
    Given the org pack "w" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: w-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs" holds exactly 3 items
    And the field at "/packs/0/packId" is "u"
    And the field at "/packs/1/packId" is "v1"
    And the field at "/packs/2/packId" is "v3"
    And the field at "/refusedClosures" holds exactly 1 item
    And the field at "/refusedClosures/0/root" is "w"
    And the field at "/refusedClosures/0/code" is "pack_sibling_conflict"
    And the field at "/refusedClosures/0/packs/0/packId" is "v3"
    And the field at "/refusedClosures/0/packs/1/packId" is "v1"
    When I GET "/activations/one/artifacts?kind=directive"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:C1
      """

  Scenario: A relationship write is judged over its own pack's closure, never an unrelated sibling's collision
    #704, ruling B3-1: v1 and v3 are org packs that both define directive:C1 and share no closure with u, so the
    relationship u writes between its own directives is registered. w depends on both, so w's own closure holds the
    collision, and the relationship w writes between its own directives is refused 422 pack_sibling_conflict (the
    contract's x-refusal operations map) naming v3 and v1. Nothing is written: the same remembered ETag is still
    current, so the repeated write is judged again rather than answered 412.
    Given the org pack "u" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: u-pack
      pack_level: org
      """
    And the org pack "u" with the file "directives/U1.directive.yaml":
      """
      schema_version: '1.0'
      id: U1
      title: Unrelated
      intent: Do it
      enforcement: required
      """
    And the org pack "u" with the file "directives/U2.directive.yaml":
      """
      schema_version: '1.0'
      id: U2
      title: Unrelated too
      intent: Do it
      enforcement: required
      """
    And the org pack "v1" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: v1-pack
      pack_level: org
      """
    And the org pack "v1" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The first C1
      intent: Do it
      enforcement: required
      """
    And the org pack "v3" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: v3-pack
      pack_level: org
      """
    And the org pack "v3" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The second C1
      intent: Do it
      enforcement: required
      """
    And the org pack "w" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: w-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0.0'
      """
    And the org pack "w" with the file "directives/W1.directive.yaml":
      """
      schema_version: '1.0'
      id: W1
      title: Built on both
      intent: Do it
      enforcement: required
      """
    And the org pack "w" with the file "directives/W2.directive.yaml":
      """
      schema_version: '1.0'
      id: W2
      title: Built on both too
      intent: Do it
      enforcement: required
      """
    When I GET "/packs/u/artifacts/directive/U1"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/u/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:U1", "to": "directive:U2", "type": "requires"}
      """
    Then the response status is 201
    When I GET "/packs/w/artifacts/directive/W1"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/w/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:W1", "to": "directive:W2", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/packs/0/packId" is "v3"
    And the field at "/packs/1/packId" is "v1"
    When I PUT "/packs/w/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:W1", "to": "directive:W2", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
