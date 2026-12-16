---
okf_version: "0.2"
title: Hypermedia (HATEOAS)
description: How charter API responses link to what a client can do next, through one closed Links component and documented relation names.
doc_status: draft
updated: 2026-12-15T00:00:00Z
type: Guide
kind: Reference
related:
  - development/rest-resource-conventions
  - development/http-status-codes
  - adr/0007-rest-hateoas-contract-of-record
  - adr/0004-public-api-returns-generated-dtos
  - adr/0019-packs-resource-model-and-hypermedia
  - adr/0020-offering-and-activations
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you add a response or a relation, so every response links the same way.
  - profile: contract-consumer
    guidance_text: Read this to navigate the API from its root by following links instead of building URLs.
  - profile: core-maintainer
    guidance_text: Read this for how the seam should discover operations from links.
---

# Hypermedia (HATEOAS)

> **Status:** in the contract for the read surface of `0.1.0`.
> [ADR-0007](/adr/0007-rest-hateoas-contract-of-record/) decision 4 chose a reusable `Links`
> component; [ADR-0019](/adr/0019-packs-resource-model-and-hypermedia/) gives its shape and the
> root resource, and [ADR-0020](/adr/0020-offering-and-activations/) the offering and activation
> relations. The contract holds `Links` and `Link`, and every JSON success answer carries a
> required `_links`: the root (`GET /`), the service info, the offering, a page of artifacts and
> its summaries, an artifact (as the item read and the writes answer it) and a registered
> relationship. The relations in the contract are marked so in the table below; the rest are
> still proposed.

## The principles

