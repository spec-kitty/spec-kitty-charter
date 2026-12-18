#!/usr/bin/env bash
# Starts a built charter service, native executable or jar, and checks that it answers (ADR-0046 decision 5).
#
# Usage: scripts/release/smoke-service.sh <artifact> <service-version> <contract-version> <packs-contract-version> \
#          [max-start-seconds] [target-seconds]
#
#   <artifact>          a native executable, or a Spring Boot jar (run with `java -jar`, Java 25 on PATH or JAVA_HOME)
#   <service-version>   the serviceVersion GET /info must report (gradle.properties `version`)
#   <contract-version>  the contractVersion GET /info must report (info.version of contracts/charter/openapi.yaml)
#   <packs-contract-version>  the packsContractVersion GET /info must report: the packs contract the build resolved
#                       (build-logic's PacksContractRelease), as the `packs` line of the contract-version.properties it
#                       wrote under service/packs/build/generated/contract-version
#   max-start-seconds   how long the first answer may take before the check fails; default 60
#   target-seconds      the start time aimed for (NFR-001); a later first answer is reported as a warning, not a failure
#
# Start 1, with a token (CHARTER_TOKEN), the smoke pack (scripts/release/smoke/config-root) and a guide-fetch allowlist:
#   - GET /api/v1/info answers 200 with both versions, within the limit; the time is printed;
#   - without the token it answers 401 with a problem body (a body written outside a controller);
#   - GET /api/v1/packs/smoke/artifacts?kind=tactic serves the pack's tactic (the pack is read and validated);
#   - a directive body missing its required members is a 400 problem, and a complete one without an id is a 422
#     validation_failed (binding, Bean Validation and the domain's refusal);
#   - registration is switched on (charter.registration.enabled, off by default): a tar.gz and a zip upload of a pack
#     (PUT /api/v1/packs/{packId}) are each answered 202 with a status URI, and polling it ends `succeeded` with the
#     outcome `created` (the archive extractor, the registration job, the status read and the registration DTOs, which
#     in a native executable need their reflection hints), and the stored pack is read back with GET /packs/{packId};
#   - the allowlist makes the start require the DNS-rebinding guard of the guide fetch: without it the service
#     refuses to start.
# Start 2, under the container profile with every rule met but charter.container.allowed-hosts: the service must
# refuse to start, naming that property (the profile is read at run time, not when the image was built).
# Start 3, under the container profile with every setting it requires: the service starts and answers (the settings
# are bound and validated, which in a native executable needs the validator's reflection hints), and its health check
# answers {"status":"UP"} without the token.
# With SMOKE_CHECK_SHUTDOWN=1, start 3 then ends with SIGTERM: the service must exit within 10 s, with status 0 or 143,
# rather than be killed (the macOS jar journey, ADR-0090).
#
# Portable bash and curl only, for Linux, macOS and Git Bash on Windows. Exits non-zero, printing the service's own
# output, on the first failed check.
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
target="${6:-$max_start}"

if [[ ! -f "$artifact" ]]; then
  echo "error: no artifact at $artifact" >&2
  exit 1
fi

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
pid=""
log=""

# Stops the service within 10 s: a polite kill, then a forced one (on Windows, taskkill on the native process).
stop() {
  if [[ -n "$pid" ]] && kill -0 "$pid" 2> /dev/null; then
    kill "$pid" 2> /dev/null || true
    local waited=0
    while kill -0 "$pid" 2> /dev/null && (( waited < 100 )); do
      sleep 0.1
      waited=$(( waited + 1 ))
    done
    if kill -0 "$pid" 2> /dev/null; then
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

# A path the service itself can read: on Windows a native executable takes a Windows path.
native_path() {
  if command -v cygpath > /dev/null 2>&1; then cygpath -w "$1"; else printf '%s' "$1"; fi
}

# Milliseconds. bash 5 has EPOCHREALTIME; macOS's own bash 3.2 has not, and BSD date has no sub-second format, so it
# asks perl (part of macOS), and falls back to whole seconds only where neither is there.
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

start() { # start <log> <args...>: starts the artifact in the background
  log="$1"
  shift
  case "$artifact" in
    *.jar)
      local java="java"
      if [[ -n "${JAVA_HOME:-}" ]]; then java="$JAVA_HOME/bin/java"; fi
      "$java" -jar "$(native_path "$artifact")" "$@" > "$log" 2>&1 &
      ;;
    *) "$artifact" "$@" > "$log" 2>&1 & ;;
  esac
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

echo "== Start 1: $artifact on port $port"
start "$work/start-1.log" "--server.port=$port" --configRootLocation "$root" \
  --charter.guide-fetch.allowed-hosts=example.org --charter.registration.enabled=true
began="$(now_ms)"
status="000"
# Each poll is timed from when it was sent: on Windows a refused loopback connect takes about 2 s, so a poll sent
# before the limit may return after it. A run fails only when a poll sent after the limit still gets no answer.
while :; do
  sent="$(now_ms)"
  status="$(http "$work/info.json" -H "$auth" "$base/info")"
  [[ "$status" == "200" ]] && break
  kill -0 "$pid" 2> /dev/null || fail "the service exited before it answered GET /info"
  if (( sent - began > max_start * 1000 )); then
    fail "no 200 from GET /info within ${max_start}s (last status $status)"
  fi
  sleep 0.1
done
elapsed=$(( sent - began ))
echo "first answer after ${elapsed} ms (target ${target} s, limit ${max_start} s)"
if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  echo "- \`$(basename "$artifact")\`: first answer to GET /info after ${elapsed} ms (target ${target} s)" >> "$GITHUB_STEP_SUMMARY"
fi
if (( elapsed > target * 1000 )); then
  echo "::warning::$(basename "$artifact") answered GET /info after ${elapsed} ms, later than the ${target} s target"
fi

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
if [[ "${SMOKE_CHECK_SHUTDOWN:-}" == 1 ]]; then
  # The jar journey's shutdown (ADR-0090): a polite stop must end the service, without the forced kill stop() falls
  # back to. SIGTERM runs the JVM's shutdown hooks; such an exit reports 143 (128 + 15), or 0.
  echo "== Shutdown: SIGTERM, and the service must exit within 10 s"
  kill -TERM "$pid" 2> /dev/null || fail "the service was not running at shutdown"
  stopped="$(now_ms)"
  while kill -0 "$pid" 2> /dev/null; do
    (( $(now_ms) - stopped <= 10000 )) || fail "the service did not exit within 10 s of SIGTERM"
    sleep 0.1
  done
  code=0
  wait "$pid" || code=$?
  pid=""
  [[ "$code" == 0 || "$code" == 143 ]] || fail "the service exited $code after SIGTERM, not 0 or 143"
  echo "ok: the service exited $(( $(now_ms) - stopped )) ms after SIGTERM, with status $code"
else
  stop
fi
log=""

echo "smoke: all checks passed for $(basename "$artifact")"
