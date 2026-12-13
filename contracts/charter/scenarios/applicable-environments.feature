# I-1: applicability marked in the environment of a read (D1 to D4, A1). The built-in example pack declares the facets
# language and activity, and conditions the tactic adversarial-qa-handoff on both (language any_of java, python;
# activity none_of analysis). Every read is over one
# unchanged activation: the in-force set does not depend on env, and the marks do.

@contract @activations
Feature: An effective read marks what applies in the environment it is asked in, and never changes what is in force
  The effective list, the effective item and the action context take env=<facet>:<value>[,<value>]. Each in-force item
  that writes conditions is marked applicable, inapplicable or undetermined; the list adds the read's environment and
  an index of the inapplicable items. A statement the closure cannot resolve is 422 validation_failed, naming its code.

  Background:
    Given the example pack "built-in" of the charter
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"mission_type": ["software-dev"], "tactic": ["adversarial-qa-handoff"]}}
      """

  Scenario: the same item is undetermined, applicable and inapplicable as the stated language changes
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/applicability/outcome" is "undetermined"
    And the field at "/applicability/open" holds exactly 2 items
    And the field at "/applicability/open/0/facet" is "built-in::activity"
    And the field at "/applicability/open/0/reason" is "unstated"
    And the field at "/applicability/open/1/facet" is "built-in::language"
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?env=language:java"
    Then the response status is 200
    And the field at "/applicability/outcome" is "undetermined"
    And the field at "/applicability/open" holds exactly 1 item
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?env=language:java&env=activity:implementation"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/applicability/outcome" is "applicable"
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?env=language:shell"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/applicability/outcome" is "inapplicable"
    And the field at "/applicability/failed/0/stated/0" is "shell"
    And the field at "/applicability/failed/0/origin" is "request"

  Scenario: the list echoes the request's environment and indexes the inapplicable items, and keeps every item
    When I GET "/activations/a-1/artifacts?kind=tactic&env=language:shell"
    Then the response status is 200
    And the field at "/environment/0/facet" is "built-in::language"
    And the field at "/environment/0/origin" is "request"
    And the field at "/environment/0/classification" is "supplement"
    And the field at "/inapplicable" holds exactly 1 item
    And the field at "/inapplicable/0/kind" is "tactic"
    And the field at "/inapplicable/0/artifactId" is "adversarial-qa-handoff"
    When I GET "/activations/a-1/artifacts?kind=tactic&state=active&env=language:shell"
    Then the response status is 200
    And the field at "/inapplicable" holds exactly 1 item
    And the field at "/inapplicable/0/artifactId" is "adversarial-qa-handoff"
    When I GET "/activations/a-1/artifacts?kind=tactic&state=active"
    Then the response status is 200
    And the field at "/inapplicable" holds exactly 0 items
    And the field at "/environment" holds exactly 0 items

  Scenario: an activation's established facts are part of every read's environment, and a request refines them
    Given the activation "a-2" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"tactic": ["adversarial-qa-handoff"]}, "environment": {"facts": [{"facet": "language", "values": ["java"]}]}}
      """
    When I GET "/activations/a-2/artifacts/tactic/adversarial-qa-handoff"
    Then the response status is 200
    And the field at "/applicability/outcome" is "undetermined"
    And the field at "/applicability/open" holds exactly 1 item
    And the field at "/applicability/open/0/facet" is "built-in::activity"
    When I GET "/activations/a-2/artifacts?kind=tactic&env=activity:review"
    Then the response status is 200
    And the field at "/environment" holds exactly 2 items
    And the field at "/environment/0/facet" is "built-in::activity"
    And the field at "/environment/0/origin" is "request"
    And the field at "/environment/1/facet" is "built-in::language"
    And the field at "/environment/1/origin" is "established"
    And the field at "/environment/1/classification" is "established"
    And the field at "/inapplicable" holds exactly 0 items

  Scenario: a statement the closure cannot resolve is refused on the list, the item and the action context
    When I GET "/activations/a-1/artifacts?env=nowhere:x"
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "environment_facet_unknown"
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?env=language:fortran"
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "environment_value_unknown"
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?env=activity:analysis,review"
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "environment_value_cardinality"
    When I GET "/activations/a-1/artifacts/tactic/nowhere?env=nowhere:x"
    Then the response status is 404
    When I GET "/activations/a-1/mission-types/software-dev/actions/specify/context?env=nowhere:x"
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "environment_facet_unknown"

  Scenario: A malformed environment statement is a 400
    When I GET "/activations/a-1/artifacts?env=Language:Java"
    Then the response status is 400
    And the problem has no code
