#!/usr/bin/env bash
# The service job's check of the generate-a-client guide's Python recipe (PR #716): the Python client the
# build generates (:client-java:generatePythonClient, the guide's generator, options, normalizer rule and enum-template
# change) answers exercise.py's probes against the jar built from the same commit, over the charter-owned example packs (ADR-0070).
#
#   scripts/ci/generated-client/ci-check.sh <service-jar> <generated-client-dir | published-client-wheel>
#
# Given a directory, it checks the guide's recipe (package charter_client). Given the wheel a contract release
# publishes (openkitty_charter_client-<version>-py3-none-any.whl, scripts/release/python-client-wheel.py), it installs
# that wheel, offline, over the same pinned dependencies, and runs the same probes against its package: the probes are
# written against charter_client, and a copy with that name replaced by openkitty_charter_client is run.
#
# The client's dependencies come from requirements.txt, pinned with hashes (--require-hashes, wheels only); the check
# then proves, without an index, that they meet the floors the generated client declares. The generated package is put
# on the virtual environment's path by a .pth file, so nothing is built or fetched unpinned.
# Exit 0 when every probe answers as expected; 1 when one does not; 2 when the check could not run.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: $0 <service-jar> <generated-client-dir | published-client-wheel>" >&2
  exit 2
fi
[[ -f "$1" ]] || { echo "no jar at $1" >&2; exit 2; }
here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../../.." && pwd)
jar=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
wheel=""
client=""
if [[ -f "$2" && "$2" == *.whl ]]; then
  wheel=$(cd "$(dirname "$2")" && pwd)/$(basename "$2")
  package=openkitty_charter_client
else
  [[ -d "$2/charter_client" ]] || { echo "no generated client under $2, and $2 is no wheel" >&2; exit 2; }
  client=$(cd "$2" && pwd)
  package=charter_client
fi

work=$(mktemp -d)
service_pid=""
cleanup() {
  if [[ -n "$service_pid" ]] && kill -0 "$service_pid" 2>/dev/null; then
    kill "$service_pid" 2>/dev/null || true
    for _ in $(seq 1 50); do kill -0 "$service_pid" 2>/dev/null || break; sleep 0.1; done
    kill -9 "$service_pid" 2>/dev/null || true
    wait "$service_pid" 2>/dev/null || true
  fi
  rm -rf "$work"
}
trap cleanup EXIT
could_not_run() { echo "could not run: $*" >&2; exit 2; }

# The hashes in requirements.txt were compiled for CPython 3.12 wheels; any other minor would fail the install obscurely.
python3 -c 'import sys; sys.exit(0 if sys.version_info[:2] == (3, 12) else 1)' \
  || could_not_run "Python 3.12 is required, found $(python3 -c 'import sys; print(sys.version.split()[0])' 2>&1)"

python3 -m venv "$work/venv" || could_not_run "python3 -m venv"
pip=("$work/venv/bin/pip" --quiet --disable-pip-version-check)
"${pip[@]}" install --require-hashes --only-binary :all: -r "$here/requirements.txt" \
  || could_not_run "the hashed install of requirements.txt"
if [[ -n "$wheel" ]]; then
  # The wheel itself, offline: pip refuses it unless the pinned set meets its Requires-Dist.
  "${pip[@]}" install --no-index "$wheel" \
    || could_not_run "the wheel does not install over requirements.txt (its Requires-Dist are not met?)"
else
  # The pinned set must satisfy what the generated client asks for; --no-index fetches nothing.
  "${pip[@]}" install --no-index -r "$client/requirements.txt" \
    || could_not_run "requirements.txt no longer meets the generated client's requirements.txt; recompile it"
  site=$("$work/venv/bin/python" -I -c 'import sysconfig; print(sysconfig.get_paths()["purelib"])')
  echo "$client" > "$site/charter_client_generated.pth"
fi
# The probes, against the package under check: exercise.py as it stands for the guide's recipe, a renamed copy for the
# published wheel. The copy keeps exercise.py's file name, so its messages read the same.
mkdir -p "$work/probes"
sed -E "s/\bcharter_client\b/$package/g" "$here/exercise.py" > "$work/probes/exercise.py"

mkdir -p "$work/root/packs"
cp -R "$repo/service/packs/src/testFixtures/resources/example-packs/." "$work/root/packs/"
(umask 077 && python3 -c 'import secrets; print(secrets.token_hex(24))' > "$work/token")
# Startup mirrors scripts/release/smoke-service.sh on purpose: this check needs the example packs as the config root and
# an own readiness loop (the venv is built first), and each script stays self-contained and readable on its own.
# A free port is picked, then released before the service binds it; another process may take it in between (see below).
port=$(python3 -c 'import socket; s = socket.socket(); s.bind(("127.0.0.1", 0)); print(s.getsockname()[1])')
java="java"
if [[ -n "${JAVA_HOME:-}" ]]; then java="$JAVA_HOME/bin/java"; fi
env -i HOME="$HOME" PATH="$PATH" LANG=C.UTF-8 TZ=UTC CHARTER_TOKEN="$(cat "$work/token")" \
  "$java" -jar "$jar" --configRootLocation="$work/root" --server.address=127.0.0.1 --server.port="$port" \
  > "$work/service.log" 2>&1 &
service_pid=$!

# Up when /api/v1/info answers HTTP at all (a 401 without a token counts), as scripts/release/smoke-service.sh judges.
answers() {
  python3 - "$port" <<'EOF'
import sys, urllib.error, urllib.request
try:
    urllib.request.urlopen(f"http://127.0.0.1:{sys.argv[1]}/api/v1/info", timeout=2)
except urllib.error.HTTPError:
    pass
except OSError:
    sys.exit(1)
EOF
}
up=""
for _ in $(seq 1 60); do
  kill -0 "$service_pid" 2>/dev/null || { cat "$work/service.log" >&2; could_not_run "the service exited"; }
  if answers; then up=yes; break; fi
  sleep 1
done
[[ -n "$up" ]] || { cat "$work/service.log" >&2; could_not_run "the service did not answer in 60 s"; }
# Residual race: the port was free when picked and may be taken before the service binds it. Then another process
# answered above and our service exited; checking it is still alive catches that. Binding in the service would close it.
kill -0 "$service_pid" 2>/dev/null || { cat "$work/service.log" >&2; could_not_run "the service exited after the port answered (port taken?)"; }

"$work/venv/bin/python" -I "$work/probes/exercise.py" "http://127.0.0.1:$port" "$work/token" \
  || { rc=$?; cat "$work/service.log" >&2; exit $rc; }
