---
okf_version: "0.2"
title: "E4 §10 evidence: five-pack composition run"
description: Transcripts of the five-pack composition and test-first reach probes, run on a local Charter build at 914d0e6 with open-packs 8cdc2ea.
doc_status: draft
updated: 2026-12-12T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/engineering-notes/e4-knowledge-composition-2026-12-12
audience:
  - profile: charter-service-contributor
    guidance_text: The raw answers behind the findings note; each block is one request and the start of its answer.
---

# E4 §10 evidence: five-pack composition run

<!-- cspell:disable -->

**Run.** 2026-12-12, by the E4 session.

- **Service.** Charter `main` @ `914d0e6`, built locally with `./gradlew :deployable:bootJar -x test`. The jar's
  sha256 starts with `42c11744d318fb8f`, the same prefix First Light A3 recorded at `80f820fa`.
- **Instance.** Run on 127.0.0.1:18741 with a scratch configuration root, its own worktree token and
  `charter.registration.enabled=true`. It was stopped after the run.
- **Packs.** `foundation`, `java`, `writing`, `refactoring` and `testing` from spec-kitty-open-packs `main` @
  `8cdc2ea` (Charter pins `1692a3b` for its own gates), plus the adopter pack `book-org` written for this run.
- **Script.** The script is reproduced at the end, with the token and host elided. Answers longer than about 2 KB are
  cut, marked by the closing brace missing. The counts quoted in the note were taken from full answers.

## The adopter pack `book-org`

```yaml
schema_version: '1.0'
pack_id: 01M8B00KQRGANZAT10N0000001
pack_version: 1.0.0
parent_pack: null
name: book-org
pack_level: org
depends_on:
  - { pack_id: 01M75HSYR9S9KPA372PHGT0EX3, range: ">=3.8,<4" }
  - { pack_id: 01M75PCTK534T6D38GECDYXYG0, range: ">=2.0,<3" }
  - { pack_id: 01M75HSYS69RYRFPB4WCC5AC9D, range: ">=3.8,<4" }
  - { pack_id: 01M75PCTD0V3AFZA9EAXDJ894D, range: ">=3.8,<4" }
  - { pack_id: 01M75PCTC6HS38NX8HJGT26VTP, range: ">=3.8,<4" }
```

```yaml
schema_version: '1.0'
id: migration-craft
name: Migration Craft
summary: |
  How this organisation migrates and teaches the migration of legacy systems. Behaviour is the contract; structure is
  free to change. Expectations are established before work, whatever the medium.
principles:
  - name: Behaviour is the contract
    description: A migration is correct when observable behaviour is preserved; source structure may change freely.
  - name: Establish expectations early
    description: State what good looks like before producing it; for code that is a test, for prose it is editorial criteria.
---
id: BOOK_001
schema_version: '1.0'
title: Demonstrate behavioural equivalence
intent: |
  Each migrated listing demonstrably behaves as the COBOL it replaces, for the inputs the chapter discusses. How the
  evidence is produced is the implementer's choice.
enforcement: required
```

## Transcript 1: steps S0 to S8

