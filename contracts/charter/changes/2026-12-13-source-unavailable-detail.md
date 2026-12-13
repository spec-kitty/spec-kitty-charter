### Changed

- The `503 pack_source_unavailable` of a git source says in its detail whether git is missing, too old (the version
  found and the floor) or does not say its version, and what to install or set; a source kind or registration that is
  switched off names its property and its environment variable (`charter.pack-sources.git.enabled=true`, env
  `CHARTER_PACKSOURCES_GIT_ENABLED=true`). Statuses and codes are unchanged (journey J11).
