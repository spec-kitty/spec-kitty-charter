---
title: Service lifecycle
description: How the charter service runs — the deployer picks the arrangement; loopback, a bearer credential, fingerprint freshness and failing closed hold in every one.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Architecture
kind: Explanation
related:
  - adr/0018-action-context-read-and-seam-access-surface
  - architecture/overview
  - architecture/strangler-transition
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0041-containerized-configuration-model
  - guides/run-in-a-container
  - adr/0038-one-configuration-root-a-directory-per-domain
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0061-one-replica-per-deployment
  - adr/0086-the-deployer-decides-how-the-charter-service-runs
  - plans/first-light
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for scope, binding, freshness and fallback of the running service.
  - profile: contract-consumer
    guidance_text: Read this to know how the service is reached and what happens when it is stale.
---

# Service lifecycle

How the service runs: the deployer decides who starts it, what it serves and how long it runs; in the local deployment option it is bound to loopback, guarded by a capability credential, kept fresh by source fingerprints, and failing closed when it cannot answer.

> **Status:** design only, from core ADR [`2026-10-03-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md) ("Service boundary") and the sibling model in core ADR [`2026-10-01-2`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-01-2-mission-status-read-api-and-dashboard-extraction.md) (the Mission Status Read API). The launcher, failure, handshake and freshness rules below are provisional decisions of 2026-10-19 ([ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/)). Since 2026-12-12 [ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/) makes the lifecycle the deployer's choice; the per-worktree daemon is one supported arrangement. [What the labels mean](/#status).

Apart from [Deployment arrangements](#deployment-arrangements), this page describes the **local** deployment option. [ADR-0034](/adr/0034-local-and-hosted-deployment-options/)
adds a **hosted** option: the CLI calls a configured endpoint with a standard login token and fails
closed when it is unreachable. Its container configuration is decided in
[ADR-0041](/adr/0041-containerized-configuration-model/) (the `container` profile); its login flow
is not yet decided.

Under the `container` profile, the service reads `application-container.yaml`:

- **Bind.** It listens on all interfaces on port 8080.
- **Secrets.** It imports a required secrets directory, `/run/secrets` by default:
  - A container without the directory does not start.
  - A secret is a file named after its property, such as `/run/secrets/charter.token`, or an env var, which
    outranks the file.
  - A file in the directory may set only the token, the scoped-token list (`charter.scoped-tokens`) and
    `charter.container.*` keys.
- **Host names.** The request guard accepts the names in `charter.container.allowed-hosts` instead of the loopback
  names.
- **Health check.** `GET /actuator/health` answers up or down without the token. Every other path needs it.
- **One replica.** A deployment runs one replica ([ADR-0061](/adr/0061-one-replica-per-deployment/)).
- **How-to.** [Run the service in a container](/guides/run-in-a-container/).

## Deployment arrangements

The service is deployed independently, and the deployer decides its lifecycle: who starts and stops it,
what it serves and how long it runs ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/)). Supported arrangements include:

- **per person**: a person starts it and keeps it across projects ([below](#one-service-per-person));
- **per project or per worktree**: a client starts it for one project or worktree and stops it when done
  ([below](#one-service-per-worktree));
- **started by a client tool**, core's launcher among them ([Who starts it](#who-starts-it));
- **self-hosted or in a container** for a team (the `container` profile above).

No arrangement is a prerequisite of another, or of the service's correctness. These guarantees hold in
every arrangement: it fails closed ([Failure](#failure-the-seam-fails-closed)); every request carries a
bearer credential, taken from the environment or a secrets file, never from the command line; a local
deployment keeps loopback and the browser guard, and a container the `container` profile's rules
([Binding and access](#binding-and-access)); and one process writes a configuration root
([One writer per pack](#one-writer-per-pack)). The start interface (configuration root, port, token, and
where to find the running service) is delivery slice M1.

## One service per person

A person starts the service, by hand or with a script, and keeps it across projects.
[First Light](/plans/first-light/) runs this arrangement, as the operator ruled on 2026-12-01, and since
2026-12-12 it is a supported arrangement ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/)). The port, token and registration settings are the R6
baseline ([First Light, Baseline](/plans/first-light/#baseline-r6)); the start interface and script are
delivery slice M1, not yet fixed:

- **Scope.** One service per person, kept running across projects and sessions. The answers then come
  from that person's packs and activations, not a worktree's. Each activation is its own document
  (ADR-0084), but anyone holding the token can read all of them; scoped access is
  [#127](https://github.com/open-kitty/spec-kitty-charter/issues/127).
- **Who starts it.** The person, with a start script. It needs no
  launcher ([#70](https://github.com/open-kitty/spec-kitty-charter/issues/70)) and no cutover
  ([#69](https://github.com/open-kitty/spec-kitty-charter/issues/69)).
- **Port and token.** The service keeps port 0, so it takes a free port at each start; the script
  reads that port from the `Tomcat started on port N` log line into a file. The script exports the
  token from a private mode-600 file as `CHARTER_TOKEN`; the service still reads the token
  only from the environment. The binding and access rules below hold unchanged.
  A service kept running across projects gives a port squatter longer to receive the token; the
  residual risk is local processes that run as the same user.
- **Registration.** The script turns on registration (`charter.registration.enabled`, off by
  default) and the filesystem pack source. A hand edit under the configuration root while a
  registration commits is then a second writer ([One writer per pack](#one-writer-per-pack)).
- **Two stated points (R5).** A pack update applies at once to an existing activation that names the pack
  without a version, with no explicit adoption. [ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/) makes this the default and keeps a deliberate
  pin, which the service does not yet honor. How to reconstruct what applied earlier is open (ADR-0085 decision 5), and `governanceFingerprint` shows a change as an
  experimental signal. The one limitation: a file that does not load refuses the offering for every pack, while pack-scoped and activation reads judge only
  what they name; a file the fingerprint cannot read refuses every read ([Freshness](#freshness)). The
  provenance of what applied at the time and the limitation are open questions ([open question 36](/plans/open-questions/); row 35 decided by ADR-0085; [First Light, Known
  limitations](/plans/first-light/#known-limitations-r5)).

## One service per worktree

In this arrangement each worktree gets its own service. Each worktree can carry different packs and a
different active charter, so a process shared between worktrees in this arrangement would answer from
the wrong inputs. A service instance, its endpoint, process identity, credential, source fingerprints
and compiled state belong to one worktree and are never shared implicitly.

## One writer per pack

Only one process writes a pack: the one service over its configuration root. Several writer processes over one
pack are not supported. The [design notes](/plans/pack-ecosystem-design-notes/#lower-impact-items-defaults-for-the-formalization-pass)
recorded that as the default for [#183](https://github.com/open-kitty/spec-kitty-charter/issues/183), and the
operator confirmed it on 2026-11-02. ADR-0053 does not name #183. Its decision 24 takes only ADR-0050's
lower-impact items.

- **Why.** A registration holds the pack's write lock across its load, its `If-Match` check and its
  commit. That lock is per JVM (`PackWriteLocks`). It serializes requests inside one service, but not
  other processes. A commit copies the live pack directory, writes into the copy and swaps it in by two
  renames (`PackCommitStore`).
- **What a second writer breaks.**
  - Two processes can each copy the pack before either swaps. The later swap then discards the earlier
    commit, which was already acknowledged. `If-Match` does not help, because each process checks it
    only against what it sees.
  - Another process's listing can restore the old copy of this pack in the middle of this process's
    swap. The second rename then fails and the commit is refused, after the caller has been told nothing.
    [ADR-0038](/adr/0038-one-configuration-root-a-directory-per-domain/) accepts that as a residual.
  - A listing can rename directories in `packs/` while it repairs an interrupted commit (ADR-0038). So a
    second service over the same configuration root is a writer even if it only reads.
- **What counts as a second writer.** Any of these:
  - a second daemon on the same worktree;
  - a container that shares the configuration root's volume;
  - a replica over the same configuration root. A deployment runs one replica until a hosting option is chosen
    ([ADR-0061](/adr/0061-one-replica-per-deployment/));
  - a hand edit to a pack's directory while a commit is copying or swapping that pack. The swap moves the
    directory that holds the edit aside and deletes it;
  - `pack-doctor remediate` run on a pack of a root a service is serving: it rewrites the pack in place and takes
    no lock.
- **What enforces it.** A service takes an exclusive lock on `.charter-service.lock` in its configuration root
  when it starts, and holds it until it stops
  ([#349](https://github.com/open-kitty/spec-kitty-charter/issues/349)). A second service started on the same
  root refuses to start: "charter.config-root is in use by another charter service". The lock is the operating
  system's advisory file lock, so a service that crashes leaves nothing to clean up. The application contexts of
  one process share it, as they share the pack write locks, whichever spelling of the root each names.
  - A root that does not exist when the service starts is created and locked
    ([#729](https://github.com/open-kitty/spec-kitty-charter/issues/729)); nothing inside it is created until the
    first write. A root that cannot be created takes no lock, and logs a warning that the root is unguarded until the service restarts. Under the container profile the
    root is never created: it must be the mounted volume.
  - A root the service cannot write to has no writer to guard: it takes no lock, and logs a warning.
  - A root it can write to refuses the start when the lock file cannot be opened (another user's file), or when
    the file system refuses the lock (a network volume without locking).
  - On a network volume, a `nolock` or `local_lock` NFS mount grants locks per host only, so services on two hosts
    both start. On NFSv4 the lock of a crashed client persists for the lease (about 90 seconds), so a prompt restart
    is refused as in use until it expires.

  The lock does not catch a hand edit or `pack-doctor remediate`, and it does not make several replicas safe
  ([ADR-0061](/adr/0061-one-replica-per-deployment/)).

## Who starts it

The deployer decides ([Deployment arrangements](#deployment-arrangements)). Nothing in the service or its
contract may assume how it was started. Core does not start the service today: its policy for it is
recorded for shape only, with `launchable=False`, and core plans its integration for its 5.0 line.

When core's launcher is the starter, core's `specify_cli` layer launches, locates and stops the service, and hands the seam
an endpoint and a credential. The seam never manages the process. Core is the adapting consumer:
a launcher or lifecycle assumption in core must not change the service's contract, unless the service
itself violates a guarantee, which core escalates with evidence
([Roadmap, Core adapts to the contract](/plans/roadmap/#core-adapts-to-the-contract); operator,
2026-12-01).

In that arrangement, as [ADR-0011](/adr/0011-seam-runtime-fail-closed-daemon-and-freshness/) describes,
the service runs as a **daemon**, in CI too: started on first use in a worktree, stopped
after an idle period and when the worktree is removed. Because the seam receives only an
endpoint and a credential, the launcher can change later without touching the seam. A daemon
started by the CLI reopens the trust question core settled for the dashboard; the binding
rules below are how this one is scoped to its worktree in that arrangement, and ADR-0086 decision 3 makes that
scope the local profile's default, not a condition of every deployment.

## Binding and access

- Binds to `127.0.0.1` only. A request with an `Origin`, `Sec-Fetch-Site` or `Sec-Fetch-Mode`
  header, or a `Host` whose name is not `localhost`, `127.0.0.1` or `[::1]` (the port is not
  judged), is refused with 403. The `Origin` check alone would not stop DNS rebinding.
  Loopback-only HTTP is intended; do not change it to HTTPS in response to a static-analysis
  finding.
- Every request carries the bearer token (per worktree in the launcher arrangement), on every operation including `/info`. A
  missing, malformed or wrong token is a 401 with `WWW-Authenticate: Bearer`. The guard runs
  first, before any file is read, so an unknown path is a 401 and not a 404.
- A token holds scopes ([ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/)). `charter.token` holds
  every scope; `charter.scoped-tokens` lists further tokens by name, SHA-256 digest and scopes. A token without the
  scope an operation declares is a 403 `scope_missing`, judged after the token and before anything is looked up.
- The service refuses to start without a token of at least 32 characters, unless
  `charter.insecure-no-token=true` is set (development only; it warns at every start). It refuses
  a token that comes from argv or a system property, including through `spring.application.json`
  given on argv or with `-D`, and a token given as a placeholder (`CHARTER_TOKEN='${x}'`),
  which would resolve it from such a source. The environment (`CHARTER_TOKEN`) is the source; under the
  `container` profile a mounted file in the secrets directory is the other one.
- The token proves the client to the service, not the service to the client. The launcher's
  process identity is what identifies the server. Residual risks, for the launcher's security
  review (#70): a process that squats the port receives the token, and a derived worktree id is
  guessable.
- No secrets in responses.
- **Version handshake.** An info endpoint reports the contract version, the service's build
  version (`serviceVersion`, from `gradle.properties`), the worktree and the current input fingerprint.
  Every answer carries `Charter-Contract-Version` and `Charter-Worktree`; a 200 also carries
  `Charter-Source-Fingerprint`, once, and no refusal does. The seam refuses a service whose
  `major.minor` does not match the contract it was built against.
- The MCP adapter does not ship until a decision defines who may call it and how; the
  expected answer reuses this model (loopback, Host check, a token worktree-scoped by default). First Light
  puts a minimal read-only agent script first and decides on an adapter after use (operator,
  2026-12-01).

## Freshness

- The fingerprint covers, per configured pack in order, `pack.yaml`, every file of a loaded kind
  (every kind in the registry, `KindBindings`, at any depth), each followed by its companion files (a
  skill's body), and the declared graph inputs (root
  `*.graph.yaml` shards, then `drg/fragment.yaml`), each as its path under the pack's configured
  name and its bytes, then each link and special file of the pack by name alone, never read
  (#734: the composing read refuses a pack that holds one, so one appearing must move the
  fingerprint); and, when configured, `config.yaml` and `charter.yaml` under the project
  configuration directory, with presence.
  The project configuration directory is `charter.project-config-dir`; the launcher sets it to
  the worktree's `.kittify`. An absent file and an empty one fingerprint differently. A configured directory that does not exist fails
  startup. The graph inputs are digested although no served read loads them yet (#73).
- At start, and after any write made outside it, the service fingerprints its source files
  and builds the active graph atomically. It never serves a graph built before a write it
  knows of.
- **Fingerprint and rebuild on read.** Each read checks the fingerprint of its inputs, so hand
  edits and branch switches are caught.
- **Push after write.** Core's writers notify the service after each write through the
  `kernel.atomic.observe_writes` hook, so the CLI sees its own write at once.
- Packs are discovered, not configured: every directory under `<charter.config-root>/packs/` is a pack, listed
  again on every read, so a pack copied in is served without a restart
  ([ADR-0038](/adr/0038-one-configuration-root-a-directory-per-domain/)).
- Every read verifies its inputs twice. It digests them before it loads and again after, and it
  answers 200 with the digest it verified, once, as `Charter-Source-Fingerprint`. If the two
  digests differ, the service refuses with `stale_input`, including when the load itself refused
  and the inputs changed meanwhile. A change after the second digest, or one reverted between the
  two, goes unseen. There is no Python fallback.
- The first digest covers every pack, so a pack holding a file the fingerprint covers that cannot be
  read or a directory that cannot be listed refuses every read with 500 `pack_unreadable`, a read of a
  healthy pack included. A pack directory that is removed simply stops being listed (ADR-0038). A file
  that vanishes while a pack is walked, as in an atomic save, is not an error. First Light runs with
  this as a stated limitation; whether to narrow it is [open question 36](/plans/open-questions/).
- Refresh is not served in this version. Reads verify their inputs on every call, and mutation
  operations will rebuild the graph atomically.
- Ordinary reads make no network calls.

## Failure: the seam fails closed

Stages 3 and 4 of the [strangler transition](/architecture/strangler-transition/) ship
together, so there is no Python fallback at any point.

| Situation | Behavior |
|---|---|
| Service not running, unreachable or too slow | The command fails with a named error and a remedy, and exits non-zero |
| Service answers for another worktree than the client expects | Refused: identity is checked on every call |
| Contract version does not match | Refused by the seam, naming both versions |
| Inputs changed since the graph was built | Rebuild, or refuse with `stale_input`; never answer from the old graph |
| Missing or wrong token (401), or a browser request (403) | A transport failure, not a refusal |
| The service refuses (for example `pack_level_mismatch`) | That is the answer, passed through; it is not a failure |

## Release

The Mission Status service ships as a separate, per-OS release artifact outside the Python
wheel, so the wheel stays server-free. The charter service follows the same model. A
separate artifact means its own signing and a cross-OS test matrix, which is new CI cost.
