---
okf_version: "0.2"
title: "First Light, S1 plan, 2026-12-01"
description: The core findings on the open-packs I0 rewrite, the baseline, the R5 points and the I1 and I2 plan of First Light, a standalone experiment.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - guides/service-build
  - guides/check-packs
  - plans/release-candidates-2026-11-25
  - adr/0021-contract-first-seam-generated-client-and-routing-proxy
audience:
  - profile: governance-lead
    guidance_text: Approve or amend the I1 and I2 plan in sections 4 and 5; nothing beyond this document is built until you do.
  - profile: charter-service-contributor
    guidance_text: Use section 2 and the appendix to reproduce any First Light observation exactly.
---

<!-- cspell:ignore compatability assesment misn't -->

# First Light, S1 plan, 2026-12-01

First Light is a standalone operational experiment. Two people each run their own charter service from
`main`, with `spec-kitty-open-packs` content, and their agents use it.

The operator approved it on 2026-12-01, with rulings R1 to R6 made on the route-to-use assessment. That
assessment is a private page of the operator's, so the rulings are restated here:

- **R1:** the standalone service exercise is enough evidence to run First Light.
- **R2:** establish core and legacy rc9 compatibility before I0 lands, without coupling legacy to charter
  `main`. Section 1 shows how the operator later answered and dropped it.
