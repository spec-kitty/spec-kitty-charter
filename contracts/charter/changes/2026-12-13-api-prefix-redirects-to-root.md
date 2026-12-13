### Changed

- `/api/v1`, the server prefix without its trailing slash, answers `308 Permanent Redirect` with `Location: /api/v1/`
  and no body, in place of the 404 of a path no operation defines; the token is still checked first. The root stays
  `GET /api/v1/` (`getApiRoot`), and no operation is added (journey J11).
- `getApiRoot` declares the `308` of the prefix without its slash, with `Location`; `/api/v1/` itself never answers it.
