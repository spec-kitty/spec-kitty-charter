---
audience: project
maintainers:
- '@spec-kitty/core'
---
# Book-project example pack

A project pack for one undertaking with three activities: analysing an existing COBOL system, implementing its Java
replacement, and writing a book chapter about the migration (I-1 specification §5). It depends on the `foundation`
example pack, which declares the facets `activity`, `medium` and `language`, and on nothing else. Journey 13
(`contracts/charter/scenarios/journeys/journey-13-one-project-three-activities.feature`) and
`scripts/usability/book-project-demo.sh` read it through one activation.

| Artifact | Conditioned on | Origin |
| --- | --- | --- |
| directive `DIRECTIVE_047` Audience-Oriented Writing | `medium` human-facing-text, `activity` drafting or revision | copy |
| directive `DIRECTIVE_050` Credential Handling Discipline | nothing; its allowances are none declared | copy |
| tactic `avoid-gold-plating` | `activity` design, implementation or review | copy |
| tactic `easy-to-change` | `activity` design, design-review or review | copy |
| tactic `safe-to-fail-experiment` | `activity` exploration | copy |
| tactic `cobol-characterisation` | `language` cobol | charter |
| styleguide `java-migration-style` | `language` java | charter |
| agent profile `cobol-colette`, role implementer | `language` cobol | charter |
| agent profile `java-jules`, role implementer | `language` java | charter |

## Provenance

The five artefacts marked "copy", and `foundation/facets.yaml`, are **labelled copies** of Open-Packs artefacts from
spec-kitty-open-packs pull request #394 at `11efbb1`. Each file says so in its header. They are not authoritative and
are not kept in sync: the Open-Packs artefacts are. Example packs cannot depend on Open-Packs (ADR-0070), so the
example carries copies. The only change to a copy is in the three foundation tactics, whose bare facet `activity` is
qualified as `foundation::activity`, the copy's own facet pack. Their applicability conditions are E3's derivations,
awaiting the author's confirmation in Open-Packs.

The artifacts marked "charter" are authored in this repository for the example. They are not a copy of any
organization's pack.
