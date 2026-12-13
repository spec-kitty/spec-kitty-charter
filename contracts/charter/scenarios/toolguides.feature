@contract @toolguides
Feature: Toolguides are read and registered functionally
  A client reads a pack's toolguides (FR-015, US3) through the generic artifact item and registers one (POST
  /packs/{packId}/artifacts/toolguide, PUT /packs/{packId}/artifacts/toolguide/{artifactId}), each write
  answering the artifact in the envelope the item read answers, through functional registration
  (ADR-0026): the whole pack aggregate is revalidated and committed atomically, a refusal leaves the pack
  unchanged (NFR-002), and every write answers an ETag revision for optimistic concurrency (FR-012). A
  toolguide carries no relationship field: its relationships are registered through PUT
  /packs/{packId}/relationships (ADR-0064), and a body that still sends one is refused. There is no DELETE or PATCH. The guide travels as content, never as a
  path (FR-010, US5): a registration carries exactly one of guide (its Markdown) or guideUri (fetched by the
  service), and a read answers the stored guide with its H1 written from the title (FR-011).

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
    And the org pack "qa" with the file "facets.yaml":
      """
      schema_version: "1.0"
      facets:
        - id: language
          title: Language
          description: The languages of the work at hand.
          use: applicability
          cardinality: many
          values:
            - id: java
              title: Java
      """

  Scenario: A registered toolguide is read back value-equal, its guide with the H1 from the title (FR-015, US5 AS1)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\nUse git under governance.\n\n## Usage\n\nRun `git status` first.", "summary": "Using git under governance.", "commands": ["git status"], "applicability": [{"facet": "language", "mode": "any_of", "values": ["java"]}], "lastUpdated": "2026-03-03"}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 200
    And the field "id" of the response body is "git"
    And the field at "/toolguide/tool" is "git"
    And the field at "/toolguide/lastUpdated" is "2026-03-03"
    And the field at "/toolguide/applicability/0/facet" is "language"
    And the field at "/toolguide/applicability/0/mode" is "any_of"
    And the field at "/toolguide/applicability/0/values/0" is "java"
    And the field at "/toolguide/guide" is the lines:
      """
      # How to use git

      ## Overview

      Use git under governance.

      ## Usage

      Run `git status` first.
      """

  Scenario: A toolguide with no last_updated and a guide whose H1 is the title still round-trips (SC-001 control)
    When I PUT "/packs/qa/artifacts/toolguide/make" with the body:
      """
      {"schemaVersion": "1.0", "tool": "make", "title": "How to use make", "guide": "# How to use make\n\n## Overview\n\nUse make under governance.", "summary": "Using make under governance."}
      """
    Then the response status is 201
    When I GET "/packs/qa/artifacts/toolguide/make"
    Then the response status is 200
    And the field at "/toolguide/tool" is "make"
    And the field at "/toolguide/guide" is the lines:
      """
      # How to use make

      ## Overview

      Use make under governance.
      """

  Scenario: A guide whose H1 differs from the title is refused, and the same guide under its own title is accepted (FR-011)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "# Using git\n\n## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field "detail" of the response body is "The guide has the H1 'Using git', which differs from the toolguide title 'How to use git'."
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404
    And the problem code is "toolguide_not_found"
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "Using git", "guide": "# Using git\n\n## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 201

  Scenario: A guide that is not a valid guide is refused naming the rule, and nothing is stored (US5 AS4)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Usage\n\nRun git.", "summary": "Using git."}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field "detail" of the response body is "The guide has no ## Overview."
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404
    And the problem code is "toolguide_not_found"

  Scenario Outline: A registration without exactly one non-empty guide or guideUri is refused (US5 AS3: <case>)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "summary": "Using git."<fields>}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404

    Examples:
      | case              | fields                                                                          |
      | neither           |                                                                                 |
      | a null guide      | , "guide": null                                                                 |
      | an empty guideUri | , "guideUri": ""                                                                |
      | both              | , "guide": "## Overview", "guideUri": "https://guides.example.org/git.guide.md" |
      | a null beside URI | , "guide": null, "guideUri": "https://guides.example.org/git.guide.md"          |
      | a null beside it  | , "guide": "## Overview", "guideUri": null                                      |

  Scenario: An empty guide breaks the schema's minLength and is refused 400 before the controller, naming the member (ADR-0041 decision 2, J11)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "", "summary": "Using git."}
      """
    Then the response status is 400
    And the response body is:
      """
      {
        "title": "Bad Request",
        "status": 400,
        "detail": "The request body breaks its schema in 1 place(s).",
        "violations": [
          {
            "pointer": "/guide",
            "code": "length_out_of_range",
            "detail": "The value at '/guide' is 0 characters long; it must be at least 1."
          }
        ]
      }
      """
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404

  Scenario: An inline guide over 1 MiB is refused while one of exactly 1 MiB is accepted (NFR-005, US5 AS4)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body, its "guide" padded to 1048577 bytes:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\n", "summary": "Using git."}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field "detail" of the response body is "The guide is larger than 1048576 bytes of UTF-8 (1 MiB)."
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body, its "guide" padded to 1048576 bytes:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\n", "summary": "Using git."}
      """
    Then the response status is 201

  Scenario: A guideUri is fetched, stored and read back as content, and a later PUT fetches it again (US5 AS2)
    Given the guide host serves "https://guides.example.org/git.guide.md" with:
      """
      ## Overview

      Use git under governance.
      """
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guideUri": "https://guides.example.org/git.guide.md", "summary": "Using git."}
      """
    Then the response status is 201
    And the field at "/toolguide/guide" is the lines:
      """
      # How to use git

      ## Overview

      Use git under governance.
      """
    Given the guide host serves "https://guides.example.org/git.guide.md" with:
      """
      ## Overview

      Use git, signed.
      """
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guideUri": "https://guides.example.org/git.guide.md", "summary": "Using git."}
      """
    Then the response status is 200
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 200
    And the field at "/toolguide/guide" is the lines:
      """
      # How to use git

      ## Overview

      Use git, signed.
      """

  Scenario: A guideUri whose host is not allowlisted is refused with the typed reason, and nothing is stored (US5 AS5)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guideUri": "https://elsewhere.example.org/private/git.guide.md?token=secret", "summary": "Using git."}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field "detail" of the response body starts with "The guide could not be fetched: guide fetch refused (HOST_NOT_ALLOWED) for host elsewhere.example.org"
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404
    And the problem code is "toolguide_not_found"

  Scenario: A duplicate id is a conflict on POST while a distinct id is created (FR-015, SC-003)
    When I POST "/packs/qa/artifacts/toolguide" as JSON with the body:
      """
      {"id": "git", "schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 201
    And the response header "ETag" appears once
    And the path of the Location header is the href of the link "self"
    And the response body is:
      """
      {
        "kind": "toolguide",
        "id": "git",
        "packId": "qa",
        "toolguide": {"id": "git", "schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "# How to use git\n\n## Overview\n\nUse git.\n", "summary": "Using git.", "commands": [], "lastUpdated": null, "applicability": [], "considerations": {"importance": null, "enablingForces": null, "resistingForces": null, "contraindications": null, "benefits": null, "disadvantages": null, "mitigations": null, "rationale": null, "qualifications": null, "alternatives": null}},
        "_links": {
          "self": {"href": "/api/v1/packs/qa/artifacts/toolguide/git"},
          "collection": {"href": "/api/v1/packs/qa/artifacts?kind=toolguide"}
        }
      }
      """
    When I POST "/packs/qa/artifacts/toolguide" as JSON with the body:
      """
      {"id": "git", "schemaVersion": "1.0", "tool": "git", "title": "Using git again", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 409
    And the problem code is "registration_conflict"
    When I POST "/packs/qa/artifacts/toolguide" as JSON with the body:
      """
      {"id": "make", "schemaVersion": "1.0", "tool": "make", "title": "How to use make", "guide": "## Overview\n\nUse make.", "summary": "Using make."}
      """
    Then the response status is 201

  Scenario: A malformed body is refused and a well-formed registration succeeds (SC-003)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "9.9", "tool": "git", "title": "How to use git", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 201

  Scenario: A stale If-Match is refused with 412 and a fresh one succeeds (FR-012)
    When I POST "/packs/qa/artifacts/toolguide" as JSON with the body:
      """
      {"id": "git", "schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 201
    When I PUT "/packs/qa/artifacts/toolguide/git" with If-Match "sha256:0000000000000000000000000000000000000000000000000000000000000000" and the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git (v2)", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 412
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/qa/artifacts/toolguide/git" with the remembered ETag and the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git (v2)", "guide": "## Overview\n\nUse git.", "summary": "Using git."}
      """
    Then the response status is 200
    And the field at "/toolguide/guide" starts with "# How to use git (v2)"

  Scenario Outline: A null list, or a null item in a list, is refused before the body is bound (#292, #309: <case>)
    When I PUT "/packs/qa/artifacts/toolguide/git" with the body:
      """
      {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "guide": "## Overview", "summary": "Using git."<fields>}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field "detail" of the response body is "<detail>"
    When I GET "/packs/qa/artifacts/toolguide/git"
    Then the response status is 404

    Examples:
      | case        | fields                             | detail                                                                                                           |
      | a null list | , "commands": null                 | The commands list is null; a list is sent as an array, [] when it is empty, and an optional one may be left out. |
      | a null item | , "commands": ["git status", null] | Item 1 of the commands list is null; a list holds no null item.                                                  |
      | a removed references | , "references": ["docs/git.md"] | A toolguide registration has no member references; a relationship is registered through PUT /packs/{packId}/relationships. |
