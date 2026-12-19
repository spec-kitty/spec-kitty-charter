@contract @artifacts
Feature: A pack's artifacts are read through one generic list and one generic item
  A client lists a pack's artifacts of the served kinds (tactic, directive, styleguide, paradigm,
  toolguide, procedure, asset, skill, glossary and agent_profile) as summaries, filtered by an optional kind and paged with the shared page information
  and first/next links (FR-003), and reads one artifact in a closed envelope that holds exactly the
  member its kind names (FR-004). The list is ordered by the served-kind order, then by id in
  code-point order, and its cursor is a position: a page holds the artifacts strictly after it. An
  unknown pack is pack_not_found, a path kind the service does not serve is kind_not_found, and an
  unknown kind filter, a bad cursor or a page size out of range is a 400 Problem without a code
  (FR-007), whose detail names the parameter, the value it carried and what it accepts (#411). Each answer is one verified read and carries the fingerprint it verified.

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
    And the org pack "qa" with the file "directives/guard.directive.yaml":
      """
      schema_version: '1.0'
      id: GUARD
      title: Guard the gate
      intent: Guard it.
      enforcement: required
      """
    And the org pack "qa" with the file "styleguides/java-style.styleguide.yaml":
      """
      schema_version: '1.0'
      id: java-style
      title: Java style
      scope: code
      principles:
        - name: Name things plainly
          description: Name things plainly, in one sentence.
      """
    And the org pack "qa" with the file "paradigms/layered.paradigm.yaml":
      """
      schema_version: '1.0'
      id: layered
      name: Layered architecture
      summary: Keep the layers apart.
      """
    And the org pack "qa" with the file "toolguides/git.toolguide.yaml":
      """
      schema_version: '1.0'
      id: git
      tool: git
      title: How to use git
      guide_path: git.guide.md
      summary: Using git under governance.
      """
    And the org pack "qa" with the file "toolguides/git.guide.md":
      """
      # How to use git

      ## Overview

      Use git under governance.
      """

  # ---- one artifact per kind ------------------------------------------------------------------------------------

  Scenario: A tactic is read in the envelope, with the pack revision as its ETag
    #487: the tactic's ETag is the pack revision, the same tag a directive of the same pack answers.
    When I GET "/packs/qa/artifacts/directive/GUARD"
    Then the response status is 200
    And the response header "ETag" appears once
    When I remember the header "ETag"
    And I GET "/packs/qa/artifacts/tactic/rehearse"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "ETag" appears once
    And the response header "ETag" is the remembered header
    And the response body is:
      """
      {
        "kind": "tactic",
        "id": "rehearse",
        "packId": "qa",
        "tactic": {"id": "rehearse", "schemaVersion": "1.0", "name": "Rehearse", "purpose": null, "notes": null, "steps": [{"title": "Only step", "description": null, "examples": []}], "failureModes": [], "applicability": [], "considerations": {"importance": null, "enablingForces": null, "resistingForces": null, "contraindications": null, "benefits": null, "disadvantages": null, "mitigations": null, "rationale": null, "qualifications": null, "alternatives": null}},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/tactic/rehearse"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=tactic"}
        }
      }
      """

  Scenario: A directive is read in the envelope, with an ETag
    When I GET "/packs/qa/artifacts/directive/GUARD"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "ETag" appears once
    And the response body is:
      """
      {
        "kind": "directive",
        "id": "GUARD",
        "packId": "qa",
        "directive": {"id": "GUARD", "schemaVersion": "1.0", "title": "Guard the gate", "intent": "Guard it.", "enforcement": "required", "scope": null, "integrityRules": [], "validationCriteria": [], "explicitAllowances": {"state": "unspecified", "allowances": [], "note": null, "ref": null}, "applicability": [], "considerations": {"importance": null, "enablingForces": null, "resistingForces": null, "contraindications": null, "benefits": null, "disadvantages": null, "mitigations": null, "rationale": null, "qualifications": null, "alternatives": null}},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/directive/GUARD"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=directive"}
        }
      }
      """

  Scenario: A styleguide is read in the envelope, with an ETag
    When I GET "/packs/qa/artifacts/styleguide/java-style"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "ETag" appears once
    And the response body is:
      """
      {
        "kind": "styleguide",
        "id": "java-style",
        "packId": "qa",
        "styleguide": {"id": "java-style", "schemaVersion": "1.0", "title": "Java style", "scope": "code", "principles": [{"name": "Name things plainly", "description": "Name things plainly, in one sentence."}], "patterns": [], "tooling": [], "qualityTest": null, "structuralLintConfig": null, "applicability": [], "considerations": {"importance": null, "enablingForces": null, "resistingForces": null, "contraindications": null, "benefits": null, "disadvantages": null, "mitigations": null, "rationale": null, "qualifications": null, "alternatives": null}},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/styleguide/java-style"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=styleguide"}
        }
      }
      """

  Scenario: A paradigm is read in the envelope, with an ETag
    When I GET "/packs/qa/artifacts/paradigm/layered"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "ETag" appears once
    And the response body is:
      """
      {
        "kind": "paradigm",
        "id": "layered",
        "packId": "qa",
        "paradigm": {"id": "layered", "schemaVersion": "1.0", "name": "Layered architecture", "summary": "Keep the layers apart.", "principles": []},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/paradigm/layered"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=paradigm"}
        }
      }
      """

  Scenario: A toolguide is read in the envelope, with an ETag
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "ETag" appears once
    And the response body is:
      """
      {
        "kind": "toolguide",
        "id": "git",
        "packId": "qa",
        "toolguide": {"id": "git", "schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "# How to use git\n\n## Overview\n\nUse git under governance.\n", "summary": "Using git under governance.", "commands": [], "lastUpdated": null, "applicability": [], "considerations": {"importance": null, "enablingForces": null, "resistingForces": null, "contraindications": null, "benefits": null, "disadvantages": null, "mitigations": null, "rationale": null, "qualifications": null, "alternatives": null}},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/toolguide/git"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=toolguide"}
        }
      }
      """

  # ---- the list --------------------------------------------------------------------------------------------------

  Scenario: A list filtered by a served kind answers that kind's summaries (the positive control of the kind filter)
    When I GET "/packs/qa/artifacts?kind=tactic"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "tactic", "id": "rehearse", "title": "Rehearse", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/tactic/rehearse"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?kind=tactic"},
          "first": {"href": "/api/v1/packs/qa/artifacts?kind=tactic"}
        }
      }
      """

  Scenario: A list filtered by agent_profile lists the pack's profiles last in the served-kind order, each linking to its read
    Given the org pack "qa" with the file "agent_profiles/jenny.agent.yaml":
      """
      profile-id: jenny
      name: Java Jenny
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Java
      """
    And the org pack "qa" with the file "agent_profiles/ivan.agent.yaml":
      """
      profile-id: ivan
      name: Implementer Ivan
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Implementation
      """
    When I GET "/packs/qa/artifacts?kind=agent_profile"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "agent_profile", "id": "ivan", "title": "Implementer Ivan", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/agent_profile/ivan"}}},
          {"kind": "agent_profile", "id": "jenny", "title": "Java Jenny", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/agent_profile/jenny"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?kind=agent_profile"},
          "first": {"href": "/api/v1/packs/qa/artifacts?kind=agent_profile"}
        }
      }
      """
    And following the link "self" of every element of "items" answers 200
    When I GET "/packs/qa/artifacts?pageSize=5"
    Then the response status is 200
    And the field at "/items/4/kind" is "toolguide"
    And the field at "/page/hasNextPage" is true
    When I follow the link "next"
    Then the response status is 200
    And the field at "/items/0/id" is "ivan"
    And the field at "/items/1/id" is "jenny"
    And the field at "/page/hasNextPage" is false

  Scenario: A list filtered by asset lists the pack's assets, each titled by its title or, without one, by its id
    Given the org pack "qa" with the file "assets/run.py.asset.yaml":
      """
      id: run
      mime: text/x-python
      path: run.py
      title: Run the lint
      executable:
        runtime: python
        entry: run.py
      """
    And the org pack "qa" with the file "assets/run.py":
      """
      print("run")
      """
    And the org pack "qa" with the file "assets/logo.png.asset.yaml":
      """
      id: logo
      mime: image/png
      path: logo.png
      """
    And the org pack "qa" with the file "assets/logo.png":
      """
      not really a png
      """
    When I GET "/packs/qa/artifacts?kind=asset"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "asset", "id": "logo", "title": "logo", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/asset/logo"}}},
          {"kind": "asset", "id": "run", "title": "Run the lint", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/asset/run"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?kind=asset"},
          "first": {"href": "/api/v1/packs/qa/artifacts?kind=asset"}
        }
      }
      """

  Scenario: A list filtered by skill lists the pack's skills, each titled by its title
    Given the org pack "qa" with the file "skills/land-pr.skill.yaml":
      """
      schema_version: '1.0'
      id: land-pr
      title: Land a PR
      description: Use when a pull request needs landing.
      form: prompt
      body_path: land-pr.skill.md
      """
    And the org pack "qa" with the file "skills/land-pr.skill.md":
      """
      Goal: land it.
      """
    And the org pack "qa" with the file "skills/status.skill.yaml":
      """
      schema_version: '1.0'
      id: status
      title: Show the status
      description: Use to see where a mission stands.
      form: wrapper
      expands_to:
        program: spec-kitty
        arguments: [status]
      """
    When I GET "/packs/qa/artifacts?kind=skill"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "skill", "id": "land-pr", "title": "Land a PR", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/skill/land-pr"}}},
          {"kind": "skill", "id": "status", "title": "Show the status", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/skill/status"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?kind=skill"},
          "first": {"href": "/api/v1/packs/qa/artifacts?kind=skill"}
        }
      }
      """
    When I GET "/packs/qa/artifacts?pageSize=50"
    Then the response status is 200
    And the field at "/items/4/kind" is "toolguide"
    And the field at "/items/5/kind" is "skill"
    And the field at "/items/5/id" is "land-pr"
    And the field at "/items/6/id" is "status"

  Scenario: A list filtered by glossary lists the pack's glossary contexts after its skills, each titled by its name
    Given the org pack "qa" with the file "glossaries/spec-kitty-core.glossary.yaml":
      """
      schema_version: '1.0'
      id: spec-kitty-core
      name: Spec Kitty core
      description: Canonical Spec Kitty terminology.
      terms:
        - id: mission
          name: mission
          definition: A unit of planned work.
          status: active
      """
    And the org pack "qa" with the file "skills/status.skill.yaml":
      """
      schema_version: '1.0'
      id: status
      title: Show the status
      description: Use to see where a mission stands.
      form: wrapper
      expands_to:
        program: spec-kitty
        arguments: [status]
      """
    When I GET "/packs/qa/artifacts?kind=glossary"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "glossary", "id": "spec-kitty-core", "title": "Spec Kitty core", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/glossary/spec-kitty-core"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?kind=glossary"},
          "first": {"href": "/api/v1/packs/qa/artifacts?kind=glossary"}
        }
      }
      """
    And following the link "self" of every element of "items" answers 200
    When I GET "/packs/qa/artifacts?pageSize=50"
    Then the response status is 200
    And the field at "/items/5/kind" is "skill"
    And the field at "/items/6/kind" is "glossary"
    And the field at "/items/6/id" is "spec-kitty-core"
    When I GET "/packs/qa/artifacts/glossary/spec-kitty-core/references"
    Then the response status is 200
    When I GET "/packs/qa/artifacts/glossary/nothing/references"
    Then the response status is 404
    And the problem code is "artifact_not_found"
    And the field at "/detail" is "glossary context `nothing` is not held"

  Scenario: The references of an agent profile are the edges its pack writes from it, each resolved through the compose
    Given the org pack "qa" with the file "agent_profiles/jenny.agent.yaml":
      """
      profile-id: jenny
      name: Java Jenny
      role: implementer
      purpose: Implement.
      specialization:
        primary-focus: Java
      """
    And the org pack "qa" with the file "jenny.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: agent_profile:jenny
        target: directive:GUARD
        relation: requires
      - source: agent_profile:jenny
        target: styleguide:java-style
        relation: suggests
      """
    When I GET "/packs/qa/artifacts/agent_profile/jenny/references"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the field at "/items/0/reference" is "directive:GUARD"
    And the field at "/items/0/relation" is "requires"
    And the field at "/items/0/holdingPack/packId" is "qa"
    And the field at "/items/0/_links/artifact/href" is "/api/v1/packs/qa/artifacts/directive/GUARD"
    And the field at "/items/1/reference" is "styleguide:java-style"
    And the field at "/items/1/relation" is "suggests"
    And the field at "/items/2/reference" is absent
    And the field at "/_links/self/href" is "/api/v1/packs/qa/artifacts/agent_profile/jenny/references"
    And following the link "artifact" of every element of "items" answers 200

  Scenario: The references of an agent profile the pack does not hold are artifact_not_found
    When I GET "/packs/qa/artifacts/agent_profile/nobody/references"
    Then the response status is 404
    And the problem code is "artifact_not_found"
    And the field at "/detail" is "Pack qa has no agent_profile nobody."

  Scenario Outline: A kind filter that names no listed kind is a 400 Problem without a code that lists them (<kind>)
    When I GET "/packs/qa/artifacts?kind=tactic"
    Then the response status is 200
    When I GET "/packs/qa/artifacts?kind=<kind>"
    Then the response status is 400
    And the problem has no code
    And the field at "/detail" is "The query parameter kind is \"<kind>\", which is not one of tactic, directive, styleguide, paradigm, toolguide, procedure, asset, skill, glossary, agent_profile, mission_type or routing_catalog."
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | kind     |
      | bogus    |
      | template |
      | Tactic   |

  Scenario: A summary's title is the name of a tactic or a paradigm and the title of the other kinds
    When I GET "/packs/qa/artifacts"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [
          {"kind": "tactic", "id": "rehearse", "title": "Rehearse", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/tactic/rehearse"}}},
          {"kind": "directive", "id": "GUARD", "title": "Guard the gate", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/directive/GUARD"}}},
          {"kind": "styleguide", "id": "java-style", "title": "Java style", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/styleguide/java-style"}}},
          {"kind": "paradigm", "id": "layered", "title": "Layered architecture", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/paradigm/layered"}}},
          {"kind": "toolguide", "id": "git", "title": "How to use git", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/toolguide/git"}}}
        ],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts"},
          "first": {"href": "/api/v1/packs/qa/artifacts"}
        }
      }
      """

  Scenario: A list without a filter is in the served-kind order, then by id in code-point order
    The files are named so that their order is not the ids' order. Within a kind the pack schemas fix the
    case of an id (directives upper case, the other kinds lower case), so code-point order shows in the
    punctuation: "-" (U+002D) before the digits, the digits before the letters, and "_" (U+005F) after the
    upper-case letters, which a locale-aware collation that ignores punctuation would not give.
    Given the org pack "order" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C0000000000000RDER
      pack_version: 1.0.0
      parent_pack: null
      name: order
      pack_level: org
      """
    And the org pack "order" with the file "paradigms/p1.paradigm.yaml":
      """
      schema_version: '1.0'
      id: p1
      name: First paradigm
      summary: One.
      """
    And the org pack "order" with the file "directives/1.directive.yaml":
      """
      schema_version: '1.0'
      id: A_B
      title: Directive A_B
      intent: One.
      enforcement: required
      """
    And the org pack "order" with the file "directives/2.directive.yaml":
      """
      schema_version: '1.0'
      id: AB
      title: Directive AB
      intent: One.
      enforcement: required
      """
    And the org pack "order" with the file "directives/3.directive.yaml":
      """
      schema_version: '1.0'
      id: A-B
      title: Directive A-B
      intent: One.
      enforcement: required
      """
    And the org pack "order" with the file "directives/4.directive.yaml":
      """
      schema_version: '1.0'
      id: A1
      title: Directive A1
      intent: One.
      enforcement: required
      """
    And the org pack "order" with the file "tactics/a.tactic.yaml":
      """
      schema_version: '1.0'
      id: zeta
      name: Zeta
      steps:
        - title: Only step
      """
    And the org pack "order" with the file "tactics/b.tactic.yaml":
      """
      schema_version: '1.0'
      id: alpha
      name: Alpha
      steps:
        - title: Only step
      """
    When I GET "/packs/order/artifacts"
    Then the response status is 200
    And following "next" links from the answer, the "items" ids are:
      | kind      | id    |
      | tactic    | alpha |
      | tactic    | zeta  |
      | directive | A-B   |
      | directive | A1    |
      | directive | AB    |
      | directive | A_B   |
      | paradigm  | p1    |
    And the field at "/page/hasNextPage" is false

  Scenario: An empty pack answers an empty page
    Given the org pack "empty" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C000000000000EMPTY
      pack_version: 1.0.0
      parent_pack: null
      name: empty
      pack_level: org
      """
    When I GET "/packs/empty/artifacts"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "items": [],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/empty/artifacts"},
          "first": {"href": "/api/v1/packs/empty/artifacts"}
        }
      }
      """

  Scenario: A kind the pack holds none of answers an empty page
    Given the org pack "order" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C0000000000000RDER
      pack_version: 1.0.0
      parent_pack: null
      name: order
      pack_level: org
      """
    And the org pack "order" with the file "tactics/alpha.tactic.yaml":
      """
      schema_version: '1.0'
      id: alpha
      name: Alpha
      steps:
        - title: Only step
      """
    When I GET "/packs/order/artifacts?kind=styleguide"
    Then the response status is 200
    And the response body is:
      """
      {
        "items": [],
        "page": {"hasNextPage": false, "nextPageCursor": null, "pageSize": 50},
        "_links": {
          "self": {"href": "/api/v1/packs/order/artifacts?kind=styleguide"},
          "first": {"href": "/api/v1/packs/order/artifacts?kind=styleguide"}
        }
      }
      """

  # ---- paging ----------------------------------------------------------------------------------------------------

  Scenario: A page of exactly pageSize items is the last page: no next link and no trailing empty page
    When I GET "/packs/qa/artifacts?pageSize=5"
    Then the response status is 200
    And the field at "/items/4/id" is "git"
    And the field at "/page/hasNextPage" is false
    And the field at "/page/pageSize" is 5
    And the answer has no link "next"
    And the field at "/_links/self/href" is "/api/v1/packs/qa/artifacts?pageSize=5"
    And the field at "/_links/first/href" is "/api/v1/packs/qa/artifacts?pageSize=5"

  Scenario: Pages of one item cross the kind boundary and serve every artifact exactly once
    When I GET "/packs/qa/artifacts?pageSize=1"
    Then the response status is 200
    And the response body is:
      """
      {
        "items": [
          {"kind": "tactic", "id": "rehearse", "title": "Rehearse", "_links": {"self": {"href": "/api/v1/packs/qa/artifacts/tactic/rehearse"}}}
        ],
        "page": {"hasNextPage": true, "nextPageCursor": "dGFjdGljL3JlaGVhcnNl", "pageSize": 1},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts?pageSize=1"},
          "first": {"href": "/api/v1/packs/qa/artifacts?pageSize=1"},
          "next": {"href": "/api/v1/packs/qa/artifacts?pageSize=1&pageCursor=dGFjdGljL3JlaGVhcnNl"}
        }
      }
      """
    And following "next" links from the answer, the "items" ids are:
      | kind       | id         |
      | tactic     | rehearse   |
      | directive  | GUARD      |
      | styleguide | java-style |
      | paradigm   | layered    |
      | toolguide  | git        |
    And the field at "/page/hasNextPage" is false
    And the answer has no link "next"

  Scenario: A next link keeps the kind filter and the page size, and its page keeps first without the cursor
    Given the org pack "order" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C0000000000000RDER
      pack_version: 1.0.0
      parent_pack: null
      name: order
      pack_level: org
      """
    And the org pack "order" with the file "tactics/alpha.tactic.yaml":
      """
      schema_version: '1.0'
      id: alpha
      name: Alpha
      steps:
        - title: Only step
      """
    And the org pack "order" with the file "tactics/zeta.tactic.yaml":
      """
      schema_version: '1.0'
      id: zeta
      name: Zeta
      steps:
        - title: Only step
      """
    And the org pack "order" with the file "directives/d1.directive.yaml":
      """
      schema_version: '1.0'
      id: D1
      title: First directive
      intent: One.
      enforcement: required
      """
    When I GET "/packs/order/artifacts?kind=tactic&pageSize=1"
    Then the response status is 200
    And the field at "/_links/next/href" is "/api/v1/packs/order/artifacts?kind=tactic&pageSize=1&pageCursor=dGFjdGljL2FscGhh"
    And following "next" links from the answer, the "items" ids are:
      | kind   | id    |
      | tactic | alpha |
      | tactic | zeta  |
    And the field at "/_links/self/href" is "/api/v1/packs/order/artifacts?kind=tactic&pageSize=1&pageCursor=dGFjdGljL2FscGhh"
    And the field at "/_links/first/href" is "/api/v1/packs/order/artifacts?kind=tactic&pageSize=1"

  Scenario: The anchor of a cursor deleted between two pages still pages on from its position
    Given the org pack "order" with the file "pack.yaml":
      """
      pack_id: 01ARWG13C0000000000000RDER
      pack_version: 1.0.0
      parent_pack: null
      name: order
      pack_level: org
      """
    And the org pack "order" with the file "tactics/alpha.tactic.yaml":
      """
      schema_version: '1.0'
      id: alpha
      name: Alpha
      steps:
        - title: Only step
      """
    And the org pack "order" with the file "tactics/zeta.tactic.yaml":
      """
      schema_version: '1.0'
      id: zeta
      name: Zeta
      steps:
        - title: Only step
      """
    When I GET "/packs/order/artifacts?pageSize=1"
    Then the response status is 200
    And the field at "/items/0/id" is "alpha"
    When the file "tactics/alpha.tactic.yaml" of the pack "order" is deleted
    And I follow the link "next"
    Then the response status is 200
    And the field at "/items/0/id" is "zeta"
    And the field at "/page/hasNextPage" is false
    And the answer has no link "next"

  Scenario Outline: A bad page cursor is a 400 Problem without a code that says why (<case>)
    When I GET "/packs/qa/artifacts?<query>"
    Then the response status is 400
    And the problem has no code
    And the field at "/detail" is "The query parameter pageCursor is \"<cursor>\", which <reason>."
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | case                           | query                                       | cursor               | reason                                                   |
      | a cursor for another kind      | kind=tactic&pageCursor=ZGlyZWN0aXZlL0dVQVJE | ZGlyZWN0aXZlL0dVQVJE | names a directive, not a tactic as the kind filter asks |
      | a cursor that is not base64url | pageCursor=***                              | ***                  | is not a cursor this list gave                           |
      | a cursor of a kind not served  | pageCursor=dGVtcGxhdGUveA                   | dGVtcGxhdGUveA       | is not a cursor this list gave                           |
      | a cursor without a slash       | pageCursor=dGFjdGlj                         | dGFjdGlj             | is not a cursor this list gave                           |

  Scenario Outline: A page size out of range or not a number is a 400 Problem without a code that says why (<pageSize>)
    When I GET "/packs/qa/artifacts?pageSize=<pageSize>"
    Then the response status is 400
    And the problem has no code
    And the field at "/detail" is "The query parameter pageSize is \"<pageSize>\", which <reason>."
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | pageSize | reason                 |
      | 0        | is less than 1         |
      | 201      | is greater than 200    |
      | abc      | is not an integer      |

  # ---- refusals --------------------------------------------------------------------------------------------------

  Scenario Outline: An unknown pack is pack_not_found, on the list and on the item (<path>)
    When I GET "<path>"
    Then the response status is 404
    And the response body is:
      """
      {"title": "Pack not found", "status": 404, "code": "pack_not_found", "detail": "Pack nope was not found."}
      """
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | path                                  |
      | /packs/nope/artifacts                 |
      | /packs/nope/artifacts?kind=directive  |
      | /packs/nope/artifacts/tactic/rehearse |
      | /packs/nope/artifacts/bogus/x         |

  Scenario Outline: A configured pack without pack.yaml is pack_unreadable, on the list and on the item (<path>)
    Operator ruling of 2026-10-31: a configured pack without a readable pack.yaml is not a readable
    canonical pack. It is configured, so it is not pack_not_found; it cannot be read, whatever its
    other files hold, so every read of it is a 500 pack_unreadable, never a partial answer.
    Given the org pack "bare" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """
    When I GET "<path>"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | path                                  |
      | /packs/bare/artifacts                 |
      | /packs/bare/artifacts?kind=tactic     |
      | /packs/bare/artifacts/tactic/rehearse |
      | /packs/bare/artifacts/tactic/nope     |
      | /packs/bare/artifacts/bogus/x         |

  Scenario Outline: A path kind the service does not serve is kind_not_found (<kind>)
    When I GET "/packs/qa/artifacts/tactic/rehearse"
    Then the response status is 200
    When I GET "/packs/qa/artifacts/<kind>/rehearse"
    Then the response status is 404
    And the response body is:
      """
      {"title": "Kind not found", "status": 404, "code": "kind_not_found", "detail": "The service serves no artifact kind <kind>."}
      """
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | kind      |
      | template  |
      | bogus     |

  Scenario Outline: A path kind that is not a slug is a 400 Problem without a code, before the pack is judged (<path>)
    When I GET "<path>"
    Then the response status is 400
    And the problem has no code
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | path                                  |
      | /packs/qa/artifacts/Tactic/rehearse   |
      | /packs/qa/artifacts/-tactic/rehearse  |
      | /packs/nope/artifacts/Tactic/rehearse |

  Scenario Outline: An unknown id of a served kind is that kind's not-found refusal (<kind>)
    When I GET "/packs/qa/artifacts/<kind>/nope"
    Then the response status is 404
    And the problem code is "<code>"
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | kind          | code                 |
      | tactic        | tactic_not_found     |
      | directive     | directive_not_found  |
      | styleguide    | styleguide_not_found |
      | paradigm      | paradigm_not_found   |
      | toolguide     | toolguide_not_found  |
      | agent_profile | artifact_not_found   |
