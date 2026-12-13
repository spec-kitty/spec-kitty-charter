---
title: Run the service
description: From the service jar to a running charter service with packs and an activation, and the effective guidance of that activation; packs placed at the start or registered at run time.
doc_status: draft
updated: 2026-12-13T00:00:00Z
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
It needs bash 3.2 or later, Java 25, `curl`, `jq`, `openssl` and `python3`, with GNU or BSD (macOS) tools.

## What you need

- **Java 25.**
- **The jar.** Take `spec-kitty-charter-service-<version>.jar` from a `service-v<version>` release and check it as
  [Building the service](/guides/service-build/#release-a-service-version) shows, or build it from a checkout with
  `./gradlew :deployable:bootJar`, which writes `service/deployable/build/libs/deployable-<version>.jar`. The examples
  below call it `charter.jar`.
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
   CHARTER_WORKTREE_TOKEN="$(cat token)" java -jar charter.jar \
     --configRootLocation="$PWD/charter" --server.port=18080
   ```

   Every request needs the token as `Authorization: Bearer <token>`. In another terminal:

   ```bash
   auth="Authorization: Bearer $(cat token)"
   api=http://127.0.0.1:18080/api/v1
   ```

4. Read the API root. Every other resource is linked from it. `/api/v1` without the slash answers
   `308 Permanent Redirect` to it, so `curl -L` follows it.

   ```bash
   curl -sS -H "$auth" "$api/" | jq ._links
   ```

5. Check that the offering lists your packs:

   ```bash
   curl -sS -H "$auth" "$api/offering" | jq '[.packs[] | {packId, level}]'
   ```

6. Create an activation: the packs it builds on and what it selects. `org-base` depends on `built-in`, so naming
   `org-base` brings both:

   ```bash
   curl -sS -H "$auth" -H 'Content-Type: application/json' "$api/activations" -d '{
     "schemaVersion": 2,
     "packs": [{"packId": "org-base"}],
     "selected": {"directive": ["DIRECTIVE_001", "DIRECTIVE_003"], "agent_profile": ["java-jenny"]}
   }' | tee activation.json | jq ._links
   ```

   The answer is `201`, with `Location` and the activation's links.

7. Read the effective guidance through the activation's `artifacts` link, a template with `{?kind,state}`:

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
| A git repository | `charter.pack-sources.git.enabled=true`, `charter.pack-sources.git.allowed-hosts=<host>,...` and **git 2.50.1 or later** on the `PATH` or at `charter.pack-sources.git.executable` |

For example, with org packs in `sources/`:

```bash
CHARTER_WORKTREE_TOKEN="$(cat token)" java -jar charter.jar \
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

## When something is refused

- **The offering is empty.** The packs are not where the service looks: compare the `Packs are read from` line of the
  log with where you copied them.
- **`503 pack_source_unavailable`.** Its `detail` names what to set: registration or the source kind switched off
  (the property and its environment variable), or, for git, that no git was found, or the version found and the
  2.50.1 the source needs.
- **`400` on `POST /packs`.** The body breaks the `PackSource` schema. The problem's `violations` name each breach at
  its JSON pointer, for example `/packId` with `missing_member`.
- **`422` on `POST /activations`.** The activation document is refused; its `violations` name each refused part.
