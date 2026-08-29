#!/usr/bin/env bash
# Guided design-review entry point for the advanced scenario. It deliberately
# does not mutate topics or offsets: production review begins with facts, then
# turns those facts into explicit decisions captured in the checklist.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command docker
"$REPO_ROOT/scripts/setup.sh"

printf '%s\n' '== Local topology evidence (learning only; not production settings) =='
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server kafka:29092 --describe --topic orders.created.v1
printf '%s\n\n' '== Required production design decisions =='
printf '%s\n' '1. Define one ordering key and why its aggregate must serialize.'
printf '%s\n' '2. Define database/outbox and consumer inbox/idempotency boundaries.'
printf '%s\n' '3. Choose schema compatibility, retention, partitions, RF, and minimum ISR.'
printf '%s\n' '4. Assign DLT ownership, replay authority, alert/SLO, TLS/SASL/ACL, RPO/RTO.'
printf '\nRead and complete: docs/scenarios/06-production-design.md\n'
printf 'Review every gate in: docs/production-checklist.md\n'
