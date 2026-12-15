# Operation Open Door (ADR-0088): mission-independent consultation of an activation. getEffectiveGuidance answers what
# the activation establishes for work stated by any combination of its contextual dimensions, none required: the
# ownership rule of the action context with each part run only for a stated dimension, a profile part, and the project
# part always. Over charter's built-in example pack (ADR-0070), whose directives are mostly scoped to software-dev
# steps, three of them (DIRECTIVE_032, DIRECTIVE_041, DIRECTIVE_051) to nothing, and whose java-jenny profile
# specializes implementer-ivan, requires DIRECTIVE_010 and DIRECTIVE_003 and the java-conventions styleguide, and
# applies to Java work other than analysis.
#
# The scenarios are the commission's representative work, and its counterexamples: unspecified guidance (scoped to a
# step not stated), inapplicable guidance (a profile marked inapplicable stays in force and listed, and is no
# exemption), unadopted guidance (a suggestion, an asked artifact not in force) and unavailable guidance (an asked
# artifact not held, a stated profile or mission type out of force) are never listed as governance that applies.
#
# Steps this file adds to the vocabulary of README.md (bound in EffectiveGraphSteps):
# - `Then the guidance lists, in order:` with one line per item of artifacts, `<kind>:<id> <appliesThrough> <state>`,
#   and ` suggestion` after a suggested item.

