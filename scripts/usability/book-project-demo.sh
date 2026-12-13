#!/usr/bin/env bash
# Book-project demo (I-1 §5): one project, three activities, one unchanged activation, read in five environments.
#
#   scripts/usability/book-project-demo.sh [--jar <path>] [--keep]
#
# The project migrates a COBOL system to Java and writes a book chapter about it. It starts the service over the
# charter's example packs book-facets and book-project, adopts the guidance once (with the established facts
# medium: [human-facing-text, source-code] and language: [cobol, java]) and reads it as the journey goes: a COBOL
# specialist analyses, a Java specialist implements, the Architect reviews, an editorial specialist drafts and revises
# the chapter. It shows, against the built jar, for these five stated environments:
#   - changing the environment changes what applies; adoption stays the same (the in-force set and the revision);
#   - the actor is served considerations, an alternative and allowances to weigh, with no verdict;
#   - inapplicable guidance is reported with its deciding fact, not hidden.
# Undetermined facts, refinement and contradiction are proved by @contract scenarios, not here. Not shown:
# specification §5's conditional overrider (L22), which joins once conditional overrides land.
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
        -h|--help) sed -n '2,15p' "${BASH_SOURCE[0]}" | grep -v '^set ' | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
done
for tool in curl jq java; do command -v "$tool" >/dev/null || { echo "error: $tool is required" >&2; exit 2; }; done

WORK=$(mktemp -d)
SERVER_PID=""
cleanup() {
    if [[ -n $SERVER_PID ]]; then kill "$SERVER_PID" 2>/dev/null || true; wait "$SERVER_PID" 2>/dev/null || true; fi
    if [[ $KEEP -eq 0 ]]; then rm -rf "$WORK"; else echo "work directory kept: $WORK"; fi
}
trap cleanup EXIT

if [[ -z $JAR ]]; then
    echo "== build :deployable:bootJar"
    (cd "$REPO" && ./gradlew --max-workers=1 -q :deployable:bootJar) >"$WORK/gradle.log" 2>&1 ||
        { tail -20 "$WORK/gradle.log" >&2; exit 3; }
    JAR=$(ls -t "$REPO"/service/deployable/build/libs/deployable-*.jar 2>/dev/null | grep -v -- '-plain' | head -1 || true)
fi
[[ -n $JAR && -f $JAR ]] || { echo "error: no service jar (${JAR:-none built})" >&2; exit 3; }

EXAMPLES="$REPO/service/packs/src/testFixtures/resources/example-packs"
mkdir -p "$WORK/config/packs"
cp -R "$EXAMPLES/book-facets" "$EXAMPLES/book-project" "$WORK/config/packs/"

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
get() { # path -> the body; fails the run on a status other than 200
    local status
    status=$(call GET "$1")
    [[ $status == 200 ]] || { echo "error: GET $1 answered $status: $(cat "$WORK/body.json")" >&2; exit 4; }
    cat "$WORK/body.json"
}

CHECKS=0
FAILED=0
check() { # description condition-result
    CHECKS=$((CHECKS + 1))
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}
holds() { [[ $1 == "$2" ]] && echo true || echo false; }

ACTIVATION='{"schemaVersion":2,"packs":[{"packId":"book-project"}],
  "selected":{
    "directive":["BOOK_FIXTURE_NO_ALLOWANCE","BOOK_LISTINGS","DIRECTIVE_034","DIRECTIVE_047","DIRECTIVE_050"],
    "tactic":["avoid-gold-plating","cobol-characterisation","easy-to-change","safe-to-fail-experiment"],
    "styleguide":["java-migration-style"],
    "agent_profile":["cobol-colette","java-jules"]},
  "environment":{"facts":[
    {"facet":"medium","values":["human-facing-text","source-code"]},
    {"facet":"language","values":["cobol","java"]}]}}'
