@contract
Feature: The API root links to every top-level resource
  A client starts from one known place, GET / (the server prefix with its trailing slash,
  /api/v1/), and follows links from there (ADR-0019 D2 and D4, FR-001): self, info, offering, kinds (the kind
  taxonomy), the artifacts of a pack as an RFC 6570 template, activations (the register, followed with POST) and service-desc, the
  contract document (RFC 8631).
  The root reads no pack file, so it carries no Charter-Source-Fingerprint. It needs a valid
  token, whatever its scopes.

  Background:
    Given the org pack "qa" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    And the org pack "qa" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """

  Scenario: The root answers its links and carries no fingerprint
    When I GET "/"
    Then the response status is 200
    And the response body is:
      """
      {
        "_links": {
          "self": {"href": "/api/v1/"},
          "info": {"href": "/api/v1/info"},
          "offering": {"href": "/api/v1/offering"},
          "kinds": {"href": "/api/v1/offering/kinds"},
          "artifacts": {"href": "/api/v1/packs/{packId}/artifacts{?kind}", "templated": true},
          "activations": {"href": "/api/v1/activations", "method": "POST"},
          "service-desc": {"href": "/api/v1/openapi.yaml"}
        }
      }
      """
    And the response header "Charter-Contract-Version" is the contract version
    And the response header "Charter-Worktree" is "scenario-worktree"
    And the response has no "Charter-Source-Fingerprint" header
    And the response has no "Link" header

  Scenario: The info link of the root answers the service info
    When I GET "/"
    And I follow the link "info"
    Then the response status is 200
    And the field "worktree" of the response body is "scenario-worktree"

  Scenario: The offering link of the root answers the offering
    When I GET "/"
    And I follow the link "offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "qa"

  Scenario: The kinds link of the root answers the kind taxonomy
    When I GET "/"
    And I follow the link "kinds"
    Then the response status is 200
    And the field at "/kinds/0/kind" is "directive"
    And the field at "/_links/self/href" is "/api/v1/offering/kinds"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: The service-desc link of the root answers the contract document
    When I GET "/"
    And I follow the link "service-desc"
    Then the response status is 200
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: The artifacts template of the root, expanded with a configured pack, answers its artifacts
    When I GET "/"
    And I follow the templated link "artifacts" with:
      | packId | qa |
    Then the response status is 200
    And the field at "/items/0/id" is "rehearse"
    And the field at "/_links/self/href" is "/api/v1/packs/qa/artifacts"

  Scenario: The artifacts template of the root, expanded with a pack and a kind, answers that kind
    When I GET "/"
    And I follow the templated link "artifacts" with:
      | packId | qa     |
      | kind   | tactic |
    Then the response status is 200
    And the field at "/items/0/kind" is "tactic"
    And the field at "/_links/self/href" is "/api/v1/packs/qa/artifacts?kind=tactic"

  Scenario: The activations link of the root is the POST that creates an activation, and the activation leads on to its effective list
    The root names the register and the method to follow it with; a client creates an activation by sending that
    method to that href (the steps below assert both and then write the same request out) and follows the created activation's artifacts template to the effective list (the Activation answer
    links it), without writing a path. The root's own self and artifacts links are the controls: they are GET links,
    which carry no method.
    When I GET "/"
    Then the field at "/_links/activations/href" is "/api/v1/activations"
    And the field at "/_links/activations/method" is "POST"
    And the field at "/_links/activations/templated" is absent
    And the field at "/_links/self/method" is absent
    And the field at "/_links/artifacts/method" is absent
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"tactic": ["rehearse"]}}
      """
    Then the response status is 201
    And the field at "/_links/artifacts/href" starts with "/api/v1/activations/"
    And the field at "/_links/artifacts/templated" is true
    And the path of the Location header is the href of the link "self"
    When I follow the templated link "artifacts" with:
      | kind | tactic |
    Then the response status is 200
    And the field at "/items/0/artifactId" is "rehearse"
    And the field at "/_links/self/href" starts with "/api/v1/activations/"
    And following the link "effective-artifact" of every element of "items" answers 200

  Scenario: The root needs a token
    When I GET "/" without a token
    Then the response status is 401
    And the response header "WWW-Authenticate" is "Bearer"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: The server prefix without its trailing slash redirects to the root
    The root is /api/v1/, with the slash; /api/v1 is no operation. It answers 308 Permanent Redirect to the root,
    without a body, so a client that drops the slash still reaches it. A client follows the root's self link as given.
    When I GET ""
    Then the response status is 308
    And the response header "Location" is "/api/v1/"
    And the response body is empty
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: The server prefix without its trailing slash still needs a token
    When I GET "" without a token
    Then the response status is 401

  Scenario: The server prefix without its trailing slash redirects a read-only token too
    A token that holds only offering:read reaches the redirect, as it reaches the root: the redirect is no operation
    and asks for no scope, only a valid token.
    When I GET "" with the token "reader"
    Then the response status is 308
    And the response header "Location" is "/api/v1/"
    And the response body is empty
