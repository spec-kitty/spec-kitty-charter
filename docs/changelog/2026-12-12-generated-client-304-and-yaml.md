---
okf_version: "0.2"
title: The client guide covers a 304 and the two YAML answers
description: Generate your own client now says that a 304 arrives as an ApiException, and how a Python client reads the two YAML answers its generated methods cannot decode.
doc_status: active
updated: 2026-12-12T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/generate-a-client
audience:
  - profile: contract-consumer
    guidance_text: Read this if your generated client raises on a conditional read or on GET /openapi.yaml.
---

# 2026-12-12 — A 304 and the YAML answers in generated clients

**Two behaviors of generated clients are now in [Generate your own client](/guides/generate-a-client/)**
([#710](https://github.com/spec-kitty/spec-kitty-charter/pull/710)).
A Python client generated from `contract-charter-v0.2.0-rc.3` found both against the released `service-v0.1.0-rc.3`.
Each was reproduced with the pinned openapi-generator 7.26.0 against `main`.

- **A 304 is an `ApiException`.** Thirty reads take `If-None-Match` and answer `304 Not Modified` when the client's tag
  still matches. Generated Java and Python clients treat any status outside 2xx as an error, so the guide shows how to
  catch a 304 and keep the held copy. It also says to send a read's `ETag`, not a write's.
- **Python cannot decode the two YAML answers.** `GET /openapi.yaml` and the activation's Contextive vocabulary
  (`GET /activations/{activationId}/vocabulary/contextive`) answer `application/yaml` only, and the generated Python
  methods raise `Unsupported content type`. The guide shows the `_without_preload_content` call that reads the bytes.
  Java returns the YAML as a `String` and is not affected.

The contract and the service are unchanged.
