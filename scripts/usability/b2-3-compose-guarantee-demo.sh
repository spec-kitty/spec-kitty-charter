#!/usr/bin/env bash
# The compose guarantee demo (B2-3, ADR-0087 amendment of 2026-12-13, approved by the Architect): a token that holds
# activation:modify alone adds to what an activation has established and never undoes or undermines it, by an
# operation's name or by its effect; a token that also holds activation:compose does both.
#
#   scripts/usability/b2-3-compose-guarantee-demo.sh [--jar <path>] [--keep]
#
# It starts the service over the charter's example packs built-in and tensions (copied under CHARTER_CONFIGROOT/packs)
# with CHARTER_TOKEN and three scoped tokens in CHARTER_SCOPED_TOKENS: composer (activation:compose activation:read
# offering:read), modifier (activation:modify activation:read) and curator (activation:compose activation:modify
# activation:read). Against the built jar:
#   - the composer establishes an activation over tensions that selects TENSION_UNREC_A and TENSION_ONE_A;
#   - direct route: the modifier's unselect of TENSION_ONE_A is 403 scope_missing naming activation:compose, and
#     nothing changes; the curator's is 200, reported removed;
#   - indirect route: the modifier's select of TENSION_UNREC_B, which pulls against the established TENSION_UNREC_A
#     with nothing to reconcile them, is 403 naming activation:compose with a detail naming the conflict, and nothing
#     changes; the curator's is 200;
#   - a legitimate addition: the modifier's select of TENSION_REC_A, which disturbs no established choice, is 200.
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
        -h|--help) sed -n '2,20p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
done
for tool in curl jq java sha256sum od; do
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
cp -R "$EXAMPLES/built-in" "$EXAMPLES/tensions" "$WORK/config/packs/"

# Each token goes to its client in a curl config file only; the service is given the local token in the environment
# and the others as digests, never as tokens.
new_token() { od -An -tx1 -N32 /dev/urandom | tr -d ' \n'; }
digest() { printf '%s' "$1" | sha256sum | cut -d' ' -f1; }
declare -A TOKENS
for holder in local composer modifier curator; do
    TOKENS[$holder]=$(new_token)
    printf 'header = "Authorization: Bearer %s"\n' "${TOKENS[$holder]}" >"$WORK/$holder.cfg"
    chmod 600 "$WORK/$holder.cfg"
done
SCOPED="composer sha256:$(digest "${TOKENS[composer]}") activation:compose activation:read offering:read
modifier sha256:$(digest "${TOKENS[modifier]}") activation:modify activation:read
curator sha256:$(digest "${TOKENS[curator]}") activation:compose activation:modify activation:read"
echo "== the scoped tokens the service is given (names, digests and scopes; never a token)"
sed 's/sha256:\(.\{12\}\)[0-9a-f]*/sha256:\1.../; s/^/   /' <<<"$SCOPED"

echo "== start the service ($JAR)"
CHARTER_TOKEN=${TOKENS[local]} CHARTER_SCOPED_TOKENS=$SCOPED CHARTER_CONFIGROOT="$WORK/config" \
    java -jar "$JAR" --server.port=0 >"$WORK/service.log" 2>&1 &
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

