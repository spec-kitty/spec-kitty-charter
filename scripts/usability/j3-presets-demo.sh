#!/usr/bin/env bash
# Additive presets demo (journey J3, ADR-0087 amendment of 2026-12-13): establishment, modification and scoped
# replacement are told apart, and a preset keeps the selections it does not mention unless replacement is asked for.
#
#   scripts/usability/j3-presets-demo.sh [--jar <path>] [--keep]
#
# It starts the service over the charter's example pack built-in (copied under CHARTER_CONFIGROOT/packs) with
# CHARTER_TOKEN and three scoped tokens in CHARTER_SCOPED_TOKENS: composer (activation:compose activation:read
# offering:read), modifier (activation:modify activation:read) and curator (activation:compose activation:modify
# activation:read). It shows, against the built jar:
#   - the composer establishes an activation over built-in and selects DIRECTIVE_024, DIRECTIVE_030 and the tactic
#     autonomous-operation-protocol; the modifier selects DIRECTIVE_032;
#   - the modifier applies built-in's preset minimal with {}: the four selections are kept, the preset's members are
#     added, and every applied entry says added;
#   - the modifier is refused replaceActivation and a preset with {"replace": true}: 403 scope_missing, each naming
#     activation:compose;
#   - the modifier tries to unselect DIRECTIVE_001, one of the preset's members: 403 scope_missing naming
#     activation:compose, since unselecting undoes an established choice (B2-3, the compose guarantee); the curator
#     unselects it, and the answer reports it removed;
#   - the curator applies minimal with {"replace": true}: each kind the preset lists becomes exactly its members, the
#     member that was missing is reported as added and the removals as removed;
#   - the activation's packs never change.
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
        -h|--help) sed -n '2,24p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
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
cp -R "$EXAMPLES/built-in" "$WORK/config/packs/"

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

echo "== 1. the composer establishes an activation over built-in and selects 024, 030 and a tactic"
S1=$(call composer POST /activations '{"schemaVersion":2,"packs":[{"packId":"built-in"}],"selected":{"directive":["DIRECTIVE_024","DIRECTIVE_030"],"tactic":["autonomous-operation-protocol"]}}')
[[ $S1 == 201 ]] || { echo "error: create answered $S1: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
PACKS_BEFORE=$(jq -c '.config.packs' "$WORK/body.json")
echo "   activation $AID, packs $PACKS_BEFORE"

echo "== 2. the modifier selects DIRECTIVE_032"
S2=$(call modifier PUT "/activations/$AID/selections/directive/DIRECTIVE_032" '{}' "$(tag modifier)")
show "PUT …/selections/directive/DIRECTIVE_032 (modifier)" "$S2"

echo "== 3. the modifier applies the preset minimal with {} (additive)"
S3=$(call modifier PUT "/activations/$AID/presets/minimal" '{}' "$(tag modifier)")
APPLIED3=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "PUT …/presets/minimal {} (modifier)" "$S3"
echo "   applied: $APPLIED3"
call modifier GET "/activations/$AID" >/dev/null
DIRECTIVES3=$(selected directive)
TACTICS3=$(selected tactic)
MISSIONS3=$(selected mission_type)
echo "   selected directives $DIRECTIVES3, tactics $TACTICS3, mission types $MISSIONS3"

echo "== 4. the modifier tries replaceActivation and a replacing preset"
DOC=$(jq -c '.config' "$WORK/body.json")
S4A=$(call modifier PUT "/activations/$AID" "$DOC" "$(tag modifier)")
C4A=$(jq -r '.code // empty' "$WORK/body.json")
W4A=$(header WWW-Authenticate)
show "PUT /activations/$AID (modifier)" "$S4A"
S4B=$(call modifier PUT "/activations/$AID/presets/minimal" '{"replace":true}' "$(tag modifier)")
C4B=$(jq -r '.code // empty' "$WORK/body.json")
W4B=$(header WWW-Authenticate)
show "PUT …/presets/minimal {\"replace\":true} (modifier)" "$S4B"
echo "   WWW-Authenticate: $W4B"
call modifier GET "/activations/$AID" >/dev/null
DIRECTIVES4=$(selected directive)

echo "== 5. the modifier tries to unselect DIRECTIVE_001, one of the preset's members; the curator unselects it"
S5M=$(call modifier DELETE "/activations/$AID/selections/directive/DIRECTIVE_001" '' "$(tag modifier)")
C5M=$(jq -r '.code // empty' "$WORK/body.json")
W5M=$(header WWW-Authenticate)
show "DELETE …/selections/directive/DIRECTIVE_001 (modifier)" "$S5M"
call modifier GET "/activations/$AID" >/dev/null
DIRECTIVES5M=$(selected directive)
S5U=$(call curator DELETE "/activations/$AID/selections/directive/DIRECTIVE_001" '' "$(tag curator)")
APPLIED5U=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "DELETE …/selections/directive/DIRECTIVE_001 (curator)" "$S5U"
echo "   applied: $APPLIED5U"

echo "== 6. the curator (activation:compose + activation:modify) applies minimal with {\"replace\":true}"
S5=$(call curator PUT "/activations/$AID/presets/minimal" '{"replace":true}' "$(tag curator)")
APPLIED5=$(jq -c '[.applied[] | "\(.change) \(.kind):\(.artifactId)"]' "$WORK/body.json")
show "PUT …/presets/minimal {\"replace\":true} (curator)" "$S5"
echo "   applied: $APPLIED5"
call curator GET "/activations/$AID" >/dev/null
DIRECTIVES5=$(selected directive)
TACTICS5=$(selected tactic)
MISSIONS5=$(selected mission_type)
PACKS_AFTER=$(jq -c '.config.packs' "$WORK/body.json")
echo "   selected directives $DIRECTIVES5, tactics $TACTICS5, mission types $MISSIONS5; packs $PACKS_AFTER"

has() { jq -e --arg v "$2" 'index($v) != null' <<<"$1" >/dev/null; }
same() { [[ "$1" == "$2" ]]; }
echo "== checks"
check "composer creates, modifier selects 032" "$(holds [ "$S1" = 201 -a "$S2" = 200 ])"
check "additive preset: 200, keeps 024, 030, 032 and the tactic" \
    "$(holds eval '[[ $S3 == 200 ]] && has "$DIRECTIVES3" DIRECTIVE_024 && has "$DIRECTIVES3" DIRECTIVE_030 && has "$DIRECTIVES3" DIRECTIVE_032 && has "$TACTICS3" autonomous-operation-protocol')"
check "additive preset: adds the preset's members (DIRECTIVE_001, adversarial-qa-handoff, software-dev)" \
    "$(holds eval 'has "$DIRECTIVES3" DIRECTIVE_001 && has "$TACTICS3" adversarial-qa-handoff && has "$MISSIONS3" software-dev')"
check "additive preset: every applied entry is added, none removed" \
    "$(holds eval '[[ $(jq "length > 0 and all(startswith(\"added \"))" <<<"$APPLIED3") == true ]]')"
