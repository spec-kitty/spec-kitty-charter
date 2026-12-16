# ADR-0088 (Operation Open Door): the consultation context. An actor who works in the context an activation governs
# asks what applies to it without stating a mission type or a step. The read is the project part of the ownership rule
# of the action context (effective-context-scoping.feature), asked on its own, with the governance walk of a stated
# agent profile before it. Written before the service answered the route.
#
# One fixture serves every scenario. The org pack "team" holds the mission type software-dev with one step, six
# directives, a styleguide and two agent profiles:
#   ARCH_INTEGRITY    in force, scoped by nothing: project-wide.
#   DECISION_RECORDS  in force, scoped by nothing, and required by architect-alphonso.
#   JAVA_STYLE        in force, scoped by nothing, with a condition on the language (any_of java).
#   TEST_FIRST        in force, scoped by action:software-dev/implement: bound to a step of a mission.
#   REVIEW_NOTES      in force, scoped by mission_type:software-dev: bound to a mission type.
#   NOT_ADOPTED       held by the pack and not selected: available, and not established.
#   IMPL_NOTES        held, not selected by "desk"; scoped by the step implement, and it enhances ARCH_INTEGRITY.
#   adr-drafting      a tactic held and not selected, which DECISION_RECORDS suggests: a suggestion at depth 1.
#   adr-style         a styleguide in force that only architect-alphonso requires.
#   architect-alphonso  in force.  implementer-ivan  held, not selected; it requires TEST_FIRST.
#
# Steps: the vocabulary of README.md, and `the context lists "<kind>:<id>" as "<expected>"` of
# effective-context-scoping.feature, which reads the artifacts of any context.

