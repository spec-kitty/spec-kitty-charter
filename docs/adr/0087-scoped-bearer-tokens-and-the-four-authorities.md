---
title: "ADR-0087: Scoped bearer tokens: four authorities over the service, one scope per operation"
description: "Accepted 2026-12-12, amended 2026-12-13. Five role-name bearer scopes keep four authorities apart; modification never undoes an established choice."
doc_status: active
updated: 2026-12-15T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-12'
type: ADR
kind: ADR
related:
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0020-offering-and-activations
  - adr/0022-contract-versions-start-at-0-x
  - adr/0034-local-and-hosted-deployment-options
  - adr/0041-containerized-configuration-model
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
  - adr/0086-the-deployer-decides-how-the-charter-service-runs
  - api/service-contract
  - guides/run-in-a-container
audience:
  - profile: governance-lead
    guidance_text: Read this for the four authorities over the service, which scope grants each, and the trust boundary that stays open.
  - profile: charter-service-contributor
    guidance_text: Read this before you add an operation (it declares one scope, which must fit the operation's governance effect) or change how a token is checked.
  - profile: contract-consumer
    guidance_text: Read this for the scope each operation needs, the 403 scope_missing, and what your client changes.
  - profile: core-maintainer
    guidance_text: Read this for what core's seam must change when it integrates (the scheme name, the env var and the scopes it asks a deployer for).
---

<!-- cspell:ignore behavioural -->

# ADR-0087: Scoped bearer tokens: four authorities over the service, one scope per operation

## Status

**Accepted**, 2026-12-12. The Architect ruled B2-1 to B2-3 and the operator B2-4 to B2-7 of the token reshape's
decision pack (issue [#127](https://github.com/open-kitty/spec-kitty-charter/issues/127), ruling C-3), with the scope
names given with the rulings. The rulings are final; this record states them.

**This record supersedes:**

- [ADR-0020](/adr/0020-offering-and-activations/) **D12**, in its two bullets "Security scheme" and "Per-activation
  authorization". D12 was a "(default)", not a ruling. Its scheme (`oauth2` with `openIdConnect` discovery and the
  three scopes `offering:read`, `activation:read`, `activation:write`) is replaced by decisions 1 to 3 below, and its
  per-activation `404` is deferred (decision 7). D12's other three bullets (the browser and loopback guard as a local
  profile, `Charter-Worktree` to `Charter-Instance`, a fingerprint over pack files only) are not ruled here and stand
  as D12 states them.
- [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/) **decision 2**, where it conflicts: "every
  request carries a per-worktree token" becomes "every request carries a bearer token the service is configured with,
  and the token's scopes decide which operations it may call" (decisions 4 and 5). The trust model's "read operations
  only", already reworded by ADR-0011's amendment of 2026-10-19, is now carried by scopes: a token without a write scope
  can write nothing. **Decision 4** has no point this record changes: its headers stay on every answer, the new 403
  included, and its fingerprint inputs are D12's separate fingerprint question.
- [ADR-0018](/adr/0018-action-context-read-and-seam-access-surface/) **D9**, where it conflicts:
  - the scheme `charterWorktreeToken` becomes `charterToken`, and each operation declares its own requirement
    (decision 2);
  - "401 and 403 are shared `Problem` bodies without a charter code ... so no refusal code is added" holds for the
    guard's 403 and the 401 only: a scope refusal is a 403 with the new code `scope_missing` (decision 6);
  - the token comes from `CHARTER_TOKEN` (property `charter.token`), not `CHARTER_WORKTREE_TOKEN` (decision 4);
  - "the token is held in a type ... and compared over SHA-256 digests" now holds for every configured token
    (decision 5).
  The rest of D9 stands: the guard runs first, the browser checks are always on, argv and system-property tokens are
  refused, and the token is no identity proof of the server. **D8** (the fingerprint inputs) has no point this record
  changes.
- [ADR-0041](/adr/0041-containerized-configuration-model/) decision 3's names: the mounted secret is
  `charter.token`, the env var `CHARTER_TOKEN`, and a config tree may also set `charter.scoped-tokens`.

It resolves in part [ADR-0034](/adr/0034-local-and-hosted-deployment-options/) decision 5: the token format of a
deployment without an issuer. The login flow, an issuer-backed bearer, stays open.

## Context

Before this record the service had one token, `CHARTER_WORKTREE_TOKEN`, and whoever held it could do everything:
register and remove packs, create, re-point and delete activations, and read every activation. A read-only consumer,
such as an agent or a docs build, held write power (First Light, gap G17). D12 of ADR-0020 had sketched scopes, but
with an issuer the service does not have, with no scope for pack publication, and with one `activation:write` scope
that conflated two different acts.

The decision pack (section 2) separates four authorities over the service:

| # | Authority | What it does |
| --- | --- | --- |
| A1 | Publication | Put pack content into the offering, change it, or remove it |
| A2 | Composition and establishment | Choose the packs an activation is built on, which fixes the governance in force; create or remove that activation; undo or undermine a choice it has established (amended 2026-12-13) |
| A3 | Modification | Within an established closure, add to what is selected, leaving every established choice in force (amended 2026-12-13) |
| A4 | Consultation | Read the service, the offering, pack content and the governance in force |

A holder meant only to toggle selections (A3) must not be able to re-point an activation to other packs (A2), and a
pack publisher (A1) must not be able to change activations. The charter has no vocabulary for these authorities; this
record is their home.

## Decision

1. **Four authorities, kept apart.** A1 publication, A2 composition and establishment, A3 modification and A4
   consultation, as defined above. Publication authority is separate from composing governance and from modifying an
   activation. **Modify must not circumvent establishment**: an A3 write never changes which packs an activation is
   built on, so it never changes its closure. Selection, exclusion and preset writes are consequential: they need a
   write scope, never a read scope. Nor does an A3 write undo or undermine a choice the activation has established,
   directly or through its effect (the amendment of 2026-12-13, B2-3's compose guarantee).
2. **A plain `http` bearer scheme with role-name scopes** (B2-2). The scheme is `charterToken` (`type: http`,
   `scheme: bearer`); no name says "worktree". Every operation declares exactly one security requirement on it, with
   no scope or with exactly one role name. OpenAPI 3.1 allows role names on a scheme that is not OAuth. The service
   decides which scopes a token holds from its configuration; no client asks for them. Rejected: D12's `oauth2` with
   `openIdConnect`, which commits to an issuer before ADR-0034 decision 5 is ruled, and needs an issuer or an exemption
   in the local profile.
3. **Five scopes and the matrix** (B2-3, as amended on 2026-12-13). Over the 81 operations of the contract (80 when
   ruled; `getEffectiveConsultationContext` joined the `activation:read` row on 2026-12-15,
   [ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)):

   | Scope | Authority | Operations | Count |
   | --- | --- | --- | --- |
   | *(any valid token)* | A4 | `getApiRoot`, `getServiceInfo`, `getOpenApiDocument` | 3 |
   | `offering:read` | A4 | `getOffering`, `getKindTaxonomy` and every `GET` under `/packs/{packId}` | 23 |
   | `offering:publish` | A1 | `registerPackFromSource`, `registerPackFromArchive` (a `dryRun` included), `getPackRegistration`, `deletePack`, the eight per-artifact writes, `deletePackArtifact`, `putPackRelationship`, `deletePackRelationship` | 15 |
   | `activation:read` | A4 | `listActivations`, `getActivation` and every `GET` under `/activations/{activationId}` | 32 |
   | `activation:compose` | A2 | `createActivation`, `replaceActivation`, `deleteActivation`, `unselectActivationArtifact`, `deactivateActivationArtifact`, `reactivateActivationArtifact` | 6 |
   | `activation:modify` | A3 | `selectActivationArtifact`, `applyActivationPreset` | 2 |

   - `replaceActivation` takes `activation:compose` always: it is a full-document `PUT` whose body carries `packs`,
     so it cannot be split by operation. A client limited to A3 uses the sub-resource writes.
   - `applyActivationPreset` takes `activation:modify`. A preset names artifacts of the closure the activation already
     holds and expands into `selected`; it never adds or removes a pack (a preset member the closure does not hold is
     `422 activation_invalid`). Like every write other than a create, it also drops a version pin no pack holds any
     more into `droppedPins` (ADR-0085 decision 2, ADR-0059 B1): that reconciles the stored document with a closure
     the pin already no longer constrained, and adds no pack. A replacing preset (`replace: true`) also needs
     `activation:compose`, and a select or an additive preset whose effect would undermine an established choice is
     refused naming it; see the amendment of 2026-12-13.
   - `unselectActivationArtifact`, `deactivateActivationArtifact` and `reactivateActivationArtifact` take
     `activation:compose` always: each undoes a choice the activation has established (the amendment of 2026-12-13).
     A client limited to A3 selects and applies presets.
   - A dry run and `getPackRegistration` take `offering:publish`: a dry run spools and judges an untrusted upload
     with the resources of a registration, and only the writer that started a registration needs to poll it.
   - The three operations that say what the service is stay behind a valid token; none becomes anonymous.
     `GET /actuator/health` stays token-exempt under the container profile (ADR-0041 decision 7); it is no operation
     of the contract.
   - A path the contract does not have requires every scope, so only a token that holds them all learns that it is
     unknown (a `404`); any other token gets `403 scope_missing`.
4. **The local token is renamed, with no alias** (B2-4). The env var is `CHARTER_TOKEN`, the property
   `charter.token`, the container's secrets file `charter.token`. `CHARTER_WORKTREE_TOKEN` is no longer read. This
   token holds every scope, under the name `charter-token`. Its start-up refusals are unchanged: a token on the
   command line or as a system property, one shorter than 32 characters, a blank one and a placeholder.
5. **Scoped tokens come with the reshape** (B2-5). `charter.scoped-tokens` (env `CHARTER_SCOPED_TOKENS`, secrets
   file `charter.scoped-tokens`) lists further tokens, one entry per line or per `;`, a line starting with `#` a
   comment:

   ```text
   <name> sha256:<64 lowercase hex digits> <scope> [<scope> ...]
   ```

   - The name is what the audit log calls the token: a lowercase letter or digit, then up to 63 lowercase letters,
     digits, dots, dashes or underscores. `charter-token` is the local token's.
   - The digest is the SHA-256 of the token's UTF-8 bytes. The list never holds a token, so it is no secret and may
     come from any source; each token is held by its client alone.
   - The start is refused, naming the entry by position and name and never by digest, for a malformed entry, an entry
     with no scope, an unknown scope, two entries with one name, and two tokens with one digest, `charter.token`'s
     included. The list needs `charter.token`: under the development flag without a token it fails the start.
   - A presented credential is compared with every configured digest in constant time, whichever matches.
6. **The order of the checks, and the scope refusal.** The guard judges, before the request is routed and before
   anything is read: the browser and the host (`403`, no code), then the token (`401`, `WWW-Authenticate: Bearer`),
   then the scope. A token without the operation's scope is **`403`** with the new `CharterRefusalCode`
   **`scope_missing`** and `WWW-Authenticate: Bearer error="insufficient_scope", scope="<the scope>"` (RFC 6750,
   section 3.1). It comes before any lookup, so a refused token learns nothing about whether a pack, a registration
   or an activation exists, and before the `503` of switched-off registration. The scope is judged from the method and
   the path alone (`OperationScopes`), each path segment decoded as the router decodes it.
7. **Per-activation visibility is deferred, and the trust boundary is stated** (B2-1). D12's per-activation
   entitlement, a token entitled to a set of activation ids with `404 activation_not_found` for any other, is not
   built. A scope is granted per operation, not per resource: **a token that holds `activation:read` reads every
   activation the service stores, and one that holds `activation:compose` or `activation:modify` writes any of them.**
   A deployer who serves several projects from one service (ADR-0086) and hands a token to a client of one project
   gives it every project's activations within its scopes. A deployer who needs isolation runs one service per project
   until entitlement is built. The contract's security scheme says so.

   **What each read scope reaches.** A scope is granted per operation, and the operations of the governance in force
   serve the content of the items an activation adopts: `getEffectiveSkill` (a prompt skill's body),
   `getEffectiveAssetPayload`, the glossary, mission type, step and skeleton reads, `getEffectiveStepPrompt`, and the
   routing catalog and agent profile reads. So **`activation:read` reaches the content of the items its activation
   adopts (the content in force); `offering:read` reaches the whole offering**, every pack's content whether or not
   an activation adopts it. An effective read's `include=body` (I-1 J5) takes the same scope as the read it extends,
   `activation:read`, and no `offering:read` is required: it returns content that read already reaches, and the
   record claims no boundary that is not there (dispatcher decision, 2026-12-13, under B2-1). `include=considerations`
   is under `activation:read` as well.
8. **Audit by name** (scenario 12). A registration or removal attempt's audit entry names the credential's kind, the
   token's configured name and its scopes, never its value or digest. A scope refusal of such an attempt is entered as
   `refused:403`.
9. **Version** (B2-6). The change lands in contract `0.2.0-SNAPSHOT` under `### Breaking`: the scheme is renamed,
   every operation gets a requirement, and a refusal code is added. 0.2.0 has no final release, and a release
   candidate is never a baseline (ADR-0022 R1).

## Amendment 2026-12-13: modification adds; undoing an established choice needs `activation:compose`

Decision 3 above said a preset only expands into `selected` and drops stale pins. Journey J3 showed that a preset also
removed selections: each `selected.<kind>` it listed became exactly its members, and the answer did not say which ids it
removed. B2-3 says modification must not circumvent establishment or replacement. The dispatcher ruled the preset half
first. The piecemeal route that ruling left open, a modifier unselecting or excluding composed selections one write at
a time, was referred to the Architect, who approved the stronger guarantee on 2026-12-13, verbatim:

> Approved: implement the stronger B2-3 guarantee. Unselecting, excluding and replacing established selections require
> compose authority. Modify authority must not provide an alternative route to circumvent that restriction. One
> qualification: consider effective consequences, not merely operation names. Additive selections, additive presets
> and pin changes must not indirectly undermine established choices through overrides, conflicts or revision
> substitution. Preserve legitimate additive modification without granting implicit replacement authority. Choose a
> proportionate enforcement mechanism; routine implementation decisions remain delegated. Include representative
> behavioural verification of direct and indirect circumvention.

**The compose guarantee.** A token that holds `activation:modify` and not `activation:compose` may add to what an
activation has established. It may never undo or undermine it.

- **Established choices.** They are judged on the document a write starts from: the stored one less its stale ids and
  unheld pins (rule W11). They are every selection and every exclusion (deny entry) it holds, and every artifact its
  in-force resolution puts in force (selected, required or locked).
- **The direct routes are composing, and declare it.** `unselectActivationArtifact` and `deactivateActivationArtifact`
  undo a selection. `reactivateActivationArtifact` undoes an exclusion, which is a composed choice like a selection.
  Each declares `activation:compose` as its one requirement, so the guard refuses a modifier `403 scope_missing` from
  the method and the path, before the `428`, the `404` and the `412`. The matrix of decision 3 is amended: six
  operations under `activation:compose`, two under `activation:modify`. A composer could already write any selection
  with `replaceActivation`, so it gains no power from them.
- **A replacing preset** (`PresetApplication.replace: true`) makes each kind it lists exactly its members, which is
  composing, so it also needs `activation:compose`. The scope depends on the body: the service judges it once the body
  is read and before anything is looked up, and answers it as the guard does. The operation's requirement stays
  `activation:modify`; its description states the second scope.
- **The indirect routes are judged by their effect.** A preset is additive by default: its members join each kind it
  lists. A select and an additive preset stay under `activation:modify`. Once the change is computed and the document
  rules and the slot check have passed, the shared write flow (`ActivationWrites`) compares the document with the one
  the write starts from, over the in-force resolution the service already computes (`EstablishedChoices`). For a token
  without `activation:compose` the write is refused `403 scope_missing` naming that scope, with `WWW-Authenticate:
  Bearer error="insufficient_scope", scope="activation:compose"`, when it would do any of the following. Nothing is
  stored. Its detail is its own, since the operation does not require the scope: it says that this write needs
  `activation:compose` and names each choice it would undermine.
  - Remove a selection, or add an exclusion.
  - Clear an exclusion: a select clears its target's own, and `includeDeactivated` and a preset's `force` clear others.
  - Leave an artifact in force before it overridden after it, or out of force for any other reason. An override comes
    from an `overrides` edge of a selection, a preset member or what a cascade reaches, and a required artifact is
    judged as any other. An overrider with conditions (L22) is judged as one without: its target stays in force,
    marked `conditionally_overridden`, but every reader whose environment meets the conditions has it replaced, so an
    override under a condition is still an override, as a conflict under a condition is still a conflict.
  - Put an artifact in force in a tension with one in force before it that nothing in force reconciles (a conflict).
    A tension that states a condition (`when`) is judged as one that does not: a conflict under a condition is still
    a conflict, and the refusal only routes the write to a holder of `activation:compose`.
  - Put in force an agent profile that can take a role, as its primary role or an alt-role, that an agent profile in
    force before the write can take, whatever the conditions of either. The role is judged by its structure, not by
    a selection. Which profile a selection read picks depends on the environment the reader states (I-1 A2: its
    `env` facts, each facet with one value or several, against `any_of` and `none_of` conditions), and a new
    competitor for an established role wins it in some environment, by applicability, tier, `specializes_from`
    depth, `routing-priority` or a tie. So the rule is sound for every reader's environment; it costs one pass over
    the roles of the profiles in force, whatever the facets and their values; and it is conservative: it refuses a
    competitor even where no reader would let it win, and routes that write to a holder of `activation:compose`. The
    roles come from the profiles in force, which the kernel's `RoleBearer` describes, so no slice port is needed. The
    refusal names the role and the competitor, such as `agent_profile:reviewer-java would compete for the role
    reviewer, which agent_profile:reviewer-ann fills`. A profile for a role no established profile can take stays
    allowed, and so does an addition that is not a profile. The same holds for an addition that changes the
    in-force `specializes_from` ancestors of an established profile which shares a role with another established
    one: depth ranks before `routing-priority`, so a deeper chain may hand it the role, and the refusal names the
    profile it would take the role from.
    This conservative choice is deliberate and accepted by the Architect (2026-12-13): a modify-only write cannot
    add any profile able to take a role an established profile fills, even one that would never win it. The Architect
    may revisit it later.

  A write that only adds, leaving every established choice in force as it was, stays allowed; so does a no-op, which
  stores nothing. A token that holds `activation:compose` is not judged so. Only these two operations are judged: the
  other activation writes require `activation:compose` already.
- **Pins.** A write never changes `packs` other than by dropping a pin no pack holds (decision 3, B1). The in-force
  resolution does not consult pins (ADR-0085 decision 2), and a write reads one snapshot of the closure (rule W9). So
  no version in force changes within a write: the drop is reconciliation and stays allowed under `activation:modify`.
  No pin or revision substitution can happen within a write today, so none is tested; what another artifact can take
  the place of an established choice through is an `overrides` edge or a role's selection, which the effect check
  refuses. If pins become honoured, the drop of a pin that still constrains the closure is a substitution and needs
  `activation:compose` (Risks, "A dropped version pin").
- Each entry of an `ActivationChange.applied` says whether the write `added` or `removed` it, so a removal is never
  silent.

## Consequences

### Positive

- A read-only consumer can hold a read-only token: gap G17 closes for a configured deployment.
- Open-packs CI can hold a publisher token (`offering:read offering:publish`) that cannot touch activations.
- A selection-only client cannot re-point governance, and a publisher cannot change an activation.
- The scheme works with a static token now and with an issuer later: an issuer would mint tokens with the same role
  names.
- The authority model has a home; a later scope maps to one of the four authorities.

### Negative

- Every client that names the scheme `charterWorktreeToken`, or sets `CHARTER_WORKTREE_TOKEN`, changes. Open-packs CI
  changes its env var at its next charter pin bump; core is unaffected now (`launchable=False`).
- A client limited to A3 cannot use the full-document `PUT`, and cannot unselect, exclude or re-activate: it selects and
  applies presets, and a write whose effect would undermine an established choice is refused (the amendment of
  2026-12-13). A client that curates an activation holds both `activation:compose` and `activation:modify`.
- Scopes on an `http` scheme may be ignored by some generators and linters; the `@contract` scenarios
  (`scopes.feature`, `every-operation.feature`) and `OperationScopesContractTest` carry the enforcement.

### Risks

- **The trust boundary of decision 7.** Mitigation: it is stated in the contract and here; per-activation
  entitlement is a later, additive record keyed on the explicit pack list of an activation.
- **A stored activation still vetoes a registration** through the closure impact check (A2 over A1), and a publisher
  without `activation:read` gets a `422` naming a closure it cannot read. This cross-authority check is deliberate
  (decision DM-01M6TQ67C9ZTNGZB9CY28JS54F); whether such a refusal may name activations is not decided here.
- **A1 still shapes composition.** A registration changes what every activation over the pack sees (ADR-0085), an
  `overrides` relationship (`putPackRelationship`, `offering:publish`) can settle a conflict between other packs'
  compositions (ADR-0048).
- **A dropped version pin.** Decision 3 counts the drop of an unheld pin on an A3 write as reconciliation. If pins
  become honoured (ADR-0085 decision 2's gap closed), an A3 write must not drop a pin that still constrains the
  closure: that drop substitutes a revision, which the compose guarantee of the amendment of 2026-12-13 reserves to
  `activation:compose`; that record must revisit this point.
- **A modifier's write drops stale ids** (rule W11), as every write does. During a re-registration window, when a
  pack is briefly registered without an artifact a composer selected, a modifier's write can therefore drop that
  selection for good, though it is stale only for the moment. This predates the compose guarantee, which treats the
  drop as reconciliation; making it composing is out of this amendment's scope.
- **The effect check costs further in-force resolutions**: the session keeps one query's answer, and the check asks
  the document the write starts from and the one it would store in turn, so a modify-only write resolves two to four
  more times (four when it puts an agent profile in force, whose roles and ancestors are read per document), plus a
  tensions read when it puts an artifact in force. Each is bounded by the closure. It runs only for a token without
  `activation:compose`.
- **A modifier's write drops stale deny entries** (rule W11) as well as stale selections. When a re-registration
  briefly removes an excluded artifact, a modifier's write can drop its exclusion for good, so the artifact, if it is
  required or locked, comes back into force when the pack does. The drop is measured outside `cleared`, as
  reconciliation; making it composing is out of this amendment's scope.
- **A refusal names what is in force.** Its detail names established choices, what overrides them, tensions and roles,
  so a token with `activation:modify` and without `activation:read` learns from refused writes, which store nothing,
  some of what a read would show it. A deployer who issues `activation:modify` without `activation:read` accepts
  this.

## Alternatives considered

### The note's matrix as is (one `activation:write`)

Keeps A2 and A3 conflated: a selection-only agent could re-point governance. Splitting later moves operations out of a
scope clients already hold, a breaking change after the first final tag.

### D12's set (no publication scope)

A pack publisher could also change activations, and an activation manager could register packs. Open-packs CI would
need full write power.

### `oauth2` with `openIdConnect` (D12)

Commits to an issuer before ADR-0034 decision 5 is ruled; picking it now and changing later is a second breaking
scheme change.

### Accept both `CHARTER_TOKEN` and `CHARTER_WORKTREE_TOKEN`

A legacy reader beside the new one, which the model rules forbid (AGENTS.md, "Model rules").

## Not decided here

- Per-activation entitlement (decision 7).
- An issuer-backed bearer and the login flow (ADR-0034 decision 5).
- `Charter-Worktree` to `Charter-Instance`, `ServiceInfo.worktree` to `instance`, and a pack-only
  `Charter-Source-Fingerprint` (ADR-0020 D12's remaining bullets; issue #127's other parts).

## References

- Decision pack B2/B3, 2026-12-12 (branch `claude/b2-b3-decision-pack`), sections 2 and 3.
- Token reshape note C-3, 2026-12-12 (`docs/plans/engineering-notes/token-reshape-c3-2026-12-12.md` at `8bce762`).
- RFC 6750, section 3.1 (the `insufficient_scope` error).
- `contracts/charter/openapi.yaml` (`components.securitySchemes.charterToken`), `contracts/charter/scenarios/scopes.feature`.
