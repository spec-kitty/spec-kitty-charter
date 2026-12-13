---
audience: project
maintainers:
- '@spec-kitty/core'
---
# Book-project example pack

A project pack for one undertaking with three activities: analysing an existing COBOL system, implementing its Java
replacement, and writing a book chapter about the migration (I-1 specification §5). It depends on the `book-facets`
example pack, which declares the facets `activity`, `medium` and `language`, and on nothing else. Journey 13
(`contracts/charter/scenarios/journeys/journey-13-one-project-three-activities.feature`) and
`scripts/usability/book-project-demo.sh` read it through one activation.

| Artifact | Conditioned on | Origin |
| --- | --- | --- |
| directive `DIRECTIVE_047` Audience-Oriented Writing | `medium` human-facing-text | copy |
| directive `BOOK_LISTINGS` Chapter Listings Come From The Repository, two allowances specified | `activity` drafting or revision | charter |
| directive `DIRECTIVE_034` Test-First Development, required | `medium` source-code or machine-output; a qualification on its reading in review | copy |
| directive `DIRECTIVE_050` Credential Handling Discipline | nothing; its allowances are unspecified | copy |
| directive `BOOK_FIXTURE_NO_ALLOWANCE`, a test fixture, its allowances none declared | nothing | charter |
| tactic `avoid-gold-plating` | nothing; its typical activities are a qualification | copy |
| tactic `easy-to-change` | nothing; its typical activities are a qualification | copy |
| tactic `safe-to-fail-experiment` | nothing; its typical activity is a qualification | copy |
| tactic `cobol-characterisation` | `language` cobol; `medium` source-code | charter |
| styleguide `java-migration-style` | `language` java; `medium` source-code | charter |
| agent profile `cobol-colette`, role implementer | `language` cobol | charter |
| agent profile `java-jules`, role implementer | `language` java | charter |

## Provenance

The six artefacts marked "copy", and `book-facets/facets.yaml` (a copy of Open-Packs' `packs/foundation/facets.yaml`),
are **labelled copies** of Open-Packs artefacts from spec-kitty-open-packs main at `7bb23fb`, where pull request #394
merged. Each file says so in its header. They are not authoritative and are not kept in sync: the Open-Packs artefacts
are. Example packs cannot depend on Open-Packs (ADR-0070), so the example carries copies. Where a copy states a condition, the only
change is the qualifier of its facet: `book-facets::medium`, the copies' own facet pack, in place of a bare `medium` or of
`foundation::medium`. The facet pack has a name of its own so that it never stands in for the real `foundation` pack.
The conditions follow the Architect's ruling on #394: a condition marks an actual boundary, and an artefact's typical
activities are a qualification, not a condition.

One facet pack holds the three facets, where the specification sketches two, because the Open-Packs file it copies
declares all three. The specification's conditional overrider (L22) is not in the example yet; it joins once
conditional overrides land.

The artifacts marked "charter" are authored in this repository for the example. They are not a copy of any
organization's pack. `BOOK_FIXTURE_NO_ALLOWANCE` is a test fixture: it stands for no real practice and exists so the
example shows a directive whose author declares that it grants no allowance, since the Open-Packs copies show only
specified and unspecified allowances.
