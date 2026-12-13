### Breaking

- Applicable environments (I-1, mission i1-applicable-environments-01M9N4TN; Architect ruling A1
  (revised), 2026-12-12). A doctrine item states where it applies, an activation states the environment it serves, and a read
  marks each in-force item applicable, inapplicable or undetermined in that environment, without changing what is in
  force.
  - **Language is a facet:** `appliesToLanguages` is removed from `Tactic`, `Styleguide`, `Toolguide`, `Procedure`,
    `AgentProfile` and the styleguide and toolguide registrations; each, and `Directive`, carries `applicability`, a
    list of `{facet, mode, values}` conditions over pack-declared facets (`<pack>::language` among them), each naming
    one to 256 values. A facet declares a required `use`, `applicability` or `value-scoping`: a registration that
    writes a condition on a `value-scoping` facet is 422 `validation_failed`, violation
    `applicability_facet_not_applicable_use`.
    `ActivationConfig.languages` is removed: a write that sends it is 422 `validation_failed`, violation
    `removed_member` naming `environment.facts`, and a stored document that carries it is 422 `activation_invalid`,
    `removed_member` at `/languages`. The language filter goes with it: `languageFiltered` is removed from
    `SkippedReport` and the skipped reasons, and a language no longer takes an item out of force.
  - **The environment:** `ActivationConfig.environment.facts` is a list of `EnvironmentStatement` `{facet, values}`,
    each resolved against the activation's closure on write.
  - **Reads:** the effective list, item and action-context reads take a repeatable `env` (`<facet>:<value>[,…]`) and
    `include=considerations`; each item carries `applicability` (`applicable`, `inapplicable` or `undetermined`, with
    the failed and open conditions), the list carries the combined `environment` and its `inapplicable` items. An `env`
    fact the closure cannot resolve is 422 `validation_failed` (`environment_facet_unknown`,
    `environment_value_unknown`, `environment_facet_ambiguous`, `environment_value_cardinality`).
  - **Guidance:** tactics, directives, styleguides, toolguides and procedures carry `considerations` (ten nullable
    sections, `contraindications` among them), and the directive, styleguide and toolguide registrations take them; a
    directive's `explicitAllowances` is
    `{state, allowances, note, ref}`, `state` telling declared from none declared.
  - **Overrides and enhancements by a conditioned item:** with the language filter gone, an item that overrides or
    enhances another and states `applicability` is always in force. Before, an overrider limited to one language was
    not a candidate in another language's activation, so the item it overrides stayed in force. Now the overrider is
    in force and marked inapplicable there, and the item it overrides is still hidden; an enhancer adds its fragments
    in every environment. L22's conditional overrides (`2026-12-12-conditional-overrides.md`) answer this for
    overrides: an overrider with conditions no longer hides its target, and the read decides where it replaces it. An
    enhancer with conditions still adds its fragments in every environment.
  - **Value constraints on the wire:** a consideration's `id` and `addresses`, and `explicitAllowances` `note` and
    `ref`, carry the same patterns and lengths as the pack schemas; a facet name is at most 129 characters
    (`<pack>::<facet>`); `include` takes only the listed values, so `include=` with any other value is 400; a
    consideration whose `addresses` names no consideration of the item is 422 `validation_failed` at that field.
  - **Tags:** the effective-read tag domain is v5, shared with the human-pin change
    (`2026-12-12-human-pin-stays-human.md`), with L22's conditional overrides
    (`2026-12-12-conditional-overrides.md`), with profile selection on applicability
    (`2026-12-12-profile-selection-applicability.md`), with the node provenance and tags
    (`2026-12-12-artifact-node-provenance-tags.md`), with J5's repeatable `include` (`2026-12-13-include-body.md`),
    with the directive's enforcement (`2026-12-13-directive-enforcement.md`) and with the marks of a profile's
    governance (`2026-12-13-profile-governance-marks.md`): all eight move every tag once, together. The list, item,
    context and profile tags also digest the `env` and `include` lens, so one tag never serves two environments. Each
    of the eight changes the same bodies under v5, so no service release is cut until all eight have landed;
    otherwise one v5 tag would name two different bodies.
  - **Core's seam:** core regenerates its client; stops sending `languages` and sends `environment.facts`; reads
    `applicability` in place of `appliesToLanguages`; drops `languageFiltered`; and treats every v4 tag as stale
    (scenarios: `applicable-environments.feature`).
