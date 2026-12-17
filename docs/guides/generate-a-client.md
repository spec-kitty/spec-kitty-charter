---
title: Generate your own client
description: Fetch the published charter contract, verify its SHA-256, and generate a Java or Python client with the pinned generator and the options that tolerate additive 0.x changes.
doc_status: draft
updated: 2026-12-17T00:00:00Z
type: Guide
kind: How-To
related:
  - api/service-contract
  - api/compatibility
  - guides/service-build
  - adr/0004-public-api-returns-generated-dtos
  - adr/0021-contract-first-seam-generated-client-and-routing-proxy
  - adr/0022-contract-versions-start-at-0-x
  - development/contract-consumers
audience:
  - profile: contract-consumer
    guidance_text: Follow this to generate a client for the charter service in your language, and for what it must tolerate.
---

# Generate your own client

This page shows how to generate a client for the charter service from its published contract, in Java or in Python,
with the generator version and options this repository uses. The steps for other languages are the same except the
generator name; the [caveats](#caveats-for-any-language) hold for every language.

**The published contract is the newest `contract-charter-v*` release.** Every service release bundles one
([For contract consumers](/development/contract-consumers/)). Only release candidates exist so far (operator ruling R1):
`0.2.0-rc.1` to `0.2.0-rc.5`, published as GitHub pre-releases. Pin the newest one, and move to the final `0.2.0` once
it is released. While the major is 0 a minor may break, so read a release's `### Breaking` notes before you raise your
pin ([compatibility](/api/compatibility/)). The snapshot of `main` on the docsite is the next version, still changing
(`info.version` ends in `-SNAPSHOT`): look at it, but do not pin it.

Java consumers can also take the client this repository generates (`client-java/`,
[Building the service](/guides/service-build/#the-java-client)): from `0.2.0-rc.5` on, each `contract-charter-v*`
release carries `charter-client-<version>.jar` and its `-sources.jar`, each with a `.sha256` (group `org.open-kitty`,
package `org.openkitty.charter.client`, Java 21). Check a download with `sha256sum -c charter-client-<version>.jar.sha256`
and put the jar on your classpath with the client's five runtime dependencies, at the versions
`gradle/libs.versions.toml` pins: `com.squareup.okhttp3:okhttp`, `com.squareup.okhttp3:logging-interceptor`,
`com.google.code.gson:gson`, `io.gsonfire:gson-fire` and `jakarta.annotation:jakarta.annotation-api`. Or resolve it
from GitHub Packages as `org.open-kitty:charter-client:<version>`, whose POM brings those dependencies
([For contract consumers](/development/contract-consumers/#where-the-charter-contract-is-published) shows the
repository and the token it needs). Python consumers can take the published Python client, from `0.2.0-rc.5` on: each `contract-charter-v*` release
carries `openkitty_charter_client-<version>-py3-none-any.whl` with its `.sha256` (distribution
`openkitty-charter-client`, import package `openkitty_charter_client`, Python 3.10 or later). Its version is the
contract's in PEP 440 form, so `0.2.0-rc.5` is `0.2.0rc5`. It is not on PyPI: pin the release's tag and the wheel's
SHA-256, check the download with `sha256sum -c`, and install the file, for example
`pip install ./openkitty_charter_client-0.2.0rc5-py3-none-any.whl`. pip then resolves its four runtime requirements
(`urllib3`, `python-dateutil`, `pydantic`, `typing-extensions`) from an index, unpinned. To pin them too, install
the set CI checks the wheel with first, `scripts/ci/generated-client/requirements.txt` at the release's tag (hashed,
compiled for CPython 3.12): `pip install --require-hashes -r requirements.txt`, then
`pip install --no-index ./openkitty_charter_client-0.2.0rc5-py3-none-any.whl`. It is generated with the
generator, options, normalizer rule and enum template of Step 4, so Step 4 also shows how to use it, with
`openkitty_charter_client` in place of `charter_client`.

## Before you start

- `curl`, `unzip`, and GNU `sha256sum` and `sha1sum`. On macOS, install them with `brew install coreutils`, or use
  `shasum -a 256 -c` and `shasum -a 1 -c` in their place.
- Java 21 or 25, to run the generator and to build the Java client.
- For the Java section: Python 3 with PyYAML, to prepare the contract, and Maven or Gradle to build.
- For the Python section: Python 3.10 or later.

## Step 1: Get the contract and verify it

Pick one source. Each gives you the single-file contract and a SHA-256 to check it against. The commands below call
the file `openapi.yaml`.

**From a release** (the one to pin). Each release `contract-charter-v<version>`, candidate or final, carries the
contract as `charter-openapi.yaml` with `charter-openapi.yaml.sha256`. Name the release you pin; the newest is listed
at `https://github.com/open-kitty/spec-kitty-charter/releases?q=contract-charter-v`:

```bash
version=0.2.0-rc.5
base="https://github.com/open-kitty/spec-kitty-charter/releases/download/contract-charter-v$version"
curl -fsSLO "$base/charter-openapi.yaml"
curl -fsSLO "$base/charter-openapi.yaml.sha256"
sha256sum -c charter-openapi.yaml.sha256
cp charter-openapi.yaml openapi.yaml
```

**From a running service** (to check what a service answers). `GET /api/v1/openapi.yaml` answers the contract the
service was built with; from the next service release on, that is a released contract. It needs a valid token,
whatever its scopes, which whoever started the service
configured ([security](/api/service-contract/#security-and-freshness),
[run in a container](/guides/run-in-a-container/)). Its `ETag` is `"sha256:<digest>"`, the SHA-256 of the body:

```bash
curl -fsS -D headers.txt -H "Authorization: Bearer $CHARTER_TOKEN" -o openapi.yaml "$CHARTER_URL/api/v1/openapi.yaml"
digest=$(grep -i '^etag:' headers.txt | tr -d '\r' | sed 's/.*"sha256:\([0-9a-f]*\)".*/\1/')
echo "$digest  openapi.yaml" | sha256sum -c -
```

`$CHARTER_URL` is the service's address, for example `http://127.0.0.1:8080`, and `$CHARTER_TOKEN` its token.

**From the docsite** (the snapshot of `main`, to look at the next version; never to pin), rendered at
[the API reference](/reference/api/main/):

```bash
curl -fsSLO https://open-kitty.github.io/spec-kitty-charter/reference/api/main/openapi.yaml
curl -fsSLO https://open-kitty.github.io/spec-kitty-charter/reference/api/main/openapi.yaml.sha256
sha256sum -c openapi.yaml.sha256
```

`sha256sum -c` prints `<file>: OK`. On `FAILED`, download again; never generate from a file that does not match.
A checksum served beside its file proves the download is whole, not where it came from: record the release's SHA-256
with your pin, keep `charter-openapi.yaml.sha256` beside it, and compare it on every later download.

## Step 2: Get the generator at the pinned version

This repository generates with openapi-generator 7.26.0 (pinned in `gradle/libs.versions.toml`). Use the same version,
so your client reads the contract the way the service build does:

```bash
curl -fsSLO https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/7.26.0/openapi-generator-cli-7.26.0.jar
echo "$(curl -fsSL https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/7.26.0/openapi-generator-cli-7.26.0.jar.sha1)  openapi-generator-cli-7.26.0.jar" | sha1sum -c -
```

Maven Central publishes a SHA-1 for this jar, not a SHA-256.

## Step 3: Generate a Java client

The contract closes every response object (`additionalProperties: false`). The Java generator turns that into a check
that throws on any member the client does not know, so a member a later 0.x minor adds would break your client. Open
the closed objects in a copy of the contract first. Save this as `open_closed_objects.py`:

```python
"""Writes a copy of the charter contract in which no object is closed, for client generation only."""
import sys

import yaml


def open_objects(node):
    if isinstance(node, dict):
        if node.get("additionalProperties") is False:
            node["additionalProperties"] = True
        for value in node.values():
            open_objects(value)
    elif isinstance(node, list):
        for value in node:
            open_objects(value)


source, target = sys.argv[1], sys.argv[2]
with open(source, encoding="utf-8") as f:
    contract = yaml.safe_load(f)
open_objects(contract)
with open(target, "w", encoding="utf-8") as f:
    yaml.safe_dump(contract, f, sort_keys=False, allow_unicode=True)
```

Then generate and build:

```bash
python3 open_closed_objects.py openapi.yaml openapi.client.yaml
java -jar openapi-generator-cli-7.26.0.jar generate -g java --library okhttp-gson \
  -i openapi.client.yaml -o charter-client-java \
  --invoker-package com.example.charter --api-package com.example.charter.api \
  --model-package com.example.charter.model \
  --openapi-normalizer REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true \
  --additional-properties=enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,openApiNullable=false,containerDefaultToNull=true,dateLibrary=java8,hideGenerationTimestamp=true,useJakartaEe=true
cd charter-client-java && mvn -q -DskipTests -Dmaven.compiler.release=21 package
```

The generated project also has a `build.gradle` if you prefer Gradle. Call the service with the generated API classes:

```java
ApiClient client = Configuration.getDefaultApiClient().setBasePath(charterUrl + "/api/v1");
client.setBearerToken(token);
ServiceInfo info = new ServiceApi(client).getServiceInfo();
```

An error answer is an `ApiException` whose body is a Problem (see [the caveats](#caveats-for-any-language)); read it
with `Problem.fromJson(e.getResponseBody())`. A `304 Not Modified` is an `ApiException` too, with `getCode()` 304 and
no body (see "Conditional reads: a 304 is an exception" in [the caveats](#caveats-for-any-language)).
`getOpenApiDocument()` returns the contract's YAML as a `String`.

## Step 4: Generate a Python client

Python's generator needs no copy of the contract: `disallowAdditionalPropertiesIfNotPresent=false` turns off its
unknown-member check. It does need one template change, because pydantic refuses an enum value it does not know even
with `enumUnknownDefaultCase=true`. Take the generator's own enum template and add a `_missing_` method that answers
the unknown case:

```bash
mkdir -p templates
unzip -p openapi-generator-cli-7.26.0.jar python/model_enum.mustache > templates/model_enum.mustache
python3 - <<'EOF'
path = "templates/model_enum.mustache"
text = open(path, encoding="utf-8").read()
anchor = "        return cls(json.loads(json_str))\n"
missing = (
    "\n    @classmethod\n"
    "    def _missing_(cls, value):\n"
    '        """A value this client does not know, from a later 0.x minor of the contract."""\n'
    "        return cls.UNKNOWN_DEFAULT_OPEN_API\n"
)
assert text.count(anchor) == 1, "the enum template changed; check it before patching"
open(path, "w", encoding="utf-8").write(text.replace(anchor, anchor + missing))
EOF
```

Then generate and install:

```bash
java -jar openapi-generator-cli-7.26.0.jar generate -g python -t templates \
  -i openapi.yaml -o charter-client-python --package-name charter_client \
  --openapi-normalizer REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true \
  --additional-properties=enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,hideGenerationTimestamp=true
pip install ./charter-client-python
```

**Keep the `--openapi-normalizer` rule.** Two schemas, `Artifact` and `ToolguideRegistration`, declare their members
and add a `oneOf` that only says which one member is present. Without the rule the Python generator writes a
`from_dict` for them that reads no member, so every operation that answers an `Artifact` fails to decode with a
pydantic `ValidationError`:

- `get_pack_artifact` and the reads of one kind: `get_pack_agent_profile`, `get_pack_asset`,
  `get_pack_glossary_context`, `get_pack_mission_type`, `get_pack_routing_catalog`, `get_pack_skill` and
  `get_effective_mission_type`;
- the answers of the directive, paradigm, styleguide and toolguide writes (`register_pack_...`, `put_pack_...`): the
  service applies the write, and the client then raises;
- `get_effective_artifact`, `list_effective_artifacts` and `get_effective_action_context` with `include=body`.

The rule drops that `oneOf` and keeps the members. It applies to any schema that has properties and a `oneOf` or
`anyOf` and no `allOf`, whatever the branches hold. Today those two schemas are the only ones. A later schema that
pairs properties with a `oneOf` of real alternatives would lose the alternatives in the Python client.

Read an artifact's body from the member its `kind` names (`body.directive` for a directive). With the `oneOf`
dropped and unknown members ignored, an artifact of a kind a later minor adds decodes with `kind` set and every
member `None`: treat `None` in the named member as a kind newer than your client, not as an empty artifact.

```python
import charter_client
from charter_client.api.service_api import ServiceApi

config = charter_client.Configuration(host=charter_url + "/api/v1", access_token=token)
with charter_client.ApiClient(config) as client:
    info = ServiceApi(client).get_service_info()
```

An error is a `charter_client.ApiException`; `Problem.from_json(e.body)` reads its Problem. Unknown members are
dropped, not kept. A `304 Not Modified` is an `ApiException` too (see "Conditional reads: a 304 is an exception"
in [the caveats](#caveats-for-any-language)). An `ApiException` with status 0 comes from the client, not the service:
its body is `None` (a request the client cannot encode, or one of the YAML answers below). Do not read a Problem from
it; report it as "no answer".

A connection that is refused or reset, or that fails its TLS handshake, is not an `ApiException`: the client raises a
`urllib3.exceptions.HTTPError` (`MaxRetryError`, which urllib3 raises around the refusal or the `SSLError`). Report it
as "no answer". It is never an empty answer, and never "nothing applies".

The client sets no timeout, so a service that accepts the connection and then stalls blocks the call. Pass
`_request_timeout=` to a call, and set `retries=0` on the `Configuration`: urllib3's default retries a failed request
up to three more times, each with its own timeout, so a 1 s timeout otherwise waits about 4 s over four connections.
With `retries=0` the call raises `MaxRetryError`, a `urllib3.exceptions.HTTPError` too, after one timeout. The default
also re-sends a `PUT` or `DELETE` after a read timeout or reset, so a write the service already applied can be sent
again. "No answer" to a write means its outcome is unknown: read the resource again before you retry it.

**The two YAML answers cannot be decoded by their generated methods.** Two operations answer `application/yaml`, and
only that form:

- `GET /openapi.yaml` (`get_open_api_document`): the contract;
- `GET /activations/{activationId}/vocabulary/contextive` (`get_activation_vocabulary_contextive`): the Contextive
  definitions.

The generated Python client decodes JSON and `text/*` only, so both methods raise `ApiException` with status 0 and the
reason `Unsupported content type: application/yaml`. Call the `_without_preload_content` variant, which returns the raw
HTTP response, and check the status yourself, because that variant does not raise on an error:

```python
import yaml  # PyYAML, only if you want to parse the document

response = ServiceApi(client).get_open_api_document_without_preload_content()
if response.status != 200:
    raise RuntimeError(f"GET /openapi.yaml answered {response.status}: {response.data!r}")
contract_text = response.data.decode("utf-8")   # the bytes the ETag digests
etag = response.headers["ETag"]
contract = yaml.safe_load(contract_text)
```

`VocabularyApi(client).get_activation_vocabulary_contextive_without_preload_content(activation_id)` works the same way.
The other answers that are not JSON decode as they are: asset payloads arrive as `bytes`, and a pack document's
`text/markdown` as text.

Java is not affected: its generated `getOpenApiDocument()` and `getActivationVocabularyContextive()` return the YAML as
a `String`. A plain HTTP fetch works in any language (Step 1, "From a running service").

## Caveats for any language

- **Tolerate enum values you do not know.** A 0.x minor may add a value to any enum
  ([ADR-0022](/adr/0022-contract-versions-start-at-0-x/)). Map an unknown value to an "unknown" case, as above; do
  not fail the decode. Refusal codes are an open string on `Problem.code` and need nothing.
- **Do not enforce closed objects on the client.** `additionalProperties: false` describes what the service sends
  today, not a limit on what a later minor may add. A client that rejects an unknown member breaks on an additive
  change.
- **Nullability is a type array.** The contract is OpenAPI 3.1, and a nullable member is written
  `type: ['string', 'null']`. Use a generator that reads 3.1; openapi-generator logs that its 3.1 support is in beta,
  and the output above was checked against this contract.
- **Errors are `application/problem+json`.** Every error answer is a Problem (RFC 9457) with a `title` and a `status`;
  a refusal adds a `code`. A body that is not a Problem (a proxy's page, a cut-off answer) can still reach you, so
  parse defensively.
- **Literal write paths sit beside templated reads.** `PUT /packs/{packId}/artifacts/directive/{artifactId}` sits
  beside `GET /packs/{packId}/artifacts/{kind}/{artifactId}`. A generated client calls each operation by its own path
  and is not affected; a validator or mock that matches the path before the method may refuse such a `GET`
  ([the service contract](/api/service-contract/)).
- **Every call needs a token**, as a bearer token, and the token must hold the scope the operation declares
  (`offering:read`, `offering:publish`, `activation:read`, `activation:compose` or `activation:modify`; ADR-0087).
  A token without the scope gets `403 scope_missing`; the generated clients raise it as an `ApiException`, as every
  refusal. The security scheme is `charterToken`: set the token through the client's generic bearer setter
  (`setBearerToken`, `Configuration(access_token=...)`), never by the scheme's name. A browser-like request (an
  `Origin` or `Sec-Fetch-*` header, or a `Host` whose name is not loopback) is refused with a `403` without a code.
- **Conditional reads: a 304 is an exception.** Thirty reads take `If-None-Match` and answer `304 Not Modified`,
  with no body, when the client's tag still matches: the effective reads, the activation, the kind taxonomy, the
  contract document and others. Generated clients in both languages treat every status outside 2xx as an error, so
  a 304 arrives as an `ApiException` with status 304. It is the success case of a conditional read, not a failure:
  keep the copy you hold.

  ```java
  ActivationApi activationApi = new ActivationApi(client);
  try {
      activation = activationApi.getActivation(id, heldEtag);
  } catch (ApiException e) {
      if (e.getCode() != 304) throw e;   // 304: unchanged, keep the held copy
  }
  ```

  ```python
  activation_api = charter_client.ActivationApi(client)
  try:
      activation = activation_api.get_activation(activation_id, if_none_match=held_etag)
  except charter_client.ApiException as e:
      if e.status != 304:
          raise
      # 304: unchanged; keep the held copy
  ```

  Send the `ETag` of a read, not of a write. A write answers the activation's revision tag (`ActivationETag`), while
  `getActivation` and the effective reads of the same activation answer a tag that also covers its closure
  (`EffectiveETag`), so a write's tag does not match a later read.
- **Regenerate when you raise your pin.** Within 0.x a minor may break; read the contract's `### Breaking` notes
  before you regenerate ([compatibility](/api/compatibility/)).

## The options, and why

| Option | Java | Python | Why |
|---|---|---|---|
| `enumUnknownDefaultCase=true` | yes | yes, with the template change | An enum value a later minor adds maps to `UNKNOWN_DEFAULT_OPEN_API` |
| Closed objects opened | the script | not needed | A member a later minor adds does not fail the decode |
| `disallowAdditionalPropertiesIfNotPresent=false` | yes | yes | An object that declares nothing is open too |
| `--openapi-normalizer REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true` | yes | yes | `Artifact` and `ToolguideRegistration` get their declared members. Without it, Python's `from_dict` reads none of them; Java decodes them but also copies each into `getAdditionalProperties()`, and marks the toolguide registration body as optional |
| `openApiNullable=false` | yes | n/a | Nullability comes from the 3.1 type arrays; no extra wrapper library |
| `containerDefaultToNull=true` | yes | n/a | An absent list stays absent on the round trip: `[]` and absent differ for `packs` |
| `dateLibrary=java8` | yes | n/a | `java.time` types; the contract has no date-time today |
| `hideGenerationTimestamp=true` | yes | yes | Two generations from one contract are identical |

This repository's own Java client applies the same options and normalizer rule in its build, and opens the closed
objects with a normalizer instead of the script.

The build also generates the Python client of Step 4, with the same generator, options and enum template. Its service
workflow runs that client against the service it built ([Building the service](/guides/service-build/#the-java-client)),
so the Python steps are checked on every change to the contract or the service.

With `containerDefaultToNull=true`, the getter of an optional list that is absent returns `null` instead of `[]` in
every client model, for example `ActivationChange.getDropped()` and `CharterRefusal.getViolations()`. Check for `null`
where you iterated such a list without a check.

## See also

- [The service contract](/api/service-contract/) — every operation, its answers and its refusals
- [Compatibility](/api/compatibility/) — how the contract is versioned and what a consumer pins
- [ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/) — why a consumer generates its client
  from the released contract
