# ADR-0088 over charter's built-in example pack (ADR-0070): the consultation context in the representative work of
# Operation Open Door, on a realistic graph. The built-in pack scopes most of its directives to software-dev steps and
# three (DIRECTIVE_032, DIRECTIVE_041, DIRECTIVE_051) to nothing; its default preset requires the paradigm atomic-design,
# the tactic adversarial-qa-handoff and the styleguide boring-code-review, which nothing scopes. java-jenny specializes
# implementer-ivan, requires DIRECTIVE_010, DIRECTIVE_003, the java-conventions styleguide and the procedure
# adversarial-squad-deployment, and applies to Java work other than analysis. DIRECTIVE_010 requires DIRECTIVE_001.
#
# Steps this file adds to the vocabulary of README.md (bound in EffectiveGraphSteps):
# - `Then the guidance lists, in order:` with one line per item of artifacts, `<kind>:<id> <appliesThrough> <state>`,
#   and ` suggestion` after a suggested item.

@contract @activations
Feature: The consultation context over the built-in example pack: ordinary work, a defect, a review and a work package
  Each actor states what it knows. What applies is listed with the part that reached it; what is in force for other
  work is counted and named on request; what is required and not adopted is named; nothing unspecified, unadopted or
  unavailable is passed off as binding.

  Background:
    Given the example pack "built-in" of the charter
    And the activation "act" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}],
       "selected": {
         "mission_type": ["software-dev"],
         "agent_profile": ["implementer-ivan", "java-jenny", "reviewer-renata"],
         "directive": ["DIRECTIVE_001", "DIRECTIVE_003", "DIRECTIVE_010", "DIRECTIVE_024", "DIRECTIVE_030",
                       "DIRECTIVE_032", "DIRECTIVE_037", "DIRECTIVE_041", "DIRECTIVE_051"],
         "tactic": ["stopping-conditions", "tdd-red-green-refactor"],
         "styleguide": ["java-conventions"],
         "paradigm": ["trunk-based"]}}
      """

  Scenario: A contributor consults the charter before deciding how to work, stating nothing
    When I GET "/activations/act/context?consult=directive:DIRECTIVE_030"
    Then the response status is 200
    And the guidance lists, in order:
      """
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      tactic:adversarial-qa-handoff project active
      """
    And the field at "/consulted/0/standing" is "in_force_elsewhere"
    And the field at "/consulted/0/scopedBy/0" is "action:software-dev/implement"
    And the field at "/consulted/0/scopedBy/1" is "action:software-dev/review"
    And the field at "/unadoptedRequirements" holds exactly 0 items

  Scenario: An engineer corrects a defect without a mission, as the profile it works as
    The profile's ancestor and what they require apply through the profile; with depth 1 a suggestion is listed as
    material. The quality gate the implement step scopes is not listed: asked by name it answers in_force_elsewhere. The
    procedure the profile requires and the activation does not adopt is named, not listed. The review styleguide the
    preset requires is written for Python: in force, listed, marked inapplicable to Java, and asked by name it
    answers inapplicable.
    When I GET "/activations/act/context?agentProfile=java-jenny&consult=directive:DIRECTIVE_030&consult=tactic:autonomous-operation-protocol&consult=styleguide:boring-code-review&env=activity:implementation&env=language:java&depth=1"
    Then the response status is 200
    And the guidance lists, in order:
      """
      agent_profile:implementer-ivan profile active
      directive:DIRECTIVE_001 profile active
      directive:DIRECTIVE_003 profile active
      directive:DIRECTIVE_010 profile active
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      styleguide:boring-code-review profile active
      styleguide:java-conventions profile active
      tactic:adversarial-qa-handoff project active
      tactic:autonomous-operation-protocol profile inactive suggestion
      """
    And the field at "/agentProfile/applicability/outcome" is "applicable"
    And the field "standing" of the elements of "consulted" is, in order:
      """
      in_force_elsewhere
      available_suggested
      inapplicable
      """
    And the field at "/unadoptedRequirements/0/artifactId" is "adversarial-squad-deployment"
    And the field at "/unadoptedRequirements/0/requiredBy/0" is "agent_profile:java-jenny"
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      boring-code-review
      """

  Scenario: A reviewer assesses an architecture ad hoc
    When I GET "/activations/act/context?agentProfile=reviewer-renata&env=activity:review"
    Then the response status is 200
    And the context lists "directive:DIRECTIVE_001" as "listed / profile"
    And the context lists "directive:DIRECTIVE_030" as "absent"

  Scenario: An implementer of a work package within a mission is told the step's guidance and what its profile adds
    When I GET "/activations/act/mission-types/software-dev/actions/implement/context"
    Then the response status is 200
    And I remember the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts"
    When I GET "/activations/act/context?missionType=software-dev&action=implement"
    Then the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts" are the remembered ones
    When I GET "/activations/act/context?missionType=software-dev&action=implement&agentProfile=java-jenny"
    Then the response status is 200
    And the context lists "directive:DIRECTIVE_030" as "listed / action"
    And the context lists "agent_profile:implementer-ivan" as "listed / profile"
    And the context lists "styleguide:java-conventions" as "listed / profile"
    And the context lists "directive:DIRECTIVE_032" as "listed / project"
    And the context lists "directive:DIRECTIVE_037" as "absent"

  Scenario: An inapplicable profile stays in force and is marked, not dropped
    java-jenny does not pertain to analysis. Stated for an analysis, it is answered in force and marked inapplicable,
    and what applies through it is still listed: a declaration never relaxes what the activation establishes.
    When I GET "/activations/act/context?agentProfile=java-jenny&env=activity:analysis"
    Then the response status is 200
    And the field at "/agentProfile/state" is "active"
    And the field at "/agentProfile/applicability/outcome" is "inapplicable"
    And the context lists "directive:DIRECTIVE_010" as "listed / profile"