@contract @activations
Feature: The consultation context says what applies to an actor who states no mission
  getEffectiveConsultationContext takes the activation, an optional agent profile and the stated environment, and no
  mission type or action. It lists the artifacts in force that the profile's governance walk or the project-wide roots
  reach, names every other artifact in force, and marks what pertains to the stated circumstances. What is unavailable,
  inapplicable or unstated is reported as such and never passed off as binding, and what is bound to a mission is
  never passed off as absent.

  Background:
    Given the org pack "team" with the file "pack.yaml":
      """
      pack_id: 01M4P01D5TWB5FKZGNNQG3944A
      pack_version: 1.0.0
      parent_pack: null
      name: team
      pack_level: org
      """
    And the org pack "team" with the file "facets.yaml":
      """
      schema_version: "1.0"
      facets:
        - id: language
          title: Language
          description: The languages of the work at hand.
          use: applicability
          cardinality: many
          values:
            - id: cobol
              title: COBOL
            - id: java
              title: Java
        - id: activity
          title: Kind of activity
          description: The kind of work being done when guidance is asked for.
          use: applicability
          cardinality: one
          values:
            - id: design-review
              title: Reviewing a design
            - id: implementation
              title: Implementing a change
      """
    And the org pack "team" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: software-dev
      description: software-dev
      steps:
        - id: implement
          title: implement
          role: implementer
      """
    And the org pack "team" with the file "directives/ARCH_INTEGRITY.directive.yaml":
      """
      schema_version: '1.0'
      id: ARCH_INTEGRITY
      title: Architectural integrity
      intent: Keep the architecture coherent.
      enforcement: required
      """
    And the org pack "team" with the file "directives/DECISION_RECORDS.directive.yaml":
      """
      schema_version: '1.0'
      id: DECISION_RECORDS
      title: Decision records
      intent: Record consequential decisions.
      enforcement: advisory
      """
    And the org pack "team" with the file "directives/JAVA_STYLE.directive.yaml":
      """
      schema_version: '1.0'
      id: JAVA_STYLE
      title: Java style
      intent: Write Java the house way.
      enforcement: required
      applicability:
        - facet: language
          any_of: [java]
      """
    And the org pack "team" with the file "directives/TEST_FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: TEST_FIRST
      title: Test first
      intent: Write the test before the change.
      enforcement: required
      """
    And the org pack "team" with the file "directives/REVIEW_NOTES.directive.yaml":
      """
      schema_version: '1.0'
      id: REVIEW_NOTES
      title: Review notes
      intent: Leave notes for the reviewer of the mission.
      enforcement: advisory
      """
    And the org pack "team" with the file "directives/IMPL_NOTES.directive.yaml":
      """
      schema_version: '1.0'
      id: IMPL_NOTES
      title: Implementation notes
      intent: Add what an implementer needs to keep the architecture coherent.
      enforcement: advisory
      """
    And the org pack "team" with the file "directives/NOT_ADOPTED.directive.yaml":
      """
      schema_version: '1.0'
      id: NOT_ADOPTED
      title: Not adopted
      intent: A directive the pack offers and the activation does not select.
      enforcement: required
      """
    And the org pack "team" with the file "tactics/adr-drafting.tactic.yaml":
      """
      schema_version: '1.0'
      id: adr-drafting
      name: Draft a decision record
      steps:
        - title: State the decision and its consequences
      """
    And the org pack "team" with the file "styleguides/adr-style.styleguide.yaml":
      """
      schema_version: '1.0'
      id: adr-style
      title: ADR style
      scope: docs
      principles:
        - name: One decision per record
          description: A record states one decision and its consequences.
      """
    And the org pack "team" with the file "agent_profiles/architect-alphonso.agent.yaml":
      """
      profile-id: architect-alphonso
      name: Architect Alphonso
      role: architect
      purpose: Assess and shape the architecture.
      specialization:
        primary-focus: Architecture
      """
    And the org pack "team" with the file "agent_profiles/implementer-ivan.agent.yaml":
      """
      profile-id: implementer-ivan
      name: Implementer Ivan
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Implementation
      """
    And the org pack "team" with the file "edges.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/implement
        relation: requires
      - source: action:software-dev/implement
        target: directive:TEST_FIRST
        relation: scope
      - source: mission_type:software-dev
        target: directive:REVIEW_NOTES
        relation: scope
      - source: action:software-dev/implement
        target: directive:IMPL_NOTES
        relation: scope
      - source: directive:IMPL_NOTES
        target: directive:ARCH_INTEGRITY
        relation: enhances
      - source: agent_profile:architect-alphonso
        target: directive:DECISION_RECORDS
        relation: requires
      - source: agent_profile:architect-alphonso
        target: styleguide:adr-style
        relation: requires
      - source: agent_profile:implementer-ivan
        target: directive:TEST_FIRST
        relation: requires
      - source: directive:DECISION_RECORDS
        target: tactic:adr-drafting
        relation: suggests
        when: when a decision is consequential
        reason: A drafted record is easier to review.
      """
    And the activation "desk" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team"}], "selected": {
        "mission_type": ["software-dev"],
        "directive": ["ARCH_INTEGRITY", "DECISION_RECORDS", "JAVA_STYLE", "TEST_FIRST", "REVIEW_NOTES"],
        "styleguide": ["adr-style"],
        "agent_profile": ["architect-alphonso"]}}
      """

  Scenario Outline: A contributor who states nothing but the activation: <artifact> is <expected>
    A contributor consults the practices of the project before deciding how to undertake a piece of work. No mission
    type, no step and no profile is stated. The three directives no action and no mission type scopes are listed
    project-wide. The directive a step scopes, the one the mission type scopes and the styleguide only a profile
    requires are in force and are not listed; the directive the activation does not select is not in force. Nothing
    is listed through a mission, because none was stated.
    When I GET "/activations/desk/context"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 3 items
    And the response body has no field at "/agentProfile"
    And the response body has no field at "/missionType"
    And the context lists "<artifact>" as "<expected>"
    Examples:
      | artifact                   | expected         |
      | directive:ARCH_INTEGRITY   | listed / project |
      | directive:DECISION_RECORDS | listed / project |
      | directive:JAVA_STYLE       | listed / project |
      | directive:TEST_FIRST       | absent           |
      | directive:REVIEW_NOTES     | absent           |
      | directive:NOT_ADOPTED      | absent           |
      | styleguide:adr-style       | absent           |

  Scenario: What is in force and not listed is counted, and named with its standing on request
    The answer never passes for the whole of the governance, and an ordinary consultation does not pay for an inventory.
    notListed counts every artifact in force that no stated dimension reaches: the step-bound and the mission-bound
    directive are in force elsewhere; the profile, the mission type and the styleguide are in force and reached by
    nothing stated. Asked with
    include=not_listed, each is named with its standing, a scoped one with its owners. NOT_ADOPTED is available and not
    established: it is in neither, and in no bucket of the skipped report; the effective list says why it is not in force.
    When I GET "/activations/desk/context"
    Then the response status is 200
    And the field at "/notListed/inForceElsewhere" is 2
    And the field at "/notListed/inForce" is 3
    And the field at "/notListed/items" is absent
    And the field at "/_links/not-listed/href" is "/api/v1/activations/desk/context?include=not_listed"
    When I follow the link "not-listed"
    Then the response status is 200
    And the field at "/notListed/items" holds exactly the ids:
      """
      agent_profile:architect-alphonso
      directive:REVIEW_NOTES
      directive:TEST_FIRST
      mission_type:software-dev
      styleguide:adr-style
      """
    And the field at "/notListed/items/1/standing" is "in_force_elsewhere"
    And the field at "/notListed/items/1/scopedBy/0" is "mission_type:software-dev"
    And the field at "/notListed/items/2/scopedBy/0" is "action:software-dev/implement"
    And the field at "/notListed/items/4/standing" is "in_force"
    And the field at "/notListed/items/4/scopedBy" is absent
    And the field at "/_links/not-listed" is absent
    And the field at "/_links/artifacts/href" is "/api/v1/activations/desk/artifacts"
    And the field at "/skipped/skippedDeactivated" holds exactly 0 items
    And the field at "/skipped/staleIds" holds exactly 0 items
    And the field at "/skipped/requiredNotInForce" holds exactly 0 items
    When I GET "/activations/desk/artifacts/directive/NOT_ADOPTED"
    Then the response status is 200
    And the field at "/state" is "inactive"
    And the field at "/reason" is "not_selected"

  Scenario Outline: An architect assesses a design outside any mission: <artifact> is <expected>
    The request states the profile and the activity. What the profile's governance walk reaches is listed through the
    profile, the directive that is also project-wide included: the first part that reaches an artifact lists it. The
    styleguide only the profile requires is now listed. The step-bound directive stays out.
    When I GET "/activations/desk/context?agentProfile=architect-alphonso&env=activity:design-review"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 4 items
    And the field at "/agentProfile/artifactId" is "architect-alphonso"
    And the field at "/agentProfile/state" is "active"
    And the field at "/agentProfile/reason" is "selected"
    And the field at "/agentProfile/_links/effective-artifact/href" is "/api/v1/activations/desk/artifacts/agent_profile/architect-alphonso"
    And the context lists "<artifact>" as "<expected>"
    Examples:
      | artifact                   | expected         |
      | directive:DECISION_RECORDS | listed / profile |
      | styleguide:adr-style       | listed / profile |
      | directive:ARCH_INTEGRITY   | listed / project |
      | directive:JAVA_STYLE       | listed / project |
      | directive:TEST_FIRST       | absent           |

  Scenario: The architect's answer echoes what it was told, with the origin of each fact, and repeats the request in self
    Charter resolves from the circumstances the actor declares and verifies none of them: the fact is answered with
    the origin request. notListed shrinks by what the profile reached and by the stated profile itself, which
    agentProfile answers.
    When I GET "/activations/desk/context?agentProfile=architect-alphonso&env=activity:design-review"
    Then the response status is 200
    And the field at "/environment" holds exactly 1 item
    And the field at "/environment/0/facet" is "team::activity"
    And the field at "/environment/0/origin" is "request"
    And the field at "/environment/0/classification" is "supplement"
    And the field at "/notListed/inForceElsewhere" is 2
    And the field at "/notListed/inForce" is 1
    And the field at "/_links/self/href" is "/api/v1/activations/desk/context?agentProfile=architect-alphonso&env=activity:design-review"
    And the field at "/_links/up/href" is "/api/v1/activations/desk"

  Scenario: An engineer corrects a defect in COBOL without a mission: the Java directive stays in force and is marked inapplicable
    Applicability, adoption and normative force are three facts. The directive is listed, in force and required, and
    marked inapplicable with the fact that decided it: the mark is no exemption and removes nothing.
    When I GET "/activations/desk/context?env=language:cobol&env=activity:implementation"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 3 items
    And the context lists "directive:JAVA_STYLE" as "listed / project"
    And the field at "/artifacts/2/artifactId" is "JAVA_STYLE"
    And the field at "/artifacts/2/state" is "active"
    And the field at "/artifacts/2/enforcement" is "required"
    And the field at "/artifacts/2/applicability/outcome" is "inapplicable"
    And the field at "/artifacts/2/applicability/failed/0/facet" is "team::language"
    And the field at "/artifacts/2/applicability/failed/0/stated/0" is "cobol"
    And the field at "/artifacts/2/applicability/failed/0/origin" is "request"
    And the field at "/inapplicable" holds exactly 1 item
    And the field at "/inapplicable/0/artifactId" is "JAVA_STYLE"
    And the response body has no field at "/artifacts/0/applicability"

  Scenario: An unstated circumstance is reported as undetermined, never read as applicable
    The engineer states no language. The condition is open: the answer says which facet is unstated and which values
    it declares, so the actor can state one. Undetermined is not applicable and not inapplicable.
    When I GET "/activations/desk/context"
    Then the response status is 200
    And the field at "/artifacts/2/artifactId" is "JAVA_STYLE"
    And the field at "/artifacts/2/applicability/outcome" is "undetermined"
    And the field at "/artifacts/2/applicability/open/0/facet" is "team::language"
    And the field at "/artifacts/2/applicability/open/0/reason" is "unstated"
    And the field at "/inapplicable" holds exactly 0 items
    When I GET "/activations/desk/context?env=language:java"
    Then the response status is 200
    And the field at "/artifacts/2/applicability/outcome" is "applicable"

  Scenario: A profile the activation does not put in force adds nothing, and the answer says so
    implementer-ivan is held by the pack and not selected. Its walk would reach TEST_FIRST, which is in force; the
    profile is only available, so nothing applies through it. The answer names its state and reason and lists what
    it lists for no profile.
    When I GET "/activations/desk/context?agentProfile=implementer-ivan"
    Then the response status is 200
    And the field at "/agentProfile/artifactId" is "implementer-ivan"
    And the field at "/agentProfile/state" is "inactive"
    And the field at "/agentProfile/reason" is "not_selected"
    And the field at "/artifacts" holds exactly 3 items
    And the context lists "directive:TEST_FIRST" as "absent"
    And the context lists "directive:ARCH_INTEGRITY" as "listed / project"
    And the field at "/notListed/inForceElsewhere" is 2
    And the field at "/notListed/inForce" is 3

  Scenario: A suggestion is listed as available material, never as governance in force
    At depth 1 the tactic DECISION_RECORDS suggests is listed with the words of the edge. It is not selected: its
    state is inactive, it carries a suggestion, and its appliesThrough says through which part it was reached, not
    that it applies. It is not counted in notListed, which counts what is in force. At the default depth it is absent.
    When I GET "/activations/desk/context?depth=1"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 4 items
    And the field at "/artifacts/3/kind" is "tactic"
    And the field at "/artifacts/3/artifactId" is "adr-drafting"
    And the field at "/artifacts/3/state" is "inactive"
    And the field at "/artifacts/3/reason" is "not_selected"
    And the field at "/artifacts/3/suggestion/when" is "when a decision is consequential"
    And the field at "/artifacts/3/appliesThrough" is "project"
    And the field at "/notListed/inForceElsewhere" is 2
    And the field at "/notListed/inForce" is 3
    And the field at "/_links/self/href" is "/api/v1/activations/desk/context?depth=1"
    When I GET "/activations/desk/context"
    Then the field at "/artifacts" holds exactly 3 items

  Scenario Outline: What the request names and is not there is refused, never answered as nothing: <path>
    When I GET "<path>"
    Then the response status is <status>
    And the field "code" of the response body is "<code>"
    Examples:
      | path                                             | status | code                 |
      | /activations/desk/context?agentProfile=nobody    | 404    | artifact_not_found   |
      | /activations/desk/context?agentProfile=a::b      | 404    | artifact_not_found   |
      | /activations/nowhere/context                     | 404    | activation_not_found |
      | /activations/desk/context?env=mood:happy         | 422    | validation_failed    |
      | /activations/desk/context?missionType=nothing    | 404    | mission_type_not_found |
      | /activations/desk/context?missionType=software-dev&action=nothing | 404 | action_not_found |

  Scenario Outline: A request that is not well formed is a 400 problem without a code: <path>
    When I GET "<path>"
    Then the response status is 400
    And the response body has no field at "/code"
    Examples:
      | path                                      |
      | /activations/desk/context?depth=2         |
      | /activations/desk/context?env=cobol       |
      | /activations/desk/context?agentProfile=   |
      | /activations/desk/context?action=implement |
      | /activations/desk/context?consult=mission:software-dev |
      | /activations/desk/context?include=not_listed&include=not_listed |

  Scenario: An actor who does implement a step of a mission asks the mission-keyed read, which the consultation links
    Mission-oriented resolution stays as it was. The step's context lists the step-bound and the mission-bound
    directive through the action and the mission type, and the project-wide ones as the consultation does. It never
    lists through a profile: it states none.
    When I GET "/activations/desk/context"
    Then the response status is 200
    When I follow the templated link "effective-context" with:
      | missionType | software-dev |
      | action      | implement    |
      | depth       | 0            |
    Then the response status is 200
    And the field at "/artifacts" holds exactly 5 items
    And the context lists "directive:TEST_FIRST" as "listed / action"
    And the context lists "directive:REVIEW_NOTES" as "listed / mission_type"
    And the context lists "directive:ARCH_INTEGRITY" as "listed / project"
    And the context lists "directive:DECISION_RECORDS" as "listed / project"
    And the context lists "styleguide:adr-style" as "absent"

  Scenario: A step of a mission, stated to the consultation, answers what its action context answers
    The consultation and the mission-keyed read are one resolution: with the mission type and the action stated and no
    profile, the consultation lists the same items, and links the step's own context.
    When I GET "/activations/desk/mission-types/software-dev/actions/implement/context"
    Then the response status is 200
    And I remember the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts"
    When I GET "/activations/desk/context?missionType=software-dev&action=implement"
    Then the response status is 200
    And the fields "kind,artifactId,state,appliesThrough" of the elements of "artifacts" are the remembered ones
    And the field at "/missionType" is "software-dev"
    And the field at "/action" is "implement"
    And the field at "/_links/effective-context/href" is "/api/v1/activations/desk/mission-types/software-dev/actions/implement/context"

  Scenario Outline: An architect who works a step of a mission states both, and each item says which reached it: <artifact> is <expected>
    The dimensions combine without a synthetic mission. The parts run in order, action, mission type, profile, project,
    and the first that reaches an artifact lists it: DECISION_RECORDS is project-wide and the profile requires it, so
    the profile lists it.
    When I GET "/activations/desk/context?missionType=software-dev&action=implement&agentProfile=architect-alphonso"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 6 items
    And the context lists "<artifact>" as "<expected>"
    Examples:
      | artifact                   | expected              |
      | directive:TEST_FIRST       | listed / action       |
      | directive:REVIEW_NOTES     | listed / mission_type |
      | directive:DECISION_RECORDS | listed / profile      |
      | styleguide:adr-style       | listed / profile      |
      | directive:ARCH_INTEGRITY   | listed / project      |
      | directive:JAVA_STYLE       | listed / project      |

  Scenario: Each artifact asked by name is answered with its standing, and asking never makes it apply
    Consulting material is not resolving governance. Asked with no dimension stated: ARCH_INTEGRITY is listed;
    adr-drafting is held and not adopted; TEST_FIRST is in force and scoped to a step not stated; the styleguide is in
    force and reached by nothing stated; an id no pack holds is not available at all. A repeated name is answered once.
    When I GET "/activations/desk/context?consult=directive:ARCH_INTEGRITY&consult=tactic:adr-drafting&consult=directive:TEST_FIRST&consult=styleguide:adr-style&consult=directive:NOWHERE&consult=directive:ARCH_INTEGRITY"
    Then the response status is 200
    And the field "standing" of the elements of "consulted" is, in order:
      """
      applicable
      available
      in_force_elsewhere
      in_force
      not_available
      """
    And the field at "/consulted/2/scopedBy/0" is "action:software-dev/implement"
    And the field at "/consulted/4/_links" is absent
    And the field at "/artifacts" holds exactly 3 items

  Scenario: An enhancer the answer reports, asked by name, keeps the standing of the step that scopes it
    IMPL_NOTES enhances ARCH_INTEGRITY and is scoped by the step implement. The activation "noted" puts it in force.
    With no step stated, ARCH_INTEGRITY is listed and reports IMPL_NOTES among its enhancements, so IMPL_NOTES is not
    counted as left out. Asked by name it is still governance in force for a step the consultation did not walk, with
    that step in scopedBy: reporting it as an enhancer does not make it read as reached by nothing. With the step
    stated, the step's own walk lists it.
    Given the activation "noted" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team"}], "selected": {
        "mission_type": ["software-dev"],
        "directive": ["ARCH_INTEGRITY", "IMPL_NOTES", "TEST_FIRST"]}}
      """
    When I GET "/activations/noted/context?consult=directive:IMPL_NOTES&consult=directive:TEST_FIRST"
    Then the response status is 200
    And the context lists "directive:ARCH_INTEGRITY" as "listed / project"
    And the context lists "directive:IMPL_NOTES" as "absent"
    And the field at "/enhancements/0/enhancedBy/0/artifactId" is "IMPL_NOTES"
    And the field "standing" of the elements of "consulted" is, in order:
      """
      in_force_elsewhere
      in_force_elsewhere
      """
    And the field at "/consulted/0/scopedBy/0" is "action:software-dev/implement"
    And the field at "/consulted/1/scopedBy/0" is "action:software-dev/implement"
    When I GET "/activations/noted/context?missionType=software-dev&action=implement&consult=directive:IMPL_NOTES"
    Then the response status is 200
    And the field at "/consulted/0/standing" is "applicable"

  Scenario: A requirement of the listing the activation has not adopted is named, and not listed
    The activation "lean" puts the architect in force without the styleguide the profile requires. The styleguide does
    not apply, and it is not lost: unadoptedRequirements names it with what requires it.
    Given the activation "lean" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team"}], "selected": {
        "directive": ["ARCH_INTEGRITY", "DECISION_RECORDS"],
        "agent_profile": ["architect-alphonso"]}}
      """
    When I GET "/activations/lean/context?agentProfile=architect-alphonso"
    Then the response status is 200
    And the context lists "styleguide:adr-style" as "absent"
    And the field at "/unadoptedRequirements" holds exactly 1 item
    And the field at "/unadoptedRequirements/0/kind" is "styleguide"
    And the field at "/unadoptedRequirements/0/artifactId" is "adr-style"
    And the field at "/unadoptedRequirements/0/requiredBy/0" is "agent_profile:architect-alphonso"

  Scenario: A stated mission type the activation does not put in force walks no step, and the rest still answers
    The activation "nomission" adopts the directives and not the mission type. Stating the step lists nothing through it:
    the skipped report names the mission type, the step-bound and the mission-bound directive are counted as scoped
    elsewhere, and the project-wide directives still apply. The mission-keyed read answers nothing for that step.
    Given the activation "nomission" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team"}], "selected": {
        "directive": ["ARCH_INTEGRITY", "TEST_FIRST", "REVIEW_NOTES"]}}
      """
    When I GET "/activations/nomission/mission-types/software-dev/actions/implement/context"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 0 items
    When I GET "/activations/nomission/context?missionType=software-dev&action=implement&include=not_listed"
    Then the response status is 200
    And the field at "/skipped/missionTypeNotInForce" holds exactly the ids:
      """
      mission_type:software-dev
      """
    And the context lists "directive:ARCH_INTEGRITY" as "listed / project"
    And the context lists "directive:TEST_FIRST" as "absent"
    And the field at "/notListed/items" holds exactly the ids:
      """
      directive:REVIEW_NOTES
      directive:TEST_FIRST
      """
    And the field at "/_links/effective-context/templated" is true

  Scenario: The answer is tied to the governance it was resolved from, and is the same answer when asked again
    When I GET "/activations/desk/context?agentProfile=architect-alphonso"
    Then the response status is 200
    And the field "revision" of the response body is a sha256 digest
    And the field "governanceFingerprint" of the response body is a sha256 digest
    When I remember the response body
    And I remember the header "ETag"
    And I GET "/activations/desk/context?agentProfile=architect-alphonso"
    Then the response body is the remembered one
    And the response header "ETag" is the remembered header
    When I GET "/activations/desk/context?agentProfile=architect-alphonso" with If-None-Match the remembered header "ETag"
    Then the response status is 304
    When I GET "/activations/desk/context" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header

  Scenario: The activation links its consultation context
    When I GET "/activations/desk"
    Then the response status is 200
    And the field at "/_links/consultation/href" is "/api/v1/activations/desk/context{?missionType,action,agentProfile,consult*,env*,include*,depth}"
    When I follow the templated link "consultation" with:
      | agentProfile | architect-alphonso |
    Then the response status is 200
    And the field at "/agentProfile/state" is "active"

  Scenario: A project with no mission type at all is consulted as it is
    The book project of journey 13 holds no mission type: three activities, one activation. Its five directives and
    four tactics are scoped by nothing and are listed project-wide; the styleguide and the two profiles are in force,
    reached by nothing listed, and counted; asked, they are named. The writer drafting the chapter is told which of the
    nine pertain to text.
    Given the example pack "book-facets" of the charter
    And the example pack "book-project" of the charter
    And the activation "book" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "book-project"}],
       "selected": {
         "directive": ["BOOK_FIXTURE_NO_ALLOWANCE", "BOOK_LISTINGS", "DIRECTIVE_034", "DIRECTIVE_047", "DIRECTIVE_050"],
         "tactic": ["avoid-gold-plating", "cobol-characterisation", "easy-to-change", "safe-to-fail-experiment"],
         "styleguide": ["java-migration-style"],
         "agent_profile": ["cobol-colette", "java-jules"]},
       "environment": {"facts": [
         {"facet": "medium", "values": ["human-facing-text", "source-code"]},
         {"facet": "language", "values": ["cobol", "java"]}]}}
      """
    When I GET "/activations/book/context?env=activity:drafting&env=medium:human-facing-text&include=not_listed"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 9 items
    And the context lists "directive:DIRECTIVE_047" as "listed / project"
    And the context lists "tactic:easy-to-change" as "listed / project"
    And the field at "/notListed/inForceElsewhere" is 0
    And the field at "/notListed/items" holds exactly the ids:
      """
      agent_profile:cobol-colette
      agent_profile:java-jules
      styleguide:java-migration-style
      """
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      DIRECTIVE_034
      cobol-characterisation
      """
