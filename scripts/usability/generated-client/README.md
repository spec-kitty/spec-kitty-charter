# Generated client, exercised without core

These files show that a client generated from the published charter contract works against a locally started charter
service, with no spec-kitty core checkout, process or project files. The evidence and its reading are in the
[Core client integration preparation note](../../../docs/plans/engineering-notes/core-client-integration-2026-12-12.md),
section 9.

They are manual tools, not tests, and they run in no workflow.

| File | What it does |
| --- | --- |
| `run.sh` | Downloads `contract-charter-v0.2.0-rc.3`, `service-v0.1.0-rc.3` and openapi-generator 7.26.0, and checks each against its published digest. Generates the Python client exactly as [Generate your own client](../../../docs/guides/generate-a-client.md) Step 4 does. Starts the service on loopback, under `env -i`, over the example packs of its own tag. Then runs `exercise.py` |
| `exercise.py` | 17 probes through the generated Python client: service info and headers, API root, offering, kind taxonomy, activation create (201 and 422), activation read, the action context with its `ETag` and a 304, a 404 refusal, the step prompt, the two `application/yaml` answers (the contract document and the Contextive vocabulary), and a 401. Two offline probes decode an unknown enum value and an unknown member, which is what the guide's options and enum template are for |
| `Probe.java` | The same path through `client-java` (10 probes), for a service built from the same commit |

`exercise.py` exits 0 when every probe answers as expected. Two of those expectations are documented gaps of the
generated clients, not of the service:

- a 304 is raised as an `ApiException`;
- the Python client does not decode `application/yaml`.

Both are documented in the guide by PR #710 ("Caveats for any language" and Step 4).

## Run

```bash
scripts/usability/generated-client/run.sh /tmp/generated-client-run
```

To run `Probe.java` against a service built from this checkout:

1. Build it with `./gradlew :deployable:bootJar :client-java:jar`.
2. Start the jar as `run.sh` starts the released one.
3. Compile and run `Probe.java` with `client-java/build/libs/charter-client-*.jar` and the client's runtime
   dependencies on the class path: okhttp, okio, kotlin-stdlib, gson, gson-fire and jakarta.annotation-api.
4. Pass two arguments: the base URL and a file that holds the token.
