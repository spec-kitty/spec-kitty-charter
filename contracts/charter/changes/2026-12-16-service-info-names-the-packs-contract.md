### Added

- `getServiceInfo` answers `packsContractVersion`, the released packs contract the service reads packs with
  (`contract-packs-v<version>`: the top heading of `contracts/packs/CHANGELOG.md`, or, while that heading is a
  `-SNAPSHOT`, the newest packs release whose files the build holds unchanged, as the service release gate names it).
  With it, `packSchemaVersions` names the `schema_version` each pack file must declare, by the name of its schema
  in that packs contract (entries such as `{"schema": "directive", "schemaVersion": "1.0"}`; `policy` pins `1`), read from the bundled schemas when
  the service is built. With `contractVersion`, one read names both contracts a service implements and the pack
  file versions it reads. Both members are required in the answer:
  a client generated from an earlier candidate ignores them, and a client generated from this contract refuses the
  answer of `service-v0.1.0-rc.4` and earlier, which lack it. The scenario step `... is the packs contract version`
  checks it (`scenarios/service.feature`, `scenarios/README.md`).
