#!/usr/bin/env bash
# Quickstart run (journey J11): a consumer with only the service jar goes from nothing to a running charter service
# with packs and an activation, following docs/guides/run-the-service.md step by step, in a fresh temporary directory.
#
#   scripts/usability/quickstart.sh [--jar <path>] [--path a|b|both] [--keep]
#
# Path a places the example packs built-in and org-base in <config-root>/packs/ before the start. Path b places only
# built-in and registers org-base at run time through POST /api/v1/packs with a filesystem source. Each path creates
# an activation and reads its effective directives. Every step is checked; the run prints each path's count of consumer
# steps and its wall time from the start of the service to the first effective read. It exits 0 only when every check
# of every path it ran holds. The last line is a one-line summary.
#
# Needs bash 3.2 or later (macOS's own bash works), Java 25, curl, jq, openssl and python3; BSD or GNU userland.

set -u -o pipefail

HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
REPO=$(cd "$HERE/../.." && pwd)
EXAMPLES="$REPO/service/packs/src/testFixtures/resources/example-packs"

JAR=""
WHICH="both"
KEEP=0
while (($#)); do
    case "$1" in
        --jar) [[ $# -ge 2 && $2 != --* ]] || { sed -n '2,12p' "$0" >&2; exit 2; }; JAR=$2; shift 2 ;;
        --path) [[ $# -ge 2 && $2 =~ ^(a|b|both)$ ]] || { sed -n '2,12p' "$0" >&2; exit 2; }; WHICH=$2; shift 2 ;;
        --keep) KEEP=1; shift ;;
        -h | --help) sed -n '2,12p' "$0"; exit 0 ;;
        *) sed -n '2,12p' "$0" >&2; exit 2 ;;
    esac
done

for tool in java curl jq openssl python3; do
    command -v "$tool" >/dev/null || { echo "error: $tool is required" >&2; exit 2; }
done

FAILED=0
PID=""
say() { printf '%s\n' "$*"; }
check() { # check <step> <description> <condition-exit-status>
    if [[ $3 -eq 0 ]]; then say "  ok   $1 $2"; else say "  FAIL $1 $2"; FAILED=$((FAILED + 1)); fi
}
# Seconds since the epoch, and the seconds between two such stamps, through python3: portable to BSD userland.
now() { python3 -c 'import time; print(time.time())'; }
since() { python3 -c 'import sys; print("%.1f" % (float(sys.argv[2]) - float(sys.argv[1])))' "$1" "$2"; }
stop() {
    if [[ -n $PID ]] && kill -0 "$PID" 2>/dev/null; then
        kill "$PID" && wait "$PID" 2>/dev/null
    fi
    PID=""
}
trap stop EXIT

# Step 1 of each path: get the jar. Not timed: a consumer downloads it once.
if [[ -z $JAR ]]; then
    say "building the service jar (./gradlew :deployable:bootJar)"
    (cd "$REPO" && ./gradlew --console=plain -q :deployable:bootJar) || { echo "error: the jar did not build" >&2; exit 1; }
    JAR=$(ls "$REPO"/service/deployable/build/libs/deployable-*.jar | grep -v -- '-plain' | head -n 1)
fi
[[ -f $JAR ]] || { echo "error: no jar at $JAR" >&2; exit 2; }
JAR=$(cd "$(dirname "$JAR")" && pwd)/$(basename "$JAR")
say "jar: $JAR"

free_port() { python3 -c 'import socket; s=socket.socket(); s.bind(("127.0.0.1",0)); print(s.getsockname()[1])'; }

# run_path <a|b>: the guide's steps in a fresh directory; prints the step count and the time to the first effective read.
run_path() {
    local path=$1 work steps=1 port base started first_read code body location status_url state
    work=$(mktemp -d "${TMPDIR:-/tmp}/charter-quickstart-$path.XXXXXX")
    say ""
    say "path $path in $work"
    local major
    major=$(java -version 2>&1 | sed -n -E 's/.*version "([0-9]+).*/\1/p' | head -n 1)
    check 1 "have the jar and Java 25 or later (Java $major)" $([[ -f $JAR && ${major:-0} -ge 25 ]]; echo $?)

    # Step 2: a token of at least 32 characters, kept in a file only the user can read.
    steps=$((steps + 1))
    (umask 077 && openssl rand -hex 32 >"$work/token")
    local token
    token=$(cat "$work/token")
    check 2 "make a token" $([[ ${#token} -ge 32 ]]; echo $?)
    printf 'header = "Authorization: Bearer %s"\n' "$token" >"$work/curl.cfg"
    chmod 600 "$work/curl.cfg"

    # Step 3: place the packs. A built-in pack is always placed; on path a the org pack is placed too.
    steps=$((steps + 1))
    mkdir -p "$work/charter/packs"
    cp -R "$EXAMPLES/built-in" "$work/charter/packs/built-in"
    if [[ $path == a ]]; then
        cp -R "$EXAMPLES/org-base" "$work/charter/packs/org-base"
    else
        mkdir -p "$work/sources"
        cp -R "$EXAMPLES/org-base" "$work/sources/org-base"
    fi
    check 3 "place the packs in <config-root>/packs" $([[ -f $work/charter/packs/built-in/pack.yaml ]]; echo $?)

    # Step 4: start the service on a port of our choosing, with the configuration root.
    steps=$((steps + 1))
    port=$(free_port)
    base="http://127.0.0.1:$port/api/v1"
    local extra=()
    if [[ $path == b ]]; then
        extra=(--charter.registration.enabled=true --charter.pack-sources.filesystem.enabled=true
            "--charter.pack-sources.filesystem.root=$work/sources")
    fi
    started=$(now)
    (cd "$work" && CHARTER_WORKTREE_TOKEN=$token exec java -jar "$JAR" --configRootLocation="$work/charter" \
        --server.port="$port" ${extra[@]+"${extra[@]}"} >"$work/service.log" 2>&1) &
    PID=$!
    local up=1
    for _ in $(seq 1 240); do
        if curl -s -o /dev/null -K "$work/curl.cfg" "$base/" 2>/dev/null; then up=0; break; fi
        kill -0 "$PID" 2>/dev/null || break
        sleep 0.25
    done
    check 4 "start the service (up after $(since "$started" "$(now)") s)" $up
    if ((up != 0)); then tail -n 20 "$work/service.log"; stop; return; fi
    grep -q "Packs are read from $work/charter/packs/<pack>/" "$work/service.log"
    check 4 "the log says where the packs are read from" $?

    # Step 5: the root, also without the trailing slash.
    steps=$((steps + 1))
    code=$(curl -s -o /dev/null -w '%{http_code} %{redirect_url}' -K "$work/curl.cfg" "${base}")
    check 5 "GET /api/v1 redirects to the root ($code)" $([[ $code == "308 http://127.0.0.1:$port/api/v1/" ]]; echo $?)
    body=$(curl -s -L -K "$work/curl.cfg" "$base")
    check 5 "the root links the offering and the activations" \
        $(jq -e '._links.offering and ._links.activations.method == "POST"' <<<"$body" >/dev/null; echo $?)

    # Path b, step 6: register the org pack from the filesystem source and wait until it is registered.
    if [[ $path == b ]]; then
        steps=$((steps + 1))
        local headers="$work/headers"
        body=$(curl -s -D "$headers" -K "$work/curl.cfg" -H 'Content-Type: application/json' \
            -d '{"kind":"filesystem","packId":"org-base","path":"org-base"}' "$base/packs")
        location=$(tr -d '\r' <"$headers" | awk -F': ' 'tolower($1)=="location"{print $2}')
        check 6 "POST /packs answers 202 with a status to poll" \
            $([[ $(head -n 1 "$headers") == *" 202"* && -n $location ]]; echo $?)
        status_url="http://127.0.0.1:$port$location"
        state=""
        for _ in $(seq 1 120); do
            state=$(curl -s -K "$work/curl.cfg" "$status_url" | jq -r '.state')
            [[ $state == pending || $state == running ]] || break
            sleep 0.25
        done
        check 6 "the registration ends succeeded ($state)" $([[ $state == succeeded ]]; echo $?)
    fi

    # Next step: the offering lists both packs.
    steps=$((steps + 1))
    body=$(curl -s -K "$work/curl.cfg" "$base/offering")
    check $steps "the offering lists built-in and org-base" \
        $(jq -e '[.packs[].packId] | (index("built-in") != null) and (index("org-base") != null)' <<<"$body" \
            >/dev/null; echo $?)

    # Next step: create an activation over org-base and what it builds on.
    steps=$((steps + 1))
    body=$(curl -s -w '\n%{http_code}' -K "$work/curl.cfg" -H 'Content-Type: application/json' -d '{
        "schemaVersion": 2,
        "packs": [{"packId": "org-base"}],
        "selected": {"directive": ["DIRECTIVE_001", "DIRECTIVE_003"], "agent_profile": ["java-jenny"]}
      }' "$base/activations")
    code=${body##*$'\n'}
    body=${body%$'\n'*}
    check $steps "POST /activations answers 201 ($code)" $([[ $code == 201 ]]; echo $?)
    local artifacts
    artifacts=$(jq -r '._links.artifacts.href // empty' <<<"$body")

    # Last step: read the effective directives through the activation's artifacts link.
    steps=$((steps + 1))
    body=$(curl -s -w '\n%{http_code}' -K "$work/curl.cfg" \
        "http://127.0.0.1:$port${artifacts%%\{*}?kind=directive")
    first_read=$(now)
    code=${body##*$'\n'}
    body=${body%$'\n'*}
    check $steps "the effective directives answer 200 ($code)" $([[ $code == 200 ]]; echo $?)
    check $steps "DIRECTIVE_001 and DIRECTIVE_003 are in force" \
        $(jq -e '[.items[] | select(.state == "active") | .artifactId] | (index("DIRECTIVE_001") != null)
            and (index("DIRECTIVE_003") != null)' <<<"$body" >/dev/null; echo $?)

    local elapsed
    elapsed=$(since "$started" "$first_read")
    say "path $path: $steps consumer steps; ${elapsed} s from the start of the service to the first effective read"
    eval "STEPS_$path=$steps; TIME_$path=$elapsed"
    stop
    if ((KEEP == 0)); then rm -rf "$work"; else say "kept $work"; fi
}

STEPS_a="-"; TIME_a="-"; STEPS_b="-"; TIME_b="-"
[[ $WHICH == a || $WHICH == both ]] && run_path a
[[ $WHICH == b || $WHICH == both ]] && run_path b

say ""
if ((FAILED == 0)); then
    say "RESULT pass path-a=${STEPS_a} steps/${TIME_a}s path-b=${STEPS_b} steps/${TIME_b}s"
    exit 0
fi
say "RESULT fail checks-failed=$FAILED path-a=${STEPS_a} steps/${TIME_a}s path-b=${STEPS_b} steps/${TIME_b}s"
exit 1
