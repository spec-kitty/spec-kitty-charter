---
title: "First Light A1 evidence: executed API requests"
description: The run recipe, the probe packs and the transcript of executed requests behind the A1 service API adequacy assessment at 80f820fa.
doc_status: draft
updated: 2026-12-07T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/first-light-reconnaissance-2026-12-07/a1-service-api-adequacy
audience:
  - profile: charter-service-contributor
    guidance_text: Read this to repeat a probe or to check a finding against its raw output.
---

# First Light A1 evidence: executed API requests

**Status: investigation evidence, not a decision.** Raw records behind
[a1 service api adequacy](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/a1-service-api-adequacy/), produced against the pinned baseline in
the [brief](/plans/engineering-notes/first-light-reconnaissance-2026-12-07/brief/). Bearer tokens appear only as `$TOKEN`; local scratch
paths are replaced. Files are reproduced as they were written, each under its own heading.

<!-- markdownlint-disable MD010 -- raw tool output below contains tab characters and is kept verbatim -->

## `README.md`

~~~markdown
# A1 evidence: how it was produced

- `transcript.md`: every executed request (E1 to E78), with the command, the status line, the relevant headers and a trimmed body (`jq` filters shown with each command). The token is shown as `$TOKEN`, the base URL as `$B` (`http://127.0.0.1:18093/api/v1`).
- `probe-packs/`: the four tiny scratch packs used as probes (`probe`, `probe-ext`, `shared`, `local`). None of them is proposed content; they exist only to exercise the API.

## Baseline

| Item | Value |
|---|---|
| spec-kitty-charter | `main` 80f820fa (commit 80f820fa4298048e073aa740de27f37029f4ebc0, 2026-12-05) |
| Service jar | `deployable-0.1.0-SNAPSHOT.jar`, sha256 `42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57` (the byte-reproducible main build recorded in a scratch run (not retained); not rebuilt here) |
| JVM | Temurin 25.0.5 |
| spec-kitty-open-packs | 88c38e6b; configured packs: built-in, foundation, writing, testing, refactoring, architecture, planning-analysis; all packs copied to the filesystem source root |
| Port / config root | 18093, a scratch config root (never the default `$HOME/.spec-kitty/charter`) |
| Run date | 2026-12-07 (UTC) |

No observation was made on rc.3. Where the text cites rc.3 behaviour it is historical evidence from the reconnaissance, tagged so.

## Start and stop (as run)

```bash
R=<scratch-dir>; mkdir -p $R/root/packs $R/staging $R/src   # scratch dir, not retained
cp -r spec-kitty-open-packs/packs/{built-in,foundation,writing,testing,refactoring,architecture,planning-analysis} $R/root/packs/
cp -r spec-kitty-open-packs/packs/* $R/src/
(umask 077; openssl rand -hex 32 > $R/token)
env -i HOME=$R PATH=/usr/lib/jvm/temurin-25/bin:/usr/bin:/bin LANG=C.UTF-8 TZ=UTC CHARTER_WORKTREE_TOKEN=$(cat $R/token) \
  java -jar <deployable-0.1.0-SNAPSHOT.jar> --configRootLocation=$R/root --server.address=127.0.0.1 --server.port=18093 \
  --spring.config.location=classpath:/application.yaml --charter.registration.enabled=true \
  --charter.registration.staging-dir=$R/staging --charter.pack-sources.filesystem.enabled=true \
  --charter.pack-sources.filesystem.root=$R/src > $R/service.log 2>&1 &
kill <pid>   # stopped after E76; restarted once for E77-E78 and stopped again
```

Probe packs were registered with `POST /packs` and a `filesystem` source (`{"kind":"filesystem","packId":"<id>","path":"<id>"}`), then polled at the `Location` the 202 answer names.
~~~

## `transcript.md`

~~~markdown
# A1 evidence transcript (charter main 80f820fa jar sha256 42c11744…, open-packs 88c38e6b, port 18093, run 2026-12-07)

### E1 API root
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/json

{"_links":{"self":{"href":"/api/v1/"},"info":{"href":"/api/v1/info"},"offering":{"href":"/api/v1/offering"},"kinds":{"href":"/api/v1/offering/kinds"},"artifacts":{"href":"/api/v1/packs/{packId}/artifacts{?kind}","templated":true},"activations":{"href":"/api/v1/activations","method":"POST"},"service-desc":{"href":"/api/v1/openapi.yaml"}}}

```

### E2 offering
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/offering
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
Content-Type: application/json

{"packs":[{"packId":"foundation","descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","level":"built-in","name":"foundation","version":"3.8.0","dependsOn":[],"_links":{"artifacts":{"href":"/api/v1/packs/foundation/artifacts"}}},{"packId":"testing","descriptorPackId":"01M75PCTC6HS38NX8HJGT26VTP","level":"built-in","name":"testing","version":"3.8.0","dependsOn":[{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/testing/artifacts"}}},{"packId":"refactoring","descriptorPackId":"01M75PCTD0V3AFZA9EAXDJ894D","level":"built-in","name":"refactoring","version":"3.8.0","dependsOn":[{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75PCTC6HS38NX8HJGT26VTP","range":"==3.8.0","version":"3.8.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/refactoring/artifacts"}}},{"packId":"writing","descriptorPackId":"01M75HSYS69RYRFPB4WCC5AC9D","level":"built-in","name":"writing","version":"3.8.0","dependsOn":[{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/writing/artifacts"}}},{"packId":"architecture","descriptorPackId":"01M75PCTDT75M19ZMXHRES4CSJ","level":"built-in","name":"architecture","version":"3.8.0","dependsOn":[{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75PCTD0V3AFZA9EAXDJ894D","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75HSYS69RYRFPB4WCC5AC9D","range":"==3.8.0","version":"3.8.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/architecture/artifacts"}}},{"packId":"planning-analysis","descriptorPackId":"01M75PCTEKGDXQW59TGSFQQ9QT","level":"built-in","name":"planning-analysis","version":"3.8.0","dependsOn":[{"descriptorPackId":"01M75PCTDT75M19ZMXHRES4CSJ","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/planning-analysis/artifacts"}}},{"packId":"built-in","descriptorPackId":"01ARWG13C000000000000000FG","level":"built-in","name":"built-in","version":"5.8.0","dependsOn":[{"descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75HSYS69RYRFPB4WCC5AC9D","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75PCTC6HS38NX8HJGT26VTP","range":"==3.8.0","version":"3.8.0"},{"descriptorPackId":"01M75PCTD0V3AFZ
```

### E3 no token
```
$ curl -s -i $B/offering
HTTP/1.1 401 
WWW-Authenticate: Bearer
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json
Content-Length: 37
Date: Mon, 07 Dec 2026 06:37:18 GMT

{"title":"Unauthorized","status":401}
```

### E4 kinds taxonomy (kind names, relation names)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/offering/kinds | jq '{kinds:[.kinds[]?|.kind? // .name?], relations:[.relations[]?|.relation? // .name?]}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:35d6f48f2bc520417c2e9937e5c39c5974fbc3e4ae92a4647b40c9a777aba41d"
Content-Type: application/json

{"kinds":["directive","tactic","styleguide","toolguide","paradigm","procedure","agent_profile","glossary_context","term","skill","anti_pattern","asset","template","action","mission_type","guard","lifecycle","step_enhancement","routing_catalog"],"relations":["requires","suggests","applies","scope","vocabulary","instantiates","refines","specializes_from","enhances","overrides","reconciles_tension","rejects","tension","implemented_by"]}

