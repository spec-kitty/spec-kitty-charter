### Added

- `listActivations` (`GET /activations`) lists the stored activations in id order, each with its revision and a
  `self` link, and the ids of any stored document that cannot be read, so a client can find an activation whose id
  it does not know (issue #723). It is `ready` in the switch-gate register.
