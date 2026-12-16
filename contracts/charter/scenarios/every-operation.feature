@contract
Feature: The guard answers in front of every operation
  The guard (security.feature, scopes.feature) is one filter in front of every route, so it answers before
  any operation runs: a request without a token is a 401, a request a browser could make (here, one
  with an Origin header) is a 403 even with the right token, and a token that does not hold the operation's scope
  (ADR-0087) is a 403 scope_missing. security.feature and scopes.feature prove what the guard answers; this
  file proves it answers on every operation of the contract, one row per operation, so the switch gate
  (switch-gate.yaml, ADR-0059 D1) sees each operation's declared 401 and 403 asserted on that operation.
  The path values are any values the parameters accept: the guard answers before a pack or an activation is read.
  A new operation gets a row here.

  Scenario Outline: <operation> without a token is a 401
    When I <method> "<path>" without a token
    Then the response status is 401
    And the problem has no code
    And the response header "WWW-Authenticate" is "Bearer"

    Examples:
      | operation                         | method | path                                                                                          |
      | getApiRoot                        | GET    | /                                                                                             |
      | getServiceInfo                    | GET    | /info                                                                                         |
      | getOpenApiDocument                | GET    | /openapi.yaml                                                                                 |
      | getOffering                       | GET    | /offering                                                                                     |
      | getKindTaxonomy                   | GET    | /offering/kinds                                                                               |
      | registerPackFromSource            | POST   | /packs                                                                                        |
      | registerPackFromArchive           | PUT    | /packs/qa                                                                                     |
      | getPack                           | GET    | /packs/qa                                                                                     |
      | getPackDocument                   | GET    | /packs/qa/doc                                                                                 |
      | listPackPresets                   | GET    | /packs/qa/presets                                                                             |
      | getPackPreset                     | GET    | /packs/qa/presets/team                                                                        |
      | getPackRegistration               | GET    | /pack-registrations/01ARWG13C000000000000000RG                                                |
      | putPackRelationship               | PUT    | /packs/qa/relationships                                                                       |
      | deletePackRelationship            | DELETE | /packs/qa/relationships                                                                       |
      | deletePack                        | DELETE | /packs/qa                                                                                     |
      | listPackArtifacts                 | GET    | /packs/qa/artifacts                                                                           |
      | getPackAgentProfile               | GET    | /packs/qa/artifacts/agent_profile/rehearse                                                    |
      | listPackAssets                    | GET    | /packs/qa/artifacts/asset                                                                     |
      | getPackAsset                      | GET    | /packs/qa/artifacts/asset/logo                                                                |
      | getPackAssetPayload               | GET    | /packs/qa/artifacts/asset/logo/payload                                                        |
      | listPackSkills                    | GET    | /packs/qa/artifacts/skill                                                                     |
      | getPackSkill                      | GET    | /packs/qa/artifacts/skill/land-pr                                                             |
      | listPackRoutingCatalogs           | GET    | /packs/qa/artifacts/routing_catalog                                                           |
      | getPackRoutingCatalog             | GET    | /packs/qa/artifacts/routing_catalog/default                                                   |
      | listPackGlossaryContexts          | GET    | /packs/qa/artifacts/glossary                                                                  |
      | getPackGlossaryContext            | GET    | /packs/qa/artifacts/glossary/spec-kitty-core                                                  |
      | getPackGlossaryTerm               | GET    | /packs/qa/artifacts/glossary/spec-kitty-core/terms/mission                                    |
      | registerPackDirective             | POST   | /packs/qa/artifacts/directive                                                                 |
      | putPackDirective                  | PUT    | /packs/qa/artifacts/directive/rehearse                                                        |
      | registerPackStyleguide            | POST   | /packs/qa/artifacts/styleguide                                                                |
      | putPackStyleguide                 | PUT    | /packs/qa/artifacts/styleguide/rehearse                                                       |
      | registerPackParadigm              | POST   | /packs/qa/artifacts/paradigm                                                                  |
      | putPackParadigm                   | PUT    | /packs/qa/artifacts/paradigm/rehearse                                                         |
      | registerPackToolguide             | POST   | /packs/qa/artifacts/toolguide                                                                 |
      | putPackToolguide                  | PUT    | /packs/qa/artifacts/toolguide/rehearse                                                        |
      | getPackMissionType                | GET    | /packs/qa/artifacts/mission_type/software-dev                                                 |
      | getPackMissionStep                | GET    | /packs/qa/artifacts/mission_type/software-dev/steps/implement                                 |
      | getPackMissionSkeleton            | GET    | /packs/qa/artifacts/mission_type/software-dev/skeletons/spec.md                               |
      | getPackArtifact                   | GET    | /packs/qa/artifacts/directive/rehearse                                                        |
      | deletePackArtifact                | DELETE | /packs/qa/artifacts/directive/rehearse                                                        |
      | listArtifactReferences            | GET    | /packs/qa/artifacts/directive/rehearse/references                                             |
      | createActivation                  | POST   | /activations                                                                                  |
      | listActivations                   | GET    | /activations                                                                                  |
      | getActivation                     | GET    | /activations/01ARWG13C000000000000000AC                                                       |
      | replaceActivation                 | PUT    | /activations/01ARWG13C000000000000000AC                                                       |
      | deleteActivation                  | DELETE | /activations/01ARWG13C000000000000000AC                                                       |
      | listActivationPacks               | GET    | /activations/01ARWG13C000000000000000AC/packs                                                 |
      | selectActivationArtifact          | PUT    | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                         |
      | unselectActivationArtifact        | DELETE | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                         |
      | deactivateActivationArtifact      | PUT    | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                         |
      | reactivateActivationArtifact      | DELETE | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                         |
      | applyActivationPreset             | PUT    | /activations/01ARWG13C000000000000000AC/presets/strict                                        |
      | listEffectiveArtifacts            | GET    | /activations/01ARWG13C000000000000000AC/artifacts                                             |
      | getEffectiveAgentProfile          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/agent_profile/rehearse                      |
      | listEffectiveAssets               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset                                       |
      | getEffectiveAsset                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo                                  |
      | getEffectiveAssetPayload          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo/payload                          |
      | listEffectiveSkills               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill                                       |
      | getEffectiveSkill                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill/land-pr                               |
      | listEffectiveRoutingCatalogs      | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog                             |
      | getEffectiveRoutingCatalog        | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog/default                     |
      | listEffectiveGlossaryContexts     | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary                                    |
      | getEffectiveGlossaryContext       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core                    |
      | getEffectiveGlossaryTerm          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core/terms/mission      |
      | getEffectiveMissionType           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev                   |
      | getEffectiveMissionStep           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/steps/implement   |
      | getEffectiveMissionSkeleton       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/skeletons/spec.md |
      | getEffectiveArtifact              | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse                          |
      | listEffectiveArtifactReferences   | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse/references               |
      | getActivationSkippedReport        | GET    | /activations/01ARWG13C000000000000000AC/skipped                                               |
      | getActivationTensions             | GET    | /activations/01ARWG13C000000000000000AC/tensions                                              |
      | listActivationVocabularyTerms     | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/terms                                      |
      | getActivationVocabularyContextive | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/contextive                                 |
      | listActivationVocabularyTaboos    | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/taboos                                     |
      | getEffectiveGraph                 | GET    | /activations/01ARWG13C000000000000000AC/graph                                                 |
      | getEffectiveConsultationContext   | GET    | /activations/01ARWG13C000000000000000AC/context                                               |
      | getEffectiveActionContext         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/context  |
      | getEffectiveStepPrompt            | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/prompt   |
      | selectAgentProfile                | GET    | /activations/01ARWG13C000000000000000AC/roles/reviewer/profile-selection                      |
      | selectAgentProfileForStep         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/review/profile-selection |
      | getModelRecommendation            | GET    | /activations/01ARWG13C000000000000000AC/task-types/design/model-recommendation?agentProfile=java-jenny |

  Scenario Outline: <operation> with an Origin header is a 403 even with the right token
    When I <method> "<path>" with the header "Origin": "https://evil.example"
    Then the response status is 403
    And the problem has no code
    And the response has no "WWW-Authenticate" header

    Examples:
      | operation                         | method | path                                                                                          |
      | getApiRoot                        | GET    | /                                                                                             |
      | getServiceInfo                    | GET    | /info                                                                                         |
      | getOpenApiDocument                | GET    | /openapi.yaml                                                                                 |
      | getOffering                       | GET    | /offering                                                                                     |
      | getKindTaxonomy                   | GET    | /offering/kinds                                                                               |
      | registerPackFromSource            | POST   | /packs                                                                                        |
      | registerPackFromArchive           | PUT    | /packs/qa                                                                                     |
      | getPack                           | GET    | /packs/qa                                                                                     |
      | getPackDocument                   | GET    | /packs/qa/doc                                                                                 |
      | listPackPresets                   | GET    | /packs/qa/presets                                                                             |
      | getPackPreset                     | GET    | /packs/qa/presets/team                                                                        |
      | getPackRegistration               | GET    | /pack-registrations/01ARWG13C000000000000000RG                                                |
      | putPackRelationship               | PUT    | /packs/qa/relationships                                                                       |
      | deletePackRelationship            | DELETE | /packs/qa/relationships                                                                       |
      | deletePack                        | DELETE | /packs/qa                                                                                     |
      | listPackArtifacts                 | GET    | /packs/qa/artifacts                                                                           |
      | getPackAgentProfile               | GET    | /packs/qa/artifacts/agent_profile/rehearse                                                    |
      | listPackAssets                    | GET    | /packs/qa/artifacts/asset                                                                     |
      | getPackAsset                      | GET    | /packs/qa/artifacts/asset/logo                                                                |
      | getPackAssetPayload               | GET    | /packs/qa/artifacts/asset/logo/payload                                                        |
      | listPackSkills                    | GET    | /packs/qa/artifacts/skill                                                                     |
      | getPackSkill                      | GET    | /packs/qa/artifacts/skill/land-pr                                                             |
      | listPackRoutingCatalogs           | GET    | /packs/qa/artifacts/routing_catalog                                                           |
      | getPackRoutingCatalog             | GET    | /packs/qa/artifacts/routing_catalog/default                                                   |
      | listPackGlossaryContexts          | GET    | /packs/qa/artifacts/glossary                                                                  |
      | getPackGlossaryContext            | GET    | /packs/qa/artifacts/glossary/spec-kitty-core                                                  |
      | getPackGlossaryTerm               | GET    | /packs/qa/artifacts/glossary/spec-kitty-core/terms/mission                                    |
      | registerPackDirective             | POST   | /packs/qa/artifacts/directive                                                                 |
      | putPackDirective                  | PUT    | /packs/qa/artifacts/directive/rehearse                                                        |
      | registerPackStyleguide            | POST   | /packs/qa/artifacts/styleguide                                                                |
      | putPackStyleguide                 | PUT    | /packs/qa/artifacts/styleguide/rehearse                                                       |
      | registerPackParadigm              | POST   | /packs/qa/artifacts/paradigm                                                                  |
      | putPackParadigm                   | PUT    | /packs/qa/artifacts/paradigm/rehearse                                                         |
      | registerPackToolguide             | POST   | /packs/qa/artifacts/toolguide                                                                 |
      | putPackToolguide                  | PUT    | /packs/qa/artifacts/toolguide/rehearse                                                        |
      | getPackMissionType                | GET    | /packs/qa/artifacts/mission_type/software-dev                                                 |
      | getPackMissionStep                | GET    | /packs/qa/artifacts/mission_type/software-dev/steps/implement                                 |
      | getPackMissionSkeleton            | GET    | /packs/qa/artifacts/mission_type/software-dev/skeletons/spec.md                               |
      | getPackArtifact                   | GET    | /packs/qa/artifacts/directive/rehearse                                                        |
      | deletePackArtifact                | DELETE | /packs/qa/artifacts/directive/rehearse                                                        |
      | listArtifactReferences            | GET    | /packs/qa/artifacts/directive/rehearse/references                                             |
      | createActivation                  | POST   | /activations                                                                                  |
      | listActivations                   | GET    | /activations                                                                                  |
      | getActivation                     | GET    | /activations/01ARWG13C000000000000000AC                                                       |
      | replaceActivation                 | PUT    | /activations/01ARWG13C000000000000000AC                                                       |
      | deleteActivation                  | DELETE | /activations/01ARWG13C000000000000000AC                                                       |
      | listActivationPacks               | GET    | /activations/01ARWG13C000000000000000AC/packs                                                 |
      | selectActivationArtifact          | PUT    | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                         |
      | unselectActivationArtifact        | DELETE | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                         |
      | deactivateActivationArtifact      | PUT    | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                         |
      | reactivateActivationArtifact      | DELETE | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                         |
      | applyActivationPreset             | PUT    | /activations/01ARWG13C000000000000000AC/presets/strict                                        |
      | listEffectiveArtifacts            | GET    | /activations/01ARWG13C000000000000000AC/artifacts                                             |
      | getEffectiveAgentProfile          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/agent_profile/rehearse                      |
      | listEffectiveAssets               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset                                       |
      | getEffectiveAsset                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo                                  |
      | getEffectiveAssetPayload          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo/payload                          |
      | listEffectiveSkills               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill                                       |
      | getEffectiveSkill                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill/land-pr                               |
      | listEffectiveRoutingCatalogs      | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog                             |
      | getEffectiveRoutingCatalog        | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog/default                     |
      | listEffectiveGlossaryContexts     | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary                                    |
      | getEffectiveGlossaryContext       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core                    |
      | getEffectiveGlossaryTerm          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core/terms/mission      |
      | getEffectiveMissionType           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev                   |
      | getEffectiveMissionStep           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/steps/implement   |
      | getEffectiveMissionSkeleton       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/skeletons/spec.md |
      | getEffectiveArtifact              | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse                          |
      | listEffectiveArtifactReferences   | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse/references               |
      | getActivationSkippedReport        | GET    | /activations/01ARWG13C000000000000000AC/skipped                                               |
      | getActivationTensions             | GET    | /activations/01ARWG13C000000000000000AC/tensions                                              |
      | listActivationVocabularyTerms     | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/terms                                      |
      | getActivationVocabularyContextive | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/contextive                                 |
      | listActivationVocabularyTaboos    | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/taboos                                     |
      | getEffectiveGraph                 | GET    | /activations/01ARWG13C000000000000000AC/graph                                                 |
      | getEffectiveConsultationContext   | GET    | /activations/01ARWG13C000000000000000AC/context                                               |
      | getEffectiveActionContext         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/context  |
      | getEffectiveStepPrompt            | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/prompt   |
      | selectAgentProfile                | GET    | /activations/01ARWG13C000000000000000AC/roles/reviewer/profile-selection                      |
      | selectAgentProfileForStep         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/review/profile-selection |
      | getModelRecommendation            | GET    | /activations/01ARWG13C000000000000000AC/task-types/design/model-recommendation?agentProfile=java-jenny |

  Scenario Outline: <operation> with a token that lacks its scope <scope> is a 403 scope_missing
    The scope comes from the method and the path alone (ADR-0087), so the path values here name nothing the service
    holds and the refusal still comes first. Each token is one of the suite's scoped tokens that does not hold the scope.
    When I <method> "<path>" with the token "<token>"
    Then the response status is 403
    And the problem code is "scope_missing"
    And the response asks for the scope "<scope>"
    And the response has no "Charter-Source-Fingerprint" header

    Examples:
      | operation                         | method | path                                                                                                   | token     | scope              |
      | getOffering                       | GET    | /offering                                                                                              | modifier  | offering:read      |
      | getKindTaxonomy                   | GET    | /offering/kinds                                                                                        | modifier  | offering:read      |
      | registerPackFromSource            | POST   | /packs                                                                                                 | reader    | offering:publish   |
      | registerPackFromArchive           | PUT    | /packs/qa                                                                                              | reader    | offering:publish   |
      | getPack                           | GET    | /packs/qa                                                                                              | modifier  | offering:read      |
      | getPackDocument                   | GET    | /packs/qa/doc                                                                                          | modifier  | offering:read      |
      | listPackPresets                   | GET    | /packs/qa/presets                                                                                      | modifier  | offering:read      |
      | getPackPreset                     | GET    | /packs/qa/presets/team                                                                                 | modifier  | offering:read      |
      | getPackRegistration               | GET    | /pack-registrations/01ARWG13C000000000000000RG                                                         | reader    | offering:publish   |
      | putPackRelationship               | PUT    | /packs/qa/relationships                                                                                | reader    | offering:publish   |
      | deletePackRelationship            | DELETE | /packs/qa/relationships                                                                                | reader    | offering:publish   |
      | deletePack                        | DELETE | /packs/qa                                                                                              | reader    | offering:publish   |
      | listPackArtifacts                 | GET    | /packs/qa/artifacts                                                                                    | modifier  | offering:read      |
      | getPackAgentProfile               | GET    | /packs/qa/artifacts/agent_profile/rehearse                                                             | modifier  | offering:read      |
      | listPackAssets                    | GET    | /packs/qa/artifacts/asset                                                                              | modifier  | offering:read      |
      | getPackAsset                      | GET    | /packs/qa/artifacts/asset/logo                                                                         | modifier  | offering:read      |
      | getPackAssetPayload               | GET    | /packs/qa/artifacts/asset/logo/payload                                                                 | modifier  | offering:read      |
      | listPackSkills                    | GET    | /packs/qa/artifacts/skill                                                                              | modifier  | offering:read      |
      | getPackSkill                      | GET    | /packs/qa/artifacts/skill/land-pr                                                                      | modifier  | offering:read      |
      | listPackRoutingCatalogs           | GET    | /packs/qa/artifacts/routing_catalog                                                                    | modifier  | offering:read      |
      | getPackRoutingCatalog             | GET    | /packs/qa/artifacts/routing_catalog/default                                                            | modifier  | offering:read      |
      | listPackGlossaryContexts          | GET    | /packs/qa/artifacts/glossary                                                                           | modifier  | offering:read      |
      | getPackGlossaryContext            | GET    | /packs/qa/artifacts/glossary/spec-kitty-core                                                           | modifier  | offering:read      |
      | getPackGlossaryTerm               | GET    | /packs/qa/artifacts/glossary/spec-kitty-core/terms/mission                                             | modifier  | offering:read      |
      | registerPackDirective             | POST   | /packs/qa/artifacts/directive                                                                          | reader    | offering:publish   |
      | putPackDirective                  | PUT    | /packs/qa/artifacts/directive/rehearse                                                                 | reader    | offering:publish   |
      | registerPackStyleguide            | POST   | /packs/qa/artifacts/styleguide                                                                         | reader    | offering:publish   |
      | putPackStyleguide                 | PUT    | /packs/qa/artifacts/styleguide/rehearse                                                                | reader    | offering:publish   |
      | registerPackParadigm              | POST   | /packs/qa/artifacts/paradigm                                                                           | reader    | offering:publish   |
      | putPackParadigm                   | PUT    | /packs/qa/artifacts/paradigm/rehearse                                                                  | reader    | offering:publish   |
      | registerPackToolguide             | POST   | /packs/qa/artifacts/toolguide                                                                          | reader    | offering:publish   |
      | putPackToolguide                  | PUT    | /packs/qa/artifacts/toolguide/rehearse                                                                 | reader    | offering:publish   |
      | getPackMissionType                | GET    | /packs/qa/artifacts/mission_type/software-dev                                                          | modifier  | offering:read      |
      | getPackMissionStep                | GET    | /packs/qa/artifacts/mission_type/software-dev/steps/implement                                          | modifier  | offering:read      |
      | getPackMissionSkeleton            | GET    | /packs/qa/artifacts/mission_type/software-dev/skeletons/spec.md                                        | modifier  | offering:read      |
      | getPackArtifact                   | GET    | /packs/qa/artifacts/directive/rehearse                                                                 | modifier  | offering:read      |
      | deletePackArtifact                | DELETE | /packs/qa/artifacts/directive/rehearse                                                                 | reader    | offering:publish   |
      | listArtifactReferences            | GET    | /packs/qa/artifacts/directive/rehearse/references                                                      | modifier  | offering:read      |
      | createActivation                  | POST   | /activations                                                                                           | modifier  | activation:compose |
      | listActivations                   | GET    | /activations                                                                                           | publisher | activation:read    |
      | getActivation                     | GET    | /activations/01ARWG13C000000000000000AC                                                                | publisher | activation:read    |
      | replaceActivation                 | PUT    | /activations/01ARWG13C000000000000000AC                                                                | modifier  | activation:compose |
      | deleteActivation                  | DELETE | /activations/01ARWG13C000000000000000AC                                                                | modifier  | activation:compose |
      | listActivationPacks               | GET    | /activations/01ARWG13C000000000000000AC/packs                                                          | publisher | activation:read    |
      | selectActivationArtifact          | PUT    | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                                  | composer  | activation:modify  |
      | unselectActivationArtifact        | DELETE | /activations/01ARWG13C000000000000000AC/selections/directive/rehearse                                  | modifier  | activation:compose |
      | deactivateActivationArtifact      | PUT    | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                                  | modifier  | activation:compose |
      | reactivateActivationArtifact      | DELETE | /activations/01ARWG13C000000000000000AC/exclusions/directive/rehearse                                  | modifier  | activation:compose |
      | applyActivationPreset             | PUT    | /activations/01ARWG13C000000000000000AC/presets/strict                                                 | composer  | activation:modify  |
      | listEffectiveArtifacts            | GET    | /activations/01ARWG13C000000000000000AC/artifacts                                                      | publisher | activation:read    |
      | getEffectiveAgentProfile          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/agent_profile/rehearse                               | publisher | activation:read    |
      | listEffectiveAssets               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset                                                | publisher | activation:read    |
      | getEffectiveAsset                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo                                           | publisher | activation:read    |
      | getEffectiveAssetPayload          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/asset/logo/payload                                   | publisher | activation:read    |
      | listEffectiveSkills               | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill                                                | publisher | activation:read    |
      | getEffectiveSkill                 | GET    | /activations/01ARWG13C000000000000000AC/artifacts/skill/land-pr                                        | publisher | activation:read    |
      | listEffectiveRoutingCatalogs      | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog                                      | publisher | activation:read    |
      | getEffectiveRoutingCatalog        | GET    | /activations/01ARWG13C000000000000000AC/artifacts/routing_catalog/default                              | publisher | activation:read    |
      | listEffectiveGlossaryContexts     | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary                                             | publisher | activation:read    |
      | getEffectiveGlossaryContext       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core                             | publisher | activation:read    |
      | getEffectiveGlossaryTerm          | GET    | /activations/01ARWG13C000000000000000AC/artifacts/glossary/spec-kitty-core/terms/mission               | publisher | activation:read    |
      | getEffectiveMissionType           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev                            | publisher | activation:read    |
      | getEffectiveMissionStep           | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/steps/implement            | publisher | activation:read    |
      | getEffectiveMissionSkeleton       | GET    | /activations/01ARWG13C000000000000000AC/artifacts/mission_type/software-dev/skeletons/spec.md          | publisher | activation:read    |
      | getEffectiveArtifact              | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse                                   | publisher | activation:read    |
      | listEffectiveArtifactReferences   | GET    | /activations/01ARWG13C000000000000000AC/artifacts/directive/rehearse/references                        | publisher | activation:read    |
      | getActivationSkippedReport        | GET    | /activations/01ARWG13C000000000000000AC/skipped                                                        | publisher | activation:read    |
      | getActivationTensions             | GET    | /activations/01ARWG13C000000000000000AC/tensions                                                       | publisher | activation:read    |
      | listActivationVocabularyTerms     | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/terms                                               | publisher | activation:read    |
      | getActivationVocabularyContextive | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/contextive                                          | publisher | activation:read    |
      | listActivationVocabularyTaboos    | GET    | /activations/01ARWG13C000000000000000AC/vocabulary/taboos                                              | publisher | activation:read    |
      | getEffectiveGraph                 | GET    | /activations/01ARWG13C000000000000000AC/graph                                                          | publisher | activation:read    |
      | getEffectiveConsultationContext   | GET    | /activations/01ARWG13C000000000000000AC/context                                                        | publisher | activation:read    |
      | getEffectiveActionContext         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/context           | publisher | activation:read    |
      | getEffectiveStepPrompt            | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/implement/prompt            | publisher | activation:read    |
      | selectAgentProfile                | GET    | /activations/01ARWG13C000000000000000AC/roles/reviewer/profile-selection                               | publisher | activation:read    |
      | selectAgentProfileForStep         | GET    | /activations/01ARWG13C000000000000000AC/mission-types/software-dev/actions/review/profile-selection    | publisher | activation:read    |
      | getModelRecommendation            | GET    | /activations/01ARWG13C000000000000000AC/task-types/design/model-recommendation?agentProfile=java-jenny | publisher | activation:read    |
