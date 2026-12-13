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

The book project is an installation of its own: a config root holds `book-facets` and `book-project` and no other
example pack. Built-in's profiles name `DIRECTIVE_034` bare without holding it, so one offering that held built-in
and this pack would be refused for a cross-pack reference written bare, as it should be.

| Artifact | Conditioned on | Origin |
| --- | --- | --- |
| directive `DIRECTIVE_047` Audience-Oriented Writing | `medium` human-facing-text, `activity` drafting or revision | copy |
| directive `BOOK_LISTINGS` Chapter Listings Come From The Repository, two allowances specified | `activity` drafting or revision | charter |
| directive `DIRECTIVE_034` Test-First Development, required | `activity` implementation or review | copy |
| directive `DIRECTIVE_050` Credential Handling Discipline | nothing; its allowances are none declared | copy |
| tactic `avoid-gold-plating` | `activity` design, implementation or review | copy |
| tactic `easy-to-change` | `activity` design, design-review or review | copy |
| tactic `safe-to-fail-experiment` | `activity` exploration | copy |
| tactic `cobol-characterisation` | `language` cobol | charter |
| styleguide `java-migration-style` | `language` java | charter |
| agent profile `cobol-colette`, role implementer | `language` cobol | charter |
| agent profile `java-jules`, role implementer | `language` java | charter |

## Provenance

The six artefacts marked "copy", and `book-facets/facets.yaml` (a copy of Open-Packs' `packs/foundation/facets.yaml`),
are **labelled copies** of Open-Packs artefacts from spec-kitty-open-packs pull request #394 at `11efbb1`. Each file
says so in its header. They are not authoritative and are not kept in sync: the Open-Packs artefacts are. Example
packs cannot depend on Open-Packs (ADR-0070), so the example carries copies. The only change to a copy is the
qualifier of its facets: `book-facets::activity` and `book-facets::medium`, the copies' own facet pack, in place of a
bare `activity` or of `foundation::`. The facet pack has a name of its own so that it never stands in for the real
`foundation` pack. The applicability conditions are E3's derivations, awaiting the author's confirmation in
Open-Packs.

One facet pack holds the three facets, where the specification sketches two, because the Open-Packs file it copies
declares all three. The specification's conditional overrider (L22) is not in the example yet; it joins once
conditional overrides land.

The artifacts marked "charter" are authored in this repository for the example. They are not a copy of any
organization's pack.
