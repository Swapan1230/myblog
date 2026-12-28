#!/usr/bin/env bash
# Checks a deployed site from the outside (AC-13).
# Usage: scripts/check-live.sh [DOMAIN]
set -euo pipefail
domain=${1:-swapanbhowmik.com}
site="https://www.$domain"

fetch() { curl --fail --silent --show-error --retry 5 --retry-all-errors --retry-delay 5 --max-time 15 "$@"; }

[[ "$(fetch "$site/")" == *'<div id="root">'* ]] || { echo "$site does not show the blog" >&2; exit 1; }
for path in /api/content/posts /api/engagement/comments?postSlug=none /api/identity/jwks.json /feed.xml /sitemap.xml; do
  fetch --output /dev/null "$site$path"
  echo "OK $path"
done

target=$(fetch --output /dev/null --write-out '%{redirect_url}' "https://$domain/about")
[[ "$target" == "$site/about" ]] || { echo "https://$domain/about leads to '$target', not $site/about" >&2; exit 1; }
target=$(fetch --output /dev/null --write-out '%{redirect_url}' "http://www.$domain/")
[[ "$target" == "$site/" ]] || { echo "Plain HTTP leads to '$target', not HTTPS" >&2; exit 1; }
echo "$site is healthy."
