# Book-project demo: a recorded run

A run of `scripts/usability/book-project-demo.sh --jar <jar>` against the service jar built from this branch
(`:deployable:bootJar`; this branch changes no main code). It is a record, not a test: the journey 13 scenarios are the
check that runs per pull request. Ids, revisions and the jar path differ from run to run.

```text
== start the service (service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar)
== adopt the guidance once (packs: book-project)
   activation 01M9QY7A56819AMYJ3X5MZ6BVQ, revision sha256:93f9eb2a0fb5d8858aa7a33f9b690a242bcc0bbe8f10457b2c3c51fab8fc9481
   established: book-facets::language = cobol, java
   established: book-facets::medium = human-facing-text, source-code

== read 1, the COBOL specialist analyses: env=activity:analysis&env=language:cobol&env=medium:source-code
   applies       agent_profile:cobol-colette
   applies       directive:DIRECTIVE_034
   applies       tactic:cobol-characterisation
   inapplicable  agent_profile:java-jules  (book-facets::language is cobol (request))
   inapplicable  directive:BOOK_LISTINGS  (book-facets::activity is analysis (request))
   inapplicable  directive:DIRECTIVE_047  (book-facets::medium is source-code (request))
   inapplicable  styleguide:java-migration-style  (book-facets::language is cobol (request))
   unconditioned directive:BOOK_FIXTURE_NO_ALLOWANCE
   unconditioned directive:DIRECTIVE_050
   unconditioned tactic:avoid-gold-plating
   unconditioned tactic:easy-to-change
   unconditioned tactic:safe-to-fail-experiment
   implementer:  proposes cobol-colette; considered cobol-colette:applicable/picked java-jules:inapplicable/inapplicable

== read 2, the Java specialist implements: env=activity:implementation&env=language:java&env=medium:source-code
   applies       agent_profile:java-jules
   applies       directive:DIRECTIVE_034
   applies       styleguide:java-migration-style
   inapplicable  agent_profile:cobol-colette  (book-facets::language is java (request))
   inapplicable  directive:BOOK_LISTINGS  (book-facets::activity is implementation (request))
   inapplicable  directive:DIRECTIVE_047  (book-facets::medium is source-code (request))
   inapplicable  tactic:cobol-characterisation  (book-facets::language is java (request))
   unconditioned directive:BOOK_FIXTURE_NO_ALLOWANCE
   unconditioned directive:DIRECTIVE_050
   unconditioned tactic:avoid-gold-plating
   unconditioned tactic:easy-to-change
   unconditioned tactic:safe-to-fail-experiment
   implementer:  proposes java-jules; considered cobol-colette:inapplicable/inapplicable java-jules:applicable/picked

== read 3, the Architect reviews: env=activity:review
   applies       agent_profile:cobol-colette
   applies       agent_profile:java-jules
   applies       directive:DIRECTIVE_034
   applies       directive:DIRECTIVE_047
   applies       styleguide:java-migration-style
   applies       tactic:cobol-characterisation
   inapplicable  directive:BOOK_LISTINGS  (book-facets::activity is review (request))
   unconditioned directive:BOOK_FIXTURE_NO_ALLOWANCE
   unconditioned directive:DIRECTIVE_050
   unconditioned tactic:avoid-gold-plating
   unconditioned tactic:easy-to-change
   unconditioned tactic:safe-to-fail-experiment
   easy-to-change, what the reviewer can weigh:
     contraindication ci-legacy: Some legacy systems cannot be made nimble overnight: use strangler or facade patterns to carve out change-friendly fronts incrementally while the core stabilises
     resisting force rf-legacy: Legacy monoliths with deep coupling between UI, logic and persistence

== read 4, the editorial specialist drafts the chapter: env=activity:drafting&env=medium:human-facing-text
   applies       agent_profile:cobol-colette
   applies       agent_profile:java-jules
   applies       directive:BOOK_LISTINGS
   applies       directive:DIRECTIVE_047
   inapplicable  directive:DIRECTIVE_034  (book-facets::medium is human-facing-text (request))
   inapplicable  styleguide:java-migration-style  (book-facets::medium is human-facing-text (request))
   inapplicable  tactic:cobol-characterisation  (book-facets::medium is human-facing-text (request))
   unconditioned directive:BOOK_FIXTURE_NO_ALLOWANCE
   unconditioned directive:DIRECTIVE_050
   unconditioned tactic:avoid-gold-plating
   unconditioned tactic:easy-to-change
   unconditioned tactic:safe-to-fail-experiment
   DIRECTIVE_047, what the writer can weigh (served, not evaluated):
     benefits: 2
     disadvantages: 4
     enablingForces: 4
     mitigations: 3
     qualifications: 2
     resistingForces: 3
     disadvantage dis-seg: Over-segmentation: too many personas fragment the content
     mitigation for dis-seg: Limit to 2-4 core personas and consolidate overlaps
     qualification: Use personas to drive decisions, but retain flexibility for readers who do not fit neatly into any single profile
     qualification: Under a homogeneous audience, naming the audience still holds; segmenting into personas may not add value
   BOOK_LISTINGS, the discretion its author grants:
     applicability applicable; allowances specified
     allowance: A listing may be shortened with an elision marker where the omitted lines do not change its meaning.
     allowance: Pseudocode may stand in for a COBOL paragraph whose source the project may not publish, labelled as pseudocode.

== read 5, the editorial specialist revises the chapter: env=activity:revision&env=medium:human-facing-text
   applies       agent_profile:cobol-colette
   applies       agent_profile:java-jules
   applies       directive:BOOK_LISTINGS
   applies       directive:DIRECTIVE_047
   inapplicable  directive:DIRECTIVE_034  (book-facets::medium is human-facing-text (request))
   inapplicable  styleguide:java-migration-style  (book-facets::medium is human-facing-text (request))
   inapplicable  tactic:cobol-characterisation  (book-facets::medium is human-facing-text (request))
   unconditioned directive:BOOK_FIXTURE_NO_ALLOWANCE
   unconditioned directive:DIRECTIVE_050
   unconditioned tactic:avoid-gold-plating
   unconditioned tactic:easy-to-change
   unconditioned tactic:safe-to-fail-experiment

== a required directive outside its medium (DIRECTIVE_034, env=activity:drafting&env=medium:human-facing-text)
   state active, applicability inapplicable
   enforcement required, as authored, from the pack-scoped read

== allowances none declared (BOOK_FIXTURE_NO_ALLOWANCE, a charter test fixture, env=activity:drafting)
   applicability unconditioned; allowances none_declared
   note: A charter test fixture: its author declares that this directive grants no allowance. That says nothing of what a governing authority may authorize.

== allowances unspecified (DIRECTIVE_050 as Open-Packs publishes it, env=activity:drafting)
   applicability unconditioned; allowances unspecified

== alternatives are served too (safe-to-fail-experiment)
   applicability unconditioned
   alternative: Balance experimentation with proven, tried-and-tested approaches

== checks
   ok   the in-force set is identical across the five reads
   ok   the activation's revision is unchanged (sha256:93f9eb2a0fb5d8858aa7a33f9b690a242bcc0bbe8f10457b2c3c51fab8fc9481)
   ok   DIRECTIVE_047 follows the medium: inapplicable to the code work, applicable to the review and the chapter
   ok   drafting: DIRECTIVE_047 serves forces, disadvantages, mitigations and qualifications
   ok   review: easy-to-change, which states no condition, serves its contraindication ci-legacy
   ok   drafting the chapter's text: the required DIRECTIVE_034 is reported inapplicable, and stays in force (not exempt)
   ok   the fixture shows allowances none declared, with no allowance and no prohibition member
   ok   DIRECTIVE_050 leaves its allowances unspecified, with no allowance, note or reference
   ok   drafting: BOOK_LISTINGS applies and shows its two specified allowances
   ok   safe-to-fail-experiment serves an alternative, and states no condition: its typical activity is a qualification
   ok   analysis in COBOL: the COBOL tactic applies, the Java styleguide does not
   ok   implementation in Java: the reverse, and avoid-gold-plating, which states no condition, is in force
   ok   drafting the chapter's text: the code guidance (COBOL tactic, Java styleguide) is inapplicable
   ok   analysis in COBOL proposes cobol-colette; java-jules considered, inapplicable
   ok   implementation in Java proposes java-jules; cobol-colette considered, inapplicable
summary: 15/15 checks hold; in-force items: 12
```