call() { # holder method path [json [if-match]] -> prints the status; body in body.json, headers in headers.txt
    local holder=$1 method=$2 path=$3
    local args=(-sS -K "$WORK/$holder.cfg" -X "$method" -D "$WORK/headers.txt" -o "$WORK/body.json" -w '%{http_code}')
    if [[ $# -ge 4 && -n $4 ]]; then
        args+=(-H "Content-Type: application/json" --data-binary "$4")
    fi
    if [[ $# -ge 5 ]]; then
        args+=(-H "If-Match: $5")
    fi
    curl "${args[@]}" "$API$path"
}
header() { tr -d '\r' <"$WORK/headers.txt" | sed -n "s/^$1: //Ip" | head -1; }
show() { echo "   $1 -> $2 $(jq -c '{code, detail} | with_entries(select(.value != null))' "$WORK/body.json" 2>/dev/null || true)"; }
tag() { call "$1" GET "/activations/$AID" >/dev/null; header ETag; }
selected() { jq -c "[.config.selected.$1 // [] | .[]]" "$WORK/body.json"; }

FAILED=0
TOTAL=0
check() { # description condition-result
    TOTAL=$((TOTAL + 1))
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}
holds() { "$@" && echo true || echo false; }
SCOPE_CHALLENGE='Bearer error="insufficient_scope", scope="activation:compose"'

echo "== 1. the composer establishes an activation over tensions selecting TENSION_UNREC_A and TENSION_ONE_A"
S1=$(call composer POST /activations '{"schemaVersion":2,"packs":[{"packId":"tensions"}],"selected":{"directive":["TENSION_UNREC_A","TENSION_ONE_A"]}}')
[[ $S1 == 201 ]] || { echo "error: create answered $S1: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
echo "   activation $AID, selected $(selected directive)"

echo "== 2. direct route: unselect TENSION_ONE_A, by the modifier and then by the curator"
REV2=$(tag modifier)
S2M=$(call modifier DELETE "/activations/$AID/selections/directive/TENSION_ONE_A" '' "$REV2")
C2M=$(jq -r '.code // empty' "$WORK/body.json")
W2M=$(header WWW-Authenticate)
show "DELETE …/selections/directive/TENSION_ONE_A (modifier)" "$S2M"
UNCHANGED2=$([[ $(tag modifier) == "$REV2" ]] && echo true || echo false)
S2C=$(call curator DELETE "/activations/$AID/selections/directive/TENSION_ONE_A" '' "$(tag curator)")
A2C=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "DELETE …/selections/directive/TENSION_ONE_A (curator)" "$S2C"
echo "   applied: $A2C"

echo "== 3. indirect route: select TENSION_UNREC_B, in an unreconciled tension with TENSION_UNREC_A"
REV3=$(tag modifier)
S3M=$(call modifier PUT "/activations/$AID/selections/directive/TENSION_UNREC_B" '{}' "$REV3")
C3M=$(jq -r '.code // empty' "$WORK/body.json")
D3M=$(jq -r '.detail // empty' "$WORK/body.json")
W3M=$(header WWW-Authenticate)
show "PUT …/selections/directive/TENSION_UNREC_B (modifier)" "$S3M"
UNCHANGED3=$([[ $(tag modifier) == "$REV3" ]] && echo true || echo false)

echo "== 4. a legitimate addition: the modifier selects TENSION_REC_A, which disturbs no established choice"
S4M=$(call modifier PUT "/activations/$AID/selections/directive/TENSION_REC_A" '{}' "$(tag modifier)")
A4M=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "PUT …/selections/directive/TENSION_REC_A (modifier)" "$S4M"
echo "   applied: $A4M"

echo "== 5. the curator selects TENSION_UNREC_B"
S5C=$(call curator PUT "/activations/$AID/selections/directive/TENSION_UNREC_B" '{}' "$(tag curator)")
A5C=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "PUT …/selections/directive/TENSION_UNREC_B (curator)" "$S5C"
echo "   applied: $A5C"
call curator GET "/activations/$AID" >/dev/null
echo "   selected $(selected directive)"

echo "== checks"
check "direct: modifier unselect is 403 scope_missing, asks for activation:compose, nothing stored" \
    "$(holds eval '[[ $S2M == 403 && $C2M == scope_missing && $W2M == "$SCOPE_CHALLENGE" && $UNCHANGED2 == true ]]')"
check "direct: curator unselect is 200, TENSION_ONE_A reported removed" \
    "$(holds eval '[[ $S2C == 200 && $A2C == "[\"removed directive:TENSION_ONE_A\"]" ]]')"
check "indirect: modifier conflicting select is 403 scope_missing, asks for activation:compose, nothing stored" \
    "$(holds eval '[[ $S3M == 403 && $C3M == scope_missing && $W3M == "$SCOPE_CHALLENGE" && $UNCHANGED3 == true ]]')"
check "indirect: the refusal names the conflict with TENSION_UNREC_A" \
    "$(holds eval '[[ $D3M == *"directive:TENSION_UNREC_A would be in an unreconciled tension with directive:TENSION_UNREC_B"* ]]')"
check "additive: modifier select of TENSION_REC_A is 200, reported added" \
    "$(holds eval '[[ $S4M == 200 && $A4M == "[\"added directive:TENSION_REC_A\"]" ]]')"
check "indirect: curator conflicting select is 200, reported added" \
    "$(holds eval '[[ $S5C == 200 && $A5C == "[\"added directive:TENSION_UNREC_B\"]" ]]')"
echo "summary: $((TOTAL - FAILED))/$TOTAL checks hold; modifier refused unselect ($S2M) and conflicting select ($S3M) naming activation:compose, allowed additive select ($S4M); curator unselect ($S2C) and conflicting select ($S5C) allowed"
[[ $FAILED -eq 0 ]]
