### Added

- `listActivations` (`GET /activations`) lists the stored activations in id order, each with its revision and a
  `self` link, and the ids of any stored document that cannot be read, so a client can find an activation whose id
  it does not know (issue #723). It is `ready` in the switch-gate register.
- An activation answer (`getActivation`, `createActivation`, `replaceActivation`) and each entry of the list link
  `collection`, the list of activations, so a client finds the list from an activation it holds.