```

### E5 pack artifacts list (page shape)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/foundation/artifacts?kind=directive | jq '{keys:keys, n:(.items|length), first:.items[0], links:._links}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
Content-Type: application/json

{"keys":["_links","items","page"],"n":34,"first":{"kind":"directive","id":"DIRECTIVE_001","title":"Architectural Integrity Standard","_links":{"self":{"href":"/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_001"}}},"links":{"self":{"href":"/api/v1/packs/foundation/artifacts?kind=directive"},"first":{"href":"/api/v1/packs/foundation/artifacts?kind=directive"}}}

```

### E6 pack artifact item (DIRECTIVE_045)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/foundation/artifacts/directive/DIRECTIVE_045 | jq '{keys:keys, fields:(.|del(._links)|with_entries(.value|=(tostring|.[0:160]))), links:(._links|keys)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:af4afb7f6e08e27a49f6e42a067ff99cf35e0bf3cddae611b1a342f3a5648bec"
Content-Type: application/json

{"keys":["_links","directive","id","kind","packId"],"fields":{"kind":"directive","id":"DIRECTIVE_045","packId":"foundation","directive":"{\"id\":\"DIRECTIVE_045\",\"schemaVersion\":\"1.0\",\"title\":\"PRs-Only and Read-Intent Before High-Risk Operations\",\"intent\":\"All changes to the protected default branch"},"links":["collection","self"]}

```

### E7 directive body fields (DIRECTIVE_045)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/foundation/artifacts/directive/DIRECTIVE_045 | jq '.directive|{keys:keys, enforcement, scope:(.scope|tostring|.[0:200]), when:(.when? // null), explicitAllowances:(.explicitAllowances|tostring|.[0:200]), intent:(.intent|.[0:300])}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:af4afb7f6e08e27a49f6e42a067ff99cf35e0bf3cddae611b1a342f3a5648bec"
Content-Type: application/json

{"keys":["enforcement","explicitAllowances","id","integrityRules","intent","schemaVersion","scope","title","validationCriteria"],"enforcement":"required","scope":"Applies to all agent-driven git operations that touch the protected default branch on the remote (for example origin/main) or that constitute high-risk operations: merges, rebases, deletions of branch","when":null,"explicitAllowances":"[]","intent":"All changes to the protected default branch on the remote go through pull requests — agents never push to it directly or merge without explicit operator instruction. Before executing any high-risk git operation (merge, rebase, deletion, force operations), agents must read the mission spec and curren"}

```

### E8 create activation (select 045, 003; deny 044)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X POST -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"foundation"},{"packId":"writing"},{"packId":"architecture"}],"selected":{"directive":["DIRECTIVE_045","DIRECTIVE_003"]},"deactivated":{"directive":["DIRECTIVE_044"]}} $B/activations | jq '.'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF
ETag: "sha256:e9b5b6282b43ab2d1736f57b1fad0c03f6b9954bed88ccb8c6f3fa94b241fb1a"
Content-Type: application/json

{"activationId":"01M97KHSQ9DK6CWZTSGSX38MFF","revision":"sha256:e9b5b6282b43ab2d1736f57b1fad0c03f6b9954bed88ccb8c6f3fa94b241fb1a","config":{"schemaVersion":2,"deactivated":{"directive":["DIRECTIVE_044"]},"packs":[{"packId":"foundation"},{"packId":"writing"},{"packId":"architecture"}],"selected":{"directive":["DIRECTIVE_003","DIRECTIVE_045"]}},"_links":{"self":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF"},"artifacts":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts{?kind,state}","templated":true},"offering":{"href":"/api/v1/offering"},"edit":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF","method":"PUT"},"delete":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF","method":"DELETE"},"select":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/selections/{kind}/{artifactId}","method":"PUT","templated":true},"exclude":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/exclusions/{kind}/{artifactId}","method":"PUT","templated":true},"apply-preset":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/presets/{presetId}","method":"PUT","templated":true},"packs":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/packs"},"graph":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/graph"},"skipped":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/skipped"},"tensions":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/tensions"},"effective-context":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/mission
```

### E9 effective directives in force (state=active)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?kind=directive&state=active | jq '{summary, page, items:[.items[]|del(._links)], itemLinks:(.items[0]._links|keys)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:5474b8ef7707fe8bbf91c96abcc7319e71f56b944797e5736d0615cc9a598e5d"
Content-Type: application/json

{"summary":{"active":3,"inactive":394,"excluded":1,"required":1,"locked":1,"skipped":1},"page":null,"items":[{"kind":"directive","artifactId":"DIRECTIVE_003","packId":"foundation","level":"built-in","state":"active","required":false,"policy":"open","reason":"selected"},{"kind":"directive","artifactId":"DIRECTIVE_045","packId":"foundation","level":"built-in","state":"active","required":false,"policy":"open","reason":"selected"}],"itemLinks":["artifact","effective-artifact"]}

```

### E10 effective list, all kinds: summary + page
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?pageSize=200 | jq '{summary, page, n:(.items|length)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:113a601095efc204dfe4aefad0757e60c6ff3c346bcceeb2203e768333b3e735"
Content-Type: application/json

{"summary":{"active":3,"inactive":394,"excluded":1,"required":1,"locked":1,"skipped":1},"page":null,"n":200}

```

### E11 all in-force items + paging links
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?state=active | jq '{items:[.items[]|{kind,artifactId,packId,reason,required,policy}], links:._links, page}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:62a167fc562032c718f8c90b18338b8e7bf35e1a7f00354c7df55ee73a526b45"
Content-Type: application/json

{"items":[{"kind":"agent_profile","artifactId":"generic-agent","packId":"foundation","reason":"locked","required":true,"policy":"locked"},{"kind":"directive","artifactId":"DIRECTIVE_003","packId":"foundation","reason":"selected","required":false,"policy":"open"},{"kind":"directive","artifactId":"DIRECTIVE_045","packId":"foundation","reason":"selected","required":false,"policy":"open"}],"links":{"self":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?state=active"},"first":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?state=active"}},"page":null}

```

### E12 page 1 of all states: next link
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?pageSize=200 | jq '{links:._links, page, last:(.items[-1]|{kind,artifactId})}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:113a601095efc204dfe4aefad0757e60c6ff3c346bcceeb2203e768333b3e735"
Content-Type: application/json

