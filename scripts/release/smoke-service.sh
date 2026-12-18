#!/usr/bin/env bash
# Starts the charter service's jar and checks the journey a consumer takes with it (ADR-0090): it launches, gets
# ready, serves a governed read, stops, and serves the same read again after a restart on the same configuration root.
#
# Usage: scripts/release/smoke-service.sh <artifact> <service-version> <contract-version> <packs-contract-version> \
#          [max-start-seconds] [target-seconds]
#
#   <artifact>          the service's Spring Boot jar, run with `java -jar` (Java 25 or later, JAVA_HOME or PATH), with
#                       the JVM option variables (JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS, _JAVA_OPTIONS) removed, as core
#                       removes them when it runs the jar
#   <service-version>   the serviceVersion GET /info must report (gradle.properties `version`)
#   <contract-version>  the contractVersion GET /info must report (info.version of contracts/charter/openapi.yaml)
#   <packs-contract-version>  the packsContractVersion GET /info must report: the packs contract the build resolved
#                       (build-logic's PacksContractRelease), as the `packs` line of the contract-version.properties it
#                       wrote under service/packs/build/generated/contract-version
#   max-start-seconds   how long the first answer may take before the check fails (a liveness limit, not a start
#                       requirement; ADR-0090 retires NFR-001's 5 s); default 60
#   target-seconds      optional: a start time to report against; a later first answer is a warning, not a failure
#
# Start 1, with a token (CHARTER_TOKEN), the smoke pack (scripts/release/smoke/config-root) and a guide-fetch allowlist:
#   - GET /api/v1/info answers 200 with both versions, within the limit; the time is printed;
#   - without the token it answers 401 with a problem body (a body written outside a controller);
#   - GET /api/v1/packs/smoke/artifacts?kind=tactic serves the pack's tactic (the pack is read and validated);
#   - a directive body missing its required members is a 400 problem, and a complete one without an id is a 422
#     validation_failed (binding, Bean Validation and the domain's refusal);
#   - registration is switched on (charter.registration.enabled, off by default): a tar.gz and a zip upload of a pack
#     (PUT /api/v1/packs/{packId}) are each answered 202 with a status URI, and polling it ends `succeeded` with the
#     outcome `created`, and the stored pack is read back with GET /packs/{packId};
#   - a governed read: an activation of the smoke pack that selects its tactic is created (POST /activations, 201),
#     and its context (GET /activations/{id}/context) lists the tactic as active;
#   - the allowlist makes the start require the DNS-rebinding guard of the guide fetch: without it the service
#     refuses to start.
# Termination and cleanup (ADR-0090 decision 4), on the same configuration root: the service is stopped (a polite
# stop, forced only if the process is still there after 30 s; on Windows every stop is a hard one, the platform's
# normal stop). Then the process has ended, its port is released, and a new start on the same root is accepted, which
# it is only once the old process has released the root's lock (#349). The new process can write to the root (it
# creates an activation), and it serves the same governed read and the registered pack, so the state is intact. The
# 30 s bounds tell a hung process from a slow one; no stop is timed against a target.
# Start 2, under the container profile with every rule met but charter.container.allowed-hosts: the service must
# refuse to start, naming that property (the profile is read at run time, not when the image was built).
# Start 3, under the container profile with every setting it requires: the service starts and answers (the settings
# are bound and validated), and its health check
# answers {"status":"UP"} without the token.
#
# Portable bash and curl only, for Linux, macOS and Git Bash on Windows; times in milliseconds (perl where bash has
# no EPOCHREALTIME, as macOS's bash 3.2). Exits non-zero, printing the service's own output, on the first failed check.
set -euo pipefail

