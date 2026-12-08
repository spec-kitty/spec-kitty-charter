---
title: "First Light A2 evidence: relation and walker probes"
description: The probe pack, its variants, the probe script and the raw outputs behind the A2 graph walker and relationship assessment.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships
audience:
  - profile: charter-service-contributor
    guidance_text: Read this to repeat a probe or to check a finding against its raw output.
---

# First Light A2 evidence: relation and walker probes

**Status: investigation evidence, not a decision.** Raw records behind
[a2 graph walkers and relationships](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a2-graph-walkers-and-relationships/), produced against the pinned baseline in
the [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Bearer tokens appear only as `$TOKEN`; local scratch
paths are replaced. Files are reproduced as they were written, each under its own heading.

<!-- markdownlint-disable MD010 -- raw tool output below contains tab characters and is kept verbatim -->

## `01-register.out`

```text
{
 "registrationId": "01M97KMQT76GM1QY4EN268XXNT",
 "state": "succeeded",
 "packId": "fl3a2",
 "acceptedAt": "2026-12-07T06:39:15.281757326Z",
 "_links": {
  "self": {
   "href": "/api/v1/pack-registrations/01M97KMQT76GM1QY4EN268XXNT"
  },
  "pack": {
   "href": "/api/v1/packs/fl3a2"
  }
 },
 "finishedAt": "2026-12-07T06:39:17.054266804Z",
 "result": {
  "packId": "fl3a2",
  "descriptorPackId": "01M7QFX0000000000000000A2A",
  "name": "fl3a2",
  "version": "1.0.0",
  "level": "org",
  "revision": "sha256:8b8480d1add42218454c0964e837da3ff3c107b1c5ce76f842627f35a86adf08",
  "_links": {
   "self": {
    "href": "/api/v1/packs/fl3a2"
   },
   "artifacts": {
    "href": "/api/v1/packs/fl3a2/artifacts{?kind}",
    "templated": true
   },
   "presets": {
    "href": "/api/v1/packs/fl3a2/presets"
   }
  },
  "diagnostics": [],
  "notices": {
   "activationsAffected": [],
   "floorAdded": [
    {
     "kind": "directive",
     "artifactId": "GM"
    }
   ],
   "floorRemoved": [],
   "locksAdded": [
    {
     "kind": "agent_profile",
     "artifactId": "generic-agent"
    }
   ],
   "locksRemoved": []
  },
  "outcome": "created"
 }
}
```

## `02-probe.out`

```text
select directive:RQ_S null -> 200 {}
select mission_type:software-dev null -> 200 {}

### rq: RQ_S requires RQ_T; RQ_S selected, no cascade
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["active", "selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RQ_S']
skipped: {"activationId": "rq", "revision": "sha256:fba6a4af6a2754b741074879f6b27efaa168fec6dc9fe31895897759cc6e946a", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rq/skipped"}}}
context entries (mine): [{"kind": "directive", "artifactId": "GM", "packId": "fl3a2", "level": "org", "state": "active", "required": true, "policy": "open", "reason": "required", "appliesThrough": "project", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/GM"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/GM"}}}, {"kind": "directive", "artifactId": "RQ_S", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "appliesThrough": "project", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_S"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RQ_S"}}}]
context keys: ['activationId', 'revision', 'governanceFingerprint', 'missionType', 'action', 'artifacts', 'enhancements', 'tensions', 'skipped', '_links']
references RQ_S: 200 {"items": [{"reference": "directive:RQ_T", "relation": "requires", "urn": "directive:RQ_T", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RQ_T"}}, "holdingPack": {"packId": "fl3a2", "descriptorPackId": "01M7QFX0000000000000000A2A", "name": "fl3a2"}}], "_links": {"self": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_S/references"}, "up": {"href": "/api/v1/activations/rq"}}}
effective read RQ_S keys: 200 ['activationId', 'revision', 'governanceFingerprint', 'kind', 'artifactId', 'packId', 'level', 'state', 'required', 'policy', 'reason', '_links']
select directive:RQ_S {"cascade": ["all"]} -> 200 {}

### rqc: RQ_S selected with cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["active", "selected"], "RQ_T": ["active", "selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RQ_S", "relation": "requires", "target": "directive:RQ_T"}]
graph nodes(mine): ['directive:GM', 'directive:RQ_S', 'directive:RQ_T']
skipped: {"activationId": "rqc", "revision": "sha256:0987b36628d1d2ffa54282f79e3475ae4f551226e919105d9de1946208a532f3", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rqc/skipped"}}}
select directive:RF_S null -> 200 {}

### rf: RF_S refines RF_T; RF_S only, no cascade
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["active", "selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RF_S']
skipped: {"activationId": "rf", "revision": "sha256:93ef4356aa6014ff5125e0cc3ef58cf94d15b34f43bc3c41b89ff7f6e15b94e8", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rf/skipped"}}}
select directive:RF_S {"cascade": ["all"]} -> 200 {}

### rf: RF_S cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["active", "selected"], "RF_T": ["active", "selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RF_S", "relation": "refines", "target": "directive:RF_T"}]
graph nodes(mine): ['directive:GM', 'directive:RF_S', 'directive:RF_T']
skipped: {"activationId": "rf", "revision": "sha256:8589d5555f45c47f68c7bf97d25cbeab0643ba697c84a129e142467f1424512c", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rf/skipped"}}}
effective read RF_T: 200 {"activationId": "rf", "revision": "sha256:8589d5555f45c47f68c7bf97d25cbeab0643ba697c84a129e142467f1424512c", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "kind": "directive", "artifactId": "RF_T", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "_links": {"self": {"href": "/api/v1/activations/rf/artifacts/directive/RF_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RF_T"}, "up": {"href": "/api/v1/activations/rf"}}}
select directive:OV_S {"cascade": ["all"]} -> 200 {}

### ov1: OV_S overrides OV_T; OV_S selected cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["active", "selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_S']
skipped: {"activationId": "ov1", "revision": "sha256:30b604237345ab52f67828a6761940829ca8dd6138f14fe9d37f370d22c04f02", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/ov1/skipped"}}}
select directive:OV_S null -> 200 {}
select directive:OV_T null -> 200 {}

### ov2: OV_S and OV_T both selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["active", "selected"], "OV_T": ["inactive", "overridden"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_S']
skipped: {"activationId": "ov2", "revision": "sha256:7fb175b9ea7d426042680a35d58499fd288ade7849cf244d56607fa204141526", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [{"kind": "directive", "artifactId": "OV_T", "overriddenBy": [{"kind": "directive", "artifactId": "OV_S"}]}], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/
effective read OV_T: 200 {"activationId": "ov2", "revision": "sha256:7fb175b9ea7d426042680a35d58499fd288ade7849cf244d56607fa204141526", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "kind": "directive", "artifactId": "OV_T", "packId": "fl3a2", "level": "org", "state": "inactive", "required": false, "policy": "open", "reason": "overridden", "_links": {"self": {"href": "/api/v1/activations/ov2/artifacts/directive/OV_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/OV_T"}, "up": {"href": "/api/v1/activations/ov2"}}}
select directive:OV_T null -> 200 {}

### ov3: OV_T only
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["active", "selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_T']
skipped: {"activationId": "ov3", "revision": "sha256:c75e17c820522b87f91ecd551b772315b64447cd3c6fab4cee203993512e5df7", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/ov3/skipped"}}}
select directive:TN_A null -> 200 {}
select directive:TN_B null -> 200 {}

### tn: TN_A tension TN_B, both selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["active", "selected"]}
graph edges: [{"source": "directive:TN_A", "relation": "tension", "target": "directive:TN_B", "reason": "tn-reason", "reconciledBy": [], "when": "tn-when"}]
graph nodes(mine): ['directive:GM', 'directive:TN_A', 'directive:TN_B']
skipped: {"activationId": "tn", "revision": "sha256:709647688e5ec99f2f7aea55aaca1017f5fdcd078aefd48729ef28b1ab05c469", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn/skipped"}}}
tensions: {"activationId": "tn", "revision": "sha256:709647688e5ec99f2f7aea55aaca1017f5fdcd078aefd48729ef28b1ab05c469", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "tensions": [{"source": "directive:TN_A", "target": "directive:TN_B", "reconciledBy": [], "reason": "tn-reason", "when": "tn-when"}], "findings": [{"code": "unreconciled_tension", "source": "directive:TN_A", "target": "directive:TN_B", "resolutions": ["reconcile", "deactivate_one_side"], "_links": {"effective-source": {"href": "/api/v1/activations/tn/artifacts/directive/TN_A"}, "effectiv
select directive:RC null -> 200 {}

### tn: plus RC reconciles both
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["active", "selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["active", "selected"]}
graph edges: [{"source": "directive:RC", "relation": "reconciles_tension", "target": "directive:TN_A"}, {"source": "directive:RC", "relation": "reconciles_tension", "target": "directive:TN_B"}, {"source": "directive:TN_A", "relation": "tension", "target": "directive:TN_B", "reason": "tn-reason", "reconciledBy": ["directive:RC"], "when": "tn-when"}]
graph nodes(mine): ['directive:GM', 'directive:RC', 'directive:TN_A', 'directive:TN_B']
skipped: {"activationId": "tn", "revision": "sha256:3f4b8af466db28dc992dd425fed267e9028bac4c9e9525d18d16b46087bdc5cb", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn/skipped"}}}
select directive:TN_A {"cascade": ["all"]} -> 200 {}

### tn1: TN_A only, cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:TN_A']
skipped: {"activationId": "tn1", "revision": "sha256:184eac8846bfc6f7596d58afcb3521d156d82ebac4adc186ef91734da29626d5", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn1/skipped"}}}
select directive:RJ {"cascade": ["all"]} -> 200 {}

### rj: RJ rejects probe-ap, cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["active", "selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RJ']
skipped: {"activationId": "rj", "revision": "sha256:5410ac2db63da4baf2ba1f9896e705dc73036a01b7afdc8ac35c6c36deb19d7c", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rj/skipped"}}}
select anti_pattern:probe-ap null -> 200 {}

### rj: plus probe-ap selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["active", "selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["active", "selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RJ", "relation": "rejects", "target": "anti_pattern:probe-ap"}]
graph nodes(mine): ['anti_pattern:probe-ap', 'directive:GM', 'directive:RJ']
skipped: {"activationId": "rj", "revision": "sha256:33dd21dcbec1d5da14dc308e39a2f6a019caf8df2607cf27d8b6fa598a87842a", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rj/skipped"}}}

### gm: empty: GM floor requires GM_DEP
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM']
skipped: {"activationId": "gm", "revision": "sha256:d397374cba5534809fc8bd250a9d89adab0db7efcc0b472674d53fe08580309d", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/gm/skipped"}}}
select agent_profile:CH {"cascade": ["all"]} -> 200 {}

### sp: CH specializes_from PA; CH cascade all
listing: {"CH": ["active", "selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["active", "selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["active", "selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "agent_profile:CH", "relation": "requires", "target": "directive:CH_REQ"}]
graph nodes(mine): ['agent_profile:CH', 'directive:CH_REQ', 'directive:GM', 'directive:PA_REQ']
skipped: {"activationId": "sp", "revision": "sha256:049c43676f1767b10f4c1115264ac7ba4bb400e7b9207afaaad6f878c0ebffe8", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/sp/skipped"}}}
effective profile CH: 200 {"activationId": "sp", "revision": "sha256:049c43676f1767b10f4c1115264ac7ba4bb400e7b9207afaaad6f878c0ebffe8", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "kind": "agent_profile", "artifactId": "CH", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "agentProfile": {"profileId": "CH", "name": "CH", "role": "implementer", "altRoles": [], "avatarImage": null, "capabilities": ["general-task-execution"], "model": null, "effort": null, "purpose": "Probe profile CH.", "specialization": {"primaryFocus": "Testing"}, "collaboration": {"handoffTo": [], "handoffFrom": [], "worksWith": [], "outputArtifacts": [], "operatingProcedures": [], "canonicalVerbs": []}, "modeDefaults": [], "specializationContext": null, "appliesToLanguages": [], "directiveReferences": [], "tacticReferences": [], "toolguideReferences": [], "styleguideReferences": [], "selfReviewProtocol": null, "excluding": null, "description": "Probe profile CH.", "routingPriority": 5, "schemaVersion": "1.0"}, "lineage": [], "governance": [{"kind": "directive", "artifactId": "CH_REQ", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "step": "requires", "relation": "requires", "via": "agent_profile:CH", "hops": 1, "edge": {}, "_links": {"effective-artifact": {"href": "/api/v1/activations/sp/artifacts/directive/CH_REQ"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/CH_REQ"}}}], "_links": {"self": {"href": "/api/v1/activations/sp/artifacts/agent_profile/CH"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/agent_profile/CH"}, "up": {"href": "/api/v1/activations/sp"}}}
select agent_profile:CH null -> 200 {}

### sp0: CH no cascade
listing: {"CH": ["active", "selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['agent_profile:CH', 'directive:GM']
skipped: {"activationId": "sp0", "revision": "sha256:01238137832de813be7a56c48169fff9bddd8086ee4c5f99c78e6ff53e051e0b", "governanceFingerprint": "sha256:9fe48e93517989e0ac7756f3fe6255326ef03be925ba5964994b132eda625461", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/sp0/skipped"}}}
effective profile CH (no cascade): 200 {"lineage": [], "governance": []}
select agent_profile:PA null -> 200 {}
effective profile CH (+PA selected): 200 {"lineage": [{"id": "PA", "pack": "fl3a2", "depth": 1}], "governance": [{"kind": "agent_profile", "artifactId": "PA", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "step": "lineage", "relation": "specializes_from", "via": "agent_profile:CH", "hops": 1, "edge": {}, "_links": {"effective-artifact": {"href": "/api/v1/activations/sp0/artifacts/agent_profile/PA"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/agent_profile/PA"}}}]}
```

## `03-pack-scoped.out`

```text
/packs/fl3a2/artifacts/agent_profile/CH 200 {"governance": [{"kind": "agent_profile", "artifactId": "PA", "urn": "agent_profile:PA", "step": "lineage", "relation": "specializes_from", "via": "agent_profile:CH", "hops": 1, "edge": {}, "packId": "fl3a2", "held": true, "_links": {"artifact": {"href": "/api/v1/packs/fl3a2/artifacts/agent_profile/PA"}}}, {"kind": "directive", "artifactId": "CH_REQ", "urn": "directive:CH_REQ", "step": "requires", "relation": "requires", "via": "agent_profile:CH", "hops": 1, "edge": {}, "packId": "fl3a2", "held": true, "_links": {"artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/CH_REQ"}}}, {"kind": "directive", "artifactId": "PA_REQ", "urn": "directive:PA_REQ", "step": "requires", "relation": "requires", "via": "agent_profile:PA", "hops": 2, "edge": {}, "packId": "fl3a2", "held": true, "_links": {"artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/PA_REQ"}}}]}
/packs/fl3a2/artifacts/directive/RQ_S 200 {}
/packs/fl3a2/artifacts/directive/RQ_S/references 200 {"items": [{"reference": "directive:RQ_T", "relation": "requires", "urn": "directive:RQ_T", "_links": {"artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RQ_T"}}, "holdingPack": {"packId": "fl3a2", "descriptorPackId": "01M7QFX0000000000000000A2A", "name": "fl3a2"}}]}
```

## `04-pack-relationships.out`

```text
405 {"title": "Method Not Allowed", "status": 405}
```

## `05-probe-rc3.out`

```text
select directive:RQ_S null -> 200 {}
select mission_type:software-dev null -> 200 {}

### rq: RQ_S requires RQ_T; RQ_S selected, no cascade
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["active", "selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RQ_S']
skipped: {"activationId": "rq", "revision": "sha256:fba6a4af6a2754b741074879f6b27efaa168fec6dc9fe31895897759cc6e946a", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rq/skipped"}}}
context entries (mine): [{"kind": "directive", "artifactId": "GM", "packId": "fl3a2", "level": "org", "state": "active", "required": true, "policy": "open", "reason": "required", "appliesThrough": "project", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/GM"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/GM"}}}, {"kind": "directive", "artifactId": "RQ_S", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "appliesThrough": "project", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_S"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RQ_S"}}}]
context keys: ['activationId', 'revision', 'governanceFingerprint', 'missionType', 'action', 'artifacts', 'enhancements', 'tensions', 'skipped', '_links']
references RQ_S: 200 {"items": [{"reference": "directive:RQ_T", "relation": "requires", "urn": "directive:RQ_T", "_links": {"effective-artifact": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RQ_T"}}, "holdingPack": {"packId": "fl3a2", "descriptorPackId": "01M7QFX0000000000000000A2A", "name": "fl3a2"}}], "_links": {"self": {"href": "/api/v1/activations/rq/artifacts/directive/RQ_S/references"}, "up": {"href": "/api/v1/activations/rq"}}}
effective read RQ_S keys: 200 ['activationId', 'revision', 'governanceFingerprint', 'kind', 'artifactId', 'packId', 'level', 'state', 'required', 'policy', 'reason', '_links']
select directive:RQ_S {"cascade": ["all"]} -> 200 {}

### rqc: RQ_S selected with cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["active", "selected"], "RQ_T": ["active", "selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RQ_S", "relation": "requires", "target": "directive:RQ_T"}]
graph nodes(mine): ['directive:GM', 'directive:RQ_S', 'directive:RQ_T']
skipped: {"activationId": "rqc", "revision": "sha256:0987b36628d1d2ffa54282f79e3475ae4f551226e919105d9de1946208a532f3", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rqc/skipped"}}}
select directive:RF_S null -> 200 {}

### rf: RF_S refines RF_T; RF_S only, no cascade
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["active", "selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RF_S']
skipped: {"activationId": "rf", "revision": "sha256:93ef4356aa6014ff5125e0cc3ef58cf94d15b34f43bc3c41b89ff7f6e15b94e8", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rf/skipped"}}}
select directive:RF_S {"cascade": ["all"]} -> 200 {}

### rf: RF_S cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["active", "selected"], "RF_T": ["active", "selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RF_S", "relation": "refines", "target": "directive:RF_T"}]
graph nodes(mine): ['directive:GM', 'directive:RF_S', 'directive:RF_T']
skipped: {"activationId": "rf", "revision": "sha256:8589d5555f45c47f68c7bf97d25cbeab0643ba697c84a129e142467f1424512c", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rf/skipped"}}}
effective read RF_T: 200 {"activationId": "rf", "revision": "sha256:8589d5555f45c47f68c7bf97d25cbeab0643ba697c84a129e142467f1424512c", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "kind": "directive", "artifactId": "RF_T", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "_links": {"self": {"href": "/api/v1/activations/rf/artifacts/directive/RF_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/RF_T"}, "up": {"href": "/api/v1/activations/rf"}}}
select directive:OV_S {"cascade": ["all"]} -> 200 {}

### ov1: OV_S overrides OV_T; OV_S selected cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["active", "selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_S']
skipped: {"activationId": "ov1", "revision": "sha256:30b604237345ab52f67828a6761940829ca8dd6138f14fe9d37f370d22c04f02", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/ov1/skipped"}}}
select directive:OV_S null -> 200 {}
select directive:OV_T null -> 200 {}

### ov2: OV_S and OV_T both selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["active", "selected"], "OV_T": ["inactive", "overridden"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_S']
skipped: {"activationId": "ov2", "revision": "sha256:7fb175b9ea7d426042680a35d58499fd288ade7849cf244d56607fa204141526", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [{"kind": "directive", "artifactId": "OV_T", "overriddenBy": [{"kind": "directive", "artifactId": "OV_S"}]}], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/
effective read OV_T: 200 {"activationId": "ov2", "revision": "sha256:7fb175b9ea7d426042680a35d58499fd288ade7849cf244d56607fa204141526", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "kind": "directive", "artifactId": "OV_T", "packId": "fl3a2", "level": "org", "state": "inactive", "required": false, "policy": "open", "reason": "overridden", "_links": {"self": {"href": "/api/v1/activations/ov2/artifacts/directive/OV_T"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/OV_T"}, "up": {"href": "/api/v1/activations/ov2"}}}
select directive:OV_T null -> 200 {}

### ov3: OV_T only
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["active", "selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:OV_T']
skipped: {"activationId": "ov3", "revision": "sha256:c75e17c820522b87f91ecd551b772315b64447cd3c6fab4cee203993512e5df7", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/ov3/skipped"}}}
select directive:TN_A null -> 200 {}
select directive:TN_B null -> 200 {}

### tn: TN_A tension TN_B, both selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["active", "selected"]}
graph edges: [{"source": "directive:TN_A", "relation": "tension", "target": "directive:TN_B", "reason": "tn-reason", "reconciledBy": [], "when": "tn-when"}]
graph nodes(mine): ['directive:GM', 'directive:TN_A', 'directive:TN_B']
skipped: {"activationId": "tn", "revision": "sha256:709647688e5ec99f2f7aea55aaca1017f5fdcd078aefd48729ef28b1ab05c469", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn/skipped"}}}
tensions: {"activationId": "tn", "revision": "sha256:709647688e5ec99f2f7aea55aaca1017f5fdcd078aefd48729ef28b1ab05c469", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "tensions": [{"source": "directive:TN_A", "target": "directive:TN_B", "reconciledBy": [], "reason": "tn-reason", "when": "tn-when"}], "findings": [{"code": "unreconciled_tension", "source": "directive:TN_A", "target": "directive:TN_B", "resolutions": ["reconcile", "deactivate_one_side"], "_links": {"effective-source": {"href": "/api/v1/activations/tn/artifacts/directive/TN_A"}, "effectiv
select directive:RC null -> 200 {}

### tn: plus RC reconciles both
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["active", "selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["active", "selected"]}
graph edges: [{"source": "directive:RC", "relation": "reconciles_tension", "target": "directive:TN_A"}, {"source": "directive:RC", "relation": "reconciles_tension", "target": "directive:TN_B"}, {"source": "directive:TN_A", "relation": "tension", "target": "directive:TN_B", "reason": "tn-reason", "reconciledBy": ["directive:RC"], "when": "tn-when"}]
graph nodes(mine): ['directive:GM', 'directive:RC', 'directive:TN_A', 'directive:TN_B']
skipped: {"activationId": "tn", "revision": "sha256:3f4b8af466db28dc992dd425fed267e9028bac4c9e9525d18d16b46087bdc5cb", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn/skipped"}}}
select directive:TN_A {"cascade": ["all"]} -> 200 {}

### tn1: TN_A only, cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["active", "selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:TN_A']
skipped: {"activationId": "tn1", "revision": "sha256:184eac8846bfc6f7596d58afcb3521d156d82ebac4adc186ef91734da29626d5", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/tn1/skipped"}}}
select directive:RJ {"cascade": ["all"]} -> 200 {}

### rj: RJ rejects probe-ap, cascade all
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["active", "selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM', 'directive:RJ']
skipped: {"activationId": "rj", "revision": "sha256:5410ac2db63da4baf2ba1f9896e705dc73036a01b7afdc8ac35c6c36deb19d7c", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rj/skipped"}}}
select anti_pattern:probe-ap null -> 200 {}

### rj: plus probe-ap selected
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["active", "selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["active", "selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "directive:RJ", "relation": "rejects", "target": "anti_pattern:probe-ap"}]
graph nodes(mine): ['anti_pattern:probe-ap', 'directive:GM', 'directive:RJ']
skipped: {"activationId": "rj", "revision": "sha256:33dd21dcbec1d5da14dc308e39a2f6a019caf8df2607cf27d8b6fa598a87842a", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/rj/skipped"}}}

### gm: empty: GM floor requires GM_DEP
listing: {"CH": ["inactive", "not_selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['directive:GM']
skipped: {"activationId": "gm", "revision": "sha256:d397374cba5534809fc8bd250a9d89adab0db7efcc0b472674d53fe08580309d", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/gm/skipped"}}}
select agent_profile:CH {"cascade": ["all"]} -> 200 {}

### sp: CH specializes_from PA; CH cascade all
listing: {"CH": ["active", "selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["active", "selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["active", "selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: [{"source": "agent_profile:CH", "relation": "requires", "target": "directive:CH_REQ"}]
graph nodes(mine): ['agent_profile:CH', 'directive:CH_REQ', 'directive:GM', 'directive:PA_REQ']
skipped: {"activationId": "sp", "revision": "sha256:049c43676f1767b10f4c1115264ac7ba4bb400e7b9207afaaad6f878c0ebffe8", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/sp/skipped"}}}
effective profile CH: 200 {"activationId": "sp", "revision": "sha256:049c43676f1767b10f4c1115264ac7ba4bb400e7b9207afaaad6f878c0ebffe8", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "kind": "agent_profile", "artifactId": "CH", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "agentProfile": {"profileId": "CH", "name": "CH", "role": "implementer", "altRoles": [], "avatarImage": null, "capabilities": ["general-task-execution"], "model": null, "effort": null, "purpose": "Probe profile CH.", "specialization": {"primaryFocus": "Testing"}, "collaboration": {"handoffTo": [], "handoffFrom": [], "worksWith": [], "outputArtifacts": [], "operatingProcedures": [], "canonicalVerbs": []}, "modeDefaults": [], "specializationContext": null, "appliesToLanguages": [], "directiveReferences": [], "tacticReferences": [], "toolguideReferences": [], "styleguideReferences": [], "selfReviewProtocol": null, "excluding": null, "description": "Probe profile CH.", "routingPriority": 5, "schemaVersion": "1.0"}, "lineage": [], "governance": [{"kind": "directive", "artifactId": "CH_REQ", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "step": "requires", "relation": "requires", "via": "agent_profile:CH", "hops": 1, "edge": {}, "_links": {"effective-artifact": {"href": "/api/v1/activations/sp/artifacts/directive/CH_REQ"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/directive/CH_REQ"}}}], "_links": {"self": {"href": "/api/v1/activations/sp/artifacts/agent_profile/CH"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/agent_profile/CH"}, "up": {"href": "/api/v1/activations/sp"}}}
select agent_profile:CH null -> 200 {}

### sp0: CH no cascade
listing: {"CH": ["active", "selected"], "PA": ["inactive", "not_selected"], "probe-ap": ["inactive", "not_selected"], "CH_REQ": ["inactive", "not_selected"], "GM": ["active", "required"], "GM_DEP": ["inactive", "not_selected"], "OV_S": ["inactive", "not_selected"], "OV_T": ["inactive", "not_selected"], "PA_REQ": ["inactive", "not_selected"], "RC": ["inactive", "not_selected"], "RF_S": ["inactive", "not_selected"], "RF_T": ["inactive", "not_selected"], "RJ": ["inactive", "not_selected"], "RQ_S": ["inactive", "not_selected"], "RQ_T": ["inactive", "not_selected"], "TN_A": ["inactive", "not_selected"], "TN_B": ["inactive", "not_selected"]}
graph edges: []
graph nodes(mine): ['agent_profile:CH', 'directive:GM']
skipped: {"activationId": "sp0", "revision": "sha256:01238137832de813be7a56c48169fff9bddd8086ee4c5f99c78e6ff53e051e0b", "governanceFingerprint": "sha256:d963517402aff0fe0b52faff36adb9c9638e5abf72aa82892a8039d67b06eca8", "report": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "skippedShared": [], "staleIds": [], "denyNotApplied": [], "languageFiltered": [], "overridden": [], "missionTypeNotInForce": [], "overrideNotApplied": [], "enhancedTargetNotInForce": [], "pinNotHeld": [], "requiredNotHeld": [], "requiredNotInForce": []}, "_links": {"self": {"href": "/api/v1/activations/sp0/skipped"}}}
effective profile CH (no cascade): 200 {"lineage": [], "governance": []}
select agent_profile:PA null -> 200 {}
effective profile CH (+PA selected): 200 {"lineage": [{"id": "PA", "pack": "fl3a2", "depth": 1}], "governance": [{"kind": "agent_profile", "artifactId": "PA", "packId": "fl3a2", "level": "org", "state": "active", "required": false, "policy": "open", "reason": "selected", "step": "lineage", "relation": "specializes_from", "via": "agent_profile:CH", "hops": 1, "edge": {}, "_links": {"effective-artifact": {"href": "/api/v1/activations/sp0/artifacts/agent_profile/PA"}, "artifact": {"href": "/api/v1/packs/fl3a2/artifacts/agent_profile/PA"}}}]}
```

## `06-pack-doctor-v1.json`

```json
Picked up JAVA_TOOL_OPTIONS: -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts -Djavax.net.ssl.trustStoreType=JKS -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=33745 -Dhttp.nonProxyHosts=localhost|127.0.0.1|::1|127.*|0.*|::|169.254.*|api.anthropic.com|api-staging.anthropic.com|api-pr-preview.anthropic.com|mcp-proxy.anthropic.com|mcp-proxy-staging.anthropic.com|registry.npmjs.org|jsr.io|npm.jsr.io|pypi.org|files.pythonhosted.org|index.crates.io|proxy.golang.org|host.docker.internal|10.*|172.16.*|172.17.*|172.18.*|172.19.*|172.20.*|172.21.*|172.22.*|172.23.*|172.24.*|172.25.*|172.26.*|172.27.*|172.28.*|172.29.*|172.30.*|172.31.*|192.168.*|100.64.0.0/10|*.svc.cluster.local|*.svc.cluster.local -Djdk.http.auth.tunneling.disabledSchemes= -Djdk.http.auth.proxying.disabledSchemes=
Picked up _JAVA_OPTIONS: -XX:+UnlockDiagnosticVMOptions -XX:DisableIntrinsic=_base64_encodeBlock,_base64_decodeBlock
warning: foundation: file_not_held agent_profiles/README.md: agent_profiles/README.md: not held (Author aid: Markdown that no files rule models (#451). Not pack content: not held, not served, not refused.)
warning: foundation: file_not_held missions/README.md: missions/README.md: not held (Orientation notes on the pack's mission types. Not pack content.)
warning: foundation: file_not_held missions/plan/README.md: missions/plan/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/plan/templates/.gitkeep: missions/plan/templates/.gitkeep: not held (Hidden files under a mission type's templates/ are not pack content and not templates (#194).)
warning: foundation: file_not_held missions/plan/templates/README.md: missions/plan/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/research/README.md: missions/research/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/research/templates/README.md: missions/research/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/research/templates/research/README.md: missions/research/templates/research/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/software-dev/README.md: missions/software-dev/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/software-dev/templates/README.md: missions/software-dev/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held assets/README.md: assets/README.md: not held (Orientation notes beside the assets they describe. Not pack content and not an asset payload (operator ruling R4, #193).)
warning: writing: file_not_held assets/audiences/README.md: assets/audiences/README.md: not held (Orientation notes beside the assets they describe. Not pack content and not an asset payload (operator ruling R4, #193).)
warning: writing: file_not_held missions/documentation/README.md: missions/documentation/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: writing: file_not_held missions/documentation/templates/README.md: missions/documentation/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held missions/documentation/templates/divio/README.md: missions/documentation/templates/divio/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held missions/documentation/templates/generators/README.md: missions/documentation/templates/generators/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held styleguides/writing/README.md: styleguides/writing/README.md: not held (Author aid: Markdown that no files rule models (#451). Not pack content: not held, not served, not refused.)
{
  "tool" : {
    "name" : "pack-doctor",
    "version" : "0.1.0-SNAPSHOT"
  },
  "inputs" : {
    "config_root" : "(scratch evidence, not committed)
    "options" : {
      "full" : true,
      "round_trip" : true
    }
  },
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
  "packs" : [ {
    "name" : "architecture",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "built-in",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "foundation",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "planning-analysis",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "refactoring",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "testing",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "v1",
    "level" : "org",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "writing",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  } ],
  "problems" : [ ],
  "summary" : {
    "packs" : 8,
    "violations" : 0,
    "warnings" : 17,
    "notices" : 0,
    "exit_code" : 0
  }
}
```

## `06-pack-doctor-v3.json`

```json
Picked up JAVA_TOOL_OPTIONS: -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts -Djavax.net.ssl.trustStoreType=JKS -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=33745 -Dhttp.nonProxyHosts=localhost|127.0.0.1|::1|127.*|0.*|::|169.254.*|api.anthropic.com|api-staging.anthropic.com|api-pr-preview.anthropic.com|mcp-proxy.anthropic.com|mcp-proxy-staging.anthropic.com|registry.npmjs.org|jsr.io|npm.jsr.io|pypi.org|files.pythonhosted.org|index.crates.io|proxy.golang.org|host.docker.internal|10.*|172.16.*|172.17.*|172.18.*|172.19.*|172.20.*|172.21.*|172.22.*|172.23.*|172.24.*|172.25.*|172.26.*|172.27.*|172.28.*|172.29.*|172.30.*|172.31.*|192.168.*|100.64.0.0/10|*.svc.cluster.local|*.svc.cluster.local -Djdk.http.auth.tunneling.disabledSchemes= -Djdk.http.auth.proxying.disabledSchemes=
Picked up _JAVA_OPTIONS: -XX:+UnlockDiagnosticVMOptions -XX:DisableIntrinsic=_base64_encodeBlock,_base64_decodeBlock
warning: foundation: file_not_held agent_profiles/README.md: agent_profiles/README.md: not held (Author aid: Markdown that no files rule models (#451). Not pack content: not held, not served, not refused.)
warning: foundation: file_not_held missions/README.md: missions/README.md: not held (Orientation notes on the pack's mission types. Not pack content.)
warning: foundation: file_not_held missions/plan/README.md: missions/plan/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/plan/templates/.gitkeep: missions/plan/templates/.gitkeep: not held (Hidden files under a mission type's templates/ are not pack content and not templates (#194).)
warning: foundation: file_not_held missions/plan/templates/README.md: missions/plan/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/research/README.md: missions/research/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/research/templates/README.md: missions/research/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/research/templates/research/README.md: missions/research/templates/research/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: foundation: file_not_held missions/software-dev/README.md: missions/software-dev/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: foundation: file_not_held missions/software-dev/templates/README.md: missions/software-dev/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held assets/README.md: assets/README.md: not held (Orientation notes beside the assets they describe. Not pack content and not an asset payload (operator ruling R4, #193).)
warning: writing: file_not_held assets/audiences/README.md: assets/audiences/README.md: not held (Orientation notes beside the assets they describe. Not pack content and not an asset payload (operator ruling R4, #193).)
warning: writing: file_not_held missions/documentation/README.md: missions/documentation/README.md: not held (Orientation notes beside the mission type they describe. Not pack content.)
warning: writing: file_not_held missions/documentation/templates/README.md: missions/documentation/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held missions/documentation/templates/divio/README.md: missions/documentation/templates/divio/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held missions/documentation/templates/generators/README.md: missions/documentation/templates/generators/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
warning: writing: file_not_held styleguides/writing/README.md: styleguides/writing/README.md: not held (Author aid: Markdown that no files rule models (#451). Not pack content: not held, not served, not refused.)
{
  "tool" : {
    "name" : "pack-doctor",
    "version" : "0.1.0-SNAPSHOT"
  },
  "inputs" : {
    "config_root" : "(scratch evidence, not committed)
    "options" : {
      "full" : true,
      "round_trip" : true
    }
  },
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
  "packs" : [ {
    "name" : "architecture",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "built-in",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "foundation",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "planning-analysis",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "refactoring",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "testing",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "v3",
    "level" : "org",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "writing",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  } ],
  "problems" : [ ],
  "summary" : {
    "packs" : 8,
    "violations" : 0,
    "warnings" : 17,
    "notices" : 0,
    "exit_code" : 0
  }
}
```

## `06-pack-doctor.out`

```text
=== (scratch evidence, not committed)
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
    "name" : "fl3a2",
    "path" : "(scratch evidence, not committed)
  "summary" : {
    "exit_code" : 0
exit=0
=== (scratch evidence, not committed)
    "config_root" : "(scratch evidence, not committed)
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "name" : "v1",
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
  "summary" : {
    "exit_code" : 0
exit=0
=== (scratch evidence, not committed)
    "config_root" : "(scratch evidence, not committed)
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "name" : "v2",
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "title" : "Specialization cycle",
    "detail" : "specializes_from edges among agent profiles form a cycle: X -> Y -> X; a profile's lineage ends at a root",
    "code" : "specialization_cycle",
      "descriptorPackId" : "01M7QFX0000000000000000V2A",
exit=1
=== (scratch evidence, not committed)
    "config_root" : "(scratch evidence, not committed)
  "checks" : [ "PACK", "CLOSURE", "REFERENCES", "RELATIONS", "ROUND_TRIP" ],
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
    "name" : "v3",
    "path" : "(scratch evidence, not committed)
    "path" : "(scratch evidence, not committed)
  "summary" : {
    "exit_code" : 0
exit=0
```

## `07-variants.out`

```text
/packs/v3/artifacts/directive/C1/references 500 []
/packs/v1/artifacts/directive/C1/references 500 []
/packs/v1/artifacts/directive/C2/references 500 []
v3 cascade 200
v3 graph [{'source': 'directive:C1', 'relation': 'refines', 'target': 'directive:C2'}, {'source': 'directive:C1', 'relation': 'requires', 'target': 'directive:C2'}]
v1 cascade 200 {"revision": "sha256:e621db0fa94cc953aaf70d0e00c60b6ebf79a9c5e4baf637b7fe38ea0b6b812e", "applied": [{"kind": "directive", "artifactId": "C1"}, {"kind": "directive", "artifactId": "C2"}], "cleared": [], "skipped": {"skippedByScope": [], "skippedDeactivated": [], "unreachedBehindDeactivated": [], "ski
v1 states [('X', 'inactive', 'not_selected'), ('Y', 'inactive', 'not_selected'), ('C1', 'active', 'selected'), ('C2', 'active', 'selected')]
v1 graph [{'source': 'directive:C1', 'relation': 'requires', 'target': 'directive:C2'}, {'source': 'directive:C2', 'relation': 'requires', 'target': 'directive:C1'}]
```

## `bin/api.py`

```python
import json, sys, urllib.request, urllib.error, time
A="(scratch evidence, not committed)
import os
PORT=int(os.environ.get("A2PORT","18947"))
TOK=open(A+"/token").read().strip()
def req(m,p,body=None,h=None,raw=None,ct="application/json"):
    hd={"Authorization":"Bearer "+TOK}; hd.update(h or {})
    data=None
    if body is not None: data=json.dumps(body).encode(); hd["Content-Type"]=ct
    if raw is not None: data=raw; hd["Content-Type"]=ct
    url=(f"http://127.0.0.1:{PORT}/api/v1"+p) if not p.startswith("/api") and not p.startswith("http") else (p if p.startswith("http") else f"http://127.0.0.1:{PORT}"+p)
    r=urllib.request.Request(url,data=data,method=m,headers=hd)
    try:
        with urllib.request.urlopen(r) as x: t=x.read(); return x.status, dict(x.headers), (json.loads(t) if t else None)
    except urllib.error.HTTPError as e:
        t=e.read()
        try: j=json.loads(t)
        except Exception: j=t.decode(errors="replace")
        return e.code, dict(e.headers), j
def rev(aid):
    st,h,j=req("GET",f"/activations/{aid}"); return j["revision"]
def create(aid,doc):
    st,h,j=req("GET",f"/activations/{aid}")
    if st==200: req("DELETE",f"/activations/{aid}",h={"If-Match":'"'+j["revision"]+'"'})
    return req("PUT",f"/activations/{aid}",doc,h={"If-None-Match":"*"})
def write(m,aid,sub,body=None):
    return req(m,f"/activations/{aid}{sub}",body,h={"If-Match":'"'+rev(aid)+'"'})
def arts(aid):
    items=[]; p=f"/activations/{aid}/artifacts"
    while p:
        st,h,j=req("GET",p)
        if st!=200: return st,j
        items+=j["items"]; n=j["_links"].get("next"); p=n["href"] if n else None
    return items
```

## `bin/probe.py`

```python
import sys,json; sys.path.insert(0,sys.argv[0].rsplit('/',1)[0])
from api import *
MINE={"RQ_S","RQ_T","RF_S","RF_T","OV_S","OV_T","TN_A","TN_B","RC","RJ","GM","GM_DEP","PA_REQ","CH_REQ","PA","CH","probe-ap"}
DOC={"schemaVersion":2,"packs":[{"packId":"fl3a2"}]}
def show(aid,label):
    print(f"\n### {aid}: {label}")
    items=arts(aid)
    st={i["artifactId"]:(i["state"],i["reason"])+(("SUGG",i["suggestion"]) if i.get("suggestion") else ()) for i in items if i["artifactId"] in MINE}
    print("listing:",json.dumps(st))
    for i in items:
        if i["artifactId"] in MINE and (i.get("satisfiedBy") or i.get("overriddenBy")): print("  extra",i["artifactId"],{k:i[k] for k in i if k in("satisfiedBy","overriddenBy")})
    s,h,g=req("GET",f"/activations/{aid}/graph")
    mine=lambda u: u.split(":",1)[1] in MINE
    print("graph edges:",json.dumps([e for e in g["edges"] if mine(e["source"]) or mine(e["target"])]))
    print("graph nodes(mine):",sorted(n["urn"] for n in g["nodes"] if mine(n["urn"])))
    lo=[x for x in g.get("layerOverrides",[]) if mine(x.get("urn",x.get("artifact","x:x")))]
    if lo: print("layerOverrides:",lo)
    s,h,k=req("GET",f"/activations/{aid}/skipped"); print("skipped:",json.dumps(k)[:700])
def sel(aid,kind,i,body=None):
    s,h,j=write("PUT",aid,f"/selections/{kind}/{i}",body if body is not None else {})
    print(f"select {kind}:{i} {json.dumps(body)} -> {s}", json.dumps({x:j[x] for x in j if x in("skippedByScope","skippedDeactivated","unreachedBehindDeactivated","skippedByDepth","skippedShared","code","detail")}) if isinstance(j,dict) else j)
C={"cascade":["all"]}
create("rq",DOC); sel("rq","directive","RQ_S"); sel("rq","mission_type","software-dev"); show("rq","RQ_S requires RQ_T; RQ_S selected, no cascade")
s,h,c=req("GET","/activations/rq/mission-types/software-dev/actions/implement/context")
print("context entries (mine):",json.dumps([e for e in c.get("artifacts",[]) if e.get("artifactId") in MINE or str(e.get("urn","")).split(":")[-1] in MINE])[:1500])
print("context keys:",list(c.keys()))
s,h,r=req("GET","/activations/rq/artifacts/directive/RQ_S/references"); print("references RQ_S:",s,json.dumps(r)[:800])
s,h,r=req("GET","/activations/rq/artifacts/directive/RQ_S"); print("effective read RQ_S keys:",s,list(r.keys()) if isinstance(r,dict) else r)
create("rqc",DOC); sel("rqc","directive","RQ_S",C); show("rqc","RQ_S selected with cascade all")
create("rf",DOC); sel("rf","directive","RF_S"); show("rf","RF_S refines RF_T; RF_S only, no cascade")
sel("rf","directive","RF_S",C); show("rf","RF_S cascade all")
s,h,r=req("GET","/activations/rf/artifacts/directive/RF_T"); print("effective read RF_T:",s,json.dumps(r)[:600])
create("ov1",DOC); sel("ov1","directive","OV_S",C); show("ov1","OV_S overrides OV_T; OV_S selected cascade all")
create("ov2",DOC); sel("ov2","directive","OV_S"); sel("ov2","directive","OV_T"); show("ov2","OV_S and OV_T both selected")
s,h,r=req("GET","/activations/ov2/artifacts/directive/OV_T"); print("effective read OV_T:",s,json.dumps(r)[:600])
create("ov3",DOC); sel("ov3","directive","OV_T"); show("ov3","OV_T only")
create("tn",DOC); sel("tn","directive","TN_A"); sel("tn","directive","TN_B"); show("tn","TN_A tension TN_B, both selected")
s,h,r=req("GET","/activations/tn/tensions"); print("tensions:",json.dumps(r)[:600])
sel("tn","directive","RC"); show("tn","plus RC reconciles both")
create("tn1",DOC); sel("tn1","directive","TN_A",C); show("tn1","TN_A only, cascade all")
create("rj",DOC); sel("rj","directive","RJ",C); show("rj","RJ rejects probe-ap, cascade all")
sel("rj","anti_pattern","probe-ap"); show("rj","plus probe-ap selected")
create("gm",DOC); show("gm","empty: GM floor requires GM_DEP")
create("sp",DOC); sel("sp","agent_profile","CH",C); show("sp","CH specializes_from PA; CH cascade all")
s,h,r=req("GET","/activations/sp/artifacts/agent_profile/CH"); print("effective profile CH:",s,json.dumps(r)[:2500])
create("sp0",DOC); sel("sp0","agent_profile","CH"); show("sp0","CH no cascade")
s,h,r=req("GET","/activations/sp0/artifacts/agent_profile/CH"); print("effective profile CH (no cascade):",s,json.dumps({k:r[k] for k in r if k in("governance","lineage","suggestions")} if isinstance(r,dict) else r)[:2000])
sel("sp0","agent_profile","PA"); 
s,h,r=req("GET","/activations/sp0/artifacts/agent_profile/CH"); print("effective profile CH (+PA selected):",s,json.dumps({k:r[k] for k in r if k in("governance","lineage","suggestions")} if isinstance(r,dict) else r)[:2000])
```

## `bin/reg.py`

```python
import sys,json,time; sys.path.insert(0,sys.argv[0].rsplit('/',1)[0])
from api import *
st,h,j=req('PUT','/packs/'+sys.argv[2],raw=open(sys.argv[1],'rb').read(),ct='application/gzip'); loc=h.get('Location')
for i in range(40):
    st,h2,r=req('GET',loc)
    if r and r.get('state') not in ('pending','running','queued'): print(json.dumps(r,indent=1)[:4000]); break
    time.sleep(0.5)
```

## `packsrc/fl3a2.tgz`

Binary archive, not reproduced. sha256 `cdcfea761440dd406d86e01b091aed8c0f9e93b647851ab4fe089ac759a1953c`; its source files are listed above or below.

## `packsrc/v1.tgz`

Binary archive, not reproduced. sha256 `deb129ebdc9ba6ab60c17ce6708826d4009bba6dd8471bafd855d5416cbc2e54`; its source files are listed above or below.

## `packsrc/v3.tgz`

Binary archive, not reproduced. sha256 `8f51a3aa156ca0ad1b3c44ceeaf443e8ca9a64ecb81ed9940cc7ff62fe4e392d`; its source files are listed above or below.

## `packsrc/fl3a2/pack.yaml`

```yaml
schema_version: "1.0"
pack_id: 01M7QFX0000000000000000A2A
pack_version: 1.0.0
parent_pack: null
name: fl3a2
pack_level: org
pack_drg: drg/fragment.yaml
depends_on:
  - pack_id: 01ARWG13C000000000000000FG
    range: "==5.8.0"
```

## `packsrc/v1/pack.yaml`

```yaml
schema_version: "1.0"
pack_id: 01M7QFX0000000000000000V1A
pack_version: 1.0.0
parent_pack: null
name: v1
pack_level: org
pack_drg: drg/fragment.yaml
depends_on:
  - pack_id: 01ARWG13C000000000000000FG
    range: "==5.8.0"
```

## `packsrc/v3/pack.yaml`

```yaml
schema_version: "1.0"
pack_id: 01M7QFX0000000000000000V3A
pack_version: 1.0.0
parent_pack: null
name: v3
pack_level: org
pack_drg: drg/fragment.yaml
depends_on:
  - pack_id: 01ARWG13C000000000000000FG
    range: "==5.8.0"
```

## `packsrc/fl3a2/agent_profiles/CH.agent.yaml`

```yaml
profile-id: CH
name: CH
description: Probe profile CH.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile CH.
specialization:
  primary-focus: Testing
```

## `packsrc/fl3a2/agent_profiles/PA.agent.yaml`

```yaml
profile-id: PA
name: PA
description: Probe profile PA.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile PA.
specialization:
  primary-focus: Testing
```

## `packsrc/fl3a2/anti_patterns/probe-ap.anti-pattern.yaml`

```yaml
schema_version: '1.0'
id: probe-ap
title: Probe anti-pattern
description: Probe anti-pattern for rejects.
severity: severe
bad_example: |-
  do the bad thing
```

## `packsrc/fl3a2/directives/CH_REQ.directive.yaml`

```yaml
schema_version: "1.0"
id: CH_REQ
title: fl3a2 directive CH_REQ
intent: Probe directive CH_REQ.
enforcement: required
```

## `packsrc/fl3a2/directives/GM.directive.yaml`

```yaml
schema_version: "1.0"
id: GM
title: fl3a2 directive GM
intent: Probe directive GM.
enforcement: required
```

## `packsrc/fl3a2/directives/GM_DEP.directive.yaml`

```yaml
schema_version: "1.0"
id: GM_DEP
title: fl3a2 directive GM_DEP
intent: Probe directive GM_DEP.
enforcement: required
```

## `packsrc/fl3a2/directives/OV_S.directive.yaml`

```yaml
schema_version: "1.0"
id: OV_S
title: fl3a2 directive OV_S
intent: Probe directive OV_S.
enforcement: required
```

## `packsrc/fl3a2/directives/OV_T.directive.yaml`

```yaml
schema_version: "1.0"
id: OV_T
title: fl3a2 directive OV_T
intent: Probe directive OV_T.
enforcement: required
```

## `packsrc/fl3a2/directives/PA_REQ.directive.yaml`

```yaml
schema_version: "1.0"
id: PA_REQ
title: fl3a2 directive PA_REQ
intent: Probe directive PA_REQ.
enforcement: required
```

## `packsrc/fl3a2/directives/RC.directive.yaml`

```yaml
schema_version: "1.0"
id: RC
title: fl3a2 directive RC
intent: Probe directive RC.
enforcement: required
```

## `packsrc/fl3a2/directives/RF_S.directive.yaml`

```yaml
schema_version: "1.0"
id: RF_S
title: fl3a2 directive RF_S
intent: Probe directive RF_S.
enforcement: required
```

## `packsrc/fl3a2/directives/RF_T.directive.yaml`

```yaml
schema_version: "1.0"
id: RF_T
title: fl3a2 directive RF_T
intent: Probe directive RF_T.
enforcement: required
```

## `packsrc/fl3a2/directives/RJ.directive.yaml`

```yaml
schema_version: "1.0"
id: RJ
title: fl3a2 directive RJ
intent: Probe directive RJ.
enforcement: required
```

## `packsrc/fl3a2/directives/RQ_S.directive.yaml`

```yaml
schema_version: "1.0"
id: RQ_S
title: fl3a2 directive RQ_S
intent: Probe directive RQ_S.
enforcement: required
```

## `packsrc/fl3a2/directives/RQ_T.directive.yaml`

```yaml
schema_version: "1.0"
id: RQ_T
title: fl3a2 directive RQ_T
intent: Probe directive RQ_T.
enforcement: required
```

## `packsrc/fl3a2/directives/TN_A.directive.yaml`

```yaml
schema_version: "1.0"
id: TN_A
title: fl3a2 directive TN_A
intent: Probe directive TN_A.
enforcement: required
```

## `packsrc/fl3a2/directives/TN_B.directive.yaml`

```yaml
schema_version: "1.0"
id: TN_B
title: fl3a2 directive TN_B
intent: Probe directive TN_B.
enforcement: required
```

## `packsrc/fl3a2/drg/fragment.yaml`

```yaml
nodes:
- {id: RQ_S, kind: directives, title: fl3a2 directive RQ_S, body_path: directives/RQ_S.directive.yaml}
- {id: RQ_T, kind: directives, title: fl3a2 directive RQ_T, body_path: directives/RQ_T.directive.yaml}
- {id: RF_S, kind: directives, title: fl3a2 directive RF_S, body_path: directives/RF_S.directive.yaml}
- {id: RF_T, kind: directives, title: fl3a2 directive RF_T, body_path: directives/RF_T.directive.yaml}
- {id: OV_S, kind: directives, title: fl3a2 directive OV_S, body_path: directives/OV_S.directive.yaml}
- {id: OV_T, kind: directives, title: fl3a2 directive OV_T, body_path: directives/OV_T.directive.yaml}
- {id: TN_A, kind: directives, title: fl3a2 directive TN_A, body_path: directives/TN_A.directive.yaml}
- {id: TN_B, kind: directives, title: fl3a2 directive TN_B, body_path: directives/TN_B.directive.yaml}
- {id: RC, kind: directives, title: fl3a2 directive RC, body_path: directives/RC.directive.yaml}
- {id: RJ, kind: directives, title: fl3a2 directive RJ, body_path: directives/RJ.directive.yaml}
- {id: GM, kind: directives, title: fl3a2 directive GM, body_path: directives/GM.directive.yaml}
- {id: GM_DEP, kind: directives, title: fl3a2 directive GM_DEP, body_path: directives/GM_DEP.directive.yaml}
- {id: PA_REQ, kind: directives, title: fl3a2 directive PA_REQ, body_path: directives/PA_REQ.directive.yaml}
- {id: CH_REQ, kind: directives, title: fl3a2 directive CH_REQ, body_path: directives/CH_REQ.directive.yaml}
- {id: PA, kind: agent_profiles, title: PA, body_path: agent_profiles/PA.agent.yaml}
- {id: CH, kind: agent_profiles, title: CH, body_path: agent_profiles/CH.agent.yaml}
- {id: probe-ap, kind: anti_patterns, title: Probe anti-pattern, body_path: anti_patterns/probe-ap.anti-pattern.yaml}
edges:
- {source: "directive:RQ_S", target: "directive:RQ_T", relation: requires, when: "rq-when", reason: "rq-reason"}
- {source: "directive:RF_S", target: "directive:RF_T", relation: refines, reason: "rf-reason"}
- {source: "directive:OV_S", target: "directive:OV_T", relation: overrides, reason: "ov-reason"}
- {source: "directive:TN_A", target: "directive:TN_B", relation: tension, when: "tn-when", reason: "tn-reason"}
- {source: "directive:RC", target: "directive:TN_A", relation: reconciles_tension}
- {source: "directive:RC", target: "directive:TN_B", relation: reconciles_tension}
- {source: "directive:RJ", target: "anti_pattern:probe-ap", relation: rejects, reason: "rj-reason"}
- {source: "directive:GM", target: "directive:GM_DEP", relation: requires}
- {source: "agent_profile:CH", target: "agent_profile:PA", relation: specializes_from}
- {source: "agent_profile:PA", target: "directive:PA_REQ", relation: requires}
- {source: "agent_profile:CH", target: "directive:CH_REQ", relation: requires}
```

## `packsrc/fl3a2/presets/a2-gov.yaml`

```yaml
schema_version: "1.0"
id: a2-gov
description: Governing preset never applied.
activated_directives:
  - id: GM
    must_have: true
```

## `packsrc/v1/agent_profiles/X.agent.yaml`

```yaml
profile-id: X
name: X
description: Probe profile X.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile X.
specialization:
  primary-focus: Testing
```

## `packsrc/v1/agent_profiles/Y.agent.yaml`

```yaml
profile-id: Y
name: Y
description: Probe profile Y.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile Y.
specialization:
  primary-focus: Testing
```

## `packsrc/v1/directives/C1.directive.yaml`

```yaml
schema_version: "1.0"
id: C1
title: C1
intent: x.
enforcement: required
```

## `packsrc/v1/directives/C2.directive.yaml`

```yaml
schema_version: "1.0"
id: C2
title: C2
intent: x.
enforcement: required
```

## `packsrc/v1/drg/fragment.yaml`

```yaml
nodes:
- {id: C1, kind: directives, title: C1, body_path: directives/C1.directive.yaml}
- {id: C2, kind: directives, title: C2, body_path: directives/C2.directive.yaml}
edges:
- {source: "directive:C1", target: "directive:C2", relation: requires}
- {source: "directive:C2", target: "directive:C1", relation: requires}
- {source: "directive:C1", target: "directive:MISSING", relation: suggests}
```

## `packsrc/v3/agent_profiles/X.agent.yaml`

```yaml
profile-id: X
name: X
description: Probe profile X.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile X.
specialization:
  primary-focus: Testing
```

## `packsrc/v3/agent_profiles/Y.agent.yaml`

```yaml
profile-id: Y
name: Y
description: Probe profile Y.
schema-version: '1.0'
role: implementer
capabilities:
- general-task-execution
routing-priority: 5
purpose: Probe profile Y.
specialization:
  primary-focus: Testing
```

## `packsrc/v3/directives/C1.directive.yaml`

```yaml
schema_version: "1.0"
id: C1
title: C1
intent: x.
enforcement: required
```

## `packsrc/v3/directives/C2.directive.yaml`

```yaml
schema_version: "1.0"
id: C2
title: C2
intent: x.
enforcement: required
```

## `packsrc/v3/drg/fragment.yaml`

```yaml
nodes:
- {id: C1, kind: directives, title: C1, body_path: directives/C1.directive.yaml}
- {id: C2, kind: directives, title: C2, body_path: directives/C2.directive.yaml}
edges:
- {source: "directive:C1", target: "directive:C2", relation: refines}
- {source: "directive:C1", target: "directive:C2", relation: requires}
```
