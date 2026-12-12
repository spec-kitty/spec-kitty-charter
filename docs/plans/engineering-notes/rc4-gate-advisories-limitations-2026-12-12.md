---
okf_version: "0.2"
title: "rc.4: the O2 release gate, the #706 decision and the known limitations, 2026-12-12"
description: "The open-packs release gate defined precisely and run today, what #706 adds against the guarantees that already exist, and the limitations an rc.4 states."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/release-candidates-2026-11-25
  - plans/charter-delivery-2026-12-01
  - plans/engineering-notes/charter-release-readiness-2026-12-12
  - plans/engineering-notes/identifier-collision-c1-2026-12-12
  - guides/check-packs
audience:
  - profile: governance-lead
    guidance_text: Read section 1 to decide O2, section 2 to decide #706, and section 3 for what rc.4's notes must state.
  - profile: charter-service-contributor
    guidance_text: Read section 1 for the gate's exact commands, and section 3 before you claim a limitation is fixed.
---

<!-- cspell:ignore Enlightened katex -->

# rc.4: the O2 release gate, the #706 decision and the known limitations

**Status: decision support, not a decision.** The Architect's release-runway rulings of 2026-12-12 asked for three
things: "Provide the actual O2 release-gate definition for decision", "Establish the purpose and existing guarantees
relevant to #706 before deciding", and "Document remaining known limitations".

## 1. The O2 release gate

### What the records say today [documented]

- **The gate in force**, from [Next release candidates](/plans/release-candidates-2026-11-25/), "Gating": "open-packs#343
  must be green against `main` before the release pull request merges."
- **The alternative O2 offers**, from the [delivery plan](/plans/charter-delivery-2026-12-01/): "pack-doctor, built at
  the release pull request's head, validates open-packs `main` with `--round-trip --full` at 0 violations, recorded by
  the release runner in the release pull request." The plan recommended keeping #343 if it was green by 2026-12-08,
  and replacing it otherwise.
- **The obstacle is the gate's wording, not open-packs' content.** "open-packs#343 green" names a pull request or
  issue. That cannot be checked at a charter release head, and this session cannot read open-packs' issues. What #343
  was to deliver is in open-packs `main` today: `charter.lock.yaml` pins charter commit `acb4b140`, and its
  `validate-packs.yml` runs two checks against that pin, `charter_pack_doctor.py` and `charter_service_check.py`.

### Proposed definition [recommendation]

The gate passes at a release pull request whose head is **H**, against open-packs `main` at a commit **C** recorded with
it, when all of the following hold:

1. **`./gradlew verifyAll` is green at H** (the required `CI gate / gate`).
2. **pack-doctor at H passes open-packs.** Run open-packs' own gate script with the pack-doctor jar built at H (or the
   release's pack-doctor asset, checked by its sha256):

   ```sh
   python3 scripts/ci/charter_pack_doctor.py --jar pack-doctor-<version>.jar --report-dir <dir>
   ```

   It must exit 0. That means every pack passes `validate --round-trip --full` (PACK, CLOSURE, REFERENCES, RELATIONS,
   ROUND_TRIP) at **0 violations**, and every invalid fixture is refused with its expected code.
3. **The service at H accepts open-packs.** Run open-packs' service check with the service jar built at H, against the
   packs contract at H:

   ```sh
   CHARTER_CONTRACT_DIR=<charter H>/contracts/packs \
     python3 scripts/ci/charter_service_check.py --jar spec-kitty-charter-service-<version>.jar
   ```

   It must exit 0. That means every pack composes, registers and reads back, the registered set composes, and every
   invalid fixture is refused at composition and at registration.
4. **The release pull request records the evidence**: H, C, the jars' sha256, both commands, and each run's summary
   line.

Notes on the definition:

- **Warnings and notices do not fail the gate.** `file_not_held` notices name files a pack carries that are not pack
  content, such as orientation READMEs. Only violations fail it.
- **A violation is either fixed or ruled.** It is fixed in open-packs, if it is a content defect, or in charter, if it
  is a service defect. Otherwise the operator rules on it in the release pull request, with an open-packs issue. It is
  never waived silently.
- **Steps 2 and 3 are the same checks open-packs' CI runs against its pin.** The gate only moves them from open-packs'
  pin to the release head. This is what "#343 green against `main`" was meant to establish.

### What the service check establishes, and what it does not

This is read from `scripts/ci/charter_service_check.py` at open-packs `8cdc2ea` (its docstring and its checks).

**It establishes**, for the service jar at H:

- **The service starts** on Java 25, with a token, both with registration off and with it on.
- **Composition.** Every pack under `packs/` and `tests/fixtures/valid/` is placed in one configuration root. The check
  requires that `GET /offering` answers 200, that it names every pack at the level the pack declares, that it resolves
  every `depends_on`, and that it names no pack nobody configured.