echo "== adopt the guidance once (packs: book-project)"
status=$(call POST /activations "$ACTIVATION")
[[ $status == 201 ]] || { echo "error: create answered $status: $(cat "$WORK/body.json")" >&2; exit 4; }
AID=$(jq -r .activationId "$WORK/body.json")
REV_BEFORE=$(jq -r .revision "$WORK/body.json")
echo "   activation $AID, revision $REV_BEFORE"
jq -r '.config.environment.facts[] | "   established: \(.facet) = \(.values | join(", "))"' "$WORK/body.json"

# One read of the effective list: prints what applies and what does not, with the deciding fact; sets SET (the
# in-force set: kind, id, state and reason of every item) and OUTCOMES (id=outcome for every item).
read_list() { # label env-query
    local label=$1 query=$2 body
    echo
    echo "== $label: $query"
    body=$(get "/activations/$AID/artifacts?pageSize=200&$query")
    SET=$(jq -c '[.items[] | {kind, artifactId, state, reason}]' <<<"$body")
    OUTCOMES=$(jq -r '[.items[] | .artifactId + "=" + (.applicability.outcome // "none")] | sort | join(" ")' <<<"$body")
    jq -r '.items[] | select(.applicability.outcome == "applicable") | "   applies       \(.kind):\(.artifactId)"' <<<"$body"
    jq -r '.items[] | select(.applicability.outcome == "undetermined")
        | "   undetermined  \(.kind):\(.artifactId)  (open: \([.applicability.open[]?.facet] | join(", ")))"' <<<"$body"
    jq -r '.items[] | select(.applicability.outcome == "inapplicable")
        | "   inapplicable  \(.kind):\(.artifactId)  (\([.applicability.failed[]? | .facet + " is " + (.stated | join(",")) + " (" + .origin + ")"] | join("; ")))"' \
        <<<"$body"
    jq -r '.items[] | select(.applicability == null) | "   unconditioned \(.kind):\(.artifactId)"' <<<"$body"
}
outcome() { # id -> its outcome in the last read_list
    tr ' ' '\n' <<<"$OUTCOMES" | sed -n "s/^$1=//p"
}
propose() { # env-query -> prints the proposal; sets PICK and CONSIDERED
    local body
    body=$(get "/activations/$AID/roles/implementer/profile-selection?$1")
    PICK=$(jq -r '[.candidates[].id] | join(",")' <<<"$body")
    CONSIDERED=$(jq -r '[.considered[] | .id + ":" + .outcome + "/" + .selection] | join(" ")' <<<"$body")
    echo "   implementer:  proposes $PICK; considered $CONSIDERED"
}

read_list "read 1, the COBOL specialist analyses" "env=activity:analysis&env=language:cobol&env=medium:source-code"
SET1=$SET; O1_COBOL=$(outcome cobol-characterisation); O1_JAVA=$(outcome java-migration-style)
O1_047=$(outcome DIRECTIVE_047)
propose "env=activity:analysis&env=language:cobol"; P1=$PICK C1=$CONSIDERED

read_list "read 2, the Java specialist implements" "env=activity:implementation&env=language:java&env=medium:source-code"
SET2=$SET; O2_COBOL=$(outcome cobol-characterisation); O2_JAVA=$(outcome java-migration-style)
O2_047=$(outcome DIRECTIVE_047); O2_AGP=$(outcome avoid-gold-plating)
propose "env=activity:implementation&env=language:java"; P2=$PICK C2=$CONSIDERED

read_list "read 3, the Architect reviews" "env=activity:review"
SET3=$SET; O3_ETC=$(outcome easy-to-change); O3_047=$(outcome DIRECTIVE_047)
echo "   easy-to-change, what the reviewer can weigh:"
ETC=$(get "/activations/$AID/artifacts/tactic/easy-to-change?include=considerations&env=activity:review")
jq -r '.considerations.contraindications[]? | "     contraindication \(.id // "-"): \(.text)"' <<<"$ETC"
jq -r '.considerations.resistingForces[]? | select(.id == "rf-legacy") | "     resisting force \(.id): \(.text)"' <<<"$ETC"
CI_LEGACY=$(jq -r '[.considerations.contraindications[]? | select(.id == "ci-legacy")] | length' <<<"$ETC")

