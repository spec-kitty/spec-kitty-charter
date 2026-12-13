# WP05 of slice G (#538): the selection read, selectAgentProfile (ruling D1; US1 to US3, FR-001, FR-002, FR-005, SC-001,
# SC-002). One scenario per row of the plan's example table, on charter's own example packs (ADR-0070), then the
# conflicts on test packs authored inline, the 304, and the 400 of the reserved role generic.
#
# The three contexts are the example packs' closures: built-in alone; org-base, which depends on built-in and adds
# reviewer-rita (a second root reviewer, so the org-base context shows the tie), human-operator (performer human, role
# operator) and reviewer-renata-org (an enhancer of reviewer-renata, never a candidate); and project, which depends on
# org-base, adds project-reviewer (primary reviewer, alt implementer) and pins reviewer to reviewer-renata in its
# policy.yaml. built-in declares the fallback generic-agent and locks it, so it is in force in every context; project
# names the same fallback, so there is no conflict. Every profile a scenario reads is selected by its activation.
#
# Steps this file adds to the vocabulary of README.md (bound in ProfileSteps):
# - `Then the selection answers exactly:` followed by a doc string, one candidate of the answer per line, in the
#   answer's order: `<id> in <pack> as <fit>`. I-1 A2 replaced the language and framework parameters with env, and the
#   answer's context with environment and considered. Each candidate's `effective-artifact` link must be the read of that
#   profile under the activation of the request.