{"links":{"self":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?pageSize=200"},"first":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?pageSize=200"},"next":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts?pageSize=200&pageCursor=c2hhMjU2Ojc0NTcwY2VjMzY2YTBhMDY3MWRlMmUyNTVlZjU4OTljOTU4Yjg0OGExNTc3MjkyZDM0MDAzMjIwYzllZjQ2YTQKcHJvY2VkdXJlL2Nhbm9uaWNhbC1zb3VyY2UtZGlzY2lwbGluZQ"}},"page":null,"last":{"kind":"procedure","artifactId":"canonical-source-discipline"}}

```

### E13 effective artifact item (DIRECTIVE_045)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts/directive/DIRECTIVE_045 | jq '{keys:keys, state, reason, appliesThrough:(.appliesThrough? // null), links:(._links|keys), artifactKeys:((.artifact? // {})|keys), bodyKeys:(to_entries|map(select(.value|type=="object"))|map(.key))}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:0b026a1dbe904e5dbad995126ddb8555e5ae3df3975ad006610b08bd34b08e16"
Content-Type: application/json

{"keys":["_links","activationId","artifactId","governanceFingerprint","kind","level","packId","policy","reason","required","revision","state"],"state":"active","reason":"selected","appliesThrough":null,"links":["artifact","self","up"],"artifactKeys":[],"bodyKeys":["_links"]}

```

### E14 effective graph with 2 selected directives: nodes/edges
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/graph | jq '{nodes:[.nodes[].urn], edges, layerOverrides}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:980e800c1a341fc5ac3b31115843b6771919efe993618658d1350291a938b6cc"
Content-Type: application/json

{"nodes":["agent_profile:generic-agent","directive:DIRECTIVE_003","directive:DIRECTIVE_045"],"edges":[],"layerOverrides":[]}

```

### E15 pack references of DIRECTIVE_045
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/foundation/artifacts/directive/DIRECTIVE_045/references | jq '.'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
Content-Type: application/json

{"items":[{"reference":"procedure:land-changes-via-pull-request","relation":"requires","urn":"procedure:land-changes-via-pull-request","_links":{"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/land-changes-via-pull-request"}},"holdingPack":{"packId":"foundation","descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","name":"foundation"}},{"reference":"procedure:read-intent-before-high-risk-operation","relation":"requires","urn":"procedure:read-intent-before-high-risk-operation","_links":{"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/read-intent-before-high-risk-operation"}},"holdingPack":{"packId":"foundation","descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","name":"foundation"}},{"reference":"procedure:post-merge-arch-gate-adjudication","relation":"suggests","urn":"procedure:post-merge-arch-gate-adjudication","_links":{"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/post-merge-arch-gate-adjudication"}},"holdingPack":{"packId":"foundation","descriptorPackId":"01M75HSYR9S9KPA372PHGT0EX3","name":"foundation"}}],"_links":{"self":{"href":"/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_045/references"}}}

```

### E16 effective references of DIRECTIVE_045 (target state?)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts/directive/DIRECTIVE_045/references | jq '[.items[]|del(.holdingPack)]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
Content-Type: application/json

[{"reference":"procedure:land-changes-via-pull-request","relation":"requires","urn":"procedure:land-changes-via-pull-request","_links":{"effective-artifact":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts/procedure/land-changes-via-pull-request"},"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/land-changes-via-pull-request"}}},{"reference":"procedure:read-intent-before-high-risk-operation","relation":"requires","urn":"procedure:read-intent-before-high-risk-operation","_links":{"effective-artifact":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts/procedure/read-intent-before-high-risk-operation"},"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/read-intent-before-high-risk-operation"}}},{"reference":"procedure:post-merge-arch-gate-adjudication","relation":"suggests","urn":"procedure:post-merge-arch-gate-adjudication","_links":{"effective-artifact":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/artifacts/procedure/post-merge-arch-gate-adjudication"},"artifact":{"href":"/api/v1/packs/foundation/artifacts/procedure/post-merge-arch-gate-adjudication"}}}]

```

### E17 skipped report
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/skipped | jq '.'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:0ec4b258ccf2cc740b41978d24c21e1d286d3b013f5a1acff0aa4bdde3f6ba22
ETag: "sha256:c568794342f0a44060e8e0bbf7ca814e94fce7a139ad127754d8de5552af8b51"
Content-Type: application/json

{"activationId":"01M97KHSQ9DK6CWZTSGSX38MFF","revision":"sha256:e9b5b6282b43ab2d1736f57b1fad0c03f6b9954bed88ccb8c6f3fa94b241fb1a","governanceFingerprint":"sha256:0187a83283ed87c79c3ff7570e80f94725da0c5c0543860ff15b78cfd28534b5","report":{"skippedByScope":[],"skippedDeactivated":[{"kind":"directive","artifactId":"DIRECTIVE_044","viaRequires":false,"requiredBy":[]}],"unreachedBehindDeactivated":[],"skippedShared":[],"staleIds":[],"denyNotApplied":[],"languageFiltered":[],"overridden":[],"missionTypeNotInForce":[],"overrideNotApplied":[],"enhancedTargetNotInForce":[],"pinNotHeld":[],"requiredNotHeld":[],"requiredNotInForce":[]},"_links":{"self":{"href":"/api/v1/activations/01M97KHSQ9DK6CWZTSGSX38MFF/skipped"}}}

```

### E18 select without If-Match (428)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -X PUT -H Content-Type: application/json -d {"cascade":["procedure"]} $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/selections/directive/DIRECTIVE_045
HTTP/1.1 428 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Precondition Required","status":428,"detail":"A per-artifact write of an activation requires If-Match with its current revision."}

```

### E19 select DIRECTIVE_045 with cascade into procedure (If-Match: *)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: * -H Content-Type: application/json -d {"cascade":["procedure"]} $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF/selections/directive/DIRECTIVE_045 | jq 'del(._links)'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:9f819ee283cf10d96f2301b92fcd7349d4b51250586026b7840cc9a7964f01be"
Content-Type: application/json

{"revision":"sha256:9f819ee283cf10d96f2301b92fcd7349d4b51250586026b7840cc9a7964f01be","applied":[{"kind":"procedure","artifactId":"adversarial-squad-deployment"},{"kind":"procedure","artifactId":"bounded-context-alignment"},{"kind":"procedure","artifactId":"component-boundary-definition"},{"kind":"procedure","artifactId":"decision-record-keeping"},{"kind":"procedure","artifactId":"defect-class-construction-gate"},{"kind":"procedure","artifactId":"development-assist-test-cleanup"},{"kind":"procedure","artifactId":"disciplined-refactoring-cycle"},{"kind":"procedure","artifactId":"event-storming-discovery"},{"kind":"procedure","artifactId":"example-mapping-workshop"},{"kind":"procedure","artifactId":"failing-test-triage"},{"kind":"procedure","artifactId":"five-paradigm-structural-intervention"},{"kind":"procedure","artifactId":"land-changes-via-pull-request"},{"kind":"procedure","artifactId":"living-documentation-sync"},{"kind":"procedure","artifactId":"mutation-testing-review"},{"kind":"procedure","artifactId":"observable-contract-test-authoring"},{"kind":"procedure","artifactId":"post-merge-arch-gate-adjudication"},{"kind":"procedure","artifactId":"read-intent-before-high-risk-operation"},{"kind":"procedure","artifactId":"red-first-bug-reproduction"},{"kind":"procedure","artifactId":"red-main-handling"},{"kind":"procedure","artifactId":"refactoring"},{"kind":"procedure","artifactId":"specification-traceability-check"},{"kind":"procedure","artifactId":"tech-debt-point-cut-triage"},{"kind":"procedure","artifactId":"term-interpretation-alignment"},{"kind":"procedure","artifactId":"test-and-typecheck-gate-run"},{"kind":"procedure","artifactId":"test-first-cycle"},{"kind":"procedure","artifactId":"tidy-first-campsite-clean"},{"kind":"procedure","artifactId":"touched-area-cleanup"},{"kind":"procedure","artifactId":"unfake-an-over-mocked-test"}],"cleared":[],"skipped":{"skippedByScope":[{"kind":"directive","artifactId":"DIRECTIVE_001"},{"kind":"directive","artifactId":"DIRECTIVE_003"},{"kind":"directive","artifactId":"DIRECTIVE_010"},{"kind":"directive","artifactId":"DIRECTIVE_025"},{"kind":"directive","artifactId":"DIRECTIVE_030"},{"kind":"directive","artifactId":"DIRECTIVE_031"},{"kind":"directive","artifactId":"DIRECTIVE_032"},{"kind":"directive","artifactId":"DIRECTIVE_034"},{"kind":"directive","artifactId":"DIRECTIVE_037"},{"kind":"directive","artifactId":"DIRECTIVE_040"},{"kind":"directive","artifactId":"DIRECTIVE_041"},{"kind":"directive","artifactId":"DIRE
```

### E20 stored document after cascade: provenance lost
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/01M97KHSQ9DK6CWZTSGSX38MFF | jq '{selected:{directive:.config.selected.directive, procedureCount:(.config.selected.procedure|length), procedureSample:(.config.selected.procedure[0:4])}, configKeys:(.config|keys)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:fa16d2b4b76885058aeb48731a6bbad672eba98d265d2d7af9ec63cf93666196"
Content-Type: application/json

{"selected":{"directive":["DIRECTIVE_003","DIRECTIVE_045"],"procedureCount":28,"procedureSample":["adversarial-squad-deployment","bounded-context-alignment","component-boundary-definition","decision-record-keeping"]},"configKeys":["deactivated","packs","schemaVersion","selected"]}

```

### E21a create scratch activation probe-depth0 (answer trimmed)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"foundation"}]} $B/activations/probe-depth0 | jq '{applied, skippedByDepth:.skipped.skippedByDepth}'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/probe-depth0
ETag: "sha256:ae84d784cb0a62b774d18508b9c2920081424296e88c731353922fa7540ce4d6"
Content-Type: application/json

{"applied":null,"skippedByDepth":null}

```

### E21 select DIRECTIVE_045 cascade procedure depth 0 (scratch activation probe-depth0)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: * -H Content-Type: application/json -d {"cascade":["procedure"],"depth":0} $B/activations/probe-depth0/selections/directive/DIRECTIVE_045 | jq '{applied, skippedByDepth:.skipped.skippedByDepth}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:46805bfb83aef2b2faf210a2ff90d707a743c4eaa616ebee1a81f3e85685f264"
Content-Type: application/json

{"applied":[{"kind":"directive","artifactId":"DIRECTIVE_045"},{"kind":"procedure","artifactId":"land-changes-via-pull-request"},{"kind":"procedure","artifactId":"read-intent-before-high-risk-operation"}],"skippedByDepth":[{"kind":"procedure","artifactId":"post-merge-arch-gate-adjudication"}]}

```

### E22 register probe pack from filesystem source (dryRun)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X POST -H Content-Type: application/json -d {"kind":"filesystem","packId":"probe","path":"probe"} $B/packs?dryRun=true | jq '.'
HTTP/1.1 202 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/pack-registrations/01M97KMHSDBA5WC0BVDB6D1R69
Content-Type: application/json

{"registrationId":"01M97KMHSDBA5WC0BVDB6D1R69","state":"pending","packId":"probe","acceptedAt":"2026-12-07T06:39:09.101917418Z","_links":{"self":{"href":"/api/v1/pack-registrations/01M97KMHSDBA5WC0BVDB6D1R69"}}}

```

### E23 poll registration (dryRun)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/pack-registrations/01M97KMHSDBA5WC0BVDB6D1R69 | jq '.'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/json

{"registrationId":"01M97KMHSDBA5WC0BVDB6D1R69","state":"succeeded","packId":"probe","acceptedAt":"2026-12-07T06:39:09.101917418Z","_links":{"self":{"href":"/api/v1/pack-registrations/01M97KMHSDBA5WC0BVDB6D1R69"}},"finishedAt":"2026-12-07T06:39:09.59137065Z","result":{"packId":"probe","descriptorPackId":"01M9PR0BE000000000000000A1","name":"probe","version":"0.0.1","level":"project","revision":"sha256:a27fbd39aaa87a014a241670f65ec148e6240474f733061e71ec282e35028e3f","_links":{"self":{"href":"/api/v1/packs/probe"},"artifacts":{"href":"/api/v1/packs/probe/artifacts{?kind}","templated":true},"presets":{"href":"/api/v1/packs/probe/presets"}},"diagnostics":[],"dryRun":true,"notices":{"activationsAffected":[],"floorAdded":[],"floorRemoved":[],"locksAdded":[{"kind":"agent_profile","artifactId":"generic-agent"}],"locksRemoved":[]},"outcome":"created","source":{"kind":"filesystem","path":"probe"}}}

```

### E24 register probe pack (real) and poll
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/pack-registrations/01M97KMTG6D5KTN63FFF776F6V | jq '{state, outcome:.result.outcome, revision:.result.revision, notices:.result.notices}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/json

{"state":"succeeded","outcome":"created","revision":"sha256:a27fbd39aaa87a014a241670f65ec148e6240474f733061e71ec282e35028e3f","notices":{"activationsAffected":[],"floorAdded":[],"floorRemoved":[],"locksAdded":[{"kind":"agent_profile","artifactId":"generic-agent"}],"locksRemoved":[]}}

```

### E25 pack references of PROBE_001: edge reason/when carried?
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/probe/artifacts/directive/PROBE_001/references | jq '[.items[]|del(._links,.holdingPack)]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:f1c87ace494cce02bbe428ff40bb82d9cd7dc4d1bc689b28798b1c95a91ec486
Content-Type: application/json

[{"reference":"foundation::directive:DIRECTIVE_045","relation":"refines","urn":"directive:DIRECTIVE_045"},{"reference":"foundation::procedure:land-changes-via-pull-request","relation":"requires","urn":"procedure:land-changes-via-pull-request"}]

```

### E26 pack relationships read? (GET not in contract)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/probe/relationships | jq '.'
HTTP/1.1 405 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"title":"Method Not Allowed","status":405}

```

### E27a create activation probe-a over probe pack, select PROBE_001 with cascade into directive,procedure
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"probe"}]} $B/activations/probe-a | jq '{revision}'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/probe-a
ETag: "sha256:f01ab30c2bfce2751758fabceccb41c4daeddf799d5938f1d0b2d8cadd37cd3c"
Content-Type: application/json

