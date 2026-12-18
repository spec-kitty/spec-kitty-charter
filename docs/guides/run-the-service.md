---
title: Run the service
description: From the service jar to a running charter service with packs and an activation, and the effective guidance of that activation; packs placed at the start or registered at run time.
doc_status: draft
updated: 2026-12-18T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-in-a-container
  - guides/compose-packs
  - guides/check-packs
  - guides/service-build
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0020-offering-and-activations
audience:
  - profile: governance-lead
    guidance_text: Follow this to run the charter service on your machine, give it packs and read the guidance an activation puts in force.
  - profile: pack-author
    guidance_text: Follow this to try your packs in a running service, placed at the start or registered at run time.
---

# Run the service

This page takes you from the service jar to the effective guidance of an activation. It has two ways to give the
service packs: place them in its configuration root before the start, or register them while it runs.
`scripts/usability/quickstart.sh` runs both ways end to end over the charter's example packs and checks every step.
It needs bash 3.2 or later, Java 25 or later, `curl`, `jq`, `openssl` and `python3`, with GNU or BSD (macOS) tools.

## What you need

- **Java 25 or later**, on `JAVA_HOME` or `PATH`. CI qualifies the jar on Eclipse Temurin 25; another vendor's Java
  25 or later is expected to work but is not tested. The jar is the service's only
  distribution: there is no native executable
  ([ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/)). Each release is qualified on
  linux-x64, linux-arm64, macOS arm64 and Windows x64; another host with Java 25 or later is expected to work but is not
  qualified. `java -version` shows the version that `java` runs.
