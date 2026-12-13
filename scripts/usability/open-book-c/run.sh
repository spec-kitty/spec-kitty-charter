#!/usr/bin/env bash
# Operation Open Book, Workstream C: five practical-consumption scenarios against real Open-Packs content.
#
#   scripts/usability/open-book-c/run.sh --open-packs <open-packs checkout> [--jar <path>] [--keep]
#
# Starts the service over every pack in <open-packs>/packs, the charter's book-facets and book-project example
# packs, and the four test fixtures beside this script (obc-*: not Open-Packs content). It then reads:
#   1. a book undertaking that adopts the test-first guidance;
#   2. a source-code undertaking with a pinned profile and a conditional overrider of it;
#   3. the review guidance an actor weighs before choosing corroboration;
#   4. an allowance left unspecified beside one declared none;
#   5. two independently published offerings that relate one item to the other.
# Needs Open-Packs 198e3530 or later: scenario 1 expects the test-first tactics conditioned on medium (#400), and
# scenario 3 the proportionate role-separation wording (#401).
# Requires curl, jq and Java. It prints what Charter served and checks the behaviour the report relies on. It is
# not a suite: it exits 0 only when every check holds.
# The report is docs/plans/engineering-notes/open-book-c-practical-consumption-2026-12-13.md.
set -euo pipefail

HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
REPO=$(cd "$HERE/../../.." && pwd)
JAR=""
OPEN_PACKS=""
KEEP=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --jar) JAR=${2:?--jar needs a path}; shift 2 ;;
        --open-packs) OPEN_PACKS=${2:?--open-packs needs a path}; shift 2 ;;
        --keep) KEEP=1; shift ;;
        -h|--help) sed -n '2,17p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
done
[[ -d $OPEN_PACKS/packs/foundation ]] || { echo "error: --open-packs must name an Open-Packs checkout" >&2; exit 2; }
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

