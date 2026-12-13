# I-1: applicability marked in the environment of a read (D1 to D4, A1). The built-in example pack declares the facets
# language and activity, and conditions the tactic adversarial-qa-handoff on both (language any_of java, python;
# activity none_of analysis). Every read is over one
# unchanged activation: the in-force set does not depend on env, and the marks do. The org-base example pack adds a
# conditional specialisation of built-in's java-conventions (L22).

@contract @activations
Feature: An effective read marks what applies in the environment it is asked in, and never changes what is in force
  The effective list, the effective item, the action context and the read of an agent profile take
  env=<facet>:<value>[,<value>]. Each in-force item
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

  Scenario: an overrider with conditions replaces its target where it applies, and leaves it in force everywhere
    L22 (I-1 spec §3.2), the book case: org-base's java-conventions-while-implementing overrides built-in's general
    java-conventions and applies only while the activity is implementation. An overrider with conditions hides nothing
    at adoption: both stay in force under every environment, the target with the reason conditionally_overridden,
    which names its overrider in conditionallyOverriddenBy. The
    read marks the target inapplicable during implementation, naming its replacement, applicable (no mark) during
    analysis, and undetermined when the activity is unstated, naming the overrider and its open facet. built-in's
    default preset puts boring-code-review in force too; its own condition (activity none_of analysis) marks it
    inapplicable during analysis, which no override touches.
    Given the example pack "org-base" of the charter
    And the activation "a-3" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}, {"packId": "org-base"}], "selected": {"styleguide": ["java-conventions", "java-conventions-while-implementing"]}}
      """
    When I GET "/activations/a-3/artifacts/styleguide/java-conventions?env=activity:implementation"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/reason" is "conditionally_overridden"
    And the field at "/conditionallyOverriddenBy" holds exactly 1 item
    And the field at "/conditionallyOverriddenBy/0/kind" is "styleguide"
    And the field at "/conditionallyOverriddenBy/0/artifactId" is "java-conventions-while-implementing"
    And the field at "/applicability/outcome" is "inapplicable"
    And the field at "/applicability/failed" holds exactly 0 items
    And the field at "/applicability/replacedBy/kind" is "styleguide"
    And the field at "/applicability/replacedBy/artifactId" is "java-conventions-while-implementing"
    When I GET "/activations/a-3/artifacts/styleguide/java-conventions?env=activity:analysis"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/reason" is "conditionally_overridden"
    And the field at "/conditionallyOverriddenBy/0/artifactId" is "java-conventions-while-implementing"
    And the field at "/applicability" is absent
    When I GET "/activations/a-3/artifacts/styleguide/java-conventions"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/applicability/outcome" is "undetermined"
    And the field at "/applicability/open" holds exactly 0 items
    And the field at "/applicability/replacementUndetermined/kind" is "styleguide"
    And the field at "/applicability/replacementUndetermined/artifactId" is "java-conventions-while-implementing"
    And the field at "/applicability/replacementUndetermined/open/0/facet" is "built-in::activity"
    And the field at "/applicability/replacementUndetermined/open/0/reason" is "unstated"
    When I GET "/activations/a-3/artifacts?kind=styleguide&env=activity:implementation"
    Then the response status is 200
    And the field at "/items/2/artifactId" is "java-conventions"
    And the field at "/items/2/reason" is "conditionally_overridden"
    And the field at "/items/2/conditionallyOverriddenBy/0/artifactId" is "java-conventions-while-implementing"
    And the field at "/items/2/applicability/replacedBy/artifactId" is "java-conventions-while-implementing"
    And the field at "/items/3/artifactId" is "java-conventions-while-implementing"
    And the field at "/items/3/reason" is "selected"
    And the field at "/items/3/conditionallyOverriddenBy" is absent
    And the field at "/inapplicable" holds exactly 1 item
    And the field at "/inapplicable/0/artifactId" is "java-conventions"
    When I GET "/activations/a-3/artifacts?kind=styleguide&env=activity:analysis"
    Then the response status is 200
    And the field at "/inapplicable" holds exactly 2 items
    And the field at "/inapplicable/0/artifactId" is "boring-code-review"
    And the field at "/inapplicable/1/artifactId" is "java-conventions-while-implementing"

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

  Scenario: adoption, force and applicability are three facts: a required directive in force and inapplicable here
    D1 (#752), the Architect's direction of 2026-12-13: org-base's ORG_RELEASE_GATE is required and pertains to
    implementation and review. During analysis the item reads state active (adopted), enforcement required (its force)
    and applicability inapplicable: in force, with no obligation to fulfil it in these circumstances. Inapplicability
    changes neither the adoption nor the force, and is no exemption. A styleguide carries no enforcement.
    Given the example pack "org-base" of the charter
    And the activation "a-4" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}, {"packId": "org-base"}], "selected": {"directive": ["ORG_RELEASE_GATE", "DIRECTIVE_024"], "styleguide": ["java-conventions"]}}
      """
    When I GET "/activations/a-4/artifacts/directive/ORG_RELEASE_GATE?env=activity:analysis"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/enforcement" is "required"
    And the field at "/applicability/outcome" is "inapplicable"
    When I GET "/activations/a-4/artifacts/directive/DIRECTIVE_024?env=activity:analysis"
    Then the response status is 200
    And the field at "/enforcement" is "lenient-adherence"
    When I GET "/activations/a-4/artifacts/styleguide/java-conventions?env=activity:analysis"
    Then the response status is 200
    And the field at "/enforcement" is absent
    When I GET "/activations/a-4/artifacts?kind=directive&env=activity:analysis"
    Then the response status is 200
    And the field at "/inapplicable/0/artifactId" is "ORG_RELEASE_GATE"

  Scenario: a profile's governance marks each entry: a required directive it lists reads in force, required and inapplicable
    D1 (#752), the Architect's direction of 2026-12-13: the read of an agent profile takes env, and every entry in force
    carries its mark beside its adoption and its force, as the item read marks the item. The project's release-guard
    requires org-base's ORG_RELEASE_GATE, which pertains to implementation and review: during analysis the entry is
    active, required and inapplicable, with the deciding fact; read for implementation in Java it applies; read with
    no env, the established facts alone decide, and the unstated facets leave it undetermined. The mark changes neither
    the adoption nor the force, and is no exemption.
    Given the example pack "org-base" of the charter
    And the project pack "gate" with the file "pack.yaml":
      """
      pack_id: 01M9D1G0000000000000000GT1
      pack_version: 1.0.0
      parent_pack: null
      name: gate
      pack_level: project
      pack_drg: drg/fragment.yaml
      depends_on:
        - pack_id: 01M6Y9ACNAAD96XPNQS0XWP2FF
          range: '>=1.0,<2'
      """
    And the project pack "gate" with the file "drg/fragment.yaml":
      """
      nodes: []
      edges:
      - source: agent_profile:release-guard
        target: org-base::directive:ORG_RELEASE_GATE
        relation: requires
      """
    And the project pack "gate" with the file "agent_profiles/release-guard.agent.yaml":
      """
      profile-id: release-guard
      name: Release Guard
      role: reviewer
      purpose: Hold the project's releases to the organisation's gate.
      specialization:
        primary-focus: Release readiness
      """
    And the activation "g" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "gate"}], "selected": {"agent_profile": ["release-guard"], "directive": ["ORG_RELEASE_GATE"]}}
      """
    When I GET "/activations/g/artifacts/agent_profile/release-guard?env=activity:analysis"
    Then the response status is 200
    And the field at "/governance/0/artifactId" is "ORG_RELEASE_GATE"
    And the field at "/governance/0/state" is "active"
    And the field at "/governance/0/enforcement" is "required"
    And the field at "/governance/0/applicability/outcome" is "inapplicable"
    And the field at "/governance/0/applicability/failed/0/facet" is "built-in::activity"
    And the field at "/governance/0/applicability/failed/0/stated/0" is "analysis"
    And the field at "/governance/0/applicability/failed/0/origin" is "request"
    And the field at "/applicability" is absent
    And the field at "/_links/self/href" is "/api/v1/activations/g/artifacts/agent_profile/release-guard?env=activity:analysis"
    When I GET "/activations/g/artifacts/agent_profile/release-guard?env=activity:implementation&env=language:java,python"
    Then the response status is 200
    And the field at "/_links/self/href" is "/api/v1/activations/g/artifacts/agent_profile/release-guard?env=activity:implementation&env=language:java,python"
    And the field at "/governance/0/enforcement" is "required"
    And the field at "/governance/0/applicability/outcome" is "applicable"
    When I GET "/activations/g/artifacts/agent_profile/release-guard"
    Then the response status is 200
    And the field at "/governance/0/state" is "active"
    And the field at "/governance/0/applicability/outcome" is "undetermined"
    And the field at "/governance/0/applicability/open/0/facet" is "built-in::activity"
    When I GET "/activations/g/artifacts/agent_profile/release-guard?env=activity:nowhere"
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "environment_value_unknown"
