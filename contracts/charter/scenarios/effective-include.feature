# J5: one read per action context. include is repeatable on the effective list, item and context reads, and body serves
# each tactic, directive, styleguide, paradigm, toolguide and procedure item the envelope its artifact link answers, so a
# client that assembles the context of each action needs no read per item. The built-in example pack's implement action
# lists a directive, a paradigm, a styleguide, a tactic and a toolguide; the tactic adversarial-qa-handoff writes
# considerations.

@contract @activations
Feature: An effective read serves each item's body inline when it is asked to
  include takes considerations and body, each at most once; the answer's links repeat every value asked, in the
  contract's order, and the tag of the answer digests them.

  Background:
    Given the example pack "built-in" of the charter
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "built-in"}], "selected": {"mission_type": ["software-dev"], "tactic": ["adversarial-qa-handoff"]}}
      """

  Scenario: the context serves each item the body its artifact link answers, and no considerations unasked
    When I GET "/activations/a-1/mission-types/software-dev/actions/implement/context?include=body"
    Then the response status is 200
    And the field at "/_links/self/href" is "/api/v1/activations/a-1/mission-types/software-dev/actions/implement/context?include=body"
    And the field at "/artifacts/3/considerations" is absent
    And the field at "/artifacts/3/artifactId" is "adversarial-qa-handoff"
    And the field at "/artifacts/3/body/kind" is "tactic"
    And the field at "/artifacts/3/body/tactic/id" is "adversarial-qa-handoff"
    And each item of "artifacts" carries as its body what its artifact link answers, and 5 or more do

  Scenario: include is repeatable, both values are served, and the links repeat both
    When I GET "/activations/a-1/mission-types/software-dev/actions/implement/context?include=considerations&include=body"
    Then the response status is 200
    And the field at "/_links/self/href" is "/api/v1/activations/a-1/mission-types/software-dev/actions/implement/context?include=considerations&include=body"
    And the field at "/artifacts/3/artifactId" is "adversarial-qa-handoff"
    And the field at "/artifacts/3/considerations/importance/0/id" is "qa-handoff-importance"
    And the field at "/artifacts/3/body/tactic/id" is "adversarial-qa-handoff"
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?include=considerations&include=body"
    Then the response status is 200
    And the field at "/_links/self/href" is "/api/v1/activations/a-1/artifacts/tactic/adversarial-qa-handoff?include=considerations&include=body"
    And the field at "/considerations/importance/0/id" is "qa-handoff-importance"
    And the field at "/body/tactic/id" is "adversarial-qa-handoff"
    And the field at "/body" is what the link "artifact" answers

  Scenario: the item read and the list serve each body equal to what the artifact link answers
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?include=body"
    Then the response status is 200
    And the field at "/considerations" is absent
    And the field at "/body" is what the link "artifact" answers
    When I GET "/activations/a-1/artifacts?kind=tactic&include=body"
    Then the response status is 200
    And each item of "items" carries as its body what its artifact link answers, and 1 or more do

  Scenario: the list serves bodies on its page, and its self, first and next links repeat the include
    When I GET "/activations/a-1/artifacts?kind=directive&include=body&pageSize=1"
    Then the response status is 200
    And the field at "/_links/self/href" starts with "/api/v1/activations/a-1/artifacts?kind=directive&include=body"
    And the field at "/_links/first/href" starts with "/api/v1/activations/a-1/artifacts?kind=directive&include=body"
    And the field at "/_links/next/href" starts with "/api/v1/activations/a-1/artifacts?kind=directive&include=body"
    And the field at "/items/0/body/kind" is "directive"
    When I follow the link "next"
    Then the response status is 200
    And the field at "/items/0/body/kind" is "directive"

  Scenario: a page that asks for bodies holds at most 50 items
    When I GET "/activations/a-1/artifacts?include=body&pageSize=50"
    Then the response status is 200
    When I GET "/activations/a-1/artifacts?include=body&pageSize=51"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/a-1/artifacts?include=considerations&pageSize=200"
    Then the response status is 200

  Scenario: a read with bodies has a tag of its own
    When I GET "/activations/a-1/mission-types/software-dev/actions/implement/context"
    Then the response status is 200
    When I remember the header "ETag"
    And I GET "/activations/a-1/mission-types/software-dev/actions/implement/context?include=body" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    When I GET "/activations/a-1/mission-types/software-dev/actions/implement/context" with If-None-Match the remembered header "ETag"
    Then the response status is 304

  Scenario Outline: an include the contract does not declare, a comma-joined one or a repeated one is a 400 without a code
    When I GET "/activations/a-1/mission-types/software-dev/actions/implement/context?<query>"
    Then the response status is 400
    And the problem has no code
    When I GET "/activations/a-1/artifacts/tactic/adversarial-qa-handoff?<query>"
    Then the response status is 400
    When I GET "/activations/a-1/artifacts?<query>"
    Then the response status is 400

    Examples:
      | query                                 |
      | include=references                    |
      | include=considerations,body           |
      | include=body&include=body             |
      | include=considerations&include=Body   |
