#!/usr/bin/env bash
# Checks that the service jar a release attaches passed its jar journey on every gating platform (ADR-0090), and
# reports the non-gating ones.
#
# Usage: scripts/release/check-jar-journeys.sh <markers-dir> <jar>
#
# <markers-dir> holds the downloaded `jar-journey-<platform>` artifacts, one directory each (actions/download-artifact
# without merge-multiple): jar-journey-<platform>/<platform>, whose one line is `<platform> <sha256 of the jar>`, as
# service.yml's jar-journey job writes it once scripts/release/smoke-service.sh has passed on that platform.
# <jar>         the jar the release attaches.
#
# Gating: linux-x64, linux-arm64, windows-x64. A missing marker (the job failed or was skipped), or a marker for
# another jar, fails the run and names it: a release is not published on a journey that did not run, or ran with
# different bytes.
# Reported, not gating: macos-arm64 (the Operator, 2026-12-18: its hosted runner proved troublesome). Its result is
# printed either way, and never fails the run.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: $0 <markers-dir> <jar>" >&2
  exit 2
fi
markers="$1"
jar="$2"
gating=(linux-x64 linux-arm64 windows-x64)
reported=(macos-arm64)

[[ -f "$jar" ]] || { echo "error: no jar at $jar" >&2; exit 1; }
sum="$(sha256sum "$jar")"
sum="${sum%% *}"

# Prints why the platform's marker does not name this jar, or nothing when it does.
problem() { # problem <platform>
  local marker="$markers/jar-journey-$1/$1" line
  if [[ ! -f "$marker" ]]; then
    echo "no passed jar journey on $1 (no $marker)"
    return
  fi
  line="$(tr -d '\r' < "$marker")"
  if [[ "$line" != "$1 $sum" ]]; then
    echo "the jar journey on $1 names another jar: '$line', not '$1 $sum'"
  fi
}

failed=0
for platform in "${gating[@]}"; do
  why="$(problem "$platform")"
  if [[ -n "$why" ]]; then
    echo "error: $why" >&2
    failed=1
  else
    echo "ok: $(basename "$jar") passed its jar journey on $platform"
  fi
done
for platform in "${reported[@]}"; do
  why="$(problem "$platform")"
  if [[ -n "$why" ]]; then
    echo "note: $why; $platform does not gate the release"
  else
    echo "ok: $(basename "$jar") passed its jar journey on $platform (reported, not gating)"
  fi
done
exit "$failed"
