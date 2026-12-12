---
okf_version: "0.2"
title: "Token reshape (#127): permission matrix, authentication scenarios and compatibility, 2026-12-12"
description: "Ruling C-3: the proposed scopes per operation, the authentication scenarios a scoped bearer must meet, and who must change what. A proposal for decision, not implemented."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0020-offering-and-activations
  - adr/0022-contract-versions-start-at-0-x
  - adr/0034-local-and-hosted-deployment-options
  - adr/0041-containerized-configuration-model
  - plans/engineering-notes/charter-release-readiness-2026-12-12
audience:
  - profile: governance-lead
    guidance_text: Read "Decisions referred" for what must be ruled before the security contract changes.
  - profile: charter-service-contributor
    guidance_text: Read the matrix and the scenarios before you design or test scoped access.
  - profile: contract-consumer
    guidance_text: Read "Compatibility" for what your client would change.
---

<!-- cspell:ignore Enlightened -->

# Token reshape (#127): permission matrix, authentication scenarios and compatibility

**Status: a proposal for ruling C-3, not implemented.** The Architect, 2026-12-12 (release-runway rulings, C-3):
"Provide the proposed permission matrix, authentication scenarios and compatibility assessment. Plain bearer tokens
with operation-specific scopes appear promising, including `offering:write`, but the complete security contract
change has not yet been approved." Nothing on this page has been built, and no contract has changed.

## 1. Today

[documented, observed]

- **One security scheme**, `charterWorktreeToken` (`http`, `bearer`, no scopes), declared at the root of
  `contracts/charter/openapi.yaml`, so it covers every operation.
- **One token**, from `CHARTER_WORKTREE_TOKEN` or the container secrets file `charter.worktree-token`. Startup refuses a
  token passed on the command line or as a system property, one shorter than 32 characters, and a placeholder.
- **The check** is `WorktreeToken`, which stores the SHA-256 digest and compares in constant time. A missing or wrong
  token gets **401** with `WWW-Authenticate: Bearer`.
- **The browser and loopback guard** (`WorktreeGuard`) refuses an `Origin`, a `Sec-Fetch-*` header or a host that is not
  loopback with **403**, before the token check. Under the container profile it uses an allowed-hosts list, and
  `GET /actuator/health` needs no token (ADR-0041).
- **Consequence:** whoever holds the token can do everything, including registering and removing packs. A read-only
  consumer (an agent, a docs build) holds write power (First Light A1, gap G17).

## 2. Proposed permission matrix

Four scopes, as role names on each operation's security requirement. OpenAPI 3.1 allows role names for a scheme that
is not OAuth. Three operations need only a valid token. The matrix covers all 79 operations, generated from the bundled
contract of `main` `914d0e6`.

| Scope | What it grants | Operations |
| --- | --- | --- |
| *(any valid token)* | What the service is | `getApiRoot` (`GET /`), `getServiceInfo` (`GET /info`), `getOpenApiDocument` (`GET /openapi.yaml`): 3 |
| `offering:read` | Read the offering and any pack's content | `GET /offering`, `GET /offering/kinds`, and every `GET /packs/{packId}…`: the pack, its artifacts of every kind, asset payloads, mission types, steps and skeletons, glossary contexts and terms, references, the pack document, presets: 23 |
| `offering:write` | Change the offering | `POST /packs` (from a source), `PUT /packs/{packId}` (an archive), `DELETE /packs/{packId}`, the per-artifact `POST` and `PUT` of directives, paradigms, styleguides and toolguides, `DELETE /packs/{packId}/artifacts/{kind}/{artifactId}`, `PUT` and `DELETE /packs/{packId}/relationships`, and `GET /pack-registrations/{registrationId}`: 15 |
| `activation:read` | Read activations and the guidance in force | `GET /activations/{activationId}` and every `GET` under it: effective artifacts of every kind, references, graph, skipped report, tensions, packs, the action context, prompt and profile selection, role profile selection, model recommendation, vocabulary: 30 |
| `activation:write` | Create and change activations | `POST /activations`, `PUT` and `DELETE /activations/{activationId}`, and `PUT` and `DELETE` of its selections, exclusions and presets: 8 |

