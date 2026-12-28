#!/usr/bin/env bash
# Builds and starts the site at http://localhost:8080. It needs only Docker.
set -euo pipefail
cd "$(dirname "$0")/.."

docker info >/dev/null 2>&1 || { echo "Start Docker Desktop first, then run this again." >&2; exit 1; }
scripts/build-in-docker.sh
docker compose up --build --detach --wait
echo
echo "The site is running at http://localhost:8080"
