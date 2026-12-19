# rc.6 qualification and publication state, 2026-12-19 (Op 01MA796PRRQN1TDZQQHDK1AEKM)

Read first-hand on 2026-12-19, main at `956ec7184`.

- **Published:** nothing for rc.6. There are no `*-rc.6` tags and no GitHub releases for them. The latest releases are
  `contract-charter-v0.2.0-rc.5` and `service-v0.1.0-rc.4`. The `service-v0.1.0-rc.5` tag exists, its release run
  (50099188384) was cancelled, and it has no release: it was the unpublished native attempt (changelog 2026-12-18).
- **Prepared on main:** `gradle.properties` `version=0.1.0-rc.6` (`cd967c5`), contract `info.version: 0.2.0-rc.6`
  (`61bcd6d`), Op record `428e9fd`.
- **Gates, local at `956ec7184`:**
  - `./gradlew :contracts:checkReleaseTag -PreleaseTag=contract-charter-v0.2.0-rc.6` passes.
  - `./gradlew checkServiceReleaseTag -PreleaseTag=service-v0.1.0-rc.6` refuses only because the contract tag is not
    yet merged into the commit, which is the expected order (#650).
- **Packs contract:** since `contract-packs-v0.1.0-rc.3`, only its README and CHANGELOG changed, so no packs release is
  needed.
- **CI at `956ec7184`:** `service.yml` push run 50456455498 is green, with jar journeys on linux-x64, linux-arm64,
  Windows x64 and macOS arm64. Every other check is green, except "External links (report-only)", which does not gate.
  It was a push run, not the optional cache-disabled dispatch.
- **PR #811:** its `Service / release-rehearsal` check refuses `contract-charter-v0.2.0-rc.6` because a new contract
  fragment (`2026-12-19-skill-expansion-structured.md`) is not assembled. main carries a release version, so a PR
  with a contract fragment is rehearsed as that release. This clears once main reopens a `-SNAPSHOT`.
- **Remaining, Operator-only:**
  1. Tag `contract-charter-v0.2.0-rc.6` at `956ec7184` and wait for its release.
  2. Tag `service-v0.1.0-rc.6` at the same commit.
  3. Merge the follow-up PR that reopens the contract and service `-SNAPSHOT`s.