```text

### S0 offering composes the six packs
$ GET /offering  
HTTP/1.1 200 
{
 "packs": [
  {
   "packId": "foundation",
   "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
   "level": "built-in",
   "name": "foundation",
   "version": "3.10.2",
   "dependsOn": [],
   "_links": {
    "artifacts": {
     "href": "/api/v1/packs/foundation/artifacts"
    }
   }
  },
  {
   "packId": "testing",
   "descriptorPackId": "01M75PCTC6HS38NX8HJGT26VTP",
   "level": "built-in",
   "name": "testing",
   "version": "3.10.2",
   "dependsOn": [
    {
     "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
     "range": "==3.10.2",
     "version": "3.10.2"
    }
   ],
   "_links": {
    "artifacts": {
     "href": "/api/v1/packs/testing/artifacts"
    }
   }
  },
  {
   "packId": "refactoring",
   "descriptorPackId": "01M75PCTD0V3AFZA9EAXDJ894D",
   "level": "built-in",
   "name": "refactoring",
   "version": "3.10.2",
   "dependsOn": [
    {
     "descriptorPackId": "01M75HSYR9

### S1 adopter edge: own paradigm requires a publisher directive (cross-pack)
$ PUT /packs/book-org/relationships {"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires","rationale":"Behaviour is the contract: black-box tests are how equivalence is shown."} [If-Match: "sha256:3e61a1e25852a6e253aba44b72b2efd8de1af3ef51c2300afca4fff6fdcab811"]
HTTP/1.1 201 
ETag: "sha256:62368d24b1ce66031e9b51bc4d090d3b095b016fd39ca54c0640ffc217cb381f"
{
 "relationship": {
  "from": "paradigm:migration-craft",
  "to": "foundation::directive:DIRECTIVE_036",
  "type": "requires",
  "rationale": "Behaviour is the contract: black-box tests are how equivalence is shown.",
  "when": null
 },
 "_links": {
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts"
  }
 }
}

### S2 adopter edge: own paradigm suggests a writing directive
$ PUT /packs/book-org/relationships {"from":"paradigm:migration-craft","to":"writing::directive:DIRECTIVE_047","type":"suggests","when":"writing the chapter prose","rationale":"Establish expectations early: for prose, the audience is the expectation."} [If-Match: "sha256:62368d24b1ce66031e9b51bc4d090d3b095b016fd39ca54c0640ffc217cb381f"]
HTTP/1.1 201 
ETag: "sha256:7f7b48eab975bc1d02e10b5850871bf7262f367efd19fd01cce92fcf9462d7d6"
{
 "relationship": {
  "from": "paradigm:migration-craft",
  "to": "writing::directive:DIRECTIVE_047",
  "type": "suggests",
  "rationale": "Establish expectations early: for prose, the audience is the expectation.",
  "when": "writing the chapter prose"
 },
 "_links": {
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts"
  }
 }
}

### S3 adopter edge: own paradigm rejects a refactoring anti-pattern
$ PUT /packs/book-org/relationships {"from":"paradigm:migration-craft","to":"refactoring::anti_pattern:big-bang-rewrite","type":"rejects","rationale":"A migration chapter shows incremental, verifiable steps."} [If-Match: "sha256:7f7b48eab975bc1d02e10b5850871bf7262f367efd19fd01cce92fcf9462d7d6"]
HTTP/1.1 422 
{
 "title": "Validation failed",
 "status": 422,
 "code": "validation_failed",
 "detail": "The write is refused: the pack it would leave does not revalidate, 1 fault(s), the first at registered.graph.yaml#/nodes/3.",
 "violations": [
  {
   "pointer": "registered.graph.yaml#/nodes/3",
   "code": "drg_schema_error",
   "detail": "registered.graph.yaml: anti_pattern:big-bang-rewrite is declared with no file; an anti-pattern is held by anti_patterns/big-bang-rewrite.anti-pattern.yaml in the same pack"
  }
 ]
}

### S4 adopter edge: own outcome directive refines the publisher's test-first directive
$ PUT /packs/book-org/relationships {"from":"directive:BOOK_001","to":"foundation::directive:DIRECTIVE_034","type":"refines","rationale":"For migrated listings the outcome (equivalence) is what binds; test-first is one way to show it."} [If-Match: "sha256:7f7b48eab975bc1d02e10b5850871bf7262f367efd19fd01cce92fcf9462d7d6"]
HTTP/1.1 201 
ETag: "sha256:1770c09bf76475f398584a0c4bc59f48684938a410c2557989629f51f7c33fab"
{
 "relationship": {
  "from": "directive:BOOK_001",
  "to": "foundation::directive:DIRECTIVE_034",
  "type": "refines",
  "rationale": "For migrated listings the outcome (equivalence) is what binds; test-first is one way to show it.",
  "when": null
 },
 "_links": {
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts"
  }
 }
}

### S5 adopter edge between two publishers' artifacts it does not hold (structural): expected refused
$ PUT /packs/book-org/relationships {"from":"foundation::directive:DIRECTIVE_034","to":"java::styleguide:java-conventions","type":"requires"} [If-Match: "sha256:1770c09bf76475f398584a0c4bc59f48684938a410c2557989629f51f7c33fab"]
HTTP/1.1 422 
{
 "title": "Validation failed",
 "status": 422,
 "code": "validation_failed",
 "detail": "a registered relationship is authored from an artifact of the pack, so its source is not pack-qualified: foundation::directive:DIRECTIVE_034"
}
$ PUT /packs/book-org/relationships {"from":"directive:DIRECTIVE_034","to":"java::styleguide:java-conventions","type":"requires"} [If-Match: "sha256:1770c09bf76475f398584a0c4bc59f48684938a410c2557989629f51f7c33fab"]
HTTP/1.1 409 
{
 "title": "Registration conflict",
 "status": 409,
 "code": "registration_conflict",
 "detail": "Relationship from directive:DIRECTIVE_034 does not resolve within pack book-org."
}

### S6 adopter tension between two publishers' artifacts it does not hold: allowed
$ PUT /packs/book-org/relationships {"from":"foundation::directive:DIRECTIVE_034","to":"writing::directive:DIRECTIVE_047","type":"tension","rationale":"Test-first suits code; for prose the expectation is editorial criteria, not a unit test."} [If-Match: "sha256:1770c09bf76475f398584a0c4bc59f48684938a410c2557989629f51f7c33fab"]
HTTP/1.1 201 
ETag: "sha256:4c9329cfc14ef32bff0cf0e9761ca08cc376f0bb87ba314d0be933682e4bffad"
{
 "relationship": {
  "from": "foundation::directive:DIRECTIVE_034",
  "to": "writing::directive:DIRECTIVE_047",
  "type": "tension",
  "rationale": "Test-first suits code; for prose the expectation is editorial criteria, not a unit test.",
  "when": null
 },
 "_links": {
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts"
  }
 }
}

### S7 revision: re-register S1 with a new rationale (same slot)
$ PUT /packs/book-org/relationships {"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires","rationale":"Revised: black-box tests at the program boundary show equivalence."} [If-Match: "sha256:4c9329cfc14ef32bff0cf0e9761ca08cc376f0bb87ba314d0be933682e4bffad"]
HTTP/1.1 200 
ETag: "sha256:16c18a419a86b02755aabded6d30713b1e371157c5f57bf5c632087f0c5d200f"
{
 "relationship": {
  "from": "paradigm:migration-craft",
  "to": "foundation::directive:DIRECTIVE_036",
  "type": "requires",
  "rationale": "Revised: black-box tests at the program boundary show equivalence.",
  "when": null
 },
 "_links": {
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts"
  }
 }
}

### S8 stale precondition
$ PUT /packs/book-org/relationships {"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires"} [If-Match: "sha256:4c9329cfc14ef32bff0cf0e9761ca08cc376f0bb87ba314d0be933682e4bffad"]
HTTP/1.1 412 
{
 "title": "Precondition Failed",
 "status": 412,
 "detail": "The If-Match precondition is stale; read the pack again."
}

```