{"revision":"sha256:f01ab30c2bfce2751758fabceccb41c4daeddf799d5938f1d0b2d8cadd37cd3c"}

```

### E27b select PROBE_001 cascade directive,procedure depth 0
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: * -H Content-Type: application/json -d {"cascade":["directive","procedure"],"depth":0} $B/activations/probe-a/selections/directive/PROBE_001 | jq '{applied}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:99223df8692679dec8952d9199427d5e2dbe451a718688960647fafeab03b6a0"
Content-Type: application/json

{"applied":[{"kind":"directive","artifactId":"DIRECTIVE_045"},{"kind":"directive","artifactId":"PROBE_001"},{"kind":"procedure","artifactId":"land-changes-via-pull-request"},{"kind":"procedure","artifactId":"read-intent-before-high-risk-operation"}]}

```

### E28 effective graph under probe-a: edge reason/when?
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-a/graph | jq '{nodes:[.nodes[].urn], edges, edgeKeys:(.edges[0]|keys)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:f1c87ace494cce02bbe428ff40bb82d9cd7dc4d1bc689b28798b1c95a91ec486
ETag: "sha256:2aff6bbc91314854aeb3608885a928aa342da8ea5383c7753c1b14cfbc8a0ffc"
Content-Type: application/json

{"nodes":["agent_profile:generic-agent","directive:DIRECTIVE_045","directive:PROBE_001","procedure:land-changes-via-pull-request","procedure:read-intent-before-high-risk-operation"],"edges":[{"source":"directive:DIRECTIVE_045","relation":"requires","target":"procedure:land-changes-via-pull-request"},{"source":"directive:DIRECTIVE_045","relation":"requires","target":"procedure:read-intent-before-high-risk-operation"},{"source":"directive:PROBE_001","relation":"refines","target":"directive:DIRECTIVE_045"},{"source":"directive:PROBE_001","relation":"requires","target":"procedure:land-changes-via-pull-request"}],"edgeKeys":["relation","source","target"]}

