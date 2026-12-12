#!/usr/bin/env bash
# Scoped tokens demo (B2, issue #127, ADR-0087): one service, the local token and three scoped tokens.
#
#   scripts/usability/b2-scoped-tokens-demo.sh [--jar <path>] [--keep]
#
# It starts the service over the charter's example packs built-in and org-base, with registration on, CHARTER_TOKEN
# (every scope) and CHARTER_SCOPED_TOKENS naming three tokens by their SHA-256 digests: consumer (offering:read
# activation:read), publisher (offering:read offering:publish) and modifier (activation:read activation:modify).
# It shows, against the built jar:
#   - the consumer, which holds no publish scope, is refused a registration: 403 scope_missing, with
#     WWW-Authenticate: Bearer error="insufficient_scope", scope="offering:publish";
#   - the publisher registers a pack and polls the registration to its end, and is refused the activations;
#   - the consumer reads the offering, the registered pack and an activation;
#   - the modifier selects an artifact, but cannot re-point the activation's packs (403, activation:compose), and the
#     packs stay as they were.
# It exits 0 only when every check holds. The last line is a one-line summary.
set -euo pipefail

HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
REPO=$(cd "$HERE/../.." && pwd)
JAR=""
KEEP=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --jar) JAR=${2:?--jar needs a path}; shift 2 ;;
        --keep) KEEP=1; shift ;;
        -h|--help) sed -n '2,17p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
done
for tool in curl jq java tar sha256sum od; do
    command -v "$tool" >/dev/null || { echo "error: $tool is required" >&2; exit 2; }
done

WORK=$(mktemp -d)
SERVER_PID=""
cleanup() {
    [[ -n $SERVER_PID ]] && kill "$SERVER_PID" 2>/dev/null || true
    if [[ $KEEP -eq 0 ]]; then rm -rf "$WORK"; else echo "work directory kept: $WORK"; fi
}
trap cleanup EXIT

if [[ -z $JAR ]]; then
    echo "== build :deployable:bootJar"
    (cd "$REPO" && ./gradlew --max-workers=1 -q :deployable:bootJar) >"$WORK/gradle.log" 2>&1 ||
        { tail -20 "$WORK/gradle.log" >&2; exit 3; }
    JAR=$(ls -t "$REPO"/service/deployable/build/libs/deployable-*.jar | grep -v -- '-plain' | head -1)
fi

EXAMPLES="$REPO/service/packs/src/testFixtures/resources/example-packs"
mkdir -p "$WORK/config/packs"
cp -R "$EXAMPLES/built-in" "$EXAMPLES/org-base" "$WORK/config/packs/"

# Each token goes to its client in a curl config file only; the service is given the local token in the environment
# and the others as digests, never as tokens.
new_token() { od -An -tx1 -N32 /dev/urandom | tr -d ' \n'; }
digest() { printf '%s' "$1" | sha256sum | cut -d' ' -f1; }
declare -A TOKENS
for holder in local consumer publisher modifier; do
    TOKENS[$holder]=$(new_token)
    printf 'header = "Authorization: Bearer %s"\n' "${TOKENS[$holder]}" >"$WORK/$holder.cfg"
    chmod 600 "$WORK/$holder.cfg"
done
SCOPED="consumer sha256:$(digest "${TOKENS[consumer]}") offering:read activation:read
publisher sha256:$(digest "${TOKENS[publisher]}") offering:read offering:publish
modifier sha256:$(digest "${TOKENS[modifier]}") activation:read activation:modify"
echo "== the scoped tokens the service is given (names, digests and scopes; never a token)"
sed 's/sha256:\(.\{12\}\)[0-9a-f]*/sha256:\1.../; s/^/   /' <<<"$SCOPED"

echo "== start the service ($JAR)"
CHARTER_TOKEN=${TOKENS[local]} CHARTER_SCOPED_TOKENS=$SCOPED CHARTER_REGISTRATION_ENABLED=true \
    java -jar "$JAR" --configRootLocation="$WORK/config" --server.port=0 >"$WORK/service.log" 2>&1 &