- **The jar.** Take `spec-kitty-charter-service-<version>.jar` from a `service-v<version>` release and check it as
  [Building the service](/guides/service-build/#release-a-service-version) shows, or build it from a checkout with
  `./gradlew :deployable:bootJar`, which writes `service/deployable/build/libs/deployable-<version>.jar`. The examples
  below call it `charter.jar`.
- **The token variable of your release.** From `service-v0.1.0-rc.4` on, the service reads its token from
  `CHARTER_TOKEN` (property `charter.token`, [ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/)).
  `service-v0.1.0-rc.3` and earlier read `CHARTER_WORKTREE_TOKEN` and refuse to start without it; this page describes
  `0.1.0-rc.4` and later.
- **Packs.** A built-in pack and, usually, an org pack. The examples use the charter's example packs,
  `service/packs/src/testFixtures/resources/example-packs/built-in` and `org-base`; open-packs content works the same
  way.
- `curl` and `jq` for the examples.

No container image is published yet. In a container you build, the same layout applies under the image's configuration
root (`CHARTER_CONFIGROOT`); see [Run the service in a container](/guides/run-in-a-container/).

## Where the service finds its packs

The service keeps its files under one directory, the **configuration root**, `charter.config-root`:

- **Default:** `~/.spec-kitty/charter` (Java's `user.home`). Set another with `--configRootLocation=<dir>`, or with the
  property `charter.config-root` from any Spring property source, such as the environment variable
  `CHARTER_CONFIGROOT`. A relative path is resolved against the working directory at the start.
- **Layout:** each pack is a directory `<root>/packs/<pack-id>/` holding its `pack.yaml`. The directory's name is the
  pack's id in the API, such as `/api/v1/packs/org-base/artifacts`: lower-case letters and digits, joined by single
  hyphens. Hidden entries, files and other names are not packs.
- **Levels:** built-in, org and project packs sit side by side. Each pack's level is the `pack_level` its own
  `pack.yaml` declares; a pack that declares none is read as an org pack.
- **When:** the directory is listed on every read, so a pack copied in while the service runs is served on the next
  request. A root or `packs` directory that does not exist yet holds no packs: the service starts and its offering is
  empty.
- **At the start** the log names the directory, for example
  `Packs are read from /home/me/charter/packs/<pack>/ (charter.config-root /home/me/charter, set with ...)`, and says
  so when it does not exist yet.

A built-in pack is only ever placed there: registration writes org and project packs only
([ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) D3).

## Run it with packs placed at the start

1. Make a token of at least 32 characters, readable by you alone:

   ```bash
   (umask 077 && openssl rand -hex 32 > token)
   ```

2. Place the packs:

   ```bash
   mkdir -p charter/packs
   cp -R <example-packs>/built-in charter/packs/built-in
   cp -R <example-packs>/org-base charter/packs/org-base
   ```

3. Start the service. It listens on `127.0.0.1` only. Without `--server.port` it takes a free port and logs it
   (`Tomcat started on port ...`):

   ```bash
   CHARTER_TOKEN="$(cat token)" java -jar charter.jar \
     --configRootLocation="$PWD/charter" --server.port=18080
   ```

   Every request needs the token as `Authorization: Bearer <token>`. In another terminal:

   ```bash
   auth="Authorization: Bearer $(cat token)"
   api=http://127.0.0.1:18080/api/v1
   ```

4. Check which contracts the service implements. `contractVersion` names the operations it serves (the charter
   contract, released as `contract-charter-v<version>`), and `packsContractVersion` the pack shapes it reads (the packs
   contract, released as `contract-packs-v<version>`), and `packSchemaVersions` the `schema_version` each kind of pack
   file must declare. A pack must be written for that packs contract; one written for another version may be refused:
   `422 validation_failed` when you register it, `500 pack_unreadable` when a placed pack is read.

   ```bash
   curl -sS -H "$auth" "$api/info" | jq '{serviceVersion, contractVersion, packsContractVersion, packSchemaVersions}'
   ```

5. Read the API root. Every other resource is linked from it. `/api/v1` without the slash answers
   `308 Permanent Redirect` to it, so `curl -L` follows it.

   ```bash
   curl -sS -H "$auth" "$api/" | jq ._links
   ```

6. Check that the offering lists your packs:

   ```bash
   curl -sS -H "$auth" "$api/offering" | jq '[.packs[] | {packId, level}]'
   ```

7. Create an activation: the packs it builds on and what it selects. `org-base` depends on `built-in`, so naming
   `org-base` brings both:

   ```bash
   curl -sS -H "$auth" -H 'Content-Type: application/json' "$api/activations" -d '{
     "schemaVersion": 2,
     "packs": [{"packId": "org-base"}],
     "selected": {"directive": ["DIRECTIVE_001", "DIRECTIVE_003"], "agent_profile": ["java-jenny"]}
   }' | tee activation.json | jq ._links
   ```

   The answer is `201`, with `Location` and the activation's links.

8. Read the effective guidance through the activation's `artifacts` link, a template with `{?kind,state}`:

   ```bash
   href=$(jq -r '._links.artifacts.href' activation.json)
   curl -sS -H "$auth" "http://127.0.0.1:18080${href%%\{*}?kind=directive" \
     | jq '.items[] | {artifactId, state, reason}'
   ```

   Each item says whether the artifact is in force (`state`) and why (`reason`), and links its body
   (`effective-artifact`).

## Register packs while the service runs

Registration is off by default. Switch it on, and the source kinds you need, when you start the service. Each setting
is a property; as an environment variable, replace the dots with underscores, drop the hyphens and write it in capitals
(`charter.registration.enabled` is `CHARTER_REGISTRATION_ENABLED`). The full list, with defaults, is in
[Building the service](/guides/service-build/#registering-packs).

| To register from | Set |
|---|---|
| Any source | `charter.registration.enabled=true` |
| A local directory | `charter.pack-sources.filesystem.enabled=true` and `charter.pack-sources.filesystem.root=<dir>`, a directory outside the configuration root |
| An https archive (`.tar.gz` or `.zip`) | `charter.pack-sources.https.enabled=true` and `charter.pack-sources.https.allowed-hosts=<host>,...` |
| A git repository | `charter.pack-sources.git.enabled=true`, `charter.pack-sources.git.allowed-hosts=<host>,...` and **git 2.43.0 or later** on the `PATH` or at `charter.pack-sources.git.executable` |

For example, with org packs in `sources/`:

```bash
CHARTER_TOKEN="$(cat token)" java -jar charter.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 \
  --charter.registration.enabled=true \
  --charter.pack-sources.filesystem.enabled=true \
  --charter.pack-sources.filesystem.root="$PWD/sources"
```

`POST /api/v1/packs` names the source and the pack id to register it under, which must equal the `name` its
`pack.yaml` declares. The answer is `202` with `Location`, the registration's status to poll until its `state` is
`succeeded` or `refused` (a refused one carries its `problem`):

```bash
curl -sS -D headers -H "$auth" -H 'Content-Type: application/json' "$api/packs" \
  -d '{"kind": "filesystem", "packId": "org-base", "path": "org-base"}' | jq .state
status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
curl -sS -H "$auth" "http://127.0.0.1:18080$status" | jq '{state, problem}'
```

The other kinds take the same call with another body:

- an https archive: `{"kind": "https_archive", "packId": "<id>", "url": "https://<allowed host>/<archive>"}`, with
  an optional `sha256` the download must match;
- a git repository: `{"kind": "git", "packId": "<id>", "url": "https://<allowed host>/<repo>.git", "ref":
  "refs/tags/<tag>"}`. `ref` may also be a commit id, or `refs/heads/<branch>`, which needs a `commit` or an
  `If-Match` / `If-None-Match: *` header. The service fetches one public repository over https, never checks out a
  work tree and refuses links and submodules.

`PUT /api/v1/packs/<id>` registers an archive you send as the body. [Compose packs](/guides/compose-packs/#register-a-pack)
has the version rule, the dry run and the refusals of a registration.

## Start a charter from a preset

An activation puts in force only what it selects, plus what its packs lock. A fresh activation over a large offering
holds next to nothing in force, and nothing is adopted for you because it happens to be on offer. To start from a
prepared baseline instead of choosing artifact by artifact, apply a **preset** a pack of the activation holds:
`PUT /activations/{activationId}/presets/{presetId}`, with `If-Match` on the activation's revision. A preset adds its
members to the selections, and keeps what is already selected.

With the open-packs `built-in` pack, for example, the `minimal` preset selects five foundational directives, one tactic
and the `software-dev` mission type, so `implement` of `software-dev` is then consulted with six artifacts:

```bash
curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
  -d '{"schemaVersion": 2, "packs": [{"packId": "built-in"}]}' -D created.txt -o /dev/null
rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/presets/minimal" -d '{}' | jq '[.applied[] | "\(.kind) \(.artifactId)"]'
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
  | jq '[.artifacts[] | .artifactId]'
```

A preset selects no agent profile unless it names one, so profile selection answers the pack's fallback profile
(`generic-agent`, fit `fallback`) until you select the profiles you work with. Select each one, with the activation's
current revision; it is then the candidate for its role:

```bash
curl -sS -D sel.txt -o /dev/null -H "$auth" "$api/activations/my-project"
rev=$(tr -d '\r' < sel.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/selections/agent_profile/implementer-ivan" -d '{}' | jq .applied
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq '[.candidates[] | {id, fit}]'
```

`GET /packs/{packId}/presets` lists the presets a pack holds. Which preset is a good start is the packs' authors'
call, not the service's: the service applies what you choose.

## Add your project's own pack

Governance only your project holds goes in a pack of its own at the project level, registered like an org pack. It
has the same shape as every other pack: a `pack.yaml` with a `pack_id` (a ULID), a `pack_version` and
`pack_level: project`, the packs it builds on in `depends_on`, and its artifacts in the plural kind directories
(`directives/`, `tactics/`, ...), each file valid under the packs contract the service reads. For example, a project
directive that builds on the open-packs `foundation` pack:

```bash
mkdir -p my-project/directives
cat > my-project/pack.yaml <<'YAML'
schema_version: '1.0'
pack_id: 01MA0E0000P0JECT0CA1PACK00
pack_version: 0.1.0
name: my-project
pack_level: project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3   # foundation's pack_id, from its pack.yaml
  range: ==3.13.0
YAML
cat > my-project/directives/project-001-mission-scope.directive.yaml <<'YAML'
id: PROJECT_001
schema_version: '1.0'
title: Mission Type Scope Directive
intent: |
  Define the primary mission scope and core user outcome that this project optimizes for.
enforcement: required
validation_criteria:
- Every feature specification references the mission type.
YAML
tar -czf my-project.tgz -C my-project .
curl -sS -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @my-project.tgz "$api/packs/my-project"
```

Poll the registration until it `succeeded`, add `{"packId": "my-project"}` to the activation's packs, and select
`PROJECT_001`; a consultation then lists it as applying through `project`. [Check packs](/guides/check-packs/) shows how
to check the pack on your machine before you register it, and [Compose packs](/guides/compose-packs/) how its
references to other packs are written.

The project pack that Spec Kitty core synthesizes into `.kittify/charter-packs` (4.0.0 release candidates) has an
older shape: no `pack_version`, singular kind directories, a `graph.yaml` instead of `drg/fragment.yaml`, keys the
schemas do not declare (`procedures` on a directive) and unqualified references. The service refuses it with
`validation_failed`, naming each fault. Rewrite it in the shape above; the service has no reader for the older one.

## When the jar does not start

- **`java.lang.UnsupportedClassVersionError` at the start.** The message says the jar `has been compiled by a more
  recent version of the Java Runtime (class file version 69.0)` and that `this version of the Java Runtime only
  recognizes class file versions up to 65.0` (Java 21), or another number below 69.0. The `java` that ran it is older
  than Java 25. Install Java 25 or later, put it first on `PATH` or set `JAVA_HOME`, check it with `java -version`, and
  start the jar again.

## When something is refused

- **`500 pack_unreadable` on the offering, or `500` when an activation is created.** A placed pack was written for
  another version of the packs contract, or breaks it. The `detail` names the file and the fault, for example
  `unknown relation 'in_tension_with'` in a graph document or `unknown key 'considerations'` in a tactic. Compare the
  pack's source with the `packsContractVersion` that `GET /info` reports, and take the packs from a release written for
  it.

- **The offering is empty.** The packs are not where the service looks: compare the `Packs are read from` line of the
  log with where you copied them.
- **`503 pack_source_unavailable`.** Its `detail` names what to set: registration or the source kind switched off
  (the property and its environment variable), or, for git, that no git was found, or the version found and the
  2.43.0 the source needs.
- **`400` on `POST /packs`.** The body breaks the `PackSource` schema. The problem's `violations` name each breach at
  its JSON pointer, for example `/packId` with `missing_member`.
- **`422` on `POST /activations`.** The activation document is refused; its `violations` name each refused part.