```

### E29 dryRun registration of a pack whose edge targets an external URL (N4 probe)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/pack-registrations/01M97KN9DFMC6VYXZ647957SQB | jq '{state, problem}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/json

{"state":"refused","problem":{"title":"Validation failed","status":422,"code":"validation_failed","detail":"The pack cannot be registered: 2 fault(s), the first at directive.graph.yaml#/edges/2/target.","violations":[{"pointer":"directive.graph.yaml#/edges/2/target","code":"drg_schema_error","detail":"directive.graph.yaml: edge endpoint 'https://example.org/undertaking/GOVERNANCE.md' is not a URN"},{"pointer":"directive.graph.yaml#/edges/2/relation","code":"drg_schema_error","detail":"directive.graph.yaml: unknown relation 'implemented_by'"}]}}

```

### E30 decline with a reason: document refuses any reason member (N3 probe)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"foundation"}],"deactivated":{"directive":[{"id":"DIRECTIVE_044","reason":"We keep our own canonical-source rules in GOVERNANCE.md"}]}} $B/activations/probe-decline | jq '{status, code, violations}'
HTTP/1.1 422 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":422,"code":"activation_invalid","violations":[{"pointer":"/deactivated/directive/0","code":"unreadable_body","detail":"The body is not JSON of the request's schema at '/deactivated/directive/0'."}]}

```

### E31 exclusion write with a reason member (N3 probe)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: * -H Content-Type: application/json -d {"reason":"kept in GOVERNANCE.md"} $B/activations/probe-decline/exclusions/directive/DIRECTIVE_044 | jq '{status, code, violations}'
HTTP/1.1 422 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":422,"code":"activation_invalid","violations":[{"pointer":"/reason","code":"unknown_member","detail":"The body declares no member 'reason'."}]}

```

### E32 override by same id: effective item + layerOverrides (N2)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/artifacts/directive/SHARED_001 | jq '{packId, level, state, reason, gf:.governanceFingerprint}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:e607231f8ae80a1cff3eb76c0e13d617ff3e19f17b793c9c8acbba5fc6b2fee0
ETag: "sha256:e3cab22bf4d8f56065f08404267e960132c092ea2729103b17c0abb1b80332d5"
Content-Type: application/json

{"packId":"local","level":"project","state":"active","reason":"selected","gf":"sha256:fbdee0404b2a26085d9e0cdf0d8aece54aa066e9a13954584e9dafb1b5482dc2"}

```

### E33 graph.layerOverrides + skipped.overridden for probe-override
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/graph | jq '{gf:.governanceFingerprint, layerOverrides}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:e607231f8ae80a1cff3eb76c0e13d617ff3e19f17b793c9c8acbba5fc6b2fee0
ETag: "sha256:50938513afaea052409454490adccf8684c39bcf6afc5298a0e6851a08a20a2e"
Content-Type: application/json

{"gf":"sha256:fbdee0404b2a26085d9e0cdf0d8aece54aa066e9a13954584e9dafb1b5482dc2","layerOverrides":[{"artifact":"directive:SHARED_001","winner":{"packId":"local","level":"project"},"loser":{"packId":"shared","level":"org"}}]}

```

### E34 re-register the shared (overridden) pack with changed text, same version: registration notices
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/pack-registrations/01M97KPRKWAHMEPDVZ80BCWFVT | jq '{state, outcome:.result.outcome, notices:.result.notices, problem:.problem.detail}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/json

{"state":"refused","outcome":null,"notices":null,"problem":"The pack shared is stored at pack_version 1.0.0 with another revision; send a newer pack_version, or the content that is stored."}

```

### E35 after upstream change: overriding activation's effective item (ETag/fingerprint) 
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/artifacts/directive/SHARED_001 | jq '{packId, gf:.governanceFingerprint}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:e607231f8ae80a1cff3eb76c0e13d617ff3e19f17b793c9c8acbba5fc6b2fee0
ETag: "sha256:e3cab22bf4d8f56065f08404267e960132c092ea2729103b17c0abb1b80332d5"
Content-Type: application/json

{"packId":"local","gf":"sha256:fbdee0404b2a26085d9e0cdf0d8aece54aa066e9a13954584e9dafb1b5482dc2"}

```

### E36 after upstream change: skipped report (any change notice?)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/skipped | jq '{gf:.governanceFingerprint, overridden:.report.overridden, staleIds:.report.staleIds}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:e607231f8ae80a1cff3eb76c0e13d617ff3e19f17b793c9c8acbba5fc6b2fee0
ETag: "sha256:37cdb72ac08caf70a5c6a0a1dd39d04f53e64bd83d9e7803d6320d7abf6b83b1"
Content-Type: application/json

{"gf":"sha256:fbdee0404b2a26085d9e0cdf0d8aece54aa066e9a13954584e9dafb1b5482dc2","overridden":[],"staleIds":[]}

```

### E37 re-register shared at 1.1.0 with changed text of the overridden artifact: registration notices
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/pack-registrations/01M97KQ0969BC52SN7GSH1HKCN | jq '{state, outcome:.result.outcome, notices:.result.notices}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/json

{"state":"succeeded","outcome":"replaced","notices":{"activationsAffected":[],"floorAdded":[],"floorRemoved":[],"locksAdded":[],"locksRemoved":[]}}

```

### E38 overriding activation after upstream change: effective item
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/artifacts/directive/SHARED_001 | jq '{packId, gf:.governanceFingerprint}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:6add51bd9e3f8703d5ddbb46b0e95d95a30613f34adb30d299ecd2c26ba75470"
Content-Type: application/json

{"packId":"local","gf":"sha256:d5951d5f26e7b816ca11fbf7cb265bf2a80d1ba7f315b7f26cc0514675e60a6e"}

```

### E39 overriding activation after upstream change: skipped report
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override/skipped | jq '{gf:.governanceFingerprint, overridden:.report.overridden, staleIds:.report.staleIds, pinNotHeld:.report.pinNotHeld}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:9cd93d79e010ffc25ae53bea9a1d5a1277eaa3c7ecd336c6ca5604015d55e6d2"
Content-Type: application/json

{"gf":"sha256:d5951d5f26e7b816ca11fbf7cb265bf2a80d1ba7f315b7f26cc0514675e60a6e","overridden":[],"staleIds":[],"pinNotHeld":[]}

```

### E40 shared text now (pack read of the loser)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/shared/artifacts/directive/SHARED_001 | jq '.directive.intent'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:d31129c8e58a004502c9e42f3144a36834ee7d9a3e9a391ef752e28dd793f4ea"
Content-Type: application/json

"Confirm term readings before proceeding. Intent text version 1.0.0, now also requiring a written record of every confirmation.\n"

```

### E41 pin shared at 1.0.0 (no longer held): create activation
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared","version":"1.0.0"}],"selected":{"directive":["SHARED_001"]}} $B/activations/probe-pin | jq '{status, code, violations, revision}'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/probe-pin
ETag: "sha256:8d2b305c3119e8203f70fb85fcdd84a1438eab36761e1c47f47a76c65672f09d"
Content-Type: application/json

{"status":null,"code":null,"violations":null,"revision":"sha256:8d2b305c3119e8203f70fb85fcdd84a1438eab36761e1c47f47a76c65672f09d"}

```

### E42 pin shared at 1.1.0 (held)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared","version":"1.1.0"}],"selected":{"directive":["SHARED_001"]}} $B/activations/probe-pin | jq '{revision}'
HTTP/1.1 412 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"revision":null}

```

### E43 probe-pin skipped report (pin 1.0.0 after 1.1.0 replaced it)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-pin/skipped | jq '{pinNotHeld:.report.pinNotHeld}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:779183722b3e6030d2b56049474290e36b68e7a26c3764fcd7c464e22b9cdd95"
Content-Type: application/json

{"pinNotHeld":[]}

```

### E44 probe-pin packs read
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-pin/packs | jq '.'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:e83b2df6fe6ae034c312cac940eb63ec560d59301e2a0bbb3260987af8ca1777"
Content-Type: application/json

