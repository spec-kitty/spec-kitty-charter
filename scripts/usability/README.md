# Service usability run

`quickstart.sh` is the consumer's quickstart, [Run the service](../../docs/guides/run-the-service.md), run end to end
from a fresh temporary directory over charter's example packs (journey J11): path `a` places `built-in` and `org-base`
in `<config-root>/packs/` before the start, path `b` registers `org-base` through `POST /packs` with a filesystem
source. Each path creates an activation and reads its effective directives, checks every step, and prints its count of
consumer steps and the time from the start of the service to the first effective read. It exits 0 only when every
check holds.

```bash
scripts/usability/quickstart.sh [--jar <path>] [--path a|b|both] [--keep]
```

Without `--jar` it builds `:deployable:bootJar`. Like the run below, it is a manual tool, not a test.

## The open-packs usability run

`service-usability-run.sh` plays a client's part against the charter service. It starts the service, loads the
spec-kitty-open-packs, activates this repository's charter and reads an agent profile (default `java-jenny`) with
its governance, both from the pack and under the activation. After `GET /api/v1/` it follows only `_links`: it never
builds a URL (only the bootstrap calls, `GET /api/v1/` and `POST /packs`, are written out). A relation that a hop
expects and the answer lacks fails that hop, and the line names the hop and the
relation. It proves FR-011, SC-001 to SC-003 and NFR-003 of the `agent-profile-reads` mission and, with its mission type
walk, SC-001 of the `mission-type-reads` mission.