## Transcript 2: steps S9 to S16

```text

### S9 activation rooted at the adopter pack
$ PUT /activations/book {"schemaVersion":2,"packs":[{"packId":"book-org"}]} [If-None-Match: *]
HTTP/1.1 201 
ETag: "sha256:8eb3988371d4d6ea7e73e56db777a6b354a854aaca58db7dcb360d8784471ac7"
{
 "activationId": "book",
 "revision": "sha256:8eb3988371d4d6ea7e73e56db777a6b354a854aaca58db7dcb360d8784471ac7",
 "config": {
  "schemaVersion": 2,
  "packs": [
   {
    "packId": "book-org"
   }
  ]
 },
 "_links": {
  "self": {
   "href": "/api/v1/activations/book"
  },
  "artifacts": {
   "href": "/api/v1/activations/book/artifacts{?kind,state}",
   "templated": true
  },
  "offering": {
   "href": "/api/v1/offering"
  },
  "edit": {
   "href": "/api/v1/activations/book",
   "method": "PUT"
  },
  "delete": {
   "href": "/api/v1/activations/book",
   "method": "DELETE"
  },
  "select": {
   "href": "/api/v1/activations/book/selections/{kind}/{artifactId}",
   "method": "PUT",
   "templated": true
  },
  "exclude": {
   "href": "/api/v1/activations/book/exclusions/{kind}/{artifactId}",
   "method": "PUT",
   "templated": true
  },
  "apply-preset": {
   "href": "/api/v1/activations/book/presets/{presetId}",
   "method": "PUT",
   "templated": true
  },
  "packs": {
   "href": "/api/v1/activations/book/packs"
  },
  "graph": {
   "href": "/api/v1/activations/book/graph"
  },
  "skipped": {
   "href": "/api/v1/activations/book/skipped"
  },
  "tensions": {
   "href": "/api/v1/acti
$ GET /activations/book/packs  
HTTP/1.1 200 
ETag: "sha256:e8e05243a1c0046bf38f9e93746f99d6e25e564df3003ed3b2bf751a6099eb08"
{
 "packs": [
  {
   "packId": "foundation",
   "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
   "level": "built-in",
   "name": "foundation",
   "version": "3.10.2",
   "dependsOn": [],
   "_links": {
    "artifacts": {
     "href": "/api/v1/packs/foundation/artifacts"
    }
   }
  },
  {
   "packId": "testing",
   "descriptorPackId": "01M75PCTC6HS38NX8HJGT26VTP",
   "level": "built-in",
   "name": "testing",
   "version": "3.10.2",
   "dependsOn": [
    {
     "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
     "range": "==3.10.2",
     "version": "3.10.2"
    }
   ],
   "_links": {
    "artifacts": {
     "href": "/api/v1/packs/testing/artifacts"
    }
   }
  },
  {
   "packId": "refactoring",
   "descriptorPackId": "01M75PCTD0V3AFZA9EAXDJ894D",
   "level": "built-in",
   "name": "refactoring",
   "version": "3.10.2",
   "dependsOn": [
    {
     "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
     "range": "==3.10.2",
     "version": "3.10.2"
    },
    {
     "descriptorPackId": "01M75PCTC6HS38NX8HJGT26VTP",
     "range": "==3.10.2",
     "version": "3.10.2"
    }
   ],
   "_links": {
    "artifacts": {
     "href": "/api/v1/packs/refactoring/artifacts"
    }
   }
  },
  {
   "packId": "writing",
   "descriptorPackId": "01M75HSYS69RYRFPB4WCC5AC9D",
   "level": "built-in",
   "name": "writing",
   "version": "3.10.2",
   "dependsOn": [
    {
     "descriptorPackId": "01M75HSYR9S9KPA372PHGT0EX3",
     "range": "==3.10.2",
     "version": "3.10.2"
    }
   ],
   "_

### S10 select the adopter paradigm: what does the cascade bring in?
$ PUT /activations/book/selections/paradigm/migration-craft {"cascade":["all"]} [If-Match: "sha256:efb0fc7448b2304a25bff70c473249000ff4d538b6483295191d05ceaa8a3fb6"]
HTTP/1.1 200 
ETag: "sha256:b9b6ce242ac12c745ab1f74fcffd3841b53e8331fd8572467c6c9c58e31edc0b"
{
 "revision": "sha256:b9b6ce242ac12c745ab1f74fcffd3841b53e8331fd8572467c6c9c58e31edc0b",
 "applied": [
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_001"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_003"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_010"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_025"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_030"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_031"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_034"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_036"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_037"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_040"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_041"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_042"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_043"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_045"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_047"
  },
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_054"
  },
  {
   "kind": "directive",
   "artifactId": "DISCIPLINED_REFACTORING"
  },
  {
   "kind": "directive",
   "artifactId": "RED_MAIN_RELEASE_DISCIPLINE"
  },
  {
   "kind": "directive",
   "artifactId": "USE_MUTATION_TESTING_TO_VALIDATE_TEST_QUALITY"
  },
  {
   "kind": "paradigm",
   "artifactId": "migration-craft"
  },
  {
   "kind": "paradigm",
   "artifactId": "tests-as-scaffold-not-friction"
  },
  {
   "kind": "procedure",
   "artifactId": "adversarial-squad-deployment"
  },
  {
   "kind": "procedure",
   "artifactId": "audience-oriented-drafting"
  },
  {
   "kind": "procedure",
   "artifactId": "black-box-integration-test-design"
  },
  {
   "kind": "procedure",
   "artifactId": "bounded-context-alignment"
  },
  {
   "kind": "procedure",
   "artifactId": "common-docs-page-authoring"
  },
  {
   "kind": "procedure",
   "artifactId": "component-boundary-definition"
  },
  {
   "kind": "procedure",
   "artifactId": "decision-record-keeping"
  },
  {
   "kind": "procedure",
   "artifactId": "declare-page-audience"
  },
  {
   "kind": "procedure",
   "artifactId": "defect-class-construction-gate"
  },
  {
   "kind": "procedure",
   "artifactId": "development-assist-test-cleanup"
  },
  {
   "kind": "procedure",
   "artifactId": "disciplined-refactoring-cycle"
  },
  {
   "kind": "procedure",
   "artifactId": "example

### S11 select the adopter outcome directive
$ PUT /activations/book/selections/directive/BOOK_001 {"cascade":["all"]} [If-Match: "sha256:ab9b28ffbe63d89c8294b02f156bfece118ae5e0166acdf0295f14059dec4cb6"]
HTTP/1.1 200 
ETag: "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc"
{
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "applied": [
  {
   "kind": "directive",
   "artifactId": "BOOK_001"
  }
 ],
 "cleared": [],
 "skipped": {
  "skippedByScope": [],
  "skippedDeactivated": [],
  "unreachedBehindDeactivated": [],
  "skippedShared": [],
  "staleIds": [],
  "denyNotApplied": [],
  "languageFiltered": [],
  "overridden": [],
  "missionTypeNotInForce": [],
  "overrideNotApplied": [],
  "enhancedTargetNotInForce": [],
  "pinNotHeld": [],
  "requiredNotHeld": [],
  "requiredNotInForce": []
 },
 "droppedPins": [],
 "warnings": [],
 "_links": {
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}

### S12 effective reads: does traversal confer force or requirement?
$ GET /activations/book/artifacts/directive/DIRECTIVE_036  
HTTP/1.1 200 
ETag: "sha256:33cdef97c8bededf70bf1f0c0e2847bf62051341dd7691745490f9eb95e5f6a4"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "directive",
 "artifactId": "DIRECTIVE_036",
 "packId": "foundation",
 "level": "built-in",
 "state": "active",
 "required": false,
 "policy": "open",
 "reason": "selected",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_036"
  },
  "artifact": {
   "href": "/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_036"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}
$ GET /activations/book/artifacts/directive/DIRECTIVE_034  
HTTP/1.1 200 
ETag: "sha256:a7ef5fbac04ff9699c0abdaf9116feccda374b6041fd326a40a3f4ab6335dabe"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "directive",
 "artifactId": "DIRECTIVE_034",
 "packId": "foundation",
 "level": "built-in",
 "state": "active",
 "required": false,
 "policy": "open",
 "reason": "selected",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_034"
  },
  "artifact": {
   "href": "/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_034"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}
$ GET /activations/book/artifacts/directive/DIRECTIVE_047  
HTTP/1.1 200 
ETag: "sha256:699d96245fcfca37b028cf81c84654daa688af0cdda296db7e573ccc61d29152"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "directive",
 "artifactId": "DIRECTIVE_047",
 "packId": "writing",
 "level": "built-in",
 "state": "active",
 "required": false,
 "policy": "open",
 "reason": "selected",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_047"
  },
  "artifact": {
   "href": "/api/v1/packs/writing/artifacts/directive/DIRECTIVE_047"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}
$ GET /activations/book/artifacts/directive/BOOK_001  
HTTP/1.1 200 
ETag: "sha256:cad738415d2de96afa7acb72e45d3bc6d9425d2eb7965a8f6732f548a10c3117"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "directive",
 "artifactId": "BOOK_001",
 "packId": "book-org",
 "level": "org",
 "state": "active",
 "required": false,
 "policy": "open",
 "reason": "selected",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/directive/BOOK_001"
  },
  "artifact": {
   "href": "/api/v1/packs/book-org/artifacts/directive/BOOK_001"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}
$ GET /activations/book/artifacts/paradigm/migration-craft  
HTTP/1.1 200 
ETag: "sha256:498d18c19d909b3e761a34fa3b13695da0e094263cd2bccbe7dffe228e18282a"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "paradigm",
 "artifactId": "migration-craft",
 "packId": "book-org",
 "level": "org",
 "state": "active",
 "required": false,
 "policy": "open",
 "reason": "selected",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/paradigm/migration-craft"
  },
  "artifact": {
   "href": "/api/v1/packs/book-org/artifacts/paradigm/migration-craft"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}

### S13 effective graph: edges and their provenance
$ GET /activations/book/graph  
HTTP/1.1 200 
ETag: "sha256:9f4ca512b64e1f21811bf7a55d0aacd8d826d9a5e7abe55a99376640f127f107"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "nodes": [
  {
   "urn": "agent_profile:generic-agent",
   "kind": "agent_profile",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/agent_profile/generic-agent"
    }
   }
  },
  {
   "urn": "directive:BOOK_001",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/BOOK_001"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_001",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_001"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_003",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_003"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_010",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_010"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_025",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_025"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_030",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_030"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_031",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_031"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_034",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_034"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_036",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_036"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_037",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_037"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_040",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_040"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_041",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_041"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_042",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_042"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_043",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_043"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_045",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_045"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_047",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_047"
    }
   }
  },
  {
   "urn": "directive:DIRECTIVE_054",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_054"
    }
   }
  },
  {
   "urn": "directive:DISCIPLINED_REFACTORING",
   "kind": "directive",
   "_links": {
    "effective-artifact": {
     "href": "/api/v1/activations/book/artifacts/directive/DISCIPLINED_REFACTORING"
    

### S14 tensions in force
$ GET /activations/book/tensions  
HTTP/1.1 200 
ETag: "sha256:87ee535ba8e02d19fb3860b919a9cef2a1a0e6a27d4f474e44c0211c99df14ce"
{
 "activationId": "book",
 "revision": "sha256:59175a647581a21d73c285d29716ef59910a3391edef7b0e97b1ff99713e9efc",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "tensions": [
  {
   "source": "directive:DIRECTIVE_025",
   "target": "tactic:change-apply-smallest-viable-diff",
   "reconciledBy": [],
   "reason": "The Boy Scout Rule encourages leaving touched code better than found, which can justify changes beyond the smallest viable diff the tactic prescribes. Both remain valid, co-activatable rules -- apply smallest-viable-diff discipline for goal delivery, and fold in only the touched-area fixes Boy Scout Rule requires, deferring broader opportunistic improvement to an explicit task. See directive:RECONCILE_CHANGE_SCOPE_TENSIONS."
  },
  {
   "source": "directive:DIRECTIVE_034",
   "target": "directive:DIRECTIVE_047",
   "reconciledBy": [],
   "reason": "Test-first suits code; for prose the expectation is editorial criteria, not a unit test."
  },
  {
   "source": "procedure:failing-test-triage",
   "target": "procedure:read-intent-before-high-risk-operation",
   "reconciledBy": [],
   "reason": "Failing-test triage deletes a patchwork test on its verdict alone, while the intent check treats deleting a test as a high-risk operation that needs explicitly confirmed intent."
  }
 ],
 "findings": [
  {
   "code": "unreconciled_tension",
   "source": "directive:DIRECTIVE_025",
   "target": "tactic:change-apply-smallest-viable-diff",
   "resolutions": [
    "reconcile",
    "deactivate_one_side"
   ],
   "_links": {
    "effective-source": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_025"
    },
    "effective-target": {
     "href": "/api/v1/activations/book/artifacts/tactic/change-apply-smallest-viable-diff"
    },
    "exclude-source": {
     "href": "/api/v1/activations/book/exclusions/directive/DIRECTIVE_025",
     "method": "PUT"
    },
    "exclude-target": {
     "href": "/api/v1/activations/book/exclusions/tactic/change-apply-smallest-viable-diff",
     "method": "PUT"
    }
   }
  },
  {
   "code": "unreconciled_tension",
   "source": "directive:DIRECTIVE_034",
   "target": "directive:DIRECTIVE_047",
   "resolutions": [
    "reconcile",
    "deactivate_one_side"
   ],
   "_links": {
    "effective-source": {
     "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_034"
    },
    "effective-target": {
     "href": "/api/v1/activations/book/artifacts/directive

### S15 decline the procedural directive while keeping the outcome directive
$ PUT /activations/book/exclusions/directive/DIRECTIVE_034 {} [If-Match: "sha256:1ee5252e4ba8110c1de2ef8da2176c2a5139356af31315a8f0e74b162c558c23"]
HTTP/1.1 200 
ETag: "sha256:8edda58404cf6326ef69d87fac4eab4bdb8f88c513a5daee94e5f4abf56e71d9"
{
 "revision": "sha256:8edda58404cf6326ef69d87fac4eab4bdb8f88c513a5daee94e5f4abf56e71d9",
 "applied": [
  {
   "kind": "directive",
   "artifactId": "DIRECTIVE_034"
  }
 ],
 "cleared": [],
 "skipped": {
  "skippedByScope": [],
  "skippedDeactivated": [],
  "unreachedBehindDeactivated": [],
  "skippedShared": [],
  "staleIds": [],
  "denyNotApplied": [],
  "languageFiltered": [],
  "overridden": [],
  "missionTypeNotInForce": [],
  "overrideNotApplied": [],
  "enhancedTargetNotInForce": [],
  "pinNotHeld": [],
  "requiredNotHeld": [],
  "requiredNotInForce": []
 },
 "droppedPins": [],
 "warnings": [],
 "_links": {
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}
$ GET /activations/book/artifacts/directive/DIRECTIVE_034  
HTTP/1.1 200 
ETag: "sha256:0cd7ba01f85c2363b8287386720de297551d92842d5faa6af1cb7f81d0f98afe"
{
 "activationId": "book",
 "revision": "sha256:8edda58404cf6326ef69d87fac4eab4bdb8f88c513a5daee94e5f4abf56e71d9",
 "governanceFingerprint": "sha256:3880edc065fd778ea70fdaa0b22228db26a743201fc2ec2e1ad10191266d1346",
 "kind": "directive",
 "artifactId": "DIRECTIVE_034",
 "packId": "foundation",
 "level": "built-in",
 "state": "excluded",
 "required": false,
 "policy": "open",
 "reason": "deactivated",
 "_links": {
  "self": {
   "href": "/api/v1/activations/book/artifacts/directive/DIRECTIVE_034"
  },
  "artifact": {
   "href": "/api/v1/packs/foundation/artifacts/directive/DIRECTIVE_034"
  },
  "up": {
   "href": "/api/v1/activations/book"
  }
 }
}

### S16 the adopter pack's document: where its edges are held
$ GET /packs/book-org  
HTTP/1.1 200 
ETag: "sha256:16c18a419a86b02755aabded6d30713b1e371157c5f57bf5c632087f0c5d200f"
{
 "packId": "book-org",
 "descriptorPackId": "01M8B00KQRGANZAT10N0000001",
 "name": "book-org",
 "version": "1.0.0",
 "level": "org",
 "revision": "sha256:16c18a419a86b02755aabded6d30713b1e371157c5f57bf5c632087f0c5d200f",
 "_links": {
  "self": {
   "href": "/api/v1/packs/book-org"
  },
  "artifacts": {
   "href": "/api/v1/packs/book-org/artifacts{?kind}",
   "templated": true
  },
  "presets": {
   "href": "/api/v1/packs/book-org/presets"
  }
 }
}
```