check "modifier replaceActivation: 403 scope_missing, asks for activation:compose" \
    "$(holds eval '[[ $S4A == 403 && $C4A == scope_missing && $W4A == "$SCOPE_CHALLENGE" ]]')"
check "modifier replacing preset: 403 scope_missing, asks for activation:compose, nothing changed" \
    "$(holds eval '[[ $S4B == 403 && $C4B == scope_missing && $W4B == "$SCOPE_CHALLENGE" ]] && same "$DIRECTIVES4" "$DIRECTIVES3"')"
check "curator replacing preset: 200, the listed kinds are exactly the preset's" \
    "$(holds eval '[[ $S5 == 200 ]] && same "$DIRECTIVES5" "[\"DIRECTIVE_001\"]" && same "$TACTICS5" "[\"adversarial-qa-handoff\"]" && same "$MISSIONS5" "[\"software-dev\"]"')"
check "curator replacing preset: 024, 030, 032 and the tactic reported as removed" \
    "$(holds eval 'has "$APPLIED5" "removed directive:DIRECTIVE_024" && has "$APPLIED5" "removed directive:DIRECTIVE_030" && has "$APPLIED5" "removed directive:DIRECTIVE_032" && has "$APPLIED5" "removed tactic:autonomous-operation-protocol"')"
check "modifier unselect: 403 scope_missing, asks for activation:compose, nothing changed" \
    "$(holds eval '[[ $S5M == 403 && $C5M == scope_missing && $W5M == "$SCOPE_CHALLENGE" ]] && same "$DIRECTIVES5M" "$DIRECTIVES3"')"
check "curator unselect: 200, DIRECTIVE_001 reported removed" \
    "$(holds eval '[[ $S5U == 200 ]] && same "$APPLIED5U" "[\"removed directive:DIRECTIVE_001\"]"')"
check "curator replacing preset: the missing member DIRECTIVE_001 reported as added, beside the removals" \
    "$(holds eval 'has "$APPLIED5" "added directive:DIRECTIVE_001" && [[ $(jq "any(startswith(\"added \")) and any(startswith(\"removed \"))" <<<"$APPLIED5") == true ]]')"
check "a preset never changes the packs" "$(holds same "$PACKS_AFTER" "$PACKS_BEFORE")"
echo "summary: $((TOTAL - FAILED))/$TOTAL checks hold; additive preset kept 024/030/032 and the tactic, modifier refused replace and unselect (403 activation:compose), curator replaced with $(jq '[.[] | select(startswith("added "))] | length' <<<"$APPLIED5") added and $(jq '[.[] | select(startswith("removed "))] | length' <<<"$APPLIED5") removed reported, packs unchanged"
[[ $FAILED -eq 0 ]]