Following the hypermedia constraint of REST
([Fielding, section 5.1.5](https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm#sec_5_1_5))
and [HATEOAS](https://restfulapi.net/hateoas/):

- **One entry point.** A client knows one URL, the root `GET /api/v1/`, and discovers everything
  else.
- **Links say what can be done next.** A response carries links to related resources and to the
  actions available on it.
- **The server owns URLs.** A client follows a link by its relation name; it never builds a path
  from parts. The server can move a resource without breaking a client that follows links.
- **Availability is a link.** A link is present only when its action is available to this client
  now. A missing `distribute` link means the pack cannot be distributed, without a separate flag.

## The shape in this contract

- **One component.** Every success schema has a required `_links` property that references one
  reusable `Links` schema. `Problem` and `CharterRefusal` carry no links. Response DTOs stay
  closed (`additionalProperties: false`, [ADR-0004](/adr/0004-public-api-returns-generated-dtos/));
  the `Links` component is the only place hypermedia lives.
- **A map with open keys and a closed link object.** `_links` maps a relation name to a link
  object. The keys are open, so a new relation is additive; the link object is closed:

  | Field | Required | Meaning |
  |---|---|---|
  | `href` | Yes | An absolute path that includes the server prefix, for example `/api/v1/packs/01M4P01D5TWB5FKZGNNQG3943R`, or an RFC 6570 template of one |
  | `templated` | No | `true` when `href` is an [RFC 6570](https://www.rfc-editor.org/rfc/rfc6570) template |
  | `method` | No | The method to use when it is not `GET`, for example `POST` for `refresh` |
  | `title` | No | A human-readable label; never parsed |

- **How the open keys are checked.** The closure checker reports a map as an open response
  position; `_links` is its one exemption, pinned by a fixture. Three lint rules
  (`contracts/lint/README.md`) require `_links` on every JSON success schema, an example with
  `_links` on every JSON success response, and every relation key of those examples to be in the
  table below; a unit test fails when the rule's list and this table differ. The contract
  scenarios check every answer at run time: its `self`, that every link resolves to an operation
  of the contract, the `Location` of a 201, and every relation key against this table. A client
  ignores a relation it does not know.
- **Example** (in the contract), one entry of the offering, `GET /api/v1/offering`. It links to its pack's
  artifacts and has no `self`, because `GET /packs/{packId}` is not built:

  ```json
  {
    "packId": "qa",
    "level": "org",
    "name": "QA house rules",
    "version": "1.2.0",
    "_links": {
      "artifacts": { "href": "/api/v1/packs/qa/artifacts" }
    }
  }
  ```

- **Example** (proposed), one pack, once `GET /packs/{packId}` is built:

  ```json
  {
    "packId": "01M4P01D5TWB5FKZGNNQG3943R",
    "name": "spec-kitty-internal",
    "level": "org",
    "_links": {
      "self": { "href": "/api/v1/packs/01M4P01D5TWB5FKZGNNQG3943R" },
      "collection": { "href": "/api/v1/packs" },
      "artifacts": { "href": "/api/v1/packs/01M4P01D5TWB5FKZGNNQG3943R/artifacts{?kind}", "templated": true },
      "graph": { "href": "/api/v1/packs/01M4P01D5TWB5FKZGNNQG3943R/graph" }
    }
  }
  ```

- **Templated links** carry parameters: an action's `context` link is
  `/api/v1/offering/mission-types/software-dev/actions/implement/context{?depth}`.
- **One link, one action.** A link has one `method`. A resource that takes `PUT` and `DELETE` gets
  two relations, such as `exclude` and `include`.
- **Paging** uses the shared `PageInfo` plus `first` and `next` links; a `next` link is absent
  on the last page. `prev` is not written yet.

## Relation names

Use an [IANA registered relation](https://www.iana.org/assignments/link-relations/link-relations.xhtml)
when one fits: `self`, `collection`, `item`, `up`, `first`, `prev`, `next`, `last`, `edit`.
Otherwise use a charter relation: lowercase, hyphenated, documented in this table before it is
used. A read that is not a child of the resource it hangs off names that resource with its own relation instead
of `up`: the vocabulary reads of an activation link `activation`, as
[ADR-0076](/adr/0076-the-activation-vocabulary-reads-and-projections/) decisions 5 and 7 rule.

| Relation | Points to | Method | On | Status |
|---|---|---|---|---|
| `self` | The resource itself | `GET` | Every success response whose URI has a `GET`: the root, the info, the offering, the kind taxonomy, a page of artifacts, an artifact summary, an artifact (also as a write answers it), a mission type's step and skeleton. Not on a registered relationship, whose path has no `GET` | In the contract |
| `collection` | The collection the resource belongs to | `GET` | An artifact: the pack's artifacts of its kind (`…/packs/{packId}/artifacts?kind=<kind>`; for an asset, a skill or a glossary context, the pack's list of that kind `…/packs/{packId}/artifacts/asset`, `…/artifacts/skill` or `…/artifacts/glossary`); an effective mission type read: the activation's effective artifacts of its kind (`…/activations/{activationId}/artifacts?kind=<kind>`); an effective asset, skill or glossary context read (`getEffectiveAsset`, `getEffectiveSkill`, `getEffectiveGlossaryContext`): the activation's list of that kind (`…/activations/{activationId}/artifacts/asset`, `…/artifacts/skill` or `…/artifacts/glossary`); an activation read and each entry of the list of activations (`listActivations`): the list, `…/activations`; a pack, once packs are read | In the contract (on an artifact, on the effective reads named here and on an activation and its list entries) |
| `item` | One member of a collection | `GET` | A listing item: pack, artifact | Proposed |
| `up` | The parent resource | `GET` | An artifact (its pack); a glossary term (`getPackGlossaryTerm`): its context; a glossary term under an activation (`getEffectiveGlossaryTerm`): its context under the activation; an effective artifact read, an effective agent profile read, an activation change, the activation's asset, skill and glossary context lists and reads (`listEffectiveAssets`, `getEffectiveAsset`, `listEffectiveSkills`, `getEffectiveSkill`, `listEffectiveGlossaryContexts`, `getEffectiveGlossaryContext`) and the effective references read (`listEffectiveArtifactReferences`): their activation. The effective mission reads (`getEffectiveMissionType`, `getEffectiveMissionStep`, `getEffectiveMissionSkeleton`) carry no `up`, deliberately: their `collection` or `mission-type` leads back | In the contract on a glossary term, the effective artifact read, the effective agent profile read, an activation change and the effective asset, skill, glossary and references reads; proposed on an artifact |
| `first` | The first page of a paged list: the same request without its page cursor ([IANA](https://www.iana.org/assignments/link-relations/link-relations.xhtml)) | `GET` | A page | In the contract |
| `next` | The next page of a paged list ([IANA](https://www.iana.org/assignments/link-relations/link-relations.xhtml)) | `GET` | A page that is not the last; absent on the last | In the contract |
| `info` | `/api/v1/info` | `GET` | Root | In the contract |
| `service-desc` | The contract document, `/api/v1/openapi.yaml` ([RFC 8631](https://www.rfc-editor.org/rfc/rfc8631)) | `GET` | Root; the service info | In the contract |
| `packs` | The root: the registered packs, `/api/v1/packs`; an activation: its closure, `…/activations/{activationId}/packs` (`listActivationPacks`) | `GET` | Root; an activation | In the contract on an activation; proposed on the root |
| `offering` | `/api/v1/offering` | `GET` | Root; a pack in force; an activation; the kind taxonomy | In the contract on the root, on an activation and on the kind taxonomy; proposed on a pack in force ([ADR-0020](/adr/0020-offering-and-activations/)) |
| `pack` | `/api/v1/packs/{packId}` | `GET` | A registration status that succeeded: the pack it stored; a pack document read, a preset list and a preset: the pack they belong to | In the contract |
| `doc` | `/api/v1/packs/{packId}/doc` | `GET` | A pack that holds a document (`README.md`), and a registration's stored answer for such a pack; absent otherwise | In the contract |
| `register` | `/api/v1/packs` | `POST` | Pack collection, once registration is built | Proposed |
| `refresh` | `/api/v1/packs/refresh` | `POST` | Pack collection | Proposed |
| `artifacts` | `…/artifacts{?kind}` | `GET` | Root (templated, `/api/v1/packs/{packId}/artifacts{?kind}`); an offering pack; a registered relationship (its pack's artifacts); a pack; the offering; an activation (`/api/v1/activations/{activationId}/artifacts{?kind,state}`, templated); a kind of the kind taxonomy that the pack list serves (`/api/v1/packs/{packId}/artifacts?kind=<kind>`, templated by the pack) | In the contract on the root, an offering pack, a registered relationship, an activation and a kind of the kind taxonomy; proposed elsewhere |
| `graph` | `…/graph` | `GET` | A pack; the offering; an activation (`getEffectiveGraph`) | In the contract on an activation; proposed elsewhere |
| `presets` | `/api/v1/packs/{packId}/presets` | `GET` | A pack, and a registration's stored answer: the pack's preset list (`listPackPresets`), on every pack; the offering | In the contract on a pack; proposed on the offering |
| `resolution` | `/api/v1/packs/{packId}/resolution` | `GET` | A pack | Proposed ([ADR-0007](/adr/0007-rest-hateoas-contract-of-record/) decision 7) |
| `distribute` | `/api/v1/packs/{packId}/distributions` | `POST` | A pack that can be distributed | Proposed |
| `kinds` | `/api/v1/offering/kinds` (`getKindTaxonomy`) | `GET` | Root; the offering | In the contract |
| `mission-types` | `/api/v1/offering/mission-types` | `GET` | The offering | Proposed |
| `context` | `/api/v1/offering/mission-types/{missionType}/actions/{action}/context{?depth}` | `GET` | An action | Proposed |
| `activations` | `/api/v1/activations` | `POST` | Root. The same path answers `GET` with the list of activations (`listActivations`), which the root's link does not advertise (its method is the create's); an activation and each list entry link it as `collection` | In the contract |
| `edit` | The activation (`replaceActivation`) | `PUT` | An activation. No other answer carries an `edit` link, so neither an artifact's, a pack's nor a whole-pack registration is advertised by a link | In the contract on an activation |
| `delete` | The activation (`deleteActivation`) | `DELETE` | An activation | In the contract on an activation |
| `skipped` | `…/activations/{activationId}/skipped` | `GET` | An activation | In the contract on an activation |
| `tensions` | `…/activations/{activationId}/tensions` | `GET` | An activation: its tensions in force and the findings of the unreconciled ones (`getActivationTensions`, ADR-0045 decision 11) | In the contract on an activation |
| `effective-context` | `…/activations/{activationId}/mission-types/{missionType}/actions/{action}/context{?depth}` | `GET` | An activation (templated); an effective prompt: the action context of the same action | In the contract on an activation and an effective prompt |
| `consultation` | `…/activations/{activationId}/context{?missionType,action,agentProfile,consult*,env*,include*,depth}` | `GET` | An activation (templated): the consultation context, what applies with no mission stated ([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)) | In the contract on an activation |
| `not-listed` | The same consultation with `include=not_listed` added | `GET` | A consultation context (`getEffectiveConsultationContext`) that did not ask it: every artifact in force it does not list, with its standing ([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)) | In the contract on a consultation context |
| `prompt` | `…/activations/{activationId}/mission-types/{missionType}/actions/{action}/prompt` | `GET` | An effective action context: the effective prompt of the same action (`getEffectiveStepPrompt`), present exactly when the activation puts the mission type in force, since that read answers `409 mission_type_not_in_force` otherwise | In the contract |
| `profile-selection` | `…/activations/{activationId}/mission-types/{missionType}/actions/{action}/profile-selection` (`selectAgentProfileForStep`) | `GET` | An effective step read (`getEffectiveMissionStep`) and an effective action context: the profile selection of the same step under the activation, which answers what `selectAgentProfile` answers for the role the step names, or the fallback in force for a step that names none (FR-012 of slice G) | In the contract on an effective step read and an effective action context |
| `assets` | `…/activations/{activationId}/artifacts/asset` (`listEffectiveAssets`) | `GET` | An activation: the assets its closure holds. Not ADR-0019's path-addressed `/assets/{path}`, which is not built; a pack does not link its asset list | In the contract on an activation |
| `asset` | `…/activations/{activationId}/artifacts/asset/{artifactId}` (`getEffectiveAsset`) | `GET` | An activation (templated by the asset's id), so a guard runner (`asset:<id>`) reads an asset without building its path | In the contract on an activation |
| `skills` | `…/activations/{activationId}/artifacts/skill` (`listEffectiveSkills`) | `GET` | An activation: the skills its closure holds | In the contract on an activation |
| `routing-catalogs` | `…/activations/{activationId}/artifacts/routing_catalog` (`listEffectiveRoutingCatalogs`) | `GET` | An activation: the routing catalogs its closure holds ([ADR-0080](/adr/0080-the-routing-catalog-kind-and-the-model-recommendation/) decision 6) | Proposed (ADR-0080); in the contract once the catalog reads are built |
| `catalog` | `…/activations/{activationId}/artifacts/routing_catalog/{artifactId}` (`getEffectiveRoutingCatalog`) | `GET` | A model recommendation (`getModelRecommendation`): the catalog in force it ranked (ADR-0080 decision 8) | Proposed (ADR-0080); in the contract once the recommendation is built |
| `agent-profile` | `…/activations/{activationId}/artifacts/agent_profile/{artifactId}` (`getEffectiveAgentProfile`) | `GET` | A model recommendation: the effective profile whose `model` is its profile candidate (ADR-0080 decision 8) | Proposed (ADR-0080); in the contract once the recommendation is built |
| `step` | `…/activations/{activationId}/artifacts/mission_type/{missionTypeId}/steps/{stepId}` (`getEffectiveMissionStep`) | `GET` | A model recommendation asked for a step: the step whose `model_tier` it offered (ADR-0080 decision 8) | Proposed (ADR-0080); in the contract once the recommendation is built |
| `glossaries` | `…/activations/{activationId}/artifacts/glossary` (`listEffectiveGlossaryContexts`) | `GET` | An activation: the glossary contexts its closure holds | In the contract on an activation |
| `vocabulary-terms` | `…/activations/{activationId}/vocabulary/terms` (`listActivationVocabularyTerms`) | `GET` | An activation: the terms in force under it (ADR-0076 decision 9) | In the contract on an activation |
| `vocabulary-contextive` | `…/activations/{activationId}/vocabulary/contextive` (`getActivationVocabularyContextive`) | `GET` | An activation: the Contextive definitions file of its terms in force, answered as `application/yaml` | In the contract on an activation |
| `vocabulary-taboos` | `…/activations/{activationId}/vocabulary/taboos` (`listActivationVocabularyTaboos`) | `GET` | An activation: the words to avoid under it, each with the term to use instead | In the contract on an activation |
| `activation` | `…/activations/{activationId}` (`getActivation`) | `GET` | The activation's vocabulary reads (`listActivationVocabularyTerms`, `listActivationVocabularyTaboos`): the activation they are read under, which ADR-0076 decisions 5 and 7 name `activation`, not `up` | In the contract on the vocabulary reads |
| `effective-term` | `…/activations/{activationId}/artifacts/glossary/{contextId}/terms/{termId}` (`getEffectiveGlossaryTerm`) | `GET` | A term of `listActivationVocabularyTerms`, and a term entry of a profile's governance under an activation: its read under the same activation | In the contract on a term in force and on a term entry of `EffectiveGovernanceEntry` |
| `effective-glossary` | `…/activations/{activationId}/artifacts/glossary/{contextId}` (`getEffectiveGlossaryContext`) | `GET` | A term of `listActivationVocabularyTerms`: the read of its context under the same activation. It targets what `effective-artifact` targets for kind `glossary` | In the contract on a term in force |
| `term` | `…/packs/{packId}/artifacts/glossary/{contextId}/terms/{termId}` (`getPackGlossaryTerm`); under an activation `…/activations/{activationId}/artifacts/glossary/{contextId}/terms/{termId}` (`getEffectiveGlossaryTerm`) | `GET` | A glossary context (`getPackGlossaryContext`, and under an activation `getEffectiveGlossaryContext`, templated by the term's id): the read of one of its terms in the same tree, whose path mirrors the term's URN `term:<context-id>/<term-id>` | In the contract on a glossary context, in a pack and under an activation |
| `select`, `unselect` | `…/selections/{kind}/{artifactId}` | `PUT`, `DELETE` | An activation (`select` only, templated by kind and id); an effective artifact | In the contract on an activation (`select`); proposed on an effective artifact |
| `exclude`, `include` | `…/exclusions/{kind}/{artifactId}` | `PUT`, `DELETE` | An activation (`exclude` only, templated by kind and id); an effective artifact: `exclude` is absent on a required or locked one, `include` present only on an excluded one | In the contract on an activation (`exclude`); proposed on an effective artifact |
| `exclude-source`, `exclude-target` | `…/activations/{activationId}/exclusions/{kind}/{artifactId}` | `PUT` | An `unreconciled_tension` finding of the tensions read: the exclusion of the tension's source or target, concrete, present only when the exclusion write would accept that side (neither locked nor required on the floor, ruling G3); follow with the answer's revision as `If-Match` and an empty body | In the contract |
| `apply-preset` | `…/presets/{presetId}` | `PUT` | An activation (templated by the preset's id); an offered preset, seen from an activation | In the contract on an activation; proposed on an offered preset |
| `artifact` | `…/packs/{packId}/artifacts/{kind}/{artifactId}` | `GET` | A resolved reference: the pack-scoped read of the artifact it names; an effective artifact read, an effective agent profile read, and the `Artifact` envelope of `getEffectiveMissionType` (the winner's pack read); a glossary context or term under an activation (`getEffectiveGlossaryContext`, `getEffectiveGlossaryTerm`): its read in the winner's pack; an effective list item, an action context item and a governance entry of an effective agent profile read, for a kind the pack-scoped artifact routes serve; a substep's delegation candidate of a served kind, in a pack-scoped step read, when it is written bare or with the pack's own name and the pack holds it; an effective action context: its step in the pack of the step's place (`…/packs/{packId}/artifacts/mission_type/{missionTypeId}/steps/{stepId}`), by the one place rule of rule E16 as amended 2026-11-12 (the winner of the mission type when its version declares the step, else the winner of the step's action), so it answers the same step as `effective-artifact` | In the contract |
| `effective-artifact` | `…/activations/{activationId}/artifacts/{kind}/{artifactId}` | `GET` | An effective list item, an effective graph node, an action context item and a governance entry of an effective agent profile read, for a kind the pack-scoped artifact routes serve; an effective graph node of a step, an effective action context and an effective prompt: the step under the activation (`…/activations/{activationId}/artifacts/mission_type/{missionTypeId}/steps/{stepId}`); a substep's delegation candidate of a served kind in a step read under an activation, when the activation's closure holds it; an item of the activation's asset, skill and glossary context lists (`listEffectiveAssets`, `listEffectiveSkills`, `listEffectiveGlossaryContexts`); a reference of the effective references read (`listEffectiveArtifactReferences`) whose target the activation's closure holds; a candidate of a profile selection (`selectAgentProfile`, `selectAgentProfileForStep`): the profile's read under the activation | In the contract |
| `effective-source`, `effective-target` | `…/activations/{activationId}/artifacts/{kind}/{artifactId}` | `GET` | An `unreconciled_tension` finding of the tensions read: the read of the tension's source or target under the activation, always present | In the contract |
| `references` | `…/packs/{packId}/artifacts/{kind}/{artifactId}/references` | `GET` | An agent profile: the references its pack writes for it | In the contract on an agent profile |
| `payload` | `…/packs/{packId}/artifacts/asset/{artifactId}/payload`; under an activation, `…/activations/{activationId}/artifacts/asset/{artifactId}/payload` | `GET` | An asset (`getPackAsset`): its bytes, served with its own media type; an effective asset (`getEffectiveAsset`): the bytes of the copy the layer merge keeps | In the contract on an asset and an effective asset |
| `mission-type` | `…/artifacts/mission_type/{missionTypeId}` | `GET` | A step and a skeleton: the read of their mission type, under the same pack or activation | In the contract |
| `skeleton` | `…/artifacts/mission_type/{missionTypeId}/skeletons/{skeletonName}` | `GET` | An expected output artifact of a step whose `templatePath` names a stored skeleton of the type | In the contract |
| `enhances` | `…/activations/{activationId}/artifacts/agent_profile/{artifactId}` | `GET` | An effective agent profile read (`getEffectiveAgentProfile`) of a profile that enhances another agent profile: the read of the profile it enhances under the same activation, the first by id when it enhances several (R8, ruling D5); absent on every other profile | In the contract |

The pack document is linked as `doc`, not as the IANA `describedby`: the operator's ruling on the document read
names `doc` (#451), and `describedby` points at a description of a resource's *kind* (a schema), not at a
document the pack holds. The link is present exactly when the pack holds a `README.md`, so following it does not meet
`pack_document_not_found`.

## Anti-patterns

- **Clients building URLs** from ids instead of following a link.
- **Links only in headers** (`Link:`) for resources a client navigates; the body's `_links` is the
  contract.
- **Opening DTOs** (`additionalProperties: true`) to carry links.
- **Links that 404, or that point to a reserved operation.** A link is a promise; a reserved
  operation answers `501` and is never linked.
- **A link that advertises an action the client cannot take.**
- **An undocumented relation name.** Add it to the table above in the same change.
