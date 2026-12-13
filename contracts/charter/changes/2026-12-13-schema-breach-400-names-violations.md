### Changed

- A request body that breaks its operation's schema answers its `400` as a `Problem` without a code whose `detail`
  counts the breaches and whose `violations` name each one at its JSON Pointer: `missing_member`, `unknown_member`,
  `null_value`, `duplicate_member`, `not_one_of`, `pattern_mismatch`, `length_out_of_range`, `unreadable_body` and
  `invalid_value`. Before, it was a bare `{"title":"Bad Request","status":400}`. `registerPackFromSource` names every
  breach of its `PackSource` body in one answer; the bean-validation `400` of the other writes (a registration without
  a required member, an empty toolguide guide) names each broken constraint. The status is unchanged (journey J11).
