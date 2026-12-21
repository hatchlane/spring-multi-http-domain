#!/usr/bin/env bash
set -euo pipefail

repository="${1:-hatchlane/spring-multi-http-domain}"
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
body="$root/.github/main-ruleset.json"

if ! gh repo view "$repository" --json nameWithOwner >/dev/null; then
  echo "Repository $repository is unavailable. Create and push it first." >&2
  exit 1
fi

name='Require CI before merging'
id="$(gh api "repos/$repository/rulesets" --jq ".[] | select(.name == \"$name\") | .id" | head -n 1)"
if [[ -n "$id" ]]; then
  gh api --method PUT "repos/$repository/rulesets/$id" --input "$body" --jq '.html_url'
else
  gh api --method POST "repos/$repository/rulesets" --input "$body" --jq '._links.html.href'
fi