## Probes

```text
# cascade reach of one adopter paradigm with two adopter edges (fresh activations rooted at book-org)
PUT selections/paradigm/migration-craft {"cascade":["all"]}            -> applied 125 {directive 19, paradigm 2, procedure 30, styleguide 8, tactic 63, toolguide 3}
PUT selections/paradigm/migration-craft {"cascade":["all"],"depth":0}  -> applied 16  {directive 5, paradigm 2, procedure 7, styleguide 1, tactic 1}

# test-first reach: activation tdd rooted at writing and testing; mission types documentation and software-dev selected with cascade all
GET mission-types/documentation/actions/generate/context -> 70 artifacts {project 53, action 14, mission_type 3}; DIRECTIVE_034 appliesThrough project
GET mission-types/documentation/actions/design/context   -> DIRECTIVE_034 appliesThrough project
GET mission-types/software-dev/actions/implement/context -> 105 artifacts {action 66, project 39}; DIRECTIVE_034 appliesThrough action
# edges into DIRECTIVE_034 in the effective graph, and whether their source is project-wide in the documentation/generate context
directive:DIRECTIVE_041 requires  -> source project-wide: True
tactic:bdd-scenario-formulation, tactic:test-minimisation, tactic:work-package-completion-validation suggests -> source project-wide: True
action:software-dev/implement, action:software-dev/review scope; agent_profile:generic-agent suggests; directive:DIRECTIVE_036 requires; others -> False
```

