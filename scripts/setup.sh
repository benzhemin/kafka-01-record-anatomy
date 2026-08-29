#!/usr/bin/env bash
# Starts local dependencies and waits for Kafka's controller/broker to be usable.
# Decision: wait on metadata, not only a running container, because clients need metadata.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command docker
docker compose version >/dev/null || die "Docker Compose v2 is required."

compose up -d
# This command executes *inside* the broker container. Use its internal listener;
# localhost:9092 is advertised for host clients and is intentionally not used here.
wait_for "Kafka metadata" "docker exec $KAFKA_CONTAINER /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --list" 45
wait_for "Redis ping" "docker exec redis-order-workflow redis-cli ping | grep -qx PONG" 20
printf '\nLocal dependencies are ready. Start the application with: scripts/run-app.sh\n'
