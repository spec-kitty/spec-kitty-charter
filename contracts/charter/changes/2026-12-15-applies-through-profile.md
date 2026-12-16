### Breaking

- `EffectiveContextArtifact.appliesThrough` gains the value `profile` (ADR-0088). Only the new
  `getEffectiveConsultationContext` answers it; `getEffectiveActionContext` answers `action`, `mission_type` and
  `project` as before, so no existing answer changes. A client generated with a closed enum regenerates its
  `appliesThrough` enum before it calls the new read.