- **Registration.** The built-in-level packs are staged read-only. Every org and project pack is sent whole, as an
  archive (`PUT /packs/{packId}`), dependencies first, and its registration is polled to the end. Each registration
  must succeed and read back (`GET /packs/{packId}` 200). Every `file_not_held` diagnostic is classified against the
  packs contract: a file the contract leaves out stays a notice, and a file it treats as held content fails the run.
  The registered set must then compose. Registration runs the relation rules on each closure, the same rules
  pack-doctor's RELATIONS check runs.
- **Non-vacuity.** Every invalid fixture is refused with the exact code its `expected-code` file names, once at
  composition and once at registration. A service that accepts everything fails the gate.

**It does not establish:**

- **Guidance consumption.** No activation is created, and no effective read, action context, prompt, profile
  selection or references read is made. The contract scenarios in `verifyAll` and the journey qualification (#709)
  cover those.
- **The git and https sources, removal, replacement and dry run.** Only the archive path of registration is used.
- **Coexistence with packs from outside open-packs.** Only open-packs' own set is composed, so an id collision with a
  third party's pack is out of its reach (#704).
- **The native executables, macOS and Windows, the container profile, and concurrency.** It runs the jar only, on
  the runner's platform.
- **Content meaning** beyond what the rules check. A pack can pass and still say something wrong.

### Run today [observed]

Charter `main` `914d0e6` (pack-doctor jar sha256 `1a9aea27…`, service jar sha256 `42c11744…`) against open-packs
`main` `8cdc2ea`:

| Step | Result |
| --- | --- |
| 2. `charter_pack_doctor.py` | **Exit 0**. 20 packs, **0 violations**, 19 warnings (`file_not_held` notices), checks PACK, CLOSURE, REFERENCES, RELATIONS, ROUND_TRIP. All five invalid fixtures refused as expected (`case_variant`, `artifact_schema_error`, `pack_version_invalid`, `retired`, `pack_dependency_unknown`) |
| 3. `charter_service_check.py` | **Exit 0**. Every pack composes, then registers and reads back. The registered set composes (20 in the offering). All five invalid fixtures are refused at composition and at registration. "the charter service accepts every pack and refuses every invalid fixture" |

Step 1 was not run here against an rc.4 head, because the rc.4 scope is not set. It is section 9 of the
[release-readiness assessment](/plans/engineering-notes/charter-release-readiness-2026-12-12/).

One environmental note: without `CHARTER_CONTRACT_DIR`, step 3 fetches the packs contract of the *pinned* commit
from `raw.githubusercontent.com`. Anonymously that answered 404 for `acb4b140`. In open-packs' CI it runs with a
token, and the gate pins the contract at H in any case.

**Reading [interpretation].** By this definition, the gate is green today. O2 needs only to be ruled: whether this
definition replaces "open-packs#343 green". It does not need to wait for open-packs work.

## 2. #706: purpose and the guarantees that already exist

**What #706 does.** It moves markdownlint-cli2 from 0.18.1 to 0.24.2 in `tools/docs-lint`, the pinned docs tools of #703,
and turns off the new rule MD060 so that the lint result does not change.

**Purpose.** It clears the npm advisories of markdownlint-cli2 0.18.1's dependencies: js-yaml (three high, two
moderate) and markdown-it (two high, three moderate, one low). One low remains, in katex.

**The guarantees that already exist, without #706** [observed]:

| Guarantee | Source |
| --- | --- |
| The tools are pinned, with an integrity hash per package; `npm ci` refuses a mismatch | #703 |
| Nothing built or released contains them: they lint this repository's Markdown and nothing else | The workflows; no artifact includes `tools/` |
| The jobs that run them hold `permissions: contents: read` and no secrets | `docs-cleanliness.yml` |
| The Markdown lint job is advisory (`continue-on-error: true`); it cannot block or alter a merge | `docs-cleanliness.yml` |
| Their input is this repository's own `docs/**/*.md`, which arrives by reviewed pull request | `.markdownlint-cli2.jsonc`, `cspell.json` |

**What the advisories could do within those guarantees.** A crafted page or a `markdownlint-configure-file` comment in
a pull request could slow down that pull request's own lint job (quadratic CPU, ReDoS). A prototype pollution in a
short-lived lint process has nothing to reach. markdown-it is not even reached by markdownlint's built-in rules.

**Reading [interpretation]:** #706 adds no guarantee the release depends on. It removes the advisory noise. It is
reviewed, and its lint result is identical. It costs a version bump that adopts no new rule.

**Overtaken, 2026-12-12 (12:14 UTC):** the operator folded #706 into #703 (commit `e7fa4e29f`) and closed #706; #703 is
being landed by the operator's session. That is option (a) below. The assessment stays as the record of the guarantees
it rests on.

**Options for the decision:**

- **(a)** Merge it, as tool hygiene.
- **(b)** Close it and record the advisories as accepted, for the reasons above.

Either is consistent with the existing guarantees. Neither affects rc.4.

## 3. Known limitations an rc.4 states

Each item is labeled with its source:

- **[observed]**: run on `main` `914d0e6` on 2026-12-12;
- **[documented]**: an accepted record states it;
- **[relayed]**: reported by First Light or the triage, not re-run here.

### Governance semantics

