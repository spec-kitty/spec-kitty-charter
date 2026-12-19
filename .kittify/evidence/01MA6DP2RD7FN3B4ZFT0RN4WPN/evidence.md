# R2 + R3 architectural recommendation: relationship identity and cardinality

Op `01MA6DP2RD7FN3B4ZFT0RN4WPN` (architect-alphonso), charter@64aed44 (history read on origin/main), open-packs@89c5503
and `pr-425`@dc6c074, core instrument spec-kitty 4.0.0rc9. Read-only. Nothing was changed or commissioned.

**Squad.** Three lenses, each loaded from its profile and each in its own worktree:
- historian (`researcher-robbie`);
- architect, the lead lens (`architect-alphonso`);
- opposed reviewer, defending the restriction (`reviewer-renata`, under DIRECTIVE_056).

I checked the load-bearing claims first-hand; they are marked ✓.

Labels: [DECIDED] established decision · [INFERRED] inferred intent · [IMPL] implemented behaviour · [PROPOSED]
proposed correction.

## 1. The original purpose of ADR-0027 (R3: "recover the purpose")

**Where it came from.** All of it was written on 2026-10-25, in one agent session:
- 7ade8f5c6: ADR-0025 D1, "a simple graph";
- c1a9d2b86: the review note;
- a2e9d72e9: ADR-0027;
- 01e7b7190: ratification, which changed the status line only.