mkdir -p "$WORK/config/packs"
for pack in "$OPEN_PACKS"/packs/*/; do cp -R "${pack%/}" "$WORK/config/packs/"; done
EXAMPLES="$REPO/service/packs/src/testFixtures/resources/example-packs"
cp -R "$EXAMPLES/book-facets" "$EXAMPLES/book-project" "$HERE"/fixtures/obc-* "$WORK/config/packs/"
echo "== Open-Packs at $(git -C "$OPEN_PACKS" rev-parse --short HEAD 2>/dev/null || echo 'an unversioned copy')"

TOKEN=$(head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n')
printf 'header = "Authorization: Bearer %s"\n' "$TOKEN" >"$WORK/curl.cfg"
chmod 600 "$WORK/curl.cfg"
CHARTER_TOKEN=$TOKEN java -jar "$JAR" --configRootLocation="$WORK/config" --server.port=0 \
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
activate() { # activation document -> the activation id; fails the run unless it is created
    local status
    status=$(call POST /activations "$1")
    [[ $status == 201 ]] || { echo "error: create answered $status: $(cat "$WORK/body.json")" >&2; exit 4; }
    jq -r .activationId "$WORK/body.json"
}
CHECKS=0
FAILED=0
check() { # description condition-result
    CHECKS=$((CHECKS + 1))
    if [[ $2 == true ]]; then echo "   ok   $1"; else echo "   FAIL $1"; FAILED=$((FAILED + 1)); fi
}
show() { echo "   $1"; }

echo
echo "== 1. A book undertaking adopts the test-first guidance (foundation + writing; medium = human-facing-text)"
A=$(activate '{"schemaVersion":2,"packs":[{"packId":"foundation"},{"packId":"writing"}],
  "selected":{"directive":["DIRECTIVE_034","DIRECTIVE_047","DIRECTIVE_056"],
              "tactic":["acceptance-test-first","tdd-red-green-refactor"]},
  "environment":{"facts":[{"facet":"medium","values":["human-facing-text"]}]}}')
D034=$(get "/activations/$A/artifacts/directive/DIRECTIVE_034?include=considerations")
show "DIRECTIVE_034: $(jq -c '{state,enforcement,applicability}' <<<"$D034")"
show "DIRECTIVE_034 qualification: $(jq -r '.considerations.qualifications[0].text' <<<"$D034")"
check "DIRECTIVE_034 stays adopted and required, and is inapplicable to prose on medium" \
    "$(jq '.state == "active" and .enforcement == "required" and .applicability.outcome == "inapplicable"
          and .applicability.failed[0].facet == "foundation::medium"' <<<"$D034")"
check "the alternatives field is empty" "$(jq '.considerations | has("alternatives") and .alternatives == null' <<<"$D034")"
check "its served scope names the evidence for a documentation change" \
    "$(get "/activations/$A/artifacts/directive/DIRECTIVE_034?include=body" |
        jq '.body | tostring | test("A documentation change.s evidence is its own checks \\(links, lint, rendering\\) and review")')"
D056=$(get "/activations/$A/artifacts/directive/DIRECTIVE_056")
check "DIRECTIVE_056 (test-first where it gives useful feedback) is unconditioned and adopted" \
    "$(jq '.state == "active" and (has("applicability") | not)' <<<"$D056")"
D047=$(get "/activations/$A/artifacts/directive/DIRECTIVE_047")
check "DIRECTIVE_047 (audience-oriented writing) is applicable" "$(jq '.applicability.outcome == "applicable"' <<<"$D047")"
for tactic in acceptance-test-first tdd-red-green-refactor; do
    T=$(get "/activations/$A/artifacts/tactic/$tactic")
    check "tactic $tactic stays adopted and is inapplicable to prose on medium (Open-Packs #400)" \
        "$(jq '.state == "active" and .applicability.outcome == "inapplicable"
              and .applicability.failed[0].facet == "foundation::medium"' <<<"$T")"
done
B=$(activate '{"schemaVersion":2,"packs":[{"packId":"foundation"}],"selected":{"directive":["DIRECTIVE_034"]}}')
check "with no medium stated, DIRECTIVE_034 is undetermined, not applicable" \
    "$(get "/activations/$B/artifacts/directive/DIRECTIVE_034" | jq '.applicability.outcome == "undetermined"')"

echo
echo "== 2. A source-code undertaking: implementer pinned to java-jenny, jenny-reviewing overrides her for review"
grep -o 'The stored pack obc-pin would be refused[^"]*' "$WORK/service.log" | head -1 | sed 's/^/   /' || true
A=$(activate '{"schemaVersion":2,"packs":[{"packId":"obc-pin"}],
  "selected":{"agent_profile":["java-jenny","jenny-reviewing","human-java-reviewer"]}}')
select_role() { get "/activations/$A/roles/$1/profile-selection?$2"; }
S=$(select_role implementer "env=language:java&env=activity:implementation")
show "implementer, java + implementation: $(jq -c '{candidates:[.candidates[].id],pin:.pin.applicability.outcome}' <<<"$S")"
check "the pin is applicable and picked" "$(jq '[.candidates[].id] == ["java-jenny"]' <<<"$S")"
S=$(select_role implementer "env=language:java&env=activity:review")
show "implementer, java + review: $(jq -c '{candidates,pin:.pin.applicability}' <<<"$S")"
check "the overrider replaces the pin; no candidate is offered in its place" \
    "$(jq '.candidates == [] and .pin.applicability.replacedBy.artifactId == "jenny-reviewing"' <<<"$S")"
S=$(select_role implementer "env=language:python")
show "implementer, python: $(jq -c '{candidates,pin:.pin.applicability}' <<<"$S")"
check "an unsuitable pin is still reported, and nothing is allocated" \
    "$(jq '.candidates == [] and .pin.id == "java-jenny" and .pin.applicability.outcome == "inapplicable"' <<<"$S")"
S=$(select_role implementer "")
check "with nothing stated the pin stays a candidate, marked undetermined, and names its possible replacement" \
    "$(jq '[.candidates[].id] == ["java-jenny"] and .candidates[0].applicability.outcome == "undetermined"
          and .pin.applicability.outcome == "undetermined"
          and .pin.applicability.replacementUndetermined.artifactId == "jenny-reviewing"' <<<"$S")"
S=$(select_role reviewer "env=language:python")
check "a human pinned to review Java is reported unsuitable for Python, and is not replaced" \
    "$(jq '.candidates == [] and .pin.id == "human-java-reviewer" and .pin.applicability.outcome == "inapplicable"' <<<"$S")"
L=$(get "/activations/$A/artifacts?kind=agent_profile&pageSize=200&env=language:python")
check "the effective list marks java-jenny inapplicable, deciding on language" \
    "$(jq '.items[] | select(.artifactId == "java-jenny") | .applicability.outcome == "inapplicable"
          and .applicability.failed[0].facet == "foundation::language"' <<<"$L")"
P=$(get "/activations/$A/artifacts/agent_profile/java-jenny?env=language:python")
show "the profile read of java-jenny under python: applicability $(jq -c .applicability <<<"$P")"
check "the profile read marks java-jenny inapplicable under python, deciding on language (#760)" \
    "$(jq '.applicability.outcome == "inapplicable" and .applicability.failed[0].facet == "foundation::language"' <<<"$P")"
# An entry out of force carries no mark, so this activation also adopts DIRECTIVE_034.
G=$(activate '{"schemaVersion":2,"packs":[{"packId":"obc-pin"}],
  "selected":{"agent_profile":["java-jenny","jenny-reviewing"],"directive":["DIRECTIVE_034"]}}')
P=$(get "/activations/$G/artifacts/agent_profile/java-jenny?env=language:java&env=medium:human-facing-text")
check "her governance entry DIRECTIVE_034 is marked inapplicable on prose (#760)" \
    "$(jq '[.governance[]? | select(.artifactId == "DIRECTIVE_034") | .applicability.outcome] == ["inapplicable"]' <<<"$P")"

echo
echo "== 3. A contribution needs review: what Charter serves to weigh corroboration"
A=$(activate '{"schemaVersion":2,"packs":[{"packId":"foundation"}],
  "selected":{"directive":["DIRECTIVE_056"],"tactic":["reviewer-implementer-role-separation","testing-select-appropriate-level"]}}')
T=$(get "/activations/$A/artifacts/tactic/reviewer-implementer-role-separation?env=activity:review&include=body")
check "the role-separation tactic is adopted and unconditioned" \
    "$(jq '.state == "active" and (has("applicability") | not)' <<<"$T")"
check "its body chooses the reviewer in proportion to consequence, preferring another for consequential work (#401)" \
    "$(jq '.body | tostring | test("chosen in proportion to the consequence of the work; for consequential work, prefer a reviewer who did not produce it")' <<<"$T")"
check "its body still bars accepting one's own implementation unexamined" \
    "$(jq '.body | tostring | test("Do not accept your own implementation unexamined")' <<<"$T")"
check "its body says a different model is not required merely for the label" \
    "$(jq '.body | tostring | test("do not require a different model or profile merely to satisfy that label")' <<<"$T")"
T=$(get "/activations/$A/artifacts/tactic/testing-select-appropriate-level?include=body")
check "a separate tactic rates risk by consequence, low being cosmetic and easily reversible" \
    "$(jq '.body | tostring | test("cosmetic, easily reversible")' <<<"$T")"

echo
echo "== 4. An allowance left unspecified beside one declared none (book-project + foundation)"
status=$(call POST /activations '{"schemaVersion":2,"packs":[{"packId":"book-project"},{"packId":"foundation"}],
  "environment":{"facts":[{"facet":"medium","values":["human-facing-text"]}]}}')
show "an unqualified facet name across both: $(jq -r '.violations[0].code + ": " + .violations[0].detail' "$WORK/body.json")"
check "two publishers' facets named medium are not merged; the service asks for <pack>::medium" \
    "$(jq --arg status "$status" '$status == "422" and .violations[0].code == "environment_facet_ambiguous"' "$WORK/body.json")"
A=$(activate '{"schemaVersion":2,"packs":[{"packId":"book-project"},{"packId":"foundation"}],
  "selected":{"directive":["BOOK_FIXTURE_NO_ALLOWANCE","DIRECTIVE_050","DIRECTIVE_056"]}}')
for d in DIRECTIVE_050 BOOK_FIXTURE_NO_ALLOWANCE DIRECTIVE_056; do
    show "$d: $(get "/activations/$A/artifacts/directive/$d?include=considerations" | jq -c '{packId,enforcement,explicitAllowances}')"
done
check "DIRECTIVE_050 is unspecified: no allowance, no prohibition" \
    "$(get "/activations/$A/artifacts/directive/DIRECTIVE_050?include=considerations" | jq '.explicitAllowances == {"state":"unspecified","allowances":[],"note":null,"ref":null}')"
check "the fixture is none_declared, with its author's note" \
    "$(get "/activations/$A/artifacts/directive/BOOK_FIXTURE_NO_ALLOWANCE?include=considerations" | jq '.explicitAllowances.state == "none_declared" and .explicitAllowances.note != null')"
check "the project's copy of DIRECTIVE_050 shadows foundation's, and the list holds one" \
    "$(get "/activations/$A/artifacts?kind=directive&pageSize=200" | jq '[.items[] | select(.artifactId == "DIRECTIVE_050") | .packId] == ["book-project"]')"

echo
echo "== 5. Two independently published offerings (obc-alpha; obc-beta and obc-gamma point at it)"
grep -o 'The stored pack obc-beta would be refused[^"]*' "$WORK/service.log" | head -1 | sed 's/^/   /' || true
OFFERING=$(get /offering)
check "obc-beta, which writes the reference without depends_on, is refused and not offered" \
    "$(jq '[.packs[].name] | (index("obc-beta") == null) and (index("obc-gamma") != null)' <<<"$OFFERING")"
A=$(activate '{"schemaVersion":2,"packs":[{"packId":"obc-gamma"}],"selected":{"directive":["FIXTURE_GAMMA_CHANGELOG"]}}')
R=$(get "/activations/$A/artifacts/directive/FIXTURE_GAMMA_CHANGELOG/references")
show "FIXTURE_GAMMA_CHANGELOG references: $(jq -c '[.items[] | {reference,relation,holdingPack:.holdingPack.name}]' <<<"$R")"
check "obc-gamma's relationship is served, with the pack that holds its target and a link to the effective item" \
    "$(jq '.items[0].relation == "suggests" and .items[0].holdingPack.name == "obc-alpha"
          and (.items[0]._links["effective-artifact"].href | endswith("/artifacts/directive/FIXTURE_ALPHA_RELEASE_NOTES"))' <<<"$R")"
check "the related directive is reachable but not adopted: alpha's required directive stays inactive" \
    "$(get "/activations/$A/artifacts?kind=directive&pageSize=200" | jq '.items[] | select(.artifactId == "FIXTURE_ALPHA_RELEASE_NOTES") | .state == "inactive" and .reason == "not_selected"')"

echo
echo "open-book-c: $((CHECKS - FAILED))/$CHECKS checks hold"
[[ $FAILED -eq 0 ]]
