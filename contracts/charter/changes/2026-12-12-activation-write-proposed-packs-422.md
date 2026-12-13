### Breaking

- `createActivation` and `replaceActivation` answer the eleven pack composition codes, `profile_enhancement_drops_field`
  and the two layer-merge codes (`self_override`, `override_not_permitted`) **422** when the write names packs other
  than those the activation builds on: a create that names packs, or a replace that names packs other than the stored
  document's. The request proposed what does not compose. A write that names no packs (its closure is every configured
  pack, which the request did not choose) and a replace that keeps the stored packs keep the codes' own **500**, since
  the configured packs stopped composing on their own. `x-refusal` states it with a new `otherwise` member on the
  operation's entry (ADR-0056, note of 2026-12-12). What a consumer has to change: treat a 422 with one of these codes
  as its own request refused (choose other packs), not as a service fault (issue #722).