if [[ $# -lt 4 || $# -gt 6 ]]; then
  echo "usage: $0 <artifact> <service-version> <contract-version> <packs-contract-version> [max-start-seconds]" \
    "[target-seconds]" >&2
  exit 2
fi
artifact="$1"
service_version="$2"
contract_version="$3"
packs_contract_version="$4"
max_start="${5:-60}"
target="${6:-}"

if [[ ! -f "$artifact" ]]; then
  echo "error: no artifact at $artifact" >&2
  exit 1
fi
if [[ "$artifact" != *.jar ]]; then
  echo "error: $artifact is not a jar; the service is distributed as a jar only (ADR-0090)" >&2
  exit 2
fi

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
pid=""
log=""

# Stops the service: a polite kill, then a forced one if it is still running 30 s later (on Windows, taskkill on
# java.exe's Windows pid).
stopped_how=""
stop() {
  stopped_how="already exited"
  if [[ -n "$pid" ]] && kill -0 "$pid" 2> /dev/null; then
    # Git Bash ends java.exe with TerminateProcess: no shutdown hooks run, so a Windows stop is a hard one.
    local hard=""
    if [[ -r "/proc/$pid/winpid" ]]; then hard="hard (Windows terminates the process)"; fi
    kill "$pid" 2> /dev/null || true
    local waited=0
    while kill -0 "$pid" 2> /dev/null && (( waited < 300 )); do
      sleep 0.1
      waited=$(( waited + 1 ))
    done
    stopped_how="${hard:-politely}"
    if kill -0 "$pid" 2> /dev/null; then
      stopped_how="forcibly, after 30 s"
      if [[ -r "/proc/$pid/winpid" ]] && command -v taskkill > /dev/null 2>&1; then
        taskkill //F //PID "$(cat "/proc/$pid/winpid")" > /dev/null 2>&1 || true
      fi
      kill -9 "$pid" 2> /dev/null || true
    fi
    wait "$pid" 2> /dev/null || true
  fi
  pid=""
}
# A process that outlived stop could still hold a log open on Windows; cleanup never fails a passing run.
cleanup() {
  stop
  rm -rf "$work" 2> /dev/null || true
}
trap cleanup EXIT

fail() {
  echo "FAIL: $*" >&2
  if [[ -n "$log" && -f "$log" ]]; then
    echo "---- service output ($log) ----" >&2
    cat "$log" >&2
    echo "---- end of service output ----" >&2
  fi
  exit 1
}

# A path the service itself can read: on Windows, java.exe takes a Windows path.
native_path() {
  if command -v cygpath > /dev/null 2>&1; then cygpath -w "$1"; else printf '%s' "$1"; fi
}

# Milliseconds. bash 5 has EPOCHREALTIME; macOS's own bash 3.2 has not, and BSD date has no sub-second format, so it
# asks perl (part of macOS and of Git for Windows); whole seconds only where neither is there, and the run says so.
now_ms() {
  if [[ -n "${EPOCHREALTIME:-}" ]]; then
    local t="${EPOCHREALTIME/,/.}"
    printf '%s' "$(( ${t%.*} * 1000 + 10#$(printf '%.3s' "${t#*.}") ))"
  elif command -v perl > /dev/null 2>&1; then
    perl -MTime::HiRes=time -e 'printf "%d", time() * 1000'
  else
    printf '%s' "$(( $(date +%s) * 1000 ))"
  fi
}
if [[ -z "${EPOCHREALTIME:-}" ]] && ! command -v perl > /dev/null 2>&1; then
  echo "note: no millisecond clock here (no EPOCHREALTIME, no perl): times are whole seconds"
fi

start() { # start <log> <args...>: starts the jar in the background, without the JVM option variables
  log="$1"
  shift
  local java="java"
  if [[ -n "${JAVA_HOME:-}" ]]; then java="$JAVA_HOME/bin/java"; fi
  env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS \
    "$java" -jar "$(native_path "$artifact")" "$@" > "$log" 2>&1 &
  pid=$!
}

# curl straight to the loopback service, never through a proxy.
http() { # http <out-file> <curl args...>: prints the status code, 000 when nothing answers
  local code
  code="$(curl --noproxy '*' --silent --max-time 10 --output "$1" --write-out '%{http_code}' "${@:2}")" || true
  printf '%s' "${code:-000}"
}

port=""
for candidate in $(seq 18080 18099); do
  if [[ "$(http /dev/null "http://127.0.0.1:$candidate/")" == "000" ]]; then
    port="$candidate"
    break
  fi
done
[[ -n "$port" ]] || fail "no free port in 18080-18099"
base="http://127.0.0.1:$port/api/v1"

token="$(od -An -tx1 -N20 /dev/urandom | tr -d ' \n')"
[[ ${#token} -eq 40 ]] || fail "could not generate a 40-character token"
export CHARTER_TOKEN="$token"
# The header comes from a file (curl -H @file), so the token is on no command line.
printf 'Authorization: Bearer %s\n' "$token" > "$work/authorization"
auth="@$(native_path "$work/authorization")"

cp -R "$here/smoke/config-root" "$work/root"
root="$(native_path "$work/root")"

# Readiness: the first 200 from GET /info with the token, timed from the start. Each poll is timed from when it was
# sent: on Windows a refused loopback connect takes about 2 s, so a poll sent before the limit may return after it. A
# run fails only when a poll sent after the limit still gets no answer.
await_ready() { # await_ready <label>
  local began sent
  began="$(now_ms)"
  status="000"
  while :; do
    sent="$(now_ms)"
    status="$(http "$work/info.json" -H "$auth" "$base/info")"
    [[ "$status" == "200" ]] && break
    kill -0 "$pid" 2> /dev/null || fail "the service exited before it answered GET /info ($1)"
    if (( sent - began > max_start * 1000 )); then
      fail "no 200 from GET /info within ${max_start}s ($1; last status $status)"
    fi
    sleep 0.1
  done
  elapsed=$(( sent - began ))
  echo "ready: first answer after ${elapsed} ms ($1; limit ${max_start} s)"
  if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
    echo "- \`$(basename "$artifact")\`, $1: first answer to GET /info after ${elapsed} ms" >> "$GITHUB_STEP_SUMMARY"
  fi
  if [[ -n "$target" ]] && (( elapsed > target * 1000 )); then
    echo "::warning::$(basename "$artifact") answered GET /info after ${elapsed} ms ($1), later than ${target} s"
  fi
}

# The governed read: the context of the activation created in start 1, which lists the smoke pack's tactic in force.
governed_read() { # governed_read <label>
  status="$(http "$work/context.json" -H "$auth" "$base/activations/$activation/context")"
  [[ "$status" == "200" ]] || fail "GET /activations/$activation/context answered $status ($1): $(cat "$work/context.json")"
  [[ "$(cat "$work/context.json")" == *'"artifactId":"smoke-check"'* \
    && "$(cat "$work/context.json")" == *'"state":"active"'* ]] \
    || fail "the context does not list the smoke tactic in force ($1): $(cat "$work/context.json")"
}

echo "== Start 1: $artifact on port $port"
start "$work/start-1.log" "--server.port=$port" --configRootLocation "$root" \
  --charter.guide-fetch.allowed-hosts=example.org --charter.registration.enabled=true
await_ready "first start"

info="$(cat "$work/info.json")"
[[ "$info" == *"\"serviceVersion\":\"$service_version\""* ]] \
  || fail "GET /info does not report serviceVersion $service_version: $info"
[[ "$info" == *"\"contractVersion\":\"$contract_version\""* ]] \
  || fail "GET /info does not report contractVersion $contract_version: $info"
[[ "$info" == *"\"packsContractVersion\":\"$packs_contract_version\""* ]] \
  || fail "GET /info does not report packsContractVersion $packs_contract_version: $info"
[[ "$info" == *'"packSchemaVersions":[{"schema":'* ]] || fail "GET /info names no pack schema version: $info"
echo "ok: GET /info reports service $service_version, contract $contract_version, packs contract $packs_contract_version"

status="$(http "$work/unauthorized.json" "$base/info")"
[[ "$status" == "401" ]] || fail "GET /info without the token answered $status, not 401"
[[ "$(cat "$work/unauthorized.json")" == *'"status":401'* ]] \
  || fail "the 401 has no problem body: $(cat "$work/unauthorized.json")"
echo "ok: without the token, 401 with a problem body"

status="$(http "$work/tactics.json" -H "$auth" "$base/packs/smoke/artifacts?kind=tactic")"
[[ "$status" == "200" ]] || fail "GET /packs/smoke/artifacts?kind=tactic answered $status: $(cat "$work/tactics.json")"
[[ "$(cat "$work/tactics.json")" == *'"id":"smoke-check"'* ]] \
  || fail "the smoke pack's tactic is not served: $(cat "$work/tactics.json")"
echo "ok: the smoke pack is read, validated and served"

status="$(http "$work/incomplete.json" -X POST -H "$auth" -H 'Content-Type: application/json' \
  --data '{"schemaVersion":"1.0"}' "$base/packs/smoke/artifacts/directive")"
[[ "$status" == "400" && "$(cat "$work/incomplete.json")" == *'"status":400'* ]] \
  || fail "a directive missing its required members answered $status: $(cat "$work/incomplete.json")"
echo "ok: a body missing required members is a 400 problem"

status="$(http "$work/refused.json" -X POST -H "$auth" -H 'Content-Type: application/json' \
  --data '{"schemaVersion":"1.0","title":"Smoke","intent":"Smoke","enforcement":"required"}' \
  "$base/packs/smoke/artifacts/directive")"
[[ "$status" == "422" && "$(cat "$work/refused.json")" == *'"code":"validation_failed"'* ]] \
  || fail "a directive without an id answered $status: $(cat "$work/refused.json")"
echo "ok: a complete body without an id is a 422 validation_failed"
# A whole-pack registration is asynchronous: the PUT answers 202 and a status URI, which is polled to its end.
register_pack() { # register_pack <pack-id> <name> <media type> <archive file>
  local id="$1" name="$2" type="$3" archive="$4" location state=""
  status="$(http "$work/accepted.json" -D "$work/accepted.headers" -X PUT -H "$auth" -H "Content-Type: $type" \
    --data-binary "@$(native_path "$archive")" "$base/packs/$name")"
  [[ "$status" == "202" ]] || fail "PUT /packs/$name ($type) answered $status: $(cat "$work/accepted.json")"
  location="$(tr -d '\r' < "$work/accepted.headers" | sed -n 's/^[Ll]ocation: *//p' | head -n 1)"
  [[ "$location" == */api/v1/pack-registrations/* ]] || fail "the 202 of PUT /packs/$name has no status Location: $location"
  for _ in $(seq 1 200); do
    status="$(http "$work/registration.json" -H "$auth" "http://127.0.0.1:$port${location#http://127.0.0.1:$port}")"
    [[ "$status" == "200" ]] || fail "GET $location answered $status: $(cat "$work/registration.json")"
    case "$(cat "$work/registration.json")" in
      *'"state":"succeeded"'*) state="succeeded"; break ;;
      *'"state":"refused"'*) fail "the registration of $name was refused: $(cat "$work/registration.json")" ;;
    esac
    sleep 0.1
  done
  [[ "$state" == "succeeded" ]] || fail "the registration of $name did not end: $(cat "$work/registration.json")"
  [[ "$(cat "$work/registration.json")" == *'"outcome":"created"'* ]] \
    || fail "the registration of $name did not create the pack: $(cat "$work/registration.json")"
  status="$(http "$work/stored.json" -H "$auth" "$base/packs/$name")"
  [[ "$status" == "200" && "$(cat "$work/stored.json")" == *"\"descriptorPackId\":\"$id\""* ]] \
    || fail "GET /packs/$name answered $status: $(cat "$work/stored.json")"
}

mkdir -p "$work/upload"
for kind in gz zip; do
  if [[ "$kind" == "gz" ]]; then id="01ARWG13C0000000000000GZPK"; name="smoke-upload-gz"; else id="01ARWG13C0000000000000ZPPK"; name="smoke-upload-zip"; fi
  mkdir -p "$work/upload/$name/directives"
  printf 'pack_id: %s\npack_version: 1.0.0\nparent_pack: null\nname: %s\npack_level: org\n' "$id" "$name" > "$work/upload/$name/pack.yaml"
  printf 'schema_version: "1.0"\nid: UPLOADED\ntitle: Uploaded\nintent: Uploaded by the smoke check\nenforcement: required\n' \
    > "$work/upload/$name/directives/UPLOADED.directive.yaml"
done
(cd "$work/upload/smoke-upload-gz" && tar -czf "$work/upload/smoke-upload-gz.tar.gz" pack.yaml directives)
register_pack 01ARWG13C0000000000000GZPK smoke-upload-gz application/gzip "$work/upload/smoke-upload-gz.tar.gz"
echo "ok: a tar.gz upload is accepted (202), registered and read back"
if command -v zip > /dev/null 2>&1; then
  (cd "$work/upload/smoke-upload-zip" && zip -qr "$work/upload/smoke-upload-zip.zip" pack.yaml directives)
else
  (cd "$work/upload/smoke-upload-zip" && jar --create --no-manifest --file "$(native_path "$work/upload/smoke-upload-zip.zip")" pack.yaml directives)
fi
register_pack 01ARWG13C0000000000000ZPPK smoke-upload-zip application/zip "$work/upload/smoke-upload-zip.zip"
echo "ok: a zip upload is accepted (202), registered and read back"
echo "ok: the service started with a guide-fetch allowlist, so the DNS-rebinding guard is installed"

status="$(http "$work/activation.json" -X POST -H "$auth" -H 'Content-Type: application/json' \
  --data '{"schemaVersion":2,"packs":[{"packId":"smoke"}],"selected":{"tactic":["smoke-check"]}}' "$base/activations")"
[[ "$status" == "201" ]] || fail "POST /activations answered $status: $(cat "$work/activation.json")"
activation="$(grep -o '"activationId":"[^"]*"' "$work/activation.json" | head -n 1 | sed 's/^"activationId":"//; s/"$//')"
[[ -n "$activation" ]] || fail "the 201 of POST /activations names no activationId: $(cat "$work/activation.json")"
governed_read "first start"
echo "ok: a governed read: activation $activation is created, and its context lists the smoke tactic in force"

echo "== Termination and cleanup: stop the service, then start it again on the same configuration root"
stopped_pid="$pid"
stop
if kill -0 "$stopped_pid" 2> /dev/null; then fail "process $stopped_pid is still running after the stop"; fi
freed="$(now_ms)"
while [[ "$(http /dev/null "$base/info")" != "000" ]]; do
  (( $(now_ms) - freed <= 30000 )) || fail "port $port still answers 30 s after the process ended"
  sleep 0.1
done
echo "ok: the process ended (stopped ${stopped_how}), and port $port is released"
start "$work/restart.log" "--server.port=$port" --configRootLocation "$root" \
  --charter.guide-fetch.allowed-hosts=example.org --charter.registration.enabled=true
await_ready "restart"
echo "ok: a new start on the same root is accepted, so the old process released the root's lock"
status="$(http "$work/activation-2.json" -X POST -H "$auth" -H 'Content-Type: application/json' \
  --data '{"schemaVersion":2,"packs":[{"packId":"smoke"}]}' "$base/activations")"
[[ "$status" == "201" ]] || fail "after the restart, POST /activations answered $status: $(cat "$work/activation-2.json")"
echo "ok: after the restart, the root is writable"
governed_read "restart"
status="$(http "$work/stored.json" -H "$auth" "$base/packs/smoke-upload-gz")"
[[ "$status" == "200" ]] || fail "after the restart, GET /packs/smoke-upload-gz answered $status: $(cat "$work/stored.json")"
echo "ok: after the restart, the same governed read is served and the registered pack is still there"
stop

echo "== Start 2: the container profile without charter.container.allowed-hosts"
mkdir -p "$work/secrets"
SPRING_PROFILES_ACTIVE=container CHARTER_CONTAINER_SECRETS_DIR="$(native_path "$work/secrets")" \
  start "$work/start-2.log" "--server.port=$port" "--configRootLocation=$root"
began="$(now_ms)"
while kill -0 "$pid" 2> /dev/null; do
  if (( $(now_ms) - began > max_start * 1000 )); then
    fail "the service did not refuse the container profile within ${max_start}s"
  fi
  sleep 0.1
done
code=0
wait "$pid" || code=$?
pid=""
(( code != 0 )) || fail "the service exited 0 under the container profile without its allowed hosts"
grep -q "charter.container.allowed-hosts is required under the container profile" "$work/start-2.log" \
  || fail "the container profile's refusal is not the missing charter.container.allowed-hosts"
echo "ok: under the container profile the start is refused, naming charter.container.allowed-hosts"
log=""

echo "== Start 3: the container profile with every setting it requires"
SPRING_PROFILES_ACTIVE=container CHARTER_CONTAINER_SECRETS_DIR="$(native_path "$work/secrets")" \
  CHARTER_CONTAINER_ALLOWED_HOSTS="127.0.0.1,localhost" \
  start "$work/start-3.log" "--server.port=$port" "--configRootLocation=$root"
began="$(now_ms)"
while :; do
  sent="$(now_ms)"
  status="$(http "$work/container-info.json" -H "$auth" "$base/info")"
  [[ "$status" == "200" ]] && break
  kill -0 "$pid" 2> /dev/null || fail "the service exited under the container profile with every setting it requires"
  if (( sent - began > max_start * 1000 )); then
    fail "no 200 from GET /info under the container profile within ${max_start}s (last status $status)"
  fi
  sleep 0.1
done
[[ "$(cat "$work/container-info.json")" == *"\"serviceVersion\":\"$service_version\""* ]] \
  || fail "GET /info under the container profile: $(cat "$work/container-info.json")"
echo "ok: under the container profile with its settings the service starts and answers"
# The health check answers up or down without the token, and nothing more (ADR-0041 decision 7).
status="$(http "$work/container-health.json" "http://127.0.0.1:$port/actuator/health")"
[[ "$status" == "200" && "$(cat "$work/container-health.json")" == '{"status":"UP"}' ]] \
  || fail "GET /actuator/health without a token under the container profile: $status $(cat "$work/container-health.json")"
echo "ok: under the container profile the health check answers {\"status\":\"UP\"} without the token"
# The exemption is that one request: the info operation still needs the token, and no other endpoint answers.
status="$(http /dev/null "$base/info")"
[[ "$status" == "401" ]] || fail "GET /info without a token under the container profile: $status, not 401"
status="$(http /dev/null -H "$auth" "http://127.0.0.1:$port/actuator/env")"
[[ "$status" == "404" ]] || fail "GET /actuator/env with the token under the container profile: $status, not 404"
echo "ok: under the container profile only the health check skips the token, and /actuator/env is not exposed"
stop
log=""

echo "smoke: all checks passed for $(basename "$artifact")"
