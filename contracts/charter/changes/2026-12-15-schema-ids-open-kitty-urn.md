### Breaking

- The canonical offering schema's `$id` is `urn:org.open-kitty:schema:charter/offering/ActivationConfig.schema.json`
  (it was `https://schemas.spec-kitty.ai/charter/offering/ActivationConfig.schema.json`; operator decision,
  2026-12-15: the spec-kitty.ai domain is gone). A consumer that resolves or compares the schema by its `$id` uses the
  new URN; the schema's validation rules are unchanged.
