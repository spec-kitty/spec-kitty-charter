@contract @journey-13
# Journey: docs/context/user-journeys/13-one-project-three-activities.md
# The book-project demonstration of I-1 (specification §5) as a contract journey, over charter's example packs
# book-facets and book-project (ADR-0070). The project migrates a COBOL system to Java and writes a book chapter about
# it: one undertaking, three activities, one activation that is never written. The guidance it adopts is labelled
# copies of Open-Packs artefacts (book-project/README.md) and a few charter-authored ones.
#
# What the journey shows, and only that: changing the stated environment changes what applies while adoption stays the
# same; the actor is served considerations, alternatives and allowances to weigh, and no verdict; inapplicable guidance
# is reported with its deciding fact, not dropped. Undetermined facts, refinement and contradiction have their own
# scenarios (applicable-environments.feature). scripts/usability/book-project-demo.sh walks the same reads against a
# built jar. Not here: §5's conditional overrider (L22), which joins once conditional overrides land.
#
# Steps this file adds to the vocabulary of README.md (bound in CharterSteps):
# - `I remember the fields "<a,b,…>" of the elements of "<member>"`, then `the fields "<a,b,…>" of the elements of
#   "<member>" are the remembered ones`: the same elements, in the same order, with the same values of those fields.

Feature: Journey 13 — one project, three activities, one unchanged activation
  A COBOL specialist analyses the existing system, a Java specialist implements its replacement, the Architect reviews,
  and an editorial specialist drafts and revises the chapter. Each asks the same activation for guidance, stating the
  activity it is doing and, where it matters, the language and the medium it works in. The activation establishes the media and the languages of
  the project once.

  Background:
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

  Scenario: Each activity is told what applies to it, every read holds the same items in force, and nothing is written
    When I GET "/activations/book"
    Then the response status is 200
    And I remember the field "revision" of the response body
    # 1. The COBOL specialist analyses.
    When I GET "/activations/book/artifacts?env=activity:analysis&env=language:cobol&env=medium:source-code&pageSize=200"
    Then the response status is 200
    And the field at "/items" holds exactly 12 items
    And I remember the fields "kind,artifactId,state,reason" of the elements of "items"
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      java-jules
      BOOK_LISTINGS
      DIRECTIVE_047
      java-migration-style
      """
    When I GET "/activations/book/artifacts/tactic/cobol-characterisation?env=activity:analysis&env=language:cobol"
    Then the field at "/applicability/outcome" is "applicable"
    When I GET "/activations/book/artifacts/styleguide/java-migration-style?env=activity:analysis&env=language:cobol"
    Then the field at "/state" is "active"
    And the field at "/applicability/outcome" is "inapplicable"
    And the field at "/applicability/failed/0/facet" is "book-facets::language"
    And the field at "/applicability/failed/0/stated/0" is "cobol"
    And the field at "/applicability/failed/0/origin" is "request"
    # 2. The Java specialist implements: the language marks reverse, the activation is not changed.
    When I GET "/activations/book/artifacts?env=activity:implementation&env=language:java&env=medium:source-code&pageSize=200"
    Then the response status is 200
    And the fields "kind,artifactId,state,reason" of the elements of "items" are the remembered ones
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      cobol-colette
      BOOK_LISTINGS
      DIRECTIVE_047
      cobol-characterisation
      """
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_047?env=activity:implementation&env=medium:source-code"
    Then the field at "/applicability/outcome" is "inapplicable"
    And the field at "/applicability/failed/0/facet" is "book-facets::medium"
    And the field at "/applicability/failed/0/stated/0" is "source-code"
    When I GET "/activations/book/artifacts/styleguide/java-migration-style?env=activity:implementation&env=language:java"
    Then the field at "/applicability/outcome" is "applicable"
    # 3. The Architect reviews, stating no language or medium: both languages and both media are established, so the
    # language-bound items and the writing guidance apply too.
    When I GET "/activations/book/artifacts?env=activity:review&pageSize=200"
    Then the response status is 200
    And the fields "kind,artifactId,state,reason" of the elements of "items" are the remembered ones
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      BOOK_LISTINGS
      """
    # 4. and 5. The editorial specialist drafts and revises the chapter, stating its medium: the code guidance, written
    # for source code, does not apply to the chapter's text.
    When I GET "/activations/book/artifacts?env=activity:drafting&env=medium:human-facing-text&pageSize=200"
    Then the response status is 200
    And the fields "kind,artifactId,state,reason" of the elements of "items" are the remembered ones
    And the field "artifactId" of the elements of "inapplicable" is, in order:
      """
      DIRECTIVE_034
      java-migration-style
      cobol-characterisation
      """
    When I GET "/activations/book/artifacts?env=activity:revision&env=medium:human-facing-text&pageSize=200"
    Then the fields "kind,artifactId,state,reason" of the elements of "items" are the remembered ones
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_047?env=activity:revision"
    Then the field at "/state" is "active"
    And the field at "/applicability/outcome" is "applicable"
    When I GET "/activations/book"
    Then the field "revision" of the response body is the remembered one

  Scenario: A required directive is reported inapplicable to the chapter's text, and stays in force: inapplicable is not exempt
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_034?env=activity:drafting&env=medium:human-facing-text"
    Then the response status is 200
    And the field at "/state" is "active"
    And the field at "/applicability/outcome" is "inapplicable"
    And the field at "/applicability/failed/0/facet" is "book-facets::medium"
    And the field at "/applicability/failed/0/stated/0" is "human-facing-text"
    When I follow the link "artifact"
    Then the response status is 200
    And the field at "/directive/enforcement" is "required"
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_034?env=activity:review&include=considerations"
    Then the field at "/applicability/outcome" is "applicable"
    And the field at "/considerations/qualifications" holds exactly 1 item
    And the field at "/considerations/qualifications/0/text" starts with "In review, this directive is the standard a change is checked against"

  Scenario: The reviewer is served the practice's contraindication, which names other approaches for a legacy system
    The practice states no condition: its typical activities are a qualification, not a boundary.
    When I GET "/activations/book/artifacts/tactic/easy-to-change?env=activity:review&include=considerations"
    Then the response status is 200
    And the field at "/applicability" is absent
    And the field at "/considerations/qualifications/1/text" starts with "Typically applied wherever a design is made"
    And the field at "/considerations/contraindications" holds exactly 1 item
    And the field at "/considerations/contraindications/0/id" is "ci-legacy"
    And the field at "/considerations/contraindications/0/basis" is "source_stated"

  Scenario: The writer is served the directive's forces, disadvantages, mitigations and qualifications, not a verdict
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_047?env=activity:drafting&include=considerations"
    Then the response status is 200
    And the field at "/applicability/outcome" is "applicable"
    And the field at "/considerations/enablingForces" holds exactly 4 items
    And the field at "/considerations/resistingForces" holds exactly 3 items
    And the field at "/considerations/disadvantages" holds exactly 4 items
    And the field at "/considerations/disadvantages/0/id" is "dis-seg"
    And the field at "/considerations/mitigations" holds exactly 3 items
    And the field at "/considerations/mitigations/0/addresses/0" is "dis-seg"
    And the field at "/considerations/qualifications" holds exactly 2 items
    And the field at "/considerations/qualifications/1/basis" is "derived"

  Scenario: An alternative is served with the practice, for the actor to weigh
    When I GET "/activations/book/artifacts/tactic/safe-to-fail-experiment?include=considerations"
    Then the response status is 200
    And the field at "/applicability" is absent
    And the field at "/considerations/alternatives" holds exactly 1 item

  Scenario: A directive that declares no allowance says so, and says nothing of what may be authorised
    BOOK_FIXTURE_NO_ALLOWANCE is a charter test fixture, not Open-Packs content: its author declares that it grants no
    allowance, with a note.
    When I GET "/activations/book/artifacts/directive/BOOK_FIXTURE_NO_ALLOWANCE?env=activity:drafting&include=considerations"
    Then the response status is 200
    And the field at "/applicability" is absent
    And the field at "/explicitAllowances/state" is "none_declared"
    And the field at "/explicitAllowances/allowances" holds exactly 0 items
    And the field at "/explicitAllowances/note" starts with "A charter test fixture"

  Scenario: A directive whose author says nothing of allowances leaves them unspecified
    DIRECTIVE_050, as Open-Packs publishes it, writes no explicit_allowances: its allowances are unspecified (D10), which
    is neither a grant nor a declaration that none exists.
    When I GET "/activations/book/artifacts/directive/DIRECTIVE_050?env=activity:drafting&include=considerations"
    Then the response status is 200
    And the field at "/applicability" is absent
    And the field at "/explicitAllowances/state" is "unspecified"
    And the field at "/explicitAllowances/allowances" holds exactly 0 items
    And the field at "/explicitAllowances/note" is null

  Scenario: A directive whose author specifies allowances shows them while it applies
    When I GET "/activations/book/artifacts/directive/BOOK_LISTINGS?env=activity:drafting&include=considerations"
    Then the response status is 200
    And the field at "/applicability/outcome" is "applicable"
    And the field at "/explicitAllowances/state" is "specified"
    And the field at "/explicitAllowances/allowances" holds exactly 2 items

  Scenario: The implementer proposed follows the language; the other specialist is listed as considered and inapplicable
    When I GET "/activations/book/roles/implementer/profile-selection?env=activity:analysis&env=language:cobol"
    Then the response status is 200
    And the field "id" of the elements of "candidates" is, in order:
      """
      cobol-colette
      """
    And the field "id" of the elements of "considered" is, in order:
      """
      cobol-colette
      java-jules
      """
    And the field at "/considered/1/outcome" is "inapplicable"
    When I GET "/activations/book/roles/implementer/profile-selection?env=activity:implementation&env=language:java"
    Then the response status is 200
    And the field "id" of the elements of "candidates" is, in order:
      """
      java-jules
      """
    And the field at "/considered/0/id" is "cobol-colette"
    And the field at "/considered/0/outcome" is "inapplicable"
