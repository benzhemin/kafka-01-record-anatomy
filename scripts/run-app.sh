#!/usr/bin/env bash
# Runs the Spring application in the local profile. It creates lab topics via NewTopic beans.
# A host Gradle install is convenient, but Docker is the zero-install fallback.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
"$REPO_ROOT/scripts/setup.sh"
cd "$REPO_ROOT"
if command -v gradle >/dev/null 2>&1; then
  exec gradle bootRun --args='--spring.profiles.active=local'
fi

printf 'Gradle is not installed; building and running the application image with Docker.\n'
docker build --quiet --tag kafka-mastery-order-service:local "$REPO_ROOT"
lab_network="$(docker network ls --filter "label=com.docker.compose.project=$(basename "$REPO_ROOT")" \
  --filter 'label=com.docker.compose.network=default' --format '{{.Name}}' | sed -n '1p')"
[[ -n "$lab_network" ]] || die "Could not find the Compose default network after setup."
exec docker run --rm --init --name kafka-mastery-order-service \
  --network "$lab_network" --publish 8080:8080 \
  --env KAFKA_BOOTSTRAP_SERVERS=kafka:29092 --env REDIS_HOST=redis \
  kafka-mastery-order-service:local --spring.profiles.active=local
