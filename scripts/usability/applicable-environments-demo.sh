#!/usr/bin/env bash
# Applicable environments demo (I-1, first vertical increment): one unchanged activation, read in three environments.
#
#   scripts/usability/applicable-environments-demo.sh [--jar <path>] [--keep]
#
# It starts the service over the charter's example packs built-in and org-base, creates one activation, and reads it
# with no env, with env=activity:implementation&env=language:java and with env=activity:analysis. It shows, against the built jar:
#   - the conditioned directive ORG_RELEASE_GATE is undetermined, applicable and inapplicable in turn;
#   - the in-force set (ids and states of the whole effective list) is identical across the three reads (D4);
#   - L22: org-base's java-conventions-while-implementing (activity any_of implementation) overrides built-in's
#     java-conventions; both stay in force, the target as conditionally_overridden, and the target is inapplicable,
#     replaced by it, during implementation, applicable during analysis, and undetermined with no env;
#   - a statement the closure cannot resolve is refused 422 validation_failed with its code.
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
        -h|--help) sed -n '2,12p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
done
for tool in curl jq java; do command -v "$tool" >/dev/null || { echo "error: $tool is required" >&2; exit 2; }; done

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

TOKEN=$(head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n')
printf 'header = "Authorization: Bearer %s"\n' "$TOKEN" >"$WORK/curl.cfg"
chmod 600 "$WORK/curl.cfg"
echo "== start the service ($JAR)"
CHARTER_WORKTREE_TOKEN=$TOKEN java -jar "$JAR" --configRootLocation="$WORK/config" --server.port=0 \
    >"$WORK/service.log" 2>&1 &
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

call() { # method path [body] -> prints "<status> <body>"
    local args=(-sS -K "$WORK/curl.cfg" -X "$1" -o "$WORK/body.json" -w '%{http_code}')
    [[ $# -ge 3 ]] && args+=(-H 'Content-Type: application/json' --data "$3")
    local status
    status=$(curl "${args[@]}" "$API$2")
    echo "$status"
}

FAILED=0
check() { # description condition-result
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}

echo "== create the activation (packs: org-base; it selects ORG_RELEASE_GATE and the two Java styleguides)"
status=$(call POST /activations \
    '{"schemaVersion":2,"packs":[{"packId":"org-base"}],"selected":{"directive":["ORG_RELEASE_GATE"],"styleguide":["java-conventions","java-conventions-while-implementing"]}}')
[[ $status == 201 ]] || { echo "error: create answered $status: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
echo "   activation $AID"

in_force() { jq -c '[.items[] | {kind, artifactId, state}]' "$WORK/body.json"; }
target() { # env query -> prints the target's state, reason and mark; sets TARGET to "<reason> <outcome> <replacedBy> <pending>"
    call GET "/activations/$AID/artifacts/styleguide/java-conventions$1" >/dev/null
    TARGET=$(jq -r '[.reason, (.conditionallyOverriddenBy[0].artifactId // "-"), (.applicability.outcome // "unmarked"),
        (.applicability.replacedBy.artifactId // "-"), (.applicability.replacementUndetermined.artifactId // "-")]
        | join(" ")' "$WORK/body.json")
    echo "   java-conventions: state $(jq -r .state "$WORK/body.json"), reason $(jq -r .reason "$WORK/body.json"), conditionallyOverriddenBy $(jq -c '.conditionallyOverriddenBy' "$WORK/body.json"), applicability $(jq -c '.applicability // "none (applicable)"' "$WORK/body.json")"
}

echo "== read 1: no env"
call GET "/activations/$AID/artifacts?pageSize=200" >/dev/null
SET1=$(in_force)
call GET "/activations/$AID/artifacts/directive/ORG_RELEASE_GATE" >/dev/null
O1=$(jq -r '.applicability.outcome' "$WORK/body.json")
echo "   ORG_RELEASE_GATE: state $(jq -r .state "$WORK/body.json"), applicability $O1"
jq -c '.applicability.open' "$WORK/body.json" | sed 's/^/   open: /'
target ""
T1=$TARGET

echo "== read 2: env=activity:implementation&env=language:java (both conditions stated)"
call GET "/activations/$AID/artifacts?pageSize=200&env=activity:implementation&env=language:java" >/dev/null
SET2=$(in_force)
jq -c '.environment' "$WORK/body.json" | sed 's/^/   environment: /'
call GET "/activations/$AID/artifacts/directive/ORG_RELEASE_GATE?env=activity:implementation&env=language:java" >/dev/null
O2=$(jq -r '.applicability.outcome' "$WORK/body.json")
echo "   ORG_RELEASE_GATE: state $(jq -r .state "$WORK/body.json"), applicability $O2"
target "?env=activity:implementation&env=language:java"
T2=$TARGET

echo "== read 3: env=activity:analysis"
call GET "/activations/$AID/artifacts?pageSize=200&env=activity:analysis" >/dev/null
SET3=$(in_force)
jq -c '.inapplicable' "$WORK/body.json" | sed 's/^/   inapplicable: /'
call GET "/activations/$AID/artifacts/directive/ORG_RELEASE_GATE?env=activity:analysis" >/dev/null
O3=$(jq -r '.applicability.outcome' "$WORK/body.json")
echo "   ORG_RELEASE_GATE: state $(jq -r .state "$WORK/body.json"), applicability $O3"
jq -c '.applicability.failed' "$WORK/body.json" | sed 's/^/   failed: /'
target "?env=activity:analysis"
T3=$TARGET

echo "== read 4: env=activity:juggling (no such value)"
S4=$(call GET "/activations/$AID/artifacts?env=activity:juggling")
C4=$(jq -r '.violations[0].code // empty' "$WORK/body.json")
echo "   $S4 $(jq -r .code "$WORK/body.json") $C4"

echo "== checks"
check "no env: ORG_RELEASE_GATE is undetermined" "$([[ $O1 == undetermined ]] && echo true || echo false)"
check "implementation, java: ORG_RELEASE_GATE is applicable" "$([[ $O2 == applicable ]] && echo true || echo false)"
check "analysis: ORG_RELEASE_GATE is inapplicable" "$([[ $O3 == inapplicable ]] && echo true || echo false)"
check "the in-force set is identical across the three reads" \
    "$([[ $SET1 == "$SET2" && $SET2 == "$SET3" && -n $SET1 ]] && echo true || echo false)"
check "an unknown value is 422 environment_value_unknown" \
    "$([[ $S4 == 422 && $C4 == environment_value_unknown ]] && echo true || echo false)"
check "L22, implementation: java-conventions is inapplicable, replaced by java-conventions-while-implementing" \
    "$([[ $T2 == 'conditionally_overridden java-conventions-while-implementing inapplicable java-conventions-while-implementing -' ]] && echo true || echo false)"
check "L22, analysis: java-conventions is in force and applicable (no mark)" \
    "$([[ $T3 == 'conditionally_overridden java-conventions-while-implementing unmarked - -' ]] && echo true || echo false)"
check "L22, no env: java-conventions is undetermined, its replacement undetermined" \
    "$([[ $T1 == 'conditionally_overridden java-conventions-while-implementing undetermined - java-conventions-while-implementing' ]] && echo true || echo false)"
echo "summary: $((8 - FAILED))/8 checks hold; in-force items: $(jq 'length' <<<"$SET1")"
[[ $FAILED -eq 0 ]]
