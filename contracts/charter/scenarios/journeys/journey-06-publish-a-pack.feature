@contract @journey-06
# Journey: docs/context/user-journeys/06-publish-a-pack.md
Feature: Journey 06 — a pack author publishes a pack
  A pack author registers a paradigm with its principles, the directives that carry its rules, a
  procedure, and a companion asset that supports a rule. Registering paradigms, directives and
  relationships works today; a relationship is registered only through the relationship write (ADR-0064).
  Registering a version published at a git tag is in the contract; linking a companion asset to a rule is not.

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

  Scenario: A paradigm is registered, then related to the directives that carry its rules
    When I PUT "/packs/qa/artifacts/paradigm/clean-architecture" with the body:
      """
      {"schemaVersion": "1.0", "name": "Clean Architecture", "summary": "Dependencies point inward"}
      """
    Then the response status is 201
    When I remember the ETag
    When I PUT "/packs/qa/relationships" with the remembered ETag and the body:
      """
      {"from": "paradigm:clean-architecture", "to": "directive:ALPHA", "type": "requires"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/paradigm/clean-architecture/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "directive:ALPHA"
    And the field at "/items/0/relation" is "requires"

  Scenario: A rule's directive is related to the procedure that carries it out
    When I PUT "/packs/qa/artifacts/directive/GUARD" with the body:
      """
      {"schemaVersion": "1.0", "title": "Guard the gate", "intent": "Guard it", "enforcement": "required", "integrityRules": ["The gate runs before the merge."]}
      """
    Then the response status is 201
    When I remember the ETag
    When I PUT "/packs/qa/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:GUARD", "to": "procedure:proc-1", "type": "requires"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/directive/GUARD/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "procedure:proc-1"
    And the field at "/items/0/relation" is "requires"

  Scenario: A relationship between two artifacts is registered once
    When I POST "/packs/qa/artifacts/directive" as JSON with the body:
      """
      {"id": "GUARD", "schemaVersion": "1.0", "title": "Guard", "intent": "guard", "enforcement": "required"}
      """
    Then the response status is 201
    When I POST "/packs/qa/artifacts/directive" as JSON with the body:
      """
      {"id": "OTHER", "schemaVersion": "1.0", "title": "Other", "intent": "other", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/directive/GUARD"
    Then the response status is 200
    And I remember the ETag
    When I PUT "/packs/qa/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:GUARD", "to": "directive:OTHER", "type": "requires"}
      """
    Then the response status is 201
    And I remember the ETag
    When I PUT "/packs/qa/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:OTHER", "to": "directive:GUARD", "type": "requires"}
      """
    Then the response status is 200

  # Qualified 2026-12-12: (b) no supports relation exists (journey 06 lists it as missing); only a guard links to an asset, by implemented_by (ADR-0054 decision 3); needs a ruling (docs/plans/engineering-notes/journey-qualification-2026-12-12.md).
  @WIP
  Scenario: A companion asset that supports a rule is registered with the pack
    Given the pack "qa" holds the directive "GUARD"
    When the author registers the asset "gate-checklist.md" supporting the directive "GUARD"
    Then a read of the directive "GUARD" names the asset "gate-checklist.md"

  Scenario: A published pack version can be registered by others
    The author publishes version 1.0.0 as a git tag, a versioned source (ADR-0005); the service registers it from that
    tag, pins it to the tag's commit, and another project's active charter can then name the pack at that version and
    is governed by it: the pin is held and GUARD is in force. The pack is named rules, since the Background's qa is a
    configured pack, not a registered one.
    Given registration is switched on
    And the archive "rules" holds the file "pack.yaml":
      """
      pack_id: 01M7PVB0000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: rules
      pack_level: org
      """
    And the archive "rules" holds the file "directives/GUARD.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it
      enforcement: required
      """
    And the git host "git.example.org" is allowed
    And the git repository "https://git.example.org/author/rules.git" holds the archive "rules" at the ref "refs/tags/v1.0.0"
    When I POST "/packs" as JSON with the body:
      """
      {"kind": "git", "packId": "rules", "url": "https://git.example.org/author/rules.git", "ref": "refs/tags/v1.0.0"}
      """
    Then the response status is 202
    When I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/source/commit" is the commit of the ref "refs/tags/v1.0.0"
    When I GET "/packs/rules"
    Then the field at "/version" is "1.0.0"
    When I POST "/activations" as JSON with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "rules", "version": "1.0.0"}], "selected": {"directive": ["GUARD"]}}
      """
    Then the response status is 201
    And the field at "/config/packs/0/version" is "1.0.0"
    Given the activation "other-project" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "rules", "version": "1.0.0"}], "selected": {"directive": ["GUARD"]}}
      """
    When I GET "/activations/other-project/skipped"
    Then the field at "/report/pinNotHeld" holds exactly 0 items
    When I GET "/activations/other-project/artifacts/directive/GUARD"
    Then the field at "/state" is "active"