- **L1.** **A pinned pack version is not held** [documented, observed]. The service holds one version of each pack. An active
  charter that pins a version the service no longer holds reports it in `pinNotHeld`, and the next write other than a
  create drops it into `droppedPins` (ADR-0085 decision 2; journey 09 probe).
- **L2.** **No outdated notice** for a pinned project [documented] (ADR-0085 decision 3).
- **L3.** **Earlier governance cannot be reconstructed** [documented]. `governanceFingerprint` cannot be resolved back to
  content, and the version history keeps labels only (ADR-0085 decision 5).
- **L4.** **Relation semantics are not one policy** [relayed, First Light A2]:
  - an unmet `requires` is not reported;
  - a `suggests` reached by a cascade is written in as a selection;
  - an anti-pattern in force reads like guidance.

### Composition and failure

- **L5.** **One unreadable file in any configured pack refuses `GET /offering` for every pack** [documented] (open question 36).
- **L6.** **Two packs of one level that define the same artifact id both register**, when no stored activation joins them.
  `GET /offering`, every pack-scoped `references` read, and an activation that names no packs then answer 500
  `pack_sibling_conflict` [observed] (#704;
  [C-1](/plans/engineering-notes/identifier-collision-c1-2026-12-12/)). Activations that name a valid set of packs keep
  working. **Workaround:** do not configure two same-level packs whose ids collide, or settle the collision with a
  distribution pack's `overrides` edge.
- **L7.** **An activation write that names an incompatible set of packs answers 500**, not a 4xx [observed] (C-1).

### Applicability (if I-1 joins rc.4)

These two hold only if the applicable-environments increment (I-1) is in rc.4. The Architect authorized it on
2026-12-12 as a preferred inclusion with a fallback (Wayfinder `dispatch/2026-12-12-architect-authorisation-i1.md`).

- **L21.** **Language applicability is staged** [documented, Architect's authorization of I-1, section 2]. The existing
  language applicability mechanism is kept for now, and it is inconsistent with D4. Generalized applicability is its
  intended successor, and a convergence item tracks the move. No deprecated alias is introduced (C-4).
- **L22.** **An inapplicable override still hides its target** [documented, the same authorization, section 4]. When an
  `overrides` edge's source does not apply in the activation's environment, its target still does not apply either.
  The service makes the resulting absence of applicable guidance intelligible to the consumer; it does not fix it.
  This is accepted as a bounded limitation of I-1, not ratified as the final semantics. Replacement versus conditional
  specialization is for later relationship-semantics work.

### Profiles and journeys

- **L8.** **A role pinned to a human profile does not select that profile's human specializations** [observed] (#707; journey
  11).
- **L9.** **Not built, with no ruling yet** [observed, journey qualification #709]:
  - a removal entry in a derived pack (ADR-0030 decision 7 leaves its shape open);
  - a `supports` relation between a companion asset and a rule;
  - the hosted login (ADR-0034 decision 5).

### Access and deployment

- **L10.** **One unscoped token** [observed]. Whoever holds it can register packs and change activations (#127; the
  [C-3 proposal](/plans/engineering-notes/token-reshape-c3-2026-12-12/)).
- **L11.** **Registration is off by default** (`charter.registration.enabled`) [documented].
- **L12.** **One writer per configuration root is not guarded** [documented]. A second process writing the same root is
  unsupported (#349; ADR-0061).
- **L13.** **No list of activations** [relayed, First Light A1 G15]. `GET /activations` answers 405.
- **L14.** **A configured built-in pack answers 404 on `getPack` and `getPackDocument`** [relayed, triage T14, A1 G13].
- **L15.** **Independent deployment is the direction**, recorded as Proposed in ADR-0086 (#711). Until it is accepted, the
  records still describe a CLI-started local service.

### Clients and tools

- **L16.** **Generated clients raise on a 304**, and the generated Python client cannot decode `GET /openapi.yaml`
  [observed] (#710 documents both).
- **L17.** **The pack checker is renamed pack-doctor, with no alias**, and its release asset is `pack-doctor-<ver>.jar`
  [documented] (release-candidates plan, ruling 3).
- **L18.** **The contract is a candidate** [documented]. `0.2.0-rc.4` lists twelve breaking charter-contract changes against
  `rc.3`, and the packs contract has its own. A candidate is not a compatibility baseline (ADR-0022 R1).

### Process

- **L19.** **SonarCloud evidence is stale or unavailable, not passing** [observed]. No nightly analysis has completed since
  2026-11-28: from 2026-11-29 the scanner is refused (`Not authorized or organization not found`), and the job stays
  green because it is report-only. Any Sonar rating a release record cites is from 2026-11-28 or earlier. The operator's
  action is in #715.
- **L20.** **macOS is built and smoke-checked by CI only** [observed]. No person has run it (decision O4).

## Limits

- Section 1 was run with this session's builds of `914d0e6`, not with released jars, and at open-packs `8cdc2ea` only.
- The items marked [relayed] in section 3 were not re-run.
- Nothing here was reviewed by a second reader.
