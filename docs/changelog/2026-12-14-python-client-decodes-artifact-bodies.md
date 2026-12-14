---
okf_version: "0.2"
title: The generated Python client decodes artifact bodies
description: The guide's Python recipe gains a normalizer rule; without it no answer that carries an artifact body decodes. CI now reads artifacts as a consumer does.
doc_status: active
updated: 2026-12-14T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/generate-a-client
  - guides/service-build
audience:
  - profile: contract-consumer
    guidance_text: Read this if you generated a Python client from the guide; regenerate it with the new rule.
  - profile: charter-service-contributor
    guidance_text: Read this if you change the contract, the service or the client build.
---

# 2026-12-14 — The generated Python client decodes artifact bodies

**A Python client generated from [Generate your own client](/guides/generate-a-client/) could not decode any answer
that carries an artifact body. The recipe now includes the rule that fixes it, and CI reads artifacts the way a
consumer does.**

- **What failed.** Every operation that answers an `Artifact` raised a pydantic `ValidationError`: `get_pack_artifact`
  and the reads of one kind, the answers of the directive, paradigm, styleguide and toolguide writes, and
  `get_effective_artifact`, `list_effective_artifacts` and `get_effective_action_context` with `include=body`. The
  guide lists them. The service's answers were correct, and a write was applied before the client raised. The
  generator wrote a `from_dict` that reads no member for `Artifact` and `ToolguideRegistration`, the two schemas that
  declare their members and add a `oneOf` saying which one is present.
- **The fix is in the recipe.** Generate with `--openapi-normalizer REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true`.
  `:client-java:generatePythonClient` uses it, and `HowToTest` holds the guide's command to it. If you generated a
  Python client from the guide before today, regenerate it.
- **What CI now reads.** `scripts/ci/generated-client/exercise.py` reads one artifact with its body by pack and under
  an activation, the effective list with and without bodies, the bodies of an action context, an id no pack holds
  (`404 artifact_not_found`), and a refused connection. The four reads that carry a body fail without the rule:
  `getPackArtifact`, and `getEffectiveArtifact`, `listEffectiveArtifacts` and `getEffectiveActionContext` with
  `include=body`.

The contract and the service are unchanged, and nothing Python is published. The Java client is not changed here.
It decodes these answers; its `Artifact` and `ToolguideRegistration` models show the same generator fault in a milder
form (each member is also listed in `getAdditionalProperties()`), and no test here decodes an `Artifact` with it.