- **R3:** the rest of
  [spec-kitty-open-packs#358](https://github.com/spec-kitty/spec-kitty-open-packs/issues/358) is a separate
  undertaking.
- **R4:** the I1 and I2 scopes below are proportionate. Prefer a minimal interface and real usage before MCP.
- **R5:** record two limitations; the fingerprint is an experimental mitigation.
- **R6:** give the exact distribution and configuration.

The Architect's direction of the same day makes the first R5 limitation intended live governance; section 3
records it so.

This page is the S1 planning squad's output. It holds:

- the core findings that remain of R2;
- the R6 baseline;
- the R5 points: live governance, which is intended, and one limitation;
- a plan for I1 and I2.

It builds nothing: each step after this page needs operator approval. No tracking issue exists for First
Light yet. If the operator wants one, I1 and I2 close it.

The four increments, from the assessment:

| Increment | Scope | Where |
|---|---|---|
| I0 | Only the content part of open-packs #358: the directive-code rewrite (FR-001) and the restamp (FR-002). It is split out as [spec-kitty-open-packs#361](https://github.com/spec-kitty/spec-kitty-open-packs/pull/361). | open-packs |
| I1 | A personal start script (free port written to a file, token read from a file), a quickstart, and an internal build of `main`. | charter |
| I2 | A minimal agent read script over five calls. | charter |
| I3 | Fix what usage finds. | both |

R3 keeps the rest of #358 (the gate, the pin, the retirement of the Python rules) a separate undertaking,
tracked here under [#549](https://github.com/spec-kitty/spec-kitty-charter/issues/549) and
[#632](https://github.com/spec-kitty/spec-kitty-charter/issues/632).

## 1. R2, as answered: no core or legacy precondition

R2 asked for compatibility with the supported core distribution and the intended legacy rc9 configuration to
be established before I0 lands. The operator's later answers replace that precondition:

- **Through `AskUserQuestion` in this squad (2026-12-01), verbatim:**
  - "No, rc9 line compatability is not a concern for charter or open packs. respond in kind, point to docs
    and designs stating such."
  - "latest mainline, active development. for integration assesment and research only. Charter and open
    packs have advanced, and misn't be backwards compatible. core will be adjusted to comply, not the other
    way around."

  This page reads "misn't" as "must not".
- **In the open-packs session**, decision `01M8S6WVJAGBM78QBN8NAT34G2`: "Drop R2; AGENTS.md wins". So open-packs
  #361 does not wait on this study.
- **The architectural direction of 2026-12-01**: core is the adapting consumer of the intended Charter
  contract. An incompatibility that originates in core is corrected in core or its adaptation layer, not by
  changing Charter semantics.

So neither I0 nor First Light needs separate compatible pack versions, a distribution pin or a pin bump.
Legacy qualification stays out of charter `main`. The docs and designs that already say so:

- **This repository's charter** (`.kittify/charter/charter.md`, "Designing during the rewrite"): work is
  designed "as if core did not exist". That means no compatibility with core's current formats or behavior,
  and no "core first" ordering. Core aligns "once the API is functional and released, through the generated
  client" (operator, 2026-10-28 and 2026-11-10).
- **`AGENTS.md`**, "Model rules for agents": "`spec-kitty-open-packs` follows the model; core aligns later
  through the generated client".
- **[ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/)**: core consumes the
  service through the generated client.
- **Core's own records** (spec-kitty `main` `538f41cf`):
  - `docs/reports/architecture-recovery-assessment/2026-11-28/16-tracker-triage.md`, line 15: "Core's pack
    pins are frozen until the charter service is integrated, and core's charter loader is not to be aligned
    with the new pack shapes before that".
  - The same file, line 66, quoting [core #6987](https://github.com/spec-kitty/spec-kitty/issues/6987) and
    [core #7610](https://github.com/spec-kitty/spec-kitty/issues/7610): "There will not be a built-in pack
    bump in core until the charter-service is integrated".
  - `docs/plans/4-0-0-milestone-roadmap.md`, line 22: the legacy release has "open-packs pinned before the
    Charter contract alignment".

### Core findings, for core's later alignment

This is research input for core's adaptation, not a qualification of open-packs. It was measured on core
`main` `538f41cfcfec932069fdd65816f4958124aeda9b`, the latest mainline, run from source in an isolated
virtual environment. Core `main` carries the version string `4.0.0rc9`, is untagged, and its changelog holds
`## [Unreleased] - 4.0.0rc9`.

1. **Core reads none of open-packs `main`.** Core `main` and the published `4.0.0rc8` (tag `v4.0.0rc8`,
   2026-11-09) pin the same two trees:
   - `built-in`: open-packs `a79c3631`, `requires_core '>=4.0.0rc7,<5'`;
   - `internal`: open-packs `ecda7b00`.

   `a79c3631` (2026-10-31) is the monolithic built-in pack from before
   [spec-kitty-open-packs#73](https://github.com/spec-kitty/spec-kitty-open-packs/issues/73). Since #73,
   open-packs `main` ships `built-in` as a distribution pack over six member packs, and core cannot load that
   descriptor (core #6987). No commit on open-packs `main`, #361 included, reaches core until its frozen pin
   moves.
2. **Core reads bare full ids end to end.** The `a79c3631` built-in tree's 98 short codes in 24 profiles were
   rewritten to `DIRECTIVE_NNN`. Then 38 core commands ran before and after the rewrite:
   - `profiles list`, and `profiles show` for each of the 26 profiles that have `directive-references`;
   - `charter list`, `status`, `lint`, `consistency-check`, `context` (two actions), `preflight` and
     `bundle validate`;
   - `doctor charter-packs`;
   - `dispatch --profile --dry-run` (two profiles).

   Every exit code was the same. The outputs matched, except for timings and the spelling of the codes.
   `charter context --profile <p> --include-all` matched for six profiles. `bundle validate` exits 1 both
   before and after the rewrite, so the rewrite did not cause it.
3. **Core does not read qualified references, in either spelling.** `normalize_directive_id` turns
   `foundation::018` into `FOUNDATION::018`, and `foundation::DIRECTIVE_018` into
   `FOUNDATION::DIRECTIVE_018`. Neither resolves (`DirectiveRepository.get` returns nothing), and both fail
   the URN pattern of core's graph model. On open-packs `main`, 80 of the 101 codes are already qualified, so
   #361 changes nothing for core.
4. **Two more gaps:**
   - `resolve_governance_for_profile` does not normalize, so a short code is the form it fails on.
   - The lineage merge in `agent_profiles/repository.py` keys on the code as written, so `018` and
     `DIRECTIVE_018` count as two entries.

These findings were reported to the dispatcher. Under the charter's issue rules they are not filed here,
because core work is not filed before incorporation.

### I0 on the charter side

The squad reproduced I0 independently in a scratch copy of open-packs `f608be11`, with the rewrite in the
appendix:

- 101 values changed in 24 profiles across 11 packs.
- `pack-doctor remediate` at charter `acb4b140` ran over the 11 packs. It restamped 11 manifests and
  rewrote 7 profiles into canonical form, for example from `'DIRECTIVE_047'` to `DIRECTIVE_047`.

The result is byte-identical to #361 (head `e64ab36b`) in every pack directory, and so to open-packs `main`
`1c8959f2`, where #361 merged with the same pack directories. Only the 11
`packs/<pack>.source.yaml` digest sidecars, the `docs/packs/` pages and the changelog differ, because the
scratch copy did not regenerate them; the service reads none of them.

| Check over that tree | Result |
|---|---|
| charter `main` `acb4b140` pack-doctor, `validate --round-trip --full`, 19 packs | exit 0, 0 violations, 19 `file_not_held` warnings, checks `PACK, CLOSURE, REFERENCES, RELATIONS, ROUND_TRIP`, nothing skipped |
| open-packs' current pin `f6f21e4c` pack-doctor, `validate --round-trip --full` | exit 0, 0 violations |
| `f6f21e4c` pack-doctor `remediate` over the same 11 packs | no file changed |
| `validate_pack_schemas.py --cross-pack` with the `f6f21e4c` contract | exit 0, 0 violations, 19 packs |
| Control: unmodified `f608be11` at `acb4b140`, `--full` | exit 1: 112 violations (101 `artifact_schema_error`, 11 `round_trip_red`) in 22 `validation_failed` problems |

This agrees with the open-packs runner's own two-pin measurement of #361. The evidence is posted on #361.

## 2. R6: the baseline

Every First Light observation names this baseline, or the change to it. The appendix holds the commands
verbatim.

| Item | Value |
|---|---|
| Charter commit | `main` `acb4b140b0a69172556ad168fe66f54be82297d5` |
| Build | `./gradlew :deployable:bootJar :pack-doctor:packDoctorJar` (strict SHA-256 dependency verification) |
| JDK | Temurin 25.0.5+8 LTS |
| Service jar | `service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar`, Spring Boot 4.1.1, sha256 `42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57` |
| pack-doctor jar | `service/pack-doctor/build/pack-doctor/pack-doctor-0.1.0-SNAPSHOT.jar`, sha256 `1a9aea274d21cdd2782106577307caa7c248998b3ef48213df401c909ebf4060` |
| Reproducibility | The jars are byte-reproducible: the Gradle 9.8.1 wrapper builds reproducible archives by default. A clean rebuild (`rm -rf service/*/build`, `--no-build-cache`) gave both sha256 values again, and so did a build at `acb4b140` on Temurin 25.0.5+8 in a fresh checkout, checked twice (2026-12-01). A rebuild is checked by its sha256. |
| open-packs | `main` `1c8959f246a8a20998f1fab3a13f8a95aac24d47`: #361 merged by rebase on 2026-12-01 at 19:50Z, the directive-code rewrite `a4292038` plus 7 landing commits. Its pack directories equal `e64ab36b`, #361's head when this baseline was first set. There, this pack-doctor's `validate --round-trip --full` exits 0: 0 violations, 19 packs, 19 `file_not_held` warnings, all five checks run. |
| Content in the config root | `built-in`, `foundation`, `writing`, `testing`, `refactoring`, `architecture`, `planning-analysis` (the built-in distribution), copied into `<root>/packs/` |
| Personal packs | under `<packs-src>`, a directory outside `<root>`, registered with `POST /packs` from the filesystem source |
| Token | `CHARTER_WORKTREE_TOKEN`, read from a mode-600 file holding `openssl rand -hex 32`. The service refuses a token passed on the command line or as a system property. |
| Flags, all explicit | `--configRootLocation=<root>`, `--server.address=127.0.0.1`, `--server.port=0`, `--spring.config.location=classpath:/application.yaml`, `--charter.registration.enabled=true`, `--charter.registration.staging-dir=<staging>`, `--charter.pack-sources.filesystem.enabled=true`, `--charter.pack-sources.filesystem.root=<packs-src>` |
| Environment | launched under `env -i` with only `HOME`, `PATH`, `LANG=C.UTF-8`, `TZ=UTC` and the token, so a user's `SERVER_*`, `SPRING_*` or `CHARTER_*` variables cannot override the flags |
| Defaults kept | `charter.api.base-path=/api/v1`; https and git pack sources stay off |
| Port | read from the `TomcatWebServer` log line `Tomcat started on port N (http)` of a fresh log, and written to a file |
| pack-doctor | run under `LC_ALL=C.UTF-8` |
| Core, for integration research | spec-kitty `main` `538f41cfcfec932069fdd65816f4958124aeda9b` (`4.0.0rc9`, untagged) |

A smoke run on the scratch I0 tree, which equals #361 in every pack directory, gave these answers:

- `/info` 200, `/offering` 200, and 401 without a token;
- `PUT /activations/fl-probe` over `built-in` 200, with 2 active artifacts and a `governanceFingerprint`.

The control: putting one original short-code profile back makes `/offering` answer `500 pack_unreadable`,
and restoring it brings back 200. The hardened launch was also run once:

- the R6 flags, under `env -i`, with `SERVER_ADDRESS=0.0.0.0`, `SPRING_PROFILES_ACTIVE=container` and
  `LOGGING_LEVEL_ROOT=WARN` set in the calling shell;
- the anchored `TomcatWebServer` line was found, and `/offering` answered 200 with the token given through
  `curl -K -`;
- nothing in the log mentions the container profile.

I1's acceptance repeats this check and also checks the bind address.

## 3. R5: live governance and one limitation

*Note 2026-12-12: [ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/) (2026-12-05) settles what this section leaves open. Live
governance is the default, and the opt-in of ADR-0033 decision 7 is superseded; a deliberate pin is the operator's
choice and survives (decision 2), which the service as built does not yet honor (`pinNotHeld`, `droppedPins`). How
to reconstruct what applied earlier stays open (decision 5). The text below is unchanged.*

R5 asked for two limitations. After the Architect's direction of the same day, the first is recorded as
intended behavior, not a limitation. The I1 quickstart states both, and the usage log tracks them:

1. **A pack update applies at once to every [active charter](/glossary/charter/#active-charter) that names
   the pack without a version, with no explicit adoption. The Architect's direction makes this live
   governance the intended behavior.** The direction, ["Wayfinder and Charter"][direction] of 2026-12-01,
   states: "Live governance remains the intended direction." What remains open is the provenance of what applied at the time: the direction says
   "We should be able to reconstruct the relevant governance that applied to historical work", notes that
   "A fingerprint alone does not provide reproducibility unless the referenced information remains
   retrievable", and says: "Do not prematurely select mechanisms for historical reconstruction." This plan
   selects none. This differs from [ADR-0033](/adr/0033-local-active-charter-is-source-of-truth/)
   decision 7, "Upgrades are opt-in per project", and from the alternative that ADR rejects, "Upgrades apply automatically". The direction asks
   for such differences to be examined, with "explicit supersession where necessary"; that is separate
   work, and this plan does not settle it.
   - Reads build on the packs the service currently holds, so a newly registered version changes the
     closure's fingerprint and the activation's ETag (`effective-reads.feature`, scenario "B4 - the ETag of
     getActivation changes when a pack of the closure changes, and not for an unrelated pack").
   - The contract lets an activation pin a pack version (`PackPin.version`; `PackRef` in the service). But
     First Light's activations name packs without versions, and the version opt-in and "outdated" notice
     scenarios are `@WIP` (`journey-09-upgrade-packs.feature`, "A new pack version does not change a project
     that has not opted in" and "Opting in updates the active charter to the new version").
   - An activation that pins a version the service no longer holds does not stay on it: its next
     per-artifact, preset or `replaceActivation` write drops the pin into `droppedPins` and builds on the
     version held; only `createActivation` refuses such a pin (`activation-ruling-changes.feature`, scenario
     "B1 - a per-artifact write drops a pin no pack holds into droppedPins, and a create refuses it"). First
     Light did not exercise this under the filesystem source. The direction does not speak to pins; this is
     recorded as the service has it, not as intended.
2. **Malformed pack content can block unrelated offering reads.**
   - One file in any configured pack that does not load makes `GET /offering` answer 500 for every pack
     (`OfferingReadService`; `offering.feature`, scenario "One unreadable file of a configured pack refuses
     the offering, while the pack-scoped read still answers"). This was reproduced above.
   - Activation reads are scoped to the activation's closure. The exception is an activation with no
     `packs`, which builds on every configured pack.
   - Wider: a file the fingerprint covers that cannot be read (the project `config.yaml` included), or a pack
     directory that cannot be listed, refuses every read, a read of a healthy pack included
     ([Service lifecycle, Freshness](/architecture/service-lifecycle/#freshness)).

**The change signal is experimental.** The I2 script compares each activation's `governanceFingerprint`
between calls. It detects a change; it does not record what applied before it, it does not define update
semantics, and it is not final. A registration also
lists the activations it changes in `notices.activationsAffected`; neither signal lets anyone refuse or defer
a change. What it misses and where it gives false alarms is listed in section 5.

[direction]: https://github.com/spec-kitty/wayfinder/blob/9f8068812ba77cae79479d5ff0be515f91ad0e52/docs/context/architect-direction-2026-12-01-wayfinder-and-charter.md

## 4. I1 plan: a personal start

The goal: each user starts their own service from the R6 baseline in a few minutes, and their agent finds it
without being told a port. No service code changes.

Supported platforms are Linux and macOS, with bash 4 or later. Stock macOS ships bash 3.2, so the quickstart
says to install a newer one. The script uses no GNU-only `stat` flags. Where the two platforms differ, it
uses:

| Need | Linux | macOS |
|---|---|---|
| one-instance lock | `flock` (util-linux) | `flock` from Homebrew. Without it: a `mkdir` lock with a pid check, which the kernel does not release on a crash, so a stale lock is cleared when its pid is dead or its `ps -o command=` does not name `CHARTER_JAR` |
| detach | `setsid` | `nohup … &` and `disown` |
| jar sha256 | `sha256sum` | `shasum -a 256` |
| a pid's command line | `ps -p "$pid" -o args=` | `ps -p "$pid" -o command=` |
| listening-port owner | `lsof -nP -iTCP -sTCP:LISTEN`, or `ss -ltnpH` | `lsof -nP -iTCP -sTCP:LISTEN` |

1. **Script** `scripts/first-light/charter-up.sh`, starting with `set -euo pipefail` and `umask 077`:
   - **Preconditions.** It refuses to start unless:
     - `~/.charter` is a directory of mode 700, owned by the user;
     - `~/.charter/token` is a regular file (not a symlink) owned by the user, of mode 600 or 400;
     - `CHARTER_JAR` names a file whose sha256 matches R6.

     It never prints the token.
   - **One instance.** It takes the lock of the table (`flock -n ~/.charter/lock` where available) and holds
     the lock for the life of the JVM: the JVM runs as a child of a process that keeps the lock's descriptor
     open. A second start fails at once. With `flock`, the kernel releases the lock if the process dies; the
     `mkdir` fallback is cleared as the table says.
   - **Launch.** It rotates `~/.charter/service.log` to `service.log.1`, `cd`s to `~/.charter`, and starts
     the jar under `env -i` with the R6 environment and flags, detached as the table says. The token reaches
     the JVM as a prefix assignment, so the script's own helpers never inherit it. The pid (`$!`) is
     written at once to `~/.charter/pid`.
   - **Port.** It waits up to 60 s for the anchored `TomcatWebServer ... Tomcat started on port N (http)` line
     in the fresh log. It writes `N` to `~/.charter/port` through a temporary file and a rename.
   - **Timeout.** On a timeout or an early exit, it kills the child and removes the pid and port files.
   - **`stop`.** It checks that the pid's command line names `CHARTER_JAR`, then sends TERM, waits, then
     KILL. It removes the pid and port files, and the lock is released.
   - **Port 0.** The operating system picks a free port as the service binds it. A stale port file after a
     crash is handled on the reading side (section 5).
   - **No config-only port-file writer.** In Boot 4.1.1, `WebServerPortFileWriter` exists in
     `spring-boot-web-server-4.1.1.jar`, but `DelegatingApplicationListener` is absent from
     `spring-boot-4.1.1.jar` (checked by listing both jars). So `context.listener.classes` cannot register
     the writer, and doing so needs one line in `CharterServiceApplication`. That is a candidate for I3, not
     I1.
2. **Quickstart** `docs/guides/first-light-quickstart.md`, one page:
   - get the two jars and check their sha256 (R6);
   - lay out `~/.charter/`, creating the token with `(umask 077; openssl rand -hex 32 > ~/.charter/token)`;
   - start and stop the service;
   - write and check a personal pack with `pack-doctor validate`, then register it with `POST /packs`;
   - create an activation per engagement, and apply a preset with `If-Match` and the body `{}`;
   - the R5 points, verbatim, with the blind spots of the fingerprint;
   - where to keep the usage log.
3. **Internal build:** the two jars of R6, shared with the two users with their sha256. The rc.4 cut
   ([#666](https://github.com/spec-kitty/spec-kitty-charter/issues/666)) is not the vehicle, because it still
   waits on [spec-kitty-open-packs#343](https://github.com/spec-kitty/spec-kitty-open-packs/issues/343).
4. **Acceptance**, each item run and recorded in the I1 pull request:
   - the script starts the service, and the port file holds the bound port;
   - `/info` answers 200 with the token, and 401 with no token or a wrong one;
   - with `SERVER_ADDRESS=0.0.0.0`, `SPRING_PROFILES_ACTIVE=container` or `LOGGING_LEVEL_ROOT=WARN` set in
     the user's environment, the service still binds `127.0.0.1` on a free port;
   - a second start while the first runs is refused;
   - `stop` removes the pid and port files;
   - a start whose jar sha256 does not match is refused;
   - every item above passes on Linux and on macOS (with and without Homebrew `flock`);
   - the R6 smoke run passes;
   - the quickstart passes the docs checks.

I1 uses unmodified open-packs content now that #361 has merged: the quickstart names open-packs `main` `1c8959f2`.

## 5. I2 plan: minimal agent access

The goal: an agent reads governance through one small script, with real usage before any MCP adapter
(R4). An agent skill over the script is an I3 candidate for the two-week review, not part of I2.

1. **Script** `scripts/first-light/charter-read.sh`, using `curl` and `jq` only, read-only (GET only), with
   `umask 077`:
   - **Endpoint check before any token is sent.** The script reads the port from `~/.charter/port` and
     the pid from `~/.charter/pid`. It refuses, sending nothing, unless:
     - the pid is alive;
     - its command line names `CHARTER_JAR`;
     - that pid owns the listening loopback port (`lsof -nP -iTCP -sTCP:LISTEN`, or `ss -ltnpH` where it is
       installed).

     This closes the stale-port case: after a crash, another process may bind the old port.
   - **The token** goes to `curl` on standard input as a config line:
     `printf 'header = "Authorization: Bearer %s"\n' "$tok" | curl -K - ...`. `printf` is a shell builtin,
     so the token is in no file and in no process's arguments.
   - **The activation id** must match the contract's `ActivationId` pattern
     (`^[A-Za-z0-9][A-Za-z0-9-]{0,63}$`) before it is used in a URL or a file name.
   - **Output:** JSON on standard output. A failure prints the service's problem JSON and exits non-zero.
   - **Links:** the `href` values in `_links` are root-relative and already include `/api/v1`, so they are
     joined to the origin, not to the base path. An `href` to another origin is refused.

   The five calls, one per subcommand. Three subcommands make a second GET, so a full pass is eight GETs, nine
   when the artifact is a `mission_type`:

   | Subcommand | Calls |
   |---|---|
   | `in-force <activation>` | `GET /activations/{id}/artifacts?state=active`, following `pageInfo.nextPageCursor`. A cursor is bound to the revision and the closure, so on a 400 it restarts from the first page once. |
   | `context <activation> <mission-type> <action>` | `GET /activations/{id}/mission-types/{type}/actions/{action}/context` |
   | `artifact <activation> <kind> <id>` | the kind's effective read: the generic `GET /activations/{id}/artifacts/{kind}/{artifactId}` for tactic, directive, styleguide, paradigm, toolguide and procedure; the literal `getEffectiveAgentProfile` for `agent_profile`; the literal routes for skill, asset, glossary, routing_catalog and mission_type. Then it follows the `artifact` link for the text (second GET). The `mission_type` read's `Artifact` envelope carries no fingerprint, so for that kind a third GET, `artifacts?state=active&pageSize=1`, supplies it. |
   | `profile <activation> <role>` | `GET /activations/{id}/roles/{role}/profile-selection`. A tie (`tie: true`) prints every candidate and exits 3. A second GET, `artifacts?state=active&pageSize=1`, supplies the fingerprint. |
   | `explain <activation> <kind> <id>` | the effective read's pack, level, reason and policy, plus `GET /activations/{id}/artifacts/{kind}/{artifactId}/references` (`listEffectiveArtifactReferences`; second GET) |

2. **Change detection, the experimental R5 change signal.**
   - Every subcommand reads `governanceFingerprint` from an effective read. Profile selection, references and
     the `mission_type` read carry none: `profile` takes it from its second GET, `explain` from its effective
     read, and `artifact … mission_type` from its third GET.
   - The script compares the value with `~/.charter/fingerprints/<activation>`, written through a temporary
     file and a rename. The first call records a baseline.
   - A change is reported in the JSON output (`"governanceChanged": true`) and stays reported until
     `charter-read.sh ack <activation>`.
   - Documented blind spots:
     - **Misses:** the fingerprint covers the closure's pack ids, levels and file digests, but not the
       activation's revision, so a preset or selection change is missed. A change between the effective read
       and the body read is missed too.
     - **False alarms:** any file change in a closure pack; and, for an activation with no `packs`, any
       registration at all.
3. **Acceptance:**
   - each subcommand runs against the R6 smoke activation;
   - a re-registered pack gives `governanceChanged`;
   - the token appears in no process's arguments while a call runs;
   - with the service killed and its old port bound by `nc -l`, every call refuses and sends nothing.
4. **After two weeks:** review the usage log against I3's candidates (among them the agent skill and an MCP
   adapter) and decide.

## 6. What needs approval, and what is not done

- **For the operator to approve:** the I1 plan (section 4) and the I2 plan (section 5), as one pull request
  each, in that order.
- **Not done here:**
  - no script or quickstart is written;
  - no open-packs or core change is made.
- **No issue is filed:**
  - The two R5 limitations are recorded in section 3, the first as intended behavior: the provenance of what applied at the time and
    limitation 2 are decided after use.
  - The core findings are not filed: core work is not filed before incorporation.

## Appendix: reproducing the study

The I0 rewrite. It changes `[q::]NNN` to `[q::]DIRECTIVE_NNN`, in `directive-references` lists only:

```python
import re, sys, pathlib
root = pathlib.Path(sys.argv[1]); files = vals = 0
pat = re.compile(r'^(\s*-?\s*code:\s*)(["\']?)((?:[a-z0-9][a-z0-9-]*::)?)(\d{3})\2(\s*(#.*)?)$')
for p in sorted(root.rglob('*.agent.yaml')):
    lines = p.read_text().split('\n'); inref = False; n = 0
    for i, l in enumerate(lines):
        if re.match(r'^[A-Za-z_-]+:', l): inref = l.startswith('directive-references:')
        m = pat.match(l)
        if inref and m:
            lines[i] = f"{m[1]}{m[2]}{m[3]}DIRECTIVE_{m[4]}{m[2]}{m[5]}"; n += 1
    if n: p.write_text('\n'.join(lines)); files += 1; vals += n
print('files', files, 'values', vals)
```

Then:

```bash
export LC_ALL=C.UTF-8
java -jar pack-doctor-0.1.0-SNAPSHOT.jar remediate packs/{architecture,drupal,foundation,java,javascript,pack-authoring,planning-analysis,python,refactoring,testing,writing}
java -jar pack-doctor-0.1.0-SNAPSHOT.jar validate --config-root . --round-trip --full
```

The first smoke run, as it was run. The hardened launch adds the explicit flags and `env -i` of R6.

```bash
CHARTER_WORKTREE_TOKEN="$(cat "$R/token")" java -jar deployable-0.1.0-SNAPSHOT.jar \
  --configRootLocation="$R/root" --charter.registration.enabled=true \
  --charter.registration.staging-dir="$R/staging" --charter.pack-sources.filesystem.enabled=true \
  --charter.pack-sources.filesystem.root="$R/charter-packs" > "$R/service.log" 2>&1 &
# port from: sed -n 's/.*Tomcat started on port \([0-9]*\).*/\1/p' "$R/service.log"
curl -H "Authorization: Bearer $T" -X PUT -H 'Content-Type: application/json' \
  "http://127.0.0.1:$P/api/v1/activations/fl-probe" \
  -d '{"schemaVersion":2,"packs":[{"packId":"built-in"}],"selected":{"directive":["DIRECTIVE_018"]}}'
```

The smoke run passed the token on curl's command line, in a scratch container. The I2 script does not.

To run core from source:

1. Run `uv venv` and `uv pip install -e <spec-kitty checkout>`.
2. Copy the `a79c3631` `packs/built-in` tree into the checkout. It is byte-identical to the tree of this
   session's installed core, an editable install of the same `main` commit.
3. Run `spec-kitty init --ai claude --non-interactive` in a scratch git repository.
4. Run the commands of section 1 before and after the rewrite, and compare the JSON outputs once timings and
   the code spelling are normalized.
