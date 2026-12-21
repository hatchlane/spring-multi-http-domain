#!/usr/bin/env bash
set -euo pipefail

tag="${1:?Usage: verify-jitpack.sh vX.Y.Z}"
if [[ ! "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Invalid release tag: $tag" >&2
  exit 1
fi

base="https://jitpack.io/com/github/hatchlane/hatchlane-domain-routing/$tag"
artifact="hatchlane-domain-routing-$tag"
directory="$(mktemp -d)"
trap 'rm -rf "$directory"' EXIT

# The first artifact request starts JitPack's build for this public tag.
curl --fail --location --silent --show-error \
  --retry 5 --retry-all-errors --retry-delay 15 --max-time 900 \
  "$base/$artifact.pom" --output "$directory/artifact.pom"

python3 - "$directory/artifact.pom" "$tag" <<'PY'
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.argv[1]).getroot()
ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
expected = {
    'groupId': 'com.github.hatchlane',
    'artifactId': 'hatchlane-domain-routing',
    'version': sys.argv[2],
}
for key, value in expected.items():
    actual = root.findtext(f'm:{key}', namespaces=ns)
    if actual != value:
        raise SystemExit(f'Unexpected POM {key}: {actual!r}, expected {value!r}')
print('JitPack POM coordinates verified')
PY

curl --fail --location --silent --show-error \
  --retry 5 --retry-all-errors --retry-delay 15 --max-time 900 \
  "$base/$artifact.jar" --output "$directory/artifact.jar"
jar tf "$directory/artifact.jar" > "$directory/jar-contents.txt"
grep -q 'io/github/hatchlane/domainrouting/DomainRoutingAutoConfiguration.class' \
  "$directory/jar-contents.txt"
echo "JitPack JAR verified for $tag"