{"packs":[{"packId":"shared","descriptorPackId":"01M9SHARED0000000000000000","level":"org","name":"shared","version":"1.1.0","dependsOn":[],"_links":{"artifacts":{"href":"/api/v1/packs/shared/artifacts"}}},{"packId":"local","descriptorPackId":"01M9MCAA000000000000000000","level":"project","name":"local","version":"1.0.0","dependsOn":[{"descriptorPackId":"01M9SHARED0000000000000000","range":">=1.0.0","version":"1.1.0"}],"_links":{"artifacts":{"href":"/api/v1/packs/local/artifacts"}}}],"_links":{"self":{"href":"/api/v1/activations/probe-pin/packs"}}}

```

### E45 control: pin shared at a never-registered 9.9.9
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared","version":"9.9.9"}]} $B/activations/probe-pin2 | jq '{status, code, violations}'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/probe-pin2
ETag: "sha256:2331b74ddfc2293b9667e20c4b525a178de89912d9b8687538594ac7a7e9f334"
Content-Type: application/json

{"status":null,"code":null,"violations":null}

```

### E46 probe-pin effective item SHARED_001 text source (pinned 1.0.0, served?)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-pin/artifacts/directive/SHARED_001 | jq '{packId, gf:.governanceFingerprint}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:c50ff42506ef7f006a7016e1786dbec5d5a385b8e59b70a96205c33c2d04d2ed"
Content-Type: application/json

{"packId":"local","gf":"sha256:d5951d5f26e7b816ca11fbf7cb265bf2a80d1ba7f315b7f26cc0514675e60a6e"}

```

### E47 probe-pin2 (pin 9.9.9): skipped.pinNotHeld and stored config
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-pin2/skipped | jq '{pinNotHeld:.report.pinNotHeld}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:c9e1fecd22af25364c465ad09a9c93634d5277bf4a0872709e5d47033e1c56d6"
Content-Type: application/json

{"pinNotHeld":[]}

```

### E48 probe-pin2 stored document
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-pin2 | jq '.config'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:03ae82f1ef20940b3d14bb9969cc6c2fa573127af4e7f7b1f70d781bd737aa04"
Content-Type: application/json

{"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared"}]}

```

### E49 create with unheld pin 9.9.9: full answer without links
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-None-Match: * -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared","version":"9.9.9"}]} $B/activations/probe-pin3 | jq 'del(._links)'
HTTP/1.1 201 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Location: /api/v1/activations/probe-pin3
ETag: "sha256:2331b74ddfc2293b9667e20c4b525a178de89912d9b8687538594ac7a7e9f334"
Content-Type: application/json

{"activationId":"probe-pin3","revision":"sha256:2331b74ddfc2293b9667e20c4b525a178de89912d9b8687538594ac7a7e9f334","config":{"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared"}]},"droppedPins":[{"packId":"shared","version":"9.9.9"}]}

```

### E50 pack list kind=template (N9 probe)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts?kind=template | jq '{status, title, detail, n:(.items|length?)}'
HTTP/1.1 400 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":400,"title":"Bad Request","detail":"The query parameter kind is \"template\", which is not one of tactic, directive, styleguide, paradigm, toolguide, procedure, asset, skill, glossary, agent_profile, mission_type or routing_catalog.","n":0}

```

### E51 pack list kind=anti_pattern
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts?kind=anti_pattern | jq '{status, detail, n:(.items|length?)}'
HTTP/1.1 400 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":400,"detail":"The query parameter kind is \"anti_pattern\", which is not one of tactic, directive, styleguide, paradigm, toolguide, procedure, asset, skill, glossary, agent_profile, mission_type or routing_catalog.","n":0}

```

### E52 pack item anti_pattern/bare-sha-citation
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts/anti_pattern/bare-sha-citation | jq '{status, detail, keys:(keys)}'
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":404,"detail":"The service serves no artifact kind anti_pattern.","keys":["code","detail","status","title"]}

```

### E53 pack item template (writing)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts/template/meeting-discussion-notes | jq '{status, detail}'
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":404,"detail":"The service serves no artifact kind template."}

```

### E54 references of styleguide research-citation-discipline: anti_pattern targets and their links
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts/styleguide/research-citation-discipline/references | jq '[.items[]|select(.relation=="rejects")|{reference,relation,links:._links}]|.[0:2]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
Content-Type: application/json

[{"reference":"anti_pattern:bare-sha-citation","relation":"rejects","links":{}},{"reference":"anti_pattern:buried-contradiction","relation":"rejects","links":{}}]

```

### E55 select mission type software-dev with cascade (directive,tactic,procedure) depth 0
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: * -H Content-Type: application/json -d {"cascade":["directive","tactic","procedure","agent_profile"],"depth":0} $B/activations/probe-ctx/selections/mission_type/software-dev | jq '{n:(.applied|length), byKind:([.applied[].kind]|group_by(.)|map({(.[0]):length})|add)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:355aab6392314e24b15d343906fb7fc20bbed412e87557c4ef55ec3396530184"
Content-Type: application/json

{"n":94,"byKind":{"directive":21,"mission_type":1,"procedure":30,"tactic":42}}

```

### E56 action context: software-dev/implement (shape; does it carry text?)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-ctx/mission-types/software-dev/actions/implement/context | jq '{keys:keys, sample:(.|del(._links)|tostring|.[0:1500])}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:c9fa86ef3abd7c9c0d93c87573a3098813985eca4b80e8f133560f80a41c6ae8"
Content-Type: application/json

{"keys":["_links","action","activationId","artifacts","enhancements","governanceFingerprint","missionType","revision","skipped","tensions"],"sample":"{\"activationId\":\"probe-ctx\",\"revision\":\"sha256:355aab6392314e24b15d343906fb7fc20bbed412e87557c4ef55ec3396530184\",\"governanceFingerprint\":\"sha256:0187a83283ed87c79c3ff7570e80f94725da0c5c0543860ff15b78cfd28534b5\",\"missionType\":\"software-dev\",\"action\":\"implement\",\"artifacts\":[{\"kind\":\"directive\",\"artifactId\":\"DIRECTIVE_001\",\"packId\":\"foundation\",\"level\":\"built-in\",\"state\":\"active\",\"required\":false,\"policy\":\"open\",\"reason\":\"selected\",\"appliesThrough\":\"action\",\"_links\":{\"effective-artifact\":{\"href\":\"/api/v1/activations/probe-ctx/artifacts/directive/DIRECTIVE_001\"},\"artifact\":{\"href\":\"/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_001\"}}},{\"kind\":\"directive\",\"artifactId\":\"DIRECTIVE_010\",\"packId\":\"foundation\",\"level\":\"built-in\",\"state\":\"active\",\"required\":false,\"policy\":\"open\",\"reason\":\"selected\",\"appliesThrough\":\"action\",\"_links\":{\"effective-artifact\":{\"href\":\"/api/v1/activations/probe-ctx/artifacts/directive/DIRECTIVE_010\"},\"artifact\":{\"href\":\"/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_010\"}}},{\"kind\":\"directive\",\"artifactId\":\"DIRECTIVE_024\",\"packId\":\"foundation\",\"level\":\"built-in\",\"state\":\"active\",\"required\":false,\"policy\":\"open\",\"reason\":\"selected\",\"appliesThrough\":\"action\",\"_links\":{\"effective-artifact\":{\"href\":\"/api/v1/activations/probe-ctx/artifacts/directive/DIRECTIVE_024\"},\"artifact\":{\"href\":\"/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_024\"}}},{\"kind\":\"directive\",\"artifactId\":\"DIRECTIVE_025\",\"packId\":\"foundation\",\"level\":\"built-in\",\"state\":\"ac"}

