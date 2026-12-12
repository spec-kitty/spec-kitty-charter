---
okf_version: "0.2"
title: "The 0.x compatibility policy and its enforcement, reviewed for the unwired phase, 2026-12-12"
description: "What the contract's compatibility rules enforce today, which already allow I-1 to break, which wording is obsolete for an unwired service, and what validation must stay."
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - adr/0022-contract-versions-start-at-0-x
  - plans/engineering-notes/charter-release-readiness-2026-12-12
audience:
  - profile: charter-service-contributor
    guidance_text: Read "What a breaking change needs today" before you ship I-1 or any other breaking change on 0.x.
  - profile: governance-lead
    guidance_text: Read "Proposed changes" for the wording to update; none needs a new decision.
---

<!-- cspell:ignore unwired Enlightened behavioural -->

# The 0.x compatibility policy and its enforcement, reviewed for the unwired phase

**Status: a review requested by the Architect's clarification of 2026-12-12.** It was prepared for E2 and the I-1
increment. The clarification, section 4: "The Architect explicitly does not require backwards compatibility with
earlier Charter RCs while the system is unwired … Review the compatibility policy and its enforcement to reflect this
phase. A changelog Breaking entry is routine administration, not a new architecture referral … Retain meaningful
contract validation, security, integrity and behavioural verification; relax obsolete compatibility approval
requirements rather than hiding failures or disabling unrelated checks."

## What is enforced today

[documented: the `ReleaseGate` Javadoc is the authority; `contracts/build.gradle.kts`, `checkContractCompatibility`]

| Mechanism | What it does | Effect on a breaking change now |
| --- | --- | --- |
| **oasdiff breaking check** (`checkContractCompatibility`, in `verifyAll`) | Compares the bundle with a *baseline*: the newest **final** release of the same line (`0.2.x` while the major is 0) | **None.** The 0.2 line has no final release, and a candidate is never a baseline (ADR-0022 R1), so the gate says there is no baseline and passes. A new `0.3.0-SNAPSHOT` has no 0.3 final either |
| **`### Breaking` subsection** (`ReleaseGate` rule 8) | Required in the top CHANGELOG section when the release line moves above the previous final release, unless a candidate of the same line already holds one | On `0.2.0-SNAPSHOT` the line is already open, and `0.2.0-rc.1` holds `### Breaking`. An I-1 break adds one changelog fragment under `### Breaking` |
| **Version and order gates** (rules 1 to 7) | `info.version` equals the top heading, headings descend, and tags agree with the CHANGELOG | Unaffected by breaking |
| **Compatibility fixtures** (`compatibilityFixtures`) | Planted `breaking-*` and `compatible-*` pairs prove that the oasdiff check itself works | Unaffected: it tests the checker, not the contract |
| **Validation**: lint (`lintContract`, the charter ruleset), closed response objects, the raised-code check, contract scenarios, the whole-pack round trip, ArchUnit | Contract coherence and behavior | **Must stay.** This is the "meaningful validation" the Architect keeps |
| **Handshake** (ADR-0022 D3: the same `0.y` only) | A client accepts only its own 0.y minor | No client does the handshake today |
| **charter.md, non-negotiable failure 2** | "contract changes follow the contract's own versioning rules (ADR-0022: the 0.x line may break on a minor, with a `### Breaking` CHANGELOG entry; no released contract is broken incompatibly)" | Met by a `### Breaking` fragment. "Released" here means a *final* release, per R1 |

## What a breaking change needs today

For I-1, or any other break on the 0.x line before a final release:

1. **One changelog fragment** under `### Breaking`, in `contracts/charter/changes/` (and in `contracts/packs/` if the
   packs contract changes). It says what breaks and what a consumer changes. This is routine; there is no referral.
2. **Keep the contract coherent.** Lint, the closed-object and raised-code checks, the scenarios and the whole-pack
   round trip stay green, with the canonical shape only. Fixtures, example packs, contract examples and scenarios
   are updated with the change (charter.md, "Designing during the rewrite").
3. **Regenerate the generated client** (`client-java`, which `checkClientReproducible` regenerates). Update the
   cooperating packs: open-packs, at its next pin bump.
4. **No version bump is required.** It can stay in `0.2.0-SNAPSHOT` toward `0.2.0-rc.4`, or open `0.3.0-SNAPSHOT`
   (a routine timing choice). Either passes the gates.
5. **No alias, no reading of the old shape, no migration code** (charter.md; the Architect's clarification).
   Existing stored data gets proportionate handling. Stored activations are documents in the configuration root. If I-1
   changes `ActivationConfig` additively, as the I-1 spec's additive `environment` field does, old documents stay
   valid. If a change makes them invalid, say so in the Breaking entry and give the one-line remedy.

## Proposed changes

None of these needs a new decision; each aligns wording with the clarification.

1. **ADR-0022 D2.** "lists each break and what core's seam has to change" becomes "lists each break and what a
   consumer has to change". Core is not a consumer while the service is unwired. A dated note, not a rewrite.
2. **`contracts/charter/changes/README.md`**, line 24. The same change: "says what a consumer has to change".
3. **A dated note on ADR-0022**, recording the Architect's posture: while the service is unwired, compatibility with
   earlier release candidates is not required. A stronger commitment, from a final release on, is set when actual
   consumer integration is prepared.
4. **No gate change.** The release gate already does what the phase needs: it compares only against final releases,
   and requires a Breaking entry. Disabling `checkContractCompatibility`, or adding a skip, would hide failures for no
   gain. Leave it as it is.

## Limits

- The packs contract's release gate (`checkPacksReleaseTag`, #650) was not read in detail; it follows the same
  `ReleaseGate`.
- The review read the gate's Javadoc and the task code. It did not run the gate on an I-1 branch.
