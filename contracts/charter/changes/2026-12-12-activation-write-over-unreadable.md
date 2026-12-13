### Changed

- `replaceActivation` and `deleteActivation` recover a stored activation whose bytes do not decode (corrupt, not
  canonical, or carrying the retired `languages`; its `getActivation` is 422 `activation_invalid` or 500). A `PUT`
  without a precondition or with `If-Match: *` replaces it, judged as a create and answered 200, and a `DELETE`
  without `If-Match` or with `If-Match: *` removes it. Any other `If-Match` names no revision of it and is 412, as is
  `If-None-Match: *`; nothing is written. Before, every write and delete of such an activation was refused with its
  read fault, and only a hand edit of the file recovered it. The read still refuses it, a store that cannot be read
  at all is still 500, and the per-artifact and preset writes, which need the stored document, still answer its read
  fault. A document that a newer schema wrote, read by an older service, also reads as unreadable, and a `PUT`
  without a precondition replaces it (issue #738).
