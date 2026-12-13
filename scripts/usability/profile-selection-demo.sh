#!/usr/bin/env bash
# Profile selection demo (I-1 A2): who acts for the implementer role, asked in five environments of one activation.
#
#   scripts/usability/profile-selection-demo.sh [--jar <path>] [--keep]
#
# It starts the service over the charter's example pack built-in, creates one activation that selects the three
# implementers (implementer-ivan, who writes no conditions; java-jenny, confined to java and to every activity but
# analysis; python-pedro, confined to python), and asks selectAgentProfile for implementer five times. It shows,
# against the built jar:
#   - Java implementation proposes java-jenny, Python implementation python-pedro, and the other two are listed as
#     considered, python-pedro or java-jenny inapplicable;
#   - with no language stated, the specialists are undetermined and implementer-ivan, applicable, is proposed;
#   - Java analysis rules java-jenny out, and implementer-ivan is proposed;
#   - the activation is never written: its revision is the same before and after;
#   - a language the closure does not declare is refused 422 validation_failed with its code.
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
cp -R "$EXAMPLES/built-in" "$WORK/config/packs/"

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

call() { # method path [body] -> prints the status; the body is in $WORK/body.json
    local args=(-sS -K "$WORK/curl.cfg" -X "$1" -o "$WORK/body.json" -w '%{http_code}')
    [[ $# -ge 3 ]] && args+=(-H 'Content-Type: application/json' --data "$3")
    curl "${args[@]}" "$API$2"
}

FAILED=0
CHECKS=0
check() { # description condition-result
    CHECKS=$((CHECKS + 1))
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}
holds() { [[ $1 == "$2" ]] && echo true || echo false; }

echo "== create the activation (packs: built-in; it selects the three implementers)"
status=$(call POST /activations \
    '{"schemaVersion":2,"packs":[{"packId":"built-in"}],"selected":{"agent_profile":["implementer-ivan","java-jenny","python-pedro"]}}')
[[ $status == 201 ]] || { echo "error: create answered $status: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
REV_BEFORE=$(jq -r .revision "$WORK/body.json")
echo "   activation $AID"

select_for() { # label env-query -> prints the proposal and the considered profiles; sets PICK and CONSIDERED
    local label=$1 query=$2
    echo "== $label${query:+: $query}"
    call GET "/activations/$AID/roles/implementer/profile-selection${query:+?$query}" >/dev/null
    PICK=$(jq -r '[.candidates[] | .id + " (" + (.applicability.outcome // "applicable") + ")"] | join(", ")' \
        "$WORK/body.json")
    CONSIDERED=$(jq -r '[.considered[] | .id + ":" + .outcome + "/" + .selection] | join(" ")' "$WORK/body.json")
    echo "   proposed:   $PICK"
    echo "   considered: $CONSIDERED"
}

select_for "read 1, Java implementation" "env=activity:implementation&env=language:java"
P1=$PICK C1=$CONSIDERED
select_for "read 2, Python implementation" "env=activity:implementation&env=language:python"
P2=$PICK C2=$CONSIDERED
select_for "read 3, nothing stated" ""
P3=$PICK C3=$CONSIDERED
select_for "read 4, Java analysis" "env=activity:analysis&env=language:java"
P4=$PICK C4=$CONSIDERED

echo "== read 5: env=language:cobol (a language built-in does not declare)"
S5=$(call GET "/activations/$AID/roles/implementer/profile-selection?env=language:cobol")
V5=$(jq -r '.violations[0].code // empty' "$WORK/body.json")
echo "   $S5 $(jq -r .code "$WORK/body.json") $V5"

call GET "/activations/$AID" >/dev/null
REV_AFTER=$(jq -r .revision "$WORK/body.json")

echo "== checks"
check "Java implementation proposes java-jenny" "$(holds "$P1" "java-jenny (applicable)")"
check "... and lists python-pedro as considered and inapplicable" \
    "$([[ $C1 == *"python-pedro:inapplicable/inapplicable"* ]] && echo true || echo false)"
check "Python implementation proposes python-pedro" "$(holds "$P2" "python-pedro (applicable)")"
check "... and lists java-jenny as considered and inapplicable" \
    "$([[ $C2 == *"java-jenny:inapplicable/inapplicable"* ]] && echo true || echo false)"
check "nothing stated: implementer-ivan, the specialists undetermined" \
    "$([[ $P3 == "implementer-ivan (applicable)" && $C3 == *"java-jenny:undetermined/outranked"* ]] && echo true || echo false)"
check "Java analysis rules java-jenny out and proposes implementer-ivan" \
    "$([[ $P4 == "implementer-ivan (applicable)" && $C4 == *"java-jenny:inapplicable/inapplicable"* ]] && echo true || echo false)"
check "the activation was never written" "$(holds "$REV_AFTER" "$REV_BEFORE")"
check "an undeclared language is 422 environment_value_unknown" \
    "$([[ $S5 == 422 && $V5 == environment_value_unknown ]] && echo true || echo false)"
echo "summary: $((CHECKS - FAILED))/$CHECKS checks hold"
[[ $FAILED -eq 0 ]]