read_list "read 4, the editorial specialist drafts the chapter" "env=activity:drafting&env=medium:human-facing-text"
SET4=$SET; O4_047=$(outcome DIRECTIVE_047); O4_SAFE=$(outcome safe-to-fail-experiment)
O4_CODE="$(outcome cobol-characterisation) $(outcome java-migration-style)"
echo "   DIRECTIVE_047, what the writer can weigh (served, not evaluated):"
D047=$(get "/activations/$AID/artifacts/directive/DIRECTIVE_047?include=considerations&env=activity:drafting")
jq -r '.considerations | to_entries[] | select(.value | length > 0) | "     \(.key): \(.value | length)"' <<<"$D047"
jq -r '.considerations.disadvantages[]? | select(.id == "dis-seg") | "     disadvantage \(.id): \(.text)"' <<<"$D047"
jq -r '.considerations.mitigations[]? | select(.addresses // [] | index("dis-seg"))
    | "     mitigation for dis-seg: \(.text)"' <<<"$D047"
jq -r '.considerations.qualifications[]? | "     qualification: \(.text)"' <<<"$D047"
SECTIONS_047=$(jq -r '[.considerations | (.enablingForces, .resistingForces, .disadvantages, .mitigations, .qualifications)
    | (. // []) | length | tostring] | join(",")' <<<"$D047")
echo "   BOOK_LISTINGS, the discretion its author grants:"
DBL=$(get "/activations/$AID/artifacts/directive/BOOK_LISTINGS?env=activity:drafting&include=considerations")
jq -r '"     applicability \(.applicability.outcome); allowances \(.explicitAllowances.state)"' <<<"$DBL"
jq -r '.explicitAllowances.allowances[] | "     allowance: \(.)"' <<<"$DBL"
SPECIFIED=$(jq -r '[.applicability.outcome, .explicitAllowances.state, (.explicitAllowances.allowances | length | tostring)]
    | join(" ")' <<<"$DBL")

read_list "read 5, the editorial specialist revises the chapter" "env=activity:revision&env=medium:human-facing-text"
SET5=$SET; O5_047=$(outcome DIRECTIVE_047)


echo
echo "== a required directive outside its medium (DIRECTIVE_034, env=activity:drafting&env=medium:human-facing-text)"
D034=$(get "/activations/$AID/artifacts/directive/DIRECTIVE_034?env=activity:drafting&env=medium:human-facing-text")
D034_BODY=$(get "$(jq -r '._links.artifact.href | sub("^/api/v1"; "")' <<<"$D034")")
jq -r '"   state \(.state), applicability \(.applicability.outcome)"' <<<"$D034"
jq -r '"   enforcement \(.directive.enforcement), as authored, from the pack-scoped read"' <<<"$D034_BODY"
D034_MARK="$(jq -r '[.state, .applicability.outcome] | join(" ")' <<<"$D034") $(jq -r .directive.enforcement <<<"$D034_BODY")"

echo
echo "== allowances none declared (BOOK_FIXTURE_NO_ALLOWANCE, a charter test fixture, env=activity:drafting)"
DNONE=$(get "/activations/$AID/artifacts/directive/BOOK_FIXTURE_NO_ALLOWANCE?include=considerations&env=activity:drafting")
jq -r '"   applicability \(.applicability.outcome // "unconditioned"); allowances \(.explicitAllowances.state)"' <<<"$DNONE"
jq -r '"   note: \(.explicitAllowances.note)"' <<<"$DNONE"
NONE_DECLARED=$(jq -r '.explicitAllowances.state' <<<"$DNONE")
NOT_A_BAN=$(jq -r '(.explicitAllowances.allowances | length) == 0
    and ([.explicitAllowances | keys[]] - ["allowances", "note", "ref", "state"] | length) == 0' <<<"$DNONE")

echo
echo "== allowances unspecified (DIRECTIVE_050 as Open-Packs publishes it, env=activity:drafting)"
D050=$(get "/activations/$AID/artifacts/directive/DIRECTIVE_050?include=considerations&env=activity:drafting")
jq -r '"   applicability \(.applicability.outcome // "unconditioned"); allowances \(.explicitAllowances.state)"' <<<"$D050"
UNSPECIFIED=$(jq -r '[.explicitAllowances.state, (.explicitAllowances.allowances | length | tostring),
    ((.explicitAllowances.note == null and .explicitAllowances.ref == null) | tostring)] | join(" ")' <<<"$D050")

echo
echo "== alternatives are served too (safe-to-fail-experiment)"
STF=$(get "/activations/$AID/artifacts/tactic/safe-to-fail-experiment?include=considerations")
jq -r '"   applicability \(.applicability.outcome // "unconditioned")"' <<<"$STF"
jq -r '.considerations.alternatives[]? | "   alternative: \(.text)"' <<<"$STF"
ALTERNATIVES=$(jq -r '[.considerations.alternatives[]?] | length' <<<"$STF")

REV_AFTER=$(get "/activations/$AID" | jq -r .revision)

echo
echo "== checks"
check "the in-force set is identical across the five reads" \
    "$([[ -n $SET1 && $SET1 == "$SET2" && $SET2 == "$SET3" && $SET3 == "$SET4" && $SET4 == "$SET5" ]] && echo true || echo false)"
check "the activation's revision is unchanged ($REV_BEFORE)" "$(holds "$REV_AFTER" "$REV_BEFORE")"
check "DIRECTIVE_047 follows the medium: inapplicable to the code work, applicable to the review and the chapter" \
    "$([[ $O1_047 == inapplicable && $O2_047 == inapplicable && $O3_047 == applicable && $O4_047 == applicable && $O5_047 == applicable ]] && echo true || echo false)"
check "drafting: DIRECTIVE_047 serves forces, disadvantages, mitigations and qualifications" \
    "$(holds "$SECTIONS_047" "4,3,4,3,2")"
check "review: easy-to-change, which states no condition, serves its contraindication ci-legacy" \
    "$([[ $O3_ETC == none && $CI_LEGACY == 1 ]] && echo true || echo false)"
check "drafting the chapter's text: the required DIRECTIVE_034 is reported inapplicable, and stays in force (not exempt)" \
    "$(holds "$D034_MARK" "active inapplicable required")"
check "the fixture shows allowances none declared, with no allowance and no prohibition member" \
    "$([[ $NONE_DECLARED == none_declared && $NOT_A_BAN == true ]] && echo true || echo false)"
check "DIRECTIVE_050 leaves its allowances unspecified, with no allowance, note or reference" \
    "$(holds "$UNSPECIFIED" "unspecified 0 true")"
check "drafting: BOOK_LISTINGS applies and shows its two specified allowances" \
    "$(holds "$SPECIFIED" "applicable specified 2")"
check "safe-to-fail-experiment serves an alternative, and states no condition: its typical activity is a qualification" \
    "$([[ $ALTERNATIVES -ge 1 && $O4_SAFE == none ]] && echo true || echo false)"
check "analysis in COBOL: the COBOL tactic applies, the Java styleguide does not" \
    "$([[ $O1_COBOL == applicable && $O1_JAVA == inapplicable ]] && echo true || echo false)"
check "implementation in Java: the reverse, and avoid-gold-plating, which states no condition, is in force" \
    "$([[ $O2_COBOL == inapplicable && $O2_JAVA == applicable && $O2_AGP == none ]] && echo true || echo false)"
check "drafting the chapter's text: the code guidance (COBOL tactic, Java styleguide) is inapplicable" \
    "$(holds "$O4_CODE" "inapplicable inapplicable")"
check "analysis in COBOL proposes cobol-colette; java-jules considered, inapplicable" \
    "$([[ $P1 == cobol-colette && $C1 == *"java-jules:inapplicable/inapplicable"* ]] && echo true || echo false)"
check "implementation in Java proposes java-jules; cobol-colette considered, inapplicable" \
    "$([[ $P2 == java-jules && $C2 == *"cobol-colette:inapplicable/inapplicable"* ]] && echo true || echo false)"
echo "summary: $((CHECKS - FAILED))/$CHECKS checks hold; in-force items: $(jq 'length' <<<"$SET1")"
[[ $FAILED -eq 0 ]]