SERVER_PID=$!
PORT=""
for _ in $(seq 1 240); do
    PORT=$(sed -n 's/.*Tomcat started on port \([0-9]*\).*/\1/p' "$WORK/service.log" | head -1)
    [[ -n $PORT ]] && break
    kill -0 "$SERVER_PID" 2>/dev/null || { tail -20 "$WORK/service.log" >&2; exit 3; }
    sleep 0.5
done
[[ -n $PORT ]] || { echo "error: the service reported no port" >&2; exit 3; }
API="http://127.0.0.1:$PORT/api/v1"

call() { # holder method path [content-type body-file|json] -> prints the status; body in body.json, headers in headers.txt
    local holder=$1 method=$2 path=$3
    local args=(-sS -K "$WORK/$holder.cfg" -X "$method" -D "$WORK/headers.txt" -o "$WORK/body.json" -w '%{http_code}')
    if [[ $# -ge 5 ]]; then
        args+=(-H "Content-Type: $4" --data-binary "$5")
    fi
    if [[ $# -ge 6 ]]; then
        args+=(-H "If-Match: $6")
    fi
    curl "${args[@]}" "$API$path"
}
header() { tr -d '\r' <"$WORK/headers.txt" | sed -n "s/^$1: //Ip" | head -1; }
show() { echo "   $1 -> $2 $(jq -c '{code, detail} | with_entries(select(.value != null))' "$WORK/body.json" 2>/dev/null || true)"; }

FAILED=0
TOTAL=0
check() { # description condition-result
    TOTAL=$((TOTAL + 1))
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}
is() { [[ "$1" == "$2" ]] && echo true || echo false; }

echo "== a pack to register: acme (org), one directive"
mkdir -p "$WORK/acme/directives"
cat >"$WORK/acme/pack.yaml" <<'YAML'
schema_version: "1.0"
pack_id: 01M4P01D5TWB5FKZGNNQG3943A
pack_version: 1.0.0
parent_pack: null
name: acme
pack_level: org
YAML
cat >"$WORK/acme/directives/ACME_001.directive.yaml" <<'YAML'
schema_version: '1.0'
id: ACME_001
title: Acme's one rule
intent: Show a registered pack
enforcement: required
YAML
tar -czf "$WORK/acme.tar.gz" -C "$WORK/acme" pack.yaml directives

echo "== 1. the consumer, without offering:publish, registers acme"
S1=$(call consumer PUT /packs/acme application/gzip "@$WORK/acme.tar.gz")
C1=$(jq -r '.code // empty' "$WORK/body.json")
W1=$(header WWW-Authenticate)
show "PUT /packs/acme (consumer)" "$S1"
echo "   WWW-Authenticate: $W1"

echo "== 2. the publisher registers acme and polls the registration"
S2=$(call publisher PUT /packs/acme application/gzip "@$WORK/acme.tar.gz")
show "PUT /packs/acme (publisher)" "$S2"
LOCATION=$(header Location)
STATE=""
if [[ $S2 == 202 && -n $LOCATION ]]; then
    REG=${LOCATION#*/api/v1}
    for _ in $(seq 1 120); do
        call publisher GET "$REG" >/dev/null
        STATE=$(jq -r '.state' "$WORK/body.json")
        [[ $STATE == succeeded || $STATE == refused || $STATE == failed ]] && break
        sleep 0.5
    done
fi
echo "   GET $REG (publisher) -> state $STATE"
S2B=$(call publisher GET /activations/nothing-here)
C2B=$(jq -r '.code // empty' "$WORK/body.json")
show "GET /activations/nothing-here (publisher)" "$S2B"

echo "== 3. the local token establishes an activation over org-base (and built-in, which org-base depends on)"
S3=$(call local POST /activations application/json \
    '{"schemaVersion":2,"packs":[{"packId":"org-base"}]}')
[[ $S3 == 201 ]] || { echo "error: create answered $S3: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
echo "   activation $AID, packs $(jq -c '[.config.packs[].packId]' "$WORK/body.json")"

echo "== 4. the consumer reads the offering, the registered pack and the activation"
S4A=$(call consumer GET /offering)
HAS_ACME=$(jq -r '[.. | objects | select(has("packId")) | .packId] | index("acme") != null' "$WORK/body.json")
show "GET /offering (consumer)" "$S4A"
S4B=$(call consumer GET /packs/acme/artifacts/directive/ACME_001)
show "GET /packs/acme/artifacts/directive/ACME_001 (consumer)" "$S4B"
S4C=$(call consumer GET "/activations/$AID")
ETAG=$(header ETag)
show "GET /activations/$AID (consumer)" "$S4C"

echo "== 5. the modifier selects within the activation, then tries to re-point its packs to acme"
S5A=$(call modifier PUT "/activations/$AID/selections/directive/DIRECTIVE_038" application/json '{}' "$ETAG")
show "PUT /activations/$AID/selections/directive/DIRECTIVE_038 (modifier)" "$S5A"
call consumer GET "/activations/$AID" >/dev/null
ETAG=$(header ETag)
S5B=$(call modifier PUT "/activations/$AID" application/json '{"schemaVersion":2,"packs":[{"packId":"acme"}]}' "$ETAG")
C5B=$(jq -r '.code // empty' "$WORK/body.json")
W5B=$(header WWW-Authenticate)
show "PUT /activations/$AID with packs [acme] (modifier)" "$S5B"
echo "   WWW-Authenticate: $W5B"
call consumer GET "/activations/$AID" >/dev/null
PACKS_AFTER=$(jq -c '[.config.packs[].packId]' "$WORK/body.json")
SELECTED_AFTER=$(jq -c '.config.selected.directive // []' "$WORK/body.json")
echo "   packs after: $PACKS_AFTER, selected directives: $SELECTED_AFTER"

echo "== the audit log names tokens, never their values"
grep 'audit ' "$WORK/service.log" | sed 's/.*audit /   /' | cut -c1-220 || true
LEAKED=false
for holder in local consumer publisher modifier; do
    grep -q "${TOKENS[$holder]}" "$WORK/service.log" && LEAKED=true
done

echo "== checks"
check "consumer registration: 403 scope_missing" "$([[ $S1 == 403 && $C1 == scope_missing ]] && echo true || echo false)"
check "consumer registration: WWW-Authenticate asks for offering:publish" \
    "$(is "$W1" 'Bearer error="insufficient_scope", scope="offering:publish"')"
check "publisher registration: 202, then succeeded" "$([[ $S2 == 202 && $STATE == succeeded ]] && echo true || echo false)"
check "publisher activation read: 403 scope_missing before the lookup" \
    "$([[ $S2B == 403 && $C2B == scope_missing ]] && echo true || echo false)"
check "consumer reads the offering, with acme in it" "$([[ $S4A == 200 && $HAS_ACME == true ]] && echo true || echo false)"
check "consumer reads the registered directive and the activation" \
    "$([[ $S4B == 200 && $S4C == 200 ]] && echo true || echo false)"
check "modifier selects within the closure: 200, and DIRECTIVE_038 is selected" \
    "$([[ $S5A == 200 && $(jq -r 'index("DIRECTIVE_038") != null' <<<"$SELECTED_AFTER") == true ]] && echo true || echo false)"
check "modifier re-points the packs: 403 scope_missing, asks for activation:compose" \
    "$([[ $S5B == 403 && $C5B == scope_missing && $W5B == 'Bearer error="insufficient_scope", scope="activation:compose"' ]] && echo true || echo false)"
check "the activation's packs are unchanged" "$(is "$PACKS_AFTER" '["org-base"]')"
check "no token value is in the service log" "$(is "$LEAKED" false)"
echo "summary: $((TOTAL - FAILED))/$TOTAL checks hold; consumer refused publish (403 scope_missing), publisher registered acme ($STATE), modifier refused re-pointing (403 activation:compose)"
[[ $FAILED -eq 0 ]]