The script stays a manual tool against the open-packs pin, for usability runs (operator ruling, 2026-11-14). It is
not a test and runs in no workflow: the live charter selects artifacts the packs do not hold, and the script's
`unheld-selections` workaround drops them and still passes. The walk is proven per pull request by journey 12,
`contracts/charter/scenarios/journeys/journey-12-a-mission-walk-under-one-activation.feature` (#572), over charter's
own example packs with an activation written for them, so a refused selection fails it. Its walk of every step's
action context and prompt is `@WIP` until slice F (#537) adds the example packs' missing action nodes. The proof over
real open-packs content belongs to spec-kitty-open-packs (ADR-0070).

## Run it

```bash
JAVA_HOME=<your JDK 25 home> scripts/usability/service-usability-run.sh \
  --open-packs ../spec-kitty-open-packs --profile java-jenny
```

| Option | Meaning |
|---|---|
| `--open-packs <dir>` | A checkout of spec-kitty-open-packs. Its `HEAD` must equal `openPacksRef` in `gradle.properties`. Required unless `--attach`. |
| `--profile <id>` | The agent profile to read. Default `java-jenny`. |
| `--jar <path>` | A built service jar. Default: build `:deployable:bootJar` (`./gradlew --max-workers=1`, in the foreground). |
| `--keep` | Leave the service running and the temporary directory in place. The output says how to stop it. |
| `--packs <a,b>` | The open-packs directories to register through `POST /packs`. Default `internal,qa`. |
| `--strict` | Treat selections no registered pack holds as a failure instead of a named workaround. |
| `--attach <base-url>` | Walk a service that is already running and provisioned. The token comes from `CHARTER_TOKEN`. |
| `--self-check` | Run the pure parts of the client without a service (`expand`, href resolution, option parsing, the mission type walk's set checks, and `charter-to-activation.py --self-test`). Exit 0 or 1. |

An option that takes a value (`--open-packs`, `--profile`, `--jar`, `--packs`, `--attach`) and gets none, or gets
another option in its place, exits 2 with the usage text.

## What it does

1. **Packs, as pinned.** Since open-packs split `built-in` (open-packs #73), `built-in` aggregates bundles through
   `depends_on` and holds no artifact of its own. The run reads the pin's `pack.yaml` files and configures the
   `depends_on` closure of `built-in`, of the pack that holds the profile (`java` for `java-jenny`), of the pack that
   holds the mission type (`foundation` for `software-dev`) and of each `--packs` pack's dependencies, less the `--packs`
   packs, which are registered instead. Each is extracted with `git archive` at the pin into `<config-root>/packs/`; the
   git tree of each copy is computed in a scratch repository and must equal `git rev-parse HEAD:packs/<dir>`. No pack is
   edited. The service starts with registration and the filesystem pack source on, a random
   token (passed in the environment, and to curl through an options file) and port 0.
2. **Registration.** Each pack of `--packs` goes through `POST /packs` with a filesystem source, under the name its
   `pack.yaml` declares (the registration requires `packId` to equal it: `internal` is `spec-kitty-internal`). A pack
   is registered as it is: a refusal fails its hop, with the violations printed, and no staged copy is tried. The
   project pack (`.kittify/charter-packs`) is tried as it is.

   Since slice B (#466) the service refuses `pack.md`, `PROVENANCE.md` and `org-charter.yaml` by name, as
   `retired`, and excludes Markdown no rule models. A `pack.yaml` that still declares `active_charter` is refused as
   unreadable (`pack_unreadable` at `pack`); the detail names the undeclared key, and the pack's other faults show
   only once the key is removed. The registration hops pass from the pin `1692a3b`,
   which carries spec-kitty/spec-kitty-open-packs#241 (the README as the pack document) and
   spec-kitty/spec-kitty-open-packs#242 (the org charter as a governing preset).
3. **The activation document.** `charter-to-activation.py` turns `.kittify/charter/charter.yaml` into an activation
   document and adds the profile. It maps the directive slugs to the ids the service holds
   (`001-project-intent-directive` is `PROJECT_001`). An activation names its root packs (ruling B3-4, #704), so the
   run reads the offering through the root's `offering` link and passes every pack it serves as `--pack`, in merge
   order.
4. **The walk** (hop ids in the output):
   - pack-scoped: root `artifacts` (`packId=` the pack holding the profile, `kind=agent_profile`) → the profile's list item `self` → body and
     `governance` → each held entry's `artifact`;
   - under the activation: root `activations` (method POST, the document) → the answer's `self` (A3) →
     that activation's `artifacts` (A4, `kind=agent_profile`, `{?kind,state}`) → the profile's item `effective-artifact` → body and `governance` → each
     held entry's `effective-artifact` and `artifact`.

   **Which entries must carry a link.** The service links `artifact` and `effective-artifact` only on a held entry
   whose kind has a pack-scoped read; `procedure` has none, so there is nothing to point to. The client does not keep
   a table of kinds. For an entry that lacks the link it asks the service: it follows the root `artifacts` link with
   that entry's `packId` and `kind`. `200` means the kind is served, so the missing link fails the hop. `400` means the
   kind is not served (a 400 Problem without a code, per `contracts/charter/paths/packs_packId_artifacts.yaml`), so the
   absence is expected. The answer is cached per kind. Any other answer fails the hop, because the client cannot
   classify the entry. Nothing is skipped silently: each walk prints `not linked, kind not served: <relation> <kind> x<n>`,
   the summary lists the counts by kind, and the `RESULT` line carries their total as `unlinked=<n>`. Entries with
   `held=false` have no pack and are counted in the walk line.

   - mission type, pack-scoped (#99): root `artifacts` (`packId=` the pack holding the type, `kind=mission_type`) → the `software-dev`
     list item `self` → each step's `self` (13: 8 in sequence, in order, and 5 on demand) → each step's `substeps`
     where present (exactly 5 steps author them: specify, plan, tasks, implement, review; the step contracts are folded
     into the steps, ADR-0077) → each expected output's `skeleton` (exactly 2:
     specify → `spec-template.md`, plan → `plan-template.md`) → each listed skeleton's `self` (4);
   - mission type under the activation: the activation's `artifacts` (`kind=mission_type`) → the item's
     `effective-artifact` → the same steps, their substeps and skeletons → the graph's
     action nodes of `software-dev`, each `effective-artifact` (its step read; `specify` must be among them) → the
     action context of `software-dev/specify`, its `effective-artifact` and `artifact` (the step under the activation
     and in the pack that holds the type).

   The expected ids are constants at the top of the mission type section (`MT_*`). A step id, a step with substeps, a skeleton or
   listed skeleton the walk did not reach fails a hop that names the relation it expected; one it reached but did not
   expect fails too. Each scope prints a `MISSION <scope> type=software-dev steps=<n>/13 substeps=<n>/5
   bound-skeletons=<n>/2 skeletons=<n>/4 hops=<ok>/<all>` line before `RESULT`, and the graph and context part a
   `MISSION graph+context` line; their hops count in `RESULT` too.

   **Hrefs.** An href is followed when it is a path starting with `/` (relative to the service's base) or an absolute
   URL on the base the script started or was attached to. An absolute URL on any other origin, a `//` reference, or a
   path without a leading `/` is not followed and fails the hop with a message, so the bearer token never leaves the
   service. URI-template variables are percent-encoded when filled (RFC 6570).
5. **Assertions.** `java-conventions` is a `requires` entry (SC-003); every governance entry carries `edge`; 20 reads
   on each path have a p95 under 500 ms (NFR-003).

## Workarounds

Nothing is silent. Every workaround prints as `[WORKAROUND]` when it is applied and again in the summary.

| Name | When | What it does |
|---|---|---|
| `project-pack (#452)` | The project pack is refused. | Skips it. No edit is tried. |
| `unlinked-graph-and-context` ([#469](https://github.com/spec-kitty/spec-kitty-charter/issues/469)) | The activation links neither `graph` nor an action context. | Takes `/graph` and `/mission-types/software-dev/actions/specify/context` from the contract, appended to the activation's `self` href. These are the only paths the walk builds after the bootstrap; every read beyond them is followed. If the activation links `graph`, the link is followed and no workaround is named for the graph; the action context path is always built (the activation offers no context template). |
| `unheld-selections` | The activation is refused `activation_invalid` only with `unknown_artifact` violations. | Leaves out exactly the selections the service names, and lists them. `--strict` fails instead. |

The script only removes what it made: the temporary directory is removed only if it is the directory `mktemp` returned
for this run (it carries a marker file). The `unmodelled-files (#451)` workaround, which registered a staged copy without
the refused files, is gone: the charter's model has no tolerance for the old shapes.

`charter-to-activation.py` fails (it exits 3 itself) on a top-level `activated_*` key it does not map, and on a mapped
key whose list is inline or indented, because either would drop selections without a word. The run then fails hop A2
and exits 1.

## Exit codes

| Code | Meaning |
|---|---|
| `0` | Every hop answered 2xx, the assertions held and both p95 values are under 500 ms. If the `RESULT` line says `unheld=<n>` with n above 0, it is a pass with named gaps: report those selections to the operator, they are not covered by the proof. |
| `1` | A hop failed, an assertion failed or a p95 was too high. The summary lists them. This is the code of the red baseline. |
| `2` | Usage or prerequisite error: an option without its value, an unknown option, a missing tool, no checkout, or a checkout that is not at the pin. |
| `3` | The service could not be built or did not start. |
| `4` | The packs could not be provisioned: a configured pack's copy differs from the pin, a pack is missing, or the profile or mission type is not held by exactly one pack. |
| `130`, `143` | Interrupted. The service is stopped unless `--keep` is given. |

With `--keep`, the stop hint is printed before the last line. The last line is `RESULT PASS|FAIL hops=<ok>/<all> failed=<n> workarounds=<n> unheld=<n> unlinked=<n> p95=<pack>/<activation>ms client=<8>[-dirty] [jar=<12>|service=unknown] pin=<8>`.
`client` is `git describe --always --dirty` of this repository, the tree Gradle builds without `--jar`; with `--jar`, `jar` is the
start of the jar's sha256, and with `--attach` the service under test is `unknown`. `--attach` creates one activation on that
service and does not delete it.
The service is stopped when the script ends, unless `--keep` is given.

When `--jar` is not given the script builds with `./gradlew --max-workers=1 :deployable:bootJar`. That leaves the Gradle
daemon running after the build, which the repository's rules allow (never `--stop` it). The script stops only the
service it started.

## Prerequisites

`bash` 4.2 or later (the script uses associative arrays; the macOS `/bin/bash` 3.2 is too old, the script refuses it),
GNU coreutils (`realpath -e`, `sha256sum`; BSD `realpath` lacks `-e`), `curl`, `jq`, `git`, `tar`, `awk`, `python3` (run with `-I`, standard library only) and a JDK 25. Gradle runs
only when `--jar` is not given.

## Self-test

`python3 -I scripts/usability/charter-to-activation.py --self-test` checks all 16 entries of the slug table: a slug
`NNN-...` must map to `DIRECTIVE_NNN`, and the six others are listed in the test. It also reads
`governance.charter.selected_directives` of `.kittify/charter/charter.yaml` and requires each id to be a value of the
table and to appear in the translated document. A wrong id in the table fails it; it would otherwise reach the service
as a 422 `unknown_artifact` and look like a pack gap. `service-usability-run.sh --self-check` runs it among its own.

## Scoped tokens demo

`b2-scoped-tokens-demo.sh [--jar <path>] [--keep]` shows the scoped tokens of ADR-0087 against the built jar. It
starts the service over the example packs `built-in` and `org-base` with `CHARTER_TOKEN` and three scoped tokens in
`CHARTER_SCOPED_TOKENS` (a consumer without `offering:publish`, a publisher and a modify-only token), then checks that
the consumer is refused a registration with `403 scope_missing` and `WWW-Authenticate: Bearer
error="insufficient_scope", scope="offering:publish"`, that the publisher registers a pack and polls it, that the
consumer reads the offering, the pack and an activation, and that the modify-only token selects an artifact but cannot
re-point the activation's packs. The last line is a summary; it exits 0 only when every check holds. It needs `bash`
4, `curl`, `jq`, `tar`, `sha256sum` and a JDK 25.

## Additive presets demo

`j3-presets-demo.sh [--jar <path>] [--keep]` shows journey J3 against the built jar: establishment, modification and
scoped replacement are told apart. It starts the service over the example pack `built-in` (copied under
`CHARTER_CONFIGROOT/packs`) with `CHARTER_TOKEN` and three scoped tokens in `CHARTER_SCOPED_TOKENS`: a composer
(`activation:compose activation:read offering:read`), a modifier (`activation:modify activation:read`) and a curator
holding both write scopes. The composer selects `DIRECTIVE_024`, `DIRECTIVE_030` and a tactic, the modifier
`DIRECTIVE_032`; the modifier's `{}` application of the preset `minimal` keeps all four and adds the preset's members,
each `applied` entry `added`; the modifier is refused `replaceActivation` and `{"replace": true}` with
`403 scope_missing` naming `activation:compose`, and so is its unselect of one of the preset's members (B2-3, the
compose guarantee), which the curator's unselect then reports `removed`; the curator's `{"replace": true}` makes each
kind the preset lists exactly its members, reporting the missing member as `added` and the removals as `removed`; the
packs never change. The last line is a summary; it exits
0 only when every check holds. It needs `bash` 4, `curl`, `jq`, `sha256sum` and a JDK 25.

## Compose guarantee demo

`b2-3-compose-guarantee-demo.sh [--jar <path>] [--keep]` shows B2-3's compose guarantee (ADR-0087 amendment of
2026-12-13) against the built jar: a token that holds `activation:modify` alone adds to what an activation has
established and never undoes or undermines it. It starts the service over the example packs `built-in` and `tensions`
with a composer, a modifier and a curator, as the additive presets demo does. The composer establishes an activation
that selects `TENSION_UNREC_A` and `TENSION_ONE_A`. The modifier's unselect of `TENSION_ONE_A` (a direct route) and its
select of `TENSION_UNREC_B` (an indirect route: an unreconciled tension with the established `TENSION_UNREC_A`) are
each `403 scope_missing` naming `activation:compose`, the second with a detail naming the conflict, and nothing is
stored; its select of `TENSION_REC_A`, which disturbs nothing, is `200`. The curator makes both refused writes. The
last line is a summary; it exits 0 only when every check holds. It needs what the additive presets demo needs.

## Context walk latency

`context-walk-latency.py` measures what a client pays to assemble one coherent context per action of a mission type
(J5): it creates an activation, optionally applies a preset, then for each action reads the action context, each
in-force item's `artifact` and `references` links, and the action prompt. It counts every call and its wall time and
caches nothing on the client side, so the numbers are the service's. Use it for a before and an after with the same
packs, mission type and preset; the last line is a JSON summary.

```bash
python3 -I scripts/usability/context-walk-latency.py http://127.0.0.1:8080 <token-file> software-dev \
  --preset built-in/default
```

The J5 baseline and its after were taken with it over all 19 spec-kitty-open-packs packs at `8cdc2ea` (1,020 files),
the `default` preset of `built-in`, and `software-dev` (13 actions, 65 calls). The median of three runs per jar on one
machine:

| Jar | Walk | Context | Artifact | Prompt | Bytes |
| --- | --- | --- | --- | --- | --- |
| main `7d75452` | 21.5 s | 0.356 s | 0.270 s | 0.489 s | 393,109 |
| with the J5 memos | 8.7 s | 0.094 s | 0.121 s | 0.212 s | 393,109 |

The per-kind columns are average seconds per call. The bytes are the same: the memos change the time a read takes,
never what it answers.

## The context walk with inline bodies (J5)

`context-walk-include-body.py` counts the HTTP calls and the wall time a client spends assembling the context of every
action of a mission type when it reads each action context with `include=body`: an item that carries its `body` needs
no read of its `artifact` link, so a walk is one context read and one prompt read per action. It is the variant of the
J5 baseline walk, `context-walk-latency.py` (above; the same walk with a read per item). Both take the same arguments
and print the same JSON summary on their last line, so the two compare call for call on one jar:

```bash
python3 -I scripts/usability/context-walk-include-body.py http://127.0.0.1:<port> <token file> software-dev --packs built-in
```

## Open Book C: practical consumption with real content

`open-book-c/run.sh` starts the service over an Open-Packs checkout, the charter's `book-facets` and `book-project`
example packs and four test fixtures (`open-book-c/fixtures/`, not Open-Packs content), and reads five scenarios: a
book undertaking and test-first guidance, a pin with a conditional overrider, review corroboration, unspecified and
none-declared allowances, and two independently published offerings. It prints what Charter served and checks the
behavior the report relies on; it is a record, not a suite, and no CI job runs it. It needs Open-Packs `198e3530`
or later, where the test-first tactics are conditioned on medium (Open-Packs #400) and role separation is chosen in
proportion (Open-Packs #401). The report is
[Open Book C](/plans/engineering-notes/open-book-c-practical-consumption-2026-12-13/).

```bash
scripts/usability/open-book-c/run.sh --open-packs <open-packs checkout> [--jar <path>] [--keep]
```
