### Breaking

- **Scoped bearer tokens** (ADR-0087, issue #127). The security scheme `charterWorktreeToken` is renamed
  `charterToken` (still `type: http`, `scheme: bearer`), and every operation now declares exactly one security
  requirement on it: no scope for `getApiRoot`, `getServiceInfo` and `getOpenApiDocument` (any valid token), otherwise
  one of five role-name scopes: `offering:read` (23 operations: the offering and every pack read), `offering:publish`
  (15: the registrations, a dry run included, `getPackRegistration`, `deletePack`, the per-artifact writes,
  `deletePackArtifact` and the relationship writes), `activation:read` (31: every activation read, the list of activations included),
  `activation:compose` (3: `createActivation`, `replaceActivation`, `deleteActivation`) and `activation:modify` (5: the
  select, unselect, deactivate and reactivate writes and `applyActivationPreset`). A token that does not hold the
  operation's scope is refused **403** with the new `CharterRefusalCode` **`scope_missing`** and
  `WWW-Authenticate: Bearer error="insufficient_scope", scope="<the scope>"` (RFC 6750, section 3.1), declared on the
  shared `Forbidden` response with the new header `WwwAuthenticateInsufficientScope`. The guard judges it after the
  browser check and the token, before any lookup and before the 503 of switched-off registration; a path no operation
  has requires every scope. A scope covers every resource of its operations: per-activation visibility is deferred, so
  a token with `activation:read` reads every activation. What a consumer has to change: code that names the scheme
  `charterWorktreeToken` names `charterToken` (a client that sets the token through the generic bearer setter is
  unaffected); a client handles `403 scope_missing` as "ask the deployer for a token with this scope"; a client limited
  to `activation:modify` changes an activation through the five sub-resource writes, not `replaceActivation`.
  What core's seam must change when it integrates: start or reach the service with `CHARTER_TOKEN` (the property
  `charter.token`, the secrets file `charter.token`; `CHARTER_WORKTREE_TOKEN` is no longer read), and ask the
  deployer for a token holding the scopes it calls (`offering:read activation:read` to consult, plus
  `activation:compose` and `activation:modify` to manage a project's active charter), or use `charter.token`, which
  holds every scope.
- The contract scenarios follow (ADR-0087). New `scopes.feature`: the suite's scoped tokens (`reader`, `publisher`,
  `modifier`, `composer`, configured through `charter.scoped-tokens`) call what their scopes cover and are refused the
  rest with `403 scope_missing`, before any lookup and before the 503 of switched-off registration.
  `every-operation.feature` gains the outline "<operation> with a token that lacks its scope <scope> is a 403
  scope_missing", one row per scoped operation (77). The step "without the worktree token" is renamed "without a
  token", in `SecuritySteps` and the archive upload step, with no alias; new steps: `Given I use the token "<name>"`,
  `When I <method> "<path>" with the token "<name>"` (also `... and the header "<name>": "<value>"`) and
  `Then the response asks for the scope "<scopes>"`. Retitled or reworded for the token's new name, with no change to
  what they assert: `root.feature` ("The root needs a token"), `offering.feature` ("The offering needs a token"),
  `security.feature` (its feature description and wrong-token value), `activation-register-guards.feature`,
  `registration/whole-pack-registration.feature` and `journeys/journey-10-host-centrally.feature`. `errors.feature`
  lists `scope_missing` among the raised codes.
