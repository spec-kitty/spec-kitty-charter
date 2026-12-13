# Interview statements as existing pack material: a construction experiment

A bounded experiment for E4, at the dispatcher's request of 2026-12-12. It takes the book-project interview's statements
and carries them as ordinary pack material in existing kinds, with no new schema and no new kind. It then reads them back
through the Charter service.

## The packs

| Pack (level) | Holds | CR-6 class it carries |
|---|---|---|
| `book-org` (org) | glossary `book-inherited`; tactic `book-interview-questions` (the question bank: one question per step, with a stable id in the title; it `suggests` `BOOK_001`) | inherited |
| `book-interview-direct` (project) | glossary `book-direct`: the author's statements, verbatim, one term each, including a deliberately unexpressed preference and a conditional deprioritisation | direct |
| `book-interview-agent` (project) | glossaries `book-interpretations` (status `draft`) and `book-recommendations` | interpretation, recommendation |
| `book-creed` (project) | paradigm `book-creed` (the established tenets as ordered principles); glossary `book-established` | established |

The packs build on open-packs `foundation`, `java`, `writing`, `refactoring` and `testing` (`main` @ `8cdc2ea`), which
are not copied here.

## How to run it

1. Build the service jar with `./gradlew :deployable:bootJar -x test`.
2. Copy the five open-packs packs and these four packs into `<root>/packs`.
3. Start the jar with `--configRootLocation=<root>` and a token in `CHARTER_TOKEN`.
4. Register the activation `book-interview`, rooted at the three project packs. It selects the five glossary contexts,
   the paradigm and the tactic. The exact requests are in `transcript.txt`.

## Edits after the run

`transcript.txt` records the run as served, with request paths given their `/api/v1` prefix. After the run, four texts
were corrected during the landing review and were not re-run; the transcript shows their earlier wording:

- `book-direct/tenet-fidelity`: an editorial note ("Refined after the scenario in ...") was removed from the definition,
  so the definition is the author's statement only. The refinement is the `book-recommendations` scenario.
- `book-creed`: the summary no longer says that every principle comes from `book-direct`, and the "Behaviour is the
  contract" principle now quotes `book-org`'s `migration-craft` principle word for word.
- `book-interview-questions`: the Q1.3 example, which copied the project author's answer into the org question bank,
  was removed.

## What was demonstrated

Observed on charter `main` @ `a14e7e5` with the jar built from `914d0e6`. There is no service change between the two.

- The activation registers over the nine packs; its response is in `transcript.txt`. The run did not capture HTTP status lines or a pack listing.
- Every statement reads back through `GET /activations/book-interview/artifacts/glossary/{context}`, verbatim and with
  its status. Each comes with the holding `packId` and `level`, so the CR-6 class is recoverable from what the service
  serves, deterministically:

  | Context | Pack | Class |
  |---|---|---|
  | `book-inherited` | `book-org` | inherited |
  | `book-direct` | `book-interview-direct` | direct |
  | `book-interpretations` | `book-interview-agent` | interpretation, `draft` |
  | `book-recommendations` | `book-interview-agent` | recommendation |
  | `book-established` | `book-creed` | established |

- **CR-7.** Four kinds of absence are kept apart:
  - deliberately unexpressed (`pref-extensible`);
  - conflicting: inherited Maintainable +0.5 against direct +0.2, both served, from different packs;
  - unknown: a value no context names at all (here, Environmental), so nothing is served for it;
  - an unconfirmed interpretation that is `draft` and is not in the established pack.
- **The question bank (I-A) as a tactic.** The steps read back in order, with their ids, and its `suggests` edge to
  `BOOK_001` reads back through the references read.
- **The established creed.** The paradigm `book-creed` is served from `book-creed`, with its principles (the established
  tenets) in authored order.

## What is not demonstrated: gaps found, and proposals

- **No structured carrier for a value preference.** Value, sign, magnitude and condition live only in prose
  (`definition`). Charter can serve them, but it cannot compute on them. [proposal] This is the representation question
  V-A leaves open.
- **CR-6 by pack is coarse.** It needs one pack per class, and confirmation ("confirmed from book-direct/…") is prose
  only. Node `provenance` and `tags` exist in graph documents (ADR-0045) but are served by no read. [proposal] Serving
  node `provenance` and `tags` would give per-statement attribution without a new schema.
- **Glossary terms are a stretch.** They are meant for vocabulary, not statements. They were used here because they
  are the lightest existing kind with stable ids, verbatim text and a draft or active status.
- **The question bank's `suggests` adopts `BOOK_001` on a cascade** (P-2). The experiment did not cascade.