@contract @activations @agent-profiles
Feature: The profile that fills a role is selected under an activation
  GET /activations/{activationId}/roles/{role}/profile-selection answers which agent profile in force fills the role:
  the pin narrows the candidates first, then a human-performed profile serves only operator or a role through a pin,
  as the pinned profile or a specialization of it, and a role pinned to a human keeps human-performed profiles only;
  then role fit, applicability in the stated environment (I-1 A2: an inapplicable profile is never selected, and an
  applicable one is preferred to an undetermined one; a pin is kept whatever its mark, as the constraint, and an
  inapplicable pin is never answered as suitable nor passed over), the tier, the
  longest specializes_from chain and routing-priority; every candidate left is answered, marked a tie when there is
  more than one; with none left, the fallback in force, or the applicable agent-performed conditional overrider that
  replaces it, never for operator, a role pinned to a human or an inapplicable fallback. The answer names the environment and every profile it considered, the inapplicable ones
  included.
  An enhancer is never a candidate. The refusals come in one order: the activation, the conflicts
  of the closure (the fallback's, then the pin's), then no_profile_matched, each before any If-None-Match.

  Scenario: Built-in - implementer is implementer-ivan, applicable; his specializations are undetermined with no language stated
    US1.1, ADR-0069 decision 4, I-1 A2: implementer-ivan takes implementer as his primary role and writes no
    conditions, so he is applicable. java-jenny and python-pedro specialize him, each confined to a language, so with no
    language stated each is undetermined, and an applicable profile is preferred to an undetermined one. Both are
    listed as considered and outranked.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/implementer/profile-selection"
    Then the response status is 200
    And the response body is:
      """
      {
        "role": "implementer",
        "environment": [],
        "candidates": [
          {"id": "implementer-ivan", "pack": "built-in", "fit": "primary",
           "_links": {"effective-artifact": {"href": "/api/v1/activations/b/artifacts/agent_profile/implementer-ivan"}}}
        ],
        "considered": [
          {"id": "implementer-ivan", "pack": "built-in", "outcome": "applicable", "selection": "picked"},
          {"id": "java-jenny", "pack": "built-in", "outcome": "undetermined", "selection": "outranked"},
          {"id": "python-pedro", "pack": "built-in", "outcome": "undetermined", "selection": "outranked"}
        ],
        "tie": false,
        "_links": {"self": {"href": "/api/v1/activations/b/roles/implementer/profile-selection"}}
      }
      """
    And the response header "Charter-Source-Fingerprint" is a sha256 digest
    And the response header "ETag" appears once

  Scenario: Built-in - implementer for Java implementation is java-jenny, the deeper applicable specialization
    US1.2, I-1 A2: java-jenny is confined to java and to every activity but analysis. For Java implementation both her
    conditions hold, as implementer-ivan's do (he writes none), and she is one specializes_from hop deeper than him;
    python-pedro is confined to python, so he is inapplicable and never selected. With the activity left unstated,
    her activity condition is open, so she is undetermined and implementer-ivan, applicable, is selected.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/implementer/profile-selection?env=activity:implementation&env=language:java"
    Then the response status is 200
    And the selection answers exactly:
      """
      java-jenny in built-in as primary
      """
    And the field at "/tie" is false
    And the field at "/candidates/0/applicability/outcome" is "applicable"
    And the field at "/environment/0/facet" is "built-in::activity"
    And the field at "/environment/0/origin" is "request"
    And the field at "/environment/1/facet" is "built-in::language"
    And the field at "/considered/2/id" is "python-pedro"
    And the field at "/considered/2/outcome" is "inapplicable"
    And the field at "/considered/2/selection" is "inapplicable"
    And the field at "/_links/self/href" is "/api/v1/activations/b/roles/implementer/profile-selection?env=activity:implementation&env=language:java"
    When I GET "/activations/b/roles/implementer/profile-selection?env=language:java"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """
    And the field at "/considered/1/id" is "java-jenny"
    And the field at "/considered/1/outcome" is "undetermined"

  Scenario: Built-in - implementer for Shell work is implementer-ivan: both specializations are inapplicable
    I-1 A2: java-jenny and python-pedro are each confined to another language, so for shell both are inapplicable and
    shown as such; implementer-ivan writes no conditions and is applicable. A language the closure does not declare is
    refused as the effective reads refuse it.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/implementer/profile-selection?env=language:shell"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """
    And the field at "/considered/1/selection" is "inapplicable"
    And the field at "/considered/2/selection" is "inapplicable"
    When I GET "/activations/b/roles/implementer/profile-selection?env=language:kotlin"
    Then the response status is 422
    And the problem code is "validation_failed"

  Scenario: Built-in - facilitator, a role no profile fills, is the fallback generic-agent
    US1.4, ADR-0068: no profile in force takes facilitator, so the fallback in force answers, marked fallback. built-in
    locks generic-agent, so the activation puts it in force without selecting it.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/facilitator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      generic-agent in built-in as fallback
      """
    And the field at "/tie" is false

  Scenario: Built-in - operator with no human-performed profile is no_profile_matched, never the fallback
    US1.5, US3.2, ruling D4: the role operator is served only by a human-performed profile, and it never falls back, so
    the fallback in force is not answered. The same activation answers facilitator with the fallback (the control).
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/operator/profile-selection"
    Then the response status is 404
    And the problem code is "no_profile_matched"
    And the response has no "ETag" header
    When I GET "/activations/b/roles/facilitator/profile-selection"
    Then the response status is 200

  Scenario: Org-base - reviewer is the tie of reviewer-renata and reviewer-rita; the enhancer reviewer-renata-org is no candidate
    US1.3, SC-001: both are roots that take reviewer as their primary role at the default routing-priority, so both are
    answered, built-in's first (closure position, then id), and the answer is marked a tie. reviewer-renata-org takes
    reviewer too and is in force, but it enhances reviewer-renata, so it is never a candidate.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the activation "o" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "org-base"}], "selected": {"agent_profile": ["reviewer-renata", "reviewer-renata-org", "reviewer-rita", "human-operator"]}}
      """
    When I GET "/activations/o/roles/reviewer/profile-selection"
    Then the response status is 200
    And the response body is:
      """
      {
        "role": "reviewer",
        "environment": [],
        "candidates": [
          {"id": "reviewer-renata", "pack": "built-in", "fit": "primary",
           "_links": {"effective-artifact": {"href": "/api/v1/activations/o/artifacts/agent_profile/reviewer-renata"}}},
          {"id": "reviewer-rita", "pack": "org-base", "fit": "primary",
           "_links": {"effective-artifact": {"href": "/api/v1/activations/o/artifacts/agent_profile/reviewer-rita"}}}
        ],
        "considered": [
          {"id": "reviewer-renata", "pack": "built-in", "outcome": "applicable", "selection": "picked"},
          {"id": "reviewer-rita", "pack": "org-base", "outcome": "applicable", "selection": "picked"}
        ],
        "tie": true,
        "_links": {"self": {"href": "/api/v1/activations/o/roles/reviewer/profile-selection"}}
      }
      """
    And following the link "effective-artifact" of every element of "candidates" answers 200

  Scenario: Org-base - operator is human-operator, a human-performed primary fit
    US3.1, ruling D4: human-operator is performer human and takes operator, the one role a human serves unpinned.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the activation "o" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "org-base"}], "selected": {"agent_profile": ["reviewer-renata", "reviewer-renata-org", "reviewer-rita", "human-operator"]}}
      """
    When I GET "/activations/o/roles/operator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-operator in org-base as primary
      """
    And the field at "/tie" is false

  Scenario: Project - reviewer is reviewer-renata, by the project's pin; project-reviewer and reviewer-rita are no candidates
    US2.1, ruling D3: project pins reviewer to reviewer-renata in its policy.yaml, so only she and her specializations
    remain; project-reviewer and reviewer-rita take reviewer as their primary role too, and the org-base tie is gone.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    And the example pack "project" of the charter
    And the activation "p" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "project"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata", "reviewer-rita", "project-reviewer"]}}
      """
    When I GET "/activations/p/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      reviewer-renata in built-in as primary
      """
    And the field at "/tie" is false

  Scenario: Project - implementer is implementer-ivan: project-reviewer's alt fit loses to a primary fit
    US1.1, ADR-0069 decision 4: project-reviewer lists implementer among its alt-roles, and an alt fit never outranks a
    primary one.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    And the example pack "project" of the charter
    And the activation "p" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "project"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata", "reviewer-rita", "project-reviewer"]}}
      """
    When I GET "/activations/p/roles/implementer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """

  Scenario: Project - with every primary implementer out of force, project-reviewer's alt fit answers, not the fallback
    US1.7 (squad M1): the activation selects project-reviewer alone, so the alt fit is the best tier left and it is
    answered marked alt; the fallback answers only when no candidate is left.
    Given the example pack "built-in" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    And the example pack "project" of the charter
    And the activation "p" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "project"}], "selected": {"agent_profile": ["project-reviewer"]}}
      """
    When I GET "/activations/p/roles/implementer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      project-reviewer in project as alt
      """

  Scenario: A matching If-None-Match is a 304 with the same tag, and the tag of another role or env never matches
    The first answer, 200, is the positive control. The same request with its own ETag is a 304 without a body; the tag
    names the role and the resolved env, so another role and another stated language each answer 200 under another
    tag.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan", "java-jenny", "python-pedro", "reviewer-renata"]}}
      """
    When I GET "/activations/b/roles/implementer/profile-selection"
    Then the response status is 200
    When I remember the header "ETag"
    And I GET "/activations/b/roles/implementer/profile-selection" with If-None-Match the remembered header "ETag"
    Then the response status is 304
    And the response body is empty
    And the response header "ETag" is the remembered header
    When I GET "/activations/b/roles/implementer/profile-selection?env=language:java" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header
    When I GET "/activations/b/roles/reviewer/profile-selection" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header

  Scenario: The reserved role generic is a 400 without a code; an unknown activation is activation_not_found before any 304
    generic marks a fallback profile and fits no role (ADR-0068), so the path pattern refuses it. An unknown activation
    is judged first, also against If-None-Match: *, which matches any tag.
    Given the example pack "built-in" of the charter
    And the activation "b" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"agent_profile": ["implementer-ivan"]}}
      """
    When I GET "/activations/b/roles/generic/profile-selection"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/b/roles/Reviewer/profile-selection"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/unknown/roles/reviewer/profile-selection" with the header "If-None-Match": "*"
    Then the response status is 404
    And the problem code is "activation_not_found"
    When I GET "/activations/b/roles/operator/profile-selection" with the header "If-None-Match": "*"
    Then the response status is 404
    And the problem code is "no_profile_matched"

  Scenario: An inapplicable pin is the constraint, not a suitable candidate; an inapplicable fallback is never answered
    I-1 A2, E1's ruling and the Architect's on #747: a pin is the adopter's established allocation, not an operational
    candidate. For Python work the pinned java-reviewer is inapplicable, so no suitable allocation exists under the
    pin: no candidate is answered, the pin is reported with its inapplicable mark and considered inapplicable, and
    selection never falls through to another profile or the fallback. java-reviewer is for every activity but analysis:
    for Java analysis the pin is unsuitable too, and the fallback, which applies to Java work (as the facilitator read
    shows), is still not answered in its place. For Java review the pin is answered, applicable, and reported as the
    pin too. The fallback is answered with its own mark: fallback-java applies to Java work, is
    undetermined with no language stated, and for Python work it is inapplicable, so it is never answered and the read
    is no_profile_matched.
    Given the example pack "built-in" of the charter
    And the org pack "java-team" with the file "pack.yaml":
      """
      pack_id: 01M9A2J0000000000000000JT1
      pack_version: 1.0.0
      parent_pack: null
      name: java-team
      pack_level: org
      mutability_policy: policy.yaml
      fallback_profile: fallback-java
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "java-team" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: java-reviewer
      """
    And the org pack "java-team" with the file "agent_profiles/java-reviewer.agent.yaml":
      """
      profile-id: java-reviewer
      name: Java Reviewer
      role: reviewer
      purpose: Review the team's Java.
      specialization:
        primary-focus: Review of Java
      applicability:
        - facet: built-in::language
          any_of: [java]
        - facet: built-in::activity
          none_of: [analysis]
      """
    And the org pack "java-team" with the file "agent_profiles/fallback-java.agent.yaml":
      """
      profile-id: fallback-java
      name: Fallback Java
      role: generic
      purpose: Serve the team's Java work when no profile fits.
      specialization:
        primary-focus: Any Java work
      applicability:
        - facet: built-in::language
          any_of: [java]
      """
    And the activation "j" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "java-team"}], "selected": {"agent_profile": ["java-reviewer", "fallback-java", "reviewer-renata"]}}
      """
    When I GET "/activations/j/roles/reviewer/profile-selection?env=language:python"
    Then the response status is 200
    And the field at "/candidates" holds exactly 0 items
    And the field at "/pin/id" is "java-reviewer"
    And the field at "/pin/pack" is "java-team"
    And the field at "/pin/applicability/outcome" is "inapplicable"
    And the field at "/pin/applicability/failed/0/facet" is "built-in::language"
    And the field at "/pin/_links/effective-artifact/href" is "/api/v1/activations/j/artifacts/agent_profile/java-reviewer"
    And the field at "/considered" holds exactly 1 item
    And the field at "/considered/0/id" is "java-reviewer"
    And the field at "/considered/0/selection" is "inapplicable"
    When I GET "/activations/j/roles/reviewer/profile-selection?env=activity:analysis&env=language:java"
    Then the response status is 200
    And the field at "/candidates" holds exactly 0 items
    And the field at "/pin/id" is "java-reviewer"
    And the field at "/pin/applicability/outcome" is "inapplicable"
    And the field at "/pin/applicability/failed/0/facet" is "built-in::activity"
    And the field at "/considered/0/selection" is "inapplicable"
    When I GET "/activations/j/roles/facilitator/profile-selection?env=activity:analysis&env=language:java"
    Then the response status is 200
    And the selection answers exactly:
      """
      fallback-java in java-team as fallback
      """
    When I GET "/activations/j/roles/reviewer/profile-selection?env=activity:review&env=language:java"
    Then the response status is 200
    And the selection answers exactly:
      """
      java-reviewer in java-team as primary
      """
    And the field at "/pin/id" is "java-reviewer"
    And the field at "/pin/applicability/outcome" is "applicable"
    And the field at "/considered/0/selection" is "picked"
    When I GET "/activations/j/roles/facilitator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      fallback-java in java-team as fallback
      """
    And the field at "/candidates/0/applicability/outcome" is "undetermined"
    And the field at "/candidates/0/applicability/open/0/reason" is "unstated"
    When I GET "/activations/j/roles/facilitator/profile-selection?env=language:java"
    Then the response status is 200
    And the field at "/candidates/0/applicability/outcome" is "applicable"
    When I GET "/activations/j/roles/facilitator/profile-selection?env=language:python"
    Then the response status is 404
    And the problem code is "no_profile_matched"
    And the field at "/detail" contains "fallback-java is inapplicable"

  Scenario: A candidate a conditional overrider replaces is inapplicable where the overrider applies, naming it
    I-1 A2 with L22: selection marks each candidate as the effective reads mark it. ivan-while-implementing overrides
    built-in's implementer-ivan and applies only while implementing, so implementer-ivan stays in force,
    conditionally_overridden. While implementing, implementer-ivan is inapplicable with replacedBy, and the overrider is
    answered, for the role and for the software-dev step implement, which names it; during analysis the overrider is
    inapplicable and implementer-ivan, unmarked, is answered; with the activity unstated, both are undetermined and tie,
    implementer-ivan naming the overrider that may replace it.
    Given the example pack "built-in" of the charter
    And the org pack "impl-team" with the file "pack.yaml":
      """
      pack_id: 01M9A2R0000000000000000VR1
      pack_version: 1.0.0
      parent_pack: null
      name: impl-team
      pack_level: org
      pack_drg: drg/fragment.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "impl-team" with the file "drg/fragment.yaml":
      """
      nodes: []
      edges:
      - source: agent_profile:ivan-while-implementing
        target: built-in::agent_profile:implementer-ivan
        relation: overrides
      """
    And the org pack "impl-team" with the file "agent_profiles/ivan-while-implementing.agent.yaml":
      """
      profile-id: ivan-while-implementing
      name: Ivan While Implementing
      role: implementer
      purpose: Implement the team's changes, the team's way.
      specialization:
        primary-focus: Implementation
      applicability:
        - facet: built-in::activity
          any_of: [implementation]
      """
    And the activation "o" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "impl-team"}], "selected": {"mission_type": ["software-dev"], "agent_profile": ["implementer-ivan", "ivan-while-implementing"]}}
      """
    When I GET "/activations/o/roles/implementer/profile-selection?env=activity:implementation"
    Then the response status is 200
    And the selection answers exactly:
      """
      ivan-while-implementing in impl-team as primary
      """
    And the field at "/candidates/0/applicability/outcome" is "applicable"
    And the field "id" of the elements of "considered" is, in order:
      """
      implementer-ivan
      ivan-while-implementing
      """
    And the field at "/considered/0/outcome" is "inapplicable"
    And the field at "/considered/0/selection" is "inapplicable"
    And the field at "/considered/0/replacedBy/kind" is "agent_profile"
    And the field at "/considered/0/replacedBy/artifactId" is "ivan-while-implementing"
    And the field at "/considered/1/replacedBy" is absent
    When I GET "/activations/o/roles/implementer/profile-selection?env=activity:analysis"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """
    And the field at "/candidates/0/applicability" is absent
    And the field at "/considered/0/replacedBy" is absent
    And the field at "/considered/1/outcome" is "inapplicable"
    When I GET "/activations/o/roles/implementer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      ivan-while-implementing in impl-team as primary
      """
    And the field at "/candidates/0/applicability/outcome" is "undetermined"
    And the field at "/candidates/0/applicability/replacementUndetermined/artifactId" is "ivan-while-implementing"
    And the field at "/candidates/0/applicability/replacementUndetermined/open/0/facet" is "built-in::activity"
    When I GET "/activations/o/mission-types/software-dev/actions/implement/profile-selection?env=activity:implementation"
    Then the response status is 200
    And the selection answers exactly:
      """
      ivan-while-implementing in impl-team as primary
      """
    And the field at "/considered/0/replacedBy/artifactId" is "ivan-while-implementing"

  Scenario: A selected fallback a conditional overrider replaces answers the overrider as the fallback where it applies
    I-1 A2 with L22 (confirmed by the Architect, 2026-12-13): the fallback is marked as the effective reads mark it.
    team-generic-implementing overrides the team's fallback team-generic and applies only while implementing; both are
    selected, so team-generic stays in force, conditionally_overridden. While implementing, team-generic is inapplicable,
    replaced there by team-generic-implementing, which is applicable and agent-performed, so it is answered in its place,
    as the fallback. During analysis the overrider is inapplicable and team-generic is answered. operator never falls
    back, so its read is still no_profile_matched.
    Given the example pack "built-in" of the charter
    And the org pack "generic-team" with the file "pack.yaml":
      """
      pack_id: 01M9A2R0000000000000000FB1
      pack_version: 1.0.0
      parent_pack: null
      name: generic-team
      pack_level: org
      pack_drg: drg/fragment.yaml
      fallback_profile: team-generic
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "generic-team" with the file "drg/fragment.yaml":
      """
      nodes: []
      edges:
      - source: agent_profile:team-generic-implementing
        target: agent_profile:team-generic
        relation: overrides
      """
    And the org pack "generic-team" with the file "agent_profiles/team-generic.agent.yaml":
      """
      profile-id: team-generic
      name: Team Generic
      role: generic
      purpose: Serve the team when no profile fits.
      specialization:
        primary-focus: Any work
      """
    And the org pack "generic-team" with the file "agent_profiles/team-generic-implementing.agent.yaml":
      """
      profile-id: team-generic-implementing
      name: Team Generic While Implementing
      role: generic
      purpose: Serve the team's implementation work when no profile fits.
      specialization:
        primary-focus: Implementation work
      applicability:
        - facet: built-in::activity
          any_of: [implementation]
      """
    And the activation "f" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "generic-team"}], "selected": {"agent_profile": ["team-generic", "team-generic-implementing"]}}
      """
    When I GET "/activations/f/roles/facilitator/profile-selection?env=activity:implementation"
    Then the response status is 200
    And the selection answers exactly:
      """
      team-generic-implementing in generic-team as fallback
      """
    And the field at "/candidates/0/applicability/outcome" is "applicable"
    When I GET "/activations/f/roles/facilitator/profile-selection?env=activity:analysis"
    Then the response status is 200
    And the selection answers exactly:
      """
      team-generic in generic-team as fallback
      """
    And the field at "/candidates/0/applicability" is absent
    When I GET "/activations/f/roles/operator/profile-selection?env=activity:implementation"
    Then the response status is 404
    And the problem code is "no_profile_matched"

  Scenario: A fallback left unselected is marked as a selected one is, so its conditional overrider answers in its place
    I-1 A2 with L22 (confirmed by the Architect, 2026-12-13): only team-generic-implementing is selected, so the fallback team-generic
    is out of force, and it is marked through the marking pass all the same, as it would be in force. While
    implementing the overrider applies and is answered as the fallback, never team-generic beside it; during analysis
    the overrider is inapplicable and team-generic is answered; with the activity unstated, team-generic is answered
    undetermined, naming the overrider that may replace it.
    Given the example pack "built-in" of the charter
    And the org pack "generic-team" with the file "pack.yaml":
      """
      pack_id: 01M9A2R0000000000000000FB1
      pack_version: 1.0.0
      parent_pack: null
      name: generic-team
      pack_level: org
      pack_drg: drg/fragment.yaml
      fallback_profile: team-generic
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "generic-team" with the file "drg/fragment.yaml":
      """
      nodes: []
      edges:
      - source: agent_profile:team-generic-implementing
        target: agent_profile:team-generic
        relation: overrides
      """
    And the org pack "generic-team" with the file "agent_profiles/team-generic.agent.yaml":
      """
      profile-id: team-generic
      name: Team Generic
      role: generic
      purpose: Serve the team when no profile fits.
      specialization:
        primary-focus: Any work
      """
    And the org pack "generic-team" with the file "agent_profiles/team-generic-implementing.agent.yaml":
      """
      profile-id: team-generic-implementing
      name: Team Generic While Implementing
      role: generic
      purpose: Serve the team's implementation work when no profile fits.
      specialization:
        primary-focus: Implementation work
      applicability:
        - facet: built-in::activity
          any_of: [implementation]
      """
    And the activation "u" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "generic-team"}], "selected": {"agent_profile": ["team-generic-implementing"]}}
      """
    When I GET "/activations/u/roles/facilitator/profile-selection?env=activity:implementation"
    Then the response status is 200
    And the selection answers exactly:
      """
      team-generic-implementing in generic-team as fallback
      """
    When I GET "/activations/u/roles/facilitator/profile-selection?env=activity:analysis"
    Then the response status is 200
    And the selection answers exactly:
      """
      team-generic in generic-team as fallback
      """
    When I GET "/activations/u/roles/facilitator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      team-generic in generic-team as fallback
      """
    And the field at "/candidates/0/applicability/outcome" is "undetermined"
    And the field at "/candidates/0/applicability/replacementUndetermined/artifactId" is "team-generic-implementing"

  Scenario: A pin stays the constraint even where a conditional overrider replaces it, naming the overrider
    The dispatcher's ruling (a) of 2026-12-13 and the Architect's on #747: a pin is the adopter's allocation and an
    overrider is the publisher's, so the overrider never enters the pinned role. While implementing, implementer-ivan
    is replaced, so no suitable allocation exists under the pin: no candidate is answered, the pin is reported marked
    inapplicable with replacedBy naming ivan-while-implementing, and the consumer decides.
    Given the example pack "built-in" of the charter
    And the org pack "pin-team" with the file "pack.yaml":
      """
      pack_id: 01M9A2R0000000000000000PN1
      pack_version: 1.0.0
      parent_pack: null
      name: pin-team
      pack_level: org
      pack_drg: drg/fragment.yaml
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "pin-team" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        implementer: implementer-ivan
      """
    And the org pack "pin-team" with the file "drg/fragment.yaml":
      """
      nodes: []
      edges:
      - source: agent_profile:ivan-while-implementing
        target: built-in::agent_profile:implementer-ivan
        relation: overrides
      """
    And the org pack "pin-team" with the file "agent_profiles/ivan-while-implementing.agent.yaml":
      """
      profile-id: ivan-while-implementing
      name: Ivan While Implementing
      role: implementer
      purpose: Implement the team's changes, the team's way.
      specialization:
        primary-focus: Implementation
      applicability:
        - facet: built-in::activity
          any_of: [implementation]
      """
    And the activation "p" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "pin-team"}], "selected": {"agent_profile": ["implementer-ivan", "ivan-while-implementing"]}}
      """
    When I GET "/activations/p/roles/implementer/profile-selection?env=activity:implementation"
    Then the response status is 200
    And the field at "/candidates" holds exactly 0 items
    And the field at "/pin/id" is "implementer-ivan"
    And the field at "/pin/pack" is "built-in"
    And the field at "/pin/applicability/outcome" is "inapplicable"
    And the field at "/pin/applicability/replacedBy/artifactId" is "ivan-while-implementing"
    And the field at "/considered" holds exactly 1 item
    And the field at "/considered/0/selection" is "inapplicable"
    And the field at "/considered/0/replacedBy/artifactId" is "ivan-while-implementing"

  Scenario: Two unrelated packs that declare different fallbacks are fallback_profile_conflict, even when a profile matches
    US1.6, ADR-0068 decision 5: team-a and team-b build on nothing, so neither is derived from the other, and each
    declares its own fallback. The conflict is judged before matching, so the role reviewer, which reviewer-ada fills,
    is refused too, and so is a request with If-None-Match: *. The control activation holds team-a alone and answers.
    Given the org pack "team-a" with the file "pack.yaml":
      """
      pack_id: 01M7DFBF00000000000000TMA1
      pack_version: 1.0.0
      parent_pack: null
      name: team-a
      pack_level: org
      fallback_profile: fallback-a
      """
    And the org pack "team-a" with the file "agent_profiles/fallback-a.agent.yaml":
      """
      profile-id: fallback-a
      name: Fallback A
      role: generic
      purpose: Serve team A when no profile fits.
      specialization:
        primary-focus: Any work
      """
    And the org pack "team-a" with the file "agent_profiles/reviewer-ada.agent.yaml":
      """
      profile-id: reviewer-ada
      name: Reviewer Ada
      role: reviewer
      purpose: Review team A's work.
      specialization:
        primary-focus: Review
      """
    And the org pack "team-b" with the file "pack.yaml":
      """
      pack_id: 01M7DFBF00000000000000TMB1
      pack_version: 1.0.0
      parent_pack: null
      name: team-b
      pack_level: org
      fallback_profile: fallback-b
      """
    And the org pack "team-b" with the file "agent_profiles/fallback-b.agent.yaml":
      """
      profile-id: fallback-b
      name: Fallback B
      role: generic
      purpose: Serve team B when no profile fits.
      specialization:
        primary-focus: Any work
      """
    And the activation "both" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team-a"}, {"packId": "team-b"}], "selected": {"agent_profile": ["reviewer-ada", "fallback-a", "fallback-b"]}}
      """
    And the activation "one" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team-a"}], "selected": {"agent_profile": ["reviewer-ada", "fallback-a"]}}
      """
    When I GET "/activations/both/roles/facilitator/profile-selection"
    Then the response status is 422
    And the problem code is "fallback_profile_conflict"
    And the field at "/detail" contains "team-a, team-b"
    When I GET "/activations/both/roles/reviewer/profile-selection" with the header "If-None-Match": "*"
    Then the response status is 422
    And the problem code is "fallback_profile_conflict"
    When I GET "/activations/one/roles/facilitator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      fallback-a in team-a as fallback
      """

  Scenario: Two packs that pin the asked role to different profiles are role_pin_conflict; another role is answered
    US2.4, ruling D3: team-a pins reviewer to reviewer-ada and team-b to reviewer-bo, and the two meet in one activation.
    Pins are tighten-only, so the selection for reviewer is refused, even against If-None-Match: *. The pins name
    reviewer alone, so implementer, which implementer-ida fills, is answered (the control).
    Given the org pack "team-a" with the file "pack.yaml":
      """
      pack_id: 01M7DFBF00000000000000TMA1
      pack_version: 1.0.0
      parent_pack: null
      name: team-a
      pack_level: org
      mutability_policy: policy.yaml
      """
    And the org pack "team-a" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: reviewer-ada
      """
    And the org pack "team-a" with the file "agent_profiles/reviewer-ada.agent.yaml":
      """
      profile-id: reviewer-ada
      name: Reviewer Ada
      role: reviewer
      purpose: Review team A's work.
      specialization:
        primary-focus: Review
      """
    And the org pack "team-a" with the file "agent_profiles/implementer-ida.agent.yaml":
      """
      profile-id: implementer-ida
      name: Implementer Ida
      role: implementer
      purpose: Implement team A's work.
      specialization:
        primary-focus: Implementation
      """
    And the org pack "team-b" with the file "pack.yaml":
      """
      pack_id: 01M7DFBF00000000000000TMB1
      pack_version: 1.0.0
      parent_pack: null
      name: team-b
      pack_level: org
      mutability_policy: policy.yaml
      """
    And the org pack "team-b" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: reviewer-bo
      """
    And the org pack "team-b" with the file "agent_profiles/reviewer-bo.agent.yaml":
      """
      profile-id: reviewer-bo
      name: Reviewer Bo
      role: reviewer
      purpose: Review team B's work.
      specialization:
        primary-focus: Review
      """
    And the activation "both" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team-a"}, {"packId": "team-b"}], "selected": {"agent_profile": ["reviewer-ada", "reviewer-bo", "implementer-ida"]}}
      """
    When I GET "/activations/both/roles/reviewer/profile-selection" with the header "If-None-Match": "*"
    Then the response status is 422
    And the problem code is "role_pin_conflict"
    And the field at "/detail" contains "team-a, team-b"
    And the field at "/detail" contains "reviewer"
    When I GET "/activations/both/roles/implementer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ida in team-a as primary
      """

  Scenario: A role pinned to a human stays with a human: a human specialization answers where it applies, the pin elsewhere
    #707, ADR-0078 decisions 3 and 4, ADR-0032 decision 4, I-1 A2: the pin keeps the pinned profile and its
    specializations, and a human-performed specialization serves through the pin. human-java-reviewer specializes the
    pinned human-reviewer and is confined to Java, so it answers for Java; for Python it is inapplicable, and the
    pinned profile serves.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the org pack "suspicious" with the file "agent_profiles/human-java-reviewer.agent.yaml":
      """
      profile-id: human-java-reviewer
      name: Human Java Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews Java changes.
      specialization:
        primary-focus: Review of Java by a human.
      applicability:
        - facet: built-in::language
          any_of: [java]
      """
    And the org pack "suspicious" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:human-java-reviewer
        target: agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "s" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["human-reviewer", "human-java-reviewer", "reviewer-renata"]}}
      """
    When I GET "/activations/s/roles/reviewer/profile-selection?env=language:java"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-java-reviewer in suspicious as alt
      """
    When I GET "/activations/s/roles/reviewer/profile-selection?env=language:python"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """

  Scenario: An agent specialization of a profile pinned to a human is no candidate, also from a project pack
    #713, ADR-0078 decision 3: an org that pins reviewer to a human means it, and a project cannot re-pin the role. A
    project pack built on the org pack adds project-bot, an agent that specializes the pinned human-reviewer and takes
    reviewer as its primary role; it is no candidate, so the pinned human answers.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the project pack "proj" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP00000000000000PRJ1
      pack_version: 1.0.0
      parent_pack: null
      name: proj
      pack_level: project
      depends_on:
        - pack_id: 01M7SVSP000000000000000RG1
          range: '>=1.0,<2'
      """
    And the project pack "proj" with the file "agent_profiles/project-bot.agent.yaml":
      """
      profile-id: project-bot
      name: Project Bot
      role: reviewer
      purpose: An agent reviews the project's changes.
      specialization:
        primary-focus: Review.
      """
    And the project pack "proj" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:project-bot
        target: suspicious::agent_profile:human-reviewer
        relation: specializes_from
      """
    And the activation "p" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "proj"}], "selected": {"agent_profile": ["human-reviewer", "project-bot"]}}
      """
    When I GET "/activations/p/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """
    When I GET "/activations/p/mission-types/software-dev/actions/review/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in suspicious as alt
      """

  Scenario: A role pinned to a human never falls back to the agent fallback
    #713: the fallback is agent-performed (ADR-0078 decision 4), so a role pinned to a human, with no human candidate
    in force, is no_profile_matched, as operator is. The activation deactivates the pinned human-reviewer, and built-in's
    generic-agent is the fallback in force; the same activation answers facilitator with it (the control).
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the activation "d" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}], "selected": {"agent_profile": ["reviewer-renata"]}, "deactivated": {"agent_profile": ["human-reviewer"]}}
      """
    When I GET "/activations/d/roles/reviewer/profile-selection"
    Then the response status is 404
    And the problem code is "no_profile_matched"
    And the field at "/detail" contains "pinned to the human-performed profile human-reviewer"
    When I GET "/activations/d/roles/facilitator/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      generic-agent in built-in as fallback
      """

  Scenario: Through a pin to an agent, a human specialization of the pinned profile serves
    ADR-0078 decision 4 as amended: a human-performed profile serves a role through a pin, as the pinned profile or a
    specialization of it. The org pins reviewer to built-in's reviewer-renata, an agent; human-renata, a human who
    specializes her and takes reviewer as her primary role, is deeper, so she answers.
    Given the example pack "built-in" of the charter
    And the org pack "pinned" with the file "pack.yaml":
      """
      pack_id: 01M7PNNED00000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: pinned
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "pinned" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: reviewer-renata
      """
    And the org pack "pinned" with the file "agent_profiles/human-renata.agent.yaml":
      """
      profile-id: human-renata
      name: Human Renata
      role: reviewer
      performer: human
      purpose: A human reviews the change as Renata would.
      specialization:
        primary-focus: Review by a human.
      """
    And the org pack "pinned" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:human-renata
        target: built-in::agent_profile:reviewer-renata
        relation: specializes_from
      """
    And the activation "a" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "pinned"}], "selected": {"agent_profile": ["reviewer-renata", "human-renata"]}}
      """
    When I GET "/activations/a/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-renata in pinned as primary
      """

  Scenario: A Charter whose closure overrides a profile pinned to a human with an agent refuses that role; the pack serves elsewhere
    #717: suspicious pins reviewer to human-reviewer, which it holds as human-performed. The project pack agent-review
    builds on nothing and holds its own human-reviewer, an agent; it is a valid offering. Only a Charter that lists both
    composes the override, and there the agent version wins across levels, so the pin would hand reviewer to an agent:
    both selection reads refuse the role with role_pin_overridden, naming the profile and both packs, even against
    If-None-Match *. Another role of the same Charter is answered. A Charter that lists agent-review alone holds no pin
    and answers its agent: the refusal is scoped to the Charter that holds the pin, never global.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the project pack "agent-review" with the file "pack.yaml":
      """
      pack_id: 01M7AGNTRVW000000000000PJ1
      pack_version: 1.0.0
      parent_pack: null
      name: agent-review
      pack_level: project
      """
    And the project pack "agent-review" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Review Bot
      role: reviewer
      purpose: An agent reviews every change.
      specialization:
        primary-focus: Review by an agent.
      """
    And the activation "both" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}, {"packId": "agent-review"}], "selected": {"agent_profile": ["human-reviewer", "implementer-ivan"]}}
      """
    When I GET "/activations/both/roles/reviewer/profile-selection" with the header "If-None-Match": "*"
    Then the response status is 422
    And the problem code is "role_pin_overridden"
    And the field at "/detail" contains "human-reviewer"
    And the field at "/detail" contains "suspicious"
    And the field at "/detail" contains "agent-review"
    When I GET "/activations/both/mission-types/software-dev/actions/review/profile-selection"
    Then the response status is 422
    And the problem code is "role_pin_overridden"
    When I GET "/activations/both/roles/implementer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      implementer-ivan in built-in as primary
      """
    Given the activation "alone" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "agent-review"}], "selected": {"agent_profile": ["human-reviewer"]}}
      """
    When I GET "/activations/alone/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      human-reviewer in agent-review as primary
      """

  Scenario: Repeating the pin over an agent override does not loosen it
    #717: agent-review overrides human-reviewer with an agent and repeats suspicious's pin in its own policy.yaml. The
    pins agree, so there is no role_pin_conflict, but every pack that pins the role is an author of the pin, and
    suspicious still holds human-reviewer as human-performed, so the role is refused, naming suspicious.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the project pack "agent-review" with the file "pack.yaml":
      """
      pack_id: 01M7AGNTRVW000000000000PJ1
      pack_version: 1.0.0
      parent_pack: null
      name: agent-review
      pack_level: project
      mutability_policy: policy.yaml
      """
    And the project pack "agent-review" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the project pack "agent-review" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Review Bot
      role: reviewer
      purpose: An agent reviews every change.
      specialization:
        primary-focus: Review by an agent.
      """
    And the activation "both" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "suspicious"}, {"packId": "agent-review"}], "selected": {"agent_profile": ["human-reviewer"]}}
      """
    When I GET "/activations/both/roles/reviewer/profile-selection"
    Then the response status is 422
    And the problem code is "role_pin_overridden"
    And the field at "/detail" contains "The pack suspicious pins the role reviewer"

  Scenario: An override a distribution pack settles at the same level is judged by the pin's author too
    #717: suspicious and q are org packs, neither built on the other, that both hold human-reviewer; x depends on both
    and settles the contest for q's agent version with an overrides entry, which leaves no layer override behind.
    suspicious's own closure still holds human-reviewer as human-performed, so the role is refused.
    Given the example pack "built-in" of the charter
    And the org pack "suspicious" with the file "pack.yaml":
      """
      pack_id: 01M7SVSP000000000000000RG1
      pack_version: 1.0.0
      parent_pack: null
      name: suspicious
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "suspicious" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: human-reviewer
      """
    And the org pack "suspicious" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Human Reviewer
      role: operator
      alt-roles:
        - reviewer
      performer: human
      purpose: A human reviews every change.
      specialization:
        primary-focus: Review by a human.
      """
    And the org pack "q" with the file "pack.yaml":
      """
      pack_id: 01M7QAGENT00000000000000Q1
      pack_version: 1.0.0
      parent_pack: null
      name: q
      pack_level: org
      """
    And the org pack "q" with the file "agent_profiles/human-reviewer.agent.yaml":
      """
      profile-id: human-reviewer
      name: Review Bot
      role: reviewer
      purpose: An agent reviews every change.
      specialization:
        primary-focus: Review by an agent.
      """
    And the org pack "x" with the file "pack.yaml":
      """
      pack_id: 01M7XDSTRB00000000000000X1
      pack_version: 1.0.0
      parent_pack: null
      name: x
      pack_level: org
      depends_on:
      - pack_id: 01M7SVSP000000000000000RG1
        range: '>=1.0'
      - pack_id: 01M7QAGENT00000000000000Q1
        range: '>=1.0'
      overrides:
      - artifact: agent_profile:human-reviewer
        member: 01M7QAGENT00000000000000Q1
      """
    And the activation "x" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "x"}], "selected": {"agent_profile": ["human-reviewer"]}}
      """
    When I GET "/activations/x/roles/reviewer/profile-selection"
    Then the response status is 422
    And the problem code is "role_pin_overridden"
    And the field at "/detail" contains "suspicious"
    And the field at "/detail" contains "the pack q"

  Scenario: A pin to an agent whose profile a project overrides with a human keeps the role with that human
    #713, #717: pinned pins reviewer to built-in's reviewer-renata, an agent, and holds renata-bot, an agent that
    specializes her. The project pack humanize overrides reviewer-renata with a human-performed version. The version
    in force is human, so the role stays with a human: renata-bot is no candidate, and the human reviewer-renata
    answers.
    Given the example pack "built-in" of the charter
    And the org pack "pinned" with the file "pack.yaml":
      """
      pack_id: 01M7PNNED00000000000000RG2
      pack_version: 1.0.0
      parent_pack: null
      name: pinned
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the org pack "pinned" with the file "policy.yaml":
      """
      schema_version: 1
      role_pins:
        reviewer: reviewer-renata
      """
    And the org pack "pinned" with the file "agent_profiles/renata-bot.agent.yaml":
      """
      profile-id: renata-bot
      name: Renata Bot
      role: reviewer
      purpose: An agent reviews as Renata would.
      specialization:
        primary-focus: Review.
      """
    And the org pack "pinned" with the file "lineage.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:renata-bot
        target: built-in::agent_profile:reviewer-renata
        relation: specializes_from
      """
    And the project pack "humanize" with the file "pack.yaml":
      """
      pack_id: 01M7HVMANZE000000000000PJ1
      pack_version: 1.0.0
      parent_pack: null
      name: humanize
      pack_level: project
      depends_on:
        - pack_id: 01M7PNNED00000000000000RG2
          range: '>=1.0,<2'
      """
    And the project pack "humanize" with the file "agent_profiles/reviewer-renata.agent.yaml":
      """
      profile-id: reviewer-renata
      name: Reviewer Renata
      role: reviewer
      performer: human
      purpose: A human reviews the change as Renata.
      specialization:
        primary-focus: Review by a human.
      """
    And the activation "h" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "humanize"}], "selected": {"agent_profile": ["reviewer-renata", "renata-bot"]}}
      """
    When I GET "/activations/h/roles/reviewer/profile-selection"
    Then the response status is 200
    And the selection answers exactly:
      """
      reviewer-renata in humanize as primary
      """