## Script

```bash
#!/usr/bin/env bash
# E4 §10 item 4: five-pack composition with adopter-added relationships, against a local Charter build.
# Usage: exercise.sh <base-url> <token-file>   (writes one block per step to stdout)
set -u
B="$1"; T="$(cat "$2")"
W="$(mktemp -d)"; trap 'rm -rf "$W"' EXIT
H=(-H "Authorization: Bearer $T" -H "Accept: application/json, application/problem+json")
step() { echo; echo "### $1"; }
call() { # method path [body] [extra header]
  local m="$1" p="$2" body="${3:-}" extra="${4:-}"
  echo "\$ $m $p ${body:+$body} ${extra:+[$extra]}"
  local args=("${H[@]}" -s -o "$W/body" -D "$W/hdr" -X "$m" "$B$p")
  [ -n "$body" ] && args+=(-H "Content-Type: application/json" --data "$body")
  [ -n "$extra" ] && args+=(-H "$extra")
  curl "${args[@]}"
  head -1 "$W/hdr" | tr -d '\r'
  grep -i '^etag:' "$W/hdr" | tr -d '\r'
  python3 -c "import json,sys;d=json.load(open('$W/body'));print(json.dumps(d,indent=1)[:${MAXC:-1800}])" 2>/dev/null || head -c 600 "$W/body"
}
etag() { curl -s -D - -o /dev/null "${H[@]}" "$B$1" | grep -i '^etag:' | sed 's/^[Ee][Tt][Aa][Gg]: *//' | tr -d '\r'; }

step "S0 offering composes the six packs"
MAXC=900 call GET /offering

step "S1 adopter edge: own paradigm requires a publisher directive (cross-pack)"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires","rationale":"Behaviour is the contract: black-box tests are how equivalence is shown."}' "If-Match: $E"

step "S2 adopter edge: own paradigm suggests a writing directive"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"paradigm:migration-craft","to":"writing::directive:DIRECTIVE_047","type":"suggests","when":"writing the chapter prose","rationale":"Establish expectations early: for prose, the audience is the expectation."}' "If-Match: $E"

step "S3 adopter edge: own paradigm rejects a refactoring anti-pattern"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"paradigm:migration-craft","to":"refactoring::anti_pattern:big-bang-rewrite","type":"rejects","rationale":"A migration chapter shows incremental, verifiable steps."}' "If-Match: $E"

step "S4 adopter edge: own outcome directive refines the publisher's test-first directive"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"directive:BOOK_001","to":"foundation::directive:DIRECTIVE_034","type":"refines","rationale":"For migrated listings the outcome (equivalence) is what binds; test-first is one way to show it."}' "If-Match: $E"

step "S5 adopter edge between two publishers' artifacts it does not hold (structural): expected refused"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"foundation::directive:DIRECTIVE_034","to":"java::styleguide:java-conventions","type":"requires"}' "If-Match: $E"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"directive:DIRECTIVE_034","to":"java::styleguide:java-conventions","type":"requires"}' "If-Match: $E"

step "S6 adopter tension between two publishers' artifacts it does not hold: allowed"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"foundation::directive:DIRECTIVE_034","to":"writing::directive:DIRECTIVE_047","type":"tension","rationale":"Test-first suits code; for prose the expectation is editorial criteria, not a unit test."}' "If-Match: $E"

step "S7 revision: re-register S1 with a new rationale (same slot)"
E=$(etag /packs/book-org)
call PUT /packs/book-org/relationships '{"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires","rationale":"Revised: black-box tests at the program boundary show equivalence."}' "If-Match: $E"

step "S8 stale precondition"
call PUT /packs/book-org/relationships '{"from":"paradigm:migration-craft","to":"foundation::directive:DIRECTIVE_036","type":"requires"}' "If-Match: $E"

step "S9 activation rooted at the adopter pack"
MAXC=1200 call PUT /activations/book '{"schemaVersion":2,"packs":[{"packId":"book-org"}]}' "If-None-Match: *"
MAXC=1500 call GET /activations/book/packs

step "S10 select the adopter paradigm: what does the cascade bring in?"
E=$(etag /activations/book)
MAXC=2500 call PUT /activations/book/selections/paradigm/migration-craft '{"cascade":["all"]}' "If-Match: $E"

step "S11 select the adopter outcome directive"
E=$(etag /activations/book)
MAXC=2500 call PUT /activations/book/selections/directive/BOOK_001 '{"cascade":["all"]}' "If-Match: $E"

step "S12 effective reads: does traversal confer force or requirement?"
for a in directive/DIRECTIVE_036 directive/DIRECTIVE_034 directive/DIRECTIVE_047 directive/BOOK_001 paradigm/migration-craft; do
  MAXC=1400 call GET /activations/book/artifacts/$a
done

step "S13 effective graph: edges and their provenance"
MAXC=4000 call GET /activations/book/graph

step "S14 tensions in force"
MAXC=2500 call GET /activations/book/tensions

step "S15 decline the procedural directive while keeping the outcome directive"
E=$(etag /activations/book)
MAXC=2500 call PUT /activations/book/exclusions/directive/DIRECTIVE_034 '{}' "If-Match: $E"
MAXC=1200 call GET /activations/book/artifacts/directive/DIRECTIVE_034

step "S16 the adopter pack's document: where its edges are held"
MAXC=2500 call GET /packs/book-org
```