@contract @activations
Feature: An actor consults an activation without a mission
  A charter establishes a way of working for a context, and an actor consults it however its work is coordinated. The
  consultation states what the actor knows (a profile, the environment, a mission and step when it takes part in one),
  is told what applies and why, which items are only material, and what exists for work it did not state.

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
    No mission, no profile and no circumstance is required. The project-wide directives apply; what the activation
    establishes for mission steps is named with its owners and not listed.
    When I GET "/activations/act/guidance"
    Then the response status is 200
    And the guidance lists, in order:
      """
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      tactic:adversarial-qa-handoff project active
      """
    And the field at "/stated" is an empty object
    And the field at "/unadoptedRequirements" holds exactly 0 items
    And the field at "/notInForce" holds exactly 0 items
    And the field "artifactId" of the elements of "scopedElsewhere" is, in order:
      """
      DIRECTIVE_001
      DIRECTIVE_003
      DIRECTIVE_010
      DIRECTIVE_024
      DIRECTIVE_030
      DIRECTIVE_037
      trunk-based
      stopping-conditions
      tdd-red-green-refactor
      """
    And the field at "/scopedElsewhere/4/scopedBy" holds exactly 2 items
    And the field at "/scopedElsewhere/4/scopedBy/0" is "action:software-dev/implement"
    And the field at "/scopedElsewhere/4/scopedBy/1" is "action:software-dev/review"
    And the field at "/_links/up/href" is "/api/v1/activations/act"
    And the field at "/_links/effective-context" is absent

  Scenario: An engineer corrects a defect without a mission, as the profile it works as
    The profile, its in-force ancestor and what they require apply through the profile; with depth 1 what the profile
    suggests and the activation does not adopt is listed as material. The step-scoped quality gate DIRECTIVE_030 is
    not listed: asked by name, it answers scoped_elsewhere, and the suggested tactic answers suggested. The procedure the
    profile requires and the activation does not adopt is named in unadoptedRequirements, not listed. The review
    styleguide the default preset requires is written for Python: in force, listed, and marked inapplicable to Java.
    When I GET "/activations/act/guidance?profile=java-jenny&consult=directive:DIRECTIVE_030&consult=tactic:autonomous-operation-protocol&env=activity:implementation&env=language:java&depth=1"
    Then the response status is 200
    And the guidance lists, in order:
      """
      agent_profile:implementer-ivan profile active
      agent_profile:java-jenny profile active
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
    And the field at "/stated/profile" is "java-jenny"
    And the field at "/artifacts/1/applicability/outcome" is "applicable"
    And the field at "/artifacts/2/enforcement" is "required"
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      boring-code-review
      """
    And the field "artifactId" of the elements of "scopedElsewhere" is, in order:
      """
      DIRECTIVE_024
      DIRECTIVE_030
      DIRECTIVE_037
      trunk-based
      stopping-conditions
      tdd-red-green-refactor
      """
    And the field at "/consulted/0/standing" is "scoped_elsewhere"
    And the field at "/consulted/0/_links/effective-artifact/href" is "/api/v1/activations/act/artifacts/directive/DIRECTIVE_030"
    And the field at "/consulted/1/standing" is "suggested"
    And the field at "/unadoptedRequirements" holds exactly 1 item
    And the field at "/unadoptedRequirements/0/kind" is "procedure"
    And the field at "/unadoptedRequirements/0/artifactId" is "adversarial-squad-deployment"
    And the field at "/unadoptedRequirements/0/requiredBy/0" is "agent_profile:java-jenny"

  Scenario: A reviewer assesses an architecture ad hoc
    The reviewer's architectural-integrity directive applies through the profile, whatever mission exists.
    When I GET "/activations/act/guidance?profile=reviewer-renata&env=activity:review"
    Then the response status is 200
    And the guidance lists, in order:
      """
      agent_profile:reviewer-renata profile active
      directive:DIRECTIVE_001 profile active
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      tactic:adversarial-qa-handoff project active
      """

  Scenario: An implementer of a work package within a mission is told the step's guidance and what its profile adds
    Stating the mission type and the action lists exactly the items of their action context; the profile adds what the
    step does not reach, labelled profile.
    When I GET "/activations/act/mission-types/software-dev/actions/implement/context"
    Then the response status is 200
    And I remember the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts"
    When I GET "/activations/act/guidance?missionType=software-dev&action=implement"
    Then the response status is 200
    And the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts" are the remembered ones
    And the field at "/_links/effective-context/href" is "/api/v1/activations/act/mission-types/software-dev/actions/implement/context"
    When I GET "/activations/act/guidance?missionType=software-dev&action=implement&profile=java-jenny"
    Then the response status is 200
    And the context lists "directive:DIRECTIVE_030" as "listed / action"
    And the context lists "directive:DIRECTIVE_001" as "listed / action"
    And the context lists "agent_profile:java-jenny" as "listed / profile"
    And the context lists "styleguide:java-conventions" as "listed / profile"
    And the context lists "directive:DIRECTIVE_032" as "listed / project"
    And the context lists "directive:DIRECTIVE_037" as "absent"

  Scenario: An inapplicable profile stays in force and listed, and is marked, not dropped
    java-jenny states that it does not pertain to analysis. Consulted as it for an analysis, it is in force, listed and
    marked inapplicable: inapplicability is no exemption and no removal. The required adversarial-qa-handoff tactic,
    written for implementation and review, is marked inapplicable the same way.
    When I GET "/activations/act/guidance?profile=java-jenny&env=activity:analysis"
    Then the response status is 200
    And the context lists "agent_profile:java-jenny" as "listed / profile"
    And the field at "/artifacts/1/state" is "active"
    And the field at "/artifacts/1/applicability/outcome" is "inapplicable"
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      java-jenny
      adversarial-qa-handoff
      """

  Scenario: Each artifact asked by name is answered with its standing, and asking never makes it apply
    When I GET "/activations/act/guidance?consult=directive:DIRECTIVE_032&consult=directive:DIRECTIVE_030&consult=styleguide:java-conventions&consult=tactic:acceptance-test-first&consult=directive:NOT_HELD_ANYWHERE&consult=directive:DIRECTIVE_032"
    Then the response status is 200
    And the field "standing" of the elements of "consulted" is, in order:
      """
      listed
      scoped_elsewhere
      in_force_unreached
      not_in_force
      not_held
      """
    And the field at "/consulted/4/_links" is absent
    And the guidance lists, in order:
      """
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      tactic:adversarial-qa-handoff project active
      """

  Scenario: A stated profile the activation does not put in force lists nothing through it, and the rest still answers
    When I GET "/activations/act/guidance?profile=python-pedro"
    Then the response status is 200
    And the field at "/notInForce" holds exactly 1 item
    And the field at "/notInForce/0/kind" is "agent_profile"
    And the field at "/notInForce/0/artifactId" is "python-pedro"
    And the guidance lists, in order:
      """
      directive:DIRECTIVE_032 project active
      directive:DIRECTIVE_041 project active
      directive:DIRECTIVE_051 project active
      paradigm:atomic-design project active
      tactic:adversarial-qa-handoff project active
      """

  Scenario: A stated mission type the activation does not put in force walks no step, and the project part still answers
    The built-in default preset requires software-dev, so this counterexample uses a pack of its own: mission type m,
    its step s scoping directive D, and directive P that nothing scopes. The activation selects both directives and not m.
    Given the org pack "solo" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: solo-pack
      pack_level: org
      """
    And the org pack "solo" with the file "missions/m/m.mission-type.yaml":
      """
      schema_version: "1.0"
      id: m
      title: m
      description: m
      steps:
        - id: s
          title: s
          role: implementer
      """
    And the org pack "solo" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D
      intent: D
      enforcement: required
      """
    And the org pack "solo" with the file "directives/P.directive.yaml":
      """
      schema_version: '1.0'
      id: P
      title: P
      intent: P
      enforcement: advisory
      """
    And the org pack "solo" with the file "edges.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:m/s
        kind: action
        label: s
      edges:
      - source: mission_type:m
        target: action:m/s
        relation: requires
      - source: action:m/s
        target: directive:D
        relation: scope
      """
    And the activation "no-mission" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "solo"}], "selected": {"directive": ["D", "P"]}}
      """
    When I GET "/activations/no-mission/mission-types/m/actions/s/context"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 0 items
    When I GET "/activations/no-mission/guidance?missionType=m&action=s"
    Then the response status is 200
    And the field at "/notInForce" holds exactly 1 item
    And the field at "/notInForce/0/kind" is "mission_type"
    And the field at "/notInForce/0/artifactId" is "m"
    And the guidance lists, in order:
      """
      directive:P project active
      """
    And the field "artifactId" of the elements of "scopedElsewhere" is, in order:
      """
      D
      """
    And the field at "/scopedElsewhere/0/scopedBy/0" is "action:m/s"
    And the field at "/_links/effective-context" is absent

  Scenario: Unknown names are refused, and an action needs its mission type
    When I GET "/activations/act/guidance?profile=nobody"
    Then the response status is 404
    And the problem code is "artifact_not_found"
    When I GET "/activations/act/guidance?missionType=no-such-type"
    Then the response status is 404
    And the problem code is "mission_type_not_found"
    When I GET "/activations/act/guidance?missionType=software-dev&action=no-such-step"
    Then the response status is 404
    And the problem code is "action_not_found"
    When I GET "/activations/act/guidance?action=implement"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/act/guidance?consult=mission:software-dev"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/act/guidance?env=mood:happy"
    Then the response status is 422
    And the problem code is "validation_failed"
    When I GET "/activations/nowhere/guidance"
    Then the response status is 404
    And the problem code is "activation_not_found"

  Scenario: The consultation is a conditional read whose tag names what it states
    When I GET "/activations/act/guidance?profile=java-jenny"
    Then the response status is 200
    And I remember the header "ETag"
    When I GET "/activations/act/guidance?profile=java-jenny" accepting "application/json" with If-None-Match the remembered header "ETag"
    Then the response status is 304
    And the response body is empty
    When I GET "/activations/act/guidance?profile=reviewer-renata"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header