**The operator's motive, as recorded.** "A relationship is intrinsically unidirectional; the reverse `suggests` is
derivable and exists mainly for activation support" (review note, c1a9d2b86). The squad **disproved** this before
ratification: the reverse edge is "selective authorial information" (ADR-0027 Context `:67-69`; review note P2 "false in
general") [DECIDED]. ADR-0027 kept the rule anyway, as "a deliberate normalization, not a claim that a reverse edge
holds no information".

**The other reasons.** All of them were agent rationale [INFERRED from commit history]:

| Reason | Status today |
|---|---|
| One well-defined object per pair (domain simplicity) | Still stands. It is a graph-representation preference. |
| No consumer needs multiplicity | Lapsed. #425 authors, and core's DRG is a multigraph (`charter/offering/drg/models.py`; ✓ its org merge dedups on the directed triple, `merge.py:729`). |
| Lazy, outbound, bounded walker; no inbound index (P5) | Lapsed. Reads use `EdgeIndex` keyed by instance, and walks keep visited sets (`ActionContextWalk.java:1247-1262`). |
| Two homes for one edge | Removed by ADR-0064. |
| Round trip | Never a reason. It was a constraint (P3), and ADR-0036 now compares edges as directed triples. |
| PUT/DELETE by slot; `equals` on the pair | Consequences built *on* the rule. They are costs of changing it, not reasons for it. |
| Guard against `requires` 2-cycles | Incidental. Charter has no cycle rule for `requires` or `refines` (✓ `PackRulesets.java:350-360` has only `override_cycle` and `enhances_cycle`). |

**The word "redundant".** ✓ It first appears in ADR-0027 D2 in a2e9d72e9 (`git log -S'redundant reverse edge'`). The
source note never uses it. It is drafting residue from the disproved hypothesis, and it conflates **semantic
redundancy** with **storage duplication**.

**The revisit trigger.** It fired for tension (ADR-0028). The answer then was to scope the rule down to structural
relations, not to re-derive it for them. Its wording ("a symmetric relation is minted") cannot see reciprocal
directional edges.

**Cross-pack cardinality.** It was never considered in that history.

**Conclusion.** What remains of the restriction's basis is representational simplicity. Its semantic warrant was refuted
on the day it was adopted. ✓ Nothing reverse-derives a dropped `suggests`:
- `suggests` is walked outbound only (`ActionContextWalk.java:82-86, 387-391`);
- the ADR-0027 D3 discovery service was never built;
- the reverse condition cannot live in the kept edge, because `EffectiveSet.suggestionsOf` shows an edge's words only
  while its source is in force (`EffectiveSet.java:376-395`).

## 2. Three things kept apart

- **Semantic redundancy.** It arises in the *same direction*: a second structural edge from A to B is subsumed by, or
  contradicts, the first (for example `requires` + `suggests`). A reverse edge with its own condition (#425) is not
  redundant.
- **Storage duplication.** One fact stored twice. Neither reciprocal case is that: they are two facts.
- **Graph representation.** Charter's composed model is already `E ⊆ U × Rel × U`
  (✓ `composition-and-activation-rules.md:121`). Reads are multigraph-safe. "One relationship per unordered pair" is a
  constraint on authoring and on the write API, not on the graph.

## 3. Options for R3 (from the architect, challenged by the opposed reviewer)

| | Identity of a structural edge | Reciprocal `suggests` (#425) | Same-direction `requires`+`suggests` | Cost |
|---|---|---|---|---|
| (1) Status quo | unordered pair | refused; the meaning is lost | refused | none |
| **(2) One per direction** | ordered pair (tension stays unordered) | allowed | refused | PUT/DELETE semantics; needs cycle rules |
| (2n) Narrow: `suggests` only | ordered for `suggests`, unordered otherwise | allowed | refused | identity depends on the relation |
| (3) Directed triple | (source, target, relation) | allowed | allowed unless a named rule refuses it | needs a table of compatible relations; PUT cannot change a relation in place |
| (4) `reverse_reason` field | unordered pair plus a field | carried, but walks must read a second kind of edge | refused | two representations, which ADR-0027 rejected |

**Where the delegates diverged:**
- The historian favoured (3), because it is consistent with ADR-0036 and with core's merge key.
- The architect recommended (2).
- The opposed reviewer conceded relaxation, but only narrowly, as (2n). Its reason: a general relaxation silently admits
  2-cycles of `requires`, `refines` and `reconciles_tension`, which only the pair check catches today.

**How I settled it from the source:**
- **Against (3).** The same direction is exactly where redundancy and contradiction arise (§2). (3) removes the one
  generic guard that is still semantically sound, and replaces it with a relation-compatibility table.
- **Against (2n).** It makes identity depend on the relation, so every slot rule becomes relation-specific. Its real
  concern, cycles, is a semantic property. Under DIRECTIVE_056 it is guarded by named rules for the meaning, not by
  pair counting. Core already refuses `requires` cycles; Charter does not. With (2) plus acyclicity rules, the
  opposed reviewer's blocking condition is met directly.

## 4. Recommendation

### R3: adopt (2) [PROPOSED]
**A structural relationship is identified by its ordered pair. A pack holds at most one structural relationship per
direction, and at most one tension per unordered pair (unchanged).** It ships as one change with these conditions; the
first two block:
1. **Acyclicity by named rules (blocking).** Refuse 2-cycles and longer cycles for relations whose meaning is acyclic.
   At least `requires` (aligning with core's validator) and `refines`; `reconciles_tension`, `scope` and `instantiates`
   to be ruled. Run them on the composed closure, on the `override_cycle`/`enhances_cycle` precedent.
2. **Respecify the write contract outright (blocking).** Per the charter's model rules:
   - PUT is idempotent on the directed slot;
   - a reverse-orientation request has one stated effect;
   - restate the 200/201 semantics, and DELETE by ordered pair (with `relation` optional) for structural edges;
   - a minor contract version (ADR-0022), with the client regenerated and the behaviour change recorded for core.
3. **Cascade semantics.** ✓ The activation cascade follows `suggests` and does not read `when` (`CascadeRules.java:65-71`).
   So a reciprocal pair pulls both artifacts unconditionally. Rule whether that is intended, and pin it with a test.
4. **Authoring rule (open-packs).** A reverse `suggests` must state its own condition; a "see also" back-pointer stays
   one edge. The opposed reviewer found 10 companion-style reasons among 196 peer `suggests`.
5. **Decision record.** One new ADR that:
   - supersedes ADR-0027 D1 and D4 and corrects D2's "redundant";
   - retires or narrows the D3 discovery service;
   - amends ADR-0045 D1 (the structural class is ordered);
   - replaces ADR-0036 E6 (it becomes legal) and adds a same-direction row;
   - updates fixtures and examples with the model, with no exclusions.
6. **Charter refuses the per-pack structural rule itself** (load, pack-check, PUT against the authored documents). This
   folds in R1: open-packs then consumes Charter's pack-check in place of its Python check, and D1/D2 retire with it.

### R2: cardinality is a per-pack authoring invariant [PROPOSED]
All three lenses converged here; the opposed reviewer conceded.
- The composed, activated graph is the set of placed directed triples, each with its provenance.
- There is no collapse on compose and no refusal on activation for cardinality. Either would make one author's pack
  depend on another's, and C19/C20 re-pointing can create a pair after the fact.
- Contradictions across packs are refused by **named semantic rules** on the composed closure (the
  `conflicting_relations` precedent, `RelationRules.java`, plus the cycle rules in R3.1), not by counting edges.
- **Presentation (Operator decision).** When several packs suggest one target, ✓ `EffectiveSet.suggestionsOf` keeps the
  edge of the smallest source (deterministic, but it hides the other suggesters' `when`/`reason` and their provenance).
  Recommend listing all suggesters with their provenance, or else documenting that projection as ADR-0045 D8 does for
  tension.
- The same new ADR extends ADR-0045 D6's cross-pack wording to structural edges and adds the per-pack rule to
  `composition-and-activation-rules.md`.

**Front Door #425.** Its approved correction stands. Nothing here requires changing it now. If the Operator adopts (2),
open-packs may restore the reverse edges later, as authored content.

## 5. Referrals that wait on this (held, as instructed)
- **D7 (open-packs).** Under (2), the curation rule for choosing a direction no longer applies to reverse pairs. Replace
  it with the authoring rule in R3.4, and keep it only for same-direction pairs.
- **D8 (charter).** Under R2, the `DoctrineGraph.merge` first-wins collapse is not the composition model. Retire it, or
  document it as a projection.

## 6. For the Operator to decide
1. R3: (2), or the narrow (2n), or (3).
2. Which relations are acyclic by meaning (R3.1).
3. Whether the `suggests` cascade should honour `when` (R3.3).
4. Whether the per-pack structural refusal moves into Charter in the same decision (R3.6, folding R1).
5. R2 presentation: list every suggester with provenance, or keep one documented projection.
6. Whether ADR-0027 D3's discovery service is retired.

## 7. Limits
- No tests were executed for this round. The code paths are traced and the cited lines checked.
- I did not verify whether every reverse combination that (2) admits (for example `overrides` against `enhances`) is
  covered by the existing composed rules. That should be verified when the ADR is drafted.
- open-packs and spec-kitty issues could not be read: open-packs API access was refused, and spec-kitty#6667 is out of
  scope. Charter's decision provenance for "rejected by operator" (the ordered multigraph) has no Decision Moment file;
  it was a chat ruling.
- The opposed reviewer could not load `charter context` (packs `internal` and `qa` are absent in its worktree), and
  worked from the resolved profile alone.
