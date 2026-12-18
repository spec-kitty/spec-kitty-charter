#!/usr/bin/env bash
# Checks that the service jar a release attaches passed its jar journey on every supported platform (ADR-0090).
#
# Usage: scripts/release/check-jar-journeys.sh <markers-dir> <jar>
#
# <markers-dir> holds the downloaded `jar-journey-<platform>` artifacts, one directory each (actions/download-artifact
# without merge-multiple): jar-journey-<platform>/<platform>, whose one line is `<platform> <sha256 of the jar>`, as
# service.yml's jar-journey job writes it once scripts/release/smoke-service.sh has passed on that platform.
# <jar>         the jar the release attaches.
#
# A missing platform (its job failed or was skipped), or a marker for another jar, fails the run and names it: a
# release is not published on a journey that did not run, or ran with different bytes.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: $0 <markers-dir> <jar>" >&2
  exit 2
fi
markers="$1"
jar="$2"
platforms=(linux-x64 linux-arm64 macos-arm64 windows-x64)

[[ -f "$jar" ]] || { echo "error: no jar at $jar" >&2; exit 1; }
sum="$(sha256sum "$jar")"
sum="${sum%% *}"

failed=0
for platform in "${platforms[@]}"; do
  marker="$markers/jar-journey-$platform/$platform"
  if [[ ! -f "$marker" ]]; then
    echo "error: no passed jar journey on $platform (no $marker)" >&2
    failed=1
    continue
  fi
  line="$(tr -d '\r' < "$marker")"
  if [[ "$line" != "$platform $sum" ]]; then
    echo "error: the jar journey on $platform names another jar: '$line', not '$platform $sum'" >&2
    failed=1
    continue
  fi
  echo "ok: $(basename "$jar") passed its jar journey on $platform"
done
exit "$failed"
