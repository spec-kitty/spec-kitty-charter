# Relationship cardinality in Charter: investigation report

Op `01MA6D18WXNAWJ3EX31AD11YQE` (researcher-robbie), spec-kitty-charter, local branch
`op/relationship-cardinality-investigation`. Commits read: charter@64aed44, open-packs@89c5503, open-packs PR #425
head@dc6c074, wayfinder@ed4b8af.

## Method and guidance used
- Profiles resolved with released `spec-kitty` 4.0.0rc9 inside the charter checkout: `researcher-robbie`,
  `architect-alphonso`, `reviewer-renata` (`spec-kitty agent profile show`).
- Squad guidance: open-packs `packs/foundation/procedures/adversarial-squad-deployment.procedure.yaml`; opposed lens
  applied `DIRECTIVE_056` (open-packs `packs/foundation/directives/056-purpose-before-proxy.directive.yaml`).
- Three delegates, each in its own git worktree: researcher (decided intent), architect (implementation and enforcement),
  reviewer arguing the opposed position (the rule is a proxy that discards authored meaning). I checked the
  load-bearing citations first-hand (marked ✓).

Labels: **[DECIDED]** established decision · **[INFERRED]** inferred intent · **[IMPL]** implemented behaviour ·
**[PROPOSED]** proposed correction.

## 1. Intended semantics
- **[DECIDED] ✓ Unit = unordered pair, partitioned by pair class.** Identity is the unordered `{from, to}` pair and
  its pair class (structural or tension). A pair holds at most one structural relationship and, beside it, at most one
  tension. ADR-0045 D1 (`docs/adr/0045-…md:78-82`); ADR-0027 D1 (`0027-…md:78-80`) and its 2026-11-19 amendment
  (`:48-54`); ADR-0028 D3.
- **[DECIDED] ✓ Not the ordered pair, not the relation kind.** Every relation except `tension` is structural,
  including `suggests`; "a source with two structural edges on one pair, in either direction, breaks the invariant"
  (ADR-0036 §4, `0036-…md:313-320`). Test row E6 (`:455`): `[A→B requires, B→A suggests]` is a pack inconsistency.
  ADR-0027 rejected the ordered `(from,to)+type` multigraph (`0027-…md:128-130`).
- **[DECIDED] ✓ Comparison ≠ invariant.** For round trip, an edge's identity is the directed triple
  `(source, target, relation)`; a reverse edge is a distinct member, never a duplicate (ADR-0036 `:304-308`,
  `:560-563`). The one-per-pair rule is a *domain invariant* kept separately.
- **[DECIDED] Scope: one pack, across all its graph documents.** Graph documents are an edge's only source (ADR-0064
  D1, D10); a two-edge pair is a "pack inconsistency" (ADR-0036); ADR-0045 D6 (`:157-168`) states the per-pack scope
  explicitly for tension and rules cross-pack tension duplicates "not a fault". **Cross-pack structural pairs: no
  decision.**
- **[DECIDED] ✓ Enforcement is delegated upstream.** "Realized by upstream normalization in open-packs … the charter
  does not silently drop a second edge on read" (ADR-0027 D2, `:82-89`).
- **[DECIDED] Reciprocity / symmetry.** Directionality comes from `RelationType` (ADR-0027 D5). `tension` is the only
  symmetric relation (bidirectional; stored in one canonical orientation, ADR-0045 D1). Reverse *discovery* is not a
  stored edge: it is to be computed by reverse reachability over **`requires`** (ADR-0027 D3).
- **[DECIDED] The cost was accepted knowingly.** The rule is "a deliberate normalization, not a claim that a reverse
  edge holds no information" (D1); it "loses the selective soft-reverse discovery edge (no reader today)"
  (`:112-113`). The revisit trigger (D4) is a newly minted *symmetric relation type*; it fired for tension (answered by
  pair class, ADR-0028/0045); `delegates_to` was retired (ADR-0077 D6). No Charter record argues that a reciprocal
  `suggests` fires it.

## 2. Implemented behaviour (Charter)
- **[IMPL] ✓ Domain identity matches the decision.** `Relationship.samePair` ignores direction, `sameSlot` adds the pair
  class, and `equals`/`hashCode` use the slot (`service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/Relationship.java:534-573`).
  Relation, `when` and `rationale` are not part of identity; a `pack::` qualifier is provenance (`:88-104`).
  RelationshipTest 13/13 and DoctrineGraphTest 9/9 pass (architect ran them).
