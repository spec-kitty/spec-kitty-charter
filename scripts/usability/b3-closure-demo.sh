#!/usr/bin/env bash
# Closure demo (#704, rulings B3-1 to B3-5): a client's calls that show identifier collision judged per closure.
#
#   scripts/usability/b3-closure-demo.sh [--jar <path>] [--keep]
#
# It starts the service on a fresh configuration root (loopback, port 0, a random token, registration on), registers
# three org packs through POST /packs (u, unrelated; v1 and v3, which both define directive:C1) and shows:
#   1. an activation keeps its governance (closure, in-force set, revision) after an unrelated pack registers;
#   2. an activation write naming an incompatible combination answers 422 pack_sibling_conflict, and a write that
#      names no packs answers 422 activation_invalid at /packs;
#   3. the offering still serves when two unrelated packs collide, and reports the closure that fails (w, which
#      depends on both, put into the configuration behind the service's back since its registration is refused).
# Exit 0 when every check holds, 1 when one fails, 2 on a usage error, 3 when the service cannot be built or started.

set -u -o pipefail

HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
REPO=$(cd "$HERE/../.." && pwd)
JAR=""
KEEP=0
while [[ $# -gt 0 ]]; do
    case $1 in
        --jar) [[ $# -ge 2 ]] || { echo "usage: $0 [--jar <path>] [--keep]" >&2; exit 2; }; JAR=$2; shift 2 ;;
        --keep) KEEP=1; shift ;;
        -h|--help) sed -n '2,13p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "usage: $0 [--jar <path>] [--keep]" >&2; exit 2 ;;
    esac
done
for tool in curl jq; do
    command -v "$tool" >/dev/null 2>&1 || { echo "error: $tool is required" >&2; exit 2; }
done
if [[ -z ${JAVA_HOME:-} && -d /usr/lib/jvm/temurin-25 ]]; then export JAVA_HOME=/usr/lib/jvm/temurin-25; fi
JAVA=java
[[ -n ${JAVA_HOME:-} ]] && JAVA="$JAVA_HOME/bin/java"

WORK=$(mktemp -d "${TMPDIR:-/tmp}/b3-closure-demo.XXXXXX") || exit 2
chmod 700 "$WORK"
: >"$WORK/.made-by-b3-closure-demo"
CONFIG="$WORK/config"
SOURCES="$WORK/sources"
CURL_CFG="$WORK/curl.cfg"
mkdir -p "$CONFIG/packs" "$SOURCES"
SERVER_PID=""
FAILED=0
SEQ=0

cleanup() {
    if [[ -n $SERVER_PID ]] && kill -0 "$SERVER_PID" 2>/dev/null; then
        if [[ $KEEP -eq 1 ]]; then
            echo "kept: the service runs as pid $SERVER_PID on $BASE; curl -K $CURL_CFG $BASE/api/v1/offering"
            return
        fi
        kill "$SERVER_PID" 2>/dev/null
        wait "$SERVER_PID" 2>/dev/null
    fi
    if [[ $KEEP -eq 0 && -f $WORK/.made-by-b3-closure-demo ]]; then rm -rf -- "$WORK"; fi
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

say() { printf '%s\n' "$*"; }
check() { # label actual expected
    if [[ $2 == "$3" ]]; then
        printf '  [OK]   %s: %s\n' "$1" "$2"
    else
        printf '  [FAIL] %s: %s, expected %s\n' "$1" "$2" "$3"
        FAILED=$((FAILED + 1))
    fi
}

# HTTP: the token goes in a curl options file, never in an argument list.
http() { # method path [json-body]; sets STATUS and BODY (a file)
    local method=$1 path=$2 data=${3:-}
    BODY="$WORK/body.$((++SEQ))"
    local args=(-g -sS -K "$CURL_CFG" -o "$BODY" -w '%{http_code}' -X "$method" -H 'Accept: application/json')
    if [[ -n $data ]]; then args+=(-H 'Content-Type: application/json' --data-binary "$data"); fi
    STATUS=$(curl "${args[@]}" "$BASE/api/v1$path" 2>"$WORK/curl.err") || STATUS=000
}
show() { # the answer, compacted
    printf '         %s %s\n' "$STATUS" "$(jq -c "${1:-.}" "$BODY" 2>/dev/null | cut -c1-400)"
}

# ---------------------------------------------------------------------------------------------------------------
# Packs: u (U1), v1 (C1), v3 (C1), and w, which depends on v1 and v3. None of u, v1, v3 depends on another.

pack() { # dir pack_id name [depends_on pack_id...]
    local dir="$SOURCES/$1" id=$2 name=$3
    shift 3
    mkdir -p "$dir/directives"
    {
        printf 'pack_id: %s\npack_version: 1.0.0\nparent_pack: null\nname: %s\npack_level: org\n' "$id" "$name"
        if [[ $# -gt 0 ]]; then
            printf 'depends_on:\n'
            for dep in "$@"; do printf -- "- pack_id: %s\n  range: '>=1.0.0'\n" "$dep"; done
        fi
    } >"$dir/pack.yaml"
}
directive() { # dir id title
    printf "schema_version: '1.0'\nid: %s\ntitle: %s\nintent: Show the closure rule\nenforcement: required\n" "$2" "$3" \
        >"$SOURCES/$1/directives/$2.directive.yaml"
}
U=01M4P01D5TWB5FKZGNNQG3943R
V1=01M4P01D5TWB5FKZGNNQG3943S
V3=01M4P01D5TWB5FKZGNNQG3943T
W=01M4P01D5TWB5FKZGNNQG3943V
pack u "$U" u
directive u U1 "Unrelated"
pack v1 "$V1" v1
directive v1 C1 "The first C1"
pack v3 "$V3" v3
directive v3 C1 "The second C1"
pack w "$W" w "$V1" "$V3"

# ---------------------------------------------------------------------------------------------------------------
# Build and start.

if [[ -z $JAR ]]; then
    say "== build :deployable:bootJar"
    (cd "$REPO" && ./gradlew --console=plain -q --max-workers=1 :deployable:bootJar) >"$WORK/gradle.log" 2>&1 ||
        { tail -20 "$WORK/gradle.log" >&2; exit 3; }
    JAR=$(ls -t "$REPO"/service/deployable/build/libs/deployable-*.jar 2>/dev/null | grep -v -- '-plain' | head -1)
fi
[[ -f $JAR ]] || { echo "error: no jar at '$JAR'" >&2; exit 3; }
token=$(head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n')
printf 'header = "Authorization: Bearer %s"\n' "$token" >"$CURL_CFG"
chmod 600 "$CURL_CFG"
say "== start the service ($(basename "$JAR"), sha256 $(sha256sum -- "$JAR" | cut -c1-12))"
CHARTER_WORKTREE_TOKEN=$token "$JAVA" -jar "$JAR" \
    --configRootLocation="$CONFIG" --server.port=0 --server.address=127.0.0.1 \
    --charter.registration.enabled=true \
    --charter.pack-sources.filesystem.enabled=true \
    --charter.pack-sources.filesystem.root="$SOURCES" >"$WORK/service.log" 2>&1 &
SERVER_PID=$!
port=""
for _ in $(seq 1 240); do
    port=$(sed -n 's/.*Tomcat started on port \([0-9]*\).*/\1/p' "$WORK/service.log" | head -1)
    [[ -n $port ]] && break
    kill -0 "$SERVER_PID" 2>/dev/null || { grep -i -E 'ERROR' "$WORK/service.log" | head -5 >&2; exit 3; }
    sleep 0.5
done
[[ -n $port ]] || { echo "error: the service reported no port in 120 s" >&2; exit 3; }
BASE="http://127.0.0.1:$port"
say "   listening on $BASE"

register() { # packId: POST /packs from the filesystem source, polled to its end; prints the end state
    http POST /packs "$(jq -nc --arg i "$1" '{kind: "filesystem", packId: $i, path: $i}')"
    if [[ $STATUS != 202 ]]; then
        REGISTRATION="$STATUS"
        show
        return
    fi
    local self
    self=$(jq -r '._links.self.href' "$BODY" | sed 's#^/api/v1##')
    for _ in $(seq 1 240); do
        http GET "$self"
        REGISTRATION=$(jq -r .state "$BODY")
        case $REGISTRATION in succeeded|refused) break ;; esac
        sleep 0.25
    done
}

# ---------------------------------------------------------------------------------------------------------------
say ""
say "== 1. An activation keeps its governance after an unrelated pack registers (B3-4)"
register u
check "register u" "$REGISTRATION" succeeded
http PUT /activations/gov '{"schemaVersion": 2, "packs": [{"packId": "u"}], "selected": {"directive": ["U1"]}}'
show '{revision, packs: .config.packs}'
check "PUT /activations/gov naming u" "$STATUS" 201
REVISION=$(jq -r .revision "$BODY")
http GET "/activations/gov/artifacts?kind=directive"
IN_FORCE=$(jq -c '[.items[] | "\(.kind):\(.id // .artifactId)"]' "$BODY")
say "         in force: $IN_FORCE"
http GET /activations/gov/packs
CLOSURE=$(jq -c '[.packs[].packId]' "$BODY")
say "         closure:  $CLOSURE"
say "   -- register v1 and v3, which both define directive:C1 and share no closure with u or each other"
register v1
check "register v1" "$REGISTRATION" succeeded
register v3
check "register v3" "$REGISTRATION" succeeded
http GET /activations/gov
check "GET /activations/gov: status" "$STATUS" 200
check "GET /activations/gov: revision unchanged" "$(jq -r .revision "$BODY")" "$REVISION"
http GET "/activations/gov/artifacts?kind=directive"
check "in-force directives unchanged" "$(jq -c '[.items[] | "\(.kind):\(.id // .artifactId)"]' "$BODY")" "$IN_FORCE"
http GET /activations/gov/packs
check "closure unchanged" "$(jq -c '[.packs[].packId]' "$BODY")" "$CLOSURE"
http GET /packs/u/artifacts/directive/U1/references
check "GET /packs/u/artifacts/directive/U1/references (u's own closure, B3-2)" "$STATUS" 200

say ""
say "== 2. An activation write naming an incompatible combination is refused 422 (B3-5)"
http PUT /activations/both '{"schemaVersion": 2, "packs": [{"packId": "v1"}, {"packId": "v3"}]}'
show '{status, code, detail, packs: [.packs[].packId]}'
check "PUT /activations/both naming v1 and v3: status" "$STATUS" 422
check "PUT /activations/both naming v1 and v3: code" "$(jq -r .code "$BODY")" pack_sibling_conflict
http GET /activations/both
check "nothing stored: GET /activations/both" "$STATUS" 404
http POST /activations '{"schemaVersion": 2, "packs": [{"packId": "v3"}, {"packId": "v1"}]}'
check "POST /activations naming v3 and v1: status" "$STATUS" 422
check "POST /activations naming v3 and v1: code" "$(jq -r .code "$BODY")" pack_sibling_conflict
http PUT /activations/implicit '{"schemaVersion": 2, "selected": {"directive": ["C1"]}}'
show '{status, code, violations}'
check "PUT naming no packs: status (B3-4, no implicit every-pack closure)" "$STATUS" 422
check "PUT naming no packs: pointer" "$(jq -r '.violations[0].pointer' "$BODY")" /packs
http PUT /activations/one '{"schemaVersion": 2, "packs": [{"packId": "v1"}], "selected": {"directive": ["C1"]}}'
check "PUT /activations/one naming v1 alone" "$STATUS" 201

say ""
say "== 3. The offering serves when two unrelated packs collide, and reports the closure that fails (B3-3)"
http GET /offering
show '{packs: [.packs[].packId], refusedClosures}'
check "GET /offering: status" "$STATUS" 200
check "GET /offering: served" "$(jq -c '[.packs[].packId]' "$BODY")" '["u","v1","v3"]'
check "GET /offering: refused closures" "$(jq -c '.refusedClosures | length' "$BODY")" 0
say "   -- register w, which depends on v1 and v3: its own closure does not compose"
register w
check "register w" "$REGISTRATION" refused
say "         $(jq -c '{state, code: .problem.code, detail: .problem.detail}' "$BODY" | cut -c1-300)"
say "   -- put w into the configuration root behind the service's back, as a hand-placed pack would be"
U_DIR=$(dirname "$(grep -l "^pack_id: $U" -r "$CONFIG" --include=pack.yaml | head -1)")
cp -R "$SOURCES/w" "$(dirname "$U_DIR")/w"
http GET /offering
show '{packs: [.packs[].packId], refusedClosures: [.refusedClosures[] | {root, code, packs: [.packs[].packId]}]}'
check "GET /offering: status" "$STATUS" 200
check "GET /offering: served" "$(jq -c '[.packs[].packId]' "$BODY")" '["u","v1","v3"]'
check "GET /offering: refused closure root" "$(jq -r '.refusedClosures[0].root' "$BODY")" w
check "GET /offering: refused closure code" "$(jq -r '.refusedClosures[0].code' "$BODY")" pack_sibling_conflict
http GET /packs/u/artifacts/directive/U1/references
check "GET /packs/u/.../references still answers" "$STATUS" 200
http GET "/activations/one/artifacts?kind=directive"
check "the activation naming v1 still reads" "$STATUS" 200

say ""
if [[ $FAILED -eq 0 ]]; then
    say "RESULT PASS checks failed=0 jar=$(sha256sum -- "$JAR" | cut -c1-12)"
    exit 0
fi
say "RESULT FAIL checks failed=$FAILED jar=$(sha256sum -- "$JAR" | cut -c1-12)"
exit 1
