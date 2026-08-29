#!/usr/bin/env bash
# Starts the application with a deterministic, narrowly scoped failure switch and
# its own consumer group. Isolation matters: another normal group member could
# otherwise receive the record and make the DLT experiment nondeterministic.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
poison_customer="${1:-poison-customer}"
"$REPO_ROOT/scripts/setup.sh"

if docker ps --format '{{.Names}}' | grep -qx kafka-mastery-order-service; then
  die "The normal app is running. Stop it first: docker stop kafka-mastery-order-service"
fi
docker build --quiet --tag kafka-mastery-order-service:local "$REPO_ROOT"
lab_network="$(docker network ls --filter "label=com.docker.compose.project=$(basename "$REPO_ROOT")" \
  --filter 'label=com.docker.compose.network=default' --format '{{.Name}}' | sed -n '1p')"
[[ -n "$lab_network" ]] || die "Could not find the Compose default network after setup."
printf 'DLT lab active: customer %q will fail after bounded retries.\n' "$poison_customer"
exec docker run --rm --init --name kafka-mastery-dlt-lab \
  --network "$lab_network" --publish 8080:8080 \
  --env KAFKA_BOOTSTRAP_SERVERS=kafka:29092 --env REDIS_HOST=redis \
  --env APP_INVENTORY_CONSUMER_GROUP=inventory-dlt-lab \
  --env APP_INVENTORY_FAIL_ON_CUSTOMER="$poison_customer" \
  kafka-mastery-order-service:local --spring.profiles.active=local
