---
okf_version: "0.2"
title: The Java client declares the artifact envelope's members
description: The normalizer rule that fixed the Python client now applies to both clients, so Java's Artifact and ToolguideRegistration declare their members.
doc_status: active
updated: 2026-12-14T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/generate-a-client
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this if you generate a Java client from the guide; add the normalizer rule and regenerate.
  - profile: charter-service-contributor
    guidance_text: Read this if you change the contract, the client build or its tests.
---

# 2026-12-14 — The Java client declares the artifact envelope's members

**The generator fault #770 fixed for Python also affected Java, in a milder form. One normalizer rule now applies to
both clients** (`clientNormalizer` in the client build; the guide's Steps 3 and 4).

- **What Java did.** `Artifact` and `ToolguideRegistration` declare their members and add a `oneOf` saying which one
  is present. From those schemas the generator listed none of the members in `openapiFields`. An answer still decoded
  into the typed members, but every member was also copied into `getAdditionalProperties()` as an untyped map, and the
  toolguide writes' body was marked optional.
- **What changes.** Both models declare their fields, an `Artifact`'s additional properties hold only members a later
  minor adds, and `registerPackToolguide` and `putPackToolguide` take a required body. The rule's effect on the
  generated sources is limited to these two models, `ToolguidesApi` and three effective models (`body` is no longer
  checked a second time by its parent; `Artifact` checks itself when it is read). A caller that read an envelope
  member from `getAdditionalProperties()` reads its getter instead.
- **Checked.** `ArtifactEnvelopeTest` decodes the service's answer for `DIRECTIVE_001` and fails without the rule; it
  also decodes a `ToolguideRegistration`. `HowToTest` holds the guide's Java and Python commands to the build's rule.

The contract and the service are unchanged, and no client is published.