```

### E57 N+1: text for an action context (71 artifacts) needs 71 further reads
```
$ C=$(curl -s -H "Authorization: Bearer $TOKEN" $B/activations/probe-ctx/mission-types/software-dev/actions/implement/context)
$ echo "$C" | jq "{nArtifacts:(.artifacts|length), byKind, appliesThrough, anyText}"
{"nArtifacts":71,"byKind":{"directive":18,"procedure":26,"tactic":27},"appliesThrough":{"action":61,"project":10},"anyText":false}
$ for h in $(echo "$C" | jq -r ".artifacts[]._links.artifact.href"); do curl -s -H "Authorization: Bearer $TOKEN" http://127.0.0.1:18093$h; done
followed 71 artifact links, 207952 bytes, 19880 ms (single run, loopback, JVM jar, after warm-up)
```

### E58 single-read latency (curl time_total, one sample each, warm)
```
0.265636s  $B/packs/foundation/artifacts/directive/DIRECTIVE_045
0.370975s  $B/activations/probe-ctx/artifacts/directive/DIRECTIVE_001
0.247410s  $B/activations/probe-ctx/mission-types/software-dev/actions/implement/context
0.160634s  $B/offering
0.106626s  $B/info
```

### E59 step prompt (text): software-dev/implement
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-ctx/mission-types/software-dev/actions/implement/prompt | jq '{keys:keys, prompt:((.prompt // .text // .body // "")|tostring|.[0:700])}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:756319a39b34c0a3e5a74ec23d02bf54d4d4230a3dcdb7db693a34ecc0b4f484"
Content-Type: application/json

{"keys":["_links","action","activationId","diagnostics","governanceFingerprint","missionType","prompt","promptPackId","revision","slots"],"prompt":"---\ndescription: Execute a work package implementation\n---\n# /spec-kitty.implement - Execute Work Package Implementation\n\n**Version**: 0.12.0+\n\n<!-- spdd:reasons-block:start -->\n<!-- spdd:reasons-block:end -->\n\n## Purpose\n\nExecute the implementation of a work package according to its prompt file.\nFollow test-first practice where it earns lasting value (DIRECTIVE_034), respect\nfile ownership boundaries, and apply safety guardrails for bulk operations.\n\n---\n\n## Working Directory\n\n**IMPORTANT**: Work in the checkout `spec-kitty agent action implement WPxx --agent <name>`\nprints: a lane worktree for lane topologies, or, for a `single_branch` mission, the write checkout\n(the repository root check"}

```

### E60 conditional effective list with If-None-Match (304)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -H If-None-Match: "sha256:a74e5a2ccb34b2c69a1fcd701cc539162559bd3cf8d7ba122d4d25dcfea9e12f" $B/activations/probe-ctx/artifacts?state=active
HTTP/1.1 304 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
ETag: "sha256:a74e5a2ccb34b2c69a1fcd701cc539162559bd3cf8d7ba122d4d25dcfea9e12f"


```

### E61 conditional action context with If-None-Match
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -H If-None-Match: "sha256:c9fa86ef3abd7c9c0d93c87573a3098813985eca4b80e8f133560f80a41c6ae8" $B/activations/probe-ctx/mission-types/software-dev/actions/implement/context
HTTP/1.1 304 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
ETag: "sha256:c9fa86ef3abd7c9c0d93c87573a3098813985eca4b80e8f133560f80a41c6ae8"


```

### E62 conditional pack artifact read with If-None-Match
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -H If-None-Match: "sha256:af4afb7f6e08e27a49f6e42a067ff99cf35e0bf3cddae611b1a342f3a5648bec" $B/packs/foundation/artifacts/directive/DIRECTIVE_045
HTTP/1.1 304 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:af4afb7f6e08e27a49f6e42a067ff99cf35e0bf3cddae611b1a342f3a5648bec"


```

### E63 stale If-Match on a selection write (412)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -X PUT -H If-Match: "sha256:0000000000000000000000000000000000000000000000000000000000000000" -H Content-Type: application/json -d {} $B/activations/probe-ctx/selections/directive/DIRECTIVE_045
HTTP/1.1 412 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Precondition Failed","status":412,"detail":"The activation 'probe-ctx' is not at the revision the request names; read it again."}

```

### E64 list activations (no such operation)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/activations
HTTP/1.1 405 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Method Not Allowed","status":405}

```

### E65 unknown activation
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/activations/does-not-exist
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Activation not found","status":404,"code":"activation_not_found","detail":"No activation is stored as 'does-not-exist'."}

```

### E66 pack document of built-in pack
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/packs/built-in/doc
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Pack not found","status":404,"code":"pack_not_found","detail":"Pack built-in is a built-in pack: it is read-only and has no registration summary."}

```

### E67 pack document of writing pack
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -H Accept: text/markdown $B/packs/writing/doc
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Pack not found","status":404,"code":"pack_not_found","detail":"Pack writing is a built-in pack: it is read-only and has no registration summary."}

```

### E68 getPack of a configured built-in pack
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/packs/writing
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Pack not found","status":404,"code":"pack_not_found","detail":"Pack writing is a built-in pack: it is read-only and has no registration summary."}

```

### E69 getPack of a registered pack (probe)
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/probe | jq 'del(._links)|tostring|.[0:600]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:a27fbd39aaa87a014a241670f65ec148e6240474f733061e71ec282e35028e3f"
Content-Type: application/json

"{\"packId\":\"probe\",\"descriptorPackId\":\"01M9PR0BE000000000000000A1\",\"name\":\"probe\",\"version\":\"0.0.1\",\"level\":\"project\",\"revision\":\"sha256:a27fbd39aaa87a014a241670f65ec148e6240474f733061e71ec282e35028e3f\"}"

```

### E70 pack document of registered pack (probe)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/packs/probe/doc
HTTP/1.1 404 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Content-Type: application/problem+json

{"title":"Pack document not found","status":404,"code":"pack_document_not_found","detail":"Pack probe holds no document (README.md)."}

```

### E71 profile selection for a role (implementer) under probe-ctx
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-ctx/roles/implementer/profile-selection | jq 'del(._links)|tostring|.[0:900]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:bc31904936dc31cf0141c754017d285d940fc265265ba6809ef4f710b1bdae95"
Content-Type: application/json

"{\"context\":{},\"candidates\":[{\"id\":\"generic-agent\",\"pack\":\"foundation\",\"fit\":\"fallback\",\"_links\":{\"effective-artifact\":{\"href\":\"/api/v1/activations/probe-ctx/artifacts/agent_profile/generic-agent\"}}}],\"tie\":false,\"role\":\"implementer\"}"

```

### E72 tensions under probe-ctx
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-ctx/tensions | jq '{keys:keys, n:((.tensions // .items // [])|length)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:71f3cf12d426a7819df7a44c4b70617445fa117e5dc12d07c7a2ed69665d6144"
Content-Type: application/json

{"keys":["_links","activationId","findings","governanceFingerprint","revision","tensions"],"n":6}

```

### E73 vocabulary taboos under probe-ctx
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-ctx/vocabulary/taboos | jq '{keys:keys, n:((.items // .taboos // [])|length)}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:34dc0c2f61746b6ccba0af23bc554fd8ddd7206424d3efe9e17f4b07356940eb"
Content-Type: application/json

{"keys":["_links","activationId","entries","governanceFingerprint","revision"],"n":0}

```

### E74 assets of writing pack
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts/asset | jq '[.items[]|{id:(.artifactId // .id), mediaType}]'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:929f248f422f155979de341545c5755704be241e702e76152ff183cda0d6d62f"
Content-Type: application/json

