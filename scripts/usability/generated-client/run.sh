#!/usr/bin/env bash
# Exercises a client generated from a released charter contract against the released service of the same line, with no
# spec-kitty core involved (E7 preparation report, docs/plans/engineering-notes/core-client-integration-2026-12-12.md).
# A manual tool, not a test, and it runs in no workflow. It needs Java 25, Python 3.9+, curl, sha256sum, sha1sum, unzip.
#
#   scripts/usability/generated-client/run.sh [work-dir]
#
# Exit 0 when every probe of exercise.py holds. Two probes expect a documented gap of the generated client: the 304 is raised as an
# ApiException, and the Python client cannot decode getOpenApiDocument (both documented in
# docs/guides/generate-a-client.md, "Caveats for any language").
set -euo pipefail

contract_version=0.2.0-rc.3
service_version=0.1.0-rc.3
generator_version=7.26.0
here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../../.." && pwd)
work=${1:-$(mktemp -d)}
mkdir -p "$work" && cd "$work"
releases=https://github.com/spec-kitty/spec-kitty-charter/releases/download

# The contract, the service and the generator, each checked against its published digest.
curl -fsSLO "$releases/contract-charter-v$contract_version/charter-openapi.yaml"
curl -fsSLO "$releases/contract-charter-v$contract_version/charter-openapi.yaml.sha256"
sha256sum -c charter-openapi.yaml.sha256
jar=spec-kitty-charter-service-$service_version.jar
curl -fsSLO "$releases/service-v$service_version/$jar"
curl -fsSLO "$releases/service-v$service_version/$jar.sha256"
sha256sum -c "$jar.sha256"
gen=openapi-generator-cli-$generator_version.jar
curl -fsSLO "https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/$generator_version/$gen"
echo "$(curl -fsSL "https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/$generator_version/$gen.sha1")  $gen" \
  | sha1sum -c -

# The Python client, exactly as the guide's Step 4 generates it.
mkdir -p templates
unzip -p "$gen" python/model_enum.mustache > templates/model_enum.mustache
python3 - <<'EOF'
path = "templates/model_enum.mustache"
text = open(path, encoding="utf-8").read()
anchor = "        return cls(json.loads(json_str))\n"
missing = ("\n    @classmethod\n    def _missing_(cls, value):\n"
           '        """A value this client does not know, from a later 0.x minor of the contract."""\n'
           "        return cls.UNKNOWN_DEFAULT_OPEN_API\n")
assert text.count(anchor) == 1, "the enum template changed; check it before patching"
open(path, "w", encoding="utf-8").write(text.replace(anchor, anchor + missing))
EOF
java -jar "$gen" generate -g python -t templates -i charter-openapi.yaml -o charter-client-python \
  --package-name charter_client \
  --additional-properties=enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,hideGenerationTimestamp=true \
  > generate.log 2>&1
python3 -m venv venv
./venv/bin/pip -q install ./charter-client-python

# The service: loopback, a clean environment, a token from a mode-600 file, over the example packs of its own tag.
rm -rf root && mkdir -p root/packs
git -C "$repo" fetch -q origin tag "service-v$service_version"
git -C "$repo" archive "service-v$service_version" service/packs/src/testFixtures/resources/example-packs \
  | tar -x -C root --strip-components=5
mv root/example-packs/* root/packs/ && rmdir root/example-packs
(umask 077 && python3 -c 'import secrets; print(secrets.token_hex(24))' > token)
port=$(python3 -c 'import socket; s = socket.socket(); s.bind(("127.0.0.1", 0)); print(s.getsockname()[1])')
env -i HOME="$HOME" PATH="$PATH" LANG=C.UTF-8 TZ=UTC CHARTER_WORKTREE_TOKEN="$(cat token)" \
  java -jar "$jar" --configRootLocation="$work/root" --server.address=127.0.0.1 --server.port="$port" > service.log 2>&1 &
service_pid=$!
trap 'kill "$service_pid" 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do
  grep -q "Started CharterServiceApplication" service.log && break
  kill -0 "$service_pid" 2>/dev/null || { cat service.log; exit 2; }
  sleep 1
done
grep -q "Started CharterServiceApplication" service.log || { echo "the service did not start in 60 s" >&2; cat service.log; exit 2; }

./venv/bin/python -I "$here/exercise.py" "http://127.0.0.1:$port" token
