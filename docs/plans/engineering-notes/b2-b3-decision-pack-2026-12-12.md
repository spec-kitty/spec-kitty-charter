# Decision pack: B2 (token reshape, #127) and B3 (identifier collision, #704)

Prepared 2026-12-12 for the Architect's assessment. Draft; nothing here is built or ruled.

## 1. Purpose and how to read it

- This pack puts the open decisions of rulings C-3 (B2) and C-1 (B3) on one page, with a recommendation each.
- Sources: B2 = `8bce762:docs/plans/engineering-notes/token-reshape-c3-2026-12-12.md` ("C-3 note");
  B3 = `8ce086d:docs/plans/engineering-notes/identifier-collision-c1-2026-12-12.md` ("C-1 note");
  the contract at `914d0e6` (the matrix's base); issues #127 and #704 (neither has comments).
- Section 2 is the lens: four authorities. Sections 3 and 4 give each decision's options and consequences.
- Section 6 is the sheet to rule on, line by line. Anything not in a source is marked **[inferred]**.
- Counts checked: 79 operations, 12 scenarios, 7 decisions (B2), 5 decisions (B3). All match the sources.

## 2. The four authorities, kept apart

Operation counts come from the 79 operations of the contract at `914d0e6`, which I enumerated. They sum to 79.

| # | Authority | Definition | Operations (count) | Scope in C-3 note §2 |
| --- | --- | --- | --- | --- |
| A1 | Publisher / registration | Put pack content into the offering, change it, or remove it | `registerPackFromSource`, `registerPackFromArchive`, `deletePack`, `getPackRegistration`, 8 per-artifact writes (`registerPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPack{…}`), `deletePackArtifact`, `putPackRelationship`, `deletePackRelationship` (15) | `offering:write` |
| A2 | Compose and establish governance | Choose the packs an activation is built on (its closure roots), which fixes the governance in force; create or remove that activation | `createActivation`, `replaceActivation`, `deleteActivation` (3) | `activation:write` |
| A3 | Change an activation | Within an established closure, change what is selected or excluded | `selectActivationArtifact`, `unselectActivationArtifact`, `deactivateActivationArtifact`, `reactivateActivationArtifact`, `applyActivationPreset` (5) | `activation:write` |
| A4 | Consultation | Read the service, the offering, pack content and the guidance in force | 3 unscoped + 23 offering reads + 30 activation reads (56) | none, `offering:read`, `activation:read` |

**Where the source matrix conflates them:**

1. **A2 and A3 share `activation:write`** (C-3 note §2, 8 operations). A holder meant only to toggle selections can
   also re-point an activation to other packs, or delete it. The "client that manages a project's active charter"
   holder (§2, "Typical holders") gets both. [inferred: the split is my reading; the source does not discuss it]
2. **A1 reaches into A2 through composition side effects.** Registration "changes what *every* activation over the
   pack sees" (C-3 note §2, citing ADR-0085). Worse, an activation that names no packs closes over "every configured
   pack" (contract, `createActivation`), so every registration silently recomposes it. That default is B3's
   sub-decision 4 (section 4).
3. **A2 reaches into A1 in reverse.** A stored activation can veto a registration: the impact check refuses a pack
   that would break a stored closure (C-1 note, "What stays as it is"; ruling DM-01M6TQ67C9ZTNGZB9CY28JS54F). This
   is intended. It should be recorded as a deliberate cross-authority check, not left implicit.
4. **A4 depends on whole-configuration composition today.** `getOffering` and `listArtifactReferences` are consultation
   reads, but they compose every configured pack. So an unrelated A1 act can break consultation (#704). B3 fixes this.
5. `replaceActivation` is a full-document `PUT`. It carries the `packs` member (A2) and the selections (A3) in one
   body, so it cannot be split by operation alone. [inferred]

The charter (`.kittify/charter/charter.md`) has no vocabulary for these authorities. Its matches on "permission" and
"scope" concern sessions and review scope, not the service. The authority model would be new text.

## 3. B2: the #127 token reshape (ruling C-3)

### 3.1 The matrix, by authority and scope

Source: C-3 note §2, "Proposed permission matrix". It has 4 named scopes plus "any valid token": 5 columns.

| Scope (C-3 note) | A1 | A2 | A3 | A4 | Total | Matches the note's count |
| --- | --- | --- | --- | --- | --- | --- |
| any valid token | 0 | 0 | 0 | 3 | 3 | yes (3) |
| `offering:read` | 0 | 0 | 0 | 23 | 23 | yes (23) |
| `offering:write` | 15 | 0 | 0 | 0 | 15 | yes (15) |
| `activation:read` | 0 | 0 | 0 | 30 | 30 | yes (30) |
| `activation:write` | 0 | 3 | 5 | 0 | 8 | yes (8) |
| **Total** | 15 | 3 | 5 | 56 | **79** | yes (79) |

Not in the 79: `GET /actuator/health`, which stays token-exempt in the container profile (ADR-0041).

### 3.2 Contentious or open rows

Every other row follows mechanically from its group above.

| Operation id | Proposed scope | Why it is open | Ruled by |
| --- | --- | --- | --- |
| `registerPackFromSource` | `offering:write` | D12 had no pack-write scope, so `activation:write` could register. The note moves it to `offering:write` | B2-3 |
| `registerPackFromArchive` | `offering:write` | As above. Open-packs CI calls this one. A `dryRun=true` call also needs the scope, because it spools and judges an untrusted upload | B2-3 |
| `deletePack` | `offering:write` | A1 act that changes governance in force. The note does not say whether removal that breaks a stored closure is refused [inferred: not stated] | B2-3, B3-4 |
| `getPackRegistration` | `offering:write` | A read under a write scope. The note's reason: only the job's writer polls it, and the status names pack, revision and refusals | B2-3 |
| `putPackRelationship`, `deletePackRelationship` | `offering:write` | An `overrides` edge settles a sibling conflict, so this A1 act shapes composition. It is also the workaround B3 names for rc.4 | B2-3, B3 |
| `createActivation`, `replaceActivation`, `deleteActivation` | `activation:write` | A2 acts under the same scope as A3 (conflation 1) | B2-3 |
| `applyActivationPreset` | `activation:write` | A3, but with `force=true` it clears deny entries in bulk [inferred: may warrant noting, not a split] | B2-3 |
| `getApiRoot`, `getServiceInfo`, `getOpenApiDocument` | any valid token | The three unscoped rows. The note keeps them behind a token; none becomes anonymous | B2-3 |
| `getOffering` | `offering:read` | Scope settled; behaviour changes under B3 (failure isolation) | B3-3 |
| `listArtifactReferences` | `offering:read` | Scope settled; it composes every configured pack today, so an unrelated pack can break it | B3-2 |
| All 30 `activation:read` rows (e.g. `getActivation`) | `activation:read` | #127 asks for 404 `activation_not_found` on an activation the token may not see. The note defers this per-activation entitlement | B2-1 (accept the deferral) |

### 3.3 The 12 scenarios

Source: C-3 note §3. Check order: browser guard, token, scope, then everything else.

| # | Scenario | Actor | Expected outcome | Authority |
| --- | --- | --- | --- | --- |
| 1 | No token | Any caller | 401, `WWW-Authenticate: Bearer`, every operation. Unchanged | all |
| 2 | Unknown token | Any caller | 401. Unchanged | all |
| 3 | Browser-like request, valid token | Browser | 403 from the guard (local profile), before the token check | all |
| 4 | Token holds the scope | Scoped client | The operation's normal answer | all |
| 5 | Token lacks the scope | Scoped client | 403 `scope_missing` (new code), `WWW-Authenticate: Bearer error="insufficient_scope", scope="…"` (RFC 6750 §3.1). Before any lookup and before the 503 of disabled registration | all |
| 6 | Read-only token (`offering:read activation:read`) | Agent | Reads guidance. `PUT /activations/{id}/selections/…` and `PUT /packs/{id}` answer 403 | A4 allowed; A1, A3 refused |
| 7 | Pack-writer token (`offering:read offering:write`) | Open-packs CI, publish job | Registers and polls. Every `/activations…` call answers 403 | A1 allowed; A2, A3, activation reads refused |
| 8 | Unscoped operations | Any valid token | Answered. `getServiceInfo` keeps its role in a client's identity check | A4 |
| 9 | Local profile's single token | Person, First Light, scripts | Holds every scope. Everything passes except the renamed env var | all |
| 10 | Container health check | Orchestrator | `GET /actuator/health` stays token-exempt. Unchanged | none |
| 11 | Startup | Operator | Refuses argv or system-property tokens, short tokens, placeholders (unchanged); for a token list, duplicate digests, an entry with no scope, an unknown scope | config |
| 12 | Audit | Operator | Registration audit names the token's name and scopes, never its value; a scope refusal is audited as a refused attempt | A1 |

Deferred by the note: per-activation entitlement, and an issuer-backed bearer (ADR-0034 decision 5).
Scenarios 6, 7, 11 (list part) and 12 (token name) need more than one token. They depend on B2-5.

### 3.4 The 7 open decisions

Source: C-3 note §5. Owner as the note gives it.

**B2-1. Approve the security contract change.** Owner: Architect.
- Options: (a) approve now; (b) approve with the A2/A3 split of B2-3; (c) defer.
- Recommendation: **(b)**. ADR-0022 D6 makes the reshape a precondition of 1.0.0, and it is cheap before the first
  final tag (note §4). Accept the deferral of per-activation 404 hiding explicitly; #127's issue text asks for it.
- Consequences of approving:
  - Contract: the root `security` changes, every operation gets a requirement, and `CharterRefusalCode` gains
    `scope_missing`. `CHANGELOG ### Breaking` names each change.
  - Code: `WorktreeToken` gains a scope check after the token check; `WorktreeGuard` keeps its precedence.
  - Tests: new `@contract` scenarios 5–8, 11, 12; scenarios 1–4, 9, 10 must still pass.
  - Affected: generated clients regenerate; open-packs CI changes at its next pin bump; core is unaffected now
    (`launchable=False`).
- Consequence of (c): gap G17 stays open, so a read-only consumer still holds write power.

**B2-2. Choose the scheme.** Owner: Architect.
- Options: (a) plain `http` bearer with role-name scopes; (b) D12's `oauth2` with `openIdConnect`.
- Recommendation: **(a)**, as the note recommends. It works with a static token now and with an issuer later.
  (b) commits to an issuer before ADR-0034 decision 5 is ruled.
- Consequences of (a):
  - Clients that use the generic setter (`setBearerToken`, `Configuration(access_token=…)`) are unaffected by the
    scheme rename. Code that names `charterWorktreeToken` changes.
  - Scopes on an `http` scheme are allowed by OpenAPI 3.1, but some generators and linters may ignore them.
    [inferred] The `@contract` scenarios must carry the enforcement, not the tooling.
- Consequences of (b): the contract must name a token or discovery URL. The local profile needs an issuer or an
  exemption. Picking (a) now and moving to `oauth2` later is a second breaking scheme change. [inferred]

**B2-3. Fix the scope set and the matrix.** Owner: Architect.
- Options:
  - (a) the note's matrix as is (4 scopes);
  - (b) (a), but split `activation:write` into an A2 scope for `createActivation`, `replaceActivation`,
    `deleteActivation` (3) and an A3 scope for the selection, exclusion and preset writes (5) [inferred: not in the
    source];
  - (c) D12's set: no `offering:write`, registration under `activation:write`.
- Recommendation: **(b)**. It is the only option that keeps the four authorities apart. In all options, keep
  `offering:write` for registration, dry runs and `getPackRegistration`, and keep the three unscoped operations
  behind a valid token. `replaceActivation` takes the A2 scope always, since its body can change `packs`.
- Consequences of (b):
  - The matrix gets 6 columns (5 scopes plus "any valid token").
  - A client limited to A3 must use the sub-resource writes, not a full-document `PUT`.
  - Scenario 6 gains one row: an A3-only token is refused on `replaceActivation`.
  - Doing the split later moves operations out of a scope that clients already hold. That is breaking, so it must
    happen before the first final tag or never. [inferred]
- Consequences of (a): A2 and A3 stay conflated, and a selection-only agent can re-point governance.
- Consequences of (c): a pack publisher could also change activations, and an activation manager could also
  register packs. Open-packs CI (`charter_service_check.py`) is a real registrar, so it would need full write
  power.

**B2-4. Name the local profile's token.** Owner: Operator.
- Options: (a) rename outright, e.g. `CHARTER_TOKEN`, property `charter.token`, secrets file `charter.token`;
  (b) keep `CHARTER_WORKTREE_TOKEN`; (c) accept both names.
- Recommendation: **(a)**. "Worktree" contradicts #127's `Charter-Instance` rename. (c) is a legacy reader beside the
  new one, which the model rules forbid (AGENTS.md, "Model rules").
- Consequences of (a):
  - In the same pull request: `smoke-service.sh`, the usability run, `deploy/compose`, `run-in-a-container.md`.
  - Open-packs CI changes its env var at its next charter pin bump.
  - #704's `repro.py` and any First Light scripts that set `CHARTER_WORKTREE_TOKEN` stop starting the service.
    [inferred]
- Consequence of (b): no churn, but the name keeps a worktree assumption that #127 removes.

**B2-5. When do extra scoped tokens come?** Owner: Operator.
- Options: (a) with the reshape: a configured list of name, digest and scopes; (b) later.
- Recommendation: **(a)**. Without it, the only token holds every scope. Scopes would then be contract text that no
  deployment can use, and G17 stays open.
- Consequences of (a):
  - A configuration format for the list (property or secrets file).
  - Startup refusals (scenario 11) and audit by token name (scenario 12).
  - Scenarios 6 and 7 run against real configured tokens.
- Consequences of (b): scenarios 6, 7, 11 and 12 are testable only with test fixtures [inferred]. The agent and
  docs-build holders of §2 cannot be served until an issuer exists.

**B2-6. Choose the version.** Owner: Operator.
- Options: (a) `0.2.0-SNAPSHOT` under `### Breaking`; (b) `0.3.0`.
- Recommendation: **(a)**. 0.2.0 has no final release, and a release candidate is never a baseline (ADR-0022 R1). It
  also lets B3's contract changes (B3-2, B3-5) ride the same version. [inferred]
- Consequences of (a): `contract-charter-v0.2.0` final carries the scoped scheme. Clients pinned to rc.1–rc.3 break
  with no promise owed.
- Consequences of (b): 0.2.0 final ships with the unscoped scheme, and a second minor follows.

**B2-7. Write a new ADR that replaces ADR-0020 D12.** Owner: Operator.
- Options: (a) a new ADR; (b) amend ADR-0020 in place.
- Recommendation: **(a)**. D12 is a "(default)", not a ruling. The new ADR records the supersession of ADR-0011 D2,
  D4 and ADR-0018 D8, D9. It should also state the four-authority model, so later scopes map to it. [inferred]
- Consequences: a new ADR number; ADR-0020 D12 marked superseded; the ADR index updated. The authority model then has
  a home, which the charter lacks today.

**Not in the 7, but rulable separately** (note §4): `Charter-Worktree` → `Charter-Instance`, `ServiceInfo.worktree` →
`instance`, and pack-only `Charter-Source-Fingerprint`. No consumer reads them today.

**Effect on rc.4** (note §5): none of B2 blocks rc.4. It should land before the first final tag.

## 4. B3: the #704 identifier collision (ruling C-1)

**Endorsed already:** #704 is a composition incompatibility, not a breach of a global identity guarantee. ADR-0048
D10 makes ids unique across a compose; `v1` and `v3` share no closure (C-1 note, "Answer").

**Direction (b), in two sentences.** Composition is judged per closure on the surfaces that read it. Registration
never refuses a pack only because it collides with an unrelated pack that shares no closure with it (C-1 note,
"Decisions referred" 1).

Evidence (C-1 note, "Evidence", `main` `914d0e6`): `GET /offering`, an activation naming no packs, and an unrelated
pack's `listArtifactReferences` all answer 500 `pack_sibling_conflict`. Activations over `u` or `v1` alone serve 200.

### B3-1. Approve direction (b). Owner: Architect.
- Options: (a) refuse the colliding registration (#704's own "Expected"); (b) per-closure composition.
- Recommendation: **(b)**. (a) prohibits the coexistence of independently valid offerings, which the C-1 ruling
  excludes.
- Consequences of (b):
  - Registration and `ClosureImpactCheck` are unchanged. A registration that breaks a *stored* closure stays refused.
  - #704's "Expected" section is superseded. Its body should be updated when the fix lands.
  - A scenario pins the "no activation" case, as #704 asks.
- Consequences of (a): `ClosureImpactCheck` judges the whole-configuration compose. Open-packs could not register two
  independently valid packs whose ids collide at one level.

### B3-2. Resolve the references read over the pack's own closure. Owner: Operator, after B3-1.
- Options: (a) keep "the compose of the configured packs" (operator ruling of 2026-11-03); (b) resolve over the pack
  and its `depends_on` closure.
- Recommendation: **(b)**. A qualified reference may only name a pack in the writer's closure (ADR-0053 D7). A bare
  reference to an artifact only another pack holds is already refused at write (`pack_reference_unqualified`). So
  (b) loses no resolvable target. [inferred from the contract at `914d0e6`]
- Consequences of (b):
  - The description of `listArtifactReferences` changes (a contract change), and the 2026-11-03 ruling is replaced.
  - The resolver takes the closure of the pack, not the offering's compose.
  - A new scenario: an unrelated collision leaves this read at 200.
- Consequences of (a): any unrelated collision keeps breaking every pack's references read. That includes a docs
  build holding only `offering:read`.

### B3-3. Isolate failures in the offering, with open question 36. Owner: Operator.
- Options:
  - (a) keep composing every configured pack whole (500 on any conflict);
  - (b) compose each root's closure, report the closures that fail, and serve the rest;
  - (c) list packs without composing.
- Recommendation: **(b)**, as the note recommends, decided together with OQ36. The offering already "lists the
  packs, not a merged result" (contract, `getOffering`), so composing is only a check.
- Consequences of (b):
  - The `getOffering` description changes. The response likely gains a member naming failing closures and their
    refusal codes. [inferred: the note does not list B3-3 among contract changes]
  - Scenarios: a conflict between `v1` and `v3` leaves `u` listed and the answer 200.
- Consequences of (c): it hides broken combinations from the only whole-view read. [inferred]

### B3-4. The "nothing named" default (triage T9). Owner: Architect.
- Options:
  - (a) keep "every configured pack" and refuse it clearly when the packs are incompatible;
  - (b) require an activation to name its packs, and refuse an empty `packs` on write;
  - (c) resolve "nothing named" to an explicit pack list when the activation is written. [inferred: (b) and (c)
    are mine; the note only says "redefine"]
- Recommendation: **(b)** [inferred]. Under (a), one stored nothing-named activation brings back the global
  prohibition B3-1 rejects: it holds every pack, so it blocks every colliding registration. #704 shows this. It
  also keeps A1 silently recomposing A2's governance (section 2, conflation 2). (b) makes composing an explicit A2
  act.
- Consequences of (b):
  - The `ActivationConfig.packs` schema requires at least one entry. The `createActivation` and `replaceActivation`
    descriptions drop "every configured pack when it names none".
  - Stored nothing-named activations must be rewritten. There is no legacy reader (model rules).
  - #704's `PUT /activations/all {"schemaVersion":2}` becomes a 4xx. Clients that create empty activations must name
    packs.
- Consequences of (a): no schema change, but registration outcomes keep depending on whether such an activation
  exists.
- Consequences of (c): no client change, but the activation silently freezes the packs configured at write time.

### B3-5. The status of an activation write naming an incompatible combination. Owner: Operator.
- Options: (a) 500 as today; (b) a 4xx, e.g. 422 `pack_sibling_conflict`.
- Recommendation: **(b)**, on `createActivation` and `replaceActivation`. Reads keep the 500. The contract already
  does this for `pack_reference_*` codes: 422 on `putPackRelationship`, 500 on reads.
- Consequences of (b): the `x-refusal` operations of `pack_sibling_conflict` (and its siblings) gain the two writes
  at 422; new `@contract` scenarios; clients that treat 500 as "service broken" now see a request error.
- Consequences of (a): a client's invalid proposal reads as a server fault.

**Effect on rc.4** (C-1 note): none is a one-line fix, and B3-2 and B3-5 change the contract. If they miss rc.4, the
release notes state the limitation and the workaround: no colliding ids at one level, or an `overrides` edge in a
distribution pack.

## 5. Interactions between B2 and B3

1. **B3-4 decides whether A1 and A2 stay apart.** Under B3-4 (a), any `offering:write` holder recomposes every
   nothing-named activation without `activation:write`. B2-3 (b) separates A2 and A3. B3-4 (b) separates A1 from A2.
   Rule them together. [inferred]
2. **B3-2 and B3-3 make `offering:read` usable alone.** A docs build or pack author (B2's `offering:read`-only holder)
   is broken today by any unrelated collision. The holder B2 designs for only works once B3 lands.
3. **Cross-authority veto.** A stored activation (A2) can block a registration (A1) through the impact check. B2's
   scopes do not change this. A pack-writer token with no `activation:read` gets a 422 naming a closure it cannot
   read. Decide whether that refusal may name activations. [inferred]
4. **Check order.** B2 scenario 5 puts 403 `scope_missing` before any lookup. So a 403 comes before B3-5's 422 on an
   activation write, and before the 500 on composed reads. B3 scenarios must run with a token that holds the scope.
5. **Relationship writes settle compositions.** The B3 workaround (an `overrides` edge) is `putPackRelationship`, an A1
   act under `offering:write`. A pack publisher can thus settle a conflict between other packs' compositions. That
   is consistent with ADR-0048, but the new ADR (B2-7) should say so. [inferred]
6. **One version, one changelog.** B2-6 (a) and the contract changes of B3-2, B3-5 (and possibly B3-3) belong in the
   same `0.2.0-SNAPSHOT ### Breaking`. [inferred]
7. **Deferred entitlement.** B2 defers per-activation 404 hiding. B3-4 (b) gives every activation an explicit pack
   list, which a later entitlement could key on. [inferred]

## 6. Decision sheet

1. **B2-1** Approve the security contract change: **yes**, with the A2/A3 split of B2-3, and the per-activation
   404 hiding explicitly deferred.
2. **B2-2** Scheme: **plain `http` bearer with role-name scopes**, not `oauth2`/OIDC.
3. **B2-3** Scopes:
   - **`offering:write` for registration, dry runs and `getPackRegistration`;**
   - **split `activation:write` into an A2 scope (create, replace, delete) and an A3 scope (select, exclude,
     preset);**
   - **the three unscoped operations stay behind a valid token.**
4. **B2-4** Token name: **rename outright to `CHARTER_TOKEN` / `charter.token`, with no alias.**
5. **B2-5** Extra scoped tokens: **with the reshape**, as a configured list of name, digest and scopes.
6. **B2-6** Version: **`0.2.0-SNAPSHOT` under `### Breaking`**, with B3's contract changes in the same version.
7. **B2-7** ADR: **new ADR superseding ADR-0020 D12**; it also records the four-authority model.
8. **B3-1** Direction (b): **approve**; registration never refuses for want of a common closure.
9. **B3-2** References read: **resolve over the pack's own `depends_on` closure.**
10. **B3-3** Offering: **compose per root closure, report failing closures, serve the rest**; decide with OQ36.
11. **B3-4** "Nothing named": **require activations to name their packs** [inferred option]; rule with B2-3.
12. **B3-5** Activation write naming an incompatible combination: **422 `pack_sibling_conflict`**; reads keep 500.
