---
title: "Journey 13: One project, three activities, one activation"
description: A project that analyses COBOL, implements Java and writes a book chapter adopts its guidance once; each actor states its activity and learns what applies and what to weigh.
doc_status: active
updated: 2026-12-13T00:00:00Z
type: Context
kind: Explanation
related:
  - context/conceptual-model
  - context/user-journeys/12-a-mission-walk-under-one-activation
audience:
  - profile: contract-consumer
    guidance_text: Read this for how a client asks one activation for the guidance that applies to the work it is doing now.
  - profile: governance-lead
    guidance_text: Read this for why a project adopts its guidance once, whatever activities it holds.
---

# Journey 13: One project, three activities, one activation

## Persona and goal

A team migrates a COBOL system to Java and writes a book chapter about the migration. It is one
undertaking with three activities. The team wants to adopt its guidance once, and have each actor
learn what applies to the work it is doing at that moment: the COBOL specialist analyzing, the Java
specialist implementing, the Architect reviewing, and the editorial specialist drafting and revising
the chapter. Each actor wants the reasoning behind the guidance, so it can weigh it, not only a rule
to follow. It also wants to see what does not apply, and why.

This is the demonstration the I-1 authorization asks for (I-1 specification §5). It is about useful
information and legitimate discretion, not about storage and retrieval.

## Concepts used

- [Active charter](/context/conceptual-model/): the activation adopts the guidance, and states the
  project's established facts: `medium: [human-facing-text, source-code]` and `language: [cobol, java]`.
- Facets and applicability (I-1): an artifact names the facet values it pertains to; a read states its
  environment with `env=<facet>:<value>`; each item in force is marked applicable, inapplicable or
  undetermined, and stays in force either way.
- Considerations (I-1): forces, benefits, disadvantages, mitigations, qualifications, contraindications
  and alternatives, served with their basis and source, unevaluated.
- Explicit allowances (I-1): a directive's allowances are unspecified, none declared or specified.
- [Profile selection](/context/conceptual-model/#selection-order): an inapplicable profile is never
  proposed, and is listed as considered.

## Steps

1. The project adopts the example packs `book-facets` (the facets) and `book-project` (the guidance)
   in one activation, with its established facts. It never writes the activation again.
2. The COBOL specialist analyses the code:
   `env=activity:analysis&env=language:cobol&env=medium:source-code`. The COBOL characterization
   tactic applies. The Java styleguide is reported inapplicable, with the deciding fact: `language` is
   `cobol`, stated by the request. `DIRECTIVE_047`, Audience-Oriented Writing, is inapplicable too:
   the medium is source code. For the implementer role the service proposes the COBOL specialist and
   lists the Java specialist as considered and inapplicable.
3. The Java specialist implements:
   `env=activity:implementation&env=language:java&env=medium:source-code`. The language marks
   reverse. `DIRECTIVE_034`, Test-First Development, applies, because the medium is source code.
   `avoid-gold-plating` states no condition: its typical activities are a qualification it serves, not
   a boundary. The activation is the same: the request's facts refine the established ones.
4. The Architect reviews: `env=activity:review`, stating no language or medium. Both are
   established, so everything with a condition applies except `BOOK_LISTINGS`, which is for drafting
   and revising the chapter; the rest is unconditioned. `DIRECTIVE_034` carries a qualification for
   review: it is the standard a change is checked against, not a duty on the reviewer to work
   test-first. `easy-to-change` states no condition, and its contraindication `ci-legacy` says that
   some legacy systems cannot be made nimble overnight and names the strangler and facade patterns.
   The reviewer weighs them; the service gives no verdict.
5. The editorial specialist drafts the chapter (`env=activity:drafting&env=medium:human-facing-text`)
   and revises it (`env=activity:revision&env=medium:human-facing-text`). The COBOL tactic and the Java
   styleguide pertain to source code, so they are inapplicable to the chapter's text, with the
   deciding fact. `DIRECTIVE_047` applies: its one condition is the medium human-facing text. Its
   forces, disadvantages, mitigations and qualifications are served, so the writer can weigh
   segmenting the audience into personas. `DIRECTIVE_034` is required, and is reported inapplicable to
   the chapter's text, with the deciding fact: the medium is human-facing text. It stays in force:
   inapplicable is not exempt. `BOOK_LISTINGS`, a charter-authored directive for the chapter's code
   listings, applies now too and shows the two allowances its author specifies.
6. Throughout, the three states of a directive's allowances are served apart. `BOOK_LISTINGS`
   specifies two. `DIRECTIVE_050`, Credential Handling Discipline, as Open-Packs publishes it, says
   nothing of allowances: they read "unspecified", which is neither a grant nor a declaration that none
   exists. `BOOK_FIXTURE_NO_ALLOWANCE`, a charter test fixture that is not Open-Packs content, declares
   that it grants none: its allowances read "none declared", with its note that this says nothing of
   what a governing authority may authorize.
7. Across all five reads the same twelve items are in force, with the same states and reasons, and
   the activation's revision does not change.

## Diagram

```mermaid
sequenceDiagram
    participant A as Actor (specialist or Architect)
    participant S as Charter service
    Note over S: one activation over book-facets and book-project, establishing<br/>medium [human-facing-text, source-code], language [cobol, java]
    A->>S: effective list, env=activity:analysis&env=language:cobol&env=medium:source-code
    S-->>A: 12 in force, COBOL tactic applies, Java styleguide inapplicable (language is cobol)
    A->>S: profile selection for implementer, same env
    S-->>A: cobol-colette, java-jules considered, inapplicable
    A->>S: effective list, env=activity:review
    A->>S: easy-to-change, include=considerations
    S-->>A: no condition, contraindication ci-legacy (strangler, facade)
    A->>S: DIRECTIVE_047, env=activity:drafting, include=considerations
    S-->>A: applicable, forces, disadvantages, mitigations, qualifications
    A->>S: activation
    S-->>A: same revision
```

## Service operations

| Operation | Status | Source |
| --- | --- | --- |
| Establish facts on an activation | exists | `ActivationConfig.environment` |
| Read the effective list and an item in a stated environment | exists | `env` on the effective reads |
| Serve considerations and allowances | exists | `include=considerations` on the effective item read |
| Propose a profile for a role in a stated environment | exists | `GET /activations/{id}/roles/{role}/profile-selection` |

## Today

Core has no facets or applicability: a project that holds several activities either adopts all its
guidance and reads all of it every time, or keeps several charters. Considerations exist only as
prose in Open-Packs artifacts and in the practice sources they quote.

## Open points

- The specification's overrider, an implementation-only styleguide that replaces a general one
  (L22), is not in the example yet. It joins once conditional overrides land.
- The specification sketches two facet packs (activity and medium; language). The example has one,
  `book-facets`, because the Open-Packs file it copies declares all three facets.
- The copies in `book-project` follow Open-Packs main at `7bb23fb`, where pull request #394 merged
  with the Architect's ruling on conditions: a condition marks an actual boundary, and typical
  activities are qualifications. They are not kept in sync.

## Scenarios

[Journey 13 contract scenarios](https://github.com/spec-kitty/spec-kitty-charter/blob/main/contracts/charter/scenarios/journeys/journey-13-one-project-three-activities.feature).
The script `scripts/usability/book-project-demo.sh` walks the same reads against a built jar.
