#!/usr/bin/env bash
# Builds the jars and the front end. With --skip-tests it leaves out the component tests.
set -euo pipefail
cd "$(dirname "$0")/.."

maven_flags=()
[[ "${1:-}" == "--skip-tests" ]] && maven_flags+=(-DskipTests)

mvn -B -ntp -f backend/pom.xml clean verify ${maven_flags[@]+"${maven_flags[@]}"}
npm --prefix frontend ci
npm --prefix frontend run build
