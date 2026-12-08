---
title: "First Light A3 evidence: tension and value probes"
description: The commands and raw responses behind the A3 creeds-and-values assessment, including the refused impacts field.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values
audience:
  - profile: charter-service-contributor
    guidance_text: Read this to repeat a probe or to check a finding against its raw output.
---

# First Light A3 evidence: tension and value probes

**Status: investigation evidence, not a decision.** Raw records behind
[a3 creeds and values](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a3-creeds-and-values/), produced against the pinned baseline in
the [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Bearer tokens appear only as `$TOKEN`; local scratch
paths are replaced. Files are reproduced as they were written, each under its own heading.

<!-- markdownlint-disable MD010 -- raw tool output below contains tab characters and is kept verbatim -->

## `COMMANDS.txt`

```text
A3 executed evidence — commands (2026-12-07). All runs in scratch; nothing written to any other checkout.

Service: charter main 80f820fa build (deployable-0.1.0-SNAPSHOT.jar,
sha256 42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57), per (scratch, not retained)
Own instances, scratch config roots under (scratch, not retained) and (scratch, not retained); ports 18631 and 18632
(18093 was already in use by another process; not touched). Both instances stopped after use.

RUN 1 — charter example packs (service/packs/src/testFixtures/resources/example-packs/{built-in,tensions}@80f820fa)
  PUT  /api/v1/activations/a3   body: run1-activation-a3.json            -> 201 (run1-put.json)
  GET  /api/v1/activations/a3/tensions                                    -> 200 (run1-tensions.json)
       3 tensions; REC reconciled by tactic:reconcile-rec, with when+reason;
       REQ (tension beside requires) and UNREC (half reconciler) unreconciled -> 2 findings,
       resolutions [reconcile, deactivate_one_side], links exclude-source/exclude-target
  GET  /api/v1/activations/a3/mission-types/software-dev/actions/implement/context -> 200 (run1-context.json)
       context.tensions = same 3
  GET  /api/v1/activations/a3/artifacts/directive/TENSION_REC_A           -> 200 (run1-artifact-rec-a.json)
       keys: activationId, artifactId, governanceFingerprint, kind, level, packId, policy, reason,
       required, revision, state, _links  (no value / impacts / creed member)

NEGATIVE — impacts list on an artifact (scratch copy (scratch, not retained) of run1 packs)
  appended to tensions/directives/tension-rec-a.directive.yaml:
    impacts: [{value: agile, strength: "0.5", rationale: ...}]
  java -jar pack-doctor-0.1.0-SNAPSHOT.jar validate --config-root (scratch, not retained)  -> exit 1
  (neg-impacts-pack-doctor.txt): artifact_schema_error "unknown key 'impacts'"
  (+ a knock-on tension_orientation fault because the directive became unreadable)

RUN 2 — open-packs 88c38e6b {built-in,foundation,writing,testing,refactoring,architecture,planning-analysis}
  (built-in + foundation alone -> 500 pack_dependency_unknown; built-in depends on the named packs)
  PUT /api/v1/activations/op  body run2-activation-op.json (packs [] -> 422 activation_invalid /packs size>=1;
      retried with packs [{packId: foundation}]) -> 201
  GET /api/v1/activations/op/tensions -> run2-tensions.json : all 6 open-packs tensions in force, 6 findings
  PUT /api/v1/activations/op2 body run2-activation-op2.json (adds RECONCILE_CHANGE_SCOPE_TENSIONS,
      change-scope-tension-resolution) -> 201
  GET /api/v1/activations/op2/tensions -> run2-tensions-op2.json : 4 reconciled, 2 findings remain
      (failing-test-triage<->read-intent-before-high-risk-operation; keep-change-local<->tech-debt-point-cut-triage)
  GET /api/v1/activations/op2/graph -> run2-graph-op2.json : 20 edges {requires 8, tension 6,
      reconciles_tension 6}; non-tension edges carrying reason: 0; node keys: urn, kind, _links
  DIRECTIVE_032 is in force in op/op2 and appears in no tension.

Static counts, open-packs 88c38e6b packs/:
  artifact yaml files (*.*.yaml excl. graph/pack/source): 729
  files with a key impacts|values|creed|ethos|value_impact|value_bias|value_set: 0
  relation: tension 6 (all in foundation); reconciles_tension 6; in_tension_with only as a glossary term name
```

## `neg-impacts-pack-doctor.txt`

```text
Picked up JAVA_TOOL_OPTIONS: -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts -Djavax.net.ssl.trustStoreType=JKS -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=33745 -Dhttp.nonProxyHosts=localhost|127.0.0.1|::1|127.*|0.*|::|169.254.*|api.anthropic.com|api-staging.anthropic.com|api-pr-preview.anthropic.com|mcp-proxy.anthropic.com|mcp-proxy-staging.anthropic.com|registry.npmjs.org|jsr.io|npm.jsr.io|pypi.org|files.pythonhosted.org|index.crates.io|proxy.golang.org|host.docker.internal|10.*|172.16.*|172.17.*|172.18.*|172.19.*|172.20.*|172.21.*|172.22.*|172.23.*|172.24.*|172.25.*|172.26.*|172.27.*|172.28.*|172.29.*|172.30.*|172.31.*|192.168.*|100.64.0.0/10|*.svc.cluster.local|*.svc.cluster.local -Djdk.http.auth.tunneling.disabledSchemes= -Djdk.http.auth.proxying.disabledSchemes=
Picked up _JAVA_OPTIONS: -XX:+UnlockDiagnosticVMOptions -XX:DisableIntrinsic=_base64_encodeBlock,_base64_decodeBlock
warning: built-in: file_not_held missions/software-dev/templates/README.md: missions/software-dev/templates/README.md: not held (Orientation notes beside the mission templates they describe. Not pack content and not templates.)
{
  "tool" : {
    "name" : "pack-doctor",
    "version" : "0.1.0-SNAPSHOT"
  },
  "inputs" : {
    "config_root" : "(scratch evidence, not committed)
    "options" : {
      "full" : false,
      "round_trip" : false
    }
  },
  "checks" : [ "PACK" ],
  "packs" : [ {
    "name" : "built-in",
    "level" : "built-in",
    "path" : "(scratch evidence, not committed)
  }, {
    "name" : "tensions",
    "level" : "org",
    "path" : "(scratch evidence, not committed)
  } ],
  "skipped" : [ {
    "check" : "CLOSURE",
    "reason" : "CLOSURE needs the composition facts and the level of every pack; it has none for tensions (its composition facts cannot be read: pack_unreadable: the file directives/tension-rec-a.directive.yaml of tensions cannot be read: unknown key 'impacts')"
  } ],
  "problems" : [ {
    "title" : "Validation failed",
    "status" : 422,
    "detail" : "The pack cannot be registered: 2 fault(s), the first at drg/fragment.yaml#/edges/0.",
    "instance" : "file://(scratch evidence, not committed)
    "code" : "validation_failed",
    "violations" : [ {
      "pointer" : "drg/fragment.yaml#/edges/0",
      "code" : "tension_orientation",
      "detail" : "drg/fragment.yaml: the tension between directive:TENSION_REC_A and directive:TENSION_REC_B is written with directive:TENSION_REC_A as its source; its source is directive:TENSION_REC_B, the side the pack holds"
    }, {
      "pointer" : "directives/tension-rec-a.directive.yaml",
      "code" : "artifact_schema_error",
      "detail" : "directives/tension-rec-a.directive.yaml: unknown key 'impacts'"
    } ]
  } ],
  "summary" : {
    "packs" : 2,
    "violations" : 2,
    "warnings" : 1,
    "notices" : 0,
    "exit_code" : 1
  }
}
```

## `run1-activation-a3.json`

```json
{"schemaVersion": 2, "packs": [{"packId": "tensions"}], "selected": {"directive": ["TENSION_REC_A","TENSION_REC_B","TENSION_UNREC_A","TENSION_UNREC_B","TENSION_REQ_A","TENSION_REQ_B"], "tactic": ["reconcile-rec","reconcile-half"], "mission_type": ["software-dev"]}}
```

## `run1-artifact-rec-a.json`

```json
{"activationId":"a3","revision":"sha256:91c47c262bad36b7415ee9c464d5cabed8cbdd71463d982b588059e46ff8162e","governanceFingerprint":"sha256:dec4d6021314a93098a48705343c1a298b915e404520ced732562cc5187af1ff","kind":"directive","artifactId":"TENSION_REC_A","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","_links":{"self":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REC_A"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_REC_A"},"up":{"href":"/api/v1/activations/a3"}}}
```

## `run1-context.json`

```json
{"activationId":"a3","revision":"sha256:91c47c262bad36b7415ee9c464d5cabed8cbdd71463d982b588059e46ff8162e","governanceFingerprint":"sha256:dec4d6021314a93098a48705343c1a298b915e404520ced732562cc5187af1ff","missionType":"software-dev","action":"implement","artifacts":[{"kind":"directive","artifactId":"DIRECTIVE_001","packId":"built-in","level":"built-in","state":"active","required":true,"policy":"locked","reason":"locked","appliesThrough":"action","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/DIRECTIVE_001"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/directive/DIRECTIVE_001"}}},{"kind":"directive","artifactId":"TENSION_REC_A","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REC_A"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_REC_A"}}},{"kind":"directive","artifactId":"TENSION_REC_B","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REC_B"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_REC_B"}}},{"kind":"directive","artifactId":"TENSION_REQ_A","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REQ_A"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_REQ_A"}}},{"kind":"directive","artifactId":"TENSION_REQ_B","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REQ_B"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_REQ_B"}}},{"kind":"directive","artifactId":"TENSION_UNREC_A","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_UNREC_A"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_UNREC_A"}}},{"kind":"directive","artifactId":"TENSION_UNREC_B","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_UNREC_B"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/directive/TENSION_UNREC_B"}}},{"kind":"paradigm","artifactId":"atomic-design","packId":"built-in","level":"built-in","state":"active","required":true,"policy":"open","reason":"required","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/paradigm/atomic-design"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/paradigm/atomic-design"}}},{"kind":"styleguide","artifactId":"boring-code-review","packId":"built-in","level":"built-in","state":"active","required":true,"policy":"extendable","reason":"required","appliesThrough":"action","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/styleguide/boring-code-review"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/styleguide/boring-code-review"}}},{"kind":"tactic","artifactId":"adversarial-qa-handoff","packId":"built-in","level":"built-in","state":"active","required":true,"policy":"open","reason":"required","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/tactic/adversarial-qa-handoff"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/tactic/adversarial-qa-handoff"}}},{"kind":"tactic","artifactId":"reconcile-half","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/tactic/reconcile-half"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/tactic/reconcile-half"}}},{"kind":"tactic","artifactId":"reconcile-rec","packId":"tensions","level":"org","state":"active","required":false,"policy":"open","reason":"selected","appliesThrough":"project","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/tactic/reconcile-rec"},"artifact":{"href":"/api/v1/packs/tensions/artifacts/tactic/reconcile-rec"}}},{"kind":"toolguide","artifactId":"efficient-local-tooling","packId":"built-in","level":"built-in","state":"active","required":true,"policy":"open","reason":"required","appliesThrough":"action","_links":{"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/toolguide/efficient-local-tooling"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/toolguide/efficient-local-tooling"}}}],"enhancements":[],"tensions":[{"source":"directive:TENSION_REC_A","target":"directive:TENSION_REC_B","reconciledBy":["tactic:reconcile-rec"],"reason":"Small increments ship sooner; a settled design avoids rework.","when":"when a change is large enough to need a design"},{"source":"directive:TENSION_REQ_A","target":"directive:TENSION_REQ_B","reconciledBy":[]},{"source":"directive:TENSION_UNREC_A","target":"directive:TENSION_UNREC_B","reconciledBy":[]}],"skipped":{"skippedByScope":[],"skippedDeactivated":[],"unreachedBehindDeactivated":[],"skippedShared":[],"staleIds":[],"denyNotApplied":[],"languageFiltered":[],"overridden":[],"missionTypeNotInForce":[],"overrideNotApplied":[],"enhancedTargetNotInForce":[],"pinNotHeld":[],"requiredNotHeld":[],"requiredNotInForce":[]},"_links":{"self":{"href":"/api/v1/activations/a3/mission-types/software-dev/actions/implement/context"},"effective-artifact":{"href":"/api/v1/activations/a3/artifacts/mission_type/software-dev/steps/implement"},"artifact":{"href":"/api/v1/packs/built-in/artifacts/mission_type/software-dev/steps/implement"},"prompt":{"href":"/api/v1/activations/a3/mission-types/software-dev/actions/implement/prompt"},"profile-selection":{"href":"/api/v1/activations/a3/mission-types/software-dev/actions/implement/profile-selection"}}}
```

## `run1-put.json`

```json
{"activationId":"a3","revision":"sha256:91c47c262bad36b7415ee9c464d5cabed8cbdd71463d982b588059e46ff8162e","config":{"schemaVersion":2,"packs":[{"packId":"tensions"}],"selected":{"directive":["TENSION_REC_A","TENSION_REC_B","TENSION_REQ_A","TENSION_REQ_B","TENSION_UNREC_A","TENSION_UNREC_B"],"mission_type":["software-dev"],"tactic":["reconcile-half","reconcile-rec"]}},"_links":{"self":{"href":"/api/v1/activations/a3"},"artifacts":{"href":"/api/v1/activations/a3/artifacts{?kind,state}","templated":true},"offering":{"href":"/api/v1/offering"},"edit":{"href":"/api/v1/activations/a3","method":"PUT"},"delete":{"href":"/api/v1/activations/a3","method":"DELETE"},"select":{"href":"/api/v1/activations/a3/selections/{kind}/{artifactId}","method":"PUT","templated":true},"exclude":{"href":"/api/v1/activations/a3/exclusions/{kind}/{artifactId}","method":"PUT","templated":true},"apply-preset":{"href":"/api/v1/activations/a3/presets/{presetId}","method":"PUT","templated":true},"packs":{"href":"/api/v1/activations/a3/packs"},"graph":{"href":"/api/v1/activations/a3/graph"},"skipped":{"href":"/api/v1/activations/a3/skipped"},"tensions":{"href":"/api/v1/activations/a3/tensions"},"effective-context":{"href":"/api/v1/activations/a3/mission-types/{missionType}/actions/{action}/context{?depth}","templated":true},"assets":{"href":"/api/v1/activations/a3/artifacts/asset"},"asset":{"href":"/api/v1/activations/a3/artifacts/asset/{artifactId}","templated":true},"skills":{"href":"/api/v1/activations/a3/artifacts/skill"},"routing-catalogs":{"href":"/api/v1/activations/a3/artifacts/routing_catalog"},"glossaries":{"href":"/api/v1/activations/a3/artifacts/glossary"},"vocabulary-terms":{"href":"/api/v1/activations/a3/vocabulary/terms"},"vocabulary-contextive":{"href":"/api/v1/activations/a3/vocabulary/contextive"},"vocabulary-taboos":{"href":"/api/v1/activations/a3/vocabulary/taboos"}}}
```

## `run1-tensions.json`

```json
{"activationId":"a3","revision":"sha256:91c47c262bad36b7415ee9c464d5cabed8cbdd71463d982b588059e46ff8162e","governanceFingerprint":"sha256:dec4d6021314a93098a48705343c1a298b915e404520ced732562cc5187af1ff","tensions":[{"source":"directive:TENSION_REC_A","target":"directive:TENSION_REC_B","reconciledBy":["tactic:reconcile-rec"],"reason":"Small increments ship sooner; a settled design avoids rework.","when":"when a change is large enough to need a design"},{"source":"directive:TENSION_REQ_A","target":"directive:TENSION_REQ_B","reconciledBy":[]},{"source":"directive:TENSION_UNREC_A","target":"directive:TENSION_UNREC_B","reconciledBy":[]}],"findings":[{"code":"unreconciled_tension","source":"directive:TENSION_REQ_A","target":"directive:TENSION_REQ_B","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REQ_A"},"effective-target":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_REQ_B"},"exclude-source":{"href":"/api/v1/activations/a3/exclusions/directive/TENSION_REQ_A","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/a3/exclusions/directive/TENSION_REQ_B","method":"PUT"}}},{"code":"unreconciled_tension","source":"directive:TENSION_UNREC_A","target":"directive:TENSION_UNREC_B","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_UNREC_A"},"effective-target":{"href":"/api/v1/activations/a3/artifacts/directive/TENSION_UNREC_B"},"exclude-source":{"href":"/api/v1/activations/a3/exclusions/directive/TENSION_UNREC_A","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/a3/exclusions/directive/TENSION_UNREC_B","method":"PUT"}}}],"_links":{"self":{"href":"/api/v1/activations/a3/tensions"}}}
```

## `run2-activation-op.json`

```json
{"schemaVersion": 2, "packs": [{"packId":"foundation"}], "selected": {"directive": ["DIRECTIVE_024","DIRECTIVE_025","DIRECTIVE_032"], "tactic": ["change-apply-smallest-viable-diff"], "procedure": ["keep-change-local","tech-debt-point-cut-triage","tidy-first-campsite-clean","touched-area-cleanup","failing-test-triage","read-intent-before-high-risk-operation"]}}
```

## `run2-activation-op2.json`

```json
{"schemaVersion": 2, "packs": [{"packId":"foundation"}], "selected": {"directive": ["DIRECTIVE_024","DIRECTIVE_025","DIRECTIVE_032","RECONCILE_CHANGE_SCOPE_TENSIONS"], "tactic": ["change-apply-smallest-viable-diff"], "procedure": ["keep-change-local","tech-debt-point-cut-triage","tidy-first-campsite-clean","touched-area-cleanup","failing-test-triage","read-intent-before-high-risk-operation","change-scope-tension-resolution"]}}
```

## `run2-graph-op2.json`

```json
{"activationId":"op2","revision":"sha256:6e34eafbd248d3997705ddf5eacaba576056fd09825af5a62fbe3a5e6cf893c8","governanceFingerprint":"sha256:3780cf1385400b279a3f89aeb66e144746f8488cb7a1152055acdb37fa6d40e8","nodes":[{"urn":"agent_profile:generic-agent","kind":"agent_profile","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/agent_profile/generic-agent"}}},{"urn":"directive:DIRECTIVE_024","kind":"directive","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/directive/DIRECTIVE_024"}}},{"urn":"directive:DIRECTIVE_025","kind":"directive","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/directive/DIRECTIVE_025"}}},{"urn":"directive:DIRECTIVE_032","kind":"directive","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/directive/DIRECTIVE_032"}}},{"urn":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","kind":"directive","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/directive/RECONCILE_CHANGE_SCOPE_TENSIONS"}}},{"urn":"procedure:change-scope-tension-resolution","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/change-scope-tension-resolution"}}},{"urn":"procedure:failing-test-triage","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/failing-test-triage"}}},{"urn":"procedure:keep-change-local","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/keep-change-local"}}},{"urn":"procedure:read-intent-before-high-risk-operation","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/read-intent-before-high-risk-operation"}}},{"urn":"procedure:tech-debt-point-cut-triage","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/tech-debt-point-cut-triage"}}},{"urn":"procedure:tidy-first-campsite-clean","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/tidy-first-campsite-clean"}}},{"urn":"procedure:touched-area-cleanup","kind":"procedure","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/procedure/touched-area-cleanup"}}},{"urn":"tactic:change-apply-smallest-viable-diff","kind":"tactic","_links":{"effective-artifact":{"href":"/api/v1/activations/op2/artifacts/tactic/change-apply-smallest-viable-diff"}}}],"edges":[{"source":"directive:DIRECTIVE_024","relation":"requires","target":"procedure:keep-change-local"},{"source":"directive:DIRECTIVE_024","relation":"tension","target":"directive:DIRECTIVE_025","reason":"Locality of Change bounds new work to the minimum scope the goal requires; Boy Scout Rule endorses opportunistic improvement of touched areas, which can justify expanding a change beyond that boundary. Both remain valid, co-activatable rules -- the tension is resolved per-change by keeping adjacent campsite cleaning inside the touched area while deferring genuinely broad refactors with an explicit rationale, not by retiring either rule. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS.","reconciledBy":["directive:RECONCILE_CHANGE_SCOPE_TENSIONS"]},{"source":"directive:DIRECTIVE_025","relation":"requires","target":"procedure:tech-debt-point-cut-triage"},{"source":"directive:DIRECTIVE_025","relation":"requires","target":"procedure:tidy-first-campsite-clean"},{"source":"directive:DIRECTIVE_025","relation":"requires","target":"procedure:touched-area-cleanup"},{"source":"directive:DIRECTIVE_025","relation":"tension","target":"tactic:change-apply-smallest-viable-diff","reason":"The Boy Scout Rule encourages leaving touched code better than found, which can justify changes beyond the smallest viable diff the tactic prescribes. Both remain valid, co-activatable rules -- apply smallest-viable-diff discipline for goal delivery, and fold in only the touched-area fixes Boy Scout Rule requires, deferring broader opportunistic improvement to an explicit task. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS.","reconciledBy":["directive:RECONCILE_CHANGE_SCOPE_TENSIONS"]},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"reconciles_tension","target":"directive:DIRECTIVE_024"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"reconciles_tension","target":"directive:DIRECTIVE_025"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"reconciles_tension","target":"tactic:change-apply-smallest-viable-diff"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"requires","target":"procedure:change-scope-tension-resolution"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"requires","target":"procedure:keep-change-local"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"requires","target":"procedure:tidy-first-campsite-clean"},{"source":"directive:RECONCILE_CHANGE_SCOPE_TENSIONS","relation":"requires","target":"procedure:touched-area-cleanup"},{"source":"procedure:change-scope-tension-resolution","relation":"reconciles_tension","target":"procedure:keep-change-local"},{"source":"procedure:change-scope-tension-resolution","relation":"reconciles_tension","target":"procedure:tidy-first-campsite-clean"},{"source":"procedure:change-scope-tension-resolution","relation":"reconciles_tension","target":"procedure:touched-area-cleanup"},{"source":"procedure:failing-test-triage","relation":"tension","target":"procedure:read-intent-before-high-risk-operation","reason":"Failing-test triage deletes a patchwork test on its verdict alone, while the intent check treats deleting a test as a high-risk operation that needs explicitly confirmed intent.","reconciledBy":[]},{"source":"procedure:keep-change-local","relation":"tension","target":"procedure:tech-debt-point-cut-triage","reason":"Change locality keeps opportunistic cleanup out of functional work, while point-cut triage folds debt matching the mission's domain into its scope.","reconciledBy":[]},{"source":"procedure:keep-change-local","relation":"tension","target":"procedure:tidy-first-campsite-clean","reason":"Change locality confines edits to files serving the stated goal and requires a rationale for any wider reach, while the tidy-first campsite clean deliberately opens its own surfaces for preparatory cleanup before the functional change.","reconciledBy":["procedure:change-scope-tension-resolution"]},{"source":"procedure:keep-change-local","relation":"tension","target":"procedure:touched-area-cleanup","reason":"Change locality keeps opportunistic cleanup out of functional work, while touched-area cleanup makes fixing failures and minor clutter in every touched file the default.","reconciledBy":["procedure:change-scope-tension-resolution"]}],"layerOverrides":[],"_links":{"self":{"href":"/api/v1/activations/op2/graph"}}}
```

## `run2-put.json`

```json
{"activationId":"op","revision":"sha256:cc51c8508ed58e9883d430e597ef56ede8a9bf1d79fd3d773b1ad5aa9ec9f761","config":{"schemaVersion":2,"packs":[{"packId":"foundation"}],"selected":{"directive":["DIRECTIVE_024","DIRECTIVE_025","DIRECTIVE_032"],"procedure":["failing-test-triage","keep-change-local","read-intent-before-high-risk-operation","tech-debt-point-cut-triage","tidy-first-campsite-clean","touched-area-cleanup"],"tactic":["change-apply-smallest-viable-diff"]}},"_links":{"self":{"href":"/api/v1/activations/op"},"artifacts":{"href":"/api/v1/activations/op/artifacts{?kind,state}","templated":true},"offering":{"href":"/api/v1/offering"},"edit":{"href":"/api/v1/activations/op","method":"PUT"},"delete":{"href":"/api/v1/activations/op","method":"DELETE"},"select":{"href":"/api/v1/activations/op/selections/{kind}/{artifactId}","method":"PUT","templated":true},"exclude":{"href":"/api/v1/activations/op/exclusions/{kind}/{artifactId}","method":"PUT","templated":true},"apply-preset":{"href":"/api/v1/activations/op/presets/{presetId}","method":"PUT","templated":true},"packs":{"href":"/api/v1/activations/op/packs"},"graph":{"href":"/api/v1/activations/op/graph"},"skipped":{"href":"/api/v1/activations/op/skipped"},"tensions":{"href":"/api/v1/activations/op/tensions"},"effective-context":{"href":"/api/v1/activations/op/mission-types/{missionType}/actions/{action}/context{?depth}","templated":true},"assets":{"href":"/api/v1/activations/op/artifacts/asset"},"asset":{"href":"/api/v1/activations/op/artifacts/asset/{artifactId}","templated":true},"skills":{"href":"/api/v1/activations/op/artifacts/skill"},"routing-catalogs":{"href":"/api/v1/activations/op/artifacts/routing_catalog"},"glossaries":{"href":"/api/v1/activations/op/artifacts/glossary"},"vocabulary-terms":{"href":"/api/v1/activations/op/vocabulary/terms"},"vocabulary-contextive":{"href":"/api/v1/activations/op/vocabulary/contextive"},"vocabulary-taboos":{"href":"/api/v1/activations/op/vocabulary/taboos"}}}
```

## `run2-tensions-op2.json`

```json
{"activationId":"op2","revision":"sha256:6e34eafbd248d3997705ddf5eacaba576056fd09825af5a62fbe3a5e6cf893c8","governanceFingerprint":"sha256:3780cf1385400b279a3f89aeb66e144746f8488cb7a1152055acdb37fa6d40e8","tensions":[{"source":"directive:DIRECTIVE_024","target":"directive:DIRECTIVE_025","reconciledBy":["directive:RECONCILE_CHANGE_SCOPE_TENSIONS"],"reason":"Locality of Change bounds new work to the minimum scope the goal requires; Boy Scout Rule endorses opportunistic improvement of touched areas, which can justify expanding a change beyond that boundary. Both remain valid, co-activatable rules -- the tension is resolved per-change by keeping adjacent campsite cleaning inside the touched area while deferring genuinely broad refactors with an explicit rationale, not by retiring either rule. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS."},{"source":"directive:DIRECTIVE_025","target":"tactic:change-apply-smallest-viable-diff","reconciledBy":["directive:RECONCILE_CHANGE_SCOPE_TENSIONS"],"reason":"The Boy Scout Rule encourages leaving touched code better than found, which can justify changes beyond the smallest viable diff the tactic prescribes. Both remain valid, co-activatable rules -- apply smallest-viable-diff discipline for goal delivery, and fold in only the touched-area fixes Boy Scout Rule requires, deferring broader opportunistic improvement to an explicit task. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS."},{"source":"procedure:failing-test-triage","target":"procedure:read-intent-before-high-risk-operation","reconciledBy":[],"reason":"Failing-test triage deletes a patchwork test on its verdict alone, while the intent check treats deleting a test as a high-risk operation that needs explicitly confirmed intent."},{"source":"procedure:keep-change-local","target":"procedure:tech-debt-point-cut-triage","reconciledBy":[],"reason":"Change locality keeps opportunistic cleanup out of functional work, while point-cut triage folds debt matching the mission's domain into its scope."},{"source":"procedure:keep-change-local","target":"procedure:tidy-first-campsite-clean","reconciledBy":["procedure:change-scope-tension-resolution"],"reason":"Change locality confines edits to files serving the stated goal and requires a rationale for any wider reach, while the tidy-first campsite clean deliberately opens its own surfaces for preparatory cleanup before the functional change."},{"source":"procedure:keep-change-local","target":"procedure:touched-area-cleanup","reconciledBy":["procedure:change-scope-tension-resolution"],"reason":"Change locality keeps opportunistic cleanup out of functional work, while touched-area cleanup makes fixing failures and minor clutter in every touched file the default."}],"findings":[{"code":"unreconciled_tension","source":"procedure:failing-test-triage","target":"procedure:read-intent-before-high-risk-operation","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op2/artifacts/procedure/failing-test-triage"},"effective-target":{"href":"/api/v1/activations/op2/artifacts/procedure/read-intent-before-high-risk-operation"},"exclude-source":{"href":"/api/v1/activations/op2/exclusions/procedure/failing-test-triage","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op2/exclusions/procedure/read-intent-before-high-risk-operation","method":"PUT"}}},{"code":"unreconciled_tension","source":"procedure:keep-change-local","target":"procedure:tech-debt-point-cut-triage","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op2/artifacts/procedure/keep-change-local"},"effective-target":{"href":"/api/v1/activations/op2/artifacts/procedure/tech-debt-point-cut-triage"},"exclude-source":{"href":"/api/v1/activations/op2/exclusions/procedure/keep-change-local","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op2/exclusions/procedure/tech-debt-point-cut-triage","method":"PUT"}}}],"_links":{"self":{"href":"/api/v1/activations/op2/tensions"}}}
```

## `run2-tensions.json`

```json
{"activationId":"op","revision":"sha256:cc51c8508ed58e9883d430e597ef56ede8a9bf1d79fd3d773b1ad5aa9ec9f761","governanceFingerprint":"sha256:3780cf1385400b279a3f89aeb66e144746f8488cb7a1152055acdb37fa6d40e8","tensions":[{"source":"directive:DIRECTIVE_024","target":"directive:DIRECTIVE_025","reconciledBy":[],"reason":"Locality of Change bounds new work to the minimum scope the goal requires; Boy Scout Rule endorses opportunistic improvement of touched areas, which can justify expanding a change beyond that boundary. Both remain valid, co-activatable rules -- the tension is resolved per-change by keeping adjacent campsite cleaning inside the touched area while deferring genuinely broad refactors with an explicit rationale, not by retiring either rule. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS."},{"source":"directive:DIRECTIVE_025","target":"tactic:change-apply-smallest-viable-diff","reconciledBy":[],"reason":"The Boy Scout Rule encourages leaving touched code better than found, which can justify changes beyond the smallest viable diff the tactic prescribes. Both remain valid, co-activatable rules -- apply smallest-viable-diff discipline for goal delivery, and fold in only the touched-area fixes Boy Scout Rule requires, deferring broader opportunistic improvement to an explicit task. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS."},{"source":"procedure:failing-test-triage","target":"procedure:read-intent-before-high-risk-operation","reconciledBy":[],"reason":"Failing-test triage deletes a patchwork test on its verdict alone, while the intent check treats deleting a test as a high-risk operation that needs explicitly confirmed intent."},{"source":"procedure:keep-change-local","target":"procedure:tech-debt-point-cut-triage","reconciledBy":[],"reason":"Change locality keeps opportunistic cleanup out of functional work, while point-cut triage folds debt matching the mission's domain into its scope."},{"source":"procedure:keep-change-local","target":"procedure:tidy-first-campsite-clean","reconciledBy":[],"reason":"Change locality confines edits to files serving the stated goal and requires a rationale for any wider reach, while the tidy-first campsite clean deliberately opens its own surfaces for preparatory cleanup before the functional change."},{"source":"procedure:keep-change-local","target":"procedure:touched-area-cleanup","reconciledBy":[],"reason":"Change locality keeps opportunistic cleanup out of functional work, while touched-area cleanup makes fixing failures and minor clutter in every touched file the default."}],"findings":[{"code":"unreconciled_tension","source":"directive:DIRECTIVE_024","target":"directive:DIRECTIVE_025","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/directive/DIRECTIVE_024"},"effective-target":{"href":"/api/v1/activations/op/artifacts/directive/DIRECTIVE_025"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/directive/DIRECTIVE_024","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/directive/DIRECTIVE_025","method":"PUT"}}},{"code":"unreconciled_tension","source":"directive:DIRECTIVE_025","target":"tactic:change-apply-smallest-viable-diff","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/directive/DIRECTIVE_025"},"effective-target":{"href":"/api/v1/activations/op/artifacts/tactic/change-apply-smallest-viable-diff"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/directive/DIRECTIVE_025","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/tactic/change-apply-smallest-viable-diff","method":"PUT"}}},{"code":"unreconciled_tension","source":"procedure:failing-test-triage","target":"procedure:read-intent-before-high-risk-operation","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/procedure/failing-test-triage"},"effective-target":{"href":"/api/v1/activations/op/artifacts/procedure/read-intent-before-high-risk-operation"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/procedure/failing-test-triage","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/procedure/read-intent-before-high-risk-operation","method":"PUT"}}},{"code":"unreconciled_tension","source":"procedure:keep-change-local","target":"procedure:tech-debt-point-cut-triage","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/procedure/keep-change-local"},"effective-target":{"href":"/api/v1/activations/op/artifacts/procedure/tech-debt-point-cut-triage"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/procedure/keep-change-local","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/procedure/tech-debt-point-cut-triage","method":"PUT"}}},{"code":"unreconciled_tension","source":"procedure:keep-change-local","target":"procedure:tidy-first-campsite-clean","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/procedure/keep-change-local"},"effective-target":{"href":"/api/v1/activations/op/artifacts/procedure/tidy-first-campsite-clean"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/procedure/keep-change-local","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/procedure/tidy-first-campsite-clean","method":"PUT"}}},{"code":"unreconciled_tension","source":"procedure:keep-change-local","target":"procedure:touched-area-cleanup","resolutions":["reconcile","deactivate_one_side"],"_links":{"effective-source":{"href":"/api/v1/activations/op/artifacts/procedure/keep-change-local"},"effective-target":{"href":"/api/v1/activations/op/artifacts/procedure/touched-area-cleanup"},"exclude-source":{"href":"/api/v1/activations/op/exclusions/procedure/keep-change-local","method":"PUT"},"exclude-target":{"href":"/api/v1/activations/op/exclusions/procedure/touched-area-cleanup","method":"PUT"}}}],"_links":{"self":{"href":"/api/v1/activations/op/tensions"}}}
```
