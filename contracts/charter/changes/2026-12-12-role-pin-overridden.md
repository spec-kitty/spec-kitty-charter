### Breaking

- New refusal code `role_pin_overridden` (422, raised), from `selectAgentProfile` and `selectAgentProfileForStep`
  (#717; ADR-0078 decision 4, amended 2026-12-12).
  - **When:** a pack pins a role to a profile that its own closure holds as `performer: human`, and another pack of the
    activation's closure overrides that profile with a version that is not human-performed.
  - **Answer:** the reads refuse the pinned role before `If-None-Match`, naming the profile and both packs. Before,
    they answered the override as an agent pin.
  - **Scope:** no registration and no activation write is refused for it. The overriding pack stays registrable and
    serves every activation that does not hold the pin.
  - **Core's seam:** the generated `CharterRefusalCode` gains `role_pin_overridden`. A client that read an agent for a
    role pinned to a human now reads this refusal.
