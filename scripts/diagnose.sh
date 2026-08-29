#!/usr/bin/env bash
# Collects the smallest evidence set for the common failure branches in docs/operations.md.
# Optional first argument selects a consumer group; the DLT lab uses its isolated group.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command docker
consumer_group="${1:-inventory-service}"

printf '%s\n' '== Dependency state =='
compose ps || true
printf '%s\n' '== Kafka topic metadata =='
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --describe \
  --topic orders.created.v1 2>&1 || true
printf '%s\n' '== Consumer group progress =='
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:29092 \
  --describe --group "$consumer_group" 2>&1 || true
printf '%s\n' '== Dead-letter records (up to 10) =='
# An empty DLT ends with ConsoleConsumer's expected timeout; keep the diagnosis quiet.
kafka --bootstrap-server kafka:29092 --topic orders.created.v1.DLT --from-beginning --timeout-ms 3000 --max-messages 10 2>/dev/null || true
printf '%s\n' '== Recent container logs =='
compose logs --tail=80 kafka redis
printf '%s\n' '== Application readiness (if running) =='
curl --silent --show-error http://localhost:8080/actuator/health/readiness || true
