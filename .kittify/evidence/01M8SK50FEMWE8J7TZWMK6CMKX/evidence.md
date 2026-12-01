# Op 01M8SK50FEMWE8J7TZWMK6CMKX: measurements (2026-12-01)

Charter acb4b140, Temurin 25.0.5+8, `./gradlew --no-daemon --no-build-cache :deployable:bootJar :pack-doctor:packDoctorJar`, fresh checkout.

Build 1:

```text
42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57  service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar
1a9aea274d21cdd2782106577307caa7c248998b3ef48213df401c909ebf4060  service/pack-doctor/build/pack-doctor/pack-doctor-0.1.0-SNAPSHOT.jar
```

Build 2, after `rm -rf service/*/build build`:

```text
42c11744d318fb8f99470fb6db051bb59e3e9ffe978a7ce9a308e13da5a26f57  service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar
1a9aea274d21cdd2782106577307caa7c248998b3ef48213df401c909ebf4060  service/pack-doctor/build/pack-doctor/pack-doctor-0.1.0-SNAPSHOT.jar
```

pack-doctor (build 1 jar) at spec-kitty-open-packs 1c8959f2, `LC_ALL=C.UTF-8 validate --config-root . --round-trip --full`: exit 0; summary:

```json
  "summary" : {
    "packs" : 19,
    "violations" : 0,
    "warnings" : 19,
    "notices" : 0,
    "exit_code" : 0
  }
}
```