[{"id":"common-docs-structural-lint","mediaType":null},{"id":"common-docs-structural-lint-config","mediaType":null},{"id":"writing-audience-automation-agent","mediaType":null},{"id":"writing-audience-line-manager","mediaType":null},{"id":"writing-audience-nontech-educator","mediaType":null},{"id":"writing-audience-software-engineer","mediaType":null}]

```

### E75 asset payload (bytes, own media type)
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' $B/packs/writing/artifacts/asset/common-docs-structural-lint/payload
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
Charter-Source-Fingerprint: sha256:adbea68c3f02b7a6dfa7daaae8fff7182c5f315ab22654abb2de58135a07827f
ETag: "sha256:929f248f422f155979de341545c5755704be241e702e76152ff183cda0d6d62f"
Content-Type: text/x-python

"""Structural docs lint (FR-007/008/011) — successor to the retired ratchet.

The retired anti-sprawl ratchet (removed by PR #2855) mechanically checked
index *existence* and an absolute basename-uniqueness count. Both proved too
blunt: every section index is not curated (most are landing pages), 
```

### E76 OpenAPI document served by the instance
```
$ curl -s -i -H 'Authorization: Bearer $TOKEN' -H Accept: application/yaml $B/openapi.yaml
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Charter-Worktree: bc271f79db8928b0
ETag: "sha256:eba005383c7100a375797d02b6fbe20d6e9eadf3f7ad7dea028f6480a761968e"
Content-Type: application/yaml

openapi: 3.1.0
info:
  title: Charter API
  version: 0.2.0-SNAPSHOT
  summary: The charter of one project, its offering and its packs' artifacts.
  description: The contract of the charter service. This file holds the document header and the map from each path to the file that defines it; every defi
```

### E77 (restart, same config root) POST create with unheld pin 9.9.9
```
$ curl -s -H 'Authorization: Bearer $TOKEN' -X POST -H Content-Type: application/json -d {"schemaVersion":2,"packs":[{"packId":"local"},{"packId":"shared","version":"9.9.9"}]} $B/activations | jq '{status, code, violations}'
HTTP/1.1 422 
Charter-Contract-Version: 0.2.0-SNAPSHOT
Content-Type: application/problem+json

{"status":422,"code":"activation_invalid","violations":[{"pointer":"/packs/1/version","code":"version_not_held","detail":"The pack 'shared' is held at 1.1.0, not 9.9.9."}]}

```

### E78 (restart) activations survive restart? probe-override
```
$ curl -s -H 'Authorization: Bearer $TOKEN' $B/activations/probe-override | jq '{activationId, revision}'
HTTP/1.1 200 
Charter-Contract-Version: 0.2.0-SNAPSHOT
ETag: "sha256:101187ca674a32b359f6706b8da09cac3b92c6ab2b6ecdbac8fd11451417d1f7"
Content-Type: application/json

{"activationId":"probe-override","revision":"sha256:3f89b7724e8555028b937b1321ebf52186d0e2bb4c29f1dcf6db8d27512c9d1b"}

```
~~~

## `probe-packs/local/directive.graph.yaml`

~~~yaml
schema_version: '1.0'
generated_at: STATIC
generated_by: probe
nodes:
- urn: directive:SHARED_001
  kind: directive
  label: State your reading of a term and carry on
edges: []
~~~

## `probe-packs/local/pack.yaml`

~~~yaml
schema_version: '1.0'
pack_id: 01M9MCAA000000000000000000
pack_version: 1.0.0
name: local
pack_level: project
depends_on:
- pack_id: 01M9SHARED0000000000000000
  range: '>=1.0.0'
~~~

## `probe-packs/probe-ext/directive.graph.yaml`

~~~yaml
schema_version: '1.0'
generated_at: STATIC
generated_by: probe
nodes:
- urn: directive:PROBE_001
  kind: directive
  label: Land changes through pull requests (narrowed)
edges:
- source: directive:PROBE_001
  target: foundation::directive:DIRECTIVE_045
  relation: refines
  when: changes to the default branch
  reason: Narrows DIRECTIVE_045 to its PR-landing provision only; the read-intent and consolidate provisions are not adopted.
- source: directive:PROBE_001
  target: foundation::procedure:land-changes-via-pull-request
  relation: requires
  reason: Probe edge reason that a reader should see.
- source: directive:PROBE_001
  target: https://example.org/undertaking/GOVERNANCE.md
  relation: implemented_by
  reason: The merge-authority provision is defined outside Charter.
~~~

## `probe-packs/probe-ext/pack.yaml`

~~~yaml
schema_version: '1.0'
pack_id: 01M9PR0BE000000000000000A2
pack_version: 0.0.1
name: probe-ext
pack_level: project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3
  range: ==3.8.0
~~~

## `probe-packs/probe/directive.graph.yaml`

~~~yaml
schema_version: '1.0'
generated_at: STATIC
generated_by: probe
nodes:
- urn: directive:PROBE_001
  kind: directive
  label: Land changes through pull requests (narrowed)
edges:
- source: directive:PROBE_001
  target: foundation::directive:DIRECTIVE_045
  relation: refines
  when: changes to the default branch
  reason: Narrows DIRECTIVE_045 to its PR-landing provision only; the read-intent and consolidate provisions are not adopted.
- source: directive:PROBE_001
  target: foundation::procedure:land-changes-via-pull-request
  relation: requires
  reason: Probe edge reason that a reader should see.
~~~

## `probe-packs/probe/pack.yaml`

~~~yaml
schema_version: '1.0'
pack_id: 01M9PR0BE000000000000000A1
pack_version: 0.0.1
name: probe
pack_level: project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3
  range: ==3.8.0
~~~

## `probe-packs/shared/directive.graph.yaml`

~~~yaml
schema_version: '1.0'
generated_at: STATIC
generated_by: probe
nodes:
- urn: directive:SHARED_001
  kind: directive
  label: Confirm term readings before proceeding
edges: []
~~~

## `probe-packs/shared/pack.yaml`

~~~yaml
schema_version: '1.0'
pack_id: 01M9SHARED0000000000000000
pack_version: 1.1.0
name: shared
pack_level: org
depends_on: []
~~~

## `probe-packs/local/directives/shared-001.directive.yaml`

~~~yaml
id: SHARED_001
schema_version: '1.0'
title: State your reading of a term and carry on
intent: |
  State your reading of a term and carry on. Intent text version 1.0.0.
enforcement: required
scope: |
  Applies to every change.
~~~

## `probe-packs/probe-ext/directives/probe-001.directive.yaml`

~~~yaml
id: PROBE_001
schema_version: '1.0'
title: Land changes through pull requests (narrowed)
intent: |
  Probe: a local narrowing of DIRECTIVE_045 that keeps only the pull-request landing provision. The maintainer allocation that authorises merges is defined in the undertaking's own GOVERNANCE.md, outside Charter.
enforcement: required
scope: |
  Applies to changes to the default branch of this undertaking.
~~~

## `probe-packs/probe/directives/probe-001.directive.yaml`

~~~yaml
id: PROBE_001
schema_version: '1.0'
title: Land changes through pull requests (narrowed)
intent: |
  Probe: a local narrowing of DIRECTIVE_045 that keeps only the pull-request landing provision. The maintainer allocation that authorises merges is defined in the undertaking's own GOVERNANCE.md, outside Charter.
enforcement: required
scope: |
  Applies to changes to the default branch of this undertaking.
~~~

## `probe-packs/shared/directives/shared-001.directive.yaml`

~~~yaml
id: SHARED_001
schema_version: '1.0'
title: Confirm term readings before proceeding
intent: |
  Confirm term readings before proceeding. Intent text version 1.0.0, now also requiring a written record of every confirmation.
enforcement: required
scope: |
  Applies to every change.
~~~
