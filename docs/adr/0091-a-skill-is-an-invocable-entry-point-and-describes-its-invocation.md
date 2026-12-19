---
title: "ADR-0091: A skill is an invocable entry point, and a wrapper skill describes its invocation"
description: "A skill may carry its material, refer to it, or both; a wrapper names a consumer command or any program, with arguments, described and not executed."
doc_status: draft
updated: 2026-12-19T00:00:00Z
decision_status: Proposed
decision_date: '2026-12-19'
type: ADR
kind: ADR
related:
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0022-contract-versions-start-at-0-x
audience:
  - profile: pack-author
    guidance_text: Read this before you write a wrapper skill, or decide whether a skill should carry its own material.
  - profile: core-maintainer
    guidance_text: Read this for the new shape of a wrapper skill's expansion and what the charter leaves to you as its consumer.
  - profile: charter-service-contributor
    guidance_text: Read this before you change the skill kind or add an invocation field to any kind.
---

<!-- cspell:ignore argv -->

# ADR-0091: A skill is an invocable entry point, and a wrapper skill describes its invocation

## Status

**Proposed**, 2026-12-19, mission `skill-kind-reconciliation-01MA6EVB`, for issue
[#807](https://github.com/open-kitty/spec-kitty-charter/issues/807).

It rests on these decisions:

- **The Architect's answers S1 to S3 of 2026-12-19** on the senses of "skill". The Operator gave them as Architect to
  the Cloud Kitty Root Dispatcher, which relayed them verbatim to the session that wrote this record. Wayfinder records
  them in its source record
  [`docs/context/architect-answers-2026-12-19-senses-of-skill.md`](https://github.com/open-kitty/wayfinder/blob/73a2ad41486c6d9128e6be6e7f22f50c659aec90/docs/context/architect-answers-2026-12-19-senses-of-skill.md)
  (at `73a2ad4`, Wayfinder pull request 88).
- **The Operator's decisions in the mission session, 2026-12-19:**
  - a built-in target means "a command of the consuming instrument";
  - the wrapper target is structured, not a widened string;
  - at the plan point, "Approve, add instrument": an optional `instrument` field.

The Operator's approval at merge makes this record Accepted.

## Context

- **No glossary entry.** The charter had a `skill` kind but no glossary entry for it (#807).
  - The glossary listed skill only among "resources are used".
  - The logical model called a pack skill "a thin, parameterized entry point".
  - The packs schema called itself "Imported unchanged in meaning from core's" `skill.schema.yaml`.
- **The wrapper target was bound to Spec Kitty.** A wrapper skill's `expands_to.target` had to match
  `^(builtin:.+|cli:spec-kitty( .*)?)$`, in the packs schema and in the API contract.
- **Where the restriction came from.** Core's ADR
  [`3.x/2026-09-27-1`](https://github.com/open-kitty/spec-kitty/blob/a3422883/docs/adr/3.x/2026-09-27-1-pack-skills-share-commands-through-charter-packs.md)
  introduced the wrapper form; its example describes a wrapper as "a thin shorthand over an existing command".
  - Its stated mechanics belong to the executor: "the `specify_cli` adapter validates them against its command set …
    `cli:` targets are limited to `spec-kitty` argv".
  - Another driver in the same ADR is "Trust: a shared prompt runs with the tool's repository permissions", with a trust
    summary and an `--accept` gate deferred to a later slice.
  - This repository bound the kind in #248 by importing core's schema "as JSON" and making no decision of its own on
    the restriction.
  - No record states why `cli:` names only `spec-kitty`. Our reading is closed validation in core plus a deferred
    trust gate. Both are concerns of whoever executes the invocation.
- **The Architect's answers.**
  - **S1.** "The three distinctions are semantic concerns that may coexist in the same authored artefact." [The three,
    as the Wayfinder research names them: content, governed record and native form.] "Authorship, ownership and
    provenance are orthogonal. Actor competence is outside this artefact classification."
  - **S2.** "Charter's skill kind is an invocable entry point. It may contain substantive intellectual material,
    refer to existing material, or combine both approaches. Core's unconditional "no substance of its own" rule does
    not reflect the ratified Native Kitty direction. Preserve meaning, provenance, independent utility and
    proportionate delivery. Avoid unnecessary duplication."
  - **S3.** "Charter's general contract must not be restricted to Spec Kitty's command line. A specific authored
    skill may naturally target Spec Kitty or any other appropriate instrument. Distinguish describing an invocation
    from executing it. Charter does not thereby acquire execution responsibility."

## Decision

1. **A skill is an invocable entry point.** It has triggers, parameters, who may invoke it and the side effects its
   author declares.
   - It may carry substantive material (the `prompt` form's body), refer to existing material through its edges, or
     both.
   - "Avoid unnecessary duplication" is authorial guidance, not a validation rule.
   - The charter no longer calls a skill thin.
   - The glossary entry [Skill](/glossary/charter/#skill) says this, and links to Wayfinder for the distinctions the
     charter does not own: a skill's native form, its provenance, and an actor's competence.
2. **A wrapper skill describes its invocation.** `expands_to` holds exactly one of:
   - `consumer_command`: a command of the instrument that consumes the skill, by that instrument's name for it, with
     an optional `instrument` naming that instrument;
   - `program`: any program.

   Either form may have an optional `arguments` list, in authored order, of opaque items. In the API contract the
   fields are `consumerCommand`, `instrument`, `program` and `arguments`. `target` and `args` are removed outright,
   with no reader of the old shape ("Designing during the rewrite").
3. **The charter describes the invocation and does not execute it.**
   - Splitting arguments, substituting placeholders, executing, choosing the executing instrument and any trust gate are the
     consumer's.
   - The charter states no placeholder syntax: `{param}` and `$ARGUMENTS` are consumers' conventions.
   - It keeps no list of instruments, commands or programs.
   - Declared `side_effects` are the author's statement, and the charter does not verify them against the invocation.
   - [ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/) is the precedent: "the
     charter declares it and the client runs it".
4. **Validation stays structural.** The schema and the service refuse, naming `expands_to`:
   - neither form or both forms;
   - an `instrument` beside a `program`;
   - an empty or blank name (`pattern: \S`);
   - the retired `target`.

   There is no other rule on whitespace, and none on paths or placeholders, because such a rule would judge whether
   the invocation can run. Each argument is a string, so an author quotes a number.
5. **The names avoid existing senses.**
   - Not `builtin`: in a guard, `builtin:` names one of a closed list of guards the client implements, and "built-in"
     is a pack tier.
   - Not `command`: elsewhere in the contract `command` is a single string (`MissionSubstep`,
     `AgentProfileSelfReviewStep`).

## Consequences

- **Breaking on the 0.x line** of both contracts (ADR-0022), recorded in a charter fragment and in the packs
  `### Breaking`.
  - Open Packs has no wrapper skills, so no pack there changes.
  - Core vendors the contract and aligns through the generated client when the service is incorporated. Its own
    `skill.schema.yaml` and its "no substance of its own" rule are referred to core's owners, not ordered first: the
    rule is open-kitty/spec-kitty#8359, and the expansion is a follow-up filed with this change.
- **Meaning no longer depends on the reader** when the author writes `instrument`. Without it, `consumer_command`
  means the consuming instrument's own command, as decided.
- **Out of scope.** A skill's `tools` values, such as `Bash`, are names that some consumers use. They remain
  outside this decision.
- **Edges.** Until the relationships investigation's R3 is ruled, examples refer to material only through
  skill → procedure `requires`, with no reverse edge.

## Alternatives considered

- **Widen the string** (`cli:<program> <args>`). This is compatible and minimal. The Operator chose a structured
  target instead, and a string leaves every consumer to decide how to split it.
- **A structured `{instrument, argv}` with a separate templated `args` string.** This was the first plan. The plan-point
  review found it half argv and half shell string, so one opaque `arguments` list replaced it.
- **Keep `builtin:` as Spec Kitty's namespace.** The Operator decided that it means the consuming instrument.
- **An opaque prose or URI description of the invocation.** This reads S3 most literally. It was rejected because the
  Operator chose a structured target, and because a pack author's intent (which program, which arguments) is better
  kept as data than as text that every consumer has to parse.

## Revisit when

- the relationships investigation rules on R3, if skills should then refer to material through other edges;
- a consumer needs the charter to state a placeholder syntax;
- core's incorporation shows a consumer that cannot work with an unqualified `consumer_command`.

## References

- Charter issue #807; mission `kitty-specs/skill-kind-reconciliation-01MA6EVB/` (spec, plan with the plan-point
  adversarial review).
- Wayfinder research
  [The senses of "skill"](https://github.com/open-kitty/wayfinder/blob/73a2ad41486c6d9128e6be6e7f22f50c659aec90/docs/research/senses-of-skill-2026-12/README.md) (at `73a2ad4`; evidence, not
  decision).
- Core ADR `3.x/2026-09-27-1` (at `a3422883`); #248; open-kitty/spec-kitty#8359.
