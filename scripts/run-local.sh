#!/usr/bin/env bash
# Builds and starts the site at http://localhost:8080. It needs only Docker, because Java, Maven and
# Node run in containers.
set -euo pipefail
cd "$(dirname "$0")/.."

docker info >/dev/null 2>&1 || { echo "Start Docker Desktop first, then run this again." >&2; exit 1; }

# MAVEN_ARGS and DOCKER_RUN_ARGS are for networks that need extra settings, such as a proxy.
docker run --rm ${DOCKER_RUN_ARGS:-} --volume "$PWD/backend:/work" --volume my-blog-maven:/root/.m2 --workdir /work \
  --env "MAVEN_ARGS=${MAVEN_ARGS:-}" maven:3.9-eclipse-temurin-25 mvn -B -ntp -DskipTests clean package

# The packages stay in a Docker volume, because Linux packages do not work on macOS or Windows.
docker run --rm ${DOCKER_RUN_ARGS:-} --volume "$PWD/frontend:/work" --volume my-blog-node:/work/node_modules --workdir /work \
  node:22-slim sh -c 'npm ci && npm run build'

docker compose up --build --detach --wait
echo
echo "The site is running at http://localhost:8080"
