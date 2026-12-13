@contract
Feature: Scoped tokens: each token calls the operations its scopes cover
  Every operation declares one security requirement (ADR-0087): no scope (getApiRoot, getServiceInfo and
  getOpenApiDocument, any valid token) or one of offering:read, offering:publish (A1, publication), activation:read,
  activation:compose (A2, establishing an activation's packs and undoing what it has established) and
  activation:modify (A3, adding to what is selected within them). The guard checks, in this order, the browser and the
  host, the token (401) and the scope (403 scope_missing, with WWW-Authenticate Bearer error="insufficient_scope" naming
  the scope), before anything is looked up. The suite's own token (charter.token) holds every scope, so every other
  scenario of the suite runs with all of them; this file runs with the suite's scoped tokens (ScenarioTokens): reader
  (offering:read activation:read), publisher (offering:read offering:publish), modifier (activation:read
  activation:modify), composer (offering:read activation:read activation:compose) and curator (activation:read
  activation:compose activation:modify). The compose guarantee (B2-3, ADR-0087 amendment of 2026-12-13, approved by
  the Architect): unselecting, excluding, re-activating and replacing need activation:compose, and a write under
  activation:modify (a select, a preset) whose effect would undo or undermine an established choice is refused 403
  scope_missing naming activation:compose, so modify gives no second route around it. The scenario numbers are those
  of the token reshape's decision pack (section 3.3); 10 (the container health check), 11 (the start-up refusals) and
  12 (the audit entry) are judged by the service's own tests, which configure what a contract scenario cannot.

  The pack alpha holds DIRECTIVE_001 to DIRECTIVE_006: DIRECTIVE_003 overrides DIRECTIVE_001, DIRECTIVE_004 is in a
  tension with DIRECTIVE_001 that nothing reconciles, DIRECTIVE_005 requires DIRECTIVE_002 and DIRECTIVE_006 requires
  DIRECTIVE_003. Its preset second names DIRECTIVE_002 and its preset overrider names DIRECTIVE_003. It holds three
  agent profiles that take the role reviewer: reviewer-ann at the default routing-priority, reviewer-max at 90,
  reviewer-java, which specializes reviewer-ann and applies where the language is java, and reviewer-spring, which
  specializes reviewer-ann and applies where the language is java and the framework spring (I-1 A2: alpha declares the
  facets language and framework); and implementer-ida, who takes the role implementer. The activation a-1 selects DIRECTIVE_001.

  Background:
    Given the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_001.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_001
      title: First directive
      intent: Do the first thing
      enforcement: required
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_002.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_002
      title: Second directive
      intent: Do the second thing
      enforcement: required
      """
    And the org pack "alpha" with the file "presets/second.yaml":
      """
      schema_version: '1.0'
      id: second
      description: The second directive.
      activated_directives:
        - id: DIRECTIVE_002
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_003.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_003
      title: Third directive
      intent: Do the first thing another way
      enforcement: required
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_004.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_004
      title: Fourth directive
      intent: Do the opposite of the first thing
      enforcement: required
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_005.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_005
      title: Fifth directive
      intent: Do the fifth thing, which needs the second
      enforcement: required
      """
    And the org pack "alpha" with the file "directives/DIRECTIVE_006.directive.yaml":
      """
      schema_version: '1.0'
      id: DIRECTIVE_006
      title: Sixth directive
      intent: Do the sixth thing, which needs the third
      enforcement: required
      """
    And the org pack "alpha" with the file "facets.yaml":
      """
      schema_version: "1.0"
      facets:
        - id: language
          title: Language
          description: The languages of the work at hand.
          use: applicability
          cardinality: many
          values:
            - id: java
              title: Java
        - id: framework
          title: Framework
          description: The frameworks of the work at hand.
          use: applicability
          cardinality: many
          values:
            - id: spring
              title: Spring
      """
    And the org pack "alpha" with the file "agent_profiles/reviewer-ann.agent.yaml":
      """
      profile-id: reviewer-ann
      name: Ann
      role: reviewer
      purpose: Review.
      specialization:
        primary-focus: Review
      """
    And the org pack "alpha" with the file "agent_profiles/reviewer-max.agent.yaml":
      """
      profile-id: reviewer-max
      name: Max
      role: reviewer
      routing-priority: 90
      purpose: Review first.
      specialization:
        primary-focus: Review
      """
    And the org pack "alpha" with the file "agent_profiles/reviewer-java.agent.yaml":
      """
      profile-id: reviewer-java
      name: Java reviewer
      role: reviewer
      purpose: Review Java.
      specialization:
        primary-focus: Java review
      applicability:
        - facet: language
          any_of: [java]
      """
    And the org pack "alpha" with the file "agent_profiles/reviewer-spring.agent.yaml":
      """
      profile-id: reviewer-spring
      name: Spring reviewer
      role: reviewer
      purpose: Review Java on Spring.
      specialization:
        primary-focus: Spring review
      applicability:
        - facet: language
          any_of: [java]
        - facet: framework
          any_of: [spring]
      """
    And the org pack "alpha" with the file "agent_profiles/implementer-ida.agent.yaml":
      """
      profile-id: implementer-ida
      name: Ida
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Implementation
      """
    And the org pack "alpha" with the file "presets/overrider.yaml":
      """
      schema_version: '1.0'
      id: overrider
      description: The directive that overrides the first.
      activated_directives:
        - id: DIRECTIVE_003
      """
    And the org pack "alpha" with the file "relations.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:DIRECTIVE_003
        target: directive:DIRECTIVE_001
        relation: overrides
      - source: directive:DIRECTIVE_001
        target: directive:DIRECTIVE_004
        relation: tension
        reason: the first and the fourth pull apart
      - source: directive:DIRECTIVE_005
        target: directive:DIRECTIVE_002
        relation: requires
      - source: directive:DIRECTIVE_006
        target: directive:DIRECTIVE_003
        relation: requires
      - source: agent_profile:reviewer-java
        target: agent_profile:reviewer-ann
        relation: specializes_from
      - source: agent_profile:reviewer-spring
        target: agent_profile:reviewer-ann
        relation: specializes_from
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}}
      """
    And the archive "acme" holds the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943A
      pack_version: 1.0.0
      parent_pack: null
      name: acme
      pack_level: org
      """
    And the archive "acme" holds the file "directives/A.directive.yaml":
      """
      schema_version: '1.0'
      id: A
      title: A
      intent: The directive of acme
      enforcement: required
      """

  Scenario: A read-only token reads the offering, a pack and the governance in force (scenarios 4 and 6)
    Given I use the token "reader"
    When I GET "/offering"
    Then the response status is 200
    When I GET "/packs/alpha/artifacts/directive/DIRECTIVE_001"
    Then the response status is 200
    When I GET "/activations/a-1"
    Then the response status is 200
    When I GET "/activations/a-1/artifacts/directive/DIRECTIVE_001"
    Then the response status is 200

  Scenario: A read-only token can neither change an activation nor register a pack (scenario 6)
    Given I use the token "reader"
    And registration is switched on
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:modify"
    And the response has no "Charter-Source-Fingerprint" header
    When I PUT "/packs/acme" with the archive "acme"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "offering:publish"
    When I GET "/activations/a-1"
    Then the response status is 200
    And the field at "/config/selected/directive" holds exactly 1 item
    When I GET "/packs/acme"
    Then the response status is 404

  Scenario: A publisher token registers a pack and polls it, and is refused every activation call (scenario 7)
    Given I use the token "publisher"
    And registration is switched on
    When I PUT "/packs/acme" with the archive "acme"
    Then the response status is 202
    When I poll the registration until it ends
    Then the response status is 200
    And the field at "/state" is "succeeded"
    When I GET "/packs/acme"
    Then the response status is 200
    When I GET "/activations/a-1"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:read"
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "acme"}]}
      """
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the response asks for the scope "activation:modify"

  Scenario: A modify-only token adds a selection but cannot re-point, create or delete an activation
    Modify must not circumvent establishment (ADR-0087): the packs of an activation are chosen by activation:compose,
    and a full-document replace always needs it, since its body carries packs. A select that disturbs no established
    choice stays allowed.
    Given I use the token "modifier"
    When I PUT "/activations/a-1" with the stored ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "acme"}], "selected": {"directive": ["DIRECTIVE_001"]}}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}]}
      """
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I DELETE "/activations/a-1" with the stored ETag
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/a-1"
    Then the response status is 200
    And the field at "/config/packs/0/packId" is "alpha"
    And the field at "/config/packs" holds exactly 1 item
    And the field at "/config/selected/directive" holds exactly 2 items

  Scenario: A modify-only token applies a preset additively but is refused a replacing one
    ADR-0087 amendment of 2026-12-13 (B2-3: modification cannot circumvent establishment): the additive default
    keeps DIRECTIVE_001, which the composer adopted, and adds DIRECTIVE_002 under activation:modify, which neither
    overrides nor conflicts with it. replace true would
    remove what the preset does not name, so it also needs activation:compose: the modifier is refused 403
    scope_missing naming activation:compose, once the body is read and before anything is looked up (no If-Match is
    asked for first), and nothing is stored.
    Given I use the token "modifier"
    When I PUT "/activations/a-1/presets/second" with the body:
      """
      {"replace": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-1/presets/second" with the stored ETag and the body:
      """
      {"replace": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision
    When I PUT "/activations/a-1/presets/second" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_002
      """
    When I GET "/activations/a-1"
    Then the field at "/config/selected/directive" holds exactly the ids:
      """
      DIRECTIVE_001
      DIRECTIVE_002
      """

  Scenario: A modifier's replacing preset is 403 before the activation is looked up and before If-Match is judged
    The scope a replacing preset adds is judged before any lookup: against an activation that does not exist it is
    403, not 404, and with a stale If-Match it is 403, not 412.
    Given I use the token "modifier"
    When I PUT "/activations/no-such-activation/presets/second" with If-Match "\"sha256:1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f\"" and the body:
      """
      {"replace": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-1/presets/second" with If-Match "\"sha256:1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f\"" and the body:
      """
      {"replace": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision

  Scenario: A token holding activation:compose and activation:modify applies a replacing preset, each entry its change
    Given I use the token "curator"
    When I PUT "/activations/a-1/presets/second" with the stored ETag and the body:
      """
      {"replace": true}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      removed directive:DIRECTIVE_001
      added directive:DIRECTIVE_002
      """
    When I GET "/activations/a-1"
    Then the field at "/config/selected/directive" holds exactly the ids:
      """
      DIRECTIVE_002
      """
    And the field at "/config/packs" holds exactly 1 item

  Scenario: A compose token establishes an activation and undoes what it established, but cannot add to it
    Undoing an established choice is composing (B2-3), so the composer may exclude; selecting and applying a preset
    add, which is activation:modify.
    Given I use the token "composer"
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}]}
      """
    Then the response status is 201
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:modify"
    When I PUT "/activations/a-1/exclusions/directive/DIRECTIVE_001" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      removed directive:DIRECTIVE_001
      """

  Scenario: A modify-only token is refused each direct route that undoes an established choice, before any lookup
    B2-3, the compose guarantee: unselect, deactivate and re-activate declare activation:compose, so the guard refuses
    a modifier from the method and the path, before the 428 of a missing If-Match, the 404 of an unknown activation
    and the 412 of a stale If-Match, and nothing is stored.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}, "deactivated": {"directive": ["DIRECTIVE_002"]}}
      """
    And I use the token "modifier"
    When I DELETE "/activations/a-x/selections/directive/DIRECTIVE_001" with the stored ETag
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-x/exclusions/directive/DIRECTIVE_001" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I DELETE "/activations/a-x/exclusions/directive/DIRECTIVE_002" with the stored ETag
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    When I DELETE "/activations/a-x/selections/directive/DIRECTIVE_001" without If-Match
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I DELETE "/activations/no-such-activation/exclusions/directive/DIRECTIVE_002" without If-Match
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I PUT "/activations/a-x/exclusions/directive/DIRECTIVE_001" with If-Match "\"sha256:1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f1f\"" and the body:
      """
      {}
      """
    Then the response status is 403
    And the response asks for the scope "activation:compose"
    When I GET "/activations/a-x"
    Then the field at "/revision" is the stored revision
    And the field at "/config/selected/directive" holds exactly the ids:
      """
      DIRECTIVE_001
      """
    And the field at "/config/deactivated/directive" holds exactly the ids:
      """
      DIRECTIVE_002
      """

  Scenario Outline: A token holding activation:compose takes the direct route <operation>
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}, "deactivated": {"directive": ["DIRECTIVE_002"]}}
      """
    And I use the token "curator"
    When I DELETE "<path>" with the stored ETag
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      <change>
      """

    Examples:
      | operation                    | path                                                | change                          |
      | unselectActivationArtifact   | /activations/a-x/selections/directive/DIRECTIVE_001 | removed directive:DIRECTIVE_001 |
      | reactivateActivationArtifact | /activations/a-x/exclusions/directive/DIRECTIVE_002 | added directive:DIRECTIVE_002   |

  Scenario: A token holding activation:compose deactivates an established selection
    Given I use the token "curator"
    When I PUT "/activations/a-1/exclusions/directive/DIRECTIVE_001" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      removed directive:DIRECTIVE_001
      """

  Scenario: A modifier's select that brings an overrider of an established choice is refused; a curator's is applied
    B2-3, judged by effect: DIRECTIVE_003 overrides DIRECTIVE_001, which the activation selects, so selecting it would
    put DIRECTIVE_001 out of force. Under activation:modify alone that is 403 scope_missing naming activation:compose,
    with a detail naming the choice, and nothing is stored; with activation:compose the same write applies.
    Given I use the token "modifier"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_003" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "directive:DIRECTIVE_001 would be overridden by directive:DIRECTIVE_003"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision
    Given I use the token "curator"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_003" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_003
      """

  Scenario: A modifier's select that conflicts with an established choice is refused; a curator's is applied
    DIRECTIVE_004 is in a tension with DIRECTIVE_001 that nothing in force reconciles, so selecting it would set an
    unreconciled conflict against an established choice.
    Given I use the token "modifier"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_004" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "directive:DIRECTIVE_001 would be in an unreconciled tension with directive:DIRECTIVE_004"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision
    Given I use the token "curator"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_004" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_004
      """

  Scenario: A modifier's additive preset whose member overrides an established choice is refused; a curator's applies
    The preset overrider names DIRECTIVE_003, which overrides DIRECTIVE_001: additive by name, it would put the
    established DIRECTIVE_001 out of force. A curator applies it.
    Given I use the token "modifier"
    When I PUT "/activations/a-1/presets/overrider" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "directive:DIRECTIVE_001 would be overridden by directive:DIRECTIVE_003"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision
    Given I use the token "curator"
    When I PUT "/activations/a-1/presets/overrider" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_003
      """

  Scenario: A modifier's preset with force that clears an established exclusion is refused; a curator's applies
    force true clears the deny entries of the preset's members (rule W17): DIRECTIVE_002 is excluded, and the preset
    second names it.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}, "deactivated": {"directive": ["DIRECTIVE_002"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/presets/second" with the stored ETag and the body:
      """
      {"force": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the exclusion of directive:DIRECTIVE_002 would be cleared"
    Given I use the token "curator"
    When I PUT "/activations/a-x/presets/second" with the stored ETag and the body:
      """
      {"force": true}
      """
    Then the response status is 200
    And the field at "/cleared" holds exactly 1 item

  Scenario: A modifier's cascading select with includeDeactivated that clears an exclusion is refused; a curator's applies
    DIRECTIVE_005 requires the excluded DIRECTIVE_002, and includeDeactivated walks through it and clears its exclusion
    (rule W22).
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}, "deactivated": {"directive": ["DIRECTIVE_002"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/selections/directive/DIRECTIVE_005" with the stored ETag and the body:
      """
      {"cascade": ["directive"], "includeDeactivated": true}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the exclusion of directive:DIRECTIVE_002 would be cleared"
    Given I use the token "curator"
    When I PUT "/activations/a-x/selections/directive/DIRECTIVE_005" with the stored ETag and the body:
      """
      {"cascade": ["directive"], "includeDeactivated": true}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_002
      added directive:DIRECTIVE_005
      """

  Scenario: A modifier's cascading select that reaches an overrider of an established choice is refused
    DIRECTIVE_006 overrides nothing, but it requires DIRECTIVE_003, which overrides the established DIRECTIVE_001, and
    the cascade selects it. A curator's select applies.
    Given I use the token "modifier"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_006" with the stored ETag and the body:
      """
      {"cascade": ["directive"]}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "directive:DIRECTIVE_001 would be overridden by directive:DIRECTIVE_003"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision
    Given I use the token "curator"
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_006" with the stored ETag and the body:
      """
      {"cascade": ["directive"]}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_003
      added directive:DIRECTIVE_006
      """

  Scenario: A modifier's select of a profile that takes over an established profile's role is refused
    reviewer-ann fills the role reviewer; reviewer-max takes the same role at routing-priority 90, so selecting it would
    make reviewer-max fill the role in reviewer-ann's place (ADR-0069 decision 4's order: tier, depth, then
    routing-priority). Both stay in force: the substitution is the effect, which the compose guarantee covers.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"agent_profile": ["reviewer-ann"]}}
      """
    And I use the token "modifier"
    When I GET "/activations/a-x/roles/reviewer/profile-selection"
    Then the response status is 200
    And the field at "/candidates/0/id" is "reviewer-ann"
    And the field at "/candidates" holds exactly 1 item
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-max" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the role reviewer, which agent_profile:reviewer-ann fills, would be filled by agent_profile:reviewer-max"
    When I GET "/activations/a-x"
    Then the field at "/revision" is the stored revision
    Given I use the token "curator"
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-max" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added agent_profile:reviewer-max
      """

  Scenario: A modifier's select of a specialization that takes over a role where its conditions hold is refused
    reviewer-java specializes reviewer-ann and applies where the language is java: with nothing stated, reviewer-ann
    still fills reviewer, since an applicable profile is preferred to an undetermined one, but asked with
    env=language:java the deeper reviewer-java would fill it in her place. The role is judged in every environment a
    request may state over the facets the profiles' conditions name, so the write is refused for a modifier; a
    curator's applies.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"agent_profile": ["reviewer-ann"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-java" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the role reviewer (env alpha::language:java), which agent_profile:reviewer-ann fills, would be filled by agent_profile:reviewer-java"
    When I GET "/activations/a-x/roles/reviewer/profile-selection?env=language:java"
    Then the response status is 200
    And the field at "/candidates/0/id" is "reviewer-ann"
    Given I use the token "curator"
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-java" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/a-x/roles/reviewer/profile-selection?env=language:java"
    Then the field at "/candidates/0/id" is "reviewer-java"

  Scenario: A modifier's select of a specialization with conditions on two facets is refused
    reviewer-spring specializes reviewer-ann and applies where the language is java and the framework spring: asked
    with both stated, it would fill reviewer in her place, and with one stated it is undetermined and leaves her the
    role. Each combination of the named facets is judged; a curator's write applies.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"agent_profile": ["reviewer-ann"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-spring" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the role reviewer (env alpha::framework:spring, alpha::language:java), which agent_profile:reviewer-ann fills, would be filled by agent_profile:reviewer-spring"
    When I GET "/activations/a-x/roles/reviewer/profile-selection?env=language:java&env=framework:spring"
    Then the response status is 200
    And the field at "/candidates/0/id" is "reviewer-ann"
    Given I use the token "curator"
    When I PUT "/activations/a-x/selections/agent_profile/reviewer-spring" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/a-x/roles/reviewer/profile-selection?env=language:java&env=framework:spring"
    Then the field at "/candidates/0/id" is "reviewer-spring"

  Scenario: A modifier's select of a profile for a role no established profile fills is applied
    implementer-ida takes implementer, which no profile in force filled, and leaves reviewer to reviewer-ann: an
    addition that substitutes nothing.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"agent_profile": ["reviewer-ann"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/selections/agent_profile/implementer-ida" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/applied" holds exactly the changes:
      """
      added agent_profile:implementer-ida
      """

  Scenario: A modifier's select that would clear an established exclusion is refused; a curator's is applied
    A select clears its target's own exclusion (rule W13): an exclusion is an established choice, so under
    activation:modify alone it is refused.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}], "selected": {"directive": ["DIRECTIVE_001"]}, "deactivated": {"directive": ["DIRECTIVE_002"]}}
      """
    And I use the token "modifier"
    When I PUT "/activations/a-x/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:compose"
    And the field at "/detail" contains "the exclusion of directive:DIRECTIVE_002 would be cleared"
    Given I use the token "curator"
    When I PUT "/activations/a-x/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/cleared" holds exactly 1 item

  Scenario: A modifier's write that drops a pin no pack holds is allowed, since nothing in force changes
    alpha was upgraded to 1.1.0 after a-1 pinned 1.0.0: the pin constrains nothing, and dropping it (B1) changes no
    version in force, so a select that adds DIRECTIVE_002 stays allowed under activation:modify.
    Given the activation "a-x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha", "version": "1.0.0"}], "selected": {"directive": ["DIRECTIVE_001"]}}
      """
    And I use the token "modifier"
    And the org pack "alpha" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.1.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    When I PUT "/activations/a-x/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    And the field at "/droppedPins/0/version" is "1.0.0"
    And the field at "/applied" holds exactly the changes:
      """
      added directive:DIRECTIVE_002
      """

  Scenario: The scope is judged before anything is looked up (scenario 5)
    A refused token learns nothing about whether a pack, a registration or an activation exists.
    When I DELETE "/packs/no-such-pack" with the token "reader"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "offering:publish"
    When I GET "/pack-registrations/01ARWG13C000000000000000RG" with the token "reader"
    Then the response status is 403
    And the response asks for the scope "offering:publish"
    When I GET "/activations/no-such-activation" with the token "publisher"
    Then the response status is 403
    And the response asks for the scope "activation:read"
    When I GET "/packs/no-such-pack" with the token "modifier"
    Then the response status is 403
    And the response asks for the scope "offering:read"

  Scenario: The scope is judged before the 503 of switched-off registration (scenario 5)
    Given registration is switched off
    When I PUT "/packs/acme" with the archive "acme"
    Then the response status is 503
    Given I use the token "reader"
    When I PUT "/packs/acme" with the archive "acme"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "offering:publish"

  Scenario Outline: <operation> answers any valid token, whatever its scopes (scenario 8)
    When I GET "<path>" with the token "<token>"
    Then the response status is 200

    Examples:
      | operation          | path          | token     |
      | getApiRoot         | /             | reader    |
      | getApiRoot         | /             | publisher |
      | getServiceInfo     | /info         | publisher |
      | getServiceInfo     | /info         | modifier  |
      | getOpenApiDocument | /openapi.yaml | modifier  |
      | getOpenApiDocument | /openapi.yaml | composer  |

  Scenario: A path no operation has needs every scope, so only a token that holds them all learns it is unknown
    When I GET "/no-such-path" with the token "reader"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "offering:read offering:publish activation:read activation:compose activation:modify"
    When I GET "/no-such-path"
    Then the response status is 404

  Scenario: A browser request with a scoped token is refused by the guard, before the token and the scope (scenario 3)
    When I PUT "/packs/acme" with the token "reader" and the header "Origin": "https://evil.example"
    Then the response status is 403
    And the problem has no code
    And the response has no "WWW-Authenticate" header

  Scenario: A token that is not configured is a 401 wherever a scope would be refused (scenarios 1 and 2)
    When I PUT "/packs/acme" with the Authorization "Bearer scenario-unknown-token-0123456789-abcdef"
    Then the response status is 401
    And the problem has no code
    And the response header "WWW-Authenticate" is "Bearer"
    When I PUT "/packs/acme" without a token
    Then the response status is 401

  Scenario: The suite's own token holds every scope (scenario 9)
    Given registration is switched on
    When I PUT "/activations/a-1/selections/directive/DIRECTIVE_002" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I PUT "/packs/acme" with the archive "acme"
    Then the response status is 202
    When I PUT "/activations/a-3" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}]}
      """
    Then the response status is 201
    When I GET "/activations/a-3"
    Then the response status is 200
