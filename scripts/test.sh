#!/usr/bin/env bash
# Runs the same clean test-and-package stage used by Dockerfile.
# Docker makes this reproducible on machines without a host Gradle installation.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
if command -v gradle >/dev/null 2>&1; then
  cd "$REPO_ROOT"
  exec gradle clean test bootJar
fi
docker build --quiet --tag kafka-mastery-order-service:test "$REPO_ROOT"
printf 'PASS: Docker build completed the clean test and bootJar stage.\n'