- **[IMPL] ✓ No structural cardinality rule.** `GraphRules.RULES` = `UNBOUND`, `ENDPOINT_NOT_ALLOWED`,
  `TENSION_CONSISTENCY`, `ANTI_PATTERN_WITHOUT_FILE` (`service/packs/…/domain/rules/GraphRules.java:80-86`). Tension
  duplicates and orientation are refused at load; a second structural edge is not. Schemas say nothing about
  structural cardinality.
- **[IMPL] Reads keep every edge.** `GraphBinding.build` binds each edge; `EdgeIndex` keys by instance on purpose
  (`application/EdgeIndex.java:130, 546`). `DoctrineGraph.merge` (first-wins per slot) has no production caller ✓.
- **[IMPL] ✓ Registration checks the structural slot against the registered shard only.**
  `RelationshipRegistrationService.java:132` reads `registeredRelationships(pack)`; only a tension is checked against
  authored documents (`refuseSecondTension`). A `PUT` can add a second structural edge beside an authored one.
- **[IMPL] #425 as authored would load, pass pack-check, round-trip and be walked in both directions** (architect's
  trace, not executed).

## 3. Implemented behaviour (open-packs check)
`tests/ci/test_graph_edge_identity.py` @89c5503 ✓ keys on (pack dir, sorted raw `source`/`target`) over
`drg/fragment.yaml` and `*.graph.yaml`. Test 1 refuses two edges in one direction whatever the relation; test 2
refuses edges in both directions; baseline empty. It ignores relation and pair class, and does not strip `pack::`.
It is the only gate on the structural invariant.

## 4. Representative authored material (open-packs @89c5503 unless noted)
- Census: 1,851 edges in 24 graph documents across 18 packs. `suggests` 649, `requires` 508, `scope` 331, `rejects` 301,
  `refines` 26, `instantiates` 11, `specializes_from` 7, `tension` 6, `reconciles_tension` 6, `enhances` 5,
  `vocabulary` 1. **0 unordered pairs with more than one edge** (per pack and globally). This was checked
  independently by the reviewer and the architect.
- `foundation/directive.graph.yaml:138`: DIRECTIVE_024 –tension→ DIRECTIVE_025, beside structural edges in the same
  file. No tension currently shares a pair with a structural edge.
- `foundation/procedure.graph.yaml:129-137`: change-scope-tension-resolution –reconciles_tension→ three procedures
  (structural per ADR-0036).
- `internal/drg/fragment.yaml:500-503`: tracker-organisation-workflow –requires→ tracker-backlog-iterative-deepening.
  This is ADR-0027's motivating pair; its reverse `suggests` was normalized away.
- `testing/drg/fragment.yaml:432-435` and `:498-500`: the two same-kind pairs the operator ruled on in the #135
  curation.
- PR #425 @dc6c074 ✓ has two reciprocal `suggests` pairs inside `foundation`, and each reverse edge has its own
  `reason`:
  - orient ⇄ rehydrate (both in `procedure.graph.yaml`). The "hands off to rehydration" edge pairs with "may still
    need to establish its instruments".
  - orient → op-or-mission-selection (`procedure.graph.yaml`) pairs with op-or-mission-selection → orient
    (`tactic.graph.yaml`).

  These are conditional recommendations in opposite directions, not back-pointers. Nothing in Charter recomputes the
  dropped direction, because ADR-0027 D3 covers `requires` only.