Choices in the matrix [recommendation]:

- **`offering:write` covers registration and pack removal.** D12 had no pack-write scope, so a holder of
  `activation:write` could register packs. Two facts strengthen the case:
  - registration changes what *every* activation over the pack sees (ADR-0085);
  - open-packs CI registers packs (`charter_service_check.py`), so it is a real holder of this scope.
- **`getPackRegistration` needs `offering:write`.** Only the writer that started the job needs to poll it, and the
  status names the pack, its revision and refusals.
- **The list of activations (`listActivations`, #723, drafted) needs `activation:read`.** It names every project's
  activation the service holds, so a per-activation entitlement (deferred below) would have to filter it to the
  holder's own activations. Under one token it shows nothing that token cannot already read by id.
- **A dry run (`dryRun=true`) still needs `offering:write`.** It writes nothing, but it spools and judges an untrusted
  upload with the same resources a registration uses.
- **`offering:read` and `activation:read` stay separate.** A docs build or a pack author needs the offering and no
  activation. An agent needs both.
- **The three unscoped operations stay behind a valid token**, as every operation is today. No operation becomes
  anonymous, apart from the container health check, which is already exempt.

### Typical holders

| Holder | Scopes |
| --- | --- |
| The local profile's one token: a person running their own service, First Light, every current script | all four |
| An agent reading guidance | `offering:read`, `activation:read` |
| A client that manages a project's active charter | `offering:read`, `activation:read`, `activation:write` |
| open-packs CI, or a pack author's publish job | `offering:read`, `offering:write` |
| A docs build reading pack content | `offering:read` |

## 3. Authentication scenarios

These are written as the `@contract` scenarios would assert them. The order of checks is browser guard, then token,
then scope, then everything else. That way a scope refusal reveals nothing about a resource, and the guard keeps its
precedence.

1. **No token**: 401, `WWW-Authenticate: Bearer`, on every operation. Unchanged.
2. **An unknown token**: 401. Unchanged.
3. **A browser-like request with a valid token**: 403 from the guard, in the local profile. It comes before the token
   check, as today.
4. **A token that holds the operation's scope**: the operation's normal answer.
5. **A token that lacks the scope**: **403** with a new refusal code, for example `scope_missing`, plus
   `WWW-Authenticate: Bearer error="insufficient_scope", scope="<the scope>"` (RFC 6750, section 3.1). Nothing is
   read or written. It comes **before** any lookup, so a refused token learns nothing about whether a pack or an
   activation exists. It also comes before the `503` of disabled registration.
6. **A read-only token** (`offering:read activation:read`):
   - reads the guidance in force;
   - `PUT /activations/{id}/selections/…` answers 403 `scope_missing` (`activation:write`);
   - `PUT /packs/{id}` answers 403 `scope_missing` (`offering:write`).
7. **A pack-writer token** (`offering:read offering:write`): registers a pack and polls its registration. Every
   `/activations…` operation answers 403.
8. **The three unscoped operations** answer any valid token. `getServiceInfo` keeps its role in a client's identity
   check.
9. **The local profile's single token** holds every scope. Every current scenario and script passes unchanged, apart
   from the renamed environment variable (section 4).
10. **The container health check** `GET /actuator/health` stays token-exempt (ADR-0041). Unchanged.
11. **Startup** refuses:
    - a token given on argv or as a system property, a short token and a placeholder (unchanged);
    - for a configured list of tokens, two entries with the same digest, an entry with no scope, or a scope the
      service does not know.
12. **Audit**: a registration attempt's audit line names the token's *name* and its scopes, never its value. A scope
    refusal is audited as a refused attempt.

Deferred, not in these scenarios [recommendation]: per-activation entitlement (D12's 404 for an activation the token
may not see), and an issuer-backed bearer (ADR-0034 decision 5).

## 4. Compatibility

**Who sends or reads the names that change** [observed, 2026-12-12]:

| Party | Today | What changes for it |
| --- | --- | --- |
| Core (`main` `b957e6d1`, tag `v4.0.0rc8`) | No HTTP path to the service; the charter service policy is `launchable=False`, "for shape only" | Nothing now. When it integrates, it obtains a bearer with the scopes it needs |
| open-packs CI (`scripts/ci/charter_service_check.py`, a hand-written HTTP client) | Starts the service with `CHARTER_WORKTREE_TOKEN`, sends the bearer, calls `GET /info` and `GET /offering`, and registers each pack with `PUT /packs/{packId}` and polls it | Three changes, all at its next charter pin bump: the env var name, the bearer it sends, and a token that holds `offering:write` (the local profile's single token does) |
| Charter's own scripts, deploy files and docs (`smoke-service.sh`, the usability run, `deploy/compose`, `run-in-a-container.md`) | The env var or the secrets file | Changed in the same pull request |
| Generated clients (Java okhttp-gson, Python) | Send the bearer through the generic setter (`setBearerToken`, `Configuration(access_token=…)`) | Unaffected when the scheme is renamed, as long as they use that setter. Code that names the scheme `charterWorktreeToken` must change. A 403 `scope_missing` arrives as an `ApiException`, as every refusal does |
| Released `contract-charter-v0.2.0-rc.1` to `rc.3`, `service-v0.1.0-rc.1` and `rc.3` | Carry the old scheme | No compatibility promise: ADR-0022 note R1, a candidate is never a baseline |

**Contract version** [documented]:

- The change is breaking for a generated client: the scheme is renamed, every operation gets a security requirement,
  and a refusal code is added.
- It can land in `0.2.0-SNAPSHOT` under `### Breaking`, because 0.2.0 has no final release (ADR-0022 R1), or in
  `0.3.0` (ADR-0022 D2).
- Before the first final tag it is cheap. After it, it costs a minor.
- ADR-0022 D6 makes the hosted-first reshape a precondition of 1.0.0.

**The rest of #127** (worktree identity and the project-config fingerprint) is in the
[compatibility assessment](/plans/engineering-notes/charter-release-readiness-2026-12-12/) and the message to the
dispatcher of 2026-12-12. In short:

- `Charter-Worktree` becomes `Charter-Instance`, and `ServiceInfo.worktree` becomes `instance`.
- `Charter-Source-Fingerprint` covers pack files only.
- No consumer reads any of these today.

These parts are independent of the scopes and can be ruled separately.

## 5. Decisions referred

1. **Approve the security contract change.** Not approved yet (C-3). Architect.
2. **Choose the scheme:** a plain `http` bearer with role-name scopes, recommended because it works with a static
   token now and an issuer later; or D12's `oauth2` with `openIdConnect`, which commits to an issuer before ADR-0034
   decision 5 is ruled. Architect.
3. **Fix the scope set and the matrix above:** `offering:write` for registration, and the three unscoped operations.
   Architect.
4. **Choose how the local profile names its token**: for example `CHARTER_TOKEN`, `charter.token`, and the secrets
   file `charter.token`. Operator.
5. **Choose when extra scoped tokens come**: a configured list of name, digest and scopes, so that an agent can hold
   a read-only token without an issuer. With the reshape, or later. Operator.
6. **Choose the version**: `0.2.0-SNAPSHOT` under `### Breaking`, or `0.3.0`; before the first final tag either way.
   Operator.
7. **Write a new ADR that replaces ADR-0020 D12**, recording what is ruled here and the supersession of ADR-0011
   decisions 2 and 4 and ADR-0018 decisions 8 and 9 (D12 is a "(default)", not a ruling). Operator.

**Effect on rc.4** [recommendation]: none of this is an rc.4 blocker. A release candidate gives no compatibility
promise, and the local profile keeps today's behavior. It should land before the first final tag.
