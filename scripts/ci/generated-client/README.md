# Generated client check

`exercise.py` holds the probes of a client generated from the charter contract, and `ci-check.sh` runs them: the
service workflow's `jar` job generates the Python client of
[Generate your own client](../../../docs/guides/generate-a-client.md) (`:client-java:generatePythonClient`) and runs
`ci-check.sh` against the jar it built. It then builds the wheel each contract release publishes
(`openkitty_charter_client`, `scripts/release/python-client-wheel.py`) and runs `ci-check.sh` again with the wheel: the
wheel is installed offline over the same pinned dependencies, and the probes run against a copy of `exercise.py` with
the package name replaced. This is a check in CI, unlike the usability run in `scripts/usability/`. It runs
over this repository's example packs, so it proves the generated client and not open-packs content.

`requirements.txt` pins the client's dependencies with hashes; `ci-check.sh` installs it with `--require-hashes`.