## 5. Discrepancies
| # | Discrepancy | Class | Severity |
|---|---|---|---|
| D1 | open-packs check ignores the pair class: a tension beside a structural edge (allowed by ADR-0028/0045) would fail test 1 or 2. The docstring cites ADR-0027/0036 only. Latent: no such pair exists today. The #135 comment "tension edges win their pairs" (2026-11-08) predates ADR-0045 (2026-11-18). | Implementation (open-packs) stricter than decision | MEDIUM |
| D2 | open-packs check compares raw strings, not bare URNs: `pack::x` and `x` are distinct keys, while Charter's identity strips the qualifier. Latent. | Implementation (open-packs) looser than decision | LOW |
| D3 | Charter declares the structural invariant in `equals` but refuses it nowhere (load, pack-check, registration). Registration `PUT` can create a second structural edge beside an authored one. This follows ADR-0027 D2's delegation, but it leaves org packs and `PUT` unguarded. | Implementation vs decision (by design, with a gap for non-open-packs sources) | MEDIUM |
| D4 | No decision on structural pairs across packs. Code keeps both edges (EdgeIndex); unused `merge` would keep the first. | Decision gap | MEDIUM (question) |
| D5 | ADR-0027 D3 rebuilds reverse discovery over `requires` only, so the reverse of a `suggests` has no planned recovery. #425 brings the first authored reciprocal peer `suggests` since the rule. | Decision gap / accepted cost meeting new material | MEDIUM (question) |
| D6 | ADR-0027 D2 calls the second edge "redundant" (`:85`), which contradicts its own Context (`:67-69`: "selective authorial information"). | Decision text inconsistency | LOW |
| D7 | The open-packs direction-choosing curation rule (paradigm > directive > procedure > tactic > styleguide; tension wins) is recorded only in open-packs `CHANGELOG.md:1810-1820` and in the test comment. It has no rule for same-kind peers (#425's procedure⇄procedure). | Authoring guidance gap (open-packs) | LOW |
| D8 | `DoctrineGraph.merge` Javadoc presents ADR-0045 D7 merge as composition, but production composes through `EdgeIndex`. | Doc vs implementation | LOW |

The #425 failure itself is **not** a discrepancy. The check applied the decided rule correctly.

## 6. Proposed referrals (drafted, NOT posted; need Operator confirmation)
Existing issues checked: charter #188, #240 (closed; decided the rule), #632 and #549 (pack-check epic; they do not
cover edge identity), #720 (cross-pack `rejects` on PUT; adjacent, not the same). I found no existing issue for D3–D6
or D8. I could not search open-packs issues: API access to open-packs was refused for this session.

- **R1 (charter, `follow-up`, MEDIUM): D3.**
  - Title: "Structural one-per-pair invariant is not refused by Charter (load, pack-check, registration)".
  - Body: the evidence above, plus the question whether pack-check (ADR-0075, #632) should carry the rule open-packs
    runs in Python, matching `tension_duplicated`.
  - Alternative: a comment on #632 instead of a new issue.
- **R2 (charter, operator decision): D4.**
  - Title: "Decide structural relationship cardinality across packs".
  - Body: the options are a fault, a merge collapse, or two legitimate edges; ADR-0045 D6/D8 is the tension
    precedent.
- **R3 (charter, operator decision): D5 + D6.**
  - Title: "Do reciprocal `suggests` pairs re-open ADR-0027's bounded collapse?"
  - Body: D3 covers only `requires`; #425 carries two pairs with distinct reasons; reword D2's "redundant".
- **R4 (charter, LOW): D8.** Fold into R1 or record under "Not done".
- **open-packs (not Charter's owners): D1, D2, D7.** Route through the Dispatcher to whoever holds open-packs, since
  this session has no API access there. D1 proposed correction: key on (pack, bare unordered pair, pair class) and cite
  ADR-0045.

## 7. Open questions for the Operator / Architect
1. Does a reciprocal pair of `suggests` with distinct reasons fall within ADR-0027's accepted loss, or does it meet the
   D4 revisit bound? (The trigger is worded for relation types; this is a reading question only you can rule on.)
2. If the loss stands, where should the reverse condition live: the kept edge's `when`/`reason`, the procedure prose, or
   a future discovery service over `suggests`?
3. Cross-pack structural pairs: fault, collapse, or allowed?
4. Should Charter itself refuse a second structural edge (ADR-0027 D2 delegated this to open-packs), at least on
   registration `PUT`?
5. Is the open-packs kind-hierarchy curation rule meant to be Charter intent? If so, its home is Charter or wayfinder.

## 8. Limits
- Wayfinder has no ADR, responsibility or open decision on relationship identity, only historical research (R2,
  `docs/research/operation-rosetta/r2-reference-graph-semantics.md`), which is labelled "not guidance".
- open-packs git history is shallow, so the text of edges dropped in the #135 curation was not recovered. open-packs
  issues and PR comments could not be read (API attach refused); #425 was read only from its git ref at dc6c074, which
  may predate Front Door's fix.
- The #425-as-authored behaviour in Charter is a code trace, not an execution. The packs-module tests were not run.
- The core CLI (spec-kitty) was not examined for its own edge identity (ADR-0027 D2/D3 reference spec-kitty#6667).
- The Op record (`kitty-ops/`) is kept on a local branch only; it has not been pushed.
