@contract
Feature: Scoped tokens: each token calls the operations its scopes cover
  Every operation declares one security requirement (ADR-0087): no scope (getApiRoot, getServiceInfo and
  getOpenApiDocument, any valid token) or one of offering:read, offering:publish (A1, publication), activation:read,
  activation:compose (A2, establishing an activation's packs) and activation:modify (A3, changing what is selected or
  excluded within them). The guard checks, in this order, the browser and the host, the token (401) and the scope
  (403 scope_missing, with WWW-Authenticate Bearer error="insufficient_scope" naming the scope), before anything is
  looked up. The suite's own token (charter.token) holds every scope, so every other scenario of the suite runs with
  all of them; this file runs with the suite's scoped tokens (ScenarioTokens): reader (offering:read activation:read),
  publisher (offering:read offering:publish), modifier (activation:read activation:modify) and composer
  (offering:read activation:read activation:compose). The scenario numbers are those of the token reshape's
  decision pack (section 3.3); 10 (the container health check), 11 (the start-up refusals) and 12 (the audit entry)
  are judged by the service's own tests, which configure what a contract scenario cannot.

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

  Scenario: A modify-only token changes selections but cannot re-point, create or delete an activation
    Modify must not circumvent establishment (ADR-0087): the packs of an activation are chosen by activation:compose,
    and a full-document replace always needs it, since its body carries packs.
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

  Scenario: A compose token establishes an activation but cannot change what it selects or excludes
    Given I use the token "composer"
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}]}
      """
    Then the response status is 201
    When I PUT "/activations/a-1/exclusions/directive/DIRECTIVE_001" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "activation:modify"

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
