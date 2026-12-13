### Breaking

- One read per action context (J5, I-1). A client that assembles the context of each action read the context, then
  each in-force item's `artifact` link, one request per item. The effective reads now serve the bodies inline.
  - **`include` is repeatable:** on `getEffectiveActionContext`, `getEffectiveArtifact` and now `listEffectiveArtifacts`,
    `include` changes from one value to a repeatable list (style form, explode true, at most two values, each at most
    once): `include=considerations&include=body`. A value outside the enum or a value repeated is a 400 Problem
    without a code; a comma-joined `include=considerations,body` is one unknown value. The links of the answer (`self`,
    and a list's `first` and `next`) repeat every value asked.
  - **New value `body`:** each tactic, directive, styleguide, paradigm, toolguide and procedure item carries `body`, the
    `Artifact` envelope its `artifact` link answers (`getPackArtifact`), the same JSON. `EffectiveArtifact`,
    `EffectiveContextArtifact` and `EffectiveArtifactRead` gain the optional `body` (`Artifact`); the reads that take
    no `include` (the governance entry, the agent profile, skill and glossary reads) do not declare it. An item of
    another kind carries none; its `artifact` link stays its read.
  - **The list takes `include`:** `listEffectiveArtifacts` serves its page's items their `considerations` and
    `explicitAllowances`, or their `body`, as the item and context reads do; the cursor does not bind it. A page that
    asks `include=body` holds at most 50 items (the default page size): a larger `pageSize` with it is a 400 Problem
    without a code.
  - **Tags:** rides the unreleased v5 domain of `2026-12-12-applicable-environments.md`; the lens the list, item and
    context tags digest names every `include` value, so no tag moves again beyond v5.
  - **Core's seam:** core regenerates its client; sends `include` as repeated parameters; reads an item's `body` in
    place of a GET of its `artifact` link when present, and follows the link otherwise (scenarios:
    `effective-include.feature`).
  - **Scope:** `include=body` takes the same scope as the read it extends (`activation:read`), which already reaches
    the content of the items an activation adopts (ADR-0087 decision 7); no `offering:read` is required.
